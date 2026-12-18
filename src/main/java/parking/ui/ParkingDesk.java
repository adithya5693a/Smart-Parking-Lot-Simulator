package parking.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import parking.ui.ScreenData.Choice;
import static parking.ui.ScreenData.*;
import static parking.ui.Style.*;

/** Swing controller. Its hooks exchange presentation values, never engine collections. */
abstract class ParkingDesk extends JPanel {
    final DashboardPanel dash;
    final HistoryPanel history = new HistoryPanel();
    final PresetPanel presets = new PresetPanel();
    final RaceLabPanel lab = new RaceLabPanel();
    final JLabel status = label("Loading…", 13, MUTED);
    final JButton[] tabs = new JButton[4];
    private final JPanel pages = box(new CardLayout());
    private final Timer refresh = new Timer(500, e -> poll());
    private Board board;
    private boolean firstLoad = true;
    private boolean busy, polling, closing, loadingHistory, pendingHistory;
    private JFrame closeAfterWork;
    private int page;
    private Path lastFile = Path.of(System.getProperty("user.home"), "visits.csv");

    ParkingDesk(List<String> zoneNames, boolean sample) {
        super(new BorderLayout());
        dash = new DashboardPanel(zoneNames);
        setBackground(BG);
        JPanel bar = new JPanel(new BorderLayout(24, 0));
        bar.setBackground(NAVY);
        bar.setBorder(new EmptyBorder(13, 22, 13, 22));
        JLabel logo = label("P", 20, NAVY);
        logo.setBackground(MINT);
        logo.setOpaque(true);
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setPreferredSize(new Dimension(35, 35));
        JPanel brand = row(logo, label(" Smart Parking", 19, WHITE));
        bar.add(brand, BorderLayout.WEST);
        JPanel nav = row();
        String[] names = {"Dashboard", "History", "Presets", "Race lab"};
        for (int i=0; i<names.length; i++) {
            int index = i;
            tabs[i] = button(names[i], NAVY);
            tabs[i].addActionListener(e -> select(index));
            nav.add(tabs[i]);
        }
        bar.add(nav);
        bar.add(label(sample ? "SAMPLE DATA" : "PARKING SIMULATOR", 11, MINT), BorderLayout.EAST);
        add(bar, BorderLayout.NORTH);
        pages.setBorder(new EmptyBorder(16, 22, 0, 22));
        pages.add(dash, "0");
        pages.add(history, "1");
        pages.add(presets, "2");
        pages.add(lab, "3");
        add(pages);
        status.setBorder(new EmptyBorder(10, 26, 12, 22));
        add(status, BorderLayout.SOUTH);
        bind();
        select(0);
        enableActions();
    }

    final void attach(JFrame frame) {
        frame.setContentPane(this);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.setSize(1200, 760);
        frame.setMinimumSize(new Dimension(1080, 710));
        frame.setLocationRelativeTo(null);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) { begin(); }
            @Override public void windowClosing(WindowEvent e) { requestClose(frame); }
            @Override public void windowClosed(WindowEvent e) { refresh.stop(); }
        });
    }

    final void begin() {
        runTask("Opening simulator…", this::fetchBoard, b -> {
            render(b);
            reloadChoices("default");
        });
        refresh.start();
    }

    private void select(int index) {
        page = index;
        ((CardLayout) pages.getLayout()).show(pages, String.valueOf(index));
        for (int i=0; i<tabs.length; i++) {
            tabs[i].setBackground(index == i ? new Color(0x294761) : NAVY);
            tabs[i].setForeground(index == i ? MINT : WHITE);
        }
        if (index == 1) loadHistory();
    }

    private void bind() {
        dash.start.addActionListener(e -> {
            Choice c = (Choice) dash.layouts.getSelectedItem();
            command("Starting…", () -> { beginSession(c); return "Started " + c.title(); });
        });
        dash.stop.addActionListener(e -> {
            if (confirm("Stop this session? Open visits will remain unfinished."))
                command("Stopping…", () -> { finishSession(); return "Session stopped"; });
        });
        dash.automatic.addActionListener(e -> {
            boolean next = !board.automatic();
            command("Updating traffic…", () -> {
                changeAuto(next);
                return next ? "Auto traffic on. Generated vehicles leave and pay after 4–12 min. Manual entries stay until you select Depart." : "Auto arrivals and departures paused. Parking time continues.";
            });
        });
        dash.gate.arrive.addActionListener(e -> gate(true));
        dash.gate.depart.addActionListener(e -> gate(false));
        presets.reload.addActionListener(e -> reloadChoices(""));
        presets.create.addActionListener(e -> save(false));
        presets.update.addActionListener(e -> save(true));
        presets.delete.addActionListener(e -> {
            Choice c = presets.selected();
            if (confirm("Delete preset “" + c.title() + "”?"))
                runTask("Deleting…", () -> { removeChoice(c.key()); return ""; }, this::reloadChoices);
        });
        presets.table.getSelectionModel().addListSelectionListener(e -> enableActions());
        presets.use.addActionListener(e -> {
            dash.layouts.setSelectedItem(presets.selected());
            select(0);
            message("Selected for the next session", false);
        });
        history.refresh.addActionListener(e -> loadHistory());
        history.sessions.addActionListener(e -> {
            if (!loadingHistory) loadVisits();
        });
        history.export.addActionListener(e -> chooseFile(true));
        history.preview.addActionListener(e -> chooseFile(false));
        lab.run.addActionListener(e -> runTask("Running trial…", this::compare, result -> {
            lab.render(result);
            message("Trial complete", false);
        }));
    }

    private void gate(boolean arriving) {
        try {
            String plate = dash.gate.inputPlate();
            String zone = (String) dash.gate.type.getSelectedItem();
            command("Processing " + plate + "…", () -> submitGate(plate, zone, arriving));
        } catch (IllegalArgumentException ex) {
            message(ex.getMessage(), true);
            dash.gate.plate.requestFocusInWindow();
        }
    }

    private void command(String title, Callable<String> action) {
        runTask(title, action, reply -> {
            message(reply, false);
            poll();
        });
    }

    private void save(boolean editing) {
        try {
            Choice draft = presets.draft(editing);
            runTask("Saving preset…", () -> saveChoice(draft), this::reloadChoices);
        } catch (IllegalArgumentException ex) {
            message(ex.getMessage(), true);
        }
    }

    private void reloadChoices(String preferred) {
        runTask("Loading presets…", this::readChoices, choices -> {
            dash.layouts.removeAllItems();
            choices.forEach(dash.layouts::addItem);
            choices.stream().filter(c -> c.key().equals(preferred)).findFirst()
                    .ifPresent(dash.layouts::setSelectedItem);
            presets.fill(choices, preferred);
            if (firstLoad && board != null && board.running()) dash.rememberLayout();
            firstLoad = false;
            message(choices.isEmpty() ? "Create a preset before starting a session." : "Presets loaded", false);
        });
    }

    private void loadHistory() {
        if (busy || polling) { pendingHistory = true; return; }
        SessionItem old = (SessionItem) history.sessions.getSelectedItem();
        history.clear("Loading sessions…");
        runTask("Reading history…", this::readSessions, items -> {
            loadingHistory = true;
            try {
                history.sessions.removeAllItems();
                items.forEach(history.sessions::addItem);
                if (old != null) items.stream().filter(i -> i.key().equals(old.key())).findFirst()
                        .ifPresent(history.sessions::setSelectedItem);
            } finally {
                loadingHistory = false;
            }
            loadVisits();
        });
    }

    private void loadVisits() {
        SessionItem session = (SessionItem) history.sessions.getSelectedItem();
        if (session == null) {
            history.clear("No sessions yet");
            message("No sessions yet", false);
            return;
        }
        history.clear("Loading visits…");
        runTask("Reading visits…", () -> readRows(session.key()), rows -> {
            history.showRows(rows);
            message("Session history loaded", false);
        });
    }

    private void chooseFile(boolean save) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(lastFile.toFile());
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV files", "csv"));
        int choice = save ? chooser.showSaveDialog(this) : chooser.showOpenDialog(this);
        if (choice != JFileChooser.APPROVE_OPTION) return;
        Path target = chooser.getSelectedFile().toPath();
        if (save) {
            SessionItem item = (SessionItem) history.sessions.getSelectedItem();
            runTask("Checking destination…", () -> !Files.notExists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS), exists -> {
                if (exists) {
                    message("File already exists. Choose a new CSV filename.", true);
                    return;
                }
                runTask("Exporting…", () -> {
                    writeCsv(item.key(), target);
                    return target;
                }, file -> { lastFile = file; message("Exported to " + file, false); });
            });
        } else {
            runTask("Reading preview…", () -> readCsv(target), lines -> {
                lastFile = target;
                message("Preview of " + target.getFileName(), false);
                history.showPreview(lines);
            });
        }
    }

    private boolean confirm(String text) {
        return JOptionPane.showConfirmDialog(this, text, "Smart Parking",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void requestClose(JFrame frame) {
        if (closing) return;
        if (busy || polling) {
            closeAfterWork = frame;
            message("Finishing the current request before closing…", false);
            return;
        }
        if (board == null || !board.canStart()) {
            refresh.stop();
            if (!confirm("Stop and close? Any open visits will remain unfinished.")) {
                refresh.start();
                return;
            }
            closing = true;
            runTask("Stopping before close…", () -> { finishSession(); return true; },
                    ok -> { refresh.stop(); frame.dispose(); });
        } else {
            refresh.stop();
            frame.dispose();
        }
    }

    private void message(String text, boolean error) {
        status.setForeground(error ? RED : MUTED);
        status.setText(text);
        status.setToolTipText(text);
    }

    private void render(Board b) {
        board = b;
        dash.render(b);
        enableActions();
    }

    private void enableActions() {
        boolean ready = !busy && !closing, running = ready && board != null && board.running();
        boolean idle = ready && board != null && board.canStart();
        dash.start.setEnabled(idle && dash.layouts.getSelectedItem() != null);
        dash.layouts.setEnabled(idle);
        dash.stop.setEnabled(running || (ready && board != null && board.state().equals("FAILED")));
        dash.automatic.setEnabled(running);
        dash.gate.enableGate(running);
        boolean selected = ready && presets.selected() != null;
        presets.update.setEnabled(selected);
        presets.delete.setEnabled(selected);
        presets.use.setEnabled(selected && idle);
        history.export.setEnabled(ready && history.sessions.getSelectedItem() != null);
        for (JComponent control : List.of(presets.create, presets.reload, presets.table,
                presets.name, presets.bikes, presets.cars, presets.evs,
                history.refresh, history.sessions, history.preview, lab.run)) control.setEnabled(ready);
    }

    // [U4 | SwingWorker] A timer skips pending reads. A user command waits for that
    // read to finish, never for a lock on the event dispatch thread.
    private Runnable afterPoll;
    private void poll() {
        if (busy || polling || closing) return;
        polling = true;
        worker(this::fetchBoard, this::render, true);
    }

    private <T> void runTask(String title, Callable<T> task, Consumer<T> success) {
        if (busy) return;
        busy = true;
        enableActions();
        message(title, false);
        Runnable start = () -> worker(task, success, false);
        if (polling) afterPoll = start;
        else start.run();
    }

    // [U5 | Generic method] Each callback gets exactly its worker's result type.
    private <T> void worker(Callable<T> task, Consumer<T> success, boolean readOnly) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return task.call(); }

            @Override protected void done() {
                if (readOnly) polling = false;
                else busy = false;
                try {
                    success.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    failure(ex);
                } catch (ExecutionException ex) {
                    failure(ex.getCause());
                } catch (RuntimeException ex) {
                    failure(ex);
                } finally {
                    enableActions();
                    if (readOnly && afterPoll != null) {
                        Runnable next = afterPoll;
                        afterPoll = null;
                        next.run();
                    } else if (!busy && !polling && !closing && closeAfterWork != null) {
                        JFrame target = closeAfterWork;
                        closeAfterWork = null;
                        requestClose(target);
                    } else if (!busy && !polling && !closing && pendingHistory) {
                        pendingHistory = false;
                        if (page == 1) loadHistory();
                    }
                }
            }
        }.execute();
    }

    private void failure(Throwable ex) {
        if (closing) refresh.start();
        closing = false;
        if (page == 1 && history.summary.getText().startsWith("Loading"))
            history.clear("Could not load history. Choose Refresh to retry.");
        String reason = ex.getMessage();
        message("Could not complete request: " + (reason == null ? ex.getClass().getSimpleName() : reason), true);
    }

    abstract Board fetchBoard() throws Exception;
    abstract void beginSession(Choice preset) throws Exception;
    abstract void finishSession() throws Exception;
    abstract void changeAuto(boolean on) throws Exception;
    abstract String submitGate(String plate, String zone, boolean arriving) throws Exception;
    abstract List<Choice> readChoices() throws Exception;
    abstract String saveChoice(Choice preset) throws Exception;
    abstract void removeChoice(String key) throws Exception;
    abstract List<SessionItem> readSessions() throws Exception;
    abstract Visits readRows(String key) throws Exception;
    abstract void writeCsv(String key, Path file) throws Exception;
    abstract List<String> readCsv(Path file) throws Exception;
    abstract Comparison compare() throws Exception;
}

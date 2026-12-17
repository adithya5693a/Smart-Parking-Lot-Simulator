package parking.ui;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import static parking.ui.Style.*;
import static parking.ui.ScreenData.Space;

final class LotMapPanel extends JPanel implements Scrollable {
    private static final int COLUMNS = 6, HEIGHT = 76;
    private final List<String> zones;
    private List<Space> spaces = List.of();
    private String empty = "Loading floor map…";

    LotMapPanel(List<String> zones) {
        this.zones = zones;
        setBackground(WHITE);
        getAccessibleContext().setAccessibleName("Parking spaces by zone");
    }

    void showBoard(ScreenData.Board board) {
        empty = board.canStart() ? "Start a session to see the floor map." : "No spaces configured.";
        if (!spaces.equals(board.spaces())) {
            spaces = board.spaces();
            getAccessibleContext().setAccessibleDescription(spaces.toString());
            revalidate();
        }
        repaint();
    }

    private List<Space> zone(String name) {
        return spaces.stream().filter(s -> s.zone().equals(name)).toList();
    }

    @Override public Dimension getPreferredSize() {
        int rows = 0;
        for (String name : zones) rows += (zone(name).size() + COLUMNS - 1) / COLUMNS;
        return new Dimension(610, rows * HEIGHT);
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D pen = smooth(g);
        int y = 0;
        int width = (getWidth() - 86) / COLUMNS;
        if (spaces.isEmpty()) {
            pen.setFont(font(14, false));
            pen.setColor(MUTED);
            pen.drawString(empty, 8, 38);
        }
        for (String name : zones) {
            List<Space> group = zone(name);
            if (group.isEmpty()) continue;
            pen.setColor(INK);
            pen.setFont(font(14, true));
            pen.drawString(UiFormats.label(name), 2, y + 34);
            pen.setColor(MUTED);
            pen.setFont(font(12, false));
            long free = group.stream().filter(s -> !s.occupied()).count();
            pen.drawString(free + " free", 2, y + 53);
            for (int i = 0; i < group.size(); i++) {
                drawSpace(pen, group.get(i), 86 + i % COLUMNS * width,
                        y + i / COLUMNS * HEIGHT + 6, width - 7);
            }
            y += ((group.size() + COLUMNS - 1) / COLUMNS) * HEIGHT;
        }
        pen.dispose();
    }

    private void drawSpace(Graphics2D g, Space space, int x, int y, int width) {
        boolean used = space.occupied();
        g.setColor(used ? new Color(0xE9EEFF) : new Color(0xE5F7F1));
        g.fillRoundRect(x, y, width, 68, 14, 14);
        g.setColor(used ? new Color(0xBCCDF8) : new Color(0xA7DFCF));
        g.drawRoundRect(x, y, width, 68, 14, 14);
        g.setColor(used ? BLUE : TEAL);
        g.setFont(font(13, true));
        g.drawString(space.number(), x+9, y+23);
        if (used) g.fillOval(x+width-18, y+14, 8, 8);
        else g.drawOval(x+width-18, y+14, 8, 8);
        String caption = used ? space.plate() : "Free";
        int size = 13;
        while (size > 8 && g.getFontMetrics(font(size, true)).stringWidth(caption) > width-8) size--;
        g.setFont(font(size, true));
        int textWidth = g.getFontMetrics().stringWidth(caption);
        Graphics2D line = (Graphics2D) g.create();
        line.translate(x+5, y+50);
        line.scale(Math.min(1.0, (width-10.0)/textWidth), 1);
        line.drawString(caption, 0, 0);
        line.dispose();
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int axis, int d) { return 20; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int axis, int d) { return HEIGHT * 2; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return getPreferredSize().height < getParent().getHeight(); }
}

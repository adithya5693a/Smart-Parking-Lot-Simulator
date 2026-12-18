package parking.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

final class Style {
    static final Color NAVY = new Color(0x11243B), INK = new Color(0x172C42),
            MUTED = new Color(0x53677B), TEAL = new Color(0x007566),
            BG = new Color(0xF0F4F8), LINE = new Color(0xDAE3EB),
            BLUE = new Color(0x3355AD), RED = new Color(0xB23B39),
            MINT = new Color(0x63E2C1), WHITE = Color.WHITE;

    private Style() {}

    static Font font(int size, boolean bold) {
        return new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size);
    }

    static JLabel label(String text, int size, Color ink) {
        JLabel l = new JLabel(text);
        l.setFont(font(size, size >= 15 || size <= 11));
        l.setForeground(ink);
        return l;
    }

    static JPanel box(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    static JPanel row(Component... components) {
        JPanel p = box(new FlowLayout(FlowLayout.LEFT, 6, 0));
        for (Component component : components) p.add(component);
        return p;
    }

    static JPanel card(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D pen = smooth(g);
                pen.setColor(WHITE);
                pen.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                pen.setColor(LINE);
                pen.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 18, 18);
                pen.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(14, 16, 14, 16));
        return p;
    }

    static Graphics2D smooth(Graphics g) {
        Graphics2D pen = (Graphics2D) g.create();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return pen;
    }

    static JButton button(String title, Color base) {
        JButton b = new JButton(title) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D pen = smooth(g);
                Color fill = isEnabled() ? getBackground() : new Color(0xE1E8EE);
                if (getModel().isPressed()) fill = fill.darker();
                else if (getModel().isRollover() && isEnabled()) fill = fill.brighter();
                pen.setColor(fill);
                pen.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                if (hasFocus()) {
                    pen.setColor(MINT);
                    pen.drawRoundRect(2, 2, getWidth()-5, getHeight()-5, 10, 10);
                }
                pen.setFont(getFont());
                pen.setColor(isEnabled() ? getForeground() : MUTED);
                FontMetrics fm = pen.getFontMetrics();
                pen.drawString(getText(), (getWidth()-fm.stringWidth(getText()))/2,
                        (getHeight()-fm.getHeight())/2 + fm.getAscent());
                pen.dispose();
            }
        };
        // Native button layout can ignore custom insets on macOS.
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setBackground(base);
        b.setForeground(WHITE);
        b.setFont(font(13, true));
        b.setBorder(new EmptyBorder(10, 15, 10, 15));
        b.setContentAreaFilled(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static JTextField field(String initial) {
        JTextField f = new JTextField(initial);
        f.setFont(font(14, false));
        f.setForeground(INK);
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                new EmptyBorder(8, 9, 8, 9)));
        return f;
    }

    static <T> JComboBox<T> combo() {
        JComboBox<T> c = new JComboBox<>();
        c.setBackground(WHITE);
        c.setFont(font(13, false));
        c.setForeground(INK);
        return c;
    }

    static JScrollPane scroll(Component component) {
        JScrollPane s = new JScrollPane(component);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.getViewport().setBackground(WHITE);
        s.getVerticalScrollBar().setUnitIncrement(22);
        return s;
    }

    static JTextArea output() {
        JTextArea a = new JTextArea();
        a.setFont(font(13, false));
        a.setEditable(false);
        a.setForeground(INK);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        return a;
    }

    static void lines(JTextArea a, java.util.List<String> items, String empty) {
        String text = items.isEmpty() ? empty : String.join("\n", items);
        if (!text.equals(a.getText())) {
            a.setText(text);
            a.setCaretPosition(0);
        }
    }

    static JTable table(String... columns) {
        JTable grid = new JTable(new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        });
        grid.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        grid.setFont(font(13, false));
        grid.setRowHeight(36);
        grid.setShowVerticalLines(false);
        grid.setGridColor(LINE);
        grid.setSelectionBackground(new Color(0xDFF2ED));
        grid.setSelectionForeground(TEAL);
        grid.setForeground(INK);
        grid.getTableHeader().setFont(font(12, true));
        grid.getTableHeader().setReorderingAllowed(false);
        grid.getTableHeader().setPreferredSize(new Dimension(0, 36));
        return grid;
    }
}

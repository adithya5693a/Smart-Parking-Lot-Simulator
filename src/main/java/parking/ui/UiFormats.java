package parking.ui;

import parking.api.SessionState;
import parking.api.VehicleType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Locale;

/**
 * Modern dark-mode design tokens, custom-painted rounded Swing components, and formatting helpers.
 */
public final class UiFormats {

    // Modern Slate / Midnight Palette
    public static final Color BG_APP = new Color(10, 14, 23);         // #0A0E17
    public static final Color BG_PANEL = new Color(17, 24, 39);       // #111827
    public static final Color BG_CARD = new Color(24, 33, 50);        // #182132
    public static final Color BG_INPUT = new Color(15, 23, 42);       // #0F172A
    public static final Color BORDER = new Color(45, 58, 82);         // #2D3A52
    public static final Color TEXT_PRIMARY = new Color(241, 245, 249);// #F1F5F9
    public static final Color TEXT_MUTED = new Color(148, 163, 184);  // #94A3B8

    public static final Color ACCENT = new Color(56, 189, 248);       // #38BDF8 Sky
    public static final Color PRIMARY = new Color(59, 130, 246);      // #3B82F6 Blue
    public static final Color FREE_SLOT = new Color(16, 185, 129);    // #10B981 Emerald
    public static final Color FREE_BG = new Color(6, 78, 59, 140);    // Subtle emerald tint
    public static final Color OCCUPIED_SLOT = new Color(239, 68, 68); // #EF4444 Rose/Red
    public static final Color OCCUPIED_BG = new Color(127, 29, 29, 150);
    public static final Color WARN_COLOR = new Color(245, 158, 11);   // #F59E0B Amber
    public static final Color DISABLED_BG = new Color(36, 46, 66);
    public static final Color DISABLED_FG = new Color(100, 116, 139);

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);

    private UiFormats() {
    }

    public static void applyGlobalLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        UIManager.put("Panel.background", BG_APP);
        UIManager.put("OptionPane.background", BG_PANEL);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("ScrollBar.background", BG_APP);
        UIManager.put("ScrollBar.thumb", BORDER);
        UIManager.put("ScrollBar.track", BG_APP);
        UIManager.put("ComboBox.background", BG_INPUT);
        UIManager.put("ComboBox.foreground", TEXT_PRIMARY);
        UIManager.put("ComboBox.selectionBackground", PRIMARY);
        UIManager.put("ComboBox.selectionForeground", Color.WHITE);
    }

    // [U3 | String operations & formatting]
    public static String formatInr(long paise) {
        long absPaise = Math.abs(paise);
        long rupees = absPaise / 100;
        long rem = absPaise % 100;
        String sign = paise < 0 ? "-" : "";
        return String.format(Locale.ROOT, "%s₹%d.%02d", sign, rupees, rem);
    }

    public static String normalizePlateForDisplay(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    public static String formatMinutes(long minutes) {
        if (minutes < 60) {
            return minutes + " min";
        }
        long hrs = minutes / 60;
        long mins = minutes % 60;
        return hrs + "h " + mins + "m";
    }

    public static String vehicleLabel(VehicleType type) {
        if (type == null) {
            return "-";
        }
        return switch (type) {
            case BIKE -> "Bike";
            case CAR -> "Car";
            case EV -> "EV";
        };
    }

    public static String stateLabel(SessionState state) {
        return state == null ? "UNKNOWN" : state.name();
    }

    public static JLabel sectionTitle(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(TEXT_PRIMARY);
        lbl.setFont(FONT_SECTION);
        return lbl;
    }

    public static void styleInput(JTextField field) {
        field.setBackground(BG_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(ACCENT);
        field.setFont(FONT_BODY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
    }

    public static void styleScrollPane(JScrollPane scroll) {
        scroll.setBorder(BorderFactory.createLineBorder(BORDER, 1));
        scroll.getViewport().setBackground(BG_INPUT);
        scroll.setBackground(BG_INPUT);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
    }

    public static void styleTable(JTable table) {
        table.setBackground(BG_INPUT);
        table.setForeground(TEXT_PRIMARY);
        table.setGridColor(BORDER);
        table.setRowHeight(28);
        table.setFont(FONT_BODY);
        table.setSelectionBackground(new Color(59, 130, 246, 90));
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.getTableHeader().setBackground(BG_CARD);
        table.getTableHeader().setForeground(TEXT_MUTED);
        table.getTableHeader().setFont(FONT_SMALL);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
    }

    public static Border cardPadding(int pad) {
        return BorderFactory.createEmptyBorder(pad, pad, pad, pad);
    }

    /**
     * Anti-aliased rounded card container.
     */
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color fillColor;
        private Color strokeColor;

        public RoundedPanel(int radius, Color fillColor, Color strokeColor) {
            this.radius = radius;
            this.fillColor = fillColor;
            this.strokeColor = strokeColor;
            setOpaque(false);
        }

        public RoundedPanel(LayoutManager layout, int radius, Color fillColor, Color strokeColor) {
            super(layout);
            this.radius = radius;
            this.fillColor = fillColor;
            this.strokeColor = strokeColor;
            setOpaque(false);
        }

        public void setCardColors(Color fill, Color stroke) {
            this.fillColor = fill;
            this.strokeColor = stroke;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
            if (strokeColor != null) {
                g2.setColor(strokeColor);
                g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Flat modern rounded button with hover and clear disabled states.
     */
    public static class ModernButton extends JButton {
        private final Color baseBg;
        private final Color baseFg;
        private final int radius = 10;
        private boolean hovered = false;

        public ModernButton(String text, Color bg, Color fg) {
            super(text);
            this.baseBg = bg;
            this.baseFg = fg;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(7, 14, 7, 14));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width + 8, Math.max(34, d.height));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = isEnabled() ? (hovered ? brighten(baseBg, 18) : baseBg) : DISABLED_BG;
            Color fg = isEnabled() ? baseFg : DISABLED_FG;
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();

            setForeground(fg);
            super.paintComponent(g);
        }
    }

    /**
     * Pill-style toggle button for auto traffic and navigation tabs.
     */
    public static class ModernToggle extends JToggleButton {
        private final Color activeBg;
        private final Color inactiveBg;
        private boolean hovered = false;

        public ModernToggle(String text, Color activeBg, Color inactiveBg) {
            super(text);
            this.activeBg = activeBg;
            this.inactiveBg = inactiveBg;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(7, 14, 7, 14));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width + 8, Math.max(34, d.height));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg;
            Color fg;
            if (!isEnabled()) {
                bg = DISABLED_BG;
                fg = DISABLED_FG;
            } else if (isSelected()) {
                bg = hovered ? brighten(activeBg, 15) : activeBg;
                fg = Color.WHITE;
            } else {
                bg = hovered ? brighten(inactiveBg, 15) : inactiveBg;
                fg = TEXT_PRIMARY;
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();

            setForeground(fg);
            super.paintComponent(g);
        }
    }

    private static Color brighten(Color c, int amount) {
        return new Color(
                Math.min(255, c.getRed() + amount),
                Math.min(255, c.getGreen() + amount),
                Math.min(255, c.getBlue() + amount),
                c.getAlpha()
        );
    }
}

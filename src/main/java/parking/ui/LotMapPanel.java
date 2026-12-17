package parking.ui;

import parking.api.SlotView;
import parking.api.Snapshot;
import parking.api.VehicleType;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Live visual floor map grouped by Bike, Car, and EV zones with rounded slot cards.
 */
public class LotMapPanel extends UiFormats.RoundedPanel {

    private final JPanel zonesContainer = new JPanel();
    private final JLabel emptyLabel = new JLabel("No active lot — click Start Session above to open the parking floor.");

    public LotMapPanel() {
        super(new BorderLayout(0, 10), 12, UiFormats.BG_PANEL, UiFormats.BORDER);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Live Floor Map");
        title.setForeground(UiFormats.TEXT_PRIMARY);
        title.setFont(UiFormats.FONT_TITLE);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        legend.setOpaque(false);
        legend.add(makeLegendChip("FREE", UiFormats.FREE_SLOT));
        legend.add(makeLegendChip("OCCUPIED", UiFormats.OCCUPIED_SLOT));

        header.add(title, BorderLayout.WEST);
        header.add(legend, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        zonesContainer.setBackground(UiFormats.BG_APP);

        emptyLabel.setForeground(UiFormats.TEXT_MUTED);
        emptyLabel.setFont(UiFormats.FONT_BODY);
        emptyLabel.setHorizontalAlignment(JLabel.CENTER);

        JScrollPane scroll = new JScrollPane(zonesContainer);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiFormats.BG_APP);
        add(scroll, BorderLayout.CENTER);
    }

    public void updateSnapshot(Snapshot snap) {
        zonesContainer.removeAll();
        List<SlotView> slots = snap.slots();
        if (slots.isEmpty()) {
            zonesContainer.setLayout(new BorderLayout());
            zonesContainer.add(emptyLabel, BorderLayout.CENTER);
        } else {
            zonesContainer.setLayout(new GridLayout(3, 1, 10, 10));
            zonesContainer.add(buildZonePanel("Bike Zone", "₹1.00/min", filterByType(slots, VehicleType.BIKE)));
            zonesContainer.add(buildZonePanel("Car Zone", "₹2.00/min", filterByType(slots, VehicleType.CAR)));
            zonesContainer.add(buildZonePanel("EV Zone", "₹3.00/min", filterByType(slots, VehicleType.EV)));
        }
        zonesContainer.revalidate();
        zonesContainer.repaint();
    }

    private List<SlotView> filterByType(List<SlotView> slots, VehicleType type) {
        List<SlotView> out = new ArrayList<>();
        for (SlotView s : slots) {
            if (s.type() == type) {
                out.add(s);
            }
        }
        return out;
    }

    private JPanel buildZonePanel(String title, String rate, List<SlotView> zoneSlots) {
        long occupied = zoneSlots.stream().filter(s -> !s.plate().isEmpty()).count();

        UiFormats.RoundedPanel zoneBox = new UiFormats.RoundedPanel(
                new BorderLayout(0, 8), 10, UiFormats.BG_INPUT, UiFormats.BORDER);
        zoneBox.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel zoneHeader = new JPanel(new BorderLayout());
        zoneHeader.setOpaque(false);
        JLabel left = new JLabel(title + "  ·  " + rate);
        left.setForeground(UiFormats.TEXT_PRIMARY);
        left.setFont(UiFormats.FONT_SECTION);
        JLabel right = new JLabel(occupied + " / " + zoneSlots.size() + " occupied");
        right.setForeground(UiFormats.TEXT_MUTED);
        right.setFont(UiFormats.FONT_SMALL);
        zoneHeader.add(left, BorderLayout.WEST);
        zoneHeader.add(right, BorderLayout.EAST);
        zoneBox.add(zoneHeader, BorderLayout.NORTH);

        JPanel grid = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        grid.setOpaque(false);
        for (SlotView slot : zoneSlots) {
            boolean isFree = slot.plate().isEmpty();
            Color fill = isFree ? UiFormats.FREE_BG : UiFormats.OCCUPIED_BG;
            Color stroke = isFree ? UiFormats.FREE_SLOT : UiFormats.OCCUPIED_SLOT;

            UiFormats.RoundedPanel card = new UiFormats.RoundedPanel(
                    new BorderLayout(2, 2), 10, fill, stroke);
            card.setPreferredSize(new Dimension(112, 60));
            card.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

            JLabel idLbl = new JLabel(slot.id(), JLabel.CENTER);
            idLbl.setForeground(UiFormats.TEXT_PRIMARY);
            idLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));

            JLabel plateLbl = new JLabel(isFree ? "FREE" : slot.plate(), JLabel.CENTER);
            plateLbl.setForeground(isFree ? UiFormats.FREE_SLOT : Color.WHITE);
            plateLbl.setFont(new Font("Consolas", Font.BOLD, 11));

            card.add(idLbl, BorderLayout.NORTH);
            card.add(plateLbl, BorderLayout.CENTER);
            grid.add(card);
        }
        zoneBox.add(grid, BorderLayout.CENTER);
        return zoneBox;
    }

    private static JPanel makeLegendChip(String text, Color color) {
        UiFormats.RoundedPanel chip = new UiFormats.RoundedPanel(
                new FlowLayout(FlowLayout.CENTER, 8, 3), 8, new Color(color.getRed(), color.getGreen(), color.getBlue(), 45), color);
        JLabel lbl = new JLabel(text);
        lbl.setForeground(color);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        chip.add(lbl);
        return chip;
    }
}

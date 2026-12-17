package parking.ui;

import parking.api.HistoryAccess;
import parking.api.Preset;
import parking.api.SessionInfo;
import parking.api.StoreException;
import parking.api.VehicleType;
import parking.api.Visit;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * In-memory fake HistoryAccess for Member 1 UI smoke testing.
 */
public class FakeHistoryAccess implements HistoryAccess {

    private final List<Preset> presets = new ArrayList<>();
    private final List<SessionInfo> sessions = new ArrayList<>();
    private final List<Visit> visits = new ArrayList<>();

    public FakeHistoryAccess() {
        presets.add(new Preset("default", "Demo Lot", 3, 6, 2));
        presets.add(new Preset("compact", "Compact Lot", 2, 3, 1));
        String sid = "demo-session-1";
        sessions.add(new SessionInfo(sid, "Demo Lot", Instant.now().minusSeconds(600).toString(), Instant.now().toString(), "CLOSED"));
        visits.add(new Visit("v1", sid, "KA01AB1234", VehicleType.CAR, "C01", 0, 3L, 600L));
        visits.add(new Visit("v2", sid, "KA02EV9999", VehicleType.EV, "E01", 1, null, null));
    }

    @Override
    public List<SessionInfo> listSessions() {
        return List.copyOf(sessions);
    }

    @Override
    public List<Visit> listVisits(String sessionId) throws StoreException {
        List<Visit> out = new ArrayList<>();
        for (Visit v : visits) {
            if (v.sessionId().equals(sessionId)) {
                out.add(v);
            }
        }
        return out;
    }

    @Override
    public List<Preset> listPresets() {
        return List.copyOf(presets);
    }

    @Override
    public Preset createPreset(Preset draft) {
        Preset created = new Preset(UUID.randomUUID().toString(), draft.name(), draft.bikes(), draft.cars(), draft.evs());
        presets.add(created);
        return created;
    }

    @Override
    public void updatePreset(Preset preset) throws StoreException {
        for (int i = 0; i < presets.size(); i++) {
            if (presets.get(i).id().equals(preset.id())) {
                presets.set(i, preset);
                return;
            }
        }
        throw new StoreException("Preset not found: " + preset.id());
    }

    @Override
    public void deletePreset(String id) throws StoreException {
        boolean removed = presets.removeIf(p -> p.id().equals(id));
        if (!removed) {
            throw new StoreException("Preset not found: " + id);
        }
    }

    @Override
    public void exportVisits(String sessionId, Path file) throws StoreException {
        try {
            List<String> lines = new ArrayList<>();
            lines.add("id,sessionId,plate,type,slotId,entryMinute,exitMinute,feePaise");
            for (Visit v : listVisits(sessionId)) {
                lines.add(String.join(",",
                        v.id(),
                        v.sessionId(),
                        v.plate(),
                        v.type().name(),
                        v.slotId(),
                        String.valueOf(v.entryMinute()),
                        v.exitMinute() == null ? "" : String.valueOf(v.exitMinute()),
                        v.feePaise() == null ? "" : String.valueOf(v.feePaise())
                ));
            }
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new StoreException("Export failed", ex);
        }
    }

    @Override
    public List<String> previewExport(Path file) throws StoreException {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new StoreException("Preview failed", ex);
        }
    }
}

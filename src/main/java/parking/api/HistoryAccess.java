package parking.api;

import java.nio.file.Path;
import java.util.List;

// [U2 | Interface methods]
public interface HistoryAccess {
    List<SessionInfo> listSessions() throws StoreException;
    List<Visit> listVisits(String sessionId) throws StoreException;
    List<Preset> listPresets() throws StoreException;
    Preset createPreset(Preset draft) throws StoreException;
    void updatePreset(Preset preset) throws StoreException;
    void deletePreset(String id) throws StoreException;
    void exportVisits(String sessionId, Path file) throws StoreException;
    List<String> previewExport(Path file) throws StoreException;
}

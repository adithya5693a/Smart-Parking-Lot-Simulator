package parking.api;

// [U2 | Interface methods]
public interface ParkingStore extends HistoryAccess {
    void initialize() throws StoreException;
    void beginSession(String id, Preset preset) throws StoreException;
    void insertVisit(Visit openVisit) throws StoreException;
    void closeVisit(Visit closedVisit) throws StoreException;
    void finishSession(String id) throws StoreException;
}

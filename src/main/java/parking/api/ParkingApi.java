package parking.api;

// [U2 | Interface methods]
public interface ParkingApi {
    void start(Preset preset) throws ParkingException;
    void stop() throws ParkingException;
    void setAuto(boolean enabled) throws ParkingException;
    Outcome arrive(String plate, VehicleType type) throws ParkingException;
    Outcome depart(String plate) throws ParkingException;
    Snapshot snapshot();
    RaceResult runRaceDemo() throws ParkingException;
}

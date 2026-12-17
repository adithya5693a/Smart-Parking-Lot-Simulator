package parking.data;

import parking.api.Preset;
import parking.api.StoreException;
import parking.api.Visit;

import java.nio.file.Path;

/** Validates values at the storage boundary before issuing SQL or file operations. */
public final class DataValidator {
    private DataValidator() {}

    public static Preset preset(Preset value, boolean idRequired) throws StoreException {
        if (value == null) {
            throw new StoreException("Preset is required");
        }
        String id = value.id();
        if (idRequired) {
            required(id, "Preset id");
        } else if (id == null) {
            throw new StoreException("Preset id cannot be null");
        }

        // [U3 | String trim, length, indexOf, and validation]
        if (value.name() == null) {
            throw new StoreException("Preset name is required");
        }
        String name = value.name().trim();
        if (name.isEmpty() || name.length() > 40 || name.indexOf('\n') >= 0 || name.indexOf('\r') >= 0) {
            throw new StoreException("Preset name must be 1 to 40 trimmed characters with no newline");
        }
        int bikes = value.bikes();
        int cars = value.cars();
        int evs = value.evs();
        if (bikes < 0 || bikes > 30 || cars < 0 || cars > 30 || evs < 0 || evs > 30) {
            throw new StoreException("Each preset capacity must be between 0 and 30");
        }
        int total = bikes + cars + evs;
        if (total < 1 || total > 60) {
            throw new StoreException("Total preset capacity must be between 1 and 60");
        }
        return new Preset(id, name, bikes, cars, evs);
    }

    public static void sessionId(String id) throws StoreException {
        required(id, "Session id");
    }

    public static void visit(Visit visit, boolean mustBeOpen) throws StoreException {
        if (visit == null) {
            throw new StoreException("Visit is required");
        }
        required(visit.id(), "Visit id");
        required(visit.sessionId(), "Visit session id");
        required(visit.plate(), "Visit plate");
        if (!visit.plate().matches("[A-Z0-9]{4,12}")) {
            throw new StoreException("Plate must contain 4 to 12 uppercase ASCII letters or digits");
        }
        if (visit.type() == null) {
            throw new StoreException("Visit vehicle type is required");
        }
        required(visit.slotId(), "Visit slot id");
        if (visit.entryMinute() < 0) {
            throw new StoreException("Entry minute cannot be negative");
        }
        if (mustBeOpen) {
            if (visit.exitMinute() != null || visit.feePaise() != null) {
                throw new StoreException("Only an open visit can be inserted");
            }
        } else {
            if (visit.exitMinute() == null || visit.feePaise() == null) {
                throw new StoreException("A closed visit needs an exit minute and fee");
            }
            if (visit.exitMinute() < visit.entryMinute() || visit.feePaise() < 0) {
                throw new StoreException("Visit exit minute or fee is invalid");
            }
        }
    }

    public static Path file(Path file) throws StoreException {
        if (file == null) {
            throw new StoreException("File path is required");
        }
        return file;
    }

    private static void required(String value, String label) throws StoreException {
        if (value == null || value.isBlank()) {
            throw new StoreException(label + " is required");
        }
    }
}

package parking.data;

import parking.api.Visit;
import parking.api.VehicleType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Prepared-statement operations for visit history. */
public final class VisitDao {
    private final SessionDao sessions = new SessionDao();

    public void insertOpen(Connection connection, Visit visit) throws SQLException {
        if (!sessions.isOpen(connection, visit.sessionId())) {
            throw new SQLException("Visit can only be inserted into an OPEN session");
        }
        String sql = "INSERT INTO visits(id, session_id, plate, vehicle_type, slot_id, entry_minute, exit_minute, fee_paise) "
                + "VALUES (?, ?, ?, ?, ?, ?, NULL, NULL)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, visit.id());
            statement.setString(2, visit.sessionId());
            statement.setString(3, visit.plate());
            statement.setString(4, visit.type().name());
            statement.setString(5, visit.slotId());
            statement.setLong(6, visit.entryMinute());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Visit insert did not create exactly one row");
            }
        }
    }

    public void close(Connection connection, Visit visit) throws SQLException {
        String sql = "UPDATE visits SET exit_minute = ?, fee_paise = ? "
                + "WHERE id = ? AND session_id = ? AND plate = ? AND vehicle_type = ? AND slot_id = ? "
                + "AND entry_minute = ? AND exit_minute IS NULL AND fee_paise IS NULL "
                + "AND EXISTS (SELECT 1 FROM sessions s WHERE s.id = visits.session_id AND s.status = 'OPEN')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, visit.exitMinute());
            statement.setLong(2, visit.feePaise());
            statement.setString(3, visit.id());
            statement.setString(4, visit.sessionId());
            statement.setString(5, visit.plate());
            statement.setString(6, visit.type().name());
            statement.setString(7, visit.slotId());
            statement.setLong(8, visit.entryMinute());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Visit identity does not match an open visit in an OPEN session");
            }
        }
    }

    public List<Visit> findBySession(Connection connection, String sessionId) throws SQLException {
        String sql = "SELECT id, session_id, plate, vehicle_type, slot_id, entry_minute, exit_minute, fee_paise "
                + "FROM visits WHERE session_id = ? ORDER BY entry_minute ASC, id ASC";
        List<Visit> visits = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sessionId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    visits.add(read(rows));
                }
            }
        }
        return List.copyOf(visits);
    }

    private static Visit read(ResultSet rows) throws SQLException {
        Long exitMinute = nullableLong(rows, "exit_minute");
        Long feePaise = nullableLong(rows, "fee_paise");
        // [U5 | Enum valueOf conversion]
        try {
            return new Visit(rows.getString("id"), rows.getString("session_id"), rows.getString("plate"),
                    VehicleType.valueOf(rows.getString("vehicle_type")), rows.getString("slot_id"),
                    rows.getLong("entry_minute"), exitMinute, feePaise);
        } catch (IllegalArgumentException error) {
            throw new SQLException("Database contains an unknown vehicle type", error);
        }
    }

    private static Long nullableLong(ResultSet rows, String column) throws SQLException {
        long value = rows.getLong(column);
        return rows.wasNull() ? null : value;
    }
}

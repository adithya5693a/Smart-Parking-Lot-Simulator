package parking.data;

import parking.api.Preset;
import parking.api.SessionInfo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Prepared-statement operations for persistent parking sessions. */
public final class SessionDao {
    public void insert(Connection connection, String id, Preset preset) throws SQLException {
        String sql = "INSERT INTO sessions(id, preset_name, bikes, cars, evs, started_at, ended_at, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, NULL, 'OPEN')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            statement.setString(2, preset.name());
            statement.setInt(3, preset.bikes());
            statement.setInt(4, preset.cars());
            statement.setInt(5, preset.evs());
            statement.setString(6, Instant.now().toString());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Session insert did not create exactly one row");
            }
        }
    }

    public boolean exists(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM sessions WHERE id = ?")) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public boolean isOpen(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT status FROM sessions WHERE id = ?")) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && "OPEN".equals(rows.getString("status"));
            }
        }
    }

    public List<SessionInfo> findAll(Connection connection) throws SQLException {
        String sql = "SELECT id, preset_name, started_at, ended_at, status FROM sessions "
                + "ORDER BY started_at DESC, id DESC";
        List<SessionInfo> sessions = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                String endedAt = rows.getString("ended_at");
                sessions.add(new SessionInfo(rows.getString("id"), rows.getString("preset_name"),
                        rows.getString("started_at"), endedAt == null ? "" : endedAt,
                        rows.getString("status")));
            }
        }
        return List.copyOf(sessions);
    }

    public void finish(Connection connection, String id) throws SQLException {
        String sql = "UPDATE sessions SET status = 'CLOSED', ended_at = ? WHERE id = ? AND status = 'OPEN'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, Instant.now().toString());
            statement.setString(2, id);
            if (statement.executeUpdate() == 1) {
                return;
            }
        }

        try (PreparedStatement statement = connection.prepareStatement("SELECT status FROM sessions WHERE id = ?")) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next() && "CLOSED".equals(rows.getString("status"))) {
                    return;
                }
            }
        }
        throw new SQLException("Session does not exist or is not closable: " + id);
    }
}

package parking.data;

import parking.api.Preset;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// [U2 | Interface implementation]
/** Prepared-statement CRUD for capacity presets. */
public final class PresetDao implements Repository<Preset, String> {
    @Override
    public Preset insert(Connection connection, Preset preset) throws SQLException {
        String sql = "INSERT INTO presets(id, name, bikes, cars, evs) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, preset.id());
            statement.setString(2, preset.name());
            statement.setInt(3, preset.bikes());
            statement.setInt(4, preset.cars());
            statement.setInt(5, preset.evs());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Preset insert did not create exactly one row");
            }
            return preset;
        }
    }

    @Override
    public Optional<Preset> findById(Connection connection, String id) throws SQLException {
        String sql = "SELECT id, name, bikes, cars, evs FROM presets WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(read(rows)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Preset> findAll(Connection connection) throws SQLException {
        // [U5 | ArrayList and immutable List copy]
        String sql = "SELECT id, name, bikes, cars, evs FROM presets ORDER BY name ASC, id ASC";
        List<Preset> presets = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                presets.add(read(rows));
            }
        }
        return List.copyOf(presets);
    }

    @Override
    public boolean update(Connection connection, Preset preset) throws SQLException {
        String sql = "UPDATE presets SET name = ?, bikes = ?, cars = ?, evs = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, preset.name());
            statement.setInt(2, preset.bikes());
            statement.setInt(3, preset.cars());
            statement.setInt(4, preset.evs());
            statement.setString(5, preset.id());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean deleteById(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM presets WHERE id = ?")) {
            statement.setString(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private static Preset read(ResultSet rows) throws SQLException {
        return new Preset(rows.getString("id"), rows.getString("name"), rows.getInt("bikes"),
                rows.getInt("cars"), rows.getInt("evs"));
    }
}

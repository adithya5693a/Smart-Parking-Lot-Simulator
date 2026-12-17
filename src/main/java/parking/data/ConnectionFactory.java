package parking.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/** Opens a short-lived, configured SQLite connection for one store operation. */
public final class ConnectionFactory {
    private ConnectionFactory() {}

    public static Connection open(Path databaseFile) throws IOException, SQLException {
        Objects.requireNonNull(databaseFile, "databaseFile");
        Path absolutePath = databaseFile.toAbsolutePath().normalize();
        Path parent = absolutePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        String jdbcPath = absolutePath.toString().replace('\\', '/');
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + jdbcPath);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
            return connection;
        } catch (SQLException error) {
            try {
                connection.close();
            } catch (SQLException closeError) {
                error.addSuppressed(closeError);
            }
            throw error;
        }
    }
}

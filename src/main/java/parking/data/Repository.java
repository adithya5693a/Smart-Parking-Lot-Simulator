package parking.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

// [U2 | Packages, imports, interface methods]
// [U5 | Generic interface with two type parameters]
/** Generic CRUD operations for a JDBC-backed entity repository. */
public interface Repository<T, K> {
    T insert(Connection connection, T entity) throws SQLException;
    Optional<T> findById(Connection connection, K id) throws SQLException;
    List<T> findAll(Connection connection) throws SQLException;
    boolean update(Connection connection, T entity) throws SQLException;
    boolean deleteById(Connection connection, K id) throws SQLException;
}

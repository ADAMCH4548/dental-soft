package ma.dentalPro.repository.jdbc;

import ma.dentalPro.shared.RepositoryException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Small query/update helpers on top of JdbcUtil. */
public final class Jdbc {

    @FunctionalInterface
    public interface Mapper<T> { T map(ResultSet rs) throws SQLException; }

    private Jdbc() {}

    public static <T> List<T> query(Connection c, Mapper<T> mapper, String sql, Object... params) {
        try (var st = JdbcUtil.prepareStatement(c, sql, false, params); var rs = st.executeQuery()) {
            var result = new ArrayList<T>();
            while (rs.next()) result.add(mapper.map(rs));
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur de lecture dans la base de données.", e);
        }
    }

    public static int update(Connection c, String sql, Object... params) {
        try (var st = JdbcUtil.prepareStatement(c, sql, false, params)) {
            return st.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Erreur d'écriture dans la base de données.", e);
        }
    }

    public static long insert(Connection c, String sql, Object... params) {
        try (var st = JdbcUtil.prepareStatement(c, sql, true, params)) {
            st.executeUpdate();
            try (var keys = st.getGeneratedKeys()) {
                if (!keys.next()) throw new RepositoryException("Aucun identifiant retourné par la base.");
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur d'écriture dans la base de données.", e);
        }
    }

    /** getLong that keeps NULL as null. */
    public static Long nullableLong(ResultSet rs, String column) throws SQLException {
        var value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }
}

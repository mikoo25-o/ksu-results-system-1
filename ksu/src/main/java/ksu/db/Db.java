package ksu.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Thin JDBC helper. All queries are parameterised. */
public final class Db {
    private static final Properties P = new Properties();
    static {
        try (InputStream in = Db.class.getResourceAsStream("/db.properties")) {
            if (in != null) P.load(in);
        } catch (IOException ignored) { }
    }
    private Db() {}

    public interface TxWork<T> { T run(Connection c) throws SQLException; }

    public static Connection conn() throws SQLException {
        return DriverManager.getConnection(
                P.getProperty("url", "jdbc:mysql://localhost:3306/ksu_results?useSSL=false&allowPublicKeyRetrieval=true"),
                P.getProperty("user", "root"), P.getProperty("password", ""));
    }

    public static List<Object[]> rows(String sql, Object... p) {
        try (Connection c = conn()) { return rows(c, sql, p); }
        catch (SQLException e) { throw new DbException(e); }
    }

    public static List<Object[]> rows(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                int n = rs.getMetaData().getColumnCount();
                List<Object[]> out = new ArrayList<>();
                while (rs.next()) {
                    Object[] r = new Object[n];
                    for (int i = 0; i < n; i++) r[i] = rs.getObject(i + 1);
                    out.add(r);
                }
                return out;
            }
        }
    }

    public static Object scalar(String sql, Object... p) {
        List<Object[]> r = rows(sql, p);
        return r.isEmpty() ? null : r.get(0)[0];
    }

    public static int count(String sql, Object... p) {
        Object o = scalar(sql, p);
        return o == null ? 0 : ((Number) o).intValue();
    }

    public static int update(String sql, Object... p) {
        try (Connection c = conn()) { return update(c, sql, p); }
        catch (SQLException e) { throw new DbException(e); }
    }

    public static int update(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            return ps.executeUpdate();
        }
    }

    public static <T> T inTx(TxWork<T> work) {
        try (Connection c = conn()) {
            c.setAutoCommit(false);
            try {
                T r = work.run(c);
                c.commit();
                return r;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    private static void bind(PreparedStatement ps, Object[] p) throws SQLException {
        for (int i = 0; i < p.length; i++) {
            Object v = p[i];
            if (v instanceof LocalDate d) ps.setDate(i + 1, Date.valueOf(d));
            else if (v instanceof LocalTime t) ps.setTime(i + 1, Time.valueOf(t));
            else ps.setObject(i + 1, v);
        }
    }
}

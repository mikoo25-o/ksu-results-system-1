package ksu.db;

import java.sql.SQLException;

public class DbException extends RuntimeException {
    public DbException(SQLException e) { super(friendly(e), e); }

    private static String friendly(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        String msg = e.getMessage() == null ? "" : e.getMessage();
        if (state.startsWith("08") || msg.contains("Communications link failure"))
            return "Cannot connect to the MySQL database. Check that MySQL is running and that db.properties is correct.";
        switch (e.getErrorCode()) {
            case 1062: return "That record already exists.";
            case 1452: return "A referenced record does not exist (for example, the student is not registered for that unit).";
            case 3819: case 4025: return "A value is outside the allowed range.";
            case 1451: return "This record is in use by other records and cannot be removed.";
            case 1049: return "Database 'ksu_results' was not found. Run db/schema.sql first.";
            default: return "Database error: " + msg;
        }
    }
}

package ksu.model;

/** The signed-in user. Every Dao method derives the acting identity from here, never from UI input. */
public final class Session {
    public record User(int userId, String username, String role, String refId, String fullName) {}
    private static User current;
    private Session() {}

    public static void set(User u) { current = u; }
    public static User user() { return current; }
    public static void clear() { current = null; }

    /** Ensures the signed-in user has the given role; returns their staff/student id (null for admin). */
    public static String require(String role) {
        if (current == null || !current.role().equals(role))
            throw new SecurityException("Access denied: this action requires the " + role + " role.");
        return current.refId();
    }
}

package ksu.model;

/** A combo-box entry: an id (String or Integer) plus a display label. */
public record Item(Object id, String label) {
    @Override public String toString() { return label; }
    public int intId() { return ((Number) id).intValue(); }
    public String strId() { return String.valueOf(id); }
}

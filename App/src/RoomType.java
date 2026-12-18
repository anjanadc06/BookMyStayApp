/** The kinds of rooms the hotel offers (UC2). */
public enum RoomType {
    SINGLE("Single", "S", 5, 2000),
    DOUBLE("Double", "D", 3, 3500),
    SUITE("Suite", "SU", 2, 7000);

    private final String label;
    private final String prefix;
    private final int totalRooms;
    private final double pricePerNight;

    RoomType(String label, String prefix, int totalRooms, double pricePerNight) {
        this.label = label;
        this.prefix = prefix;
        this.totalRooms = totalRooms;
        this.pricePerNight = pricePerNight;
    }

    public String getLabel() { return label; }
    public String getPrefix() { return prefix; }
    public int getTotalRooms() { return totalRooms; }
    public double getPricePerNight() { return pricePerNight; }

    /** Case-insensitive lookup by label ("single", "Suite"...). Returns null if unknown. */
    public static RoomType parse(String name) {
        if (name == null) return null;
        for (RoomType t : values()) {
            if (t.label.equalsIgnoreCase(name.trim()) || t.name().equalsIgnoreCase(name.trim())) {
                return t;
            }
        }
        return null;
    }
}

import java.io.Serializable;

/** An optional paid service attached to a reservation (UC7). */
public record AddOnService(String name, double cost) implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final AddOnService BREAKFAST = new AddOnService("Breakfast", 500);
    public static final AddOnService AIRPORT_PICKUP = new AddOnService("Airport Pickup", 800);
    public static final AddOnService SPA = new AddOnService("Spa Access", 1500);

    @Override
    public String toString() {
        return name + " (Rs." + cost + ")";
    }
}

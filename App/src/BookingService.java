import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Core booking logic: validation (UC9), allocation (UC6), add-ons (UC7),
 * history (UC8), cancellation with rollback (UC10). Every public method is
 * synchronized so concurrent guests cannot overbook (UC11).
 * The whole object is Serializable so it can be saved and restored (UC12).
 */
public class BookingService implements Serializable {
    private static final long serialVersionUID = 1L;


    private final RoomInventory inventory = new RoomInventory();
    private final Map<String, Reservation> reservations = new LinkedHashMap<>();
    private final List<String> history = new ArrayList<>();
    private int nextId = 1001;

    public synchronized Reservation book(String guestName, RoomType type) throws InvalidBookingException {
        if (guestName == null || guestName.isBlank()) {
            throw new InvalidBookingException("Guest name is required.");
        }
        if (type == null) {
            throw new InvalidBookingException("Invalid room type selected.");
        }
        String roomId = inventory.allocate(type);
        if (roomId == null) {
            throw new InvalidBookingException("No " + type.getLabel() + " rooms available.");
        }
        Reservation r = new Reservation("B" + nextId++, guestName.trim(), type, roomId);
        reservations.put(r.getId(), r);
        history.add("BOOKED    " + r.getId() + " " + r.getGuestName() + " -> " + roomId);
        return r;
    }

    public Reservation book(String guestName, String roomTypeName) throws InvalidBookingException {
        return book(guestName, RoomType.parse(roomTypeName));
    }

    public synchronized Reservation cancel(String reservationId) throws InvalidBookingException {
        Reservation r = reservations.get(reservationId);
        if (r == null) {
            throw new InvalidBookingException("Reservation " + reservationId + " does not exist.");
        }
        if (!r.isActive()) {
            throw new InvalidBookingException("Reservation " + reservationId + " is already cancelled.");
        }
        r.cancel();
        inventory.release(r.getRoomType(), r.getRoomId());
        history.add("CANCELLED " + r.getId() + " " + r.getGuestName() + " (released " + r.getRoomId() + ")");
        return r;
    }

    public synchronized void addService(String reservationId, AddOnService service) throws InvalidBookingException {
        Reservation r = reservations.get(reservationId);
        if (r == null || !r.isActive()) {
            throw new InvalidBookingException("No active reservation " + reservationId + ".");
        }
        r.addService(service);
        history.add("ADD-ON    " + r.getId() + " " + service.name());
    }

    public synchronized int available(RoomType type) {
        return inventory.available(type);
    }

    public synchronized Reservation getReservation(String id) {
        return reservations.get(id);
    }

    public synchronized List<Reservation> getReservations() {
        return new ArrayList<>(reservations.values());
    }

    public synchronized List<String> getHistory() {
        return new ArrayList<>(history);
    }

    public synchronized void printInventory() {
        System.out.println("Inventory:");
        for (Map.Entry<RoomType, Integer> e : inventory.snapshot().entrySet()) {
            System.out.println("  " + e.getKey().getLabel() + " : " + e.getValue()
                    + " / " + e.getKey().getTotalRooms());
        }
    }

    public synchronized void printReport() {
        System.out.println("Reservations:");
        if (reservations.isEmpty()) System.out.println("  (none)");
        for (Reservation r : reservations.values()) {
            System.out.println("  " + r + " | total Rs." + r.totalCost());
        }
        System.out.println("History:");
        for (String h : history) System.out.println("  " + h);
    }
}

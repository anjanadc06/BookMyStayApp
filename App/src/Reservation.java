import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** A confirmed (or later cancelled) booking with its allocated room (UC6). */
public class Reservation implements Serializable {
    private static final long serialVersionUID = 1L;


    public enum Status { CONFIRMED, CANCELLED }

    private final String id;
    private final String guestName;
    private final RoomType roomType;
    private final String roomId;
    private Status status = Status.CONFIRMED;
    private final List<AddOnService> addOns = new ArrayList<>();

    public Reservation(String id, String guestName, RoomType roomType, String roomId) {
        this.id = id;
        this.guestName = guestName;
        this.roomType = roomType;
        this.roomId = roomId;
    }

    public String getId() { return id; }
    public String getGuestName() { return guestName; }
    public RoomType getRoomType() { return roomType; }
    public String getRoomId() { return roomId; }
    public Status getStatus() { return status; }
    public boolean isActive() { return status == Status.CONFIRMED; }
    public List<AddOnService> getAddOns() { return new ArrayList<>(addOns); }

    void cancel() { status = Status.CANCELLED; }
    void addService(AddOnService service) { addOns.add(service); }

    /** One night's room rate plus all add-ons. */
    public double totalCost() {
        double total = roomType.getPricePerNight();
        for (AddOnService s : addOns) total += s.cost();
        return total;
    }

    @Override
    public String toString() {
        return id + " | " + guestName + " | " + roomType.getLabel() + " | room " + roomId + " | " + status;
    }
}

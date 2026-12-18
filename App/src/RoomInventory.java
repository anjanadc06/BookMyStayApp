import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single source of truth for room availability (UC3).
 * Each room type holds a deque of FREE room IDs, so a room can never be
 * allocated twice, and a cancelled room goes straight back for reuse.
 * Not thread-safe on its own: always used through BookingService, whose
 * methods are synchronized.
 */
public class RoomInventory implements Serializable {
    private static final long serialVersionUID = 1L;


    private final Map<RoomType, Deque<String>> freeRooms = new LinkedHashMap<>();

    public RoomInventory() {
        for (RoomType type : RoomType.values()) {
            Deque<String> ids = new ArrayDeque<>();
            for (int i = 0; i < type.getTotalRooms(); i++) {
                ids.addLast(type.getPrefix() + "-" + (101 + i));
            }
            freeRooms.put(type, ids);
        }
    }

    public int available(RoomType type) {
        return freeRooms.get(type).size();
    }

    /** Takes a free room of this type, or returns null if none is left. */
    public String allocate(RoomType type) {
        return freeRooms.get(type).pollFirst();
    }

    /** Puts a room back (cancellation rollback, UC10). */
    public void release(RoomType type, String roomId) {
        freeRooms.get(type).addFirst(roomId);
    }

    public Map<RoomType, Integer> snapshot() {
        Map<RoomType, Integer> copy = new LinkedHashMap<>();
        for (RoomType t : freeRooms.keySet()) copy.put(t, available(t));
        return copy;
    }
}

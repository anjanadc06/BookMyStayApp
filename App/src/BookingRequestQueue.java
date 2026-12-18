import java.util.LinkedList;
import java.util.Queue;

/** First-come-first-served queue of booking requests (UC5). */
public class BookingRequestQueue {

    private final Queue<BookingRequest> queue = new LinkedList<>();

    public void add(BookingRequest request) {
        queue.offer(request);
    }

    public int size() {
        return queue.size();
    }

    /** Processes every request in arrival order and returns how many were confirmed. */
    public int processAll(BookingService service) {
        int confirmed = 0;
        while (!queue.isEmpty()) {
            BookingRequest req = queue.poll();
            try {
                Reservation r = service.book(req.guestName(), req.roomType());
                System.out.println("  Confirmed: " + r);
                confirmed++;
            } catch (InvalidBookingException e) {
                System.out.println("  Rejected " + req.guestName() + ": " + e.getMessage());
            }
        }
        return confirmed;
    }
}

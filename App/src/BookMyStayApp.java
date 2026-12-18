import java.util.Scanner;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Entry point.
 *   java -cp out BookMyStayApp           interactive menu (state is saved between runs)
 *   java -cp out BookMyStayApp --demo    scripted demo of every use case, UC1 to UC12
 */
public class BookMyStayApp {

    private static final String DEMO_FILE = "demo_state.dat";

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--demo")) {
            runDemo();
            return;
        }
        BookingService hotel = PersistenceService.load(PersistenceService.DEFAULT_FILE);
        if (hotel == null) {
            hotel = new BookingService();
        } else {
            System.out.println("Restored saved data: " + hotel.getReservations().size()
                    + " reservation(s).");
        }
        new ConsoleMenu(hotel, new Scanner(System.in), PersistenceService.DEFAULT_FILE).run();
    }

    private static void runDemo() throws Exception {
        System.out.println("Welcome to Book My Stay - Hotel Booking System (v12)\n");   // UC1

        BookingService hotel = new BookingService();

        section("UC2-4: Room types and availability");
        for (RoomType t : RoomType.values()) {
            System.out.println("  " + t.getLabel() + ": Rs." + t.getPricePerNight() + "/night");
        }
        hotel.printInventory();

        section("UC5-6: Queued requests, confirmed in order");
        BookingRequestQueue queue = new BookingRequestQueue();
        queue.add(new BookingRequest("Alice", RoomType.SINGLE));
        queue.add(new BookingRequest("Bob", RoomType.DOUBLE));
        queue.add(new BookingRequest("Charlie", RoomType.SUITE));
        queue.processAll(hotel);

        section("UC7: Add-on services");
        hotel.addService("B1001", AddOnService.BREAKFAST);
        hotel.addService("B1001", AddOnService.AIRPORT_PICKUP);
        System.out.println("  B1001 total: Rs." + hotel.getReservation("B1001").totalCost());

        section("UC9: Validation and error handling");
        attempt(hotel, "Dave", "Deluxe");
        attempt(hotel, "  ", "Single");
        attempt(hotel, "Erin", "Suite");
        attempt(hotel, "Frank", "Suite");   // only 2 suites exist

        section("UC10: Cancellation and rollback");
        cancel(hotel, "B1001");
        cancel(hotel, "B1001");   // already cancelled
        cancel(hotel, "B9999");   // unknown
        hotel.printInventory();

        section("UC8: Booking history and report");
        hotel.printReport();

        section("UC12: Save and restore");
        PersistenceService.save(hotel, DEMO_FILE);
        BookingService restored = PersistenceService.load(DEMO_FILE);
        System.out.println("  Restored " + restored.getReservations().size() + " reservations, "
                + restored.getHistory().size() + " history entries.");
        restored.printInventory();

        section("UC11: 10 guests race for the last Single rooms (5 exist)");
        BookingService busy = new BookingService();
        AtomicInteger ok = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch go = new CountDownLatch(1);
        for (int i = 1; i <= 10; i++) {
            final String guest = "Guest-" + i;
            pool.submit(() -> {
                try {
                    go.await();
                    busy.book(guest, RoomType.SINGLE);
                    ok.incrementAndGet();
                } catch (InvalidBookingException | InterruptedException ignored) { }
            });
        }
        go.countDown();
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);
        System.out.println("  Successful bookings: " + ok.get() + " (expected 5)");
        busy.printInventory();
    }

    private static void section(String title) {
        System.out.println("\n--- " + title + " ---");
    }

    private static void attempt(BookingService s, String guest, String type) {
        try {
            System.out.println("  Booked: " + s.book(guest, type));
        } catch (InvalidBookingException e) {
            System.out.println("  Booking failed: " + e.getMessage());
        }
    }

    private static void cancel(BookingService s, String id) {
        try {
            System.out.println("  Cancelled: " + s.cancel(id));
        } catch (InvalidBookingException e) {
            System.out.println("  Cancellation failed: " + e.getMessage());
        }
    }
}

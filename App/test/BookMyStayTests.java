import java.util.*;
import java.util.concurrent.*;

/** Dependency-free tests. Run: java -cp out BookMyStayTests (exit code 1 on failure). */
public class BookMyStayTests {

    private static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        bookingReducesInventory();
        validationRejectsBadInput();
        soldOutIsRejected();
        cancellationRestoresRoomAndReusesId();
        badCancellationsRejected();
        addOnsAddToTotal();
        queueIsFirstComeFirstServed();
        persistenceRoundTrip();
        corruptFileStartsFresh();
        concurrentBookingNeverOverbooks();
        menuWorksEndToEnd();
        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (ok) passed++; else failed++;
    }

    static boolean throwsInvalid(Callable<?> c) {
        try { c.call(); return false; } catch (InvalidBookingException e) { return true; } catch (Exception e) { return false; }
    }

    static void bookingReducesInventory() throws Exception {
        BookingService s = new BookingService();
        s.book("Alice", RoomType.DOUBLE);
        check("booking reduces Double from 3 to 2", s.available(RoomType.DOUBLE) == 2);
    }

    static void validationRejectsBadInput() {
        BookingService s = new BookingService();
        check("unknown room type rejected", throwsInvalid(() -> s.book("A", "Deluxe")));
        check("blank guest name rejected", throwsInvalid(() -> s.book("  ", RoomType.SINGLE)));
        check("null guest name rejected", throwsInvalid(() -> s.book(null, RoomType.SINGLE)));
        check("failed bookings leave inventory untouched", s.available(RoomType.SINGLE) == 5);
    }

    static void soldOutIsRejected() throws Exception {
        BookingService s = new BookingService();
        s.book("A", RoomType.SUITE);
        s.book("B", RoomType.SUITE);
        check("third Suite rejected (only 2)", throwsInvalid(() -> s.book("C", RoomType.SUITE)));
        check("inventory never goes negative", s.available(RoomType.SUITE) == 0);
    }

    static void cancellationRestoresRoomAndReusesId() throws Exception {
        BookingService s = new BookingService();
        Reservation r = s.book("Alice", RoomType.SINGLE);
        s.cancel(r.getId());
        check("cancel restores availability", s.available(RoomType.SINGLE) == 5);
        check("cancelled reservation marked CANCELLED", r.getStatus() == Reservation.Status.CANCELLED);
        Reservation next = s.book("Bob", RoomType.SINGLE);
        check("freed room is reused", next.getRoomId().equals(r.getRoomId()));
    }

    static void badCancellationsRejected() throws Exception {
        BookingService s = new BookingService();
        Reservation r = s.book("Alice", RoomType.SINGLE);
        s.cancel(r.getId());
        check("double cancel rejected", throwsInvalid(() -> s.cancel(r.getId())));
        check("unknown reservation cancel rejected", throwsInvalid(() -> s.cancel("B9999")));
        check("double cancel does not add a room", s.available(RoomType.SINGLE) == 5);
    }

    static void addOnsAddToTotal() throws Exception {
        BookingService s = new BookingService();
        Reservation r = s.book("Alice", RoomType.SINGLE);
        s.addService(r.getId(), AddOnService.BREAKFAST);
        s.addService(r.getId(), AddOnService.SPA);
        check("total = room rate + add-ons", r.totalCost() == 2000 + 500 + 1500);
        check("add-on on unknown reservation rejected",
                throwsInvalid(() -> { s.addService("B9999", AddOnService.SPA); return null; }));
    }

    static void queueIsFirstComeFirstServed() {
        BookingService s = new BookingService();
        BookingRequestQueue q = new BookingRequestQueue();
        q.add(new BookingRequest("First", RoomType.SUITE));
        q.add(new BookingRequest("Second", RoomType.SUITE));
        q.add(new BookingRequest("Third", RoomType.SUITE));
        int confirmed = q.processAll(s);
        List<Reservation> all = s.getReservations();
        check("queue confirms 2 of 3 Suite requests", confirmed == 2);
        check("earliest requests win", all.get(0).getGuestName().equals("First")
                && all.get(1).getGuestName().equals("Second"));
    }

    static void persistenceRoundTrip() throws Exception {
        BookingService s = new BookingService();
        Reservation r = s.book("Alice", RoomType.DOUBLE);
        s.addService(r.getId(), AddOnService.BREAKFAST);
        String file = "test_state.dat";
        PersistenceService.save(s, file);
        BookingService back = PersistenceService.load(file);
        new java.io.File(file).delete();
        check("restored service is not null", back != null);
        check("restored inventory matches", back.available(RoomType.DOUBLE) == 2);
        check("restored reservation and add-on match",
                back.getReservation(r.getId()).totalCost() == 3500 + 500);
        check("restored history matches", back.getHistory().size() == s.getHistory().size());
        Reservation next = back.book("Bob", RoomType.DOUBLE);
        check("IDs continue after restore (no duplicates)", !next.getId().equals(r.getId()));
    }

    static void corruptFileStartsFresh() throws Exception {
        String file = "corrupt_state.dat";
        java.nio.file.Files.writeString(java.nio.file.Path.of(file), "not a real save file");
        BookingService back = PersistenceService.load(file);
        new java.io.File(file).delete();
        check("corrupted file returns null instead of crashing", back == null);
        check("missing file returns null", PersistenceService.load("does_not_exist.dat") == null);
    }

    static void concurrentBookingNeverOverbooks() throws Exception {
        BookingService s = new BookingService();
        int guests = 50;
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch go = new CountDownLatch(1);
        Set<String> roomIds = ConcurrentHashMap.newKeySet();
        java.util.concurrent.atomic.AtomicInteger ok = new java.util.concurrent.atomic.AtomicInteger();
        for (int i = 0; i < guests; i++) {
            final String g = "G" + i;
            pool.submit(() -> {
                try {
                    go.await();
                    Reservation r = s.book(g, RoomType.SUITE);
                    roomIds.add(r.getRoomId());
                    ok.incrementAndGet();
                } catch (Exception ignored) { }
            });
        }
        go.countDown();
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);
        check("50 threads, 2 Suites: exactly 2 succeed", ok.get() == 2);
        check("no room allocated twice", roomIds.size() == 2);
        check("inventory ends at 0", s.available(RoomType.SUITE) == 0);
    }

    static void menuWorksEndToEnd() throws Exception {
        String file = "menu_test_state.dat";
        new java.io.File(file).delete();
        // book Alice, bad room type, add breakfast, cancel, cancel unknown, junk choice, exit
        String script = "2\nAlice\nsingle\n2\nBob\nDeluxe\n4\nb1001\n1\n3\nB1001\n3\nB9999\nabc\n6\n";
        BookingService s = new BookingService();
        new ConsoleMenu(s, new Scanner(script), file).run();
        Reservation r = s.getReservation("B1001");
        check("menu: booking created", r != null && s.getReservations().size() == 1);
        check("menu: add-on applied (ID is case-insensitive)", r.getAddOns().size() == 1);
        check("menu: cancel works and frees the room",
                r.getStatus() == Reservation.Status.CANCELLED && s.available(RoomType.SINGLE) == 5);
        BookingService saved = PersistenceService.load(file);
        check("menu: state saved to disk", saved != null && saved.getReservation("B1001") != null);

        BookingService s2 = new BookingService();
        new ConsoleMenu(s2, new Scanner(""), file).run();   // input ends immediately
        check("menu: ends cleanly when input closes", true);
        new java.io.File(file).delete();
    }
}

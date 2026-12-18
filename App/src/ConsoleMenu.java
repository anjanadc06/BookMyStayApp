import java.util.Scanner;

/**
 * Interactive text menu on top of BookingService.
 * State is saved after every change, so closing the window never loses data.
 */
public class ConsoleMenu {

    private final BookingService hotel;
    private final Scanner in;
    private final String saveFile;

    public ConsoleMenu(BookingService hotel, Scanner in, String saveFile) {
        this.hotel = hotel;
        this.in = in;
        this.saveFile = saveFile;
    }

    public void run() {
        System.out.println("=====================================");
        System.out.println("   Welcome to Book My Stay");
        System.out.println("=====================================");
        while (true) {
            printMenu();
            String choice = ask("Choose an option: ");
            if (choice == null) {          // input closed (Ctrl+Z / Ctrl+D)
                save();
                return;
            }
            switch (choice) {
                case "1" -> showAvailability();
                case "2" -> bookRoom();
                case "3" -> cancelBooking();
                case "4" -> addService();
                case "5" -> hotel.printReport();
                case "6" -> {
                    save();
                    System.out.println("Saved. Goodbye!");
                    return;
                }
                default -> System.out.println("Please enter a number from 1 to 6.");
            }
        }
    }

    private void printMenu() {
        System.out.println("\n1. View availability");
        System.out.println("2. Book a room");
        System.out.println("3. Cancel a booking");
        System.out.println("4. Add a service to a booking");
        System.out.println("5. View reservations and history");
        System.out.println("6. Save and exit");
    }

    private void showAvailability() {
        System.out.println("\nRoom availability:");
        for (RoomType t : RoomType.values()) {
            System.out.println("  " + t.getLabel() + ": " + hotel.available(t) + " of "
                    + t.getTotalRooms() + " free, Rs." + t.getPricePerNight() + "/night");
        }
    }

    private void bookRoom() {
        String name = ask("Guest name: ");
        if (name == null) return;
        String type = ask("Room type (Single / Double / Suite): ");
        if (type == null) return;
        try {
            Reservation r = hotel.book(name, type);
            System.out.println("Booking confirmed! " + r);
            System.out.println("Room rate for one night: Rs." + r.totalCost());
            save();
        } catch (InvalidBookingException e) {
            System.out.println("Booking failed: " + e.getMessage());
        }
    }

    private void cancelBooking() {
        String id = ask("Reservation ID to cancel (e.g. B1001): ");
        if (id == null) return;
        try {
            Reservation r = hotel.cancel(id.toUpperCase());
            System.out.println("Cancelled. Room " + r.getRoomId() + " is available again.");
            save();
        } catch (InvalidBookingException e) {
            System.out.println("Cancellation failed: " + e.getMessage());
        }
    }

    private void addService() {
        String id = ask("Reservation ID (e.g. B1001): ");
        if (id == null) return;
        System.out.println("  1. " + AddOnService.BREAKFAST);
        System.out.println("  2. " + AddOnService.AIRPORT_PICKUP);
        System.out.println("  3. " + AddOnService.SPA);
        String pick = ask("Choose a service: ");
        if (pick == null) return;
        AddOnService service = switch (pick) {
            case "1" -> AddOnService.BREAKFAST;
            case "2" -> AddOnService.AIRPORT_PICKUP;
            case "3" -> AddOnService.SPA;
            default -> null;
        };
        if (service == null) {
            System.out.println("Invalid service choice.");
            return;
        }
        try {
            hotel.addService(id.toUpperCase(), service);
            System.out.println("Added. New total: Rs."
                    + hotel.getReservation(id.toUpperCase()).totalCost());
            save();
        } catch (InvalidBookingException e) {
            System.out.println("Could not add service: " + e.getMessage());
        }
    }

    private void save() {
        PersistenceService.save(hotel, saveFile);
    }

    /** Prompts and returns the trimmed line, or null if input has ended. */
    private String ask(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) return null;
        return in.nextLine().trim();
    }
}

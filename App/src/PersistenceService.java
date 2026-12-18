import java.io.*;

/** Saves and restores the whole system state to a file (UC12). */
public class PersistenceService {

    public static final String DEFAULT_FILE = "hotel_state.dat";

    public static boolean save(BookingService service, String fileName) {
        synchronized (service) {
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fileName))) {
                out.writeObject(service);
                return true;
            } catch (IOException e) {
                System.out.println("Error saving state: " + e.getMessage());
                return false;
            }
        }
    }

    /** Returns the restored service, or null if the file is missing or corrupted. */
    public static BookingService load(String fileName) {
        File f = new File(fileName);
        if (!f.exists()) return null;
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(f))) {
            return (BookingService) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            System.out.println("Saved state unreadable (" + e.getClass().getSimpleName()
                    + "), starting fresh.");
            return null;
        }
    }
}

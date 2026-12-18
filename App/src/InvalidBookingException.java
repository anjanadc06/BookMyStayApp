/** Thrown when a booking, cancellation or add-on request breaks a rule (UC9, UC10). */
public class InvalidBookingException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidBookingException(String message) {
        super(message);
    }
}

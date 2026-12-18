/** A guest's request waiting in the queue (UC5). */
public record BookingRequest(String guestName, RoomType roomType) { }

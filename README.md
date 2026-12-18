# BookMyStayApp

A console hotel booking system in Java, built step by step over 12 use cases.
It handles room inventory, queued booking requests, validation, add-on services,
cancellation with inventory rollback, thread-safe concurrent bookings, and
saving/restoring state to disk.

## Features (use cases)

| UC | Feature | Where |
|----|---------|-------|
| 1 | Application entry and welcome message | `BookMyStayApp` |
| 2 | Room types (Single, Double, Suite) with prices | `RoomType` |
| 3 | Centralized room inventory | `RoomInventory` |
| 4 | Availability check | `BookingService.available`, `printInventory` |
| 5 | Booking request queue (first come, first served) | `BookingRequestQueue` |
| 6 | Reservation confirmation and unique room allocation | `BookingService.book`, `Reservation` |
| 7 | Add-on services (breakfast, airport pickup, spa) | `AddOnService` |
| 8 | Booking history and report | `BookingService.printReport` |
| 9 | Error handling and validation | `InvalidBookingException` |
| 10 | Cancellation with inventory rollback | `BookingService.cancel` |
| 11 | Concurrent booking simulation (no overbooking) | synchronized `BookingService`, demo in `BookMyStayApp` |
| 12 | Data persistence and recovery | `PersistenceService` |

## Design notes

- `RoomInventory` keeps a deque of **free room IDs** per type, so a room can never be
  allocated twice and a cancelled room is reused first.
- `BookingService` methods are `synchronized`; 50 threads competing for 2 suites
  produce exactly 2 bookings (covered by a test).
- The whole `BookingService` is `Serializable`, so one object saves everything:
  inventory, reservations, history and the ID counter.
- A missing or corrupted save file returns `null` and the app starts fresh.

## Run

Requires JDK 17 or newer.

```bash
mkdir out
javac -d out App/src/*.java App/test/*.java
java -cp out BookMyStayApp      # demo of all use cases
java -cp out BookMyStayTests    # 27 tests, no libraries needed
```

## Project structure

```
App/src/    application code
App/test/   dependency-free test runner
```

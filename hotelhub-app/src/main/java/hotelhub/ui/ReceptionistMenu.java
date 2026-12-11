package hotelhub.ui;

import hotelhub.command.*;
import hotelhub.model.*;
import hotelhub.repository.RoomRepository;
import hotelhub.service.BookingService;
import java.io.PrintStream;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class ReceptionistMenu {
    private final BookingService service;
    private final RoomRepository rooms;
    private final CommandHistory history;
    private final Scanner input;
    private final PrintStream output;

    public ReceptionistMenu(BookingService service, RoomRepository rooms, CommandHistory history,
                            Scanner input, PrintStream output) {
        this.service = service;
        this.rooms = rooms;
        this.history = history;
        this.input = input;
        this.output = output;
    }

    public void run() {
        while (true) {
            output.println("Receptionist");
            output.println("1. Create booking  2. Pay  3. Check in  4. Check out");
            output.println("5. Cancel  6. No-show  7. List bookings  8. Undo  9. Redo  0. Back");
            if (!input.hasNextLine()) {
                return;
            }
            String choice = input.nextLine().trim();
            try {
                switch (choice) {
                    case "0":
                        return;
                    case "1":
                        create();
                        break;
                    case "2":
                        service.pay(id());
                        output.println("Payment successful. Booking CONFIRMED.");
                        break;
                    case "3":
                        history.execute(new CheckInCommand(service, id()));
                        break;
                    case "4":
                        history.execute(new CheckOutCommand(service, id()));
                        break;
                    case "5":
                        CancelBookingCommand command = new CancelBookingCommand(service, id());
                        history.execute(command);
                        output.println("Cancelled. Refund: " + command.getRefunded().amount());
                        break;
                    case "6":
                        service.markNoShow(id());
                        break;
                    case "7":
                        for (Booking booking : service.listBookings()) {
                            output.println("#" + booking.getId() + " | Room " + booking.getRoom().getNumber()
                                    + " | " + booking.getStatus() + " | " + booking.getTotal().amount());
                        }
                        break;
                    case "8":
                        history.undo();
                        output.println("Undo completed.");
                        break;
                    case "9":
                        history.redo();
                        output.println("Redo completed.");
                        break;
                    default:
                        output.println("Choose a listed option.");
                }
            } catch (NoSuchElementException error) {
                return;
            } catch (RuntimeException error) {
                output.println("Error: " + error.getMessage());
            }
        }
    }

    private int id() {
        return Integer.parseInt(read("Booking ID:"));
    }

    private String read(String prompt) {
        output.println(prompt);
        return input.nextLine().trim();
    }

    private void create() {
        String name = read("Guest name:");
        Email email = new Email(read("Email:"));
        String phone = read("Phone (empty for none):");
        MembershipLevel membership = MembershipLevel.valueOf(read("Membership: REGULAR, SILVER or GOLD").toUpperCase());
        for (Room room : rooms.findAll()) {
            output.println("Room " + room.getNumber() + " | " + room.getStatus());
        }
        int roomNumber = Integer.parseInt(read("Room number:"));
        Room room = rooms.findById(roomNumber).orElseThrow(
                () -> new IllegalArgumentException("Room not found"));
        LocalDate checkIn = LocalDate.parse(read("Check-in date (YYYY-MM-DD):"));
        LocalDate checkOut = LocalDate.parse(read("Check-out date (YYYY-MM-DD):"));
        BookingBuilder builder = new BookingBuilder()
                .guest(new Guest(name, email, phone, membership))
                .room(room).dates(new DateRange(checkIn, checkOut));
        String extras = read("Extras separated by commas, or empty: EXTRA_BED, AIRPORT_PICKUP, LATE_CHECKOUT");
        if (!extras.isBlank()) {
            for (String extra : extras.split(",")) {
                builder.addExtra(BookingExtra.valueOf(extra.trim().toUpperCase()));
            }
        }
        builder.specialRequests(read("Special requests (optional):"));
        CreateBookingCommand command = new CreateBookingCommand(service, builder);
        history.execute(command);
        Booking booking = command.getBooking();
        output.println("Created booking #" + booking.getId() + " | Total: " + booking.getTotal().amount());
    }
}

package hotelhub.ui;

import hotelhub.exception.HousekeepingException;
import hotelhub.housekeeping.CleaningTask;
import hotelhub.housekeeping.HousekeepingService;
import java.io.PrintStream;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

public class HousekeepingMenu {
    private final HousekeepingService housekeeping;
    private final Scanner input;
    private final PrintStream output;

    public HousekeepingMenu(HousekeepingService housekeeping, Scanner input, PrintStream output) {
        this.housekeeping = Objects.requireNonNull(housekeeping, "housekeeping");
        this.input = Objects.requireNonNull(input, "input");
        this.output = Objects.requireNonNull(output, "output");
    }

    public void run() {
        while (true) {
            output.println("Housekeeping");
            output.println("1. List cleaning tasks");
            output.println("2. Mark room cleaned");
            output.println("0. Back");
            if (!input.hasNextLine()) {
                return;
            }
            String choice = input.nextLine().trim();
            switch (choice) {
                case "1":
                    showTasks();
                    break;
                case "2":
                    markCleaned();
                    break;
                case "0":
                    return;
                default:
                    output.println("Choose 0, 1 or 2.");
            }
        }
    }

    private void showTasks() {
        List<CleaningTask> tasks = housekeeping.listTasks();
        if (tasks.isEmpty()) {
            output.println("No cleaning tasks.");
            return;
        }
        for (CleaningTask task : tasks) {
            String status = "Pending";
            if (task.completed()) {
                status = "Completed";
            }
            output.println("Task #" + task.id() + " | Booking #" + task.bookingId()
                    + " | Room " + task.roomNumber() + " | " + status);
        }
    }

    private void markCleaned() {
        output.println("Enter task ID:");
        if (!input.hasNextLine()) {
            return;
        }
        try {
            int taskId = Integer.parseInt(input.nextLine().trim());
            housekeeping.markCleaned(taskId);
            output.println("Task completed. Room is AVAILABLE.");
        } catch (NumberFormatException error) {
            output.println("Enter a whole number for the task ID.");
        } catch (HousekeepingException error) {
            output.println(error.getMessage());
        }
    }
}

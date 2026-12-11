package hotelhub.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.Consumer;

public final class CommandHistory {

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();
    private final Consumer<String> audit;

    public CommandHistory(Consumer<String> audit) {
        this.audit = Objects.requireNonNull(audit);
    }

    public void execute(Command command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();

        audit.accept("Execute: " + command.getClass().getSimpleName());
    }

    public void undo() {
        if (undoStack.isEmpty()) {
            throw new IllegalStateException("Nothing to undo");
        }

        Command command = undoStack.peek();
        command.undo();

        undoStack.pop();
        redoStack.push(command);

        audit.accept("Undo: " + command.getClass().getSimpleName());
    }

    public void redo() {
        if (redoStack.isEmpty()) {
            throw new IllegalStateException("Nothing to redo");
        }

        Command command = redoStack.peek();
        command.execute();

        redoStack.pop();
        undoStack.push(command);

        audit.accept("Redo: " + command.getClass().getSimpleName());
    }
}

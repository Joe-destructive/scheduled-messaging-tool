import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * The scheduling logic, kept separate from the screen so it can be tested alone.
 *
 * How it works: for every message we ask a ScheduledExecutorService to run a small
 * task after the right delay. When the task runs it marks the message as SENT and
 * tells the "listener" (the screen) so it can refresh.
 *
 * Note: "sending" here means delivering the message to the listener, which prints
 * it to the log. The tool does not connect to a real messaging service.
 */
public class MessageScheduler {

    private final List<Message> messages = new ArrayList<>();
    private final List<ScheduledFuture<?>> futures = new ArrayList<>(); // same index as messages
    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(1);
    private final Consumer<Message> onSent;   // called when a message is delivered
    private int nextId = 1;

    public MessageScheduler(Consumer<Message> onSent) {
        this.onSent = onSent;
    }

    /**
     * Schedule a message for a given time.
     * @throws IllegalArgumentException if the recipient or text is empty, or the time is in the past
     */
    public synchronized Message schedule(String recipient, String text, LocalDateTime sendAt) {
        if (recipient == null || recipient.isBlank()) {
            throw new IllegalArgumentException("Recipient cannot be empty.");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty.");
        }
        if (!sendAt.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Send time must be in the future.");
        }

        Message message = new Message(nextId++, recipient.trim(), text.trim(), sendAt);

        // How many milliseconds from now until the send time.
        long delayMs = Duration.between(LocalDateTime.now(), sendAt).toMillis();

        ScheduledFuture<?> future = executor.schedule(() -> deliver(message), delayMs, TimeUnit.MILLISECONDS);
        messages.add(message);
        futures.add(future);
        return message;
    }

    /** Runs when the delay has passed: mark as sent, then notify the screen. */
    private void deliver(Message message) {
        synchronized (this) {
            if (message.getStatus() != Message.Status.PENDING) {
                return; // it was cancelled in the meantime
            }
            message.setStatus(Message.Status.SENT);
        }
        onSent.accept(message);
    }

    /** Cancel a pending message. Returns true if it was cancelled, false if it was already sent or cancelled. */
    public synchronized boolean cancel(int id) {
        for (int i = 0; i < messages.size(); i++) {
            Message m = messages.get(i);
            if (m.getId() == id && m.getStatus() == Message.Status.PENDING) {
                futures.get(i).cancel(false);
                m.setStatus(Message.Status.CANCELLED);
                return true;
            }
        }
        return false;
    }

    /** A copy of the list, so the screen cannot change our internal list by accident. */
    public synchronized List<Message> getMessages() {
        return new ArrayList<>(messages);
    }

    /** Stop the background thread when the app closes. */
    public void shutdown() {
        executor.shutdownNow();
    }
}

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class MessageScheduler {

    private final List<Message> messages = new ArrayList<>();
    private final List<ScheduledFuture<?>> futures = new ArrayList<>();
    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(1);
    private final Consumer<Message> onSent;
    private int nextId = 1;

    public MessageScheduler(Consumer<Message> onSent) {
        this.onSent = onSent;
    }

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

        long delayMs = Duration.between(LocalDateTime.now(), sendAt).toMillis();

        ScheduledFuture<?> future = executor.schedule(() -> deliver(message), delayMs, TimeUnit.MILLISECONDS);
        messages.add(message);
        futures.add(future);
        return message;
    }

    private void deliver(Message message) {
        synchronized (this) {
            if (message.getStatus() != Message.Status.PENDING) {
                return;
            }
            message.setStatus(Message.Status.SENT);
        }
        onSent.accept(message);
    }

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

    public synchronized List<Message> getMessages() {
        return new ArrayList<>(messages);
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}

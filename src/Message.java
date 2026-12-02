import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Message {

    public enum Status { PENDING, SENT, CANCELLED }

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final int id;
    private final String recipient;
    private final String text;
    private final LocalDateTime sendAt;
    private Status status = Status.PENDING;

    public Message(int id, String recipient, String text, LocalDateTime sendAt) {
        this.id = id;
        this.recipient = recipient;
        this.text = text;
        this.sendAt = sendAt;
    }

    public int getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getText() { return text; }
    public LocalDateTime getSendAt() { return sendAt; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getSendAtText() { return sendAt.format(TIME_FORMAT); }
}

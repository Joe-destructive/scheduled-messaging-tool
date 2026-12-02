import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * One message that is waiting to be sent (or has already been sent).
 * It is a plain data class: it only stores values and has no scheduling logic.
 */
public class Message {

    /** The three states a message can be in. */
    public enum Status { PENDING, SENT, CANCELLED }

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final int id;                    // unique number so we can cancel a specific message
    private final String recipient;          // who the message is for
    private final String text;               // what the message says
    private final LocalDateTime sendAt;      // when it should be sent
    private Status status = Status.PENDING;  // every message starts as pending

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

    /** The send time as readable text, used by the screen and the log. */
    public String getSendAtText() { return sendAt.format(TIME_FORMAT); }
}

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SchedulerTest {

    private static int failures = 0;

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws Exception {
        List<Message> delivered = new ArrayList<>();
        MessageScheduler s = new MessageScheduler(m -> { synchronized (delivered) { delivered.add(m); } });

        Message a = s.schedule("Ahmed", "Hello", LocalDateTime.now().plusSeconds(1));
        check("new message starts as PENDING", a.getStatus() == Message.Status.PENDING);
        Thread.sleep(1600);
        check("message is delivered after its time", delivered.size() == 1 && delivered.get(0) == a);
        check("delivered message is SENT", a.getStatus() == Message.Status.SENT);

        Message b = s.schedule("Sara", "Cancel me", LocalDateTime.now().plusSeconds(1));
        check("cancel pending message returns true", s.cancel(b.getId()));
        Thread.sleep(1600);
        check("cancelled message is not delivered", delivered.size() == 1);
        check("cancelled message is CANCELLED", b.getStatus() == Message.Status.CANCELLED);

        check("cancel sent message returns false", !s.cancel(a.getId()));

        check("past time is rejected", throwsIllegal(s, "X", "Y", LocalDateTime.now().minusMinutes(1)));
        check("empty recipient is rejected", throwsIllegal(s, " ", "Y", LocalDateTime.now().plusMinutes(1)));
        check("empty text is rejected", throwsIllegal(s, "X", "", LocalDateTime.now().plusMinutes(1)));

        List<String> order = new ArrayList<>();
        MessageScheduler s2 = new MessageScheduler(m -> { synchronized (order) { order.add(m.getText()); } });
        s2.schedule("A", "second", LocalDateTime.now().plusSeconds(2));
        s2.schedule("A", "first", LocalDateTime.now().plusSeconds(1));
        Thread.sleep(2700);
        check("messages arrive in time order", order.equals(List.of("first", "second")));

        s.shutdown();
        s2.shutdown();
        System.out.println(failures == 0 ? "All checks passed." : failures + " check(s) failed.");
        System.exit(failures == 0 ? 0 : 1);
    }

    private static boolean throwsIllegal(MessageScheduler s, String r, String t, LocalDateTime when) {
        try { s.schedule(r, t, when); return false; }
        catch (IllegalArgumentException e) { return true; }
    }
}

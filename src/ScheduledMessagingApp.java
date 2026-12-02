import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * The window of the Scheduled Messaging Tool (Java Swing).
 *
 * Top: a form to write a message and choose when it is sent.
 * Middle: a table of all scheduled messages with their status.
 * Bottom: a log that shows each message at the moment it is "sent".
 */
public class ScheduledMessagingApp extends JFrame {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JTextField recipientField = new JTextField(18);
    private final JTextField timeField = new JTextField(16);
    private final JTextArea messageArea = new JTextArea(3, 30);
    private final JTextArea logArea = new JTextArea(8, 30);
    private final JLabel statusLabel = new JLabel(" ");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "To", "Message", "Send at", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(tableModel);

    // The scheduler calls log() when a message is due. Swing screens must only be changed
    // from the Swing thread, so we hand the update over with invokeLater.
    private final MessageScheduler scheduler = new MessageScheduler(message ->
            SwingUtilities.invokeLater(() -> {
                log("SENT to " + message.getRecipient() + ": " + message.getText());
                refreshTable();
            }));

    public ScheduledMessagingApp() {
        super("Scheduled Messaging Tool");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildForm(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildLog(), BorderLayout.SOUTH);

        // Default send time: one minute from now, so a first try works straight away.
        timeField.setText(LocalDateTime.now().plusMinutes(1).withNano(0).format(TIME_FORMAT));

        setSize(760, 600);
        setLocationRelativeTo(null);
    }

    /** The input form. */
    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("New message"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("To:"), c);
        c.gridx = 1; form.add(recipientField, c);
        c.gridx = 2; form.add(new JLabel("Send at (yyyy-MM-dd HH:mm:ss):"), c);
        c.gridx = 3; form.add(timeField, c);

        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Message:"), c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(new JScrollPane(messageArea), c);

        JButton scheduleButton = new JButton("Schedule");
        scheduleButton.addActionListener(e -> onSchedule());
        JButton cancelButton = new JButton("Cancel selected");
        cancelButton.addActionListener(e -> onCancel());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(scheduleButton);
        buttons.add(cancelButton);
        buttons.add(statusLabel);
        c.gridx = 1; c.gridy = 2; c.gridwidth = 3;
        form.add(buttons, c);
        return form;
    }

    private JScrollPane buildTable() {
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(110);
        table.getColumnModel().getColumn(2).setPreferredWidth(280);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);
        table.getColumnModel().getColumn(4).setPreferredWidth(80);
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createTitledBorder("Scheduled messages"));
        return pane;
    }

    private JScrollPane buildLog() {
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane pane = new JScrollPane(logArea);
        pane.setBorder(BorderFactory.createTitledBorder("Log"));
        return pane;
    }

    /** Called when the Schedule button is pressed. */
    private void onSchedule() {
        try {
            LocalDateTime sendAt = LocalDateTime.parse(timeField.getText().trim(), TIME_FORMAT);
            Message m = scheduler.schedule(recipientField.getText(), messageArea.getText(), sendAt);
            log("Scheduled #" + m.getId() + " for " + m.getSendAtText() + " to " + m.getRecipient());
            statusLabel.setText("Scheduled message #" + m.getId());
            // Clear the form so the next message starts fresh.
            recipientField.setText("");
            messageArea.setText("");
            timeField.setText(LocalDateTime.now().plusMinutes(1).withNano(0).format(TIME_FORMAT));
            refreshTable();
        } catch (DateTimeParseException ex) {
            statusLabel.setText("Time format must be yyyy-MM-dd HH:mm:ss");
        } catch (IllegalArgumentException ex) {
            statusLabel.setText(ex.getMessage()); // empty field or time in the past
        }
    }

    /** Called when Cancel selected is pressed. */
    private void onCancel() {
        int row = table.getSelectedRow();
        if (row < 0) {
            statusLabel.setText("Select a message in the table first.");
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        if (scheduler.cancel(id)) {
            log("Cancelled #" + id);
            statusLabel.setText("Cancelled message #" + id);
        } else {
            statusLabel.setText("Message #" + id + " is not pending.");
        }
        refreshTable();
    }

    /** Rebuild the table from the scheduler's list. */
    private void refreshTable() {
        tableModel.setRowCount(0);
        for (Message m : scheduler.getMessages()) {
            tableModel.addRow(new Object[]{m.getId(), m.getRecipient(), m.getText(), m.getSendAtText(), m.getStatus()});
        }
    }

    private void log(String line) {
        logArea.append("[" + LocalDateTime.now().format(CLOCK) + "] " + line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength()); // keep the newest line visible
    }

    @Override public void dispose() {
        scheduler.shutdown();
        super.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ScheduledMessagingApp().setVisible(true));
    }
}

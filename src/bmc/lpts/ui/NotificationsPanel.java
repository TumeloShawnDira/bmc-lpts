package bmc.lpts.ui;

import bmc.lpts.dao.NotificationDAO;
import bmc.lpts.model.Notification;
import bmc.lpts.model.User;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * Shows email + SMS notifications dispatched by the system.
 * Farmers see only their own notifications; staff/admin see all.
 */
public class NotificationsPanel extends JPanel {

    private final User user;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "When", "User", "Channel", "Recipient", "Subject", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JTextArea taPreview = new JTextArea(7, 60);

    public NotificationsPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Notifications  -  Email & SMS Dispatch Log");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        taPreview.setEditable(false);
        taPreview.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(table), new JScrollPane(taPreview));
        split.setResizeWeight(0.65);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        JButton bRefresh = new JButton("Refresh");
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        south.add(bRefresh);
        add(south, BorderLayout.SOUTH);

        bRefresh.addActionListener(e -> reload());
        table.getSelectionModel().addListSelectionListener(e -> showSelected());

        reload();
    }

    private void reload() {
        model.setRowCount(0);
        java.util.List<Notification> list = "FARMER".equals(user.getRole())
                ? new NotificationDAO().findForUser(user.getUserId())
                : new NotificationDAO().findAll();
        for (Notification n : list) {
            model.addRow(new Object[]{
                    n.getNotificationId(), n.getCreatedAt(), n.getUserName(),
                    n.getChannel(), n.getRecipient(), n.getSubject(), n.getStatus()});
            // store the message in a hidden client property via table -> rebuild later
        }
        // Cache messages for preview
        cachedMessages = list;
        taPreview.setText("Select a notification to preview the message body.");
    }

    private java.util.List<Notification> cachedMessages = java.util.Collections.emptyList();

    private void showSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= cachedMessages.size()) return;
        Notification n = cachedMessages.get(row);
        taPreview.setText(
                "From   : Botswana Meat Commission\n"
              + "To     : " + n.getRecipient() + " (" + n.getUserName() + ")\n"
              + "Channel: " + n.getChannel() + "\n"
              + "Subject: " + n.getSubject() + "\n"
              + "Status : " + n.getStatus() + "\n"
              + "Date   : " + n.getCreatedAt() + "\n"
              + "----------------------------------------\n"
              + n.getMessage());
        taPreview.setCaretPosition(0);
    }
}

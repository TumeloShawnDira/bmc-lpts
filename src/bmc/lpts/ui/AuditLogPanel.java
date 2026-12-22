package bmc.lpts.ui;

import bmc.lpts.dao.AuditDAO;
import bmc.lpts.model.AuditLog;
import bmc.lpts.model.User;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Audit Log viewer (ADMIN only).
 *
 * Shows the most recent rows from the audit_log table - every login,
 * livestock add/delete, weight change, compliance save/delete, and
 * payment trigger - so BMC can answer the "who did what, when?"
 * question that paper records can't.
 */
public class AuditLogPanel extends JPanel {

    private static final int DEFAULT_LIMIT = 200;

    private final AuditDAO dao = new AuditDAO();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"When", "User", "Action", "Entity", "Entity ID", "Details"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public AuditLogPanel(User user) {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Audit Log  -  who did what, when (last " + DEFAULT_LIMIT + " events)");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        JTable t = new JTable(model);
        t.setRowHeight(22);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        add(new JScrollPane(t), BorderLayout.CENTER);

        JButton bRefresh = new JButton("Refresh");
        bRefresh.addActionListener(e -> reload());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        south.add(bRefresh);
        add(south, BorderLayout.SOUTH);

        reload();
    }

    private void reload() {
        model.setRowCount(0);
        List<AuditLog> rows = dao.findRecent(DEFAULT_LIMIT);
        for (AuditLog a : rows) {
            model.addRow(new Object[]{
                    a.getCreatedAt(),
                    a.getUsername(),
                    a.getAction(),
                    a.getEntity(),
                    a.getEntityId(),
                    a.getDetails()});
        }
    }
}

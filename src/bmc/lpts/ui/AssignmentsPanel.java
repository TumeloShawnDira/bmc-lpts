package bmc.lpts.ui;

import bmc.lpts.dao.ComplianceDAO;
import bmc.lpts.dao.UserDAO;
import bmc.lpts.model.User;
import bmc.lpts.model.VetAssignment;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * Admin / Staff screen for assigning a vet to a registered farmer.
 * Each assignment is the precondition for a vet seeing that farmer's
 * livestock under the Compliance module.
 */
public class AssignmentsPanel extends JPanel {

    private final ComplianceDAO dao = new ComplianceDAO();
    private final JComboBox<User> cVet    = new JComboBox<>();
    private final JComboBox<User> cFarmer = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Vet", "Farmer", "Assigned at"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public AssignmentsPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Compliance  -  Vet to Farmer Assignments");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        DefaultListCellRenderer userRenderer = new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                User u = (User) v;
                String txt = u == null ? "" : u.getFullName() + " (" + u.getUsername() + ")";
                return super.getListCellRendererComponent(l, txt, i, s, f);
            }
        };
        cVet.setRenderer(userRenderer);
        cFarmer.setRenderer(userRenderer);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        form.setOpaque(false);
        form.add(new JLabel("Vet:"));    form.add(cVet);
        form.add(new JLabel("Farmer:")); form.add(cFarmer);
        JButton bAssign = new JButton("Assign");
        JButton bRemove = new JButton("Remove selected");
        JButton bRefresh = new JButton("Refresh");
        form.add(bAssign); form.add(bRemove); form.add(bRefresh);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setOpaque(false);
        center.add(form, BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        bAssign.addActionListener(e -> assign());
        bRemove.addActionListener(e -> removeSelected());
        bRefresh.addActionListener(e -> reload());

        reload();
    }

    private void reload() {
        UserDAO userDao = new UserDAO();
        cVet.removeAllItems();
        for (User v : userDao.findVets())    cVet.addItem(v);
        cFarmer.removeAllItems();
        for (User f : userDao.findFarmers()) cFarmer.addItem(f);

        model.setRowCount(0);
        for (VetAssignment a : dao.findAllAssignments()) {
            model.addRow(new Object[]{
                    a.getAssignmentId(), a.getVetName(), a.getFarmerName(), a.getAssignedAt()});
        }
    }

    private void assign() {
        User v = (User) cVet.getSelectedItem();
        User f = (User) cFarmer.getSelectedItem();
        if (v == null || f == null) {
            JOptionPane.showMessageDialog(this, "Select both a vet and a farmer.");
            return;
        }
        if (dao.assignVet(v.getUserId(), f.getUserId())) {
            reload();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Could not assign (perhaps that vet/farmer pair already exists).");
        }
    }

    private void removeSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a row first."); return; }
        int id = (int) model.getValueAt(row, 0);
        if (dao.removeAssignment(id)) reload();
    }
}

package bmc.lpts.ui;

import bmc.lpts.dao.AuditDAO;
import bmc.lpts.dao.ComplianceDAO;
import bmc.lpts.dao.LivestockDAO;
import bmc.lpts.model.ComplianceCheck;
import bmc.lpts.model.Livestock;
import bmc.lpts.model.User;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Compliance module.
 *
 *  - VET role:    sees every animal belonging to any farmer assigned to them
 *                 (so nothing is hidden) and can record, update or delete an
 *                 animal-by-animal compliance check against a six-point
 *                 checklist.
 *  - STAFF/ADMIN: sees every check ever recorded.
 *  - FARMER:      sees the checks recorded against their own livestock.
 *
 * Compliance criteria (per the BMC quality and food safety statement):
 *
 *   1. Ear-tag valid and matches register
 *   2. Vaccinations recorded (FMD, LSD, etc.)
 *   3. Age within slaughter range
 *   4. Weight meets minimum requirements
 *   5. Vet certification on file
 *   6. Carcass / animal free of measles
 *
 * If any criterion fails the check is marked NON_COMPLIANT, which in turn
 * blocks payment for that animal until corrected.
 */
public class CompliancePanel extends JPanel {

    private final User user;
    private final ComplianceDAO dao = new ComplianceDAO();
    private final LivestockDAO livestockDao = new LivestockDAO();
    private final AuditDAO audit = new AuditDAO();

    private final JComboBox<Livestock> cLivestock = new JComboBox<>();
    private final JCheckBox c1 = new JCheckBox("Ear-tag valid");
    private final JCheckBox c2 = new JCheckBox("Vaccinations recorded");
    private final JCheckBox c3 = new JCheckBox("Age within slaughter range");
    private final JCheckBox c4 = new JCheckBox("Weight meets minimum");
    private final JCheckBox c5 = new JCheckBox("Vet certified");
    private final JCheckBox c6 = new JCheckBox("Free of measles");
    private final JTextArea taNotes = new JTextArea(3, 30);

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID","When","Farmer","Vet","Ear tag","Status","Notes"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public CompliancePanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Compliance  -  Animal Compliance Checks");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        cLivestock.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Livestock x = (Livestock) v;
                String txt = x == null ? ""
                        : x.getEarTag() + "  -  " + (x.getFarmerName() == null ? "" : x.getFarmerName())
                          + "  (" + x.getBreed() + ")";
                return super.getListCellRendererComponent(l, txt, i, s, f);
            }
        });
        cLivestock.addActionListener(e -> prefillFromExisting());

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setBorder(BorderFactory.createTitledBorder("Record / update a compliance check"));
        form.setLayout(new GridBagLayout());

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; form.add(new JLabel("Animal:"), g);
        g.gridx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1; form.add(cLivestock, g);
        g.weightx = 0; g.fill = GridBagConstraints.NONE;

        JPanel checks = new JPanel(new GridLayout(3, 2, 4, 2));
        checks.setOpaque(false);
        for (JCheckBox cb : new JCheckBox[]{c1, c2, c3, c4, c5, c6}) {
            cb.setOpaque(false);
            cb.setSelected(true);
            checks.add(cb);
        }
        g.gridx = 0; g.gridy = 1; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        form.add(checks, g);

        g.gridy = 2; form.add(new JLabel("Notes:"), g);
        g.gridy = 3;
        form.add(new JScrollPane(taNotes), g);

        JButton bSave = new JButton("Save / update check");
        JButton bDelete = new JButton("Delete selected check");
        JButton bRefresh = new JButton("Refresh");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(bSave); actions.add(bDelete); actions.add(bRefresh);
        g.gridy = 4;
        form.add(actions, g);

        // form on top (vets only), history below
        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setOpaque(false);
        if ("VET".equals(user.getRole())) center.add(form, BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        bSave.addActionListener(e -> save());
        bDelete.addActionListener(e -> deleteSelectedCheck());
        bRefresh.addActionListener(e -> reload());

        reload();
    }

    private void reload() {
        if ("VET".equals(user.getRole())) {
            cLivestock.removeAllItems();
            // Show every animal of every farmer assigned to this vet, regardless
            // of whether a check already exists - so nothing is hidden.
            for (Livestock l : livestockDao.findForVet(user.getUserId())) cLivestock.addItem(l);
        }

        model.setRowCount(0);
        List<ComplianceCheck> list;
        switch (user.getRole()) {
            case "VET":    list = dao.findChecksByVet(user.getUserId()); break;
            case "FARMER": list = dao.findChecksByFarmer(user.getUserId()); break;
            default:       list = dao.findAllChecks();
        }
        for (ComplianceCheck c : list) {
            model.addRow(new Object[]{
                    c.getCheckId(), c.getCheckedAt(), c.getFarmerName(),
                    c.getVetName(), c.getEarTag(), c.getStatus(), c.getNotes()});
        }
    }

    /** When the vet selects an animal, pre-fill the form from any existing check. */
    private void prefillFromExisting() {
        Livestock l = (Livestock) cLivestock.getSelectedItem();
        if (l == null) return;
        ComplianceCheck c = dao.findByLivestock(l.getLivestockId());
        if (c == null) {
            c1.setSelected(true); c2.setSelected(true); c3.setSelected(true);
            c4.setSelected(true); c5.setSelected(true); c6.setSelected(true);
            taNotes.setText("");
        } else {
            c1.setSelected(c.isEarTagOk());
            c2.setSelected(c.isVaccinationOk());
            c3.setSelected(c.isAgeOk());
            c4.setSelected(c.isWeightOk());
            c5.setSelected(c.isVetCertified());
            c6.setSelected(c.isMeaslesFree());
            taNotes.setText(c.getNotes() == null ? "" : c.getNotes());
        }
    }

    private void save() {
        if (!"VET".equals(user.getRole())) {
            JOptionPane.showMessageDialog(this,
                    "Only the assigned vet can record a compliance check.");
            return;
        }
        Livestock l = (Livestock) cLivestock.getSelectedItem();
        if (l == null) {
            JOptionPane.showMessageDialog(this, "Pick an animal.");
            return;
        }

        ComplianceCheck c = new ComplianceCheck();
        c.setLivestockId(l.getLivestockId());
        c.setFarmerId(l.getFarmerId());
        c.setVetId(user.getUserId());
        c.setEarTagOk(c1.isSelected());
        c.setVaccinationOk(c2.isSelected());
        c.setAgeOk(c3.isSelected());
        c.setWeightOk(c4.isSelected());
        c.setVetCertified(c5.isSelected());
        c.setMeaslesFree(c6.isSelected());
        boolean compliant = c1.isSelected() && c2.isSelected() && c3.isSelected()
                && c4.isSelected() && c5.isSelected() && c6.isSelected();
        c.setStatus(compliant ? "COMPLIANT" : "NON_COMPLIANT");
        c.setNotes(taNotes.getText().trim());

        if (dao.recordCheck(c)) {
            audit.log(user, "COMPLIANCE_SAVE", "LIVESTOCK", l.getEarTag(),
                    "status=" + c.getStatus() + " (valid 90 days)");
            JOptionPane.showMessageDialog(this,
                    "Compliance check saved (" + c.getStatus() + "). Valid for 90 days.");
            reload();
        } else {
            JOptionPane.showMessageDialog(this, "Saving the check failed.");
        }
    }

    private void deleteSelectedCheck() {
        if (!"VET".equals(user.getRole())) {
            JOptionPane.showMessageDialog(this, "Only the assigned vet can delete a compliance check.");
            return;
        }
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a check from the table first."); return; }
        int checkId = (int) model.getValueAt(row, 0);
        int r = JOptionPane.showConfirmDialog(this, "Delete compliance check #" + checkId + "?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;
        if (dao.deleteCheck(checkId)) {
            audit.log(user, "COMPLIANCE_DELETE", "COMPLIANCE_CHECK", String.valueOf(checkId), null);
            reload();
        } else JOptionPane.showMessageDialog(this, "Delete failed.");
    }
}

package bmc.lpts.ui;

import bmc.lpts.dao.PaymentDAO;
import bmc.lpts.model.Payment;
import bmc.lpts.model.User;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Payments table.
 *
 *   - FARMER  -> sees only their own payments.
 *   - STAFF / ADMIN / VET -> sees every payment (with the farmer name).
 *
 * Each row shows the BMC payslip breakdown
 * (Gross -> Withholding tax -> BMC levy -> Net) plus the EFT batch
 * reference and bank-reference, so the farmer and BMC accounts can
 * see exactly how the payment was constructed.
 */
public class PaymentsPanel extends JPanel {

    private final User currentUser;
    private final PaymentDAO dao = new PaymentDAO();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID","Farmer","Gross (BWP)","WHT","Levy","Net (BWP)",
                         "Status","Reference","EFT batch","Paid at"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public PaymentsPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("FARMER".equals(user.getRole())
                ? "My Payments  -  with payslip breakdown"
                : "Farmer Payments  -  with payslip breakdown");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        JTable t = new JTable(model);
        t.setRowHeight(22);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        add(new JScrollPane(t), BorderLayout.CENTER);

        JButton bRefresh = new JButton("Refresh");
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        south.add(bRefresh);
        add(south, BorderLayout.SOUTH);

        bRefresh.addActionListener(e -> reload());
        reload();
    }

    private void reload() {
        model.setRowCount(0);
        List<Payment> list = "FARMER".equals(currentUser.getRole())
                ? dao.findByFarmer(currentUser.getUserId())
                : dao.findAll();
        for (Payment p : list) {
            double gross = p.getGrossAmount() > 0 ? p.getGrossAmount() : p.getAmount();
            double net   = p.getNetAmount()   > 0 ? p.getNetAmount()   : gross;
            model.addRow(new Object[]{
                    p.getPaymentId(),
                    p.getFarmerName(),
                    String.format("%,.2f", gross),
                    String.format("%,.2f", p.getWithholdingTax()),
                    String.format("%,.2f", p.getBmcLevy()),
                    String.format("%,.2f", net),
                    p.getStatus(),
                    p.getReference(),
                    p.getBatchRef() == null ? "" : p.getBatchRef(),
                    p.getPaidAt() == null ? p.getPaymentDate() : p.getPaidAt()});
        }
    }
}

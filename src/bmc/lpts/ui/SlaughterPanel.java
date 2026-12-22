package bmc.lpts.ui;

import bmc.lpts.dao.BookingDAO;
import bmc.lpts.dao.LivestockDAO;
import bmc.lpts.dao.PaymentDAO;
import bmc.lpts.model.Booking;
import bmc.lpts.model.Livestock;
import bmc.lpts.model.User;
import bmc.lpts.service.NotificationService;
import bmc.lpts.service.PricingService;
import javax.swing.*;
import java.awt.*;

/**
 * Record slaughter and process payment.
 *
 *   - Booking and livestock are picked from the live database.
 *   - Payment cannot be processed unless the assigned vet has recorded
 *     a COMPLIANT compliance check for the animal (enforced by PaymentDAO).
 *   - The same animal cannot be slaughtered or paid twice (enforced
 *     by UNIQUE constraints in the database).
 */
public class SlaughterPanel extends JPanel {

    private final JComboBox<Booking>   cBooking   = new JComboBox<>();
    private final JComboBox<Livestock> cLivestock = new JComboBox<>();
    private final JTextField           tWeight    = new JTextField("180");
    private final JComboBox<String>    cGrade     = new JComboBox<>(PricingService.grades());
    private final JCheckBox            cMeasles   = new JCheckBox("Measles affected (-P1.00 / kg)");
    private final JCheckBox            cIncentive = new JCheckBox(
            "Apply BMC limited-time incentive price (1 May - 31 Aug 2027)");
    private final JLabel               lPreview   = new JLabel(" ");
    private final JTextArea            taResult   = new JTextArea(10, 50);
    private final User                 currentUser;

    public SlaughterPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Record Slaughter & Process Payment");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        cIncentive.setOpaque(false);
        cMeasles.setOpaque(false);
        cIncentive.setSelected(PricingService.isIncentiveWindowToday());

        JPanel form = new JPanel(new GridLayout(8, 2, 6, 6));
        form.setOpaque(false);
        form.add(new JLabel("Booking:"));               form.add(cBooking);
        form.add(new JLabel("Livestock:"));             form.add(cLivestock);
        form.add(new JLabel("Carcass weight (kg):"));   form.add(tWeight);
        form.add(new JLabel("Grade (EU CDM):"));        form.add(cGrade);
        form.add(new JLabel(""));                       form.add(cIncentive);
        form.add(new JLabel(""));                       form.add(cMeasles);
        form.add(new JLabel("Estimated price:"));       form.add(lPreview);
        JButton bProcess = new JButton("Process Slaughter & Pay");
        JButton bRefresh = new JButton("Refresh Lists");
        form.add(bProcess); form.add(bRefresh);
        add(form, BorderLayout.CENTER);

        taResult.setEditable(false);
        taResult.setFont(new Font("Monospaced", Font.PLAIN, 12));
        add(new JScrollPane(taResult), BorderLayout.SOUTH);

        bRefresh.addActionListener(e -> reload());
        bProcess.addActionListener(e -> process());

        Runnable updatePreview = this::updatePreview;
        cGrade.addActionListener(e -> updatePreview.run());
        cMeasles.addActionListener(e -> updatePreview.run());
        cIncentive.addActionListener(e -> updatePreview.run());
        tWeight.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updatePreview.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updatePreview.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updatePreview.run(); }
        });

        cBooking.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Booking b = (Booking) v;
                String txt = b == null ? "" : "#" + b.getBookingId() + " - " + b.getFarmerName() + " (" + b.getStatus() + ")";
                return super.getListCellRendererComponent(l, txt, i, s, f);
            }
        });
        cLivestock.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Livestock x = (Livestock) v;
                String txt = x == null ? ""
                        : x.getEarTag() + " (" + x.getBreed() + ") - "
                          + (x.getComplianceStatus() == null ? "NOT_CHECKED" : x.getComplianceStatus());
                return super.getListCellRendererComponent(l, txt, i, s, f);
            }
        });

        reload();
        updatePreview();
    }

    private void reload() {
        cBooking.removeAllItems();
        for (Booking b : new BookingDAO().findAll()) cBooking.addItem(b);
        cLivestock.removeAllItems();
        for (Livestock l : new LivestockDAO().findAll()) cLivestock.addItem(l);
    }

    private void updatePreview() {
        try {
            double w = Double.parseDouble(tWeight.getText().trim());
            String grade = (String) cGrade.getSelectedItem();
            if (grade == null) { lPreview.setText(" "); return; }
            double effective = PricingService.effectivePricePerKg(grade, w,
                    cIncentive.isSelected(), cMeasles.isSelected());
            double total = effective * w;
            lPreview.setText(String.format("BWP %.2f / kg  ->  Total BWP %,.2f", effective, total));
            lPreview.setForeground(new Color(33, 64, 95));
        } catch (NumberFormatException ex) {
            lPreview.setText("Enter a valid weight");
            lPreview.setForeground(Color.RED);
        }
    }

    private void process() {
        Booking b = (Booking) cBooking.getSelectedItem();
        Livestock l = (Livestock) cLivestock.getSelectedItem();
        if (b == null || l == null) { JOptionPane.showMessageDialog(this, "Select a booking and a livestock."); return; }
        try {
            double w = Double.parseDouble(tWeight.getText().trim());
            String grade = (String) cGrade.getSelectedItem();
            PaymentDAO.Result r = new PaymentDAO().processSlaughterAndPayment(
                    b.getBookingId(), l.getLivestockId(), w, grade,
                    cMeasles.isSelected(), cIncentive.isSelected(),
                    b.getFarmerId(), currentUser);
            if (!r.success) {
                taResult.setText("PAYMENT BLOCKED\n\n" + r.errorMessage);
                JOptionPane.showMessageDialog(this, r.errorMessage,
                        "Cannot process payment", JOptionPane.ERROR_MESSAGE);
                return;
            }
            new BookingDAO().updateStatus(b.getBookingId(), "COMPLETED");
            NotificationService.notifyPaymentProcessed(b.getFarmerId(), r.payment);

            taResult.setText(String.format(
                    "PAYMENT PROCESSED  -  same-day EFT batch%n%n"
                  + "Reference     : %s%n"
                  + "EFT batch     : %s%n"
                  + "Bank ref      : %s%n"
                  + "Farmer ID     : %d%n"
                  + "Weight        : %.2f kg  (band %s)%n"
                  + "Grade         : %s%n"
                  + "Base rate     : BWP %.2f / kg%n"
                  + "Adjustment    : BWP %.2f / kg  (incentive %s, measles %s)%n"
                  + "------------------------------------------------------%n"
                  + "Gross         : BWP %,.2f%n"
                  + "Withholding   : BWP %,.2f%n"
                  + "BMC levy 1%%   : BWP %,.2f%n"
                  + "NET to farmer : BWP %,.2f%n"
                  + "Status        : %s%n%n"
                  + "Email + SMS notification has been sent to the farmer.%n",
                    r.payment.getReference(), r.payment.getBatchRef(), r.payment.getBankReference(),
                    r.payment.getFarmerId(), w,
                    (w >= PricingService.WEIGHT_BAND_KG ? ">=160 kg" : "<160 kg"),
                    grade, r.payment.getRatePerKg(), r.payment.getGradeBonus(),
                    cIncentive.isSelected() ? "yes" : "no",
                    cMeasles.isSelected() ? "yes" : "no",
                    r.payment.getGrossAmount(), r.payment.getWithholdingTax(),
                    r.payment.getBmcLevy(), r.payment.getNetAmount(),
                    r.payment.getStatus()));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Weight must be a number.");
        }
    }
}

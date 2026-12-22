package bmc.lpts.ui;

import bmc.lpts.dao.BookingDAO;
import bmc.lpts.model.Booking;
import bmc.lpts.model.User;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Date;

/**
 * Slaughter slot bookings.
 *
 *   - FARMER sees only their own bookings; STAFF / ADMIN / VET see them all.
 *   - When a new booking is submitted, the system checks the daily slot
 *     availability for the chosen abattoir & date and rejects the booking if
 *     it would exceed the daily quota.
 *   - For every booking the panel shows "Captured" - the number of
 *     livestock the farmer has actually linked to that booking - so
 *     staff can reconcile booked count vs captured count before
 *     production runs.
 */
public class BookingPanel extends JPanel {

    private final User currentUser;
    private final BookingDAO dao = new BookingDAO();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID","Farmer","Booked","Slaughter","Cattle","Captured","Abattoir","Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel  capacityLabel = new JLabel(" ");

    public BookingPanel(User user) {
        this.currentUser = user;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JPanel north = new JPanel(new BorderLayout());
        north.setBackground(Color.WHITE);
        JLabel title = new JLabel("Slaughter Slot Bookings");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        north.add(title, BorderLayout.WEST);
        capacityLabel.setForeground(new Color(33, 64, 95));
        capacityLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        north.add(capacityLabel, BorderLayout.EAST);
        add(north, BorderLayout.NORTH);

        table.setRowHeight(22);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton bNew      = new JButton("New Booking");
        JButton bConfirm  = new JButton("Confirm Selected");
        JButton bCancel   = new JButton("Cancel Selected");
        JButton bCheck    = new JButton("Check Slot Availability");
        JButton bReconcile= new JButton("Reconcile Counts");
        JButton bRefresh  = new JButton("Refresh");
        south.add(bNew); south.add(bConfirm); south.add(bCancel);
        south.add(bCheck); south.add(bReconcile); south.add(bRefresh);
        add(south, BorderLayout.SOUTH);

        bNew.addActionListener(e -> openNewBookingDialog());
        bConfirm.addActionListener(e -> updateSelected("CONFIRMED"));
        bCancel.addActionListener(e -> updateSelected("CANCELLED"));
        bCheck.addActionListener(e -> checkAvailability());
        bReconcile.addActionListener(e -> reconcileSelected());
        bRefresh.addActionListener(e -> reload());

        reload();
    }

    private void reload() {
        model.setRowCount(0);
        java.util.List<Booking> list = currentUser.getRole().equals("FARMER")
                ? dao.findByFarmer(currentUser.getUserId())
                : dao.findAll();
        for (Booking b : list) {
            int captured = dao.linkedAnimalCount(b.getBookingId());
            model.addRow(new Object[]{b.getBookingId(), b.getFarmerName(),
                    b.getBookingDate(), b.getSlaughterDate(),
                    b.getCattleCount(), captured, b.getHub(), b.getStatus()});
        }
        capacityLabel.setText("  Daily abattoir capacity: LOBATSE " + dao.dailyCapacity("LOBATSE")
                + "  |  MAUN " + dao.dailyCapacity("MAUN")
                + "  |  FRANCISTOWN " + dao.dailyCapacity("FRANCISTOWN") + "  ");
    }

    private void updateSelected(String status) {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a booking first."); return; }
        int id = (int) model.getValueAt(row, 0);
        if (dao.updateStatus(id, status)) reload();
    }

    private void checkAvailability() {
        JTextField tDate = new JTextField(java.time.LocalDate.now().plusDays(7).toString());
        JComboBox<String> cHub = new JComboBox<>(new String[]{"LOBATSE","MAUN","FRANCISTOWN"});
        JPanel form = new JPanel(new GridLayout(2, 2, 6, 6));
        form.add(new JLabel("Abattoir:"));  form.add(cHub);
        form.add(new JLabel("Date:")); form.add(tDate);
        int r = JOptionPane.showConfirmDialog(this, form, "Check Slot Availability", JOptionPane.OK_CANCEL_OPTION);
        if (r != JOptionPane.OK_OPTION) return;
        try {
            String hub = (String) cHub.getSelectedItem();
            Date day = Date.valueOf(tDate.getText().trim());
            int cap = dao.dailyCapacity(hub);
            int booked = dao.bookedOnDay(hub, day);
            int free = Math.max(0, cap - booked);
            JOptionPane.showMessageDialog(this,
                    String.format("Abattoir %s on %s%nDaily capacity: %d%nAlready booked: %d%nRemaining slots: %d",
                            hub, day, cap, booked, free));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage());
        }
    }

    private void reconcileSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a booking first."); return; }
        int id       = (int) model.getValueAt(row, 0);
        int booked   = (int) model.getValueAt(row, 4);
        int captured = (int) model.getValueAt(row, 5);
        String msg;
        if (captured == booked)       msg = "OK - captured count matches booked count (" + booked + ").";
        else if (captured < booked)   msg = "Short by " + (booked - captured)
                + " animals. The farmer must still capture " + (booked - captured) + " more livestock for booking #" + id + ".";
        else                          msg = "Over by " + (captured - booked)
                + " animals. The farmer captured more livestock than booked - reduce or increase the booking.";
        JOptionPane.showMessageDialog(this, msg, "Reconcile Booking #" + id,
                captured == booked ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }

    private void openNewBookingDialog() {
        JTextField tCount = new JTextField("1");
        JTextField tSlaughter = new JTextField(java.time.LocalDate.now().plusDays(7).toString());
        JComboBox<String> cHub = new JComboBox<>(new String[]{"LOBATSE","MAUN","FRANCISTOWN"});
        JTextField tNotes = new JTextField();

        JPanel form = new JPanel(new GridLayout(4, 2, 6, 6));
        form.add(new JLabel("Cattle count:")); form.add(tCount);
        form.add(new JLabel("Slaughter date (YYYY-MM-DD):")); form.add(tSlaughter);
        form.add(new JLabel("Abattoir:")); form.add(cHub);
        form.add(new JLabel("Notes:")); form.add(tNotes);

        int r = JOptionPane.showConfirmDialog(this, form, "New Booking", JOptionPane.OK_CANCEL_OPTION);
        if (r != JOptionPane.OK_OPTION) return;

        try {
            int cattle = Integer.parseInt(tCount.getText().trim());
            if (cattle <= 0) throw new IllegalArgumentException("Cattle count must be > 0");
            String hub = (String) cHub.getSelectedItem();
            Date day  = Date.valueOf(tSlaughter.getText().trim());

            // Booking date validation: must be strictly in the future
            // (you cannot book a slaughter slot for today or any past day).
            java.time.LocalDate today = java.time.LocalDate.now();
            if (!day.toLocalDate().isAfter(today)) {
                JOptionPane.showMessageDialog(this,
                        "Slaughter date must be in the future.\n"
                      + "You entered " + day + " but today is " + today + ".\n"
                      + "Please choose a date after today.",
                        "Invalid booking date", JOptionPane.ERROR_MESSAGE);
                return;
            }

            int free = dao.remainingSlots(hub, day);
            if (cattle > free) {
                JOptionPane.showMessageDialog(this,
                        "No slot available. Abattoir " + hub + " on " + day
                      + " has only " + free + " remaining slot(s) (you requested " + cattle + ").",
                        "Slot quota exceeded", JOptionPane.ERROR_MESSAGE);
                return;
            }

            Booking b = new Booking();
            b.setFarmerId(currentUser.getUserId());
            b.setBookingDate(Date.valueOf(java.time.LocalDate.now()));
            b.setSlaughterDate(day);
            b.setCattleCount(cattle);
            b.setHub(hub);
            b.setStatus("PENDING");
            b.setNotes(tNotes.getText().trim());
            if (dao.add(b)) reload();
            else JOptionPane.showMessageDialog(this, "Booking failed.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage());
        }
    }
}

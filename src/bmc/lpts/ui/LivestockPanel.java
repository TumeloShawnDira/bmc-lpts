package bmc.lpts.ui;

import bmc.lpts.dao.AuditDAO;
import bmc.lpts.dao.BookingDAO;
import bmc.lpts.dao.LivestockDAO;
import bmc.lpts.model.Booking;
import bmc.lpts.model.Livestock;
import bmc.lpts.model.User;
import bmc.lpts.modules.RegexModule;
import bmc.lpts.modules.StringManipulationModule;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/**
 * Livestock capture & traceability.
 *
 *   - FARMER sees only their own animals; the weight column is hidden
 *     because farmers are not allowed to set carcass weight (STAFF do).
 *   - STAFF / ADMIN see every animal and can edit weight on intake.
 *   - VET sees every animal belonging to any farmer assigned to them
 *     (read-only) including the current compliance status.
 *   - The system rejects duplicate ear-tags both by validating up-front
 *     and via a UNIQUE constraint at the database level.
 *   - Animals carry a producer brand and a zonal brand for traceability.
 *   - Animals can optionally be linked to a booking; the Bookings panel
 *     uses this link to reconcile booked count vs captured count.
 */
public class LivestockPanel extends JPanel {

    private final User currentUser;
    private final LivestockDAO dao = new LivestockDAO();
    private final BookingDAO bookingDao = new BookingDAO();
    private final AuditDAO audit = new AuditDAO();

    private final boolean isFarmer;
    private final boolean isVet;
    private final boolean isStaff;     // STAFF or ADMIN

    private final DefaultTableModel model;
    private final JTable table;

    public LivestockPanel(User user) {
        this.currentUser = user;
        this.isFarmer = "FARMER".equals(user.getRole());
        this.isVet    = "VET".equals(user.getRole());
        this.isStaff  = "STAFF".equals(user.getRole()) || "ADMIN".equals(user.getRole());

        // Hide the Weight column for farmers; weight is staff-only.
        String[] cols = isFarmer
                ? new String[]{"ID","Ear Tag","Region","Breed","Age (m)","Producer brand","Zonal brand","Origin","Vacc.","Vet","Compliance","Booking"}
                : new String[]{"ID","Ear Tag","Farmer","Region","Breed","Age (m)","Weight (kg)","Producer brand","Zonal brand","Origin","Vacc.","Vet","Compliance","Booking"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(22);

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Livestock Capture & Traceability");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (isFarmer || isStaff) {
            JButton bAdd = new JButton("Add Livestock");
            bAdd.addActionListener(e -> openAddDialog());
            south.add(bAdd);
        }
        if (isStaff) {
            JButton bWeight = new JButton("Set Weight");
            bWeight.addActionListener(e -> setWeight());
            south.add(bWeight);
        }
        if (isFarmer || isStaff) {
            JButton bDelete = new JButton("Delete");
            bDelete.addActionListener(e -> deleteSelected());
            south.add(bDelete);
        }
        JButton bRefresh = new JButton("Refresh");
        bRefresh.addActionListener(e -> reload());
        south.add(bRefresh);
        add(south, BorderLayout.SOUTH);

        reload();
    }

    private List<Livestock> loadList() {
        if (isFarmer) return dao.findByFarmer(currentUser.getUserId());
        if (isVet)    return dao.findForVet(currentUser.getUserId());
        return dao.findAll();
    }

    private void reload() {
        model.setRowCount(0);
        for (Livestock l : loadList()) {
            String region = StringManipulationModule.parseEarTagRegion(l.getEarTag());
            String compliance = l.getComplianceStatus() == null ? "NOT_CHECKED" : l.getComplianceStatus();
            String booking = l.getBookingId() == null ? "" : ("#" + l.getBookingId());
            if (isFarmer) {
                model.addRow(new Object[]{
                        l.getLivestockId(), l.getEarTag(), region, l.getBreed(), l.getAgeMonths(),
                        l.getProducerBrand(), l.getZonalBrand(),
                        l.getFarmOrigin(), l.getVaccination(),
                        l.isVetCertified() ? "YES" : "NO", compliance, booking});
            } else {
                model.addRow(new Object[]{
                        l.getLivestockId(), l.getEarTag(), l.getFarmerName(), region, l.getBreed(),
                        l.getAgeMonths(), l.getWeightKg(),
                        l.getProducerBrand(), l.getZonalBrand(),
                        l.getFarmOrigin(), l.getVaccination(),
                        l.isVetCertified() ? "YES" : "NO", compliance, booking});
            }
        }
    }

    private Integer selectedLivestockId() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        return (Integer) model.getValueAt(row, 0);
    }

    private void openAddDialog() {
        JTextField tTag      = new JTextField("BW-LOB-0010");
        JTextField tBreed    = new JTextField("Tswana");
        JTextField tAge      = new JTextField("24");
        JTextField tOrigin   = new JTextField();
        JTextField tVacc     = new JTextField("FMD, LSD");
        JTextField tProducer = new JTextField();
        JTextField tZonal    = new JTextField();
        JCheckBox  cVet      = new JCheckBox("Vet certified", true);

        // weight only editable for staff/admin; farmers leave it as 0
        JTextField tWeight = new JTextField(isFarmer ? "0" : "400");
        tWeight.setEnabled(!isFarmer);

        // booking dropdown is filtered by farmer
        int farmerId = isFarmer ? currentUser.getUserId() : -1;
        List<Booking> bookings = farmerId > 0 ? bookingDao.findByFarmer(farmerId) : bookingDao.findAll();
        Object[] bookingOpts = new Object[bookings.size() + 1];
        bookingOpts[0] = "-- none --";
        for (int i = 0; i < bookings.size(); i++) bookingOpts[i + 1] = bookings.get(i);
        JComboBox<Object> cBooking = new JComboBox<>(bookingOpts);

        JPanel form = new JPanel(new GridLayout(10, 2, 6, 6));
        form.add(new JLabel("Ear Tag (BW-XXX-####):")); form.add(tTag);
        form.add(new JLabel("Breed:"));                  form.add(tBreed);
        form.add(new JLabel("Age (months):"));           form.add(tAge);
        form.add(new JLabel("Weight (kg)" + (isFarmer ? " [staff sets this]:" : ":"))); form.add(tWeight);
        form.add(new JLabel("Farm origin:"));            form.add(tOrigin);
        form.add(new JLabel("Vaccinations (csv):"));     form.add(tVacc);
        form.add(new JLabel("Producer brand:"));         form.add(tProducer);
        form.add(new JLabel("Zonal brand:"));            form.add(tZonal);
        form.add(new JLabel("Link to booking:"));        form.add(cBooking);
        form.add(new JLabel(""));                        form.add(cVet);

        int r = JOptionPane.showConfirmDialog(this, form, "Add Livestock", JOptionPane.OK_CANCEL_OPTION);
        if (r != JOptionPane.OK_OPTION) return;

        String tag = tTag.getText().trim();
        if (!RegexModule.isValidEarTag(tag)) {
            JOptionPane.showMessageDialog(this, "Invalid ear-tag. Format: BW-LOB-0001");
            return;
        }
        if (dao.earTagExists(tag)) {
            JOptionPane.showMessageDialog(this,
                    "Ear-tag '" + tag + "' is already registered. Duplicate ear-tags are not allowed.",
                    "Duplicate ear-tag", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (tProducer.getText().trim().isEmpty() || tZonal.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Producer brand and zonal brand are required for traceability.");
            return;
        }

        try {
            Livestock l = new Livestock();
            l.setEarTag(tag);
            l.setFarmerId(isFarmer ? currentUser.getUserId() : pickFarmerId());
            l.setBreed(tBreed.getText().trim());
            l.setAgeMonths(Integer.parseInt(tAge.getText().trim()));
            l.setWeightKg(isFarmer ? 0.0 : Double.parseDouble(tWeight.getText().trim()));
            l.setFarmOrigin(tOrigin.getText().trim());
            String[] vacs = StringManipulationModule.splitVaccinations(tVacc.getText());
            l.setVaccination(StringManipulationModule.joinVaccinations(vacs));
            l.setProducerBrand(tProducer.getText().trim());
            l.setZonalBrand(tZonal.getText().trim());
            l.setVetCertified(cVet.isSelected());
            Object sel = cBooking.getSelectedItem();
            if (sel instanceof Booking) l.setBookingId(((Booking) sel).getBookingId());

            if (dao.add(l)) {
                audit.log(currentUser, "LIVESTOCK_ADD", "LIVESTOCK", l.getEarTag(),
                        "breed=" + l.getBreed() + " booking=" + l.getBookingId());
                reload();
            } else JOptionPane.showMessageDialog(this, "Insert failed.");
        } catch (SQLException sqlEx) {
            String msg = sqlEx.getMessage() == null ? "" : sqlEx.getMessage();
            if (msg.toLowerCase().contains("duplicate"))
                JOptionPane.showMessageDialog(this, "Duplicate ear-tag rejected by database.",
                        "Duplicate ear-tag", JOptionPane.ERROR_MESSAGE);
            else
                JOptionPane.showMessageDialog(this, "Database error: " + msg);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage());
        }
    }

    /** Staff/admin: when adding livestock without acting as a farmer themselves,
     *  default to the booking's farmer. We just default to current user as a
     *  placeholder; the form has no farmer picker because staff usually capture
     *  on behalf of the booking owner. Customise as needed. */
    private int pickFarmerId() { return currentUser.getUserId(); }

    private void setWeight() {
        Integer id = selectedLivestockId();
        if (id == null) { JOptionPane.showMessageDialog(this, "Select a row first."); return; }
        String s = JOptionPane.showInputDialog(this, "Carcass weight (kg) for animal #" + id + ":");
        if (s == null) return;
        try {
            double w = Double.parseDouble(s.trim());
            if (w <= 0) throw new IllegalArgumentException("must be > 0");
            if (dao.updateWeight(id, w)) {
                audit.log(currentUser, "LIVESTOCK_WEIGHT", "LIVESTOCK", String.valueOf(id),
                        "new weight=" + w + " kg");
                reload();
            } else JOptionPane.showMessageDialog(this, "Update failed.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid weight: " + ex.getMessage());
        }
    }

    private void deleteSelected() {
        Integer id = selectedLivestockId();
        if (id == null) { JOptionPane.showMessageDialog(this, "Select a row first."); return; }
        Livestock l = dao.findById(id);
        if (l == null) return;
        if (isFarmer && l.getFarmerId() != currentUser.getUserId()) {
            JOptionPane.showMessageDialog(this, "You can only delete your own animals.");
            return;
        }
        int r = JOptionPane.showConfirmDialog(this, "Delete animal " + l.getEarTag() + "?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;
        if (dao.delete(id)) {
            audit.log(currentUser, "LIVESTOCK_DELETE", "LIVESTOCK", l.getEarTag(),
                    "farmer_id=" + l.getFarmerId());
            reload();
        } else JOptionPane.showMessageDialog(this, "Delete failed.");
    }
}

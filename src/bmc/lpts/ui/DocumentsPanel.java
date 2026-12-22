package bmc.lpts.ui;

import bmc.lpts.dao.BookingDAO;
import bmc.lpts.dao.DocumentDAO;
import bmc.lpts.model.Booking;
import bmc.lpts.model.Document;
import bmc.lpts.model.User;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * Document repository.
 *
 *   - FARMER  -> uploads movement permits, farmer declarations, police permits
 *                etc., and sees their own documents.
 *   - VET     -> sees the documents of every farmer assigned to them.
 *   - STAFF / ADMIN -> sees every document and can upload too.
 *
 * Files are copied into  ~/.lpts/uploads/<farmerId>/  so the desktop
 * application keeps a self-contained copy on disk; the database row
 * stores the absolute path so the file can be opened with one click.
 */
public class DocumentsPanel extends JPanel {

    private final User user;
    private final boolean isFarmer;
    private final boolean isVet;
    private final boolean isStaff;

    private final DocumentDAO dao = new DocumentDAO();
    private final BookingDAO  bookingDao = new BookingDAO();

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID","Uploaded","Farmer","Type","File","Booking","Notes"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public DocumentsPanel(User user) {
        this.user = user;
        this.isFarmer = "FARMER".equals(user.getRole());
        this.isVet    = "VET".equals(user.getRole());
        this.isStaff  = "STAFF".equals(user.getRole()) || "ADMIN".equals(user.getRole());

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Documents - Movement Permits, Declarations, Police Permits");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        table.setRowHeight(22);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (isFarmer || isStaff) {
            JButton bUpload = new JButton("Upload Document");
            bUpload.addActionListener(e -> upload());
            south.add(bUpload);
        }
        JButton bOpen = new JButton("Open Selected");
        bOpen.addActionListener(e -> openSelected());
        south.add(bOpen);
        if (isFarmer || isStaff) {
            JButton bDelete = new JButton("Delete Selected");
            bDelete.addActionListener(e -> deleteSelected());
            south.add(bDelete);
        }
        JButton bRefresh = new JButton("Refresh");
        bRefresh.addActionListener(e -> reload());
        south.add(bRefresh);
        add(south, BorderLayout.SOUTH);

        reload();
    }

    private void reload() {
        model.setRowCount(0);
        List<Document> list;
        if (isFarmer)      list = dao.findByFarmer(user.getUserId());
        else if (isVet)    list = dao.findForVet(user.getUserId());
        else               list = dao.findAll();
        for (Document d : list) {
            model.addRow(new Object[]{d.getDocumentId(), d.getUploadedAt(),
                    d.getFarmerName(), d.getDocType(), d.getFileName(),
                    d.getBookingId() == null ? "" : ("#" + d.getBookingId()),
                    d.getNotes()});
        }
    }

    private void upload() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose document to upload");
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File src = fc.getSelectedFile();

        JComboBox<String> cType = new JComboBox<>(new String[]{
                "MOVEMENT_PERMIT", "FARMER_DECLARATION", "POLICE_PERMIT", "OTHER"});
        JTextField tNotes = new JTextField();

        // booking dropdown
        int farmerId = isFarmer ? user.getUserId() : -1;
        List<Booking> bookings = farmerId > 0 ? bookingDao.findByFarmer(farmerId) : bookingDao.findAll();
        Object[] bookingOpts = new Object[bookings.size() + 1];
        bookingOpts[0] = "-- none --";
        for (int i = 0; i < bookings.size(); i++) bookingOpts[i + 1] = bookings.get(i);
        JComboBox<Object> cBooking = new JComboBox<>(bookingOpts);

        JPanel form = new JPanel(new GridLayout(4, 2, 6, 6));
        form.add(new JLabel("File:"));        form.add(new JLabel(src.getName()));
        form.add(new JLabel("Document type:"));form.add(cType);
        form.add(new JLabel("Link to booking:")); form.add(cBooking);
        form.add(new JLabel("Notes:"));        form.add(tNotes);

        int r = JOptionPane.showConfirmDialog(this, form, "Upload Document", JOptionPane.OK_CANCEL_OPTION);
        if (r != JOptionPane.OK_OPTION) return;

        try {
            int targetFarmer = isFarmer ? user.getUserId() : pickFarmer(cBooking);
            Path dir = Paths.get(System.getProperty("user.home"), ".lpts", "uploads", String.valueOf(targetFarmer));
            Files.createDirectories(dir);
            String stamped = System.currentTimeMillis() + "_" + src.getName();
            Path dest = dir.resolve(stamped);
            Files.copy(src.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);

            Document d = new Document();
            d.setFarmerId(targetFarmer);
            Object sel = cBooking.getSelectedItem();
            if (sel instanceof Booking) d.setBookingId(((Booking) sel).getBookingId());
            d.setDocType((String) cType.getSelectedItem());
            d.setFileName(src.getName());
            d.setFilePath(dest.toAbsolutePath().toString());
            d.setNotes(tNotes.getText().trim());
            if (dao.save(d)) reload();
            else JOptionPane.showMessageDialog(this, "Saving the document record failed.");
        } catch (IOException ioEx) {
            JOptionPane.showMessageDialog(this, "Could not store the file: " + ioEx.getMessage());
        }
    }

    private int pickFarmer(JComboBox<Object> cBooking) {
        Object sel = cBooking.getSelectedItem();
        if (sel instanceof Booking) return ((Booking) sel).getFarmerId();
        return user.getUserId();
    }

    private Document selected() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        int id = (int) model.getValueAt(row, 0);
        for (Document d : dao.findAll()) if (d.getDocumentId() == id) return d;
        return null;
    }

    private void openSelected() {
        Document d = selected();
        if (d == null) { JOptionPane.showMessageDialog(this, "Select a document first."); return; }
        File f = new File(d.getFilePath());
        if (!f.exists()) { JOptionPane.showMessageDialog(this, "File missing on disk: " + d.getFilePath()); return; }
        try {
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(f);
            else JOptionPane.showMessageDialog(this, "Stored at: " + f.getAbsolutePath());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not open the file: " + ex.getMessage());
        }
    }

    private void deleteSelected() {
        Document d = selected();
        if (d == null) { JOptionPane.showMessageDialog(this, "Select a document first."); return; }
        if (isFarmer && d.getFarmerId() != user.getUserId()) {
            JOptionPane.showMessageDialog(this, "You can only delete your own documents.");
            return;
        }
        int r = JOptionPane.showConfirmDialog(this, "Delete document '" + d.getFileName() + "'?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;
        if (dao.delete(d.getDocumentId())) {
            try { Files.deleteIfExists(Paths.get(d.getFilePath())); } catch (IOException ignore) {}
            reload();
        } else {
            JOptionPane.showMessageDialog(this, "Delete failed.");
        }
    }
}

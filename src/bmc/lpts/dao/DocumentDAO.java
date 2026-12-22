package bmc.lpts.dao;

import bmc.lpts.db.DBConnection;
import bmc.lpts.model.Document;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DocumentDAO {

    public boolean save(Document d) {
        String sql = "INSERT INTO documents(farmer_id,booking_id,doc_type,file_name,file_path,notes) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, d.getFarmerId());
            if (d.getBookingId() == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, d.getBookingId());
            ps.setString(3, d.getDocType());
            ps.setString(4, d.getFileName());
            ps.setString(5, d.getFilePath());
            ps.setString(6, d.getNotes());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean delete(int documentId) {
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(
                "DELETE FROM documents WHERE document_id=?")) {
            ps.setInt(1, documentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public List<Document> findByFarmer(int farmerId) {
        return list("SELECT d.*, u.full_name FROM documents d JOIN users u ON d.farmer_id=u.user_id "
                  + "WHERE d.farmer_id=? ORDER BY d.uploaded_at DESC", farmerId);
    }

    public List<Document> findAll() {
        List<Document> out = new ArrayList<>();
        String sql = "SELECT d.*, u.full_name FROM documents d JOIN users u ON d.farmer_id=u.user_id "
                   + "ORDER BY d.uploaded_at DESC";
        try (Statement st = DBConnection.getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) out.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    /** Documents from any farmer assigned to the given vet. */
    public List<Document> findForVet(int vetId) {
        List<Document> out = new ArrayList<>();
        String sql = "SELECT d.*, u.full_name FROM documents d "
                   + "JOIN users u ON d.farmer_id=u.user_id "
                   + "JOIN vet_assignments a ON a.farmer_id=d.farmer_id "
                   + "WHERE a.vet_id=? ORDER BY d.uploaded_at DESC";
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, vetId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(map(rs)); }
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    private List<Document> list(String sql, int id) {
        List<Document> out = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(map(rs)); }
        } catch (SQLException e) { e.printStackTrace(); }
        return out;
    }

    private Document map(ResultSet rs) throws SQLException {
        Document d = new Document();
        d.setDocumentId(rs.getInt("document_id"));
        d.setFarmerId(rs.getInt("farmer_id"));
        int b = rs.getInt("booking_id"); if (!rs.wasNull()) d.setBookingId(b);
        d.setDocType(rs.getString("doc_type"));
        d.setFileName(rs.getString("file_name"));
        d.setFilePath(rs.getString("file_path"));
        d.setNotes(rs.getString("notes"));
        d.setUploadedAt(rs.getTimestamp("uploaded_at"));
        try { d.setFarmerName(rs.getString("full_name")); } catch (SQLException ignore) {}
        return d;
    }
}

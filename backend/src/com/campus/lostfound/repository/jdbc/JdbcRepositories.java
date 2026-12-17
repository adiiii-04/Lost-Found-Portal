package com.campus.lostfound.repository.jdbc;

import com.campus.lostfound.model.*;
import com.campus.lostfound.model.Enums.*;
import com.campus.lostfound.repository.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Standard JDBC Repository implementations backed by relational SQL tables (users, items, images, claims, status_history).
 */
public final class JdbcRepositories {

    private JdbcRepositories() {}

    public static final class JdbcUserRepository implements UserRepository {
        private final JdbcConnectionManager cm;

        public JdbcUserRepository(JdbcConnectionManager cm) { this.cm = cm; }

        @Override
        public List<User> findAll() {
            List<User> list = new ArrayList<>();
            String sql = "SELECT id, full_name, college_email, password_hash, password_salt, role, department, campus_id_no, phone, created_at FROM users";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapUser(rs));
                return list;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public Optional<User> findById(String id) {
            String sql = "SELECT id, full_name, college_email, password_hash, password_salt, role, department, campus_id_no, phone, created_at FROM users WHERE id = ?";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapUser(rs)) : Optional.empty();
                }
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public Optional<User> findByEmail(String collegeEmail) {
            String sql = "SELECT id, full_name, college_email, password_hash, password_salt, role, department, campus_id_no, phone, created_at FROM users WHERE LOWER(college_email) = LOWER(?)";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, collegeEmail);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapUser(rs)) : Optional.empty();
                }
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public User save(User u) {
            String sql = """
                INSERT INTO users (id, full_name, college_email, password_hash, password_salt, role, department, campus_id_no, phone, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, u.getId());
                ps.setString(2, u.getFullName());
                ps.setString(3, u.getCollegeEmail());
                ps.setString(4, u.getPasswordHash());
                ps.setString(5, u.getPasswordSalt());
                ps.setString(6, u.getRole().name());
                ps.setString(7, u.getDepartment());
                ps.setString(8, u.getCampusIdNo());
                ps.setString(9, u.getPhone());
                ps.setString(10, u.getCreatedAt());
                ps.executeUpdate();
                return u;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        private User mapUser(ResultSet rs) throws SQLException {
            return new User(
                rs.getString("id"), rs.getString("full_name"), rs.getString("college_email"),
                rs.getString("password_hash"), rs.getString("password_salt"),
                UserRole.fromString(rs.getString("role")), rs.getString("department"),
                rs.getString("campus_id_no"), rs.getString("phone"), rs.getString("created_at")
            );
        }
    }

    public static final class JdbcItemRepository implements ItemRepository {
        private final JdbcConnectionManager cm;

        public JdbcItemRepository(JdbcConnectionManager cm) { this.cm = cm; }

        @Override
        public List<Item> findAll() {
            List<Item> list = new ArrayList<>();
            String sql = "SELECT * FROM items ORDER BY created_at DESC";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapItem(rs));
                return list;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public Optional<Item> findById(String id) {
            String sql = "SELECT * FROM items WHERE id = ?";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapItem(rs)) : Optional.empty();
                }
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public Item save(Item item) {
            boolean exists = findById(item.getId()).isPresent();
            String sql = exists
                ? "UPDATE items SET report_type=?, title=?, category=?, location=?, event_date=?, description=?, distinguishing_marks=?, status=?, image_id=?, qr_tag_code=?, updated_at=? WHERE id=?"
                : "INSERT INTO items (report_type, title, category, location, event_date, description, distinguishing_marks, status, image_id, qr_tag_code, updated_at, id, reporter_id, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, item.getReportType().name());
                ps.setString(2, item.getTitle());
                ps.setString(3, item.getCategory());
                ps.setString(4, item.getLocation());
                ps.setString(5, item.getEventDate());
                ps.setString(6, item.getDescription());
                ps.setString(7, item.getDistinguishingMarks());
                ps.setString(8, item.getStatus().name());
                ps.setString(9, item.getImageId());
                ps.setString(10, item.getQrTagCode());
                ps.setString(11, item.getUpdatedAt());
                ps.setString(12, item.getId());
                if (!exists) {
                    ps.setString(13, item.getReporterId());
                    ps.setString(14, item.getCreatedAt());
                }
                ps.executeUpdate();
                return item;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public boolean deleteById(String id) {
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM items WHERE id = ?")) {
                ps.setString(1, id);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        private Item mapItem(ResultSet rs) throws SQLException {
            return new Item(
                rs.getString("id"), ReportType.fromString(rs.getString("report_type")),
                rs.getString("title"), rs.getString("category"), rs.getString("location"),
                rs.getString("event_date"), rs.getString("description"), rs.getString("distinguishing_marks"),
                ItemStatus.fromString(rs.getString("status")), rs.getString("reporter_id"),
                rs.getString("image_id"), rs.getString("qr_tag_code"),
                rs.getString("created_at"), rs.getString("updated_at")
            );
        }
    }

    public static final class JdbcImageRepository implements ImageRepository {
        private final JdbcConnectionManager cm;

        public JdbcImageRepository(JdbcConnectionManager cm) { this.cm = cm; }

        @Override
        public List<ItemImage> findAll() {
            List<ItemImage> list = new ArrayList<>();
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM images"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapImg(rs));
                return list;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public Optional<ItemImage> findById(String id) {
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM images WHERE id = ?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(mapImg(rs)) : Optional.empty(); }
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public Optional<ItemImage> findByItemId(String itemId) {
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM images WHERE item_id = ?")) {
                ps.setString(1, itemId);
                try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(mapImg(rs)) : Optional.empty(); }
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public ItemImage save(ItemImage img) {
            boolean exists = findById(img.getId()).isPresent();
            String sql = exists
                ? "UPDATE images SET item_id=?, file_name=?, file_path=?, mime_type=?, file_size=? WHERE id=?"
                : "INSERT INTO images (item_id, file_name, file_path, mime_type, file_size, id, uploaded_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, img.getItemId());
                ps.setString(2, img.getFileName());
                ps.setString(3, img.getFilePath());
                ps.setString(4, img.getMimeType());
                ps.setLong(5, img.getFileSize());
                ps.setString(6, img.getId());
                if (!exists) {
                    ps.setString(7, img.getUploadedBy());
                    ps.setString(8, img.getCreatedAt());
                }
                ps.executeUpdate();
                return img;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public boolean deleteByItemId(String itemId) {
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM images WHERE item_id = ?")) {
                ps.setString(1, itemId);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        private ItemImage mapImg(ResultSet rs) throws SQLException {
            return new ItemImage(
                rs.getString("id"), rs.getString("item_id"), rs.getString("file_name"),
                rs.getString("file_path"), rs.getString("mime_type"), rs.getLong("file_size"),
                rs.getString("uploaded_by"), rs.getString("created_at")
            );
        }
    }

    public static final class JdbcClaimRepository implements ClaimRepository {
        private final JdbcConnectionManager cm;

        public JdbcClaimRepository(JdbcConnectionManager cm) { this.cm = cm; }

        @Override
        public List<Claim> findAll() {
            List<Claim> list = new ArrayList<>();
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM claims ORDER BY created_at DESC"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapClaim(rs));
                return list;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public Optional<Claim> findById(String id) {
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM claims WHERE id = ?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(mapClaim(rs)) : Optional.empty(); }
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public List<Claim> findByItemId(String itemId) {
            List<Claim> list = new ArrayList<>();
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM claims WHERE item_id = ? ORDER BY created_at DESC")) {
                ps.setString(1, itemId);
                try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapClaim(rs)); }
                return list;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public List<Claim> findByClaimantId(String claimantId) {
            List<Claim> list = new ArrayList<>();
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM claims WHERE claimant_id = ? ORDER BY created_at DESC")) {
                ps.setString(1, claimantId);
                try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapClaim(rs)); }
                return list;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public Claim save(Claim cl) {
            boolean exists = findById(cl.getId()).isPresent();
            String sql = exists
                ? "UPDATE claims SET proof_details=?, contact_note=?, claim_status=?, handover_notes=?, verified_by=?, updated_at=? WHERE id=?"
                : "INSERT INTO claims (proof_details, contact_note, claim_status, handover_notes, verified_by, updated_at, id, item_id, claimant_id, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, cl.getProofDetails());
                ps.setString(2, cl.getContactNote());
                ps.setString(3, cl.getClaimStatus().name());
                ps.setString(4, cl.getHandoverNotes());
                ps.setString(5, cl.getVerifiedBy());
                ps.setString(6, cl.getUpdatedAt());
                ps.setString(7, cl.getId());
                if (!exists) {
                    ps.setString(8, cl.getItemId());
                    ps.setString(9, cl.getClaimantId());
                    ps.setString(10, cl.getCreatedAt());
                }
                ps.executeUpdate();
                return cl;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public boolean deleteByItemId(String itemId) {
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM claims WHERE item_id = ?")) {
                ps.setString(1, itemId);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        private Claim mapClaim(ResultSet rs) throws SQLException {
            return new Claim(
                rs.getString("id"), rs.getString("item_id"), rs.getString("claimant_id"),
                rs.getString("proof_details"), rs.getString("contact_note"),
                ClaimStatus.fromString(rs.getString("claim_status")),
                rs.getString("handover_notes"), rs.getString("verified_by"),
                rs.getString("created_at"), rs.getString("updated_at")
            );
        }
    }

    public static final class JdbcStatusHistoryRepository implements StatusHistoryRepository {
        private final JdbcConnectionManager cm;

        public JdbcStatusHistoryRepository(JdbcConnectionManager cm) { this.cm = cm; }

        @Override
        public List<StatusHistory> findByItemId(String itemId) {
            List<StatusHistory> list = new ArrayList<>();
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM status_history WHERE item_id = ? ORDER BY created_at ASC")) {
                ps.setString(1, itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new StatusHistory(
                            rs.getString("id"), rs.getString("item_id"), rs.getString("previous_status"),
                            rs.getString("new_status"), rs.getString("changed_by"),
                            rs.getString("note"), rs.getString("created_at")
                        ));
                    }
                }
                return list;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public StatusHistory save(StatusHistory entry) {
            String sql = "INSERT INTO status_history (id, item_id, previous_status, new_status, changed_by, note, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, entry.getId());
                ps.setString(2, entry.getItemId());
                ps.setString(3, entry.getPreviousStatus());
                ps.setString(4, entry.getNewStatus());
                ps.setString(5, entry.getChangedBy());
                ps.setString(6, entry.getNote());
                ps.setString(7, entry.getCreatedAt());
                ps.executeUpdate();
                return entry;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }

        @Override
        public boolean deleteByItemId(String itemId) {
            try (Connection c = cm.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM status_history WHERE item_id = ?")) {
                ps.setString(1, itemId);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) { throw new RuntimeException(e); }
        }
    }
}

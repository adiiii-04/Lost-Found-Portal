package com.campus.lostfound.repository.file;

import com.campus.lostfound.config.AppConfig;
import com.campus.lostfound.model.*;
import com.campus.lostfound.model.Enums.*;
import com.campus.lostfound.util.JsonUtil;
import com.campus.lostfound.util.SecurityUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe, zero-dependency relational table persistence backed by JSON table files
 * in data/. Automatically initializes LNCT Bhopal seed records on first startup.
 */
public class FileDataStore {

    private final Path dataDir;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    private final Map<String, User> users = new LinkedHashMap<>();
    private final Map<String, Item> items = new LinkedHashMap<>();
    private final Map<String, ItemImage> images = new LinkedHashMap<>();
    private final Map<String, Claim> claims = new LinkedHashMap<>();
    private final List<StatusHistory> statusHistory = new ArrayList<>();

    public FileDataStore() {
        this(AppConfig.DATA_DIR);
    }

    public FileDataStore(Path dataDir) {
        this.dataDir = dataDir;
        initialize();
    }

    private void initialize() {
        lock.writeLock().lock();
        try {
            Files.createDirectories(dataDir);
            Files.createDirectories(AppConfig.UPLOADS_DIR);
            Path usersFile = dataDir.resolve("users.json");
            if (!Files.exists(usersFile)) {
                seedInitialData();
                persistAllLocked();
            } else {
                loadAllLocked();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to initialize data store in " + dataDir, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public <T> T read(java.util.function.Supplier<T> action) {
        lock.readLock().lock();
        try {
            return action.get();
        } finally {
            lock.readLock().unlock();
        }
    }

    public <T> T write(java.util.function.Supplier<T> action) {
        lock.writeLock().lock();
        try {
            T result = action.get();
            persistAllLocked();
            return result;
        } finally {
            lock.writeLock().unlock();
        }
    }

    Map<String, User> usersMap() { return users; }
    Map<String, Item> itemsMap() { return items; }
    Map<String, ItemImage> imagesMap() { return images; }
    Map<String, Claim> claimsMap() { return claims; }
    List<StatusHistory> historyList() { return statusHistory; }

    private void seedInitialData() {
        // Users
        addSeedUser("usr-admin-01", "Dr. Ananya Deshmukh (Admin)", "admin@lnct.ac.in", "Admin@123",
            "lnct-salt-admin", UserRole.ADMIN, "Student Welfare Office", "EMP-LNCT-001", "+91-98260-11001", "2026-12-01 09:00:00");
        addSeedUser("usr-staff-01", "Prof. Rajesh Tiwari", "rajesh.tiwari@lnct.ac.in", "Staff@123",
            "lnct-salt-staff", UserRole.STAFF, "Central Library", "EMP-LNCT-104", "+91-98260-22014", "2026-12-02 10:15:00");
        addSeedUser("usr-student-01", "Aarav Sharma", "aarav.sharma@lnct.ac.in", "Student@123",
            "lnct-salt-stu01", UserRole.STUDENT, "CSE (3rd Year)", "0103CS241012", "+91-98260-33045", "2026-12-03 11:30:00");
        addSeedUser("usr-student-02", "Priya Verma", "priya.verma@lnct.ac.in", "Student@123",
            "lnct-salt-stu02", UserRole.STUDENT, "ECE (2nd Year)", "0103EC251044", "+91-98260-44089", "2026-12-04 14:20:00");
        addSeedUser("usr-student-03", "Rohan Patel", "rohan.patel@lnct.ac.in", "Student@123",
            "lnct-salt-stu03", UserRole.STUDENT, "IT (4th Year)", "0103IT231078", "+91-98260-55102", "2026-12-05 16:00:00");

        // Images
        addSeedImage("img-001", "itm-001", "id-card.svg", "/assets/seed-items/id-card.svg", "image/svg+xml", 2048, "usr-staff-01", "2026-12-14 10:30:00");
        addSeedImage("img-002", "itm-002", "water-bottle.svg", "/assets/seed-items/water-bottle.svg", "image/svg+xml", 2048, "usr-student-01", "2026-12-15 13:15:00");
        addSeedImage("img-003", "itm-003", "earphones.svg", "/assets/seed-items/earphones.svg", "image/svg+xml", 2048, "usr-student-02", "2026-12-15 16:40:00");
        addSeedImage("img-004", "itm-004", "calculator.svg", "/assets/seed-items/calculator.svg", "image/svg+xml", 2048, "usr-student-03", "2026-12-16 09:50:00");
        addSeedImage("img-005", "itm-005", "backpack.svg", "/assets/seed-items/backpack.svg", "image/svg+xml", 2048, "usr-staff-01", "2026-12-16 11:20:00");
        addSeedImage("img-006", "itm-006", "textbook.svg", "/assets/seed-items/textbook.svg", "image/svg+xml", 2048, "usr-student-01", "2026-12-10 15:00:00");
        addSeedImage("img-007", "itm-007", "keychain.svg", "/assets/seed-items/keychain.svg", "image/svg+xml", 2048, "usr-student-03", "2026-12-16 17:10:00");

        // Items
        items.put("itm-001", new Item("itm-001", ReportType.FOUND, "ID card", "ID Cards & Documents", "Library", "2026-12-14",
            "LNCT student college ID card found near the second-floor reading room reference desk.",
            "Blue lanyard with metal clip; initials R.K. visible on the front sleeve.",
            ItemStatus.CLAIM_PENDING, "usr-staff-01", "img-001", "LNCT-QR-LIB-01",
            "2026-12-14 10:30:00", "2026-12-15 09:10:00"));

        items.put("itm-002", new Item("itm-002", ReportType.LOST, "Water bottle", "Accessories & Bottles", "Canteen", "2026-12-15",
            "Matte navy-blue insulated stainless steel water bottle (750 ml) left at the corner table after lunch.",
            "Small white LNCT TechFest sticker near the base and a slight dent on the cap.",
            ItemStatus.OPEN, "usr-student-01", "img-002", null,
            "2026-12-15 13:15:00", "2026-12-15 13:15:00"));

        items.put("itm-003", new Item("itm-003", ReportType.LOST, "Earphones", "Electronics", "Main Block", "2026-12-15",
            "Black wireless neckband earphones misplaced near Main Block Lecture Hall 204.",
            "Red silicone ear-tips and a silver scratch on the left magnetic earbud.",
            ItemStatus.OPEN, "usr-student-02", "img-003", null,
            "2026-12-15 16:40:00", "2026-12-15 16:40:00"));

        items.put("itm-004", new Item("itm-004", ReportType.FOUND, "Calculator", "Electronics", "Labs", "2026-12-16",
            "Casio fx-991EX ClassWiz scientific calculator found on Workbench 7 after the afternoon ECE lab.",
            "Slide-on black cover has a small yellow sticky-note label inside.",
            ItemStatus.OPEN, "usr-student-03", "img-004", "LNCT-QR-LAB-07",
            "2026-12-16 09:50:00", "2026-12-16 09:50:00"));

        items.put("itm-005", new Item("itm-005", ReportType.FOUND, "Blue Laptop Backpack", "Bags & Wallets", "Main Block", "2026-12-16",
            "Navy blue Wildcraft backpack found unattended outside Auditorium Corridor after seminar.",
            "Contains a spiral notebook and a USB-C charger cable in the front zip pocket.",
            ItemStatus.OPEN, "usr-staff-01", "img-005", null,
            "2026-12-16 11:20:00", "2026-12-16 11:20:00"));

        items.put("itm-006", new Item("itm-006", ReportType.LOST, "Engineering Mathematics-III Textbook", "Books & Stationery", "Library", "2026-12-10",
            "Hardbound Engineering Mathematics-III textbook by B.S. Grewal left on the photocopier counter.",
            "Name written lightly on page 3 with sticky tabs marking Laplace Transform chapters.",
            ItemStatus.RECOVERED, "usr-student-01", "img-006", null,
            "2026-12-10 15:00:00", "2026-12-12 12:00:00"));

        items.put("itm-007", new Item("itm-007", ReportType.FOUND, "Hostel Room Keychain", "Other", "Sports Area", "2026-12-16",
            "Set of two brass keys attached to an acrylic badminton shuttle keychain found near the basketball court.",
            "Tag number 204-B engraved on the small metal ring.",
            ItemStatus.CLAIM_PENDING, "usr-student-03", "img-007", null,
            "2026-12-16 17:10:00", "2026-12-16 18:30:00"));

        // Claims
        claims.put("clm-001", new Claim("clm-001", "itm-001", "usr-student-02",
            "The ID card belongs to my classmate Rahul Kulkarni (Enrollment 0103EC251089); it has a blue LNCT lanyard with a faded library barcode sticker on the back.",
            "Can collect from Central Library desk between 1:00 PM and 2:00 PM with valid verification.",
            ClaimStatus.PENDING, null, null, "2026-12-15 09:10:00", "2026-12-15 09:10:00"));

        claims.put("clm-002", new Claim("clm-002", "itm-007", "usr-student-01",
            "This is my hostel room key (Room 204-B). The ring has two brass keys: main door key + cupboard key with the shuttlecock charm.",
            "Available near Sports Complex or Hostel Block B after 4:30 PM.",
            ClaimStatus.PENDING, null, null, "2026-12-16 18:30:00", "2026-12-16 18:30:00"));

        claims.put("clm-003", new Claim("clm-003", "itm-006", "usr-student-01",
            "My signature and enrollment number are on page 3; green bookmark on Chapter 11.",
            "Collected from Library Lost & Found shelf.",
            ClaimStatus.HANDED_OVER, "Verified student enrollment and page-3 signature. Book returned to Aarav Sharma.",
            "usr-staff-01", "2026-12-11 10:00:00", "2026-12-12 12:00:00"));

        // Status History
        statusHistory.add(new StatusHistory("hst-001", "itm-001", null, "OPEN", "usr-staff-01", "Found item reported at Central Library desk.", "2026-12-14 10:30:00"));
        statusHistory.add(new StatusHistory("hst-002", "itm-001", "OPEN", "CLAIM_PENDING", "usr-student-02", "Claim submitted with enrollment & lanyard details.", "2026-12-15 09:10:00"));
        statusHistory.add(new StatusHistory("hst-003", "itm-002", null, "OPEN", "usr-student-01", "Lost water bottle reported near Canteen.", "2026-12-15 13:15:00"));
        statusHistory.add(new StatusHistory("hst-004", "itm-003", null, "OPEN", "usr-student-02", "Lost earphones reported at Main Block.", "2026-12-15 16:40:00"));
        statusHistory.add(new StatusHistory("hst-005", "itm-004", null, "OPEN", "usr-student-03", "Found calculator reported in ECE Labs.", "2026-12-16 09:50:00"));
        statusHistory.add(new StatusHistory("hst-006", "itm-005", null, "OPEN", "usr-staff-01", "Found backpack deposited at Main Block.", "2026-12-16 11:20:00"));
        statusHistory.add(new StatusHistory("hst-007", "itm-006", null, "OPEN", "usr-student-01", "Lost textbook reported at Library.", "2026-12-10 15:00:00"));
        statusHistory.add(new StatusHistory("hst-008", "itm-006", "OPEN", "CLAIM_PENDING", "usr-student-01", "Recovery claim logged by owner.", "2026-12-11 10:00:00"));
        statusHistory.add(new StatusHistory("hst-009", "itm-006", "CLAIM_PENDING", "RECOVERED", "usr-staff-01", "Verified page-3 signature & handed over textbook.", "2026-12-12 12:00:00"));
        statusHistory.add(new StatusHistory("hst-010", "itm-007", null, "OPEN", "usr-student-03", "Found keychain reported near Sports Area.", "2026-12-16 17:10:00"));
        statusHistory.add(new StatusHistory("hst-011", "itm-007", "OPEN", "CLAIM_PENDING", "usr-student-01", "Claim submitted with key & room tag details.", "2026-12-16 18:30:00"));
    }

    private void addSeedUser(String id, String name, String email, String rawPass, String salt,
                             UserRole role, String dept, String campusId, String phone, String createdAt) {
        String hash = SecurityUtil.hashPassword(rawPass, salt);
        users.put(id, new User(id, name, email, hash, salt, role, dept, campusId, phone, createdAt));
    }

    private void addSeedImage(String id, String itemId, String fileName, String filePath,
                              String mime, long size, String uploadedBy, String createdAt) {
        images.put(id, new ItemImage(id, itemId, fileName, filePath, mime, size, uploadedBy, createdAt));
    }

    private void persistAllLocked() {
        try {
            writeJsonFile("users.json", users.values().stream().map(this::userToMap).toList());
            writeJsonFile("items.json", items.values().stream().map(this::itemToMap).toList());
            writeJsonFile("images.json", images.values().stream().map(this::imageToMap).toList());
            writeJsonFile("claims.json", claims.values().stream().map(this::claimToMap).toList());
            writeJsonFile("status_history.json", statusHistory.stream().map(this::historyToMap).toList());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to persist data store", e);
        }
    }

    private void writeJsonFile(String fileName, List<Map<String, Object>> rows) throws IOException {
        Path target = dataDir.resolve(fileName);
        Path tmp = dataDir.resolve(fileName + ".tmp");
        Files.writeString(tmp, JsonUtil.stringifyPretty(rows), StandardCharsets.UTF_8);
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private void loadAllLocked() throws IOException {
        users.clear();
        for (Map<String, Object> m : readJsonRows("users.json")) {
            User u = mapToUser(m);
            users.put(u.getId(), u);
        }
        items.clear();
        for (Map<String, Object> m : readJsonRows("items.json")) {
            Item it = mapToItem(m);
            items.put(it.getId(), it);
        }
        images.clear();
        for (Map<String, Object> m : readJsonRows("images.json")) {
            ItemImage img = mapToImage(m);
            images.put(img.getId(), img);
        }
        claims.clear();
        for (Map<String, Object> m : readJsonRows("claims.json")) {
            Claim c = mapToClaim(m);
            claims.put(c.getId(), c);
        }
        statusHistory.clear();
        for (Map<String, Object> m : readJsonRows("status_history.json")) {
            statusHistory.add(mapToHistory(m));
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> readJsonRows(String fileName) throws IOException {
        Path p = dataDir.resolve(fileName);
        if (!Files.exists(p)) return List.of();
        String raw = Files.readString(p, StandardCharsets.UTF_8);
        List<Object> arr = JsonUtil.parseArray(raw);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object o : arr) {
            if (o instanceof Map<?, ?> map) {
                rows.add((Map<String, Object>) map);
            }
        }
        return rows;
    }

    private Map<String, Object> userToMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("full_name", u.getFullName());
        m.put("college_email", u.getCollegeEmail());
        m.put("password_hash", u.getPasswordHash());
        m.put("password_salt", u.getPasswordSalt());
        m.put("role", u.getRole().name());
        m.put("department", u.getDepartment());
        m.put("campus_id_no", u.getCampusIdNo());
        m.put("phone", u.getPhone());
        m.put("created_at", u.getCreatedAt());
        return m;
    }

    private User mapToUser(Map<String, Object> m) {
        return new User(
            JsonUtil.getString(m, "id"),
            JsonUtil.getString(m, "full_name"),
            JsonUtil.getString(m, "college_email"),
            JsonUtil.getString(m, "password_hash"),
            JsonUtil.getString(m, "password_salt"),
            UserRole.fromString(JsonUtil.getString(m, "role")),
            JsonUtil.getString(m, "department"),
            JsonUtil.getString(m, "campus_id_no"),
            JsonUtil.getString(m, "phone"),
            JsonUtil.getString(m, "created_at")
        );
    }

    private Map<String, Object> itemToMap(Item it) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", it.getId());
        m.put("report_type", it.getReportType().name());
        m.put("title", it.getTitle());
        m.put("category", it.getCategory());
        m.put("location", it.getLocation());
        m.put("event_date", it.getEventDate());
        m.put("description", it.getDescription());
        m.put("distinguishing_marks", it.getDistinguishingMarks());
        m.put("status", it.getStatus().name());
        m.put("reporter_id", it.getReporterId());
        m.put("image_id", it.getImageId());
        m.put("qr_tag_code", it.getQrTagCode());
        m.put("created_at", it.getCreatedAt());
        m.put("updated_at", it.getUpdatedAt());
        return m;
    }

    private Item mapToItem(Map<String, Object> m) {
        return new Item(
            JsonUtil.getString(m, "id"),
            ReportType.fromString(JsonUtil.getString(m, "report_type")),
            JsonUtil.getString(m, "title"),
            JsonUtil.getString(m, "category"),
            JsonUtil.getString(m, "location"),
            JsonUtil.getString(m, "event_date"),
            JsonUtil.getString(m, "description"),
            JsonUtil.getString(m, "distinguishing_marks"),
            ItemStatus.fromString(JsonUtil.getString(m, "status")),
            JsonUtil.getString(m, "reporter_id"),
            JsonUtil.getString(m, "image_id"),
            JsonUtil.getString(m, "qr_tag_code"),
            JsonUtil.getString(m, "created_at"),
            JsonUtil.getString(m, "updated_at")
        );
    }

    private Map<String, Object> imageToMap(ItemImage img) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", img.getId());
        m.put("item_id", img.getItemId());
        m.put("file_name", img.getFileName());
        m.put("file_path", img.getFilePath());
        m.put("mime_type", img.getMimeType());
        m.put("file_size", img.getFileSize());
        m.put("uploaded_by", img.getUploadedBy());
        m.put("created_at", img.getCreatedAt());
        return m;
    }

    private ItemImage mapToImage(Map<String, Object> m) {
        return new ItemImage(
            JsonUtil.getString(m, "id"),
            JsonUtil.getString(m, "item_id"),
            JsonUtil.getString(m, "file_name"),
            JsonUtil.getString(m, "file_path"),
            JsonUtil.getString(m, "mime_type"),
            JsonUtil.getLong(m, "file_size", 0),
            JsonUtil.getString(m, "uploaded_by"),
            JsonUtil.getString(m, "created_at")
        );
    }

    private Map<String, Object> claimToMap(Claim c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("item_id", c.getItemId());
        m.put("claimant_id", c.getClaimantId());
        m.put("proof_details", c.getProofDetails());
        m.put("contact_note", c.getContactNote());
        m.put("claim_status", c.getClaimStatus().name());
        m.put("handover_notes", c.getHandoverNotes());
        m.put("verified_by", c.getVerifiedBy());
        m.put("created_at", c.getCreatedAt());
        m.put("updated_at", c.getUpdatedAt());
        return m;
    }

    private Claim mapToClaim(Map<String, Object> m) {
        return new Claim(
            JsonUtil.getString(m, "id"),
            JsonUtil.getString(m, "item_id"),
            JsonUtil.getString(m, "claimant_id"),
            JsonUtil.getString(m, "proof_details"),
            JsonUtil.getString(m, "contact_note"),
            ClaimStatus.fromString(JsonUtil.getString(m, "claim_status")),
            JsonUtil.getString(m, "handover_notes"),
            JsonUtil.getString(m, "verified_by"),
            JsonUtil.getString(m, "created_at"),
            JsonUtil.getString(m, "updated_at")
        );
    }

    private Map<String, Object> historyToMap(StatusHistory h) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", h.getId());
        m.put("item_id", h.getItemId());
        m.put("previous_status", h.getPreviousStatus());
        m.put("new_status", h.getNewStatus());
        m.put("changed_by", h.getChangedBy());
        m.put("note", h.getNote());
        m.put("created_at", h.getCreatedAt());
        return m;
    }

    private StatusHistory mapToHistory(Map<String, Object> m) {
        return new StatusHistory(
            JsonUtil.getString(m, "id"),
            JsonUtil.getString(m, "item_id"),
            JsonUtil.getString(m, "previous_status"),
            JsonUtil.getString(m, "new_status"),
            JsonUtil.getString(m, "changed_by"),
            JsonUtil.getString(m, "note"),
            JsonUtil.getString(m, "created_at")
        );
    }
}

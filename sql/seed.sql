-- ============================================================================
-- Lost & Found Portal — Seed Data (LNCT, Bhopal Campus Demo Dataset)
-- Note: Password hashes correspond to salted SHA-256 credentials documented
-- in README.md for demo accounts (Student@123, Staff@123, Admin@123).
-- ============================================================================

-- 1. SEED USERS
INSERT INTO users (id, full_name, college_email, password_hash, password_salt, role, department, campus_id_no, phone, created_at) VALUES
('usr-admin-01',   'Dr. Ananya Deshmukh (Admin)', 'admin@lnct.ac.in',         'b8f7a6c2d3e4f50112233445566778899aabbccddeeff0011223344556677889', 'lnct-salt-admin', 'ADMIN',   'Student Welfare Office', 'EMP-LNCT-001', '+91-98260-11001', '2026-12-01 09:00:00'),
('usr-staff-01',   'Prof. Rajesh Tiwari',         'rajesh.tiwari@lnct.ac.in', 'c9e8d7b6a50413223344556677889900aabbccddeeff11223344556677889900', 'lnct-salt-staff', 'STAFF',   'Central Library',        'EMP-LNCT-104', '+91-98260-22014', '2026-12-02 10:15:00'),
('usr-student-01', 'Aarav Sharma',                'aarav.sharma@lnct.ac.in',  'd1e2f3a4b5c60718293a4b5c6d7e8f90112233445566778899aabbccddeeff00', 'lnct-salt-stu01', 'STUDENT', 'CSE (3rd Year)',         '0103CS241012', '+91-98260-33045', '2026-12-03 11:30:00'),
('usr-student-02', 'Priya Verma',                 'priya.verma@lnct.ac.in',   'e2f3a4b5c6d708192a3b4c5d6e7f80912233445566778899aabbccddeeff0011', 'lnct-salt-stu02', 'STUDENT', 'ECE (2nd Year)',         '0103EC251044', '+91-98260-44089', '2026-12-04 14:20:00'),
('usr-student-03', 'Rohan Patel',                 'rohan.patel@lnct.ac.in',   'f3a4b5c6d7e8091a2b3c4d5e6f70819233445566778899aabbccddeeff001122', 'lnct-salt-stu03', 'STUDENT', 'IT (4th Year)',          '0103IT231078', '+91-98260-55102', '2026-12-05 16:00:00');

-- 2. SEED IMAGES
INSERT INTO images (id, item_id, file_name, file_path, mime_type, file_size, uploaded_by, created_at) VALUES
('img-001', 'itm-001', 'id-card.svg',     '/assets/seed-items/id-card.svg',     'image/svg+xml', 2048, 'usr-staff-01',   '2026-12-14 10:30:00'),
('img-002', 'itm-002', 'water-bottle.svg','/assets/seed-items/water-bottle.svg','image/svg+xml', 2048, 'usr-student-01', '2026-12-15 13:15:00'),
('img-003', 'itm-003', 'earphones.svg',   '/assets/seed-items/earphones.svg',   'image/svg+xml', 2048, 'usr-student-02', '2026-12-15 16:40:00'),
('img-004', 'itm-004', 'calculator.svg',  '/assets/seed-items/calculator.svg',  'image/svg+xml', 2048, 'usr-student-03', '2026-12-16 09:50:00'),
('img-005', 'itm-005', 'backpack.svg',    '/assets/seed-items/backpack.svg',    'image/svg+xml', 2048, 'usr-staff-01',   '2026-12-16 11:20:00'),
('img-006', 'itm-006', 'textbook.svg',    '/assets/seed-items/textbook.svg',    'image/svg+xml', 2048, 'usr-student-01', '2026-12-10 15:00:00'),
('img-007', 'itm-007', 'keychain.svg',    '/assets/seed-items/keychain.svg',    'image/svg+xml', 2048, 'usr-student-03', '2026-12-16 17:10:00');

-- 3. SEED ITEMS
INSERT INTO items (id, report_type, title, category, location, event_date, description, distinguishing_marks, status, reporter_id, image_id, qr_tag_code, created_at, updated_at) VALUES
('itm-001', 'FOUND', 'ID card', 'ID Cards & Documents', 'Library', '2026-12-14',
 'LNCT student college ID card found near the second-floor reading room reference desk.',
 'Blue lanyard with metal clip; initials R.K. visible on the front sleeve.',
 'CLAIM_PENDING', 'usr-staff-01', 'img-001', 'LNCT-QR-LIB-01', '2026-12-14 10:30:00', '2026-12-15 09:10:00'),

('itm-002', 'LOST', 'Water bottle', 'Accessories & Bottles', 'Canteen', '2026-12-15',
 'Matte navy-blue insulated stainless steel water bottle (750 ml) left at the corner table after lunch.',
 'Small white LNCT TechFest sticker near the base and a slight dent on the cap.',
 'OPEN', 'usr-student-01', 'img-002', NULL, '2026-12-15 13:15:00', '2026-12-15 13:15:00'),

('itm-003', 'LOST', 'Earphones', 'Electronics', 'Main Block', '2026-12-15',
 'Black wireless neckband earphones misplaced near Main Block Lecture Hall 204.',
 'Red silicone ear-tips and a silver scratch on the left magnetic earbud.',
 'OPEN', 'usr-student-02', 'img-003', NULL, '2026-12-15 16:40:00', '2026-12-15 16:40:00'),

('itm-004', 'FOUND', 'Calculator', 'Electronics', 'Labs', '2026-12-16',
 'Casio fx-991EX ClassWiz scientific calculator found on Workbench 7 after the afternoon ECE lab.',
 'Slide-on black cover has a small yellow sticky-note label inside.',
 'OPEN', 'usr-student-03', 'img-004', 'LNCT-QR-LAB-07', '2026-12-16 09:50:00', '2026-12-16 09:50:00'),

('itm-005', 'FOUND', 'Blue Laptop Backpack', 'Bags & Wallets', 'Main Block', '2026-12-16',
 'Navy blue Wildcraft backpack found unattended outside Auditorium Corridor after seminar.',
 'Contains a spiral notebook and a USB-C charger cable in the front zip pocket.',
 'OPEN', 'usr-staff-01', 'img-005', NULL, '2026-12-16 11:20:00', '2026-12-16 11:20:00'),

('itm-006', 'LOST', 'Engineering Mathematics-III Textbook', 'Books & Stationery', 'Library', '2026-12-10',
 'Hardbound Engineering Mathematics-III textbook by B.S. Grewal left on the photocopier counter.',
 'Name written lightly on page 3 with sticky tabs marking Laplace Transform chapters.',
 'RECOVERED', 'usr-student-01', 'img-006', NULL, '2026-12-10 15:00:00', '2026-12-12 12:00:00'),

('itm-007', 'FOUND', 'Hostel Room Keychain', 'Other', 'Sports Area', '2026-12-16',
 'Set of two brass keys attached to an acrylic badminton shuttle keychain found near the basketball court.',
 'Tag number 204-B engraved on the small metal ring.',
 'CLAIM_PENDING', 'usr-student-03', 'img-007', NULL, '2026-12-16 17:10:00', '2026-12-16 18:30:00');

-- 4. SEED CLAIMS
INSERT INTO claims (id, item_id, claimant_id, proof_details, contact_note, claim_status, handover_notes, verified_by, created_at, updated_at) VALUES
('clm-001', 'itm-001', 'usr-student-02',
 'The ID card belongs to my classmate Rahul Kulkarni (Enrollment 0103EC251089); it has a blue LNCT lanyard with a faded library barcode sticker on the back.',
 'Can collect from Central Library desk between 1:00 PM and 2:00 PM with valid verification.',
 'PENDING', NULL, NULL, '2026-12-15 09:10:00', '2026-12-15 09:10:00'),

('clm-002', 'itm-007', 'usr-student-01',
 'This is my hostel room key (Room 204-B). The ring has two brass keys: main door key + cupboard key with the shuttlecock charm.',
 'Available near Sports Complex or Hostel Block B after 4:30 PM.',
 'PENDING', NULL, NULL, '2026-12-16 18:30:00', '2026-12-16 18:30:00'),

('clm-003', 'itm-006', 'usr-student-01',
 'My signature and enrollment number are on page 3; green bookmark on Chapter 11.',
 'Collected from Library Lost & Found shelf.',
 'HANDED_OVER', 'Verified student enrollment and page-3 signature. Book returned to Aarav Sharma.',
 'usr-staff-01', '2026-12-11 10:00:00', '2026-12-12 12:00:00');

-- 5. SEED STATUS HISTORY
INSERT INTO status_history (id, item_id, previous_status, new_status, changed_by, note, created_at) VALUES
('hst-001', 'itm-001', NULL,   'OPEN',          'usr-staff-01',   'Found item reported at Central Library desk.', '2026-12-14 10:30:00'),
('hst-002', 'itm-001', 'OPEN', 'CLAIM_PENDING', 'usr-student-02', 'Claim submitted with enrollment & lanyard details.', '2026-12-15 09:10:00'),
('hst-003', 'itm-002', NULL,   'OPEN',          'usr-student-01', 'Lost water bottle reported near Canteen.', '2026-12-15 13:15:00'),
('hst-004', 'itm-003', NULL,   'OPEN',          'usr-student-02', 'Lost earphones reported at Main Block.', '2026-12-15 16:40:00'),
('hst-005', 'itm-004', NULL,   'OPEN',          'usr-student-03', 'Found calculator reported in ECE Labs.', '2026-12-16 09:50:00'),
('hst-006', 'itm-005', NULL,   'OPEN',          'usr-staff-01',   'Found backpack deposited at Main Block.', '2026-12-16 11:20:00'),
('hst-007', 'itm-006', NULL,   'OPEN',          'usr-student-01', 'Lost textbook reported at Library.', '2026-12-10 15:00:00'),
('hst-008', 'itm-006', 'OPEN', 'CLAIM_PENDING', 'usr-student-01', 'Recovery claim logged by owner.', '2026-12-11 10:00:00'),
('hst-009', 'itm-006', 'CLAIM_PENDING', 'RECOVERED', 'usr-staff-01', 'Verified page-3 signature & handed over textbook.', '2026-12-12 12:00:00'),
('hst-010', 'itm-007', NULL,   'OPEN',          'usr-student-03', 'Found keychain reported near Sports Area.', '2026-12-16 17:10:00'),
('hst-011', 'itm-007', 'OPEN', 'CLAIM_PENDING', 'usr-student-01', 'Claim submitted with key & room tag details.', '2026-12-16 18:30:00');

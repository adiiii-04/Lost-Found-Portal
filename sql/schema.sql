-- ============================================================================
-- Lost & Found Portal — Campus Digital Recovery Platform (LNCT, Bhopal)
-- Relational Database Schema (Compatible with SQLite / MySQL / PostgreSQL)
-- ============================================================================

-- 1. USERS TABLE
-- Stores students, campus staff, and portal administrators.
CREATE TABLE IF NOT EXISTS users (
    id              VARCHAR(36) PRIMARY KEY,
    full_name       VARCHAR(120) NOT NULL,
    college_email   VARCHAR(180) NOT NULL UNIQUE,
    password_hash   VARCHAR(256) NOT NULL,
    password_salt   VARCHAR(64)  NOT NULL,
    role            VARCHAR(20)  NOT NULL CHECK (role IN ('STUDENT', 'STAFF', 'ADMIN')),
    department      VARCHAR(80),
    campus_id_no    VARCHAR(40),
    phone           VARCHAR(25),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_users_email ON users(college_email);
CREATE INDEX IF NOT EXISTS idx_users_role  ON users(role);

-- 2. ITEMS TABLE
-- Stores all Lost and Found reports submitted across campus.
CREATE TABLE IF NOT EXISTS items (
    id                  VARCHAR(36) PRIMARY KEY,
    report_type         VARCHAR(10)  NOT NULL CHECK (report_type IN ('LOST', 'FOUND')),
    title               VARCHAR(160) NOT NULL,
    category            VARCHAR(80)  NOT NULL,
    location            VARCHAR(120) NOT NULL,
    event_date          DATE         NOT NULL,
    description         TEXT         NOT NULL,
    distinguishing_marks TEXT,
    status              VARCHAR(20)  NOT NULL DEFAULT 'OPEN'
                        CHECK (status IN ('OPEN', 'CLAIM_PENDING', 'RECOVERED')),
    reporter_id         VARCHAR(36)  NOT NULL,
    image_id            VARCHAR(36),
    qr_tag_code         VARCHAR(64), -- Extensible hook for future QR-based found reporting
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_items_type     ON items(report_type);
CREATE INDEX IF NOT EXISTS idx_items_category ON items(category);
CREATE INDEX IF NOT EXISTS idx_items_status   ON items(status);
CREATE INDEX IF NOT EXISTS idx_items_location ON items(location);
CREATE INDEX IF NOT EXISTS idx_items_reporter ON items(reporter_id);

-- 3. IMAGES TABLE
-- Stores uploaded photograph metadata & file references linked to items.
CREATE TABLE IF NOT EXISTS images (
    id              VARCHAR(36) PRIMARY KEY,
    item_id         VARCHAR(36),
    file_name       VARCHAR(255) NOT NULL,
    file_path       VARCHAR(500) NOT NULL,
    mime_type       VARCHAR(80)  NOT NULL,
    file_size       BIGINT       NOT NULL DEFAULT 0,
    uploaded_by     VARCHAR(36)  NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (item_id)     REFERENCES items(id) ON DELETE SET NULL,
    FOREIGN KEY (uploaded_by) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_images_item ON images(item_id);

-- 4. CLAIMS TABLE
-- Tracks ownership claims, verification proof, and physical handover notes.
CREATE TABLE IF NOT EXISTS claims (
    id              VARCHAR(36) PRIMARY KEY,
    item_id         VARCHAR(36) NOT NULL,
    claimant_id     VARCHAR(36) NOT NULL,
    proof_details   TEXT        NOT NULL,
    contact_note    VARCHAR(300),
    claim_status    VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                    CHECK (claim_status IN ('PENDING', 'VERIFIED', 'REJECTED', 'HANDED_OVER')),
    handover_notes  TEXT,
    verified_by     VARCHAR(36),
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (item_id)     REFERENCES items(id) ON DELETE CASCADE,
    FOREIGN KEY (claimant_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (verified_by) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_claims_item     ON claims(item_id);
CREATE INDEX IF NOT EXISTS idx_claims_claimant ON claims(claimant_id);
CREATE INDEX IF NOT EXISTS idx_claims_status   ON claims(claim_status);

-- 5. STATUS_HISTORY TABLE
-- Transparent audit trail & timeline for each item's recovery lifecycle.
CREATE TABLE IF NOT EXISTS status_history (
    id              VARCHAR(36) PRIMARY KEY,
    item_id         VARCHAR(36) NOT NULL,
    previous_status VARCHAR(20),
    new_status      VARCHAR(20) NOT NULL,
    changed_by      VARCHAR(36) NOT NULL,
    note            VARCHAR(400),
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (item_id)    REFERENCES items(id) ON DELETE CASCADE,
    FOREIGN KEY (changed_by) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_history_item ON status_history(item_id);

-- =====================================================================
-- Botswana Meat Commission (BMC)
-- Livestock Procurement & Traceability System (LPTS)
-- MySQL Database Schema
--
-- Targets the four real-world BMC problems:
--
--   1. PAYMENT DELAYS         - paid_at, batch_ref, bank_reference + a
--                               gross/withholding-tax/levy/net breakdown
--                               so the bank file can be exported the same
--                               day the carcass is graded.
--   2. TRACEABILITY / DATA    - livestock.status lifecycle column,
--      INTEGRITY                compliance_checks.expires_at (90-day
--                               validity), audit_log of every sensitive
--                               action, ear-tag UNIQUE + format check.
--   3. INTEGRATED BOOKING     - hub_capacity table + bookings.status with
--                               capacity check + livestock status auto-
--                               transitioning to BOOKED.
--   4. DATA SILOS             - a single Operations Dashboard pulls
--                               KPIs across procurement, production,
--                               compliance and payments from one DB.
--
-- EU CDM cattle pricing framework effective 1 May 2027:
--   Grades SP / SS / S1 - S4, two weight bands, P3/kg incentive uplift,
--   limited-time scheme valid 1 May 2027 - 31 Aug 2027,
--   P1.00/kg measles penalty.
-- =====================================================================

DROP DATABASE IF EXISTS lpts_db;
CREATE DATABASE lpts_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lpts_db;

-- ---------------------------------------------------------------------
-- USERS  (farmers, BMC staff, vets, admin)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id        INT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(50)  NOT NULL UNIQUE,
    password       VARCHAR(100) NOT NULL,
    full_name      VARCHAR(100) NOT NULL,
    role           ENUM('FARMER','STAFF','VET','ADMIN') NOT NULL DEFAULT 'FARMER',
    phone          VARCHAR(20),
    email          VARCHAR(100),
    bank_account   VARCHAR(30),
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- LIVESTOCK
--   ear_tag is UNIQUE (system rejects duplicates) and format-checked
--   in Java against ^BW-[A-Z]{3}-\d{4}$ for traceability.
--   weight_kg is set to 0 by farmers and updated by STAFF on intake.
--   producer_brand / zonal_brand are required for traceability.
--   status is the animal's life-cycle position. The application refuses
--   illegal transitions (e.g. SLAUGHTERED before DELIVERED).
-- ---------------------------------------------------------------------
CREATE TABLE livestock (
    livestock_id    INT AUTO_INCREMENT PRIMARY KEY,
    ear_tag         VARCHAR(20)  NOT NULL UNIQUE,
    farmer_id       INT NOT NULL,
    breed           VARCHAR(50),
    age_months      INT,
    weight_kg       DECIMAL(7,2) DEFAULT 0,
    farm_origin     VARCHAR(100),
    vaccination     VARCHAR(200),
    producer_brand  VARCHAR(50),
    zonal_brand     VARCHAR(50),
    vet_certified   BOOLEAN DEFAULT FALSE,
    booking_id      INT NULL,
    status          ENUM('REGISTERED','BOOKED','DELIVERED','SLAUGHTERED','PAID','CONDEMNED')
                    NOT NULL DEFAULT 'REGISTERED',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (farmer_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- BOOKINGS  (slaughter slot / quota bookings)
--
-- Each hub has a per-day capacity. The system rejects a new booking
-- if accepting it would exceed the remaining capacity for that
-- (hub, slaughter_date) combination.
-- ---------------------------------------------------------------------
CREATE TABLE hub_capacity (
    hub             ENUM('LOBATSE','MAUN','FRANCISTOWN') PRIMARY KEY,
    daily_capacity  INT NOT NULL
);
INSERT INTO hub_capacity (hub, daily_capacity) VALUES
('LOBATSE',     200),
('MAUN',        120),
('FRANCISTOWN', 150);

CREATE TABLE bookings (
    booking_id      INT AUTO_INCREMENT PRIMARY KEY,
    farmer_id       INT NOT NULL,
    booking_date    DATE NOT NULL,
    slaughter_date  DATE NOT NULL,
    cattle_count    INT NOT NULL,
    hub             ENUM('LOBATSE','MAUN','FRANCISTOWN') NOT NULL,
    status          ENUM('PENDING','CONFIRMED','COMPLETED','CANCELLED') DEFAULT 'PENDING',
    notes           TEXT,
    FOREIGN KEY (farmer_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- DOCUMENTS  (movement permits, farmer declaration, police permits)
--   uploaded by farmers, readable by farmer + assigned vet + staff
-- ---------------------------------------------------------------------
CREATE TABLE documents (
    document_id     INT AUTO_INCREMENT PRIMARY KEY,
    farmer_id       INT NOT NULL,
    booking_id      INT NULL,
    doc_type        ENUM('MOVEMENT_PERMIT','FARMER_DECLARATION','POLICE_PERMIT','OTHER') NOT NULL,
    file_name       VARCHAR(200) NOT NULL,
    file_path       VARCHAR(400) NOT NULL,
    notes           VARCHAR(255),
    uploaded_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (farmer_id)  REFERENCES users(user_id)        ON DELETE CASCADE,
    FOREIGN KEY (booking_id) REFERENCES bookings(booking_id)  ON DELETE SET NULL
);

-- ---------------------------------------------------------------------
-- SLAUGHTER RECORDS  (production)
--   grade is the EU CDM grade (SP / SS / S1..S4)
-- ---------------------------------------------------------------------
CREATE TABLE slaughter_records (
    record_id          INT AUTO_INCREMENT PRIMARY KEY,
    booking_id         INT NOT NULL,
    livestock_id       INT NOT NULL UNIQUE,    -- prevents the same animal being slaughtered twice
    carcass_weight     DECIMAL(7,2) NOT NULL,
    grade              ENUM('SP','SS','S1','S2','S3','S4') NOT NULL,
    measles_affected   BOOLEAN NOT NULL DEFAULT FALSE,
    incentive_applied  BOOLEAN NOT NULL DEFAULT FALSE,
    slaughter_date     DATE NOT NULL,
    FOREIGN KEY (booking_id)   REFERENCES bookings(booking_id)     ON DELETE CASCADE,
    FOREIGN KEY (livestock_id) REFERENCES livestock(livestock_id)  ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- PAYMENTS
--   record_id is UNIQUE - one slaughter = one payment, ever.
--
--   gross_amount / withholding_tax / bmc_levy / net_amount give the
--   payslip breakdown the farmer sees.
--   batch_ref + bank_reference + paid_at let the BMC accounts office
--   export an EFT batch the same day a carcass is graded - the cure
--   for the "two-week payment delay" problem.
-- ---------------------------------------------------------------------
CREATE TABLE payments (
    payment_id        INT AUTO_INCREMENT PRIMARY KEY,
    record_id         INT NOT NULL UNIQUE,
    farmer_id         INT NOT NULL,
    amount            DECIMAL(12,2) NOT NULL,        -- gross (kept for backwards compatibility)
    rate_per_kg       DECIMAL(7,2)  NOT NULL,
    grade_bonus       DECIMAL(7,2)  DEFAULT 0,
    gross_amount      DECIMAL(12,2),
    withholding_tax   DECIMAL(12,2) DEFAULT 0,
    bmc_levy          DECIMAL(12,2) DEFAULT 0,
    net_amount        DECIMAL(12,2),
    batch_ref         VARCHAR(50),
    bank_reference    VARCHAR(50),
    paid_at           TIMESTAMP NULL,
    payment_date      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status            ENUM('PENDING','PAID','FAILED') DEFAULT 'PENDING',
    reference         VARCHAR(50),
    FOREIGN KEY (record_id) REFERENCES slaughter_records(record_id) ON DELETE CASCADE,
    FOREIGN KEY (farmer_id) REFERENCES users(user_id)               ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- NOTIFICATIONS  (email + SMS dispatch log)
-- ---------------------------------------------------------------------
CREATE TABLE notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT NOT NULL,
    channel         ENUM('EMAIL','SMS') NOT NULL,
    recipient       VARCHAR(120) NOT NULL,
    subject         VARCHAR(200),
    message         TEXT NOT NULL,
    status          ENUM('SENT','FAILED','QUEUED') NOT NULL DEFAULT 'SENT',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- COMPLIANCE
--
--   compliance_checks.expires_at  - vet checks expire 90 days after they
--   were recorded. PaymentDAO refuses to pay any animal whose check has
--   expired, even if the row still says COMPLIANT. This addresses the
--   "data integrity" problem and protects EU export status.
-- ---------------------------------------------------------------------
CREATE TABLE vet_assignments (
    assignment_id   INT AUTO_INCREMENT PRIMARY KEY,
    vet_id          INT NOT NULL,
    farmer_id       INT NOT NULL,
    assigned_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uniq_vet_farmer (vet_id, farmer_id),
    FOREIGN KEY (vet_id)    REFERENCES users(user_id) ON DELETE CASCADE,
    FOREIGN KEY (farmer_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE compliance_checks (
    check_id        INT AUTO_INCREMENT PRIMARY KEY,
    livestock_id    INT NOT NULL UNIQUE,        -- one current check per animal
    vet_id          INT NOT NULL,
    farmer_id       INT NOT NULL,
    ear_tag_ok      BOOLEAN NOT NULL DEFAULT FALSE,
    vaccination_ok  BOOLEAN NOT NULL DEFAULT FALSE,
    age_ok          BOOLEAN NOT NULL DEFAULT FALSE,
    weight_ok       BOOLEAN NOT NULL DEFAULT FALSE,
    vet_certified   BOOLEAN NOT NULL DEFAULT FALSE,
    measles_free    BOOLEAN NOT NULL DEFAULT FALSE,
    status          ENUM('COMPLIANT','NON_COMPLIANT') NOT NULL DEFAULT 'COMPLIANT',
    notes           TEXT,
    checked_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at      DATE NOT NULL,
    FOREIGN KEY (livestock_id) REFERENCES livestock(livestock_id) ON DELETE CASCADE,
    FOREIGN KEY (vet_id)       REFERENCES users(user_id)          ON DELETE CASCADE,
    FOREIGN KEY (farmer_id)    REFERENCES users(user_id)          ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- AUDIT LOG  (who did what, when)
--
--   Every sensitive action - login, livestock add/delete, weight edit,
--   compliance save/delete, payment trigger - writes a row here. Admin
--   can review the audit trail from the UI. This is the single biggest
--   data-integrity improvement.
-- ---------------------------------------------------------------------
CREATE TABLE audit_log (
    audit_id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT NULL,
    username        VARCHAR(50),
    action          VARCHAR(60)  NOT NULL,
    entity          VARCHAR(40)  NOT NULL,
    entity_id       VARCHAR(40),
    details         TEXT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_entity  (entity, entity_id),
    INDEX idx_audit_created (created_at)
);

-- ---------------------------------------------------------------------
-- STORED PROCEDURE: compute payment under the EU CDM matrix
--
-- Matrix (BWP / kg):
--   Grade   <160   >=160    incentive <160   incentive >=160
--    SP     36.00  48.00      39.00            51.00
--    SS     36.00  46.00      39.00            49.00
--    S1     36.00  41.00      39.00            44.00
--    S2     34.00  38.00      37.00            41.00
--    S3     29.00  37.00      32.00            40.00
--    S4     29.00  33.00      32.00            36.00
--
-- A measles_affected carcass loses P1.00/kg from the rate.
-- ---------------------------------------------------------------------
DROP PROCEDURE IF EXISTS sp_compute_payment;
DELIMITER //
CREATE PROCEDURE sp_compute_payment(
    IN  p_record_id INT,
    OUT p_amount    DECIMAL(12,2)
)
BEGIN
    DECLARE v_weight    DECIMAL(7,2);
    DECLARE v_grade     VARCHAR(2);
    DECLARE v_measles   BOOLEAN;
    DECLARE v_incentive BOOLEAN;
    DECLARE v_rate      DECIMAL(7,2) DEFAULT 0;
    DECLARE v_heavy     BOOLEAN;

    SELECT carcass_weight, grade, measles_affected, incentive_applied
      INTO v_weight, v_grade, v_measles, v_incentive
      FROM slaughter_records
     WHERE record_id = p_record_id;

    SET v_heavy = (v_weight >= 160);

    CASE v_grade
        WHEN 'SP' THEN SET v_rate = IF(v_heavy, 48.00, 36.00);
        WHEN 'SS' THEN SET v_rate = IF(v_heavy, 46.00, 36.00);
        WHEN 'S1' THEN SET v_rate = IF(v_heavy, 41.00, 36.00);
        WHEN 'S2' THEN SET v_rate = IF(v_heavy, 38.00, 34.00);
        WHEN 'S3' THEN SET v_rate = IF(v_heavy, 37.00, 29.00);
        WHEN 'S4' THEN SET v_rate = IF(v_heavy, 33.00, 29.00);
        ELSE           SET v_rate = 0;
    END CASE;

    IF v_incentive THEN
        SET v_rate = v_rate + 3.00;
    END IF;

    IF v_measles THEN
        SET v_rate = v_rate - 1.00;
    END IF;

    SET p_amount = ROUND(v_weight * v_rate, 2);
END //
DELIMITER ;

-- ---------------------------------------------------------------------
-- SEED DATA
-- ---------------------------------------------------------------------
INSERT INTO users (username,password,full_name,role,phone,email,bank_account) VALUES
('admin',  'admin123','System Administrator','ADMIN', '+26771000000','admin@bmc.bw','000000000'),
('staff1', 'staff123','Tebogo Moeng',         'STAFF', '+26772000001','tebogo@bmc.bw',NULL),
('vet1',   'vet123',  'Dr. Naledi Phiri',     'VET',   '+26774000001','naledi.vet@bmc.bw',NULL),
('farmer1','farm123', 'One Gabaikitse',       'FARMER','+26773000001','one@farm.bw','1234567890'),
('farmer2','farm123', 'Kabo Mokoena',         'FARMER','+26773000002','kabo@farm.bw','9876543210');

INSERT INTO livestock (ear_tag,farmer_id,breed,age_months,weight_kg,farm_origin,vaccination,producer_brand,zonal_brand,vet_certified,status) VALUES
('BW-LOB-0001',4,'Tswana',  24,420.50,'Lobatse Farm A','FMD,LSD',         'GAB-001','LOB-A', TRUE, 'REGISTERED'),
('BW-LOB-0002',4,'Brahman', 30,510.00,'Lobatse Farm A','FMD,LSD,Anthrax', 'GAB-001','LOB-A', TRUE, 'REGISTERED'),
('BW-MAU-0001',5,'Tuli',    28,460.75,'Maun Ranch B',  'FMD',             'MOK-002','MAU-B', FALSE,'REGISTERED');

-- Pre-assign vet1 to both farmers so the Compliance demo has data
INSERT INTO vet_assignments (vet_id, farmer_id) VALUES (3, 4), (3, 5);

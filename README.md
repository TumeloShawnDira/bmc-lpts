# BMC - Livestock Procurement & Traceability System (LPTS)

Java Swing + JDBC desktop application for the Botswana Meat Commission.
University of Botswana - **ISS 324** group project.

The system handles the complete cattle procurement, compliance, slaughter
and payment pipeline under the BMC EU CDM cattle pricing framework
**effective 1 May 2027**.

---

## How this release tackles the four BMC pain-points

| BMC pain-point                    | What we built                                                                                                                                                                                                                                            |
|-----------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **1. Payment delays (up to 2 weeks, now reduced to a 2-day SLA)** | Same-day EFT batch: each payment now records `gross_amount`, `withholding_tax`, `bmc_levy`, `net_amount`, `batch_ref`, `bank_reference` and `paid_at`. The Operations Dashboard surfaces *avg / max days to pay* and *overdue payments* against a 2-day SLA. |
| **2. Limited traceability / data integrity** | Ear-tag is format-checked (`^BW-[A-Z]{3}-\d{4}$`) and UNIQUE; every animal carries a *life-cycle status* (`REGISTERED -> BOOKED -> DELIVERED -> SLAUGHTERED -> PAID`) enforced by a state-machine; vet compliance checks now have a 90-day expiry that the system uses to *block payment*; an **audit_log** table records every sensitive action.                                       |
| **3. Absence of integrated digital booking** | Booking + capacity table + *automatic livestock status transition*: the moment a farmer creates a booking, every linked animal is moved to `BOOKED`, and the same animal can never be slaughtered or paid before its booking exists.                       |
| **4. Data silos across departments** | A single **Operations Dashboard** card pulls live KPIs from procurement (abattoir utilisation), production (head this month), compliance (expiring / expired) and payments (avg days, overdue, BWP this month) into one screen for staff, vets and admin.       |

---

## What's new in this release

* **Cow image** is embedded on the home screen alongside the BMC quality
  and food safety statement.
* The home screen displays the **BMC 2027 incentive announcement**:
  the grade `P` is replaced by `SP - PRIME`, and a P3.00/kg uplift is
  paid on every grade and weight band between 1 May 2027 and 31 Aug 2027.
* All button text is **black** (BMC house style).
* The interface is now **English only** (no Setswana labels).
* **Farmers see only their own data** in payments, livestock and
  compliance views.
* **Duplicate ear-tags** are rejected, both up front in the UI and
  via a UNIQUE constraint at the database level.
* **Carcass weight is editable only by STAFF / ADMIN.** Farmers may
  capture livestock but the weight column is hidden from them.
* **Slot/quota availability** is checked before a booking is accepted,
  using a per-abattoir daily capacity table.
* **Documents** module: farmers upload movement permits, farmer
  declarations and police permits. The vet assigned to that farmer
  (and BMC staff/admin) can open them with one click.
* **Producer brand** and **zonal brand** are first-class fields on
  every animal for traceability.
* **Booking vs livestock count reconciliation**: each booking shows
  the captured count and the booked count, with a one-click reconcile
  warning for mismatches.
* **No double payment per booking / animal**: enforced by UNIQUE
  constraints on `slaughter_records.livestock_id` and
  `payments.record_id`, plus an explicit pre-check in `PaymentDAO`.
* **Payment requires VET compliance approval**: the system refuses to
  process a payment unless a `COMPLIANT` vet check exists for that animal.
* **Vets can write, update and delete compliance checks** for every
  animal of every farmer assigned to them, even animals with no prior
  check (so nothing is hidden).
* **Operations Dashboard** for STAFF / VET / ADMIN: a one-screen view
  of the payment SLA, overdue payments, expiring compliance and per-abattoir
  capacity utilisation today.
* **Payslip breakdown**: every payment now stores and displays the
  Gross / Withholding-tax (10% above P12,000) / BMC-levy (1%) / Net
  payable, plus the EFT batch reference and bank reference - so the
  BMC accounts office can export a same-day bank file.
* **90-day compliance expiry**: a vet check is valid for 90 days from
  `checked_at`; expired checks block payment until the vet re-certifies.
* **Livestock life-cycle**: every animal moves through
  REGISTERED -> BOOKED -> DELIVERED -> SLAUGHTERED -> PAID
  (or CONDEMNED). Illegal state transitions are refused at the DAO layer.
* **Ear-tag format check**: the `^BW-[A-Z]{3}-\d{4}$` pattern is
  enforced both up-front in the UI and inside `LivestockDAO.add`.
* **Audit log** (admin-only panel): every login, livestock add/delete,
  weight edit, compliance save/delete and payment trigger writes a row
  to `audit_log`, providing the "who did what, when?" trail BMC needs
  for export-grade traceability.

---

## How to run

### 1. Database

Install MySQL 5.7+ (or MariaDB 10+) and load the schema:

```bash
mysql -u root -p < sql/lpts_schema.sql
```

This creates the `lpts_db` database, all tables, the
`sp_compute_payment` stored procedure and the seed users.

### 2. Configure database credentials

Edit `src/bmc/lpts/db/DBConnection.java` if your MySQL user / password
differs from the defaults (`root` / empty).

### 3. Compile and run

```bash
# From the project root
javac -d out -cp "lib/*" $(find src -name "*.java")
java  -cp "out:lib/*"  bmc.lpts.Main
```

(On Windows, use `;` instead of `:` for the classpath separator.)

### 4. Default users

| Username | Password   | Role   |
|----------|-----------|--------|
| admin    | admin123  | ADMIN  |
| staff1   | staff123  | STAFF  |
| vet1     | vet123    | VET    |
| farmer1  | farm123   | FARMER |
| farmer2  | farm123   | FARMER |

`vet1` is pre-assigned to both `farmer1` and `farmer2`, so the
compliance and documents modules have data the moment you log in.

---

## EU CDM pricing matrix (BWP / kg)

| Grade        | Weight band | Standard | With +P3 incentive |
|--------------|-------------|---------:|-------------------:|
| SP - PRIME   | 160 and above | 48.00 | 51.00 |
| SP - PRIME   | < 160         | 36.00 | 39.00 |
| SS - SUPER   | 160 and above | 46.00 | 49.00 |
| SS - SUPER   | < 160         | 36.00 | 39.00 |
| S1 - GRADE 1 | 160 and above | 41.00 | 44.00 |
| S1 - GRADE 1 | < 160         | 36.00 | 39.00 |
| S2 - GRADE 2 | 160 and above | 38.00 | 41.00 |
| S2 - GRADE 2 | < 160         | 34.00 | 37.00 |
| S3 - GRADE 3 | 160 and above | 37.00 | 40.00 |
| S3 - GRADE 3 | < 160         | 29.00 | 32.00 |
| S4 - GRADE 4 | 160 and above | 33.00 | 36.00 |
| S4 - GRADE 4 | < 160         | 29.00 | 32.00 |

Measles-affected carcasses lose **P1.00 / kg** from the rate.
The incentive uplift is automatically applied in the UI between
**1 May 2027** and **31 Aug 2027**.

---

## Project structure

```
bmc-lpts/
  README.md
  sql/lpts_schema.sql           - MySQL schema, seed data, stored proc
  lib/                          - JDBC driver(s)
  src/bmc/lpts/
    Main.java                   - entry point
    db/DBConnection.java        - JDBC connection
    util/Config.java            - "remember me" config
    model/                      - User, Livestock, Booking, Payment,
                                  Document, ComplianceCheck, ...
    dao/                        - UserDAO, LivestockDAO, BookingDAO,
                                  PaymentDAO, ComplianceDAO,
                                  DocumentDAO, NotificationDAO, AuditDAO
    service/                    - PricingService (incl. statutory deductions),
                                  NotificationService
    modules/                    - Regex / String / Graphics demos
    resources/cow.png           - cow image used on the home screen
    ui/                         - Login + MainFrame + role-aware panels
                                  (Home, Dashboard, Booking, Livestock,
                                   Slaughter, Payments, Compliance,
                                   Documents, Assignments, Notifications,
                                   AuditLog, ...)
```

Document uploads are written to `~/.lpts/uploads/<farmerId>/`.

---

## Updates in this build

### 1. Real Gmail email to farmers when a payment is processed

`NotificationService` now sends a **real email via Gmail SMTP** to the
farmer's address (the one stored on `users.email`) every time STAFF /
ADMIN process a payment in the *Record Slaughter & Pay* panel.

* SMTP transport: `jakarta.mail` (Jakarta Mail 2.0.1, included under `lib/`)
* Server: `smtp.gmail.com:587` STARTTLS (configurable)
* Auth: a Google **App Password** (NOT the account password)

To enable real sending:

1. Log in as **admin** (or **staff**).
2. Open **Admin -> Email (Gmail SMTP) Settings...** (Tools menu for staff).
3. Enter the sending Gmail address and a 16-character App Password
   from <https://myaccount.google.com/apppasswords>.
4. Tick **Enable real SMTP sending** and click **Save**.
5. Use **Send Test Email** to verify the configuration.

Credentials are stored in `~/.lpts/config.properties` on the machine
that runs the app; they are never written to the database. If SMTP is
not configured the system falls back to logging the email to the
console (so the application still runs out of the box for development).

Every dispatch is also recorded in the `notifications` table with
status `SENT` or `FAILED`, which the **Notifications** panel displays.

### 2. Booking date validation

`BookingPanel.openNewBookingDialog` now refuses any slaughter date
that is not strictly **after today**. Past or same-day dates raise
an "Invalid booking date" error before any DB write happens.

### 3. Analytical dashboard for both user roles

* **STAFF / ADMIN / VET** keep the existing **Operations Dashboard**
  (cross-departmental KPIs).
* **FARMER** now sees a brand-new **My Dashboard** with herd
  composition (registered / booked / slaughtered / paid), bookings by
  status, earnings this month, lifetime earnings, last payment,
  average days BMC took to pay them, compliance health, and a
  Swing-rendered bar chart of their last six payments.

### 4. Bundled libraries

`lib/` now ships with everything needed to compile and run:

* `jakarta.mail-2.0.1.jar`
* `jakarta.activation-api-2.1.3.jar`
* `mysql-connector-j-8.4.0.jar`

Compile and run from the project root exactly as before:

```
javac -d out -cp "lib/*" $(find src -name "*.java")
java  -cp "out:lib/*" bmc.lpts.Main
```

(Use `;` instead of `:` on Windows.)
#   b m c - l p t s  
 
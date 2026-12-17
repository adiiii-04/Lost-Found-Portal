# Lost & Found Portal — A Smart Digital Platform for Recovering Lost Belongings on Campus

> **B.Tech Mini Project** · Designed for **LNCT, Bhopal** campus environment  
> **Stack:** HTML5, CSS3, Vanilla JavaScript · Pure Java (JDK HTTP Server, Multi-Tier Architecture) · Relational SQL Schema & Seed Data

---

## 1. Problem Context & Objective

Currently, students and campus staff rely on scattered WhatsApp groups and word of mouth whenever belongings are lost or found on campus. Messages quickly get buried, ownership is difficult to verify, items stay unclaimed, and there is no audit trail.

**LNCT Lost & Found Portal** solves this with a centralized web platform offering:
- Structured **Lost & Found** reporting with photo uploads and distinguishing marks.
- Fast keyword search and filtering by report type, category, campus zone, and status.
- Ownership **Claim Request & Verification** workflow with physical handover notes.
- Real-time **Status History Timeline** (`Open` → `Claim pending` → `Recovered`).
- **Admin & Staff Dashboard** for campus-wide metrics, claim verification, status updates, and spam removal.
- **Smart Matching Engine** suggesting potential Lost ↔ Found matches automatically.

---

## 2. System Architecture & Request Flow

The application follows a clean 3-tier architecture:

```
┌───────────────────────────────────────────────────────────────────────────┐
│ 1. PRESENTATION LAYER (Frontend: HTML5, CSS3, Vanilla JavaScript)         │
│    - index.html, css/styles.css, js/{api,state,validation,components,app} │
└─────────────────────────────────┬─────────────────────────────────────────┘
                                  │ HTTP / JSON (Fetch API + Session Cookie/Bearer Token)
                                  ▼
┌───────────────────────────────────────────────────────────────────────────┐
│ 2. APPLICATION / LOGIC LAYER (Java Backend — JDK com.sun.net.httpserver)  │
│    Controllers: AuthController, ItemController, ClaimController,          │
│                 AdminController, UploadController, StaticController       │
│    Services:    AuthService, ItemService, ClaimService, ImageService,     │
│                 AdminService, MatchService                                │
└─────────────────────────────────┬─────────────────────────────────────────┘
                                  │ Repository Interfaces (DAO Abstraction)
                                  ▼
┌───────────────────────────────────────────────────────────────────────────┐
│ 3. DATA LAYER (Relational Schema & Persistence)                           │
│    - sql/schema.sql & sql/seed.sql (users, items, images, claims, history)│
│    - Default: Zero-dependency FileDataStore (atomic JSON tables in data/) │
│    - Optional JDBC: JdbcRepositories (MySQL / SQLite via DB_URL env var)  │
└───────────────────────────────────────────────────────────────────────────┘
```

### End-to-End Request Flow
1. **User (Student / Staff / Admin)** interacts with the browser UI (`http://localhost:8080`).
2. **Frontend** validates inputs (`validation.js`) and dispatches REST calls via `api.js` (e.g., `POST /api/auth/login`, `POST /api/uploads`, `POST /api/items`, `GET /api/items?q=bottle`, `POST /api/items/{id}/claims`).
3. **Java Controllers** parse HTTP requests, verify session tokens (`AuthService`), and delegate to business **Services**.
4. **Services** enforce business rules (college email domain check, salted SHA-256 auth, status transitions, match scoring, audit logging) and call **Repositories**.
5. **Repositories** persist records to `data/*.json` (or JDBC SQL database if `DB_URL` is configured) and store uploaded photos in `uploads/`.
6. **JSON Response** flows back to the frontend, updating the UI state, badges, timelines, and dashboard tables.

---

## 3. Project Directory Structure

```text
lost & found/
├── README.md
├── run.ps1                                  # Windows PowerShell build & launch script
├── run.sh                                   # Linux/macOS build & launch script
├── sql/
│   ├── schema.sql                           # Relational tables: users, items, images, claims, status_history
│   └── seed.sql                             # Sample LNCT Bhopal campus users, items, claims & history
├── backend/
│   └── src/com/campus/lostfound/
│       ├── Main.java                        # Application bootstrap & HTTP server wiring
│       ├── config/AppConfig.java            # Port, directory paths, email rules, DB config
│       ├── model/                           # User, Item, ItemImage, Claim, StatusHistory, Enums
│       ├── repository/                      # Repository interfaces + file/ & jdbc/ implementations
│       ├── service/                         # Auth, Item, Claim, Image, Admin, Match services
│       ├── controller/                      # REST HTTP handlers + static asset server
│       └── util/                            # JsonUtil, HttpUtil, SecurityUtil
├── frontend/
│   ├── index.html                           # Home, Auth, Report, Search, My Claims, Admin, Detail Modal
│   ├── css/styles.css                       # Responsive campus UI design system
│   ├── js/
│   │   ├── api.js                           # Fetch REST wrapper + session token management
│   │   ├── state.js                         # Client-side state store
│   │   ├── validation.js                    # Email, form & file upload validation
│   │   ├── components.js                    # Card, badge, timeline, modal & table renderers
│   │   └── app.js                           # Routing, events, search, reporting, claims, admin
│   └── assets/seed-items/                   # Crisp SVG illustrations for seeded campus items
├── uploads/                                 # Runtime uploaded item photographs
└── data/                                    # Auto-generated persistent data tables on first run
```

---

## 4. Prerequisites & Running the Application

### Prerequisites
- **Java Development Kit (JDK) 17 or higher** (tested on **JDK 27**).
- No Maven, Gradle, Node.js, or external database server is required for default mode!

### Quick Start (Windows PowerShell)
```powershell
.\run.ps1
```

### Quick Start (Linux / macOS)
```bash
chmod +x run.sh
./run.sh
```

Then open your browser to:
**`http://localhost:8080`**

### Optional: Running with SQLite / MySQL via JDBC
1. Create your database using `sql/schema.sql` and `sql/seed.sql`.
2. Place `sqlite-jdbc-*.jar` or `mysql-connector-j-*.jar` inside a `lib/` folder.
3. Set environment variables and run `.\run.ps1`:
   ```powershell
   $env:DB_URL="jdbc:sqlite:campus_lost_found.db"
   .\run.ps1
   ```

---

## 5. Seeded Demo Accounts & Sample Dataset

On first launch, the portal comes pre-loaded with realistic LNCT Bhopal campus listings:
- **ID card** (`Found`, `Claim pending`, `Library`)
- **Water bottle** (`Lost`, `Open`, `Canteen`)
- **Earphones** (`Lost`, `Open`, `Main Block`)
- **Calculator** (`Found`, `Open`, `Labs`)
- **Blue Laptop Backpack** (`Found`, `Open`, `Main Block`)
- **Engineering Mathematics-III Textbook** (`Lost`, `Recovered`, `Library`)
- **Hostel Room Keychain** (`Found`, `Claim pending`, `Sports Area`)

### Demo Credentials (also available as 1-click chips on the Login page)
| Role | Name | College Email | Password |
|---|---|---|---|
| **Student** | Aarav Sharma | `aarav.sharma@lnct.ac.in` | `Student@123` |
| **Student** | Priya Verma | `priya.verma@lnct.ac.in` | `Student@123` |
| **Staff** | Prof. Rajesh Tiwari | `rajesh.tiwari@lnct.ac.in` | `Staff@123` |
| **Admin** | Dr. Ananya Deshmukh | `admin@lnct.ac.in` | `Admin@123` |

---

## 6. Step-by-Step 6-Stage Demo Walkthrough (For Evaluation)

1. **Explore Home & Live Snapshot (`Home`)**:
   - Observe the hero banner, 6-step recovery flow, live campus counts, and recent campus items (`ID card`, `Water bottle`, `Earphones`, `Calculator`).
2. **Register or Log In (`Log In / Register`)**:
   - Register a new `@lnct.ac.in` student account or click a demo login chip (e.g., `Student (Aarav)`).
3. **Report an Item with Photo (`Report Item`)**:
   - Toggle **Lost** or **Found**, fill in Item Name, Category, Campus Location, Date, Description, Distinguishing Marks, and upload an image to see live preview & backend upload.
   - Submit and notice automatic **Potential Campus Matches** if an opposite-type match exists.
4. **Search & Filter (`Search Listings`)**:
   - Type `"bottle"`, `"ID card"`, `"calculator"`, or `"earphones"` in the search bar; test Category, Report Type, and Status filters.
5. **Submit a Claim Request (`Inspect & Claim`)**:
   - Open an `Open` item (e.g., `Calculator`), enter ownership proof & pickup coordination details, and submit. The item transitions to **`Claim pending`** and updates the **Recovery Status Timeline**.
6. **Verify & Return (`Admin Dashboard` / Item Modal)**:
   - Log in as **Staff** (`rajesh.tiwari@lnct.ac.in`) or **Admin** (`admin@lnct.ac.in`).
   - Open **Admin Dashboard** to inspect KPI cards, review the Claims Queue, click **Handover** (or open the item modal → **Verify** / **Mark Handed Over**), record handover notes, and watch the item become **`Recovered`**.

---

## 7. Extensibility for Future Enhancements

The codebase is modularly structured to support natural future extensions:
- **QR-Based Found Reporting**: `items.qr_tag_code` is already modeled in SQL, Java, and the Report form; scanning a campus desk QR URL (`/?qr=LNCT-QR-LIB-01`) can prefill location and tag code.
- **Email Notifications**: Add an `EmailNotificationService` hook inside `ItemService.createItem` and `ClaimService` transitions.
- **Automatic Matching**: `MatchService.java` already scores category, campus zone, and keyword overlap and can be extended with date-proximity weighting or background alerts.
- **Advanced Search Filters**: Extend `ItemService.searchItems` with date-range (`fromDate`/`toDate`) and building/floor filters.
- **Real-Time Status Tracking**: `status_history` table and modal timeline are live and ready for WebSocket/SSE push updates.

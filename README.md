<div align="center">

<img src="Frontend/assets/Sunrise%20Wellness%20Leaf%20Emblem.png" alt="Restraint Obsession Emblem" width="88" />

# Restraint Obsession

### Addiction Awareness, Recovery Support & Counseling Platform

[![Live Demo](https://img.shields.io/badge/Live%20Demo-Vercel-000000?style=for-the-badge&logo=vercel&logoColor=white)](https://restraint-obsession.vercel.app/)
[![Java](https://img.shields.io/badge/Java-8%20(JDK%201.8)-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](Backend/pom.xml)
[![Servlets & JSP](https://img.shields.io/badge/Java%20EE%208-Servlets%20%7C%20JSP%20%7C%20WebSocket-007396?style=for-the-badge)](Backend/src/main/webapp/WEB-INF/web.xml)
[![MySQL / MariaDB](https://img.shields.io/badge/MySQL%20%2F%20MariaDB-Database-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](Backend/database/schema.sql)
[![Bootstrap 5](https://img.shields.io/badge/Bootstrap-5.3.3-7952B3?style=for-the-badge&logo=bootstrap&logoColor=white)](Frontend/index.html)
[![Docker](https://img.shields.io/badge/Docker-Tomcat%209-2496ED?style=for-the-badge&logo=docker&logoColor=white)](Dockerfile)

A full-stack web platform designed to support addiction awareness, prevention education, counselor-guided recovery, and peer support communities with role-based access control and real-time communication.

[Live Website](https://restraint-obsession.vercel.app/) · [System Architecture](#system-architecture) · [API Overview](#api-overview) · [Installation & Setup](#installation-and-setup-instructions)

</div>

---

## Live Demo

- **Web Application:** [https://restraint-obsession.vercel.app/](https://restraint-obsession.vercel.app/)

> **Note:** The frontend is hosted on Vercel and proxies `/api/*` and `/media/*` requests to the containerized Java backend hosted on Render, while authenticated WebSocket connections (`wss://`) connect directly to the backend for real-time consultations and group chat.

---

## Project Overview

**Restraint Obsession** is an end-to-end **Addiction Awareness & Recovery Support System** built with a separated `Frontend/` (HTML5, CSS3, Bootstrap 5, Vanilla JavaScript) and `Backend/` (Java 8 Servlets, JSP/JSTL, JSR-356 WebSockets, JDBC, MySQL/MariaDB) architecture.

The platform connects individuals seeking recovery (**Members**) with verified professionals (**Counselors**) and **Support Groups**, while providing public educational resources for **Visitors** and centralized governance, verification, and moderation tools for **Administrators**.

---

## Problem Statement

Individuals struggling with substance or behavioral addictions often face fragmented resources, social stigma, lack of verified counseling access, and limited structured peer support. Conversely, recovery counselors and organizations need a secure, accountable platform to verify credentials, manage appointment availability, conduct private consultations, and moderate safe community spaces.

**Restraint Obsession** addresses these challenges by unifying:
- Accessible, stigma-free awareness articles, recovery information, success stories, and a rehabilitation center directory.
- Verified counselor onboarding with document upload and administrator approval workflows.
- Structured 1-on-1 counseling requests, availability scheduling, and real-time consultation rooms.
- Moderated peer support groups with real-time WebSocket group chat.
- Strict server-side Role-Based Access Control (RBAC), BCrypt password hashing, Email OTP verification, and audit logging.

---

## Key Features

- **Role-Based Access Control (RBAC):** Server-side enforcement via [`SecurityFilter`](Backend/src/main/java/com/restraintobsession/security/SecurityFilter.java) across HTML portals, API routes, and WebSocket endpoints.
- **Email OTP Authentication & Recovery:** Registration and password reset workflows backed by [`EmailService`](Backend/src/main/java/com/restraintobsession/util/EmailService.java) and `email_otp_verifications` with attempt limits, cooldowns, and rate limiting.
- **Password Security:** Salted BCrypt hashing (`jbcrypt`) and mandatory temporary-password rotation on first login for approved counselors or admin-reset accounts.
- **Real-Time 1-on-1 Consultation Room:** Live WebSocket messaging via [`ConsultationWebSocket`](Backend/src/main/java/com/restraintobsession/websocket/ConsultationWebSocket.java) (`/ws/consultation`) using short-lived WebSocket tokens (`/api/auth/ws-token`).
- **Real-Time Support Group Chat:** Community groups with open or approval-gated joining, member management, and live WebSocket chat via [`GroupChatWebSocket`](Backend/src/main/java/com/restraintobsession/websocket/GroupChatWebSocket.java) (`/ws/group-chat`).
- **Counselor Verification & Scheduling:** Public counselor application/registration with credential document upload, admin review workflow, weekly availability management, and slot locking.
- **Recovery Goal Tracking:** Personal member goal creation, progress percentage tracking, and status updates (`NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`).
- **Community Discussions & Feedback:** Moderated discussion threads with comments, public success stories, and user feedback tracking.
- **Rehabilitation Center Directory:** Searchable directory of rehabilitation centers with location details, services offered, operating hours, and admin management.
- **Audit Logging & Notifications:** System-wide audit trail (`audit_logs`) for sensitive actions and in-app user notifications (`notifications`).

---

## User Roles

| Role | Access Scope & Capabilities |
| :--- | :--- |
| **Visitor** | Browse public pages (home, about, addiction types, recovery information, resources, awareness articles, success stories, rehabilitation centers), submit feedback/contact inquiries, and register as a Member or apply as a Counselor. |
| **Member** | Manage personal profile & profile image, track recovery goals, browse verified counselors, submit & cancel counseling requests, join live 1-on-1 consultation rooms, join support groups & group chat, participate in community discussions, and view notifications. |
| **Counselor** | Undergo credential verification before full access; manage professional profile & weekly availability slots; review, accept, or reject counseling requests; conduct live 1-on-1 consultations; manage assigned members & support groups; and view reports/notifications. |
| **Admin** | Manage users and account statuses (`ACTIVE`, `SUSPENDED`, `INACTIVE`); review and approve/reject counselor applications and uploaded documents; manage awareness articles, success stories, rehabilitation centers, support groups, discussions, feedback, notifications, and audit logs. *(Admin password recovery is explicitly disabled at the filter level for security.)* |

---

## Technology Stack

### Frontend
- **Markup & Styling:** HTML5, CSS3 ([`style.css`](Frontend/css/style.css), [`dashboard.css`](Frontend/css/dashboard.css), [`responsive.css`](Frontend/css/responsive.css))
- **UI Framework & Icons:** Bootstrap 5.3.3, Bootstrap Icons 1.11.3
- **Client Logic:** Vanilla JavaScript (ES6+), Fetch API with session credentials, WebSocket client ([`auth-guard.js`](Frontend/js/auth-guard.js))

### Backend
- **Language & Build:** Java 8 (JDK 1.8), Apache Maven 3.6+ (WAR packaging via [`Backend/pom.xml`](Backend/pom.xml))
- **Web & Real-Time:** Java EE 8 (`javax.servlet-api` 3.1.0), JSP 2.3.1, JSTL 1.2, JSR-356 WebSocket API 1.1
- **Security & Utilities:** `jbcrypt` 0.4, `javax.mail` 1.6.2 (SMTP), custom [`CorsFilter`](Backend/src/main/java/com/restraintobsession/security/CorsFilter.java), [`SecurityFilter`](Backend/src/main/java/com/restraintobsession/security/SecurityFilter.java), and [`EncodingFilter`](Backend/src/main/java/com/restraintobsession/security/EncodingFilter.java)

### Database & Infrastructure
- **Database:** MySQL 5.7+ / MariaDB 10.4+ (`mysql-connector-java` 5.1.49)
- **Application Server:** Apache Tomcat 9 (`tomcat:9.0-jre8-temurin`)
- **Containerization & Hosting:** Docker ([`Dockerfile`](Dockerfile)), Vercel (Frontend), Render (Backend)

---

## System Architecture

The repository separates browser-facing assets (`Frontend/`) from server-side Java code (`Backend/`). During Maven's `package` phase, `Frontend/` is copied into the root of `RESTRAINT_OBSESSION.war`, allowing the application to run either as a single unified WAR on Tomcat 9 or in a split cloud deployment (Vercel + Render).

```mermaid
flowchart LR
    Browser["Browser Client<br/>(HTML5 / Bootstrap 5 / Vanilla JS)"]
    Vercel["Vercel Edge<br/>(Static Frontend + /api & /media Proxy)"]
    Filters["Tomcat 9 Filters<br/>(CorsFilter -> EncodingFilter -> SecurityFilter)"]
    Servlets["REST Servlets<br/>(/api/auth, /api/member, /api/counselor, /api/admin, ...)"]
    WS["JSR-356 WebSockets<br/>(/ws/consultation, /ws/group-chat)"]
    ServiceDAO["Service & DAO Layers<br/>(JDBC + BCrypt + EmailService)"]
    DB[("MySQL / MariaDB<br/>restraint_obsession")]

    Browser -->|HTTPS| Vercel
    Vercel -->|"HTTPS (/api/*, /media/*)"| Filters
    Browser -->|"WSS (wsToken)"| WS
    Filters --> Servlets
    Servlets --> ServiceDAO
    WS --> ServiceDAO
    ServiceDAO -->|JDBC| DB
```

### Repository Structure

```text
.
├── Dockerfile                          # Multi-stage Maven build + Tomcat 9 runtime
├── README.md                           # Project documentation
├── Frontend/                           # Static HTML, CSS, JS, and image assets
│   ├── vercel.json                     # Vercel API/media rewrite rules
│   ├── css/                            # Custom stylesheets (style, dashboard, responsive)
│   ├── js/                             # Auth guard, navigation, dashboard, interactions
│   ├── assets/                         # Brand emblem and awareness/article visuals
│   ├── admin/                          # Admin portal HTML views
│   ├── counselor/                      # Counselor portal HTML views
│   ├── member/                         # Member portal HTML views
│   └── visitor/                        # Public visitor HTML views
└── Backend/
    ├── pom.xml                         # Maven WAR build configuration
    ├── database/
    │   ├── schema.sql                  # Core database schema
    │   ├── migration_sync_schema.sql   # Extended tables (articles, groups, appointments, etc.)
    │   ├── setup_first_admin.sql       # Initial admin bootstrap script
    │   └── optional_seed_data.sql      # Optional local sample data
    └── src/main/
        ├── java/com/restraintobsession/
        │   ├── config/                 # DBConfig (env vars + db.properties loader)
        │   ├── controller/             # REST & media Servlets
        │   ├── dao/                    # JDBC Data Access Objects
        │   ├── model/                  # Domain entities
        │   ├── security/               # CORS, Encoding, RBAC SecurityFilter, Session/Token utils
        │   ├── service/                # Business logic services
        │   ├── util/                   # EmailService, FileUploadUtil, JsonUtil, LocationUtil
        │   └── websocket/              # ConsultationWebSocket & GroupChatWebSocket
        ├── resources/
        │   └── db.properties.example   # Template for local DB/SMTP configuration
        └── webapp/WEB-INF/
            ├── web.xml                 # Filter & Servlet mappings, session config
            └── views/                  # Server-side JSP views
```

---

## Database Overview

The database schema (`restraint_obsession`) is defined across [`Backend/database/schema.sql`](Backend/database/schema.sql) and [`Backend/database/migration_sync_schema.sql`](Backend/database/migration_sync_schema.sql):

| Domain | Tables |
| :--- | :--- |
| **Users & Auth** | `users`, `member_profiles`, `counselor_profiles`, `counselor_requests`, `counselor_reviews`, `email_otp_verifications`, `password_reset_tokens` |
| **Counseling & Goals** | `counseling_requests`, `counseling_appointments`, `appointment_comments`, `counselor_availability`, `counseling_slot_locks`, `member_counselor_assignments`, `member_goals` |
| **Community & Chat** | `groups`, `group_members`, `group_join_requests`, `group_messages`, `discussions`, `discussion_comments` |
| **Content & Directory** | `awareness_articles`, `success_stories`, `rehabilitation_centers` |
| **Operations** | `notifications`, `feedback`, `audit_logs` |

---

## Screenshots

No static UI screenshots are committed to the repository yet. You can explore the live interface directly at **[https://restraint-obsession.vercel.app/](https://restraint-obsession.vercel.app/)**.

Recommended captures to add under `docs/screenshots/` before final portfolio presentation:
- Public Landing Page & Awareness Articles
- Member Dashboard & Recovery Goal Tracker
- Counselor Availability & Consultation Room (WebSocket)
- Support Group Directory & Live Group Chat
- Admin Verification & Moderation Console

---

## Installation and Setup Instructions

### Prerequisites

- **JDK 8** (Eclipse Temurin / OpenJDK 8)
- **Apache Maven 3.6+**
- **Apache Tomcat 9** (or Docker)
- **MySQL 5.7+** or **MariaDB 10.4+**

### 1. Database Setup

1. Start your local MySQL/MariaDB server.
2. Create the database:
   ```sql
   CREATE DATABASE restraint_obsession CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
3. Import the schema and migration scripts in order:
   ```bash
   mysql -u <your_user> -p restraint_obsession < Backend/database/schema.sql
   mysql -u <your_user> -p restraint_obsession < Backend/database/migration_sync_schema.sql
   ```
4. *(Optional for local testing)* Review [`Backend/database/setup_first_admin.sql`](Backend/database/setup_first_admin.sql) and [`Backend/database/optional_seed_data.sql`](Backend/database/optional_seed_data.sql), and update default credentials before running in any non-local environment.

### 2. Configuration

Copy [`Backend/src/main/resources/db.properties.example`](Backend/src/main/resources/db.properties.example) to `Backend/src/main/resources/db.properties` for local development (gitignored), or configure environment variables (which override `db.properties`):

| Variable | Description |
| :--- | :--- |
| `DB_URL` | JDBC connection URL (e.g., `jdbc:mysql://localhost:3306/restraint_obsession?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true`) |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` | SMTP settings for Email OTP and notifications |
| `SMTP_MOCK` | Set `true` for local testing without an SMTP server; set `false` in production |
| `APP_BASE_URL` | Public or local base URL of the application |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed origins for cross-origin requests |

### 3. Build & Run Locally (Maven + Tomcat 9)

```bash
cd Backend
mvn clean package
```

This produces `Backend/target/RESTRAINT_OBSESSION.war`. Deploy the WAR into Tomcat 9's `webapps/` directory, start Tomcat, and open:

```text
http://localhost:8080/RESTRAINT_OBSESSION/
```

### 4. Run with Docker

```bash
docker build -t restraint-obsession .
docker run -p 10000:10000 \
  -e DB_URL="<your_jdbc_url>" \
  -e DB_USERNAME="<your_db_user>" \
  -e DB_PASSWORD="<your_db_password>" \
  -e SMTP_MOCK="true" \
  restraint-obsession
```

---

## API Overview

All REST endpoints are mapped in [`Backend/src/main/webapp/WEB-INF/web.xml`](Backend/src/main/webapp/WEB-INF/web.xml) and return JSON responses:

| Endpoint Prefix | Controller | Purpose |
| :--- | :--- | :--- |
| `/api/auth/*` | [`AuthServlet`](Backend/src/main/java/com/restraintobsession/controller/AuthServlet.java) | OTP send/verify, registration, login, logout, password reset, password change, WebSocket token issuance (`/ws-token`) |
| `/api/member/*` | [`MemberServlet`](Backend/src/main/java/com/restraintobsession/controller/MemberServlet.java) | Member profile, profile image, dashboard data, appointments, activities, comments, booking cancellations |
| `/api/counselor/*` | [`CounselorServlet`](Backend/src/main/java/com/restraintobsession/controller/CounselorServlet.java) | Counselor profile, weekly/slot availability, dashboard, assigned members, reports |
| `/api/admin/*` | [`AdminServlet`](Backend/src/main/java/com/restraintobsession/controller/AdminServlet.java) | User management, counselor verification reviews, status updates, system administration |
| `/api/counseling-requests/*` | [`CounselingRequestServlet`](Backend/src/main/java/com/restraintobsession/controller/CounselingRequestServlet.java) | Counseling request submission, listing, and status transitions |
| `/api/groups/*` | [`GroupServlet`](Backend/src/main/java/com/restraintobsession/controller/GroupServlet.java) | Support group CRUD, join/leave, join request review, group messages, member removal |
| `/api/discussions/*` | [`DiscussionServlet`](Backend/src/main/java/com/restraintobsession/controller/DiscussionServlet.java) | Community discussion threads and comments |
| `/api/articles/*` | [`ArticleServlet`](Backend/src/main/java/com/restraintobsession/controller/ArticleServlet.java) | Awareness articles management and public retrieval |
| `/api/success-stories/*` | [`SuccessStoryServlet`](Backend/src/main/java/com/restraintobsession/controller/SuccessStoryServlet.java) | Recovery success stories |
| `/api/rehab-centers/*` | [`RehabCenterServlet`](Backend/src/main/java/com/restraintobsession/controller/RehabCenterServlet.java) | Rehabilitation center directory CRUD and search |
| `/api/notifications/*` | [`NotificationServlet`](Backend/src/main/java/com/restraintobsession/controller/NotificationServlet.java) | User notifications retrieval and read-state management |
| `/api/feedback/*` | [`FeedbackServlet`](Backend/src/main/java/com/restraintobsession/controller/FeedbackServlet.java) | User feedback submission and admin review |
| `/media/*`, `/api/documents/*` | [`MediaServlet`](Backend/src/main/java/com/restraintobsession/controller/MediaServlet.java) | Profile image serving and authorized counselor credential document downloads |

### WebSocket Endpoints

- **`/ws/consultation`** ([`ConsultationWebSocket`](Backend/src/main/java/com/restraintobsession/websocket/ConsultationWebSocket.java)) — Real-time 1-on-1 counseling consultation messaging.
- **`/ws/group-chat`** ([`GroupChatWebSocket`](Backend/src/main/java/com/restraintobsession/websocket/GroupChatWebSocket.java)) — Real-time support group chat messaging.

---

## Deployment Details

- **Frontend (Vercel):** Configured via [`Frontend/vercel.json`](Frontend/vercel.json) to serve static HTML/CSS/JS assets and rewrite `/api/:path*` and `/media/:path*` to the Render backend.
- **Backend (Render + Docker):** Built via [`Dockerfile`](Dockerfile) using `maven:3.8.8-eclipse-temurin-8` and deployed on `tomcat:9.0-jre8-temurin` listening on port `10000` with `RemoteIpValve` enabled for `x-forwarded-proto` HTTPS forwarding.
- **Cross-Origin & Session Handling:** [`CorsFilter`](Backend/src/main/java/com/restraintobsession/security/CorsFilter.java) manages allowed origins and cross-site cookie compatibility, while [`auth-guard.js`](Frontend/js/auth-guard.js) attaches `credentials: 'include'` to API calls and exchanges session auth for short-lived `wsToken` parameters on WebSocket connections.

---

## Future Enhancements

- Automated CI/CD pipeline (GitHub Actions) for Maven build verification and Docker image checks.
- End-to-end integration test suite and OpenAPI/Swagger documentation for REST endpoints.
- Real-time push/browser notifications alongside in-app notification polling.
- Enhanced analytics dashboards for counselors and administrators (recovery milestone trends and group engagement).
- Multi-language localization support for broader community accessibility.

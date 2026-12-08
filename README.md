# Restraint Obsession — separated frontend and backend

This package separates the browser-facing files from the Java server-side code while preserving the original web-app URL layout when Maven builds the WAR.

## Folder layout

- `Frontend/` — HTML pages, CSS, JavaScript, images and other static browser assets.
- `Backend/src/main/java/` — Java Servlets, filters, DAO, models, services and utilities.
- `Backend/src/main/webapp/WEB-INF/` — `web.xml`, JSP views and server-side web configuration.
- `Backend/database/` — SQL schema and optional setup scripts.
- `Backend/pom.xml` — Maven WAR build. It compiles Java from `src/main/java`, packages JSP/WEB-INF and copies `Frontend/` into the web-app root.

**Important:** This is still one Java web application at runtime. JSP files must remain on the server under `WEB-INF`; they are not standalone frontend files. The Maven build combines the two source folders into one deployable WAR so existing relative URLs and servlet mappings can continue to work.

## Requirements

- JDK 8
- Maven 3.6+
- Apache Tomcat 9 (or a compatible Java EE 8 / Servlet 3.1 container)
- MySQL 5.7+ or compatible MariaDB

## Local database setup

1. Start MySQL (for example through XAMPP).
2. Create the database `restraint_obsession`.
3. Import `Backend/database/schema.sql`.
4. If required for a local test environment, review and run `setup_first_admin.sql` and `optional_seed_data.sql`. Do not use demo credentials or sample personal data in a public deployment.
5. Set DB connection variables in the application server environment:
   - `DB_URL` — e.g. `jdbc:mysql://localhost:3306/restraint_obsession?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true`
   - `DB_USERNAME`
   - `DB_PASSWORD`
6. For local-only development, you may copy `Backend/src/main/resources/db.properties.example` to `Backend/src/main/resources/db.properties` and edit it. Never commit real credentials. Environment variables override properties.

Email OTP requires valid SMTP settings. For local testing only, `SMTP_MOCK=true` may be used if the application's mock mode is suitable. Do not deploy with mock OTP enabled.

## Build the WAR

Open a terminal in `Backend/` and run:

```bash
mvn clean package
```

Expected output:

`Backend/target/RESTRAINT_OBSESSION.war`

The WAR contains the Java classes, JSP views, `WEB-INF/web.xml`, and static frontend files copied from `Frontend/`.

## Run on Tomcat 9

1. Copy `Backend/target/RESTRAINT_OBSESSION.war` to Tomcat's `webapps/` directory.
2. Start Tomcat.
3. Open `http://localhost:8080/RESTRAINT_OBSESSION/`.

If your Tomcat context path differs, update the `app.baseUrl` setting accordingly.

## Before public hosting

- Replace local database credentials with hosting-provider environment variables.
- Configure real SMTP credentials using environment variables; never commit them.
- Set `SMTP_MOCK=false` only after real SMTP is configured.
- Use HTTPS and secure session cookies in the production container configuration.
- Review uploaded files, SQL seed data, logs, backup folders and sample accounts for private information.
- Confirm you have permission to publish and host this project if it was developed during an internship.

## Notes

This folder split and Maven packaging configuration were prepared from the supplied project archive. They have not been runtime-tested against your local MySQL instance or hosting provider. Build and test locally before publishing.

# Cyber Security Threat Detection and Investigation Engine

A JavaFX/FXML desktop application that simulates network traffic, detects threats, prioritizes alerts, supports investigations, visualizes network activity, and exports reports. The project uses JDK 17, NetBeans/Ant, custom data structures, and MySQL.

## Requirements

- JDK 17
- Apache NetBeans
- XAMPP with Apache and MySQL
- MySQL Connector/J in `lib/`
- JavaFX 17 SDK in `lib/javafx/`

## Setup

1. Start MySQL in XAMPP.
2. Open the project folder in NetBeans.
3. Ensure the project library contains `lib/mysql-connector-j-26.7.0.jar`.
4. Copy `db.properties.example` to `db.properties` and set your MySQL credentials. The local XAMPP example uses `root` with an empty password; use a dedicated account with a strong password outside a local demo.
5. Clean and build the project.
6. Run `defaultpackage.Main`.

`db.properties` is ignored by Git. Alternatively, set `CYBER_DB_HOST`, `CYBER_DB_PORT`, `CYBER_DB_NAME`, `CYBER_DB_USER`, and `CYBER_DB_PASSWORD`. `DBConnection.initDatabase()` creates missing tables and applies additive migrations without dropping existing data.

## Default login

- Username: `admin`
- Password: `admin123`

The default account is required to change its password before opening the dashboard. Passwords are stored with salted PBKDF2 hashes. Existing plaintext accounts are upgraded after a successful login.

## Registration

Select **Create account** on the login screen to register a username and password. Passwords must contain at least 8 characters and are stored as salted PBKDF2 hashes. New accounts receive the `VIEWER` role; an administrator can change the role later in User Management.

## Roles

- `ADMIN`: full access, including user management and data clearing.
- `ANALYST`: can investigate alerts and update statuses.
- `VIEWER`: read-only access.

## Verification

Compile all sources:

```powershell
javac --module-path "lib/javafx" --add-modules javafx.controls,javafx.fxml,javafx.graphics -cp "lib/*" -d out (Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```

Run the self-checks (25 focused checks):

```powershell
java -cp "out;lib/*" tests.AllTests
```

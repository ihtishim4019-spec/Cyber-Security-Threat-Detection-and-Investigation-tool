# Cyber Security Threat Detection and Investigation Engine

## 1. Project Overview

The Cyber Security Threat Detection and Investigation Engine is a Java desktop application developed for a Data Structures course. It simulates network traffic, detects suspicious activity, creates prioritized security alerts, supports analyst investigation, displays network relationships, evaluates security rules, and exports reports.

The implemented interface is built with JavaFX and FXML. JavaFX CSS provides the light enterprise visual design. The application uses JDK 17, NetBeans/Ant, MySQL through XAMPP, and MySQL Connector/J. Business logic uses custom data structures from the `ds` package instead of prohibited Java collection classes.

### Current architecture

```text
JavaFX Login Screen
        |
        v
LoginController
        |
        v
AppContext -> shared application state
        |
        +--> DashboardController
        |       |
        |       +--> Security Overview
        |       +--> Alert Center
        |       +--> Investigations
        |       +--> Network Operations
        |       +--> Reports and Rule Lab
        |
        +--> TrafficSimulator
        +--> ThreatDetector
        +--> InvestigationManager
        +--> Graph and NetworkMatrix
        |
        v
UserDAO / AlertDAO / DBConnection
        |
        v
MySQL cyber_engine database
```

---

## 2. Technology Stack

| Component | Technology |
|---|---|
| Programming language | Java 17 |
| UI framework | JavaFX 17 |
| UI definitions | FXML |
| UI styling | CSS |
| Project system | Apache Ant through NetBeans 17 |
| Database | MySQL/MariaDB in XAMPP |
| JDBC library | MySQL Connector/J |
| Database name | `cyber_engine` |
| Database settings | `db.properties` or `CYBER_DB_*` environment variables |
| Default account | `admin` / `admin123` |

---

## 3. Startup and Login Workflow

### 3.1 Application entry

The application starts in `defaultpackage.Main`.

1. `Main` extends `javafx.application.Application`.
2. JavaFX loads `src/resources/login.fxml`.
3. `LoginController` is selected as the FXML controller.
4. `app.css` is attached to the login scene.
5. The initial window is set to a desktop size of approximately 1120 x 700 pixels.
6. The application displays the professional login screen.

The login screen has:

- A dark-blue brand panel.
- A Cyber Security Operations Center title.
- A status message.
- Username and password fields.
- Sign-in and Create account buttons.
- Friendly database and credential error messages.

### 3.2 Automatic database initialization

When the login screen initializes:

1. `LoginController` starts a JavaFX background `Task`.
2. `DBConnection.initDatabase()` attempts to connect to MySQL.
3. If `cyber_engine` does not exist, it creates the database.
4. It creates missing tables and applies safe additive migrations; it does not drop existing tables.
5. Legacy investigation timestamps are converted to `DATETIME` only after their values are validated.
6. `UserDAO.ensureDefaultAdmin()` creates a salted PBKDF2 hash if the default admin is absent.
7. `AppContext.loadFromDatabase()` loads saved alerts and investigation history and advances the next alert ID.
8. The database initialization and initial load run away from the JavaFX UI thread.

Database settings are read from a local `db.properties` file or environment variables. Copy `db.properties.example` to `db.properties` before first launch. The example is configured for a local XAMPP install; choose a dedicated database account and strong password for any shared or deployed environment.

### 3.3 Login process

1. The user enters a username and password.
2. The sign-in button is disabled and its text changes to "Signing in..."
3. Five failed attempts for the same username trigger a 30-second in-memory lockout.
4. `UserDAO.login()` performs a parameterized SQL query and verifies the salted PBKDF2 password hash.
5. A successfully authenticated legacy plaintext account is upgraded to a hash and its plaintext value is cleared.
6. The first use of the default `admin` account requires choosing a new password.
7. If login succeeds, `AppContext.currentUser` stores the `User` object.
8. The application loads `dashboard.fxml`.
9. The dashboard scene replaces the login scene.
10. `DashboardController` displays the username and role.

The password field is cleared after invalid login. Database errors are shown as friendly messages instead of crashing the application. Password hashes use PBKDF2-HMAC-SHA-256 with a random salt.

### 3.4 Public account registration

1. A new user selects Create account and enters a username, password, and password confirmation.
2. The application validates that the username is unique, no more than 100 characters, and the password is at least 8 characters and confirmed.
3. `UserDAO.registerUser()` creates the account with the `VIEWER` role; users cannot assign themselves elevated roles.
4. The username, salted PBKDF2 password hash, and salt are stored in the MySQL `users` table. Plaintext passwords are not stored.
5. After successful registration, the username is filled into the sign-in form and the user signs in normally. An administrator may promote the account later.

---

## 4. Shared Application State

`gui.AppContext` is the central shared state container for the application.

### 4.1 Shared objects

| Field | Purpose |
|---|---|
| `currentUser` | Signed-in user and role |
| `trafficSimulator` | Generates simulated network events |
| `threatDetector` | Applies threat detection rules |
| `incoming` | Queue of events waiting for processing |
| `eventLog` | Complete linked-list event history |
| `recentBuffer` | Circular queue of the newest events |
| `allAlerts` | Linked list of alerts |
| `systemLog` | Circular linked list of recent system messages |
| `failedLoginCounts` | Hash table for failed-login counts |
| `flaggedIpTrie` | IP prefix search structure |
| `flaggedIpBst` | Sorted blacklist IP index |
| `flaggedIpAvl` | Balanced IP index |
| `investigationManager` | Investigation history and undo operations |
| `topology` | Network graph |
| `networkMatrix` | 2D traffic matrix |
| `userDao` | User database operations |
| `alertDao` | Alert and investigation database operations |

### 4.2 Shared state operations

- `runSimulation(count)` processes a requested number of events.
- `addLog(message)` adds a rotating system message.
- `loadFromDatabase()` loads alerts and investigation records.
- `saveToDatabase()` saves the current alert list.
- `refreshAll()` refreshes registered application panels.

The application retains current simulation data in memory until database load/save actions are performed.

---

## 5. Role-Based Access Control

The `Role` enum has three values:

### 5.1 ADMIN

An administrator can:

- View all information.
- Run simulations.
- Save and load database data.
- Investigate alerts.
- Change alert statuses.
- Add investigation notes.
- Undo investigation actions.
- Access user management.
- Create users.
- Change user roles.
- Delete another user.
- The currently signed-in account cannot be deleted.
- The last administrator cannot be deleted or demoted.

The User Management navigation item is only visible to an ADMIN.

### 5.2 ANALYST

An analyst can:

- View all dashboard information.
- Run simulations.
- Investigate alerts.
- Add notes.
- Change alert statuses.
- Undo investigation actions.
- It cannot manage users.
- User Management is hidden and no user-management operation is available.

### 5.3 VIEWER

A viewer can:

- View dashboard metrics.
- View alerts.
- View network information.
- View reports.
- View investigation details.
- It cannot change alert status.
- It cannot add notes.
- It cannot undo investigation actions.
- It cannot run user management operations.
- Investigation edit controls are disabled or rejected in the controller logic.

---

## 6. Security Overview Workflow

The Overview section is the first dashboard screen.

### 6.1 Metrics

It displays four cards:

1. Total Events
2. Total Alerts
3. Open Alerts
4. Critical Alerts

The metrics are calculated from `AppContext.eventLog` and `AppContext.allAlerts`.

### 6.2 Recent events

The Recent Events card reads the `CircularQueue<NetworkEvent> recentBuffer`.

- The buffer has a capacity of 20 events.
- When a new event arrives and the buffer is full, the oldest event is removed.
- The newest events remain visible.
- If no events exist, the screen displays "No recent events".

### 6.3 System activity

The System Activity card reads the `CircularLinkedList<String> systemLog`.

- It keeps the most recent 100 system messages.
- It includes simulation, database, alert, and investigation actions.
- If no activity exists, it displays "No system activity".

---

## 7. Network Traffic Simulation Workflow

### 7.1 Run Simulation action

The Run simulation button opens a number-entry dialog.

The default suggested value is 100 events. The system rejects:

- Empty input.
- Non-numeric input.
- Zero.
- Negative values.
- Counts greater than 10,000.

The simulation runs in a JavaFX background task so the window remains responsive. The event log retains only the latest 5,000 events. A separate **Run demo scenario** action produces repeatable example events for each detection rule.

For each generated event:

1. `TrafficSimulator.generate()` creates a `NetworkEvent`.
2. The event receives an increasing event ID.
3. It receives a generated source IP.
4. It receives a destination selected from the internal web, database, DNS, and gateway targets.
5. It receives a random event type.
6. It receives a timestamp and random byte count.

### 7.2 Event source generation

For a generated event:

- 50 percent of events use a normal local IP in `192.168.1.1` to `192.168.1.20`.
- 30 percent of events use known attacker addresses `10.0.0.66` or `172.16.5.9`.
- 20 percent of events use an external address in `203.0.113.1` to `203.0.113.250`.

### 7.3 Event types

| Event type | Data generated |
|---|---|
| `LOGIN_SUCCESS` | Random source, destination, and a small byte count |
| `LOGIN_FAILED` | Random source and failed-login counter update |
| `PORT_SCAN` | Immediately generates a HIGH alert |
| `DATA_TRANSFER` | A random byte count from 0 to nearly 8 MB |

### 7.4 Event queue processing

The event queue workflow is:

```text
TrafficSimulator.generate()
        |
        v
Queue<NetworkEvent>.enqueue()
        |
        v
Queue.dequeue()
        |
        v
SinglyLinkedList eventLog.add()
        |
        v
CircularQueue recentBuffer
        |
        v
NetworkMatrix.record()
        |
        v
ThreatDetector.analyzeAll()
        |
        v
Create zero or more Alerts
        |
        v
Update alert and IP registries
```

### 7.5 Network matrix recording

`NetworkMatrix` is a custom dynamically growing 2D integer array wrapper.

For each event:

- Source IP is used as the row.
- Destination IP is used as the column.
- New source and destination addresses are added to the matrix automatically.
- The matrix count is incremented.
- Row totals calculate sent traffic; column totals calculate received traffic.

The Network page shows the 12 most active devices, a total-sent value for each row, and received totals for each visible destination.

---

## 8. Threat Detection Workflow

`ThreatDetector.analyzeAll(NetworkEvent)` evaluates detection expressions using event facts `F` (failed-login threshold), `U` (new unknown source), `P` (port scan), and `B` (large transfer). The compatibility method `analyze()` returns the first alert when a caller expects a single result.

### 8.1 Failed login rule

For each `LOGIN_FAILED` event:

1. Keep a queue of timestamps for each source IP.
2. Remove attempts older than the 60-second window.
3. At 5 attempts in the window, create a HIGH alert.
4. At 10 attempts in the window, create a CRITICAL brute-force alert and reset that IP's attempt window.

Example:

```text
Alert: 5 failed login attempts within one minute
Severity: HIGH
```

```text
Alert: 10 failed login attempts within one minute - possible brute force
Severity: CRITICAL
```

### 8.2 Port scan rule

A `PORT_SCAN` event is evaluated against the configurable `PORT_SCAN` expression (default `P`):

```text
Description: Port scan detected
Severity: HIGH
```

### 8.3 Large transfer rule

If an event is `DATA_TRANSFER`, bytes exceed 5,000,000, and the configurable `LARGE_TRANSFER` expression (default `B`) evaluates true:

```text
Description: Large data transfer: <byte count> bytes
Severity: CRITICAL
```

### 8.4 Unknown IP rule

An unknown source IP is evaluated if it is not in the trusted IP hash table. The first occurrence can produce an unknown-IP alert in addition to an alert for the event type; subsequent detections can still produce other alert types.

- If the IP has not been flagged before, a MEDIUM alert is created.
- `flaggedUnknown` prevents the same IP from generating an unknown-IP alert repeatedly.
- The first 20 local addresses and `192.168.1.100` are trusted.

### 8.5 Alert creation

Every created alert includes:

- Unique increasing alert ID.
- Human-readable description.
- Severity.
- Source IP.
- Initial status `OPEN`.

The alert is added to:

- `AppContext.allAlerts`
- Priority queue for ordering in the Alert Center
- Flagged IP Trie
- Flagged IP Binary Search Tree
- Flagged IP AVL Tree
- Network graph topology

---

## 9. Alert Center Workflow

The Alert Center displays alerts in priority order.

### 9.1 Priority ordering

`Alert.compareTo()` defines ordering:

1. CRITICAL has the highest level.
2. HIGH follows.
3. MEDIUM follows.
4. LOW has the lowest level.
5. For equal severity, older or lower-ID behavior is handled in the comparator.

The JavaFX table builds a custom `PriorityQueue<Alert>` and drains it to create the table rows.

### 9.2 Filters

The following filters are available:

#### Severity filter

- ALL
- CRITICAL
- HIGH
- MEDIUM
- LOW

#### Status filter

- ALL
- OPEN
- IN_PROGRESS
- RESOLVED
- FALSE_POSITIVE

#### IP prefix filter

The IP text field checks the source IP using a prefix comparison.

### 9.3 Status updates

ADMIN and ANALYST can:

- Mark selected alert `IN_PROGRESS`.
- Mark selected alert `RESOLVED`.
- Mark selected alert `FALSE_POSITIVE`.

The workflow is:

1. Read the selected table row.
2. Reject if no row is selected.
3. Reject if the current role cannot investigate.
4. Call `InvestigationManager.updateStatus()`.
5. Add a status record to investigation history.
6. Push the previous status on the undo stack.
7. Call `AlertDAO.updateStatus()`.
8. Add a system log entry.
9. Refresh the table.

### 9.4 Data displayed

Each alert row has:

- Alert ID.
- Severity.
- Source IP.
- Status.
- Description.

---

## 10. Investigation Workflow

The Investigations section supports analyst work.

### 10.1 Alert selection

The page contains an alert combo box populated from `AppContext.allAlerts`.

When an alert is selected:

- Alert ID is displayed.
- Severity is displayed.
- Current status is shown.
- Source IP is shown.
- Alert description is displayed.

### 10.2 Investigation history

`InvestigationManager` stores entries in a `DoublyLinkedList<Investigation>`.

The history can store:

- Investigator notes.
- Status changes.
- Database-loaded investigation records.

The JavaFX investigation screen displays the selected alert's history and provides Previous/Next navigation.

### 10.3 Add note workflow

ADMIN or ANALYST:

1. Select an alert.
2. Enter an investigation note.
3. Optionally select a status.
4. Press Add note.
5. A JavaFX background task transactionally upserts the parent alert, inserts one investigation entry with the analyst username, and updates status.
6. `InvestigationManager` records the note and status as one undoable action after the transaction succeeds.
7. A system log entry is added.

If no note text is entered, a default status note is created.

### 10.4 Undo workflow

Undo uses `Stack<Action>` in `InvestigationManager`.

For each action:

1. Store the alert.
2. Store the old status.
3. Push the action onto the undo stack.

When Undo is pressed:

1. Pop the last action.
2. Remove the last history entry.
3. Restore the alert's old status.
4. In one database transaction, delete the matching investigation record and restore the old alert status.
5. Refresh the selected alert information.

Loaded database history is read-only until new session actions are created; stale undo actions are cleared whenever records are loaded.

### 10.5 Investigate IP workflow

The Investigate IP button reads the selected alert source IP and scans the complete event log.

It returns:

- Source IP.
- Total events from that IP.
- Failed login count.
- Port scan count.
- Total bytes generated.

This is a custom linked-list and model-level analysis rather than a database-only query.

---

## 11. Network Operations Workflow

The Network page is responsible for topology and graph algorithms.

### 11.1 Initial topology

The graph starts with a small infrastructure layout:

| From | To | Weight |
|---|---|---:|
| Internet | Firewall | 1 |
| Firewall | Router | 1 |
| Router | Core Switch | 1 |
| Core Switch | Web Server | 1 |
| Core Switch | Database Server | 1 |
| Core Switch | DNS Server | 1 |
| Router | 192.168.1.100 | 1 |

### 11.2 Alert-based topology additions

When a previously unseen source IP generates an alert:

1. The source IP is added as a graph node.
2. The IP is linked once to the Internet or Router node, based on its address range.
3. Repeated alerts update/reuse the existing link instead of creating duplicate edges.

Graph capacity grows as new flagged addresses appear. The canvas uses a scrollable grid layout so additional nodes do not overlap.

### 11.3 Start and end nodes

The page provides:

- Start node combo box.
- End node combo box.
- BFS button.
- DFS button.
- Shortest path button.
- Algorithm result text area.
- JavaFX Canvas topology drawing.

### 11.4 Breadth-First Search

BFS:

1. Starts at the selected start node.
2. Uses a custom `Queue<Integer>`.
3. Tracks visited nodes with a boolean array.
4. Returns names in visit order.
5. Displays the visit order in the result area.
6. Highlights visited nodes on the canvas.

### 11.5 Depth-First Search

DFS:

1. Starts at the selected start node.
2. Uses recursive graph traversal.
3. Tracks visited nodes.
4. Returns names in visit order.
5. Displays the visit order.
6. Highlights nodes on the canvas.

### 11.6 Dijkstra shortest path

Shortest path:

1. Reads start and end names.
2. Resolves names to graph indexes.
3. Uses a distance array.
4. Uses a previous-node array.
5. Uses a done-node array.
6. Finds the smallest unvisited distance.
7. Relaxes every edge.
8. Reconstructs the path using `Stack<Integer>`.
9. Returns names and total distance.

The graph is undirected, so travel is possible in both directions.

### 11.7 Current network matrix area

The Network page shows a live matrix for the 12 most active devices. Each device row includes its total sent count, and a final totals row shows packets received by each visible destination.

---

## 12. Reports and Rule Lab Workflow

### 12.1 Report tab

The Reports tab creates a live text preview.

It calculates:

- Total alert count.
- Open alert count.
- Counts per severity.
- Most active source IP.
- Alerts from the complete alert list.

The Export text button opens a JavaFX file chooser and calls `ReportGenerator.writeTextReport()`.

The Export CSV button opens a file chooser and calls `ReportGenerator.writeCsv()`.

The exported text report includes:

- Report title.
- Generation timestamp.
- Total alerts.
- Severity counts.
- Open alert count.
- Most active IP.
- Ordered alert details.

The CSV report includes:

- ID.
- Severity.
- Source IP.
- Status.
- Description.

### 12.2 Rule Lab tab

The default rule is `(F&U)|P`.

The flow is:

1. User enters an infix rule.
2. Convert calls `ExpressionConverter.infixToPostfix()`.
3. It also calls `ExpressionConverter.infixToPrefix()`.
4. It builds an `ExpressionTree` from postfix.
5. The result shows postfix, prefix, infix, and tree height.
6. The Evaluate button evaluates the postfix expression.
7. The current implementation uses `F=1`, `U=0`, and `P=1`.

Operators supported by the engine include:

- `&` logical AND
- `|` logical OR
- `+`, `-`, `*`, `/`
- `^` power
- Parentheses

Invalid brackets or invalid characters produce friendly JavaFX error text.

### 12.3 Threat Decision Tree tab

The report screen builds a `BinaryTree<String>` containing:

- Threat
- Login failure
- Large transfer
- Port scan
- Unknown IP
- Review
- Block

It displays:

- Preorder list.
- Inorder list.
- Postorder list.

This tab demonstrates Binary Tree traversal behavior.

---

## 13. User Management Workflow

User Management is only available to ADMIN.

### 13.1 View users

`UserDAO.listUsers()` returns a custom `SinglyLinkedList<User>`:

- ID.
- Username.
- Role.

### 13.2 Create user

The admin enters:

- Username.
- Password.
- Role.

`UserDAO.createUser()` inserts a row in the `users` table.

### 13.3 Change role

The admin selects a user and role:

- `ADMIN`
- `ANALYST`
- `VIEWER`

`UserDAO.updateRole()` updates the role column.

### 13.4 Delete user

The admin selects a user and presses Delete.

Rules:

- The currently signed-in account cannot be deleted.
- Other selected users can be deleted.
- `UserDAO.deleteUser()` removes the row.

---

## 14. Database Save and Load Workflow

### 14.1 Save

The Save button starts a JavaFX background task.

1. `context.saveToDatabase()` is called.
2. `AlertDAO.saveAll()` loops over `allAlerts`.
3. `saveAlert()` uses SQL insert-or-update behavior.
4. Existing alert IDs are updated.
5. New alert IDs are inserted.
6. A success or database error dialog is shown.

`saveToDatabase()` upserts all alerts. Investigation notes and status changes are written immediately in a transaction with the parent alert. Undo deletes the matching investigation row and restores the previous alert status in the same transaction.

### 14.2 Load

The Load button starts a JavaFX background task.

1. `AlertDAO.loadAll()` loads all alert rows.
2. `AlertDAO.loadAllInvestigations()` loads investigation rows before in-memory state is replaced.
3. The next alert ID advances past the largest loaded ID.
4. Investigation history and its undo stack are reset before the database history is loaded.
5. A success or database error dialog is shown.

---

## 15. Database Schema

### 15.1 `users`

```sql
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NULL,
    password_hash VARCHAR(255) NULL,
    password_salt VARCHAR(255) NULL,
    force_password_change BOOLEAN NOT NULL DEFAULT FALSE,
    role VARCHAR(20) NOT NULL
);
```

Purpose:

- Store application login accounts and role values.
- New passwords use PBKDF2-HMAC-SHA-256 with a per-user random salt.
- The legacy `password` column is cleared after a successful legacy login upgrades the account.
- Default admin accounts must change their password before using the dashboard.

### 15.2 `alerts`

```sql
CREATE TABLE alerts (
    id INT PRIMARY KEY,
    description VARCHAR(500),
    severity VARCHAR(20),
    source_ip VARCHAR(100),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN'
);
```

Purpose:

- Persist detected alerts.
- Store description, severity, source IP, and status.

### 15.3 `investigations`

```sql
CREATE TABLE investigations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    alert_id INT,
    note TEXT,
    status VARCHAR(30),
    created_at DATETIME,
    analyst VARCHAR(100),
    FOREIGN KEY (alert_id) REFERENCES alerts(id) ON DELETE CASCADE
);
```

Purpose:

- Persist investigation notes, status actions, timestamps, and analyst usernames.
- Link records to an alert.

On startup, existing `VARCHAR` timestamps are validated and converted to `DATETIME`. If any value cannot be safely parsed, startup reports the issue instead of silently discarding data.

---

## 16. Data Structure Usage

| Data structure | Implementation | Project usage |
|---|---|---|
| Array | Java array | Network matrix storage |
| 2D array | `int[][]` | Source-to-destination traffic counts |
| Singly linked list | `SinglyLinkedList<T>` | Event log, alert list, graph adjacency, refresh registry |
| Doubly linked list | `DoublyLinkedList<T>` | Investigation history |
| Circular linked list | `CircularLinkedList<T>` | Rotating system log |
| Stack | `Stack<T>` | Investigation undo and Dijkstra path reconstruction |
| Queue | `Queue<T>` | Incoming event processing and Graph BFS |
| Circular queue | `CircularQueue<T>` | Recent-event buffer |
| Priority queue | `PriorityQueue<T>` | Alert ordering in Alert Center |
| Max heap | `MaxHeap<T>` | Priority queue backing structure |
| Hash table | `HashTable<K,V>` | Failed-login counts and Network Matrix indexes |
| Binary tree | `BinaryTree<T>` | Threat decision tree traversals |
| Binary search tree | `BinarySearchTree<T>` | Sorted IP registry |
| AVL tree | `AVLTree<T>` | Balanced IP registry |
| Trie | `Trie` | IP prefix search |
| Graph | `Graph` | Network topology and BFS/DFS/Dijkstra |
| Expression converter | `ExpressionConverter` | Infix to postfix/prefix |
| Expression evaluator | `ExpressionEvaluator` | Stack-based expression evaluation |
| Expression tree | `ExpressionTree` | Rule tree representation |

Prohibited collection classes are not used for the required data-structure logic.

---

## 17. JavaFX UI Structure

### 17.1 FXML files

| File | Purpose |
|---|---|
| `src/resources/login.fxml` | Login screen |
| `src/resources/dashboard.fxml` | Main sidebar, topbar, and content host |
| `src/resources/app.css` | Shared JavaFX design system |

### 17.2 JavaFX controllers

| Controller | Responsibility |
|---|---|
| `Main` | Starts the JavaFX application |
| `LoginController` | Database initialization and authentication |
| `DashboardController` | Navigation and all feature screens |

### 17.3 Visual design

The interface follows a light enterprise design:

- White cards.
- Light grey application canvas.
- Navy and blue brand colors.
- Slate text.
- Orange warning color.
- Red critical color.
- Green success operations where needed.
- Segoe UI typography.
- 12 to 20 pixel spacing.
- Rounded cards and controls.
- Clear sidebar navigation.
- Responsive metric grids.
- Native Windows title bar.

The custom in-dashboard window-control section was removed. Minimize, maximize, restore, and close are provided by the native Windows title bar.

---

## 18. Complete End-to-End Flow

```text
Start MySQL
        |
        v
Launch JavaFX Main
        |
        v
Load login FXML
        |
        v
Initialize database and default admin
        |
        v
Enter credentials
        |
        v
Validate user and role
        |
        v
Open dashboard
        |
        v
Choose workspace section
        |
        +--> View metrics
        +--> Run simulation
        +--> Generate events
        +--> Detect alerts
        +--> Filter alert center
        +--> Investigate alert
        +--> Add note or change status
        +--> Undo action
        +--> Search IP
        +--> Run graph algorithms
        +--> Export reports
        +--> Evaluate detection rules
        +--> Manage users if ADMIN
        |
        v
Save or load MySQL data
        |
        v
Logout or close application
```

---

## 19. Setup Instructions

### 19.1 Prerequisites

Install:

- JDK 17.
- NetBeans 17 or a compatible IDE.
- XAMPP.
- JavaFX 17 SDK.
- MySQL Connector/J.

### 19.2 Start MySQL

1. Open XAMPP Control Panel.
2. Start MySQL.
3. Verify port 3306 is listening.
4. Copy `db.properties.example` to `db.properties` and set your database credentials. `db.properties` is ignored by Git.
5. Environment variables `CYBER_DB_HOST`, `CYBER_DB_PORT`, `CYBER_DB_NAME`, `CYBER_DB_USER`, and `CYBER_DB_PASSWORD` can be used instead.

### 19.3 Configure JavaFX

The project uses:

- `lib/javafx/`
- `javafx.base.jar`
- `javafx.controls.jar`
- `javafx.fxml.jar`
- `javafx.graphics.jar`

Ant runtime settings use JDK 17 and add:

```text
--module-path <project>/lib/javafx
--add-modules javafx.controls,javafx.fxml,javafx.graphics
```

### 19.4 Open and run

1. Open the project in NetBeans.
2. Set JDK 17 as the project platform.
3. Confirm JavaFX libraries are in `lib/javafx`.
4. Clean and Build.
5. Run `defaultpackage.Main`.

### 19.5 First login

Use:

```text
Username: admin
Password: admin123
```

The default account must set a new password before the dashboard opens. Passwords require at least 8 characters.

---

## 20. Build and Test Commands

### Compile with NetBeans Ant

```bat
"C:\Program Files\NetBeans-17\netbeans\extide\ant\bin\ant.bat" clean jar
```

### Run through NetBeans Ant

```bat
"C:\Program Files\NetBeans-17\netbeans\extide\ant\bin\ant.bat" run
```

### Compile manually

```powershell
javac --module-path "lib/javafx" --add-modules javafx.controls,javafx.fxml,javafx.graphics -cp "lib/*" -d out (Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```

### Run tests

```powershell
java -cp "out;lib/*" tests.AllTests
```

The test runner currently performs 25 self-checks covering core data structures, dynamic graph/matrix behavior, detection thresholds, alert IDs, investigations, enum status validation, login lockout, simulation limits, reproducible traffic, and expression evaluation.

---

## 21. Manual Testing Workflow

1. Start XAMPP MySQL.
2. Launch the application.
3. Confirm database initialization succeeds.
4. Sign in with `admin` / `admin123`.
5. Set a new password when prompted, then confirm the Overview page opens.
6. Run 100 simulated events.
7. Confirm total event and alert counts change.
8. Run the deterministic demo scenario and confirm failed-login, port-scan, large-transfer, and unknown-IP alerts appear.
9. Open Alert Center.
10. Filter by severity and status.
11. Filter by IP prefix.
12. Select an alert.
13. Change status as ADMIN or ANALYST.
14. Open Investigations and navigate Previous/Next history entries.
15. Add a note with a status change and confirm it is one undoable action.
16. Press Undo and verify both database status and investigation history are restored.
17. Press Investigate IP.
18. Open Network and verify the traffic matrix includes newly observed devices and totals.
19. Run BFS, DFS, and shortest path; verify result highlighting and edge weights.
20. Open Reports and export TXT and CSV.
21. Open Rule Lab, edit the 0/1 variables, evaluate a rule, and apply a detection rule.
22. Open Threat Decision Tree and verify traversal lists.
23. Open User Management, create a test user, and verify that the last admin cannot be deleted or demoted.
24. Save alerts and load alerts; verify new simulations continue with unique alert IDs.
25. Sign out and confirm the login screen appears again.

---

## 22. Current Implementation Status

Implemented:

- JavaFX login screen.
- JavaFX FXML dashboard.
- Shared application context.
- Role-based navigation.
- ADMIN user management.
- Traffic simulation.
- Threat detection.
- Priority alert ordering.
- Alert filtering.
- Alert status updates.
- Investigation notes.
- Investigation undo.
- IP investigation summary.
- Graph BFS.
- Graph DFS.
- Dijkstra shortest path.
- JavaFX Canvas graph drawing.
- Reports and CSV/TXT export.
- Expression conversion.
- Expression evaluation.
- Expression tree display.
- Threat decision tree traversal.
- MySQL initialization.
- Default admin initialization and forced first-login password change.
- PBKDF2 password hashing and one-time legacy password migration.
- Per-username login lockout after repeated failures.
- Database configuration through ignored properties or environment variables.
- Safe database schema migrations and investigation analyst attribution.
- Database save/load.
- Persisted investigation undo.
- Dynamic graph capacity, duplicate edge updates, and dynamic traffic matrix.
- Deterministic demo scenario and bounded background simulation.
- Light professional CSS theme.
- Native Windows title bar controls.

Current limitations or areas for future improvement:

- Login lockout state is in memory and resets when the application restarts.
- Detection rules are currently held in memory and are not persisted between launches.
- The matrix screen displays the 12 most active devices at a time; the underlying matrix retains all observed addresses.
- The topology canvas scrolls as it grows, but very large graphs may still be difficult to inspect.
- The application analyzes simulated events; it does not capture live network traffic.
- Use a dedicated MySQL account with a strong password outside local XAMPP demonstrations.

---

## 23. Final Summary

The project follows this complete operational chain:

```text
Login
  -> Shared state initialization
  -> Role validation
  -> Dashboard overview
  -> Simulation event generation
  -> Queue and circular-buffer processing
  -> Threat detection
  -> Priority alert creation
  -> Alert filtering and status updates
  -> Investigation notes and undo
  -> IP and graph analysis
  -> Expression and rule evaluation
  -> Report export
  -> Optional MySQL persistence
  -> Logout
```

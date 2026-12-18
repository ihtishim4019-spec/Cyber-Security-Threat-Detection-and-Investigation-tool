# Cyber Security Threat Detection and Investigation Engine

## Project requirements

- Java 17 desktop application using JavaFX and FXML. Do not add Swing or AWT UI code.
- Existing NetBeans/Ant build; do not migrate to Maven or Gradle unless explicitly requested.
- Use the existing JavaFX controls, FXML resources, and `app.css` design patterns.
- Database access uses MySQL Connector/J and the `db` package.
- Keep user-facing text, comments, and documentation in English.

## Architecture

- `src/defaultpackage/Main.java` starts the JavaFX application.
- `src/resources/*.fxml` contains the login and dashboard layouts.
- `src/gui/fx/` contains JavaFX screen controllers.
- `src/gui/AppContext.java` owns shared runtime state.
- `src/ds/` contains the custom data structures used by the coursework.
- `src/engine/` contains simulation, detection, network, and investigation logic.
- `src/db/` contains JDBC access and additive schema migrations.

## Implementation rules

1. Preserve existing public method signatures unless a change is required and all callers are updated.
2. Keep JDBC calls and long-running simulations off the JavaFX Application Thread. Apply UI updates in JavaFX `Task` event handlers.
3. Use parameterized SQL statements. Never drop or recreate the database as a migration strategy.
4. Do not store plaintext passwords or commit local database credentials. Configure them in ignored `db.properties` or environment variables; update `db.properties.example` when configuration changes.
5. Use custom classes in `ds` for coursework data-structure behavior. JavaFX `ObservableList` and Java arrays are acceptable for UI presentation.
6. Keep role restrictions enforced by application logic as well as by disabling unavailable UI controls.
7. Add focused regression tests in `src/tests/AllTests.java` for behavior changes.
8. Update `docs/PROJECT_WORKFLOW.md` and `README.md` when workflows, schema, setup, or limitations change.

## Validation

- Build with the NetBeans Ant project on JDK 17.
- Run `tests.AllTests` after code changes.
- Database integration tests require a configured local MySQL/MariaDB instance; do not assume database access in automated checks.

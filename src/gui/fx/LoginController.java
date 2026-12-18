package gui.fx;

import db.DBConnection;
import db.UserDAO;
import gui.AppContext;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import model.User;
import java.sql.SQLException;

/** JavaFX controller for secure sign-in. */
public class LoginController {
    private final AppContext context;
    private final Stage stage;

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private Button registerButton;

    public LoginController(AppContext context, Stage stage) {
        this.context = context;
        this.stage = stage;
    }

    @FXML
    private void initialize() {
        errorLabel.setText("");
        initializeDatabase();
    }

    private void initializeDatabase() {
        setAuthActionsDisabled(true);
        loginButton.setText("Connecting...");
        Task<Void> task = new Task<Void>() {
            protected Void call() throws Exception {
                DBConnection.initDatabase();
                new UserDAO().ensureDefaultAdmin();
                context.loadFromDatabase();
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            setAuthActionsDisabled(false);
            loginButton.setText("Sign in");
            setLoginMessage("", false);
        });
        task.setOnFailed(event -> {
            setAuthActionsDisabled(false);
            loginButton.setText("Sign in");
            setLoginMessage("Database unavailable. Start MySQL in XAMPP and check db.properties.", false);
        });
        new Thread(task, "database-initializer").start();
    }

    @FXML
    private void onLogin() {
        setLoginMessage("", false);
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            setLoginMessage("Enter both username and password.", false);
            return;
        }
        long lockRemaining = context.loginLockRemainingMillis(username);
        if (lockRemaining > 0) {
            long seconds = (lockRemaining + 999) / 1000;
            setLoginMessage("Too many failed sign-in attempts. Try again in " + seconds + " seconds.", false);
            return;
        }
        setAuthActionsDisabled(true);
        loginButton.setText("Signing in...");
        Task<User> task = new Task<User>() {
            protected User call() throws Exception {
                return context.userDao.login(username, password);
            }
        };
        task.setOnSucceeded(event -> {
            User user = task.getValue();
            setAuthActionsDisabled(false);
            loginButton.setText("Sign in");
            if (user == null) {
                long lockedFor = context.recordFailedLogin(username);
                setLoginMessage("Invalid username or password.", false);
                if (lockedFor > 0) {
                    setLoginMessage("Too many failed sign-in attempts. Try again in 30 seconds.", false);
                }
                passwordField.clear();
                return;
            }
            context.clearFailedLogins(username);
            context.currentUser = user;
            if (user.mustChangePassword()) requestPasswordChange(user);
            else openDashboard();
        });
        task.setOnFailed(event -> {
            setAuthActionsDisabled(false);
            loginButton.setText("Sign in");
            setLoginMessage("Database unavailable or login failed.", false);
        });
        new Thread(task, "login-worker").start();
    }

    @FXML
    private void onRegister() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Create account");
        dialog.setHeaderText("Register a new VIEWER account");
        ButtonType create = new ButtonType("Create account", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(create, cancel);
        dialog.getDialogPane().getStylesheets().add(
                getClass().getResource("/resources/app.css").toExternalForm());

        TextField newUsername = new TextField();
        newUsername.setPromptText("Username");
        PasswordField newPassword = new PasswordField();
        newPassword.setPromptText("At least 8 characters");
        PasswordField confirmation = new PasswordField();
        confirmation.setPromptText("Confirm password");
        Label message = new Label();
        message.getStyleClass().add("error-label");
        message.setWrapText(true);
        VBox form = new VBox(10, newUsername, newPassword, confirmation, message);
        form.setPrefWidth(340);
        dialog.getDialogPane().setContent(form);

        Button createButton = (Button) dialog.getDialogPane().lookupButton(create);
        createButton.getStyleClass().add("primary-button");
        createButton.addEventFilter(ActionEvent.ACTION, event -> {
            String username = newUsername.getText().trim();
            String password = newPassword.getText();
            if (username.isEmpty()) {
                message.setText("Username is required.");
                event.consume();
                return;
            }
            if (username.length() > 100) {
                message.setText("Username must be 100 characters or fewer.");
                event.consume();
                return;
            }
            if (password.length() < 8) {
                message.setText("Password must contain at least 8 characters.");
                event.consume();
                return;
            }
            if (!password.equals(confirmation.getText())) {
                message.setText("Passwords do not match.");
                event.consume();
                return;
            }

            event.consume();
            createButton.setDisable(true);
            setAuthActionsDisabled(true);
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    context.userDao.registerUser(username, password);
                    return null;
                }
            };
            task.setOnSucceeded(done -> {
                setAuthActionsDisabled(false);
                loginButton.setText("Sign in");
                usernameField.setText(username);
                passwordField.clear();
                setLoginMessage("Account created. Sign in with your new credentials.", true);
                dialog.close();
            });
            task.setOnFailed(failed -> {
                setAuthActionsDisabled(false);
                loginButton.setText("Sign in");
                createButton.setDisable(false);
                Throwable failure = task.getException();
                if (failure instanceof SQLException && ((SQLException) failure).getErrorCode() == 1062) {
                    message.setText("That username is already registered.");
                } else if (failure != null) {
                    message.setText("Could not create account: " + failure.getMessage());
                } else {
                    message.setText("Could not create account. Please try again.");
                }
            });
            new Thread(task, "user-registration").start();
        });
        dialog.show();
    }

    private void setAuthActionsDisabled(boolean disabled) {
        loginButton.setDisable(disabled);
        registerButton.setDisable(disabled);
    }

    private void setLoginMessage(String text, boolean success) {
        errorLabel.setText(text);
        errorLabel.getStyleClass().remove("error-label");
        errorLabel.getStyleClass().remove("success-label");
        errorLabel.getStyleClass().add(success ? "success-label" : "error-label");
    }

    private void requestPasswordChange(User user) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(stage);
        dialog.setTitle("Change default password");
        dialog.setHeaderText("Choose a new password before continuing.");
        ButtonType save = new ButtonType("Save password", ButtonBar.ButtonData.OK_DONE);
        ButtonType signOut = new ButtonType("Sign out", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(save, signOut);
        dialog.setResultConverter(button -> button);

        PasswordField newPassword = new PasswordField();
        newPassword.setPromptText("At least 8 characters");
        PasswordField confirmation = new PasswordField();
        confirmation.setPromptText("Confirm new password");
        Label message = new Label();
        message.getStyleClass().add("error-label");
        javafx.scene.layout.VBox content = new javafx.scene.layout.VBox(10,
                newPassword, confirmation, message);
        content.setPrefWidth(340);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(save);
        boolean[] passwordChanged = {false};
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String candidate = newPassword.getText();
            if (candidate.length() < 8) {
                message.setText("The new password must contain at least 8 characters.");
                event.consume();
                return;
            }
            if (!candidate.equals(confirmation.getText())) {
                message.setText("The password entries do not match.");
                event.consume();
                return;
            }
            event.consume();
            saveButton.setDisable(true);
            Task<Void> task = new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    context.userDao.changePassword(user.getId(), candidate);
                    return null;
                }
            };
            task.setOnSucceeded(done -> {
                passwordChanged[0] = true;
                context.currentUser = new User(user.getId(), user.getUsername(), user.getRole(), false);
                dialog.setOnCloseRequest(null);
                dialog.close();
                openDashboard();
            });
            task.setOnFailed(failed -> {
                saveButton.setDisable(false);
                message.setText("Could not change the password: " + task.getException().getMessage());
            });
            new Thread(task, "password-change").start();
        });
        dialog.setOnHidden(event -> {
            if (!passwordChanged[0]) context.currentUser = null;
        });
        dialog.show();
    }

    private void openDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/resources/dashboard.fxml"));
            loader.setControllerFactory(type -> new DashboardController(context, stage));
            Parent root = loader.load();
            Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
            double sceneWidth = Math.min(1280, Math.max(1, screenBounds.getWidth() - 32));
            double sceneHeight = Math.min(820, Math.max(1, screenBounds.getHeight() - 64));
            Scene scene = new Scene(root, sceneWidth, sceneHeight);
            scene.getStylesheets().add(getClass().getResource("/resources/app.css").toExternalForm());
            stage.setScene(scene);
            stage.setMinWidth(Math.min(1060, sceneWidth));
            stage.setMinHeight(Math.min(720, sceneHeight));
            stage.centerOnScreen();
        } catch (Exception ex) {
            errorLabel.setText("Could not open the dashboard: " + ex.getMessage());
        }
    }
}

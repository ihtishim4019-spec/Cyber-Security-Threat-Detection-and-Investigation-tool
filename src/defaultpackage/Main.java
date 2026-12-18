package defaultpackage;

import gui.fx.LoginController;
import gui.AppContext;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/** JavaFX desktop application entry point. */
public class Main extends Application {
    private final AppContext context = new AppContext();

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/resources/login.fxml"));
        loader.setControllerFactory(type -> new LoginController(context, stage));
        Parent root = loader.load();
        Scene scene = new Scene(root, 1120, 700);
        scene.getStylesheets().add(getClass().getResource("/resources/app.css").toExternalForm());
        stage.setTitle("Cyber Security Operations Center");
        stage.setScene(scene);
        stage.setMinWidth(960);
        stage.setMinHeight(640);
        stage.centerOnScreen();
        stage.setOnCloseRequest(event -> {
            if (!context.hasUnsavedAlerts()) return;
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
            confirmation.initOwner(stage);
            confirmation.setTitle("Unsaved alerts");
            confirmation.setHeaderText("Some alerts have not been saved.");
            confirmation.setContentText("Close the application and discard those alerts?");
            ButtonType discard = new ButtonType("Close without saving");
            ButtonType keepWorking = new ButtonType("Keep working", ButtonType.CANCEL.getButtonData());
            confirmation.getButtonTypes().setAll(discard, keepWorking);
            if (!confirmation.showAndWait().filter(discard::equals).isPresent()) event.consume();
        });
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
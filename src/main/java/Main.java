import controller.MainController;
import database.DatabaseManager;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Objects;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        DatabaseManager.initializeDatabase();

        MainController controller =
                new MainController();

        Scene scene = new Scene(
                controller.createView(),
                1200,
                750
        );
        scene.getStylesheets().add(
                Objects.requireNonNull(getClass().getResource("/css/styles.css")).toExternalForm()
        );

        stage.setTitle("MyNotes - Personal Knowledge Base");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

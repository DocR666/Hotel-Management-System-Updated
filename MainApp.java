
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import service.HotelService;
import ui.MainView;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        HotelService service = new HotelService();
        MainView root = new MainView(service);

        Scene scene = new Scene(root, 700, 500);

        // Attach CSS
        scene.getStylesheets().add(
            getClass().getResource("/style.css").toExternalForm()
        );

        stage.setTitle("Hotel Management System");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
package cl.duoc.hogarsync.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {
    private static final String VISTA_PRINCIPAL = "/cl/duoc/hogarsync/view/main-view.fxml";

    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(App.class.getResource(VISTA_PRINCIPAL));
        stage.setTitle("HogarSync - Control de gastos del hogar");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        stage.setScene(new Scene(root));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

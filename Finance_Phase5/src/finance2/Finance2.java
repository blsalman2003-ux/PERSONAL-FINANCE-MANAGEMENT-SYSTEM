package finance2;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import service.JPAUtil;

public class Finance2 extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Initialize JPA at startup
        JPAUtil.getEntityManager().close();

        Parent root = FXMLLoader.load(getClass().getResource("/finance2/loginPage.fxml"));
        Scene scene = new Scene(root, 920, 660);
        primaryStage.setTitle("Personal Finance & Expense Tracker — Phase 5");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(550);
        primaryStage.show();
    }

    @Override
    public void stop() {
        JPAUtil.shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

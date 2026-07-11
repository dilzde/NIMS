package com.nims;

import com.nims.util.DatabaseManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Main - the entry point of the NIMS application.
 *
 * This class starts JavaFX, initialises the database, and loads
 * the login screen. That's all it does.
 */
public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        // Set up the SQLite database and tables on first launch
        DatabaseManager.getConnection();

        // Load the login screen
        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/com/nims/views/login.fxml")
        );
        Scene scene = new Scene(loader.load(), 500, 400);
        stage.setTitle("NIMS - " + com.nims.util.ConfigLoader.getBranchName(DatabaseManager.getConnection())
            + " (Branch " + com.nims.util.ConfigLoader.getBranchId() + ")");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    @Override
    public void stop() {
        // Clean up when the window is closed
        DatabaseManager.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
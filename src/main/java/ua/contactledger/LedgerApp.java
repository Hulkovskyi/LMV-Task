package ua.contactledger;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

public final class LedgerApp extends Application {
    public static void main(String[] args) { launch(args); }

    @Override public void start(Stage stage) throws IOException {
        var loader = new FXMLLoader(LedgerApp.class.getResource("/address-book.fxml"));
        stage.setScene(new Scene(loader.load(), 930, 535));
        stage.setTitle("Адресна книга");
        stage.setMinWidth(730);
        stage.setMinHeight(420);
        stage.show();
    }
}

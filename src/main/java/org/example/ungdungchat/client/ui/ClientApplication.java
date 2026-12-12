package org.example.ungdungchat.client.ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Điểm khởi chạy giao diện người dùng (Messenger Desktop Client).
 *
 * <p>Luồng khởi động:
 * Launcher.main() -> ClientApplication.start() -> Nạp login-view.fxml -> LoginController.</p>
 */
public class ClientApplication extends Application {

    public static final String LOGIN_VIEW = "/org/example/ungdungchat/ui/views/login-view.fxml";
    public static final String LOGOUT_VIEW = "/org/example/ungdungchat/ui/views/logout-view.fxml";
    public static final String CHAT_VIEW = "/org/example/ungdungchat/ui/views/chat-view.fxml";
    public static final String AUTH_CSS = "/org/example/ungdungchat/ui/styles/auth.css";

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(ClientApplication.class.getResource(LOGIN_VIEW));
        Scene scene = new Scene(fxmlLoader.load(), 1060, 680);

        var authCssUrl = ClientApplication.class.getResource(AUTH_CSS);
        if (authCssUrl != null) {
            scene.getStylesheets().add(authCssUrl.toExternalForm());
        }

        stage.setTitle("Messenger - Đăng nhập");
        stage.setScene(scene);
        stage.setMinWidth(860);
        stage.setMinHeight(600);
        stage.centerOnScreen();
        stage.show();
    }

    /** Khởi động JavaFX runtime */
    public static void main(String[] args) {
        launch();
    }
}

package org.example.ungdungchat.client.ui.theme;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.util.logging.Logger;

/**
 * Service hiển thị thông báo popup Toast thanh lịch trong ứng dụng chat.
 *
 * @author Senior JavaFX Developer
 */
public class NotificationService {
    private static final Logger LOGGER = Logger.getLogger(NotificationService.class.getName());

    private static final NotificationService INSTANCE = new NotificationService();

    public static NotificationService getInstance() {
        return INSTANCE;
    }

    private NotificationService() {}

    /**
     * Hiển thị một Toast thông báo nổi trên Pane chỉ định.
     *
     * @param container Pane chứa thông báo (thường là StackPane root của Scene)
     * @param message Nội dung thông điệp cần hiển thị
     * @param isError true nếu là lỗi cảnh báo, false nếu là thông báo thông thường
     */
    public void showToast(Pane container, String message, boolean isError) {
        if (container == null || message == null || message.isBlank()) return;

        Platform.runLater(() -> {
            HBox toast = new HBox(8);
            toast.setAlignment(Pos.CENTER);
            toast.setPadding(new Insets(10, 18, 10, 18));
            toast.setStyle("-fx-background-color: " + (isError ? "rgba(220, 53, 69, 0.92)" : "rgba(33, 37, 41, 0.92)") + ";"
                    + "-fx-background-radius: 20;"
                    + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 8, 0, 0, 3);");

            Label lbl = new Label(message);
            lbl.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: 500;");
            toast.getChildren().add(lbl);

            if (container instanceof StackPane) {
                StackPane.setAlignment(toast, Pos.TOP_CENTER);
                StackPane.setMargin(toast, new Insets(24, 0, 0, 0));
            }

            toast.setOpacity(0.0);
            container.getChildren().add(toast);

            FadeTransition fadeIn = new FadeTransition(Duration.millis(250), toast);
            fadeIn.setFromValue(0.0);
            fadeIn.setToValue(1.0);

            PauseTransition stay = new PauseTransition(Duration.millis(3200));

            FadeTransition fadeOut = new FadeTransition(Duration.millis(350), toast);
            fadeOut.setFromValue(1.0);
            fadeOut.setToValue(0.0);

            SequentialTransition seq = new SequentialTransition(fadeIn, stay, fadeOut);
            seq.setOnFinished(e -> container.getChildren().remove(toast));
            seq.play();
        });
    }
}

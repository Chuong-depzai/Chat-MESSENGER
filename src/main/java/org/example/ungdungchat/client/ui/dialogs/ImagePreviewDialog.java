package org.example.ungdungchat.client.ui.dialogs;

import org.example.ungdungchat.client.ui.widgets.Icons;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.awt.Desktop;
import java.io.File;

/**
 * Hộp thoại phóng to xem trước hình ảnh (Image Preview Lightbox).
 *
 * @author Senior JavaFX Developer
 */
public class ImagePreviewDialog {

    private ImagePreviewDialog() {}

    /**
     * Mở modal phóng to hình ảnh với nền tối mờ.
     *
     * @param imageFile File hình ảnh trên máy tính
     * @param fileName Tên hiển thị của hình ảnh
     */
    public static void show(File imageFile, String fileName) {
        if (imageFile == null || !imageFile.exists()) {
            return;
        }

        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setTitle("Xem ảnh: " + fileName);

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: rgba(0, 0, 0, 0.88); -fx-background-radius: 12px;");

        // Top bar
        HBox topBar = new HBox(12);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(14, 20, 14, 20));

        Label lblTitle = new Label(fileName != null ? fileName : "Xem trước hình ảnh");
        lblTitle.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnOpenDesktop = new Button("Mở ứng dụng gốc");
        btnOpenDesktop.getStyleClass().add("btn-secondary");
        btnOpenDesktop.setStyle("-fx-background-color: rgba(255, 255, 255, 0.15); -fx-text-fill: white; -fx-font-size: 12px;");
        btnOpenDesktop.setOnAction(e -> {
            try {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(imageFile);
                }
            } catch (Exception ignored) {}
        });

        Button btnClose = new Button();
        btnClose.getStyleClass().add("btn-icon-round");
        btnClose.setGraphic(Icons.createIcon(Icons.CLOSE));
        btnClose.setStyle("-fx-background-color: rgba(255, 255, 255, 0.15);");
        btnClose.setOnAction(e -> dialog.close());

        topBar.getChildren().addAll(lblTitle, spacer, btnOpenDesktop, btnClose);
        root.setTop(topBar);

        // Center: ImageView
        Image img = new Image(imageFile.toURI().toString(), 900, 650, true, true);
        ImageView imageView = new ImageView(img);
        imageView.setPreserveRatio(true);

        StackPane centerPane = new StackPane(imageView);
        centerPane.setPadding(new Insets(10, 20, 20, 20));
        root.setCenter(centerPane);

        Scene scene = new Scene(root, Math.max(500, img.getWidth() + 40), Math.max(400, img.getHeight() + 80));
        scene.setFill(javafx.scene.paint.Color.TRANSPARENT);

        // Close on ESC
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE) {
                dialog.close();
            }
        });

        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
    }
}

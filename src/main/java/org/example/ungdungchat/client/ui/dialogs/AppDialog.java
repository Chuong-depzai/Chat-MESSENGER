package org.example.ungdungchat.client.ui.dialogs;

import org.example.ungdungchat.client.ui.theme.ThemeManager;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.Optional;

/**
 * Hộp thoại Custom hiện đại (AppDialog) thay thế hoàn toàn Alert/TextInputDialog mặc định.
 *
 * <p>Được bo góc 12px, có đổ bóng nhẹ, màu sắc tự động đồng bộ theo ThemeManager sáng/tối.</p>
 *
 * @author Senior JavaFX Developer
 */
public class AppDialog {

    private AppDialog() {}

    /** Hiển thị hộp thoại thông báo thông thường */
    public static void showInfo(String title, String message) {
        showCustomAlert(title, message, false);
    }

    /** Hiển thị hộp thoại cảnh báo lỗi */
    public static void showError(String title, String message) {
        showCustomAlert(title, message, true);
    }

    private static void showCustomAlert(String title, String message, boolean isError) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle(title);

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) {
            root.getStyleClass().add("dark-mode");
        }

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: "
                + (isError ? "-color-danger" : "-color-text") + ";");

        Label msgLabel = new Label(message);
        msgLabel.setWrapText(true);
        msgLabel.setMaxWidth(380);
        msgLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: -color-text;");

        HBox buttonBar = new HBox(12);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);

        Button btnOk = new Button("Đồng ý");
        btnOk.getStyleClass().addAll("btn-primary");
        btnOk.setOnAction(e -> dialog.close());
        buttonBar.getChildren().add(btnOk);

        root.getChildren().addAll(titleLabel, msgLabel, buttonBar);

        Scene scene = new Scene(root, 420, Region.USE_COMPUTED_SIZE);
        ThemeManager.applyTheme(scene);

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();
    }

    /** Hiển thị hộp thoại xác nhận Có / Không */
    public static boolean showConfirm(String title, String message) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle(title);

        final boolean[] result = {false};

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) {
            root.getStyleClass().add("dark-mode");
        }

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -color-text;");

        Label msgLabel = new Label(message);
        msgLabel.setWrapText(true);
        msgLabel.setMaxWidth(380);
        msgLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: -color-text;");

        HBox buttonBar = new HBox(12);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancel = new Button("Huỷ");
        btnCancel.getStyleClass().add("btn-secondary");
        btnCancel.setOnAction(e -> {
            result[0] = false;
            dialog.close();
        });

        Button btnConfirm = new Button("Xác nhận");
        btnConfirm.getStyleClass().add("btn-primary");
        btnConfirm.setOnAction(e -> {
            result[0] = true;
            dialog.close();
        });

        buttonBar.getChildren().addAll(btnCancel, btnConfirm);
        root.getChildren().addAll(titleLabel, msgLabel, buttonBar);

        Scene scene = new Scene(root, 420, Region.USE_COMPUTED_SIZE);
        ThemeManager.applyTheme(scene);

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();

        return result[0];
    }

    /** Hiển thị hộp thoại nhập dữ liệu văn bản (thay TextInputDialog) */
    public static Optional<String> showTextInput(String title, String promptText, String defaultValue) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle(title);

        final String[] result = {null};

        VBox root = new VBox(14);
        root.setPadding(new Insets(22));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) {
            root.getStyleClass().add("dark-mode");
        }

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: -color-text;");

        TextField inputField = new TextField(defaultValue != null ? defaultValue : "");
        inputField.setPromptText(promptText);
        inputField.getStyleClass().add("txt-dialog-input");

        HBox buttonBar = new HBox(10);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancel = new Button("Huỷ");
        btnCancel.getStyleClass().add("btn-secondary");
        btnCancel.setOnAction(e -> dialog.close());

        Button btnOk = new Button("Đồng ý");
        btnOk.getStyleClass().add("btn-primary");
        btnOk.setOnAction(e -> {
            result[0] = inputField.getText().trim();
            dialog.close();
        });

        inputField.setOnAction(e -> btnOk.fire());

        buttonBar.getChildren().addAll(btnCancel, btnOk);
        root.getChildren().addAll(titleLabel, inputField, buttonBar);

        Scene scene = new Scene(root, 380, Region.USE_COMPUTED_SIZE);
        ThemeManager.applyTheme(scene);

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();

        return Optional.ofNullable(result[0]);
    }

    public interface ForgotPasswordCallback {
        void onSubmit(String username, String email, String newPassword);
    }

    /**
     * Hộp thoại Đặt lại mật khẩu (Forgot Password).
     */
    public static void showForgotPasswordDialog(ForgotPasswordCallback callback) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle("Quên mật khẩu");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) {
            root.getStyleClass().add("dark-mode");
        }

        Label titleLabel = new Label("Đặt lại mật khẩu");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -color-text;");

        Label descLabel = new Label("Nhập tên đăng nhập, email đã đăng ký và mật khẩu mới của bạn:");
        descLabel.setWrapText(true);
        descLabel.setMaxWidth(380);
        descLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-text-secondary;");

        TextField txtUsername = new TextField();
        txtUsername.setPromptText("Tên đăng nhập (username)");
        txtUsername.getStyleClass().add("txt-dialog-input");

        TextField txtEmail = new TextField();
        txtEmail.setPromptText("Địa chỉ email đã đăng ký");
        txtEmail.getStyleClass().add("txt-dialog-input");

        PasswordField txtNewPass = new PasswordField();
        txtNewPass.setPromptText("Mật khẩu mới (tối thiểu 6 ký tự)");
        txtNewPass.getStyleClass().add("txt-dialog-input");

        PasswordField txtConfirm = new PasswordField();
        txtConfirm.setPromptText("Xác nhận mật khẩu mới");
        txtConfirm.getStyleClass().add("txt-dialog-input");

        Label lblError = new Label();
        lblError.setWrapText(true);
        lblError.setStyle("-fx-text-fill: -color-danger; -fx-font-size: 12px;");
        lblError.setVisible(false);
        lblError.setManaged(false);

        HBox buttonBar = new HBox(10);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancel = new Button("Huỷ");
        btnCancel.getStyleClass().add("btn-secondary");
        btnCancel.setOnAction(e -> dialog.close());

        Button btnSubmit = new Button("Đặt lại mật khẩu");
        btnSubmit.getStyleClass().add("btn-primary");
        btnSubmit.setOnAction(e -> {
            String u = txtUsername.getText().trim();
            String em = txtEmail.getText().trim();
            String p = txtNewPass.getText();
            String cp = txtConfirm.getText();

            if (u.isEmpty() || em.isEmpty() || p.isEmpty() || cp.isEmpty()) {
                lblError.setText("Vui lòng điền đầy đủ các thông tin.");
                lblError.setVisible(true);
                lblError.setManaged(true);
                return;
            }
            if (!em.contains("@") || !em.contains(".")) {
                lblError.setText("Định dạng email không hợp lệ.");
                lblError.setVisible(true);
                lblError.setManaged(true);
                return;
            }
            if (p.length() < 6) {
                lblError.setText("Mật khẩu mới phải từ 6 ký tự trở lên.");
                lblError.setVisible(true);
                lblError.setManaged(true);
                return;
            }
            if (!p.equals(cp)) {
                lblError.setText("Mật khẩu xác nhận không trùng khớp.");
                lblError.setVisible(true);
                lblError.setManaged(true);
                return;
            }

            dialog.close();
            if (callback != null) {
                callback.onSubmit(u, em, p);
            }
        });

        buttonBar.getChildren().addAll(btnCancel, btnSubmit);
        root.getChildren().addAll(titleLabel, descLabel, txtUsername, txtEmail, txtNewPass, txtConfirm, lblError, buttonBar);

        Scene scene = new Scene(root, 400, Region.USE_COMPUTED_SIZE);
        ThemeManager.applyTheme(scene);

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();
    }
}

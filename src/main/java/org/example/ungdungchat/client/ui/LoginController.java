package org.example.ungdungchat.client.ui;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.client.ui.ClientApplication;
import org.example.ungdungchat.client.ui.widgets.AsciiLiquidCanvas;
import org.example.ungdungchat.client.ui.dialogs.AppDialog;
import org.example.ungdungchat.client.ui.theme.ThemeManager;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.Preferences;

/**
 * Controller điều khiển màn hình Đăng nhập và Đăng ký tài khoản.
 *
 * <p>Luồng hoạt động từ Giao diện (Frontend) xuống Mạng Socket (Backend):
 * <ol>
 *   <li>Người dùng nhập tài khoản/mật khẩu (và có thể chỉnh Host/Port trong mục Cấu hình máy chủ Socket).</li>
 *   <li>{@link #ensureConnected()} tạo {@link ChatClient} kết nối Socket TCP tới Server (mặc định localhost:8888).</li>
 *   <li>{@link #onLogin()} gọi {@code client.login(...)} gửi gói tin {@code AUTH_LOGIN} lên {@code TCPServer}.</li>
 *   <li>Khi Server phản hồi {@code User} hợp lệ, Controller nạp {@code chat-view.fxml} và chuyển vào phòng chat.</li>
 * </ol></p>
 */
public class LoginController {
    private static final Logger LOGGER = Logger.getLogger(LoginController.class.getName());
    private static final String PREF_REMEMBER_IDENTIFIER = "remember_identifier";

    private static final String SVG_EYE =
            "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5z"
          + "M12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z"
          + "m0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z";
    private static final String SVG_EYE_OFF =
            "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.44-4.75"
          + "-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7z"
          + "M2 4.27l2.28 2.28.46.46C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84"
          + "l.42.42L19.73 22 21 20.73 3.27 3 2 4.27z"
          + "M7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55"
          + "c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2z"
          + "m4.31-.78l3.15 3.15.02-.16c0-1.66-1.34-3-3-3l-.17.01z";

    // Thành phần nền & thấu kính AsciiLiquid
    @FXML private StackPane rootPane;
    @FXML private AsciiLiquidCanvas liquidCanvas;
    @FXML private StackPane centerLayer;
    @FXML private HBox splitCard;
    @FXML private StackPane lensContainer;
    @FXML private VBox formPanel;

    // Tiêu đề & điều hướng form
    @FXML private Button btnBackToLogin;
    @FXML private Label lblEyebrow;
    @FXML private VBox formLogin;
    @FXML private VBox formRegister;

    // Nhóm đăng nhập
    @FXML private TextField txtLoginIdentifier;
    @FXML private PasswordField txtLoginPassword;
    @FXML private TextField txtLoginPasswordPlain;
    @FXML private Button btnTogglePassword;
    @FXML private SVGPath svgEyeIcon;
    @FXML private CheckBox chkRememberMe;
    @FXML private Button linkForgotPassword;
    @FXML private Button btnLogin;

    // Nhóm đăng ký
    @FXML private TextField txtRegUsername;
    @FXML private TextField txtRegDisplayName;
    @FXML private TextField txtRegEmail;
    @FXML private PasswordField txtRegPassword;
    @FXML private PasswordField txtRegConfirmPassword;
    @FXML private Button btnRegister;

    // Nhóm cấu hình máy chủ Socket (Host & Port)
    @FXML private HBox boxServerConfig;
    @FXML private Label lblServerSummary;
    @FXML private Label lblServerChevron;
    @FXML private TextField txtHost;
    @FXML private TextField txtPort;

    // Thanh tải ảnh nền & thông báo
    @FXML private Button btnUploadImage;
    @FXML private Button btnClearImage;
    @FXML private Label lblStatus;

    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);
    private ChatClient client;
    private boolean isRegisterMode = false;
    private boolean passwordVisible = false;
    private boolean serverConfigOpen = false;

    @FXML
    public void initialize() {
        setupLiquidBackdropAndClipping();
        setupPasswordSync();
        setupServerConfigBadge();
        setupImageDragAndDrop();

        // Nạp lại tên tài khoản đã ghi nhớ trước đó (nếu có)
        String savedId = prefs.get(PREF_REMEMBER_IDENTIFIER, "");
        if (!savedId.isBlank() && txtLoginIdentifier != null) {
            txtLoginIdentifier.setText(savedId);
            if (chkRememberMe != null) chkRememberMe.setSelected(true);
        }

        // Mặc định hiển thị form Đăng nhập
        switchAuthMode(false);
    }

    /** Gắn canvas nền nước, thấu kính Braille bên trái và bo tròn góc 24px cho toàn bộ thẻ */
    private void setupLiquidBackdropAndClipping() {
        if (liquidCanvas != null && lensContainer != null) {
            liquidCanvas.attachLensCanvas(lensContainer);
            liquidCanvas.attachPointerInteraction(rootPane);
        }
        if (splitCard != null) {
            Rectangle clip = new Rectangle();
            clip.setArcWidth(48);
            clip.setArcHeight(48);
            clip.widthProperty().bind(splitCard.widthProperty());
            clip.heightProperty().bind(splitCard.heightProperty());
            splitCard.setClip(clip);
        }
    }

    /** Đồng bộ nội dung giữa ô mật khẩu ẩn (PasswordField) và ô mật khẩu hiện (TextField) */
    private void setupPasswordSync() {
        if (txtLoginPassword == null || txtLoginPasswordPlain == null) return;
        txtLoginPassword.textProperty().addListener((obs, oldV, newV) -> {
            if (!passwordVisible && !newV.equals(txtLoginPasswordPlain.getText())) {
                txtLoginPasswordPlain.setText(newV);
            }
        });
        txtLoginPasswordPlain.textProperty().addListener((obs, oldV, newV) -> {
            if (passwordVisible && !newV.equals(txtLoginPassword.getText())) {
                txtLoginPassword.setText(newV);
            }
        });
    }

    /** Tự động cập nhật nhãn tóm tắt host:port khi người dùng sửa cấu hình máy chủ */
    private void setupServerConfigBadge() {
        Runnable updateSummary = () -> {
            if (lblServerSummary == null) return;
            String h = txtHost != null && !txtHost.getText().trim().isEmpty()
                    ? txtHost.getText().trim() : "localhost";
            String p = txtPort != null && !txtPort.getText().trim().isEmpty()
                    ? txtPort.getText().trim() : "8888";
            lblServerSummary.setText(h + ":" + p);
        };
        if (txtHost != null) txtHost.textProperty().addListener((obs, o, n) -> updateSummary.run());
        if (txtPort != null) txtPort.textProperty().addListener((obs, o, n) -> updateSummary.run());
        updateSummary.run();
    }

    /** Hỗ trợ kéo thả file ảnh vào cửa sổ để thay đổi ảnh nền mặt nước */
    private void setupImageDragAndDrop() {
        if (rootPane == null) return;
        rootPane.setOnDragOver(event -> {
            Dragboard db = event.getDragboard();
            if (db.hasFiles() && isSupportedImage(db.getFiles().get(0))) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });
        rootPane.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles() && isSupportedImage(db.getFiles().get(0))) {
                applyBackgroundImageFile(db.getFiles().get(0));
                success = true;
            }
            event.setDropCompleted(success);
            event.consume();
        });
    }

    private boolean isSupportedImage(File file) {
        if (file == null || !file.isFile()) return false;
        String name = file.getName().toLowerCase();
        return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")
                || name.endsWith(".gif") || name.endsWith(".bmp");
    }

    /** Chuyển sang form Đăng nhập */
    @FXML
    protected void onSwitchToLogin() {
        switchAuthMode(false);
    }

    /** Chuyển sang form Đăng ký */
    @FXML
    protected void onSwitchToRegister() {
        switchAuthMode(true);
    }

    private void switchAuthMode(boolean toRegister) {
        isRegisterMode = toRegister;

        if (formLogin != null) {
            formLogin.setVisible(!toRegister);
            formLogin.setManaged(!toRegister);
        }
        if (formRegister != null) {
            formRegister.setVisible(toRegister);
            formRegister.setManaged(toRegister);
        }
        if (btnBackToLogin != null) {
            btnBackToLogin.setVisible(toRegister);
            btnBackToLogin.setManaged(toRegister);
        }
        if (lblEyebrow != null) {
            lblEyebrow.setText(toRegister ? "Đăng ký vào" : "Đăng nhập vào");
        }
        if (btnLogin != null) btnLogin.setDefaultButton(!toRegister);
        if (btnRegister != null) btnRegister.setDefaultButton(toRegister);

        clearStatus();
    }

    /** Bật/tắt khung cấu hình địa chỉ IP và Port của máy chủ Socket TCP */
    @FXML
    protected void onToggleServerConfig() {
        serverConfigOpen = !serverConfigOpen;
        if (boxServerConfig != null) {
            boxServerConfig.setVisible(serverConfigOpen);
            boxServerConfig.setManaged(serverConfigOpen);
        }
        if (lblServerChevron != null) {
            lblServerChevron.setText(serverConfigOpen ? "▾" : "▸");
        }
    }

    /** Hiện hoặc ẩn mật khẩu khi bấm biểu tượng con mắt */
    @FXML
    protected void onTogglePasswordVisibility() {
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            txtLoginPasswordPlain.setText(txtLoginPassword.getText());
            txtLoginPassword.setVisible(false);
            txtLoginPassword.setManaged(false);
            txtLoginPasswordPlain.setVisible(true);
            txtLoginPasswordPlain.setManaged(true);
            txtLoginPasswordPlain.requestFocus();
            txtLoginPasswordPlain.positionCaret(txtLoginPasswordPlain.getText().length());
            if (svgEyeIcon != null) svgEyeIcon.setContent(SVG_EYE_OFF);
        } else {
            txtLoginPassword.setText(txtLoginPasswordPlain.getText());
            txtLoginPasswordPlain.setVisible(false);
            txtLoginPasswordPlain.setManaged(false);
            txtLoginPassword.setVisible(true);
            txtLoginPassword.setManaged(true);
            txtLoginPassword.requestFocus();
            txtLoginPassword.positionCaret(txtLoginPassword.getText().length());
            if (svgEyeIcon != null) svgEyeIcon.setContent(SVG_EYE);
        }
    }

    /** Mở hộp thoại Đặt lại mật khẩu */
    @FXML
    protected void onForgotPassword() {
        AppDialog.showForgotPasswordDialog((user, email, newPass) -> {
            showInfo("Đang xử lý đặt lại mật khẩu...");

            new Thread(() -> {
                if (!ensureConnected()) return;
                client.resetPassword(user, email, newPass)
                        .thenAccept(packet -> Platform.runLater(() -> {
                            if (packet.isOk()) {
                                showSuccess(packet.getMessage() != null
                                        ? packet.getMessage() : "Đặt lại mật khẩu thành công!");
                                txtLoginIdentifier.setText(user);
                                txtLoginPassword.setText(newPass);
                                txtLoginPasswordPlain.setText(newPass);
                                switchAuthMode(false);
                            } else {
                                showError(packet.getMessage());
                            }
                        }))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> showError("Lỗi đặt lại mật khẩu: " + ex.getMessage()));
                            return null;
                        });
            }, "reset-password-worker").start();
        });
    }

    /** Cho phép người dùng chọn ảnh từ máy làm nền cho mặt nước & thấu kính Braille */
    @FXML
    protected void onChooseBackgroundImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn ảnh nền");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Hình ảnh (*.png, *.jpg, *.jpeg, *.gif)",
                        "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp")
        );
        Stage stage = rootPane != null && rootPane.getScene() != null
                ? (Stage) rootPane.getScene().getWindow() : null;
        File file = chooser.showOpenDialog(stage);
        if (file != null) {
            applyBackgroundImageFile(file);
        }
    }

    /** Gỡ ảnh tùy chỉnh để quay lại nền hồ nước mặc định */
    @FXML
    protected void onClearBackgroundImage() {
        if (liquidCanvas != null) {
            liquidCanvas.clearCustomImage();
        }
        if (btnUploadImage != null) {
            btnUploadImage.setText("↑ Tải ảnh nền");
        }
        if (btnClearImage != null) {
            btnClearImage.setVisible(false);
            btnClearImage.setManaged(false);
        }
    }

    private void applyBackgroundImageFile(File file) {
        if (liquidCanvas == null) return;
        boolean loaded = liquidCanvas.setCustomImage(file);
        if (loaded) {
            String shortName = file.getName().length() > 20
                    ? file.getName().substring(0, 17) + "..."
                    : file.getName();
            if (btnUploadImage != null) btnUploadImage.setText(shortName);
            if (btnClearImage != null) {
                btnClearImage.setVisible(true);
                btnClearImage.setManaged(true);
            }
        } else {
            showError("Không thể đọc tệp hình ảnh này.");
        }
    }

    /**
     * Đảm bảo Client đã mở kết nối Socket TCP tới Server theo Host & Port cấu hình.
     * Logic giữ nguyên: mặc định localhost:8888, kiểm tra cổng hợp lệ trước khi kết nối.
     */
    private boolean ensureConnected() {
        if (client != null && client.isConnected()) {
            return true;
        }

        String host = txtHost != null ? txtHost.getText().trim() : "localhost";
        if (host.isEmpty()) host = "localhost";

        int port = 8888;
        if (txtPort != null && !txtPort.getText().trim().isEmpty()) {
            try {
                port = Integer.parseInt(txtPort.getText().trim());
            } catch (NumberFormatException e) {
                Platform.runLater(() -> showError("Cổng kết nối (Port) không hợp lệ."));
                return false;
            }
        }

        try {
            client = new ChatClient(host, port);
            client.connect();
            return true;
        } catch (IOException e) {
            Platform.runLater(() -> showError("Không thể kết nối đến máy chủ: " + e.getMessage()));
            return false;
        }
    }

    /** Xử lý Đăng nhập: Kiểm tra nhập liệu -> Kết nối TCP -> Gửi gói AUTH_LOGIN */
    @FXML
    protected void onLogin() {
        String identifier = txtLoginIdentifier.getText().trim();
        String password = passwordVisible ? txtLoginPasswordPlain.getText() : txtLoginPassword.getText();

        if (identifier.isEmpty() || password.isEmpty()) {
            showError("Vui lòng nhập tài khoản và mật khẩu.");
            return;
        }

        if (liquidCanvas != null) liquidCanvas.triggerLensRipple(1.4);
        btnLogin.setDisable(true);
        btnLogin.setText("Đang đăng nhập...");
        showInfo("Đang kết nối tới máy chủ...");

        new Thread(() -> {
            if (!ensureConnected()) {
                Platform.runLater(this::resetLoginButton);
                return;
            }

            client.login(identifier, password)
                    .thenAccept(user -> Platform.runLater(() -> {
                        if (chkRememberMe != null && chkRememberMe.isSelected()) {
                            prefs.put(PREF_REMEMBER_IDENTIFIER, identifier);
                        } else {
                            prefs.remove(PREF_REMEMBER_IDENTIFIER);
                        }
                        openMainMessenger(user);
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            resetLoginButton();
                            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                            showError("Đăng nhập thất bại: " + cause.getMessage());
                        });
                        return null;
                    });
        }, "login-worker-thread").start();
    }

    private void resetLoginButton() {
        btnLogin.setDisable(false);
        btnLogin.setText("Đăng nhập");
    }

    /** Xử lý Đăng ký tài khoản mới qua gói AUTH_REGISTER */
    @FXML
    protected void onRegister() {
        String username = txtRegUsername.getText().trim();
        String displayName = txtRegDisplayName.getText().trim();
        String email = txtRegEmail.getText().trim();
        String password = txtRegPassword.getText();
        String confirmPassword = txtRegConfirmPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Vui lòng điền đầy đủ tên đăng nhập và mật khẩu.");
            return;
        }
        if (username.length() < 3) {
            showError("Tên đăng nhập phải từ 3 ký tự trở lên.");
            return;
        }
        if (email.isEmpty()) {
            showError("Địa chỉ email là bắt buộc để đăng ký.");
            return;
        }
        if (!email.contains("@") || !email.contains(".")) {
            showError("Địa chỉ email không đúng định dạng (ví dụ: ten@domain.com).");
            return;
        }
        if (password.length() < 6) {
            showError("Mật khẩu phải từ 6 ký tự trở lên.");
            return;
        }
        if (!password.equals(confirmPassword)) {
            showError("Mật khẩu xác nhận không trùng khớp.");
            return;
        }

        if (liquidCanvas != null) liquidCanvas.triggerLensRipple(1.4);
        btnRegister.setDisable(true);
        btnRegister.setText("Đang tạo tài khoản...");
        showInfo("Đang gửi yêu cầu tạo tài khoản...");

        new Thread(() -> {
            if (!ensureConnected()) {
                Platform.runLater(this::resetRegisterButton);
                return;
            }

            client.register(username, email, password, displayName)
                    .thenAccept(packet -> Platform.runLater(() -> {
                        resetRegisterButton();
                        if (packet.isOk()) {
                            txtLoginIdentifier.setText(username);
                            txtLoginPassword.setText(password);
                            txtLoginPasswordPlain.setText(password);
                            switchAuthMode(false);
                            showSuccess("Tạo tài khoản thành công! Hãy đăng nhập ngay.");
                        } else {
                            showError(packet.getMessage());
                        }
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            resetRegisterButton();
                            showError("Đăng ký thất bại: " + ex.getMessage());
                        });
                        return null;
                    });
        }, "register-worker-thread").start();
    }

    private void resetRegisterButton() {
        btnRegister.setDisable(false);
        btnRegister.setText("Tạo tài khoản");
    }

    /** Chuyển từ màn hình Đăng nhập vào giao diện Chat chính */
    private void openMainMessenger(User user) {
        try {
            if (liquidCanvas != null) {
                liquidCanvas.stop();
            }
            FXMLLoader loader = new FXMLLoader(getClass().getResource(ClientApplication.CHAT_VIEW));
            Scene scene = new Scene(loader.load());
            ThemeManager.applyTheme(scene);

            ChatController controller = loader.getController();
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            controller.init(client, stage);

            stage.setScene(scene);
            stage.setTitle("Messenger - " + user.getDisplayName());
            stage.setMinWidth(960);
            stage.setMinHeight(640);
            stage.centerOnScreen();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Lỗi nạp giao diện chat chính: {0}", e.getMessage());
            showError("Lỗi nạp giao diện chính: " + e.getMessage());
            resetLoginButton();
        }
    }

    private void clearStatus() {
        if (lblStatus == null) return;
        lblStatus.setText("");
        lblStatus.setVisible(false);
        lblStatus.setManaged(false);
        lblStatus.getStyleClass().removeAll("liquid-status-info", "liquid-status-error", "liquid-status-success");
    }

    private void showInfo(String msg) {
        setStatus(msg, "liquid-status-info");
    }

    private void showError(String msg) {
        setStatus(msg, "liquid-status-error");
    }

    private void showSuccess(String msg) {
        setStatus(msg, "liquid-status-success");
    }

    private void setStatus(String msg, String styleClass) {
        if (lblStatus == null) return;
        lblStatus.getStyleClass().removeAll("liquid-status-info", "liquid-status-error", "liquid-status-success");
        lblStatus.getStyleClass().add(styleClass);
        lblStatus.setText(msg);
        lblStatus.setVisible(true);
        lblStatus.setManaged(true);
    }
}

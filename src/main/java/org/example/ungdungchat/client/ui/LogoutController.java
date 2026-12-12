package org.example.ungdungchat.client.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.example.ungdungchat.client.ui.widgets.AsciiLiquidCanvas;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller điều khiển màn hình Đăng xuất (Logout).
 *
 * <p>Luồng hoạt động:
 * <ol>
 *   <li>Khi người dùng bấm "Đăng xuất" ở {@link ChatController}, kết nối Socket hiện tại được đóng an toàn.</li>
 *   <li>Màn hình này hiển thị xác nhận đã đăng xuất trên nền đại dương tối AsciiLiquid.</li>
 *   <li>Bấm "← Quay lại đăng nhập" (hoặc Enter) sẽ nạp lại {@code login-view.fxml}.</li>
 * </ol></p>
 */
public class LogoutController {
    private static final Logger LOGGER = Logger.getLogger(LogoutController.class.getName());

    @FXML private StackPane rootPane;
    @FXML private AsciiLiquidCanvas liquidCanvas;
    @FXML private Label lblLogoutDetail;
    @FXML private Button btnBackToLogin;

    private Stage stage;

    @FXML
    public void initialize() {
        if (liquidCanvas != null) {
            liquidCanvas.setDarkOceanOnly(true);
            if (rootPane != null) {
                liquidCanvas.attachPointerInteraction(rootPane);
            }
        }
    }

    /** Khởi tạo thông tin màn hình Đăng xuất với Stage và tên tài khoản vừa đăng xuất */
    public void init(Stage stage, String displayName) {
        this.stage = stage;
        if (lblLogoutDetail != null && displayName != null && !displayName.isBlank()) {
            lblLogoutDetail.setText("Tài khoản " + displayName + " đã ngắt kết nối an toàn khỏi máy chủ.");
        }
    }

    /** Quay trở lại màn hình Đăng nhập */
    @FXML
    protected void onBackToLogin() {
        if (liquidCanvas != null) {
            liquidCanvas.stop();
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(ClientApplication.LOGIN_VIEW));
            Scene scene = new Scene(loader.load(), 1060, 680);
            var authCssUrl = getClass().getResource(ClientApplication.AUTH_CSS);
            if (authCssUrl != null) {
                scene.getStylesheets().add(authCssUrl.toExternalForm());
            }

            Stage targetStage = stage != null ? stage : (Stage) btnBackToLogin.getScene().getWindow();
            targetStage.setScene(scene);
            targetStage.setTitle("Messenger - Đăng nhập");
            targetStage.setMinWidth(860);
            targetStage.setMinHeight(600);
            targetStage.centerOnScreen();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Lỗi quay lại màn hình đăng nhập: {0}", e.getMessage());
        }
    }
}

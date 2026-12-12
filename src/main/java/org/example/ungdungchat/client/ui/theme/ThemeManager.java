package org.example.ungdungchat.client.ui.theme;

import javafx.scene.Scene;

import java.util.prefs.Preferences;

/**
 * Quản lý chủ đề giao diện Sáng / Tối cho màn hình Chat chính và các hộp thoại.
 */
public final class ThemeManager {
    private static final String BASE_CSS = "/org/example/ungdungchat/ui/styles/base.css";
    private static final String PREF_DARK_MODE = "messenger_dark_mode";
    private static final Preferences PREFS = Preferences.userNodeForPackage(ThemeManager.class);

    private static boolean darkMode = PREFS.getBoolean(PREF_DARK_MODE, false);

    private ThemeManager() {}

    /** Kiểm tra xem chế độ tối có đang bật hay không */
    public static boolean isDarkMode() {
        return darkMode;
    }

    /** Thiết lập chế độ sáng/tối và lưu vào Preferences */
    public static void setDarkMode(boolean isDark, Scene scene) {
        darkMode = isDark;
        PREFS.putBoolean(PREF_DARK_MODE, isDark);
        if (scene != null) {
            applyTheme(scene);
        }
    }

    /** Đổi qua lại giữa chế độ sáng và tối */
    public static boolean toggleTheme(Scene scene) {
        setDarkMode(!darkMode, scene);
        return darkMode;
    }

    /** Áp dụng file CSS base.css và styleClass dark-mode (nếu đang bật) vào Scene */
    public static void applyTheme(Scene scene) {
        if (scene == null || scene.getRoot() == null) return;

        var cssUrl = ThemeManager.class.getResource(BASE_CSS);
        if (cssUrl != null) {
            String cssBase = cssUrl.toExternalForm();
            if (!scene.getStylesheets().contains(cssBase)) {
                scene.getStylesheets().add(cssBase);
            }
        }

        if (darkMode) {
            if (!scene.getRoot().getStyleClass().contains("dark-mode")) {
                scene.getRoot().getStyleClass().add("dark-mode");
            }
        } else {
            scene.getRoot().getStyleClass().remove("dark-mode");
        }
    }
}

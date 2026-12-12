package org.example.ungdungchat.client.ui;

/**
 * Lớp Launcher độc lập giúp chạy JavaFX không bị lỗi thiếu JavaFX runtime
 * khi đóng gói fat JAR hoặc chạy từ classpath/IDE.
 *
 * @author Senior JavaFX Developer
 */
public class Launcher {

    /** Điểm khởi chạy của chương trình Messenger Desktop */
    public static void main(String[] args) {
        ClientApplication.main(args);
    }
}

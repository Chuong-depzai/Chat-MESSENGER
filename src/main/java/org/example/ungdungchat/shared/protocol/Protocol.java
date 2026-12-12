package org.example.ungdungchat.shared.protocol;

/**
 * Giao thức chuẩn dùng chung giữa Messenger Client và Messenger Server qua TCP.
 * 
 * <p>Định nghĩa các cổng mặc định, hằng số frame, loại dữ liệu, và các tiện ích định dạng.</p>
 * 
 * @author Senior JavaFX Developer
 */
public final class Protocol {

    /** Cổng TCP mặc định của hệ thống Messenger */
    public static final int PORT = 8888;

    /** Host mặc định khi kết nối cục bộ */
    public static final String DEFAULT_HOST = "localhost";

    /** Giới hạn kích thước file truyền qua socket: 50 MB */
    public static final int MAX_FILE_SIZE = 50 * 1024 * 1024;

    /** Kích thước mỗi khối dữ liệu file chunk (64 KB) */
    public static final int CHUNK_SIZE = 64 * 1024;

    /** Thời gian chu kỳ gửi heartbeat ping (giây) */
    public static final int HEARTBEAT_INTERVAL_SECONDS = 15;

    // Các hằng số tương thích ngược
    public static final String JOIN  = "JOIN";
    public static final String MSG   = "MSG";
    public static final String FILE  = "FILE";
    public static final String USERS = "USERS";
    public static final String SYS   = "SYS";

    // Loại tin nhắn chuẩn
    public static final String MSG_TYPE_TEXT   = "TEXT";
    public static final String MSG_TYPE_FILE   = "FILE";
    public static final String MSG_TYPE_IMAGE  = "IMAGE";
    public static final String MSG_TYPE_VOICE  = "VOICE";
    public static final String MSG_TYPE_SYSTEM = "SYSTEM";

    private Protocol() {
        // Ngăn chặn khởi tạo lớp tiện ích
    }

    /**
     * Đổi số byte sang chuỗi hiển thị dễ đọc (B, KB, MB).
     *
     * @param bytes dung lượng tính theo byte
     * @return chuỗi biểu diễn dung lượng (ví dụ: "1.2 MB", "340 KB")
     */
    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}

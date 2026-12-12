package org.example.ungdungchat.server.security;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Tiện ích băm và xác thực mật khẩu an toàn sử dụng thuật toán BCrypt.
 *
 * @author Senior JavaFX Developer
 */
public class PasswordUtils {

    /** Băm mật khẩu thuần với muối ngẫu nhiên (work factor 12) */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(12));
    }

    /** Kiểm tra mật khẩu thuần với chuỗi băm */
    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null || hashedPassword.isEmpty()) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (Exception e) {
            return false;
        }
    }

    /** Phương thức tương đương với checkPassword */
    public static boolean verifyPassword(String plainPassword, String hashedPassword) {
        return checkPassword(plainPassword, hashedPassword);
    }
}

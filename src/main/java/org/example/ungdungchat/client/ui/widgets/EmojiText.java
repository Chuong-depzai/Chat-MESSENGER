package org.example.ungdungchat.client.ui.widgets;

import javafx.scene.Node;
import javafx.scene.control.Label;

/**
 * Tiện ích hiển thị nội dung tin nhắn và emoji chuẩn Messenger.
 *
 * <p>Tự động nhận diện tin nhắn chỉ gồm 1-3 emoji để phóng to kích thước (38px)
 * và thiết lập màu chữ (-fx-text-fill: -color-text) đảm bảo hiển thị rõ nét:
 * màu đen khi ở theme sáng và màu trắng khi ở theme tối.</p>
 *
 * @author Senior JavaFX Developer
 */
public final class EmojiText {

    private EmojiText() {}

    /**
     * Làm sạch chuỗi emoji khỏi các ký tự Variation Selector (như \uFE0F)
     * gây lỗi hiển thị ô vuông ▯ trên Windows JavaFX.
     */
    public static String cleanEmoji(String s) {
        if (s == null) return "";
        return s.replace("\uFE0F", "");
    }

    /**
     * Kiểm tra xem chuỗi có phải chỉ chứa từ 1 đến 3 emoji không.
     *
     * @param text Chuỗi văn bản tin nhắn
     * @return true nếu tin nhắn chỉ có 1-3 emoji
     */
    public static boolean isOnlyEmojis(String text) {
        if (text == null) return false;
        String trimmed = text.trim();
        if (trimmed.isEmpty()) return false;

        // Đếm số code points sau khi lọc variation selector
        String clean = cleanEmoji(trimmed);
        int codePointCount = clean.codePointCount(0, clean.length());
        if (codePointCount < 1 || codePointCount > 3) {
            return false;
        }

        // Kiểm tra xem tất cả code points có thuộc dải emoji hoặc symbols không
        for (int i = 0; i < clean.length(); ) {
            int cp = clean.codePointAt(i);
            if (!isEmojiCodePoint(cp) && !Character.isWhitespace(cp)) {
                return false;
            }
            i += Character.charCount(cp);
        }
        return true;
    }

    private static boolean isEmojiCodePoint(int cp) {
        // Các dải Unicode biểu tượng cảm xúc, symbols, pictographs
        return (cp >= 0x1F600 && cp <= 0x1F64F) // Emoticons
                || (cp >= 0x1F300 && cp <= 0x1F5FF) // Misc Symbols and Pictographs
                || (cp >= 0x1F680 && cp <= 0x1F6FF) // Transport and Map
                || (cp >= 0x1F700 && cp <= 0x1F77F) // Alchemical
                || (cp >= 0x1F780 && cp <= 0x1F7FF) // Geometric Shapes
                || (cp >= 0x1F800 && cp <= 0x1F8FF) // Supplemental Arrows
                || (cp >= 0x1F900 && cp <= 0x1F9FF) // Supplemental Symbols and Pictographs
                || (cp >= 0x1FA00 && cp <= 0x1FA6F) // Chess
                || (cp >= 0x1FA70 && cp <= 0x1FAFF) // Symbols and Pictographs Extended-A
                || (cp >= 0x2600 && cp <= 0x26FF)   // Misc symbols (❤️, ⚡, ☀️, ❄️...)
                || (cp >= 0x2700 && cp <= 0x27BF)   // Dingbats
                || (cp == 0x200D)                   // Zero-width joiner
                || (cp == 0xFE0F);                  // Variation selector-16
    }

    /**
     * Tạo Node hiển thị nội dung tin nhắn tối ưu cho emoji.
     *
     * @param content Nội dung tin nhắn
     * @param isMine true nếu là tin nhắn của người gửi hiện tại
     * @return Node Label hoặc TextFlow tương ứng
     */
    public static Node createTextNode(String content, boolean isMine) {
        if (content == null) content = "";

        if (isOnlyEmojis(content)) {
            Label lbl = new Label(cleanEmoji(content));
            lbl.getStyleClass().add("bubble-emoji-large");
            lbl.setStyle("-fx-font-size: 38px; -fx-background-color: transparent; -fx-text-fill: -color-text; -fx-padding: 2 4;");
            return lbl;
        }

        Label lbl = new Label(cleanEmoji(content));
        lbl.getStyleClass().add(isMine ? "bubble-text-right" : "bubble-text-left");
        lbl.setWrapText(true);
        return lbl;
    }
}

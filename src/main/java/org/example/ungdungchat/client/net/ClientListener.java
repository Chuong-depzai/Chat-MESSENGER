package org.example.ungdungchat.client.net;

import org.example.ungdungchat.shared.model.CallSession;
import org.example.ungdungchat.shared.model.FriendRequest;
import org.example.ungdungchat.shared.model.Message;

import java.util.List;
import java.util.Map;

/**
 * Interface nhận các sự kiện mạng TCP đẩy về từ server cho Messenger Client.
 *
 * <p>Các phương thức này được kích hoạt từ receive thread của ChatClient.
 * Khi cập nhật giao diện, Controller cần bọc trong Platform.runLater().</p>
 *
 * @author Senior JavaFX Developer
 */
public interface ClientListener {

    /** Nhận tin nhắn mới từ người dùng hoặc nhóm */
    void onMessageReceived(Message message);

    /** Tin nhắn đã được người gửi chỉnh sửa nội dung */
    void onMessageEdited(String messageId, String newContent);

    /** Tin nhắn đã được người gửi thu hồi */
    void onMessageRecalled(String messageId);

    /** Cập nhật danh sách cảm xúc (reaction) của tin nhắn */
    void onMessageReacted(String messageId, Map<String, List<String>> reactions);

    /** Tin nhắn đã được người nhận đọc */
    void onMessageRead(String messageId, String userId);

    /** Trạng thái đang gõ phím của thành viên trong đoạn chat */
    void onTyping(String conversationId, String userId, String userName, boolean isTyping);

    /** Người dùng trực tuyến */
    void onUserOnline(String userId, String username, String displayName);

    /** Người dùng ngoại tuyến */
    void onUserOffline(String userId);

    /** Nhận lời mời kết bạn mới */
    void onFriendRequestReceived(FriendRequest req);

    /** Nhận tín hiệu điều khiển cuộc gọi thoại */
    void onCallSignal(CallSession call, String signalType);

    /** Nhận luồng âm thanh PCM trực tiếp trong cuộc gọi */
    void onAudioReceived(byte[] audioData);

    /** Nhận khung hình video JPEG trực tiếp trong cuộc gọi video */
    default void onVideoReceived(byte[] videoData) {}

    /** Nhận thông báo phát sóng từ Quản trị viên hệ thống */
    void onServerNotice(String message);

    /** Cuộc hội thoại được tạo mới hoặc cập nhật từ máy chủ */
    default void onConversationUpdated(org.example.ungdungchat.shared.model.Conversation conv) {}

    /** Mất kết nối tới máy chủ TCP */
    void onDisconnected();

    /** Đã kết nối lại thành công tới máy chủ TCP */
    void onReconnected();
}

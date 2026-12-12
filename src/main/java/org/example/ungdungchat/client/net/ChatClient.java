package org.example.ungdungchat.client.net;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.example.ungdungchat.shared.model.*;
import org.example.ungdungchat.shared.protocol.*;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Lớp mạng chịu trách nhiệm duy trì kết nối Socket TCP giữa Client và Server.
 *
 * <p>Quản lý đóng gói Frame nhị phân, gửi nhận Packet JSON, truyền tải file phân mảnh,
 * stream audio PCM thời gian thực và tự động gửi Heartbeat Ping.</p>
 *
 * @author Senior JavaFX Developer
 */
public class ChatClient {
    private static final Logger LOGGER = Logger.getLogger(ChatClient.class.getName());
    private static final Gson GSON = JsonUtils.GSON;

    /** Tương thích ngược với interface ClientListener */
    public interface ClientListener extends org.example.ungdungchat.client.net.ClientListener {}

    private final String host;
    private final int port;
    private Socket socket;
    private DataInputStream is;
    private DataOutputStream os;

    private User currentUser;
    private String sessionToken;
    private volatile org.example.ungdungchat.client.net.ClientListener listener;
    private volatile boolean running = false;

    private final Map<String, CompletableFuture<Packet>> pendingRequests = new ConcurrentHashMap<>();
    private final Map<String, String> usernameCache = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatScheduler = Executors.newSingleThreadScheduledExecutor();

    /**
     * Khởi tạo client kết nối tới địa chỉ host và port quy định.
     *
     * @param host Địa chỉ IP hoặc tên miền của máy chủ
     * @param port Cổng dịch vụ TCP
     */
    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    /** Thiết lập listener nhận các sự kiện từ mạng */
    public void setListener(org.example.ungdungchat.client.net.ClientListener listener) {
        this.listener = listener;
    }

    /** Lấy thông tin người dùng đang đăng nhập */
    public User getCurrentUser() {
        return currentUser;
    }

    /** Cập nhật thông tin người dùng hiện tại */
    public void setCurrentUser(User user) {
        this.currentUser = user;
        if (user != null) {
            cacheUsername(user.getId(), user.getUsername());
        }
    }

    public String getUsernameById(String userId) {
        if (userId == null) return "";
        if (currentUser != null && userId.equals(currentUser.getId())) {
            return currentUser.getUsername();
        }
        return usernameCache.getOrDefault(userId, userId);
    }

    public void cacheUsername(String userId, String username) {
        if (userId != null && username != null && !username.isBlank()) {
            usernameCache.put(userId, username);
        }
    }

    /** Lấy tên hiển thị của người dùng */
    public String getUserName() {
        return currentUser != null ? currentUser.getDisplayName() : "User";
    }

    /** Kiểm tra trạng thái kết nối TCP */
    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    /**
     * Mở kết nối Socket tới server và bắt đầu luồng lắng nghe.
     *
     * @throws IOException Khi không thể kết nối tới server
     */
    public void connect() throws IOException {
        socket = new Socket(host, port);
        os = new DataOutputStream(socket.getOutputStream());
        is = new DataInputStream(socket.getInputStream());
        running = true;

        Thread receiveThread = new Thread(this::receiveLoop, "client-receive-thread");
        receiveThread.setDaemon(true);
        receiveThread.start();

        startHeartbeat();
    }

    private void startHeartbeat() {
        heartbeatScheduler.scheduleAtFixedRate(() -> {
            if (isConnected()) {
                try {
                    ProtocolUtils.writeFrame(os, Frame.TYPE_HEARTBEAT_PING, new byte[0]);
                } catch (IOException ignored) {}
            }
        }, Protocol.HEARTBEAT_INTERVAL_SECONDS, Protocol.HEARTBEAT_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void receiveLoop() {
        try {
            while (running && isConnected()) {
                Frame frame = ProtocolUtils.readFrame(is);
                if (frame == null) break;

                switch (frame.getType()) {
                    case Frame.TYPE_JSON -> {
                        Packet packet = ProtocolUtils.parsePacket(frame);
                        handleIncomingPacket(packet);
                    }
                    case Frame.TYPE_AUDIO_DATA -> {
                        if (listener != null) {
                            listener.onAudioReceived(frame.getPayload());
                        }
                    }
                    case Frame.TYPE_VIDEO_DATA -> {
                        if (listener != null) {
                            listener.onVideoReceived(frame.getPayload());
                        }
                    }
                    case Frame.TYPE_HEARTBEAT_PING -> {
                        ProtocolUtils.writeFrame(os, Frame.TYPE_HEARTBEAT_PONG, new byte[0]);
                    }
                    case Frame.TYPE_HEARTBEAT_PONG -> {
                        // Heartbeat ack
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.INFO, "Kết nối socket client đã đóng: {0}", e.getMessage());
        } finally {
            running = false;
            if (listener != null) {
                listener.onDisconnected();
            }
        }
    }

    private void handleIncomingPacket(Packet packet) {
        // Hoàn thành các CompletableFuture đang chờ response theo requestId
        if (packet.getRequestId() != null) {
            CompletableFuture<Packet> future = pendingRequests.remove(packet.getRequestId());
            if (future != null) {
                future.complete(packet);
                return;
            }
        }

        if (listener == null) return;

        String type = packet.getType();
        if (type == null) return;

        switch (type) {
            case EventType.MESSAGE_RECEIVE -> {
                Message msg = packet.getPayloadAs(Message.class);
                if (msg != null) listener.onMessageReceived(msg);
            }
            case EventType.MESSAGE_EDIT -> {
                Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
                if (data != null) listener.onMessageEdited(data.get("messageId"), data.get("content"));
            }
            case EventType.MESSAGE_RECALL -> {
                Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
                if (data != null) listener.onMessageRecalled(data.get("messageId"));
            }
            case EventType.MESSAGE_REACT -> {
                Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
                if (data != null) {
                    String msgId = (String) data.get("messageId");
                    Map<String, List<String>> reacts = GSON.fromJson(GSON.toJson(data.get("reactions")), new TypeToken<Map<String, List<String>>>() {}.getType());
                    listener.onMessageReacted(msgId, reacts);
                }
            }
            case EventType.MESSAGE_READ -> {
                Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
                if (data != null) listener.onMessageRead(data.get("messageId"), data.get("userId"));
            }
            case EventType.TYPING_START -> {
                Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
                if (data != null) listener.onTyping(data.get("conversationId"), data.get("userId"), data.get("userName"), true);
            }
            case EventType.TYPING_STOP -> {
                Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
                if (data != null) listener.onTyping(data.get("conversationId"), data.get("userId"), data.get("userName"), false);
            }
            case EventType.USER_ONLINE -> {
                Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
                if (data != null) listener.onUserOnline(data.get("userId"), data.get("username"), data.get("displayName"));
            }
            case EventType.USER_OFFLINE -> {
                Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
                if (data != null) listener.onUserOffline(data.get("userId"));
            }
            case EventType.FRIEND_REQUEST -> {
                FriendRequest req = packet.getPayloadAs(FriendRequest.class);
                if (req != null) listener.onFriendRequestReceived(req);
            }
            case EventType.CALL_REQUEST, EventType.CALL_ACCEPT, EventType.CALL_REJECT,
                 EventType.CALL_END, EventType.CALL_MEDIA_STATE -> {
                CallSession call = packet.getPayloadAs(CallSession.class);
                if (call != null) listener.onCallSignal(call, type);
            }
            case EventType.CONVERSATION_CREATE, EventType.CONVERSATION_UPDATE -> {
                Conversation conv = packet.getPayloadAs(Conversation.class);
                if (conv != null) listener.onConversationUpdated(conv);
            }
            case EventType.USER_PROFILE_UPDATE -> {
                // Tự động làm mới danh sách hội thoại khi có người cập nhật thông tin
                listener.onConversationUpdated(null);
            }
            case EventType.SERVER_NOTICE -> {
                Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
                if (data != null) listener.onServerNotice(data.get("message"));
            }
        }
    }

    /** Gửi gói tin request bất đồng bộ và nhận gói tin phản hồi */
    public CompletableFuture<Packet> sendRequest(Packet packet) {
        CompletableFuture<Packet> future = new CompletableFuture<>();
        if (!isConnected()) {
            future.completeExceptionally(new IOException("Chưa kết nối tới Server"));
            return future;
        }

        pendingRequests.put(packet.getRequestId(), future);
        try {
            if (sessionToken != null) packet.setToken(sessionToken);
            ProtocolUtils.writePacket(os, packet);
        } catch (IOException e) {
            pendingRequests.remove(packet.getRequestId());
            future.completeExceptionally(e);
        }
        return future;
    }

    // =========================================================================
    // Authentication APIs
    // =========================================================================

    /** Đăng ký tài khoản người dùng mới */
    public CompletableFuture<Packet> register(String username, String email, String password, String displayName) {
        Packet p = Packet.create(EventType.AUTH_REGISTER)
                .withPayload(Map.of(
                        "username", username,
                        "email", email != null ? email : "",
                        "password", password,
                        "displayName", displayName != null ? displayName : username
                ));
        return sendRequest(p);
    }

    /** Đặt lại mật khẩu tài khoản */
    public CompletableFuture<Packet> resetPassword(String username, String email, String newPassword) {
        Packet p = Packet.create(EventType.AUTH_RESET_PASSWORD)
                .withPayload(Map.of(
                        "username", username,
                        "email", email != null ? email : "",
                        "newPassword", newPassword
                ));
        return sendRequest(p);
    }

    /** Đăng nhập hệ thống bằng username/email và mật khẩu */
    public CompletableFuture<User> login(String identifier, String password) {
        Packet p = Packet.create(EventType.AUTH_LOGIN)
                .withPayload(Map.of("identifier", identifier, "password", password));

        return sendRequest(p).thenApply(resp -> {
            if (!resp.isOk()) {
                throw new RuntimeException(resp.getMessage());
            }
            Map<String, Object> data = resp.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
            this.sessionToken = (String) data.get("token");
            this.currentUser = GSON.fromJson(GSON.toJson(data.get("user")), User.class);
            return this.currentUser;
        });
    }

    /** Đăng xuất khỏi hệ thống và xoá token phiên */
    public void logout() {
        if (isConnected()) {
            sendRequest(Packet.create(EventType.AUTH_LOGOUT));
        }
        this.currentUser = null;
        this.sessionToken = null;
    }

    // =========================================================================
    // Conversation & Message APIs
    // =========================================================================

    /** Lấy danh sách các cuộc trò chuyện của người dùng */
    public CompletableFuture<List<Conversation>> getConversations() {
        return sendRequest(Packet.create(EventType.CONVERSATION_LIST)).thenApply(resp -> {
            if (!resp.isOk()) return Collections.emptyList();
            List<Conversation> list = GSON.fromJson(resp.getPayload(), new TypeToken<List<Conversation>>() {}.getType());
            if (list != null) {
                for (Conversation c : list) {
                    if (c.getMemberUsernames() != null) {
                        c.getMemberUsernames().forEach(this::cacheUsername);
                    }
                }
            }
            return list != null ? list : Collections.emptyList();
        });
    }

    /** Tạo cuộc trò chuyện mới (1-1 hoặc nhóm) */
    public CompletableFuture<Conversation> createConversation(String type, String name, List<String> memberIds) {
        Packet p = Packet.create(EventType.CONVERSATION_CREATE)
                .withPayload(Map.of("type", type, "name", name != null ? name : "", "memberIds", memberIds));
        return sendRequest(p).thenApply(resp -> resp.getPayloadAs(Conversation.class));
    }

    /** Gửi tin nhắn mới */
    public CompletableFuture<Message> sendMessage(Message message) {
        Packet p = Packet.create(EventType.MESSAGE_SEND).withPayload(message);
        return sendRequest(p).thenApply(resp -> {
            if (!resp.isOk()) {
                throw new CompletionException(new IOException(
                        resp.getMessage() != null ? resp.getMessage() : "Gửi tin nhắn thất bại"));
            }
            Message sentMessage = resp.getPayloadAs(Message.class);
            if (sentMessage == null) {
                throw new CompletionException(new IOException("Server không xác nhận tin nhắn."));
            }
            return sentMessage;
        });
    }

    /** Lấy lịch sử tin nhắn của một cuộc hội thoại */
    public CompletableFuture<List<Message>> getMessageHistory(String conversationId, int limit) {
        Packet p = Packet.create(EventType.MESSAGE_HISTORY)
                .withPayload(Map.of("conversationId", conversationId, "limit", limit));
        return sendRequest(p).thenApply(resp -> {
            if (!resp.isOk()) return Collections.emptyList();
            return GSON.fromJson(resp.getPayload(), new TypeToken<List<Message>>() {}.getType());
        });
    }

    /** Chỉnh sửa nội dung tin nhắn đã gửi */
    public void editMessage(String messageId, String newContent) {
        Packet p = Packet.create(EventType.MESSAGE_EDIT)
                .withPayload(Map.of("messageId", messageId, "content", newContent));
        sendRequest(p);
    }

    /** Thu hồi tin nhắn */
    public void recallMessage(String messageId) {
        Packet p = Packet.create(EventType.MESSAGE_RECALL)
                .withPayload(Map.of("messageId", messageId));
        sendRequest(p);
    }

    /** Thả cảm xúc biểu tượng emoji vào tin nhắn */
    public void reactMessage(String messageId, String emoji, String action) {
        Packet p = Packet.create(EventType.MESSAGE_REACT)
                .withPayload(Map.of("messageId", messageId, "emoji", emoji, "action", action));
        sendRequest(p);
    }

    /** Đánh dấu tin nhắn đã được đọc */
    public void markMessageRead(String conversationId, String messageId) {
        Packet p = Packet.create(EventType.MESSAGE_READ)
                .withPayload(Map.of("conversationId", conversationId, "messageId", messageId != null ? messageId : ""));
        sendRequest(p);
    }

    /** Báo hiệu trạng thái đang nhập nội dung */
    public void sendTyping(String conversationId, boolean isTyping) {
        Packet p = Packet.create(isTyping ? EventType.TYPING_START : EventType.TYPING_STOP)
                .withPayload(Map.of("conversationId", conversationId));
        sendRequest(p);
    }

    // =========================================================================
    // Chunked File Transfer API
    // =========================================================================

    /** Gửi file hoặc voice phân mảnh 64KB */
    public CompletableFuture<Void> sendFileChunked(String conversationId, File file, Consumer<Double> progressCallback) {
        return CompletableFuture.runAsync(() -> {
            try {
                long totalSize = file.length();
                int chunkSize = Protocol.CHUNK_SIZE;
                int totalChunks = (int) Math.ceil((double) totalSize / chunkSize);
                String fileId = UUID.randomUUID().toString();

                try (FileInputStream fis = new FileInputStream(file)) {
                    byte[] buffer = new byte[chunkSize];
                    int bytesRead;
                    int chunkIndex = 0;

                    while ((bytesRead = fis.read(buffer)) != -1) {
                        byte[] actualData = bytesRead == chunkSize ? buffer : Arrays.copyOf(buffer, bytesRead);
                        FileChunk chunk = new FileChunk(fileId, conversationId, file.getName(), totalSize, chunkIndex, totalChunks, actualData, "");

                        String json = GSON.toJson(chunk);
                        byte[] framePayload = json.getBytes(StandardCharsets.UTF_8);

                        ProtocolUtils.writeFrame(os, Frame.TYPE_FILE_CHUNK, framePayload);

                        chunkIndex++;
                        if (progressCallback != null) {
                            progressCallback.accept((double) chunkIndex / totalChunks);
                        }
                    }
                }
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        });
    }

    // =========================================================================
    // Voice Call Audio Streaming
    // =========================================================================

    /** Truyền luồng audio PCM thời gian thực qua socket */
    public void sendAudioData(String targetUserId, byte[] audioData) {
        sendMediaFrame(Frame.TYPE_AUDIO_DATA, targetUserId, audioData);
    }

    /** Truyền khung hình video JPEG thời gian thực qua socket */
    public void sendVideoData(String targetUserId, byte[] videoData) {
        sendMediaFrame(Frame.TYPE_VIDEO_DATA, targetUserId, videoData);
    }

    private void sendMediaFrame(byte frameType, String targetUserId, byte[] mediaData) {
        if (targetUserId == null || targetUserId.isBlank() || mediaData == null || mediaData.length == 0 || !isConnected()) {
            return;
        }
        try {
            String paddedTarget = String.format("%-36s", targetUserId);
            byte[] targetBytes = paddedTarget.getBytes(StandardCharsets.UTF_8);

            byte[] payload = new byte[36 + mediaData.length];
            System.arraycopy(targetBytes, 0, payload, 0, 36);
            System.arraycopy(mediaData, 0, payload, 36, mediaData.length);

            ProtocolUtils.writeFrame(os, frameType, payload);
        } catch (IOException ignored) {}
    }

    /** Gửi tín hiệu điều khiển cuộc gọi */
    public void sendCallSignal(CallSession session, String signalType) {
        Packet p = Packet.create(signalType).withPayload(session);
        sendRequest(p);
    }

    // =========================================================================
    // Friends & Profile APIs
    // =========================================================================

    /** Tìm kiếm người dùng theo username hoặc tên */
    public CompletableFuture<List<User>> searchUsers(String query) {
        Packet p = Packet.create(EventType.USER_SEARCH).withPayload(Map.of("query", query));
        return sendRequest(p).thenApply(resp -> GSON.fromJson(resp.getPayload(), new TypeToken<List<User>>() {}.getType()));
    }

    /** Lấy danh sách bạn bè */
    public CompletableFuture<List<User>> getFriends() {
        return sendRequest(Packet.create(EventType.FRIEND_LIST)).thenApply(resp -> GSON.fromJson(resp.getPayload(), new TypeToken<List<User>>() {}.getType()));
    }

    /** Gửi lời mời kết bạn */
    public CompletableFuture<Packet> sendFriendRequest(String toUserId) {
        return sendRequest(Packet.create(EventType.FRIEND_REQUEST).withPayload(Map.of("toUserId", toUserId)));
    }

    /** Chấp nhận lời mời kết bạn */
    public CompletableFuture<Packet> acceptFriendRequest(String requestId) {
        return sendRequest(Packet.create(EventType.FRIEND_ACCEPT).withPayload(Map.of("requestId", requestId)));
    }

    /** Từ chối lời mời kết bạn */
    public CompletableFuture<Packet> rejectFriendRequest(String requestId) {
        return sendRequest(Packet.create(EventType.FRIEND_REJECT).withPayload(Map.of("requestId", requestId)));
    }

    /** Chặn người dùng */
    public CompletableFuture<Packet> blockUser(String targetUserId) {
        return sendRequest(Packet.create(EventType.USER_BLOCK).withPayload(Map.of("targetUserId", targetUserId)));
    }

    /** Cập nhật thông tin trang cá nhân */
    public CompletableFuture<User> updateProfile(String displayName, String bio, String avatarUrl) {
        return updateProfile(displayName, bio, avatarUrl, null, null, null, null);
    }

    /** Cập nhật thông tin trang cá nhân đầy đủ */
    public CompletableFuture<User> updateProfile(String displayName, String bio, String avatarUrl,
                                                String coverUrl, String gender, String dateOfBirth, String phoneNumber) {
        Map<String, String> payload = new HashMap<>();
        if (displayName != null) payload.put("displayName", displayName);
        if (bio != null) payload.put("bio", bio);
        if (avatarUrl != null) payload.put("avatarUrl", avatarUrl);
        if (coverUrl != null) payload.put("coverUrl", coverUrl);
        if (gender != null) payload.put("gender", gender);
        if (dateOfBirth != null) payload.put("dateOfBirth", dateOfBirth);
        if (phoneNumber != null) payload.put("phoneNumber", phoneNumber);

        Packet p = Packet.create(EventType.USER_PROFILE_UPDATE).withPayload(payload);
        return sendRequest(p).thenApply(resp -> {
            User updated = resp.getPayloadAs(User.class);
            if (updated != null) {
                this.currentUser = updated;
            }
            return updated;
        });
    }

    /** Đổi tên nhóm chat */
    public CompletableFuture<Conversation> renameGroup(String conversationId, String newName) {
        Packet p = Packet.create(EventType.GROUP_RENAME).withPayload(Map.of(
                "conversationId", conversationId,
                "name", newName
        ));
        return sendRequest(p).thenApply(resp -> resp.getPayloadAs(Conversation.class));
    }

    /** Thêm thành viên vào nhóm chat */
    public CompletableFuture<Conversation> addGroupMembers(String conversationId, List<String> userIds) {
        Packet p = Packet.create(EventType.GROUP_MEMBER_ADD).withPayload(Map.of(
                "conversationId", conversationId,
                "userIds", userIds
        ));
        return sendRequest(p).thenApply(resp -> resp.getPayloadAs(Conversation.class));
    }

    /** Xoá thành viên khỏi nhóm chat */
    public CompletableFuture<Conversation> removeGroupMember(String conversationId, String userId) {
        Packet p = Packet.create(EventType.GROUP_MEMBER_REMOVE).withPayload(Map.of(
                "conversationId", conversationId,
                "userId", userId
        ));
        return sendRequest(p).thenApply(resp -> resp.getPayloadAs(Conversation.class));
    }

    /** Rời khỏi nhóm chat */
    public CompletableFuture<Packet> leaveGroup(String conversationId) {
        Packet p = Packet.create(EventType.GROUP_LEAVE).withPayload(Map.of("conversationId", conversationId));
        return sendRequest(p);
    }

    /** Giải tán nhóm chat */
    public CompletableFuture<Packet> disbandGroup(String conversationId) {
        Packet p = Packet.create(EventType.GROUP_DISBAND).withPayload(Map.of("conversationId", conversationId));
        return sendRequest(p);
    }

    /** Ghim hoặc bỏ ghim hội thoại */
    public CompletableFuture<Packet> pinConversation(String conversationId, boolean isPinned) {
        Packet p = Packet.create(EventType.CONVERSATION_PIN).withPayload(Map.of(
                "conversationId", conversationId,
                "isPinned", isPinned
        ));
        return sendRequest(p);
    }

    /** Bật hoặc tắt thông báo hội thoại */
    public CompletableFuture<Packet> muteConversation(String conversationId, boolean isMuted) {
        Packet p = Packet.create(EventType.CONVERSATION_MUTE).withPayload(Map.of(
                "conversationId", conversationId,
                "isMuted", isMuted
        ));
        return sendRequest(p);
    }

    /** Đóng kết nối socket và giải phóng tài nguyên */
    public void close() {
        running = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {}
        heartbeatScheduler.shutdownNow();
    }
}

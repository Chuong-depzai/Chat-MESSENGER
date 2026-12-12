package org.example.ungdungchat;

import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.client.net.ClientListener;
import org.example.ungdungchat.server.net.TCPServer;
import org.example.ungdungchat.shared.model.*;
import org.example.ungdungchat.shared.protocol.EventType;
import org.example.ungdungchat.shared.protocol.Packet;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Kiểm thử tích hợp toàn diện luồng Client - Server qua giao thức Socket TCP.
 *
 * @author Senior JavaFX Developer
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MessengerIntegrationTest {

    private static TCPServer server;
    private static Thread serverThread;

    private static ChatClient client1;
    private static ChatClient client2;

    private static User user1;
    private static User user2;

    @BeforeAll
    public static void setup() throws Exception {
        server = new TCPServer();
        serverThread = new Thread(server::run, "test-server-thread");
        serverThread.setDaemon(true);
        serverThread.start();

        Thread.sleep(500);

        client1 = new ChatClient("localhost", TCPServer.PORT);
        client1.connect();

        client2 = new ChatClient("localhost", TCPServer.PORT);
        client2.connect();
    }

    @AfterAll
    public static void teardown() {
        if (client1 != null) client1.close();
        if (client2 != null) client2.close();
        if (server != null) server.shutdown();
    }

    @Test
    @Order(1)
    public void testRegisterAndLogin() throws Exception {
        Packet reg1 = client1.register("testuser1", "user1@test.com", "password123", "User One").get(5, TimeUnit.SECONDS);
        assertTrue(reg1.isOk(), "Đăng ký user1 phải thành công: " + reg1.getMessage());

        user1 = client1.login("testuser1", "password123").get(5, TimeUnit.SECONDS);
        assertNotNull(user1);
        assertEquals("testuser1", user1.getUsername());

        Packet reg2 = client2.register("testuser2", "user2@test.com", "password123", "User Two").get(5, TimeUnit.SECONDS);
        assertTrue(reg2.isOk(), "Đăng ký user2 phải thành công: " + reg2.getMessage());

        user2 = client2.login("testuser2", "password123").get(5, TimeUnit.SECONDS);
        assertNotNull(user2);
        assertEquals("testuser2", user2.getUsername());
    }

    @Test
    @Order(2)
    public void testSendMessageAndReceiveInPublicRoom() throws Exception {
        CompletableFuture<Message> receivedFuture = new CompletableFuture<>();

        client2.setListener(new ClientListener() {
            @Override
            public void onMessageReceived(Message message) {
                receivedFuture.complete(message);
            }
            @Override public void onMessageEdited(String id, String content) {}
            @Override public void onMessageRecalled(String id) {}
            @Override public void onMessageReacted(String id, Map<String, List<String>> reactions) {}
            @Override public void onMessageRead(String id, String userId) {}
            @Override public void onTyping(String convId, String uid, String name, boolean typing) {}
            @Override public void onUserOnline(String uid, String u, String d) {}
            @Override public void onUserOffline(String uid) {}
            @Override public void onFriendRequestReceived(FriendRequest req) {}
            @Override public void onCallSignal(CallSession call, String signal) {}
            @Override public void onAudioReceived(byte[] audioData) {}
            @Override public void onServerNotice(String msg) {}
            @Override public void onDisconnected() {}
            @Override public void onReconnected() {}
        });

        Message msg = new Message("public_room", user1.getId(), user1.getDisplayName(), "Xin chào từ Client 1!");
        client1.sendMessage(msg).get(5, TimeUnit.SECONDS);

        Message received = receivedFuture.get(5, TimeUnit.SECONDS);
        assertNotNull(received);
        assertEquals("Xin chào từ Client 1!", received.getContent());
        assertEquals(user1.getId(), received.getSenderId());

        Message secondMessage = new Message(
                "public_room", user1.getId(), user1.getDisplayName(), "Tin nhắn thứ hai");
        client1.sendMessage(secondMessage).get(5, TimeUnit.SECONDS);
        List<Message> history = client1.getMessageHistory("public_room", 50).get(5, TimeUnit.SECONDS);
        assertTrue(history.stream().anyMatch(message ->
                "Tin nhắn thứ hai".equals(message.getContent())),
                "Tin nhắn thứ hai phải được lưu và xuất hiện trong lịch sử.");
    }

    @Test
    @Order(3)
    public void testFriendRequestAndDirectChat() throws Exception {
        CompletableFuture<FriendRequest> reqFuture = new CompletableFuture<>();

        client2.setListener(new ClientListener() {
            @Override public void onMessageReceived(Message message) {}
            @Override public void onMessageEdited(String id, String content) {}
            @Override public void onMessageRecalled(String id) {}
            @Override public void onMessageReacted(String id, Map<String, List<String>> reactions) {}
            @Override public void onMessageRead(String id, String userId) {}
            @Override public void onTyping(String convId, String uid, String name, boolean typing) {}
            @Override public void onUserOnline(String uid, String u, String d) {}
            @Override public void onUserOffline(String uid) {}
            @Override
            public void onFriendRequestReceived(FriendRequest req) {
                reqFuture.complete(req);
            }
            @Override public void onCallSignal(CallSession call, String signal) {}
            @Override public void onAudioReceived(byte[] audioData) {}
            @Override public void onServerNotice(String msg) {}
            @Override public void onDisconnected() {}
            @Override public void onReconnected() {}
        });

        Packet sentReq = client1.sendFriendRequest(user2.getId()).get(5, TimeUnit.SECONDS);
        assertTrue(sentReq.isOk());

        FriendRequest receivedReq = reqFuture.get(5, TimeUnit.SECONDS);
        assertNotNull(receivedReq);
        assertEquals(user1.getId(), receivedReq.getFromUserId());

        Packet accepted = client2.acceptFriendRequest(receivedReq.getId()).get(5, TimeUnit.SECONDS);
        assertTrue(accepted.isOk());

        Conversation conv = client1.createConversation(Conversation.TYPE_DIRECT, "Direct", List.of(user1.getId(), user2.getId())).get(5, TimeUnit.SECONDS);
        assertNotNull(conv);
        assertTrue(conv.getMemberIds().contains(user1.getId()));
        assertTrue(conv.getMemberIds().contains(user2.getId()));

        CompletableFuture<Message> directMessageFuture = new CompletableFuture<>();
        client2.setListener(new ClientListener() {
            @Override
            public void onMessageReceived(Message message) {
                if (conv.getId().equals(message.getConversationId())) {
                    directMessageFuture.complete(message);
                }
            }
            @Override public void onMessageEdited(String id, String content) {}
            @Override public void onMessageRecalled(String id) {}
            @Override public void onMessageReacted(String id, Map<String, List<String>> reactions) {}
            @Override public void onMessageRead(String id, String userId) {}
            @Override public void onTyping(String convId, String uid, String name, boolean typing) {}
            @Override public void onUserOnline(String uid, String u, String d) {}
            @Override public void onUserOffline(String uid) {}
            @Override public void onFriendRequestReceived(FriendRequest req) {}
            @Override public void onCallSignal(CallSession call, String signal) {}
            @Override public void onAudioReceived(byte[] audioData) {}
            @Override public void onServerNotice(String msg) {}
            @Override public void onDisconnected() {}
            @Override public void onReconnected() {}
        });

        Message directMessage = new Message(
                conv.getId(), user1.getId(), user1.getDisplayName(), "Tin nhắn direct realtime");
        client1.sendMessage(directMessage).get(5, TimeUnit.SECONDS);

        Message receivedDirectMessage = directMessageFuture.get(5, TimeUnit.SECONDS);
        assertEquals(conv.getId(), receivedDirectMessage.getConversationId());
        assertEquals("Tin nhắn direct realtime", receivedDirectMessage.getContent());
        assertTrue(client2.getConversations().get(5, TimeUnit.SECONDS).stream()
                .anyMatch(existing -> conv.getId().equals(existing.getId())),
                "Client nhận phải thấy cuộc trò chuyện direct mới trong danh sách.");
    }

    @Test
    @Order(4)
    public void testMessageEditRecallAndReactions() throws Exception {
        CompletableFuture<String> editedFuture = new CompletableFuture<>();
        CompletableFuture<String> recalledFuture = new CompletableFuture<>();
        CompletableFuture<Map<String, List<String>>> reactFuture = new CompletableFuture<>();

        client2.setListener(new ClientListener() {
            @Override public void onMessageReceived(Message message) {}
            @Override public void onMessageEdited(String id, String content) { editedFuture.complete(content); }
            @Override public void onMessageRecalled(String id) { recalledFuture.complete(id); }
            @Override public void onMessageReacted(String id, Map<String, List<String>> reactions) { reactFuture.complete(reactions); }
            @Override public void onMessageRead(String id, String userId) {}
            @Override public void onTyping(String convId, String uid, String name, boolean typing) {}
            @Override public void onUserOnline(String uid, String u, String d) {}
            @Override public void onUserOffline(String uid) {}
            @Override public void onFriendRequestReceived(FriendRequest req) {}
            @Override public void onCallSignal(CallSession call, String signal) {}
            @Override public void onAudioReceived(byte[] audioData) {}
            @Override public void onServerNotice(String msg) {}
            @Override public void onDisconnected() {}
            @Override public void onReconnected() {}
        });

        Message msg = new Message("public_room", user1.getId(), user1.getDisplayName(), "Bản tin gốc");
        Message sent = client1.sendMessage(msg).get(5, TimeUnit.SECONDS);
        assertNotNull(sent);

        client1.editMessage(sent.getId(), "Bản tin đã chỉnh sửa");
        String editedContent = editedFuture.get(5, TimeUnit.SECONDS);
        assertEquals("Bản tin đã chỉnh sửa", editedContent);

        client2.reactMessage(sent.getId(), "❤️", "ADD");
        Map<String, List<String>> reacts = reactFuture.get(5, TimeUnit.SECONDS);
        assertNotNull(reacts);
        assertTrue(reacts.containsKey("❤️"));
        assertTrue(reacts.get("❤️").contains(user2.getId()));

        client1.recallMessage(sent.getId());
        String recalledId = recalledFuture.get(5, TimeUnit.SECONDS);
        assertEquals(sent.getId(), recalledId);
    }

    @Test
    @Order(5)
    public void testRegisterNewAccountPersistenceAndGroupMemberUsernames() throws Exception {
        // 1. Kiểm tra đăng ký tài khoản mới (chuong4)
        long ts = System.currentTimeMillis() % 100000;
        String regUser = "chuong4_" + ts;
        String regPass = "password123";
        Packet reg = client1.register(regUser, "chuong4_" + ts + "@test.com", regPass, "Chuong 4").get(5, TimeUnit.SECONDS);
        assertTrue(reg.isOk(), "Đăng ký chuong4 phải thành công: " + reg.getMessage());

        // 2. Kiểm tra đăng nhập (hỗ trợ cả case-insensitive lookup)
        String loginCaseVariant = "Chuong4_" + ts;
        User loggedIn = client1.login(loginCaseVariant, regPass).get(5, TimeUnit.SECONDS);
        assertNotNull(loggedIn, "Đăng nhập chuong4 phải thành công");
        assertEquals(regUser.toLowerCase(), loggedIn.getUsername().toLowerCase());

        // 3. Kiểm tra tạo nhóm chat và xác nhận các thành viên được hiển thị bằng username
        Conversation group = client1.createConversation(
                Conversation.TYPE_GROUP,
                "Nhóm Kiểm Thử",
                List.of(user1.getId(), user2.getId())
        ).get(5, TimeUnit.SECONDS);

        assertNotNull(group, "Tạo nhóm phải thành công");
        assertNotNull(group.getMemberUsernames(), "Member usernames map phải được khởi tạo");
        assertEquals("testuser1", group.getMemberUsername(user1.getId()), "Member user1 phải hiển thị username");
        assertEquals("testuser2", group.getMemberUsername(user2.getId()), "Member user2 phải hiển thị username");
    }

    @Test
    @Order(6)
    public void testVideoCallSignalingAndFrameRelay() throws Exception {
        // Đăng nhập lại client1 bằng user1 (vì test 5 đã đổi phiên client1 sang chuong4)
        user1 = client1.login("testuser1", "password123").get(5, TimeUnit.SECONDS);

        CompletableFuture<CallSession> incomingCallFuture = new CompletableFuture<>();
        CompletableFuture<CallSession> acceptedCallFuture = new CompletableFuture<>();
        CompletableFuture<CallSession> mediaStateFuture = new CompletableFuture<>();
        CompletableFuture<byte[]> videoFrameFuture = new CompletableFuture<>();
        CompletableFuture<String> callEndedFuture = new CompletableFuture<>();

        client2.setListener(new ClientListener() {
            @Override public void onMessageReceived(Message message) {}
            @Override public void onMessageEdited(String id, String content) {}
            @Override public void onMessageRecalled(String id) {}
            @Override public void onMessageReacted(String id, Map<String, List<String>> reactions) {}
            @Override public void onMessageRead(String id, String userId) {}
            @Override public void onTyping(String convId, String uid, String name, boolean typing) {}
            @Override public void onUserOnline(String uid, String u, String d) {}
            @Override public void onUserOffline(String uid) {}
            @Override public void onFriendRequestReceived(FriendRequest req) {}
            @Override
            public void onCallSignal(CallSession call, String signal) {
                if (EventType.CALL_REQUEST.equals(signal)) {
                    incomingCallFuture.complete(call);
                } else if (EventType.CALL_MEDIA_STATE.equals(signal)) {
                    mediaStateFuture.complete(call);
                } else if (EventType.CALL_END.equals(signal)) {
                    callEndedFuture.complete(signal);
                }
            }
            @Override public void onAudioReceived(byte[] audioData) {}
            @Override
            public void onVideoReceived(byte[] videoData) {
                videoFrameFuture.complete(videoData);
            }
            @Override public void onServerNotice(String msg) {}
            @Override public void onDisconnected() {}
            @Override public void onReconnected() {}
        });

        client1.setListener(new ClientListener() {
            @Override public void onMessageReceived(Message message) {}
            @Override public void onMessageEdited(String id, String content) {}
            @Override public void onMessageRecalled(String id) {}
            @Override public void onMessageReacted(String id, Map<String, List<String>> reactions) {}
            @Override public void onMessageRead(String id, String userId) {}
            @Override public void onTyping(String convId, String uid, String name, boolean typing) {}
            @Override public void onUserOnline(String uid, String u, String d) {}
            @Override public void onUserOffline(String uid) {}
            @Override public void onFriendRequestReceived(FriendRequest req) {}
            @Override
            public void onCallSignal(CallSession call, String signal) {
                if (EventType.CALL_ACCEPT.equals(signal)) {
                    acceptedCallFuture.complete(call);
                }
            }
            @Override public void onAudioReceived(byte[] audioData) {}
            @Override public void onServerNotice(String msg) {}
            @Override public void onDisconnected() {}
            @Override public void onReconnected() {}
        });

        CallSession outgoing = new CallSession(
                UUID.randomUUID().toString(),
                user1.getId(), user1.getDisplayName(),
                user2.getId(), user2.getDisplayName()
        );
        outgoing.setCallType(CallSession.CALL_VIDEO);
        client1.sendCallSignal(outgoing, EventType.CALL_REQUEST);

        CallSession incoming = incomingCallFuture.get(5, TimeUnit.SECONDS);
        assertEquals(CallSession.CALL_VIDEO, incoming.getCallType());
        assertEquals(outgoing.getCallId(), incoming.getCallId());

        incoming.setStatus(CallSession.STATUS_CONNECTED);
        client2.sendCallSignal(incoming, EventType.CALL_ACCEPT);

        CallSession accepted = acceptedCallFuture.get(5, TimeUnit.SECONDS);
        assertEquals(outgoing.getCallId(), accepted.getCallId());

        byte[] fakeJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, 1, 2, 3, (byte) 0xFF, (byte) 0xD9};
        client1.sendVideoData(user2.getId(), fakeJpeg);
        byte[] relayedFrame = videoFrameFuture.get(5, TimeUnit.SECONDS);
        assertArrayEquals(fakeJpeg, relayedFrame);

        outgoing.setVideoEnabled(false);
        outgoing.setAudioMuted(true);
        client1.sendCallSignal(outgoing, EventType.CALL_MEDIA_STATE);
        CallSession mediaUpdate = mediaStateFuture.get(5, TimeUnit.SECONDS);
        assertFalse(mediaUpdate.isVideoEnabled());
        assertTrue(mediaUpdate.isAudioMuted());

        client1.sendCallSignal(outgoing, EventType.CALL_END);
        assertEquals(EventType.CALL_END, callEndedFuture.get(5, TimeUnit.SECONDS));
    }
}

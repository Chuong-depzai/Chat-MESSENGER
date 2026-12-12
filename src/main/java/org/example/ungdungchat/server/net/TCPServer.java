package org.example.ungdungchat.server.net;

import com.google.gson.Gson;
import org.example.ungdungchat.server.db.UserRepository;
import org.example.ungdungchat.shared.model.Message;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.*;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Máy chủ Socket TCP lắng nghe kết nối từ các Messenger Desktop Client trên cổng 8888.
 *
 * <p>Quản lý ThreadPool, xử lý các khung tin nhị phân Frame (JSON, Audio PCM, File Chunk, Heartbeat),
 * lưu trữ tệp đính kèm và điều phối phiên qua {@link SessionManager}.</p>
 *
 * @author Senior JavaFX Developer
 */
public class TCPServer {
    private static final Logger LOGGER = Logger.getLogger(TCPServer.class.getName());
    private static final Gson GSON = JsonUtils.GSON;

    public static final int PORT = Protocol.PORT;
    private volatile ExecutorService threadPool = Executors.newCachedThreadPool();
    private final SessionManager sessionManager = SessionManager.getInstance();
    private final UserRepository userRepo = new UserRepository();
    private final PacketRouter router = new PacketRouter(userRepo);

    private final File storageDir = new File("server_storage/files");
    private final Map<String, FileOutputStream> openUploads = new ConcurrentHashMap<>();
    private volatile boolean running;
    private volatile ServerSocket serverSocket;

    public TCPServer() {
        if (!storageDir.exists()) {
            storageDir.mkdirs();
        }
    }

    /** Chạy vòng lặp máy chủ đồng bộ */
    public void run() {
        try {
            start();
            while (running) {
                Thread.sleep(250);
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Lỗi server socket: {0}", e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            shutdown();
        }
    }

    /** Bắt đầu lắng nghe kết nối socket trên cổng PORT */
    public synchronized void start() throws IOException {
        if (running) {
            throw new IllegalStateException("Server đang chạy.");
        }
        if (threadPool.isShutdown()) {
            threadPool = Executors.newCachedThreadPool();
        }

        ServerSocket listener = new ServerSocket(PORT);
        serverSocket = listener;
        running = true;
        LOGGER.info("TCP server đã khởi động trên cổng " + PORT);

        Thread acceptThread = new Thread(() -> acceptConnections(listener), "server-accept-thread");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptConnections(ServerSocket listener) {
        try {
            while (running) {
                Socket socket = listener.accept();
                threadPool.execute(() -> handleClientSocket(socket));
            }
        } catch (IOException e) {
            if (running) {
                LOGGER.log(Level.SEVERE, "Lỗi server socket: {0}", e.getMessage());
            }
        }
    }

    /** Kiểm tra xem máy chủ có đang lắng nghe không */
    public boolean isRunning() {
        return running && serverSocket != null && !serverSocket.isClosed();
    }

    /** Lấy SessionManager quản lý các phiên */
    public SessionManager getSessionManager() {
        return sessionManager;
    }

    /** Phát sóng thông báo hệ thống từ admin tới toàn bộ client */
    public boolean broadcastNotice(String message) {
        if (message == null || message.isBlank() || !isRunning()) {
            return false;
        }

        Packet notice = Packet.create(EventType.SERVER_NOTICE)
                .withPayload(Map.of("message", message.trim()));
        sessionManager.broadcast(notice, null);
        LOGGER.info("Quản trị viên phát sóng thông báo: " + message.trim());
        return true;
    }

    /** Ngắt kết nối một người dùng cụ thể */
    public boolean kickUser(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }

        String normalized = username.trim();
        for (ClientSession session : sessionManager.getAllSessions()) {
            User user = session.getUser();
            if (user != null && (normalized.equalsIgnoreCase(user.getUsername())
                    || normalized.equals(user.getId()))) {
                session.sendPacket(Packet.create(EventType.SERVER_NOTICE)
                        .withPayload(Map.of("message", "Phiên của bạn đã bị ngắt bởi quản trị viên.")));
                sessionManager.removeSession(user.getId());
                userRepo.updateStatus(user.getId(), "OFFLINE");
                sessionManager.broadcast(Packet.create(EventType.USER_OFFLINE)
                        .withPayload(Map.of("userId", user.getId())), user.getId());
                LOGGER.info("Quản trị viên đã kick người dùng: " + user.getUsername());
                return true;
            }
        }
        return false;
    }

    private void handleClientSocket(Socket socket) {
        String sessionId = UUID.randomUUID().toString();
        ClientSession session = null;
        try {
            var is = new java.io.DataInputStream(socket.getInputStream());
            var os = new java.io.DataOutputStream(socket.getOutputStream());
            session = new ClientSession(sessionId, socket, os);
            sessionManager.registerRawSession(session);

            LOGGER.info("Client kết nối mới: " + session.getRemoteAddress() + " (Session: " + sessionId + ")");

            while (running && session.isConnected()) {
                Frame frame = ProtocolUtils.readFrame(is);
                if (frame == null) break;

                switch (frame.getType()) {
                    case Frame.TYPE_JSON -> {
                        Packet packet = ProtocolUtils.parsePacket(frame);
                        router.route(session, packet);
                    }
                    case Frame.TYPE_FILE_CHUNK -> {
                        handleFileChunk(session, frame.getPayload());
                    }
                    case Frame.TYPE_AUDIO_DATA -> {
                        handleAudioRelay(frame.getPayload());
                    }
                    case Frame.TYPE_VIDEO_DATA -> {
                        handleVideoRelay(frame.getPayload());
                    }
                    case Frame.TYPE_HEARTBEAT_PING -> {
                        session.sendFrame(Frame.TYPE_HEARTBEAT_PONG, new byte[0]);
                    }
                    case Frame.TYPE_HEARTBEAT_PONG -> {}
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.INFO, "Client đã ngắt kết nối: {0}", sessionId);
        } finally {
            if (session != null) {
                User user = session.getUser();
                if (user != null) {
                    userRepo.updateStatus(user.getId(), "OFFLINE");
                    sessionManager.broadcast(Packet.create(EventType.USER_OFFLINE)
                            .withPayload(Map.of("userId", user.getId())), user.getId());
                }
                sessionManager.removeSessionBySessionId(sessionId);
                session.close();
            }
        }
    }

    private void handleFileChunk(ClientSession session, byte[] payload) {
        try {
            String json = new String(payload, StandardCharsets.UTF_8);
            FileChunk chunk = GSON.fromJson(json, FileChunk.class);

            File targetFile = new File(storageDir, chunk.getFileId() + "_" + chunk.getFileName());
            FileOutputStream fos = openUploads.computeIfAbsent(chunk.getFileId(), k -> {
                try {
                    return new FileOutputStream(targetFile, true);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });

            if (chunk.getData() != null && chunk.getData().length > 0) {
                fos.write(chunk.getData());
            }

            if (chunk.getChunkIndex() == chunk.getTotalChunks() - 1) {
                fos.flush();
                fos.close();
                openUploads.remove(chunk.getFileId());
                LOGGER.info("Đã hoàn thành nhận file: " + targetFile.getName() + " (" + chunk.getTotalSize() + " bytes)");

                User sender = session.getUser();
                if (sender != null) {
                    String msgType = isImageFile(chunk.getFileName()) ? Message.TYPE_IMAGE
                            : chunk.getFileName().toLowerCase().endsWith(".wav") ? Message.TYPE_VOICE : Message.TYPE_FILE;

                    String content;
                    if (Message.TYPE_VOICE.equals(msgType)) {
                        content = "Tin nhắn thoại";
                    } else if (Message.TYPE_IMAGE.equals(msgType)) {
                        content = "[Hình ảnh: " + chunk.getFileName() + "]";
                    } else {
                        content = "[Tệp đính kèm: " + chunk.getFileName() + "]";
                    }

                    Message msg = new Message(chunk.getConversationId(), sender.getId(), sender.getDisplayName(), content);
                    msg.setMessageType(msgType);
                    msg.setAttachmentName(chunk.getFileName());
                    msg.setAttachmentSize(chunk.getTotalSize());
                    msg.setAttachmentUrl(targetFile.getAbsolutePath());

                    Packet savePacket = Packet.create(EventType.MESSAGE_SEND).withPayload(msg);
                    router.route(session, savePacket);
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Lỗi xử lý file chunk: {0}", e.getMessage());
        }
    }

    private void handleAudioRelay(byte[] payload) {
        relayMediaFrame(payload, Frame.TYPE_AUDIO_DATA);
    }

    private void handleVideoRelay(byte[] payload) {
        relayMediaFrame(payload, Frame.TYPE_VIDEO_DATA);
    }

    private void relayMediaFrame(byte[] payload, byte frameType) {
        if (payload == null || payload.length <= 36) return;
        String targetUserId = new String(payload, 0, 36, StandardCharsets.UTF_8).trim();
        if (targetUserId.isEmpty()) return;
        byte[] mediaData = new byte[payload.length - 36];
        System.arraycopy(payload, 36, mediaData, 0, mediaData.length);

        sessionManager.sendFrameToUser(targetUserId, frameType, mediaData);
    }

    private boolean isImageFile(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".gif") || lower.endsWith(".bmp") || lower.endsWith(".webp");
    }

    /** Dừng toàn bộ hoạt động của server và giải phóng tài nguyên */
    public synchronized void shutdown() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {}

        for (FileOutputStream fos : openUploads.values()) {
            try {
                fos.close();
            } catch (IOException ignored) {}
        }
        openUploads.clear();

        threadPool.shutdownNow();
        LOGGER.info("TCP server đã dừng an toàn.");
    }
}

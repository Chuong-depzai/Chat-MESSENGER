package org.example.ungdungchat.server.net;

import org.example.ungdungchat.server.db.*;
import org.example.ungdungchat.server.handler.*;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.protocol.EventType;
import org.example.ungdungchat.shared.protocol.Packet;

import java.util.logging.Logger;

/**
 * Bộ định tuyến gói tin (Packet Router) trung tâm trên Server TCP.
 *
 * <p>Phân loại các EventType từ Client và chuyển tiếp xử lý tới các Handler chuyên trách:
 * {@link AuthHandler}, {@link ConversationHandler}, {@link MessageHandler},
 * {@link UserHandler}, {@link CallHandler}, {@link AdminHandler}.</p>
 *
 * @author Senior JavaFX Developer
 */
public class PacketRouter {
    private static final Logger LOGGER = Logger.getLogger(PacketRouter.class.getName());

    private final UserRepository userRepo;
    private final ConversationRepository convRepo = new ConversationRepository();
    private final MessageRepository msgRepo = new MessageRepository();
    private final FriendRepository friendRepo = new FriendRepository();
    private final AuditLogRepository auditRepo = new AuditLogRepository();
    private final SessionManager sessionManager = SessionManager.getInstance();

    private final AuthHandler authHandler;
    private final ConversationHandler convHandler;
    private final MessageHandler msgHandler;
    private final UserHandler userHandler;
    private final CallHandler callHandler;
    private final AdminHandler adminHandler;

    public PacketRouter() {
        this(new UserRepository());
    }

    public PacketRouter(UserRepository userRepo) {
        this.userRepo = userRepo;
        this.authHandler = new AuthHandler(userRepo, sessionManager);
        this.convHandler = new ConversationHandler(convRepo, userRepo, sessionManager);
        this.msgHandler = new MessageHandler(msgRepo, convRepo, sessionManager);
        this.userHandler = new UserHandler(userRepo, friendRepo, sessionManager);
        this.callHandler = new CallHandler(sessionManager, convRepo);
        this.adminHandler = new AdminHandler(userRepo, msgRepo, convRepo, auditRepo, sessionManager);

        // Đảm bảo luôn tồn tại phòng chat chung mặc định
        Conversation pub = convRepo.findById("public_room");
        if (pub == null) {
            Conversation c = new Conversation("public_room", Conversation.TYPE_PUBLIC, "Phòng Chat Chung");
            c.setLastMessageSnippet("Chào mừng bạn đến với Phòng Chat Chung!");
            convRepo.save(c);
        }
    }

    /**
     * Định tuyến gói tin nhận được tới Handler tương ứng dựa theo EventType.
     *
     * @param session Phiên kết nối client gửi gói tin
     * @param packet Gói tin nhận được
     */
    public void route(ClientSession session, Packet packet) {
        String type = packet.getType();
        String reqId = packet.getRequestId();

        if (type == null) return;

        switch (type) {
            case EventType.AUTH_REGISTER -> authHandler.handleRegister(session, packet);
            case EventType.AUTH_LOGIN -> authHandler.handleLogin(session, packet);
            case EventType.AUTH_LOGOUT -> authHandler.handleLogout(session, packet);
            case EventType.AUTH_RESET_PASSWORD -> authHandler.handleResetPassword(session, packet);

            case EventType.CONVERSATION_LIST -> convHandler.handleConversationList(session, packet);
            case EventType.CONVERSATION_CREATE, EventType.GROUP_CREATE -> convHandler.handleConversationCreate(session, packet);
            case EventType.GROUP_RENAME -> convHandler.handleGroupRename(session, packet);
            case EventType.GROUP_MEMBER_ADD -> convHandler.handleGroupMemberAdd(session, packet);
            case EventType.GROUP_MEMBER_REMOVE -> convHandler.handleGroupMemberRemove(session, packet);
            case EventType.GROUP_LEAVE -> convHandler.handleGroupLeave(session, packet);
            case EventType.GROUP_DISBAND -> convHandler.handleGroupDisband(session, packet);
            case EventType.CONVERSATION_PIN -> convHandler.handleConversationPin(session, packet);
            case EventType.CONVERSATION_MUTE -> convHandler.handleConversationMute(session, packet);

            case EventType.MESSAGE_SEND -> msgHandler.handleMessageSend(session, packet);
            case EventType.MESSAGE_HISTORY -> msgHandler.handleMessageHistory(session, packet);
            case EventType.MESSAGE_EDIT -> msgHandler.handleMessageEdit(session, packet);
            case EventType.MESSAGE_RECALL -> msgHandler.handleMessageRecall(session, packet);
            case EventType.MESSAGE_REACT -> msgHandler.handleMessageReact(session, packet);
            case EventType.MESSAGE_READ -> msgHandler.handleMessageRead(session, packet);

            case EventType.TYPING_START, EventType.TYPING_STOP -> msgHandler.handleTyping(session, packet);

            case EventType.USER_SEARCH -> userHandler.handleUserSearch(session, packet);
            case EventType.USER_PROFILE_UPDATE -> userHandler.handleProfileUpdate(session, packet);

            case EventType.FRIEND_REQUEST -> userHandler.handleFriendRequest(session, packet);
            case EventType.FRIEND_ACCEPT -> userHandler.handleFriendAccept(session, packet);
            case EventType.FRIEND_REJECT -> userHandler.handleFriendReject(session, packet);
            case EventType.FRIEND_LIST -> userHandler.handleFriendList(session, packet);
            case EventType.USER_BLOCK -> userHandler.handleUserBlock(session, packet);

            case EventType.CALL_REQUEST, EventType.CALL_ACCEPT, EventType.CALL_REJECT,
                 EventType.CALL_END, EventType.CALL_MEDIA_STATE ->
                    callHandler.handleCall(session, packet);

            case EventType.ADMIN_STATS -> adminHandler.handleAdminStats(session, packet);
            case EventType.ADMIN_CLIENT_LIST -> adminHandler.handleAdminClientList(session, packet);
            case EventType.ADMIN_KICK -> adminHandler.handleAdminKick(session, packet);
            case EventType.ADMIN_BAN -> adminHandler.handleAdminBan(session, packet);

            default -> {
                LOGGER.warning("Không nhận diện được loại packet: " + type);
                session.sendPacket(Packet.error(type, reqId, "Unknown packet type: " + type));
            }
        }
    }
}

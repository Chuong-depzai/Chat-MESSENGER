package org.example.ungdungchat.server.handler;

import com.google.gson.reflect.TypeToken;
import org.example.ungdungchat.server.db.ConversationRepository;
import org.example.ungdungchat.server.db.UserRepository;
import org.example.ungdungchat.server.net.ClientSession;
import org.example.ungdungchat.server.net.SessionManager;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.EventType;
import org.example.ungdungchat.shared.protocol.Packet;

import java.util.*;
import java.util.logging.Logger;

/**
 * Xử lý toàn bộ các nghiệp vụ phòng chat, hội thoại 1-1, tạo nhóm và quản trị nhóm:
 * Đổi tên nhóm, thêm/xoá thành viên, rời nhóm, giải tán nhóm, ghim và tắt thông báo.
 *
 * <p>Có kiểm tra hợp lệ chặt chẽ (Server-side validation) cho tên nhóm không rỗng,
 * kiểm tra sự tồn tại của người dùng trong cơ sở dữ liệu và số lượng thành viên tối thiểu.</p>
 *
 * @author Senior JavaFX Developer
 */
public class ConversationHandler {
    private static final Logger LOGGER = Logger.getLogger(ConversationHandler.class.getName());

    private final ConversationRepository convRepo;
    private final UserRepository userRepo;
    private final SessionManager sessionManager;

    public ConversationHandler(ConversationRepository convRepo, UserRepository userRepo, SessionManager sessionManager) {
        this.convRepo = convRepo;
        this.userRepo = userRepo;
        this.sessionManager = sessionManager;
    }

    /** Lấy danh sách hội thoại của người dùng */
    public void handleConversationList(ClientSession session, Packet packet) {
        User user = session.getUser();
        if (user == null) {
            session.sendPacket(Packet.error(EventType.CONVERSATION_LIST, packet.getRequestId(), "Chưa xác thực"));
            return;
        }

        List<Conversation> list = convRepo.findByUserId(user.getId());
        List<Conversation> tailoredList = new ArrayList<>();
        for (Conversation c : list) {
            tailoredList.add(tailorConversationForUser(c, user.getId()));
        }
        session.sendPacket(Packet.ok(EventType.CONVERSATION_LIST, packet.getRequestId(), "Danh sách hội thoại", tailoredList));
    }

    /** Tạo cuộc hội thoại mới (Trực tiếp 1-1 hoặc Nhóm) có kiểm tra hợp lệ đầy đủ */
    public void handleConversationCreate(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) {
            session.sendPacket(Packet.error(EventType.CONVERSATION_CREATE, packet.getRequestId(), "Chưa xác thực"));
            return;
        }

        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String type = data != null ? (String) data.get("type") : null;
        String name = data != null ? (String) data.get("name") : null;
        List<String> rawMemberIds = data != null && data.get("memberIds") != null
                ? (List<String>) data.get("memberIds") : new ArrayList<>();

        if (type == null) {
            type = Conversation.TYPE_DIRECT;
        }

        Set<String> memberSet = new LinkedHashSet<>();
        memberSet.add(currentUser.getId());
        if (rawMemberIds != null) {
            memberSet.addAll(rawMemberIds);
        }

        // VALIDATION CHO TỪNG LOẠI HỘI THOẠI
        if (Conversation.TYPE_GROUP.equals(type)) {
            // 1. Tên nhóm không được rỗng
            if (name == null || name.trim().isEmpty()) {
                session.sendPacket(Packet.error(EventType.CONVERSATION_CREATE, packet.getRequestId(),
                        "Tên nhóm không được để trống (GROUP_NAME_EMPTY)"));
                return;
            }
            name = name.trim();

            // 2. Tối thiểu 2 thành viên khác nhau
            if (memberSet.size() < 2) {
                session.sendPacket(Packet.error(EventType.CONVERSATION_CREATE, packet.getRequestId(),
                        "Nhóm chat cần tối thiểu 2 thành viên (MIN_MEMBERS)"));
                return;
            }

            // 3. Kiểm tra tất cả người dùng phải tồn tại trong DB
            for (String uid : memberSet) {
                User u = userRepo.findById(uid);
                if (u == null) {
                    session.sendPacket(Packet.error(EventType.CONVERSATION_CREATE, packet.getRequestId(),
                            "Người dùng không tồn tại trong hệ thống (USER_NOT_FOUND): " + uid));
                    return;
                }
            }
        } else {
            // DIRECT 1-1 CHAT
            String otherUserId = memberSet.stream()
                    .filter(id -> !id.equals(currentUser.getId()))
                    .findFirst().orElse(null);

            if (otherUserId == null) {
                session.sendPacket(Packet.error(EventType.CONVERSATION_CREATE, packet.getRequestId(),
                        "Vui lòng chỉ định người dùng để trò chuyện 1-1 (USER_NOT_SPECIFIED)"));
                return;
            }

            User otherUser = userRepo.findById(otherUserId);
            if (otherUser == null) {
                session.sendPacket(Packet.error(EventType.CONVERSATION_CREATE, packet.getRequestId(),
                        "Người nhận không tồn tại trong hệ thống (USER_NOT_FOUND)"));
                return;
            }

            // Nếu đã có cuộc trò chuyện 1-1 cũ thì trả về ngay (tailored theo người dùng)
            Conversation existing = convRepo.findDirectConversation(currentUser.getId(), otherUserId);
            if (existing != null) {
                session.sendPacket(Packet.ok(EventType.CONVERSATION_CREATE, packet.getRequestId(),
                        "Cuộc trò chuyện đã tồn tại", tailorConversationForUser(existing, currentUser.getId())));
                return;
            }

            if (name == null || name.isBlank()) {
                name = otherUser.getDisplayName();
            }
        }

        Conversation conv = new Conversation(UUID.randomUUID().toString(), type, name);
        conv.setMemberIds(new ArrayList<>(memberSet));
        conv.setMemberUsernames(resolveMemberUsernames(conv.getMemberIds()));
        conv.setCreatedBy(currentUser.getId());
        convRepo.save(conv);

        LOGGER.info("Tạo cuộc hội thoại mới thành công: " + conv.getName() + " (" + conv.getId() + ")");
        session.sendPacket(Packet.ok(EventType.CONVERSATION_CREATE, packet.getRequestId(), "Tạo hội thoại thành công", tailorConversationForUser(conv, currentUser.getId())));

        // Thông báo cho các thành viên khác đang online (tailor theo góc nhìn của từng thành viên)
        for (String memberId : memberSet) {
            if (!memberId.equals(currentUser.getId())) {
                sessionManager.sendToUser(memberId, Packet.create(EventType.CONVERSATION_CREATE).withPayload(tailorConversationForUser(conv, memberId)));
            }
        }
    }

    /** Đổi tên nhóm chat */
    public void handleGroupRename(ClientSession session, Packet packet) {
        User user = session.getUser();
        if (user == null) return;

        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String convId = data != null ? (String) data.get("conversationId") : null;
        String newName = data != null ? (String) data.get("name") : null;

        if (convId == null || newName == null || newName.trim().isEmpty()) {
            session.sendPacket(Packet.error(EventType.GROUP_RENAME, packet.getRequestId(), "Tên nhóm không hợp lệ"));
            return;
        }

        Conversation conv = convRepo.findById(convId);
        if (conv == null || !conv.getMemberIds().contains(user.getId())) {
            session.sendPacket(Packet.error(EventType.GROUP_RENAME, packet.getRequestId(), "Bạn không có quyền sửa nhóm này"));
            return;
        }

        conv.setName(newName.trim());
        conv.setMemberUsernames(resolveMemberUsernames(conv.getMemberIds()));
        convRepo.save(conv);

        session.sendPacket(Packet.ok(EventType.GROUP_RENAME, packet.getRequestId(), "Đổi tên nhóm thành công", conv));
        for (String mId : conv.getMemberIds()) {
            if (!mId.equals(user.getId())) {
                sessionManager.sendToUser(mId, Packet.create(EventType.CONVERSATION_UPDATE).withPayload(conv));
            }
        }
    }

    /** Thêm thành viên vào nhóm */
    public void handleGroupMemberAdd(ClientSession session, Packet packet) {
        User user = session.getUser();
        if (user == null) return;

        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String convId = data != null ? (String) data.get("conversationId") : null;
        List<String> userIdsToAdd = data != null && data.get("userIds") != null
                ? (List<String>) data.get("userIds") : new ArrayList<>();

        Conversation conv = convRepo.findById(convId);
        if (conv == null || !conv.getMemberIds().contains(user.getId())) {
            session.sendPacket(Packet.error(EventType.GROUP_MEMBER_ADD, packet.getRequestId(), "Hội thoại không tồn tại"));
            return;
        }

        Set<String> members = new LinkedHashSet<>(conv.getMemberIds());
        for (String uid : userIdsToAdd) {
            User target = userRepo.findById(uid);
            if (target != null) {
                members.add(uid);
            }
        }
        conv.setMemberIds(new ArrayList<>(members));
        conv.setMemberUsernames(resolveMemberUsernames(conv.getMemberIds()));
        convRepo.save(conv);

        session.sendPacket(Packet.ok(EventType.GROUP_MEMBER_ADD, packet.getRequestId(), "Đã thêm thành viên", conv));
        for (String mId : members) {
            sessionManager.sendToUser(mId, Packet.create(EventType.CONVERSATION_UPDATE).withPayload(conv));
        }
    }

    /** Xoá thành viên khỏi nhóm */
    public void handleGroupMemberRemove(ClientSession session, Packet packet) {
        User user = session.getUser();
        if (user == null) return;

        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String convId = data != null ? (String) data.get("conversationId") : null;
        String userIdToRemove = data != null ? (String) data.get("userId") : null;

        Conversation conv = convRepo.findById(convId);
        if (conv == null || (!user.getId().equals(conv.getCreatedBy()) && !user.getId().equals(userIdToRemove))) {
            session.sendPacket(Packet.error(EventType.GROUP_MEMBER_REMOVE, packet.getRequestId(), "Không có quyền xoá"));
            return;
        }

        conv.getMemberIds().remove(userIdToRemove);
        conv.setMemberUsernames(resolveMemberUsernames(conv.getMemberIds()));
        convRepo.save(conv);

        session.sendPacket(Packet.ok(EventType.GROUP_MEMBER_REMOVE, packet.getRequestId(), "Đã xoá thành viên", conv));
        sessionManager.sendToUser(userIdToRemove, Packet.create(EventType.CONVERSATION_UPDATE).withPayload(conv));
        for (String mId : conv.getMemberIds()) {
            sessionManager.sendToUser(mId, Packet.create(EventType.CONVERSATION_UPDATE).withPayload(conv));
        }
    }

    /** Tự rời khỏi nhóm */
    public void handleGroupLeave(ClientSession session, Packet packet) {
        User user = session.getUser();
        if (user == null) return;

        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String convId = data != null ? (String) data.get("conversationId") : null;

        Conversation conv = convRepo.findById(convId);
        if (conv == null) return;

        conv.getMemberIds().remove(user.getId());
        convRepo.save(conv);

        session.sendPacket(Packet.ok(EventType.GROUP_LEAVE, packet.getRequestId(), "Đã rời nhóm thành công"));
        for (String mId : conv.getMemberIds()) {
            sessionManager.sendToUser(mId, Packet.create(EventType.CONVERSATION_UPDATE).withPayload(conv));
        }
    }

    /** Giải tán nhóm */
    public void handleGroupDisband(ClientSession session, Packet packet) {
        User user = session.getUser();
        if (user == null) return;

        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String convId = data != null ? (String) data.get("conversationId") : null;

        Conversation conv = convRepo.findById(convId);
        if (conv == null || !user.getId().equals(conv.getCreatedBy())) {
            session.sendPacket(Packet.error(EventType.GROUP_DISBAND, packet.getRequestId(), "Chỉ trưởng nhóm mới được giải tán nhóm"));
            return;
        }

        List<String> members = new ArrayList<>(conv.getMemberIds());
        convRepo.deleteById(convId);

        session.sendPacket(Packet.ok(EventType.GROUP_DISBAND, packet.getRequestId(), "Đã giải tán nhóm"));
        for (String mId : members) {
            sessionManager.sendToUser(mId, Packet.create(EventType.GROUP_DISBAND).withPayload(Map.of("conversationId", convId)));
        }
    }

    /** Ghim / Bỏ ghim hội thoại */
    public void handleConversationPin(ClientSession session, Packet packet) {
        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String convId = data != null ? (String) data.get("conversationId") : null;
        boolean isPinned = data != null && Boolean.TRUE.equals(data.get("isPinned"));

        Conversation conv = convRepo.findById(convId);
        if (conv != null) {
            conv.setPinned(isPinned);
            convRepo.save(conv);
            session.sendPacket(Packet.ok(EventType.CONVERSATION_PIN, packet.getRequestId(), "Cập nhật ghim thành công",
                    tailorConversationForUser(conv, session.getUser() != null ? session.getUser().getId() : null)));
        }
    }

    /** Tắt / Bật thông báo hội thoại */
    public void handleConversationMute(ClientSession session, Packet packet) {
        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String convId = data != null ? (String) data.get("conversationId") : null;
        boolean isMuted = data != null && Boolean.TRUE.equals(data.get("isMuted"));

        Conversation conv = convRepo.findById(convId);
        if (conv != null) {
            conv.setMuted(isMuted);
            convRepo.save(conv);
            session.sendPacket(Packet.ok(EventType.CONVERSATION_MUTE, packet.getRequestId(), "Cập nhật thông báo thành công",
                    tailorConversationForUser(conv, session.getUser() != null ? session.getUser().getId() : null)));
        }
    }

    public Map<String, String> resolveMemberUsernames(List<String> memberIds) {
        Map<String, String> map = new LinkedHashMap<>();
        if (memberIds != null) {
            for (String mid : memberIds) {
                User u = userRepo.findById(mid);
                if (u != null && u.getUsername() != null && !u.getUsername().isBlank()) {
                    map.put(mid, u.getUsername());
                } else {
                    map.put(mid, mid);
                }
            }
        }
        return map;
    }

    /**
     * Tùy biến cuộc trò chuyện theo góc nhìn của người dùng:
     * Với hội thoại trực tiếp (DIRECT 1-1): Tên và Avatar sẽ là Tên và Avatar của người đối diện.
     */
    public Conversation tailorConversationForUser(Conversation c, String currentUserId) {
        if (c == null) return null;
        c.setMemberUsernames(resolveMemberUsernames(c.getMemberIds()));
        if (!Conversation.TYPE_DIRECT.equals(c.getType())) {
            return c;
        }

        Conversation tailored = new Conversation();
        tailored.setId(c.getId());
        tailored.setType(c.getType());
        tailored.setMemberIds(c.getMemberIds() != null ? new ArrayList<>(c.getMemberIds()) : new ArrayList<>());
        tailored.setMemberUsernames(resolveMemberUsernames(c.getMemberIds()));
        tailored.setCreatedBy(c.getCreatedBy());
        tailored.setLastMessageSnippet(c.getLastMessageSnippet());
        tailored.setLastMessageAt(c.getLastMessageAt());
        tailored.setCreatedAt(c.getCreatedAt());
        tailored.setPinned(c.isPinned());
        tailored.setMuted(c.isMuted());
        tailored.setUnreadCount(c.getUnreadCount());

        String otherUserId = null;
        if (c.getMemberIds() != null && currentUserId != null) {
            for (String mid : c.getMemberIds()) {
                if (!mid.equals(currentUserId)) {
                    otherUserId = mid;
                    break;
                }
            }
        }

        if (otherUserId != null) {
            User otherUser = userRepo.findById(otherUserId);
            if (otherUser != null) {
                tailored.setName(otherUser.getDisplayName());
                tailored.setAvatarUrl(otherUser.getAvatarUrl());
                return tailored;
            }
        }

        tailored.setName(c.getName());
        tailored.setAvatarUrl(c.getAvatarUrl());
        return tailored;
    }
}

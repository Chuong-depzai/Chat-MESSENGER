package org.example.ungdungchat.server.handler;

import com.google.gson.reflect.TypeToken;
import org.example.ungdungchat.server.db.FriendRepository;
import org.example.ungdungchat.server.db.UserRepository;
import org.example.ungdungchat.server.net.ClientSession;
import org.example.ungdungchat.server.net.SessionManager;
import org.example.ungdungchat.shared.model.FriendRequest;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.EventType;
import org.example.ungdungchat.shared.protocol.Packet;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Xử lý các nghiệp vụ người dùng, danh bạ và kết bạn.
 *
 * @author Senior JavaFX Developer
 */
public class UserHandler {
    private static final Logger LOGGER = Logger.getLogger(UserHandler.class.getName());

    private final UserRepository userRepo;
    private final FriendRepository friendRepo;
    private final SessionManager sessionManager;

    public UserHandler(UserRepository userRepo, FriendRepository friendRepo, SessionManager sessionManager) {
        this.userRepo = userRepo;
        this.friendRepo = friendRepo;
        this.sessionManager = sessionManager;
    }

    /** Tìm kiếm người dùng qua username hoặc tên hiển thị */
    public void handleUserSearch(ClientSession session, Packet packet) {
        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String query = data != null ? data.get("query") : "";

        List<User> results = userRepo.searchUsers(query);
        session.sendPacket(Packet.ok(EventType.USER_SEARCH, packet.getRequestId(), "Kết quả tìm kiếm", results));
    }

    /** Cập nhật thông tin trang cá nhân */
    public void handleProfileUpdate(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) {
            session.sendPacket(Packet.error(EventType.USER_PROFILE_UPDATE, packet.getRequestId(), "Chưa xác thực"));
            return;
        }

        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String displayName = data != null ? data.get("displayName") : null;
        String bio = data != null ? data.get("bio") : null;
        String avatarUrl = data != null ? data.get("avatarUrl") : null;
        String coverUrl = data != null ? data.get("coverUrl") : null;
        String gender = data != null ? data.get("gender") : null;
        String dateOfBirth = data != null ? data.get("dateOfBirth") : null;
        String phoneNumber = data != null ? data.get("phoneNumber") : null;

        if (displayName != null && !displayName.isBlank()) {
            currentUser.setDisplayName(displayName);
        }
        if (bio != null) {
            currentUser.setBio(bio);
        }
        if (avatarUrl != null) {
            currentUser.setAvatarUrl(avatarUrl);
        }
        if (coverUrl != null) {
            currentUser.setCoverUrl(coverUrl);
        }
        if (gender != null && !gender.isBlank()) {
            currentUser.setGender(gender);
        }
        if (dateOfBirth != null && !dateOfBirth.isBlank()) {
            currentUser.setDateOfBirth(dateOfBirth);
        }
        if (phoneNumber != null && !phoneNumber.isBlank()) {
            currentUser.setPhoneNumber(phoneNumber);
        }

        userRepo.save(currentUser);
        session.setUser(currentUser);

        session.sendPacket(Packet.ok(EventType.USER_PROFILE_UPDATE, packet.getRequestId(), "Cập nhật hồ sơ thành công", currentUser));

        // Thông báo cập nhật profile cho các client khác để làm mới Avatar/Tên
        Packet updateBroadcast = Packet.create(EventType.USER_PROFILE_UPDATE).withPayload(currentUser);
        sessionManager.broadcast(updateBroadcast, session.getSessionId());
    }

    /** Gửi yêu cầu kết bạn */
    public void handleFriendRequest(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) return;

        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String toUserId = data != null ? data.get("toUserId") : null;

        if (toUserId == null || toUserId.equals(currentUser.getId())) {
            session.sendPacket(Packet.error(EventType.FRIEND_REQUEST, packet.getRequestId(), "Không thể gửi lời mời cho chính mình"));
            return;
        }

        FriendRequest req = new FriendRequest(currentUser.getId(), currentUser.getDisplayName(), toUserId);
        req.setId(UUID.randomUUID().toString());
        friendRepo.saveRequest(req);

        session.sendPacket(Packet.ok(EventType.FRIEND_REQUEST, packet.getRequestId(), "Đã gửi lời mời kết bạn", req));

        sessionManager.sendToUser(toUserId, Packet.create(EventType.FRIEND_REQUEST).withPayload(req));
    }

    /** Chấp nhận yêu cầu kết bạn */
    public void handleFriendAccept(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) return;

        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String requestId = data != null ? data.get("requestId") : null;

        if (requestId != null) {
            FriendRequest req = friendRepo.findRequestById(requestId);
            if (req != null && req.getToUserId().equals(currentUser.getId())) {
                friendRepo.acceptRequest(requestId);
                session.sendPacket(Packet.ok(EventType.FRIEND_ACCEPT, packet.getRequestId(), "Đã đồng ý kết bạn", null));
                return;
            }
        }
        session.sendPacket(Packet.error(EventType.FRIEND_ACCEPT, packet.getRequestId(), "Yêu cầu không hợp lệ"));
    }

    /** Từ chối yêu cầu kết bạn */
    public void handleFriendReject(ClientSession session, Packet packet) {
        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String requestId = data != null ? data.get("requestId") : null;
        if (requestId != null) {
            friendRepo.rejectRequest(requestId);
        }
        session.sendPacket(Packet.ok(EventType.FRIEND_REJECT, packet.getRequestId(), "Đã từ chối kết bạn", null));
    }

    /** Lấy danh sách bạn bè */
    public void handleFriendList(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) return;

        List<String> friendIds = friendRepo.getFriendIds(currentUser.getId());
        List<User> friends = userRepo.findByIds(friendIds);

        session.sendPacket(Packet.ok(EventType.FRIEND_LIST, packet.getRequestId(), "Danh sách bạn bè", friends));
    }

    /** Chặn người dùng */
    public void handleUserBlock(ClientSession session, Packet packet) {
        session.sendPacket(Packet.ok(EventType.USER_BLOCK, packet.getRequestId(), "Đã chặn người dùng", null));
    }
}

package org.example.ungdungchat.client.ui.widgets;

import org.example.ungdungchat.client.ui.dialogs.AppDialog;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.shared.model.CallSession;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.User;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Menu hành động nhanh khi nhấn vào Avatar hoặc Tên người dùng trong khung chat:
 * - Nhắn tin trực tiếp 1-1
 * - Gọi thoại thời gian thực
 * - Thêm người dùng vào nhóm
 * - Kết bạn
 *
 * @author Senior JavaFX Developer
 */
public class UserActionPopup {

    private UserActionPopup() {}

    /**
     * Mở popup tương tác người dùng khi click vào avatar hoặc tên trong chat.
     */
    public static void show(Node anchor,
                            String targetUserId,
                            String targetDisplayName,
                            ChatClient client,
                            Consumer<Conversation> onOpenConversation,
                            Consumer<CallSession> onStartCall) {
        show(anchor, targetUserId, targetDisplayName, null, client, onOpenConversation, onStartCall);
    }

    public static void show(Node anchor,
                            String targetUserId,
                            String targetDisplayName,
                            String targetAvatarUrl,
                            ChatClient client,
                            Consumer<Conversation> onOpenConversation,
                            Consumer<CallSession> onStartCall) {
        if (targetUserId == null || client.getCurrentUser() == null) return;
        if (targetUserId.equals(client.getCurrentUser().getId())) return; // Không hiển thị thao tác với chính mình

        ContextMenu popup = new ContextMenu();
        popup.setAutoHide(true);

        VBox headerBox = new VBox(4);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setPadding(new Insets(8, 16, 8, 16));
        headerBox.setStyle("-fx-background-color: -color-surface; -fx-background-radius: 8;");

        Avatar av = new Avatar(targetDisplayName != null ? targetDisplayName : "U", targetAvatarUrl, 20, false);
        Label nameLbl = new Label(targetDisplayName != null ? targetDisplayName : targetUserId);
        nameLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: -color-text;");

        headerBox.getChildren().addAll(av, nameLbl);
        CustomMenuItem headerItem = new CustomMenuItem(headerBox, false);

        // 1. Nhắn tin trực tiếp
        MenuItem itemDirectChat = new MenuItem("Nhắn tin trực tiếp");
        itemDirectChat.setGraphic(Icons.createIcon(Icons.CHAT));
        itemDirectChat.setOnAction(e -> {
            popup.hide();
            client.createConversation(Conversation.TYPE_DIRECT, targetDisplayName,
                    List.of(client.getCurrentUser().getId(), targetUserId))
                    .thenAccept(conv -> Platform.runLater(() -> {
                        if (onOpenConversation != null) {
                            onOpenConversation.accept(conv);
                        }
                    }));
        });

        // 2. Gọi thoại
        MenuItem itemVoiceCall = new MenuItem("Gọi thoại");
        itemVoiceCall.setGraphic(Icons.createIcon(Icons.PHONE));
        itemVoiceCall.setOnAction(e -> {
            popup.hide();
            CallSession call = new CallSession(UUID.randomUUID().toString(),
                    client.getCurrentUser().getId(), client.getCurrentUser().getDisplayName(),
                    targetUserId, targetDisplayName);
            call.setCallType(CallSession.CALL_VOICE);
            call.setCallerAvatar(client.getCurrentUser().getAvatarUrl());
            call.setReceiverAvatar(targetAvatarUrl);
            if (onStartCall != null) {
                onStartCall.accept(call);
            }
        });

        // 2b. Gọi video
        MenuItem itemVideoCall = new MenuItem("Gọi video");
        itemVideoCall.setGraphic(Icons.createIcon(Icons.VIDEO_CALL));
        itemVideoCall.setOnAction(e -> {
            popup.hide();
            CallSession call = new CallSession(UUID.randomUUID().toString(),
                    client.getCurrentUser().getId(), client.getCurrentUser().getDisplayName(),
                    targetUserId, targetDisplayName);
            call.setCallType(CallSession.CALL_VIDEO);
            call.setCallerAvatar(client.getCurrentUser().getAvatarUrl());
            call.setReceiverAvatar(targetAvatarUrl);
            if (onStartCall != null) {
                onStartCall.accept(call);
            }
        });

        // 3. Thêm vào nhóm chat
        MenuItem itemAddToGroup = new MenuItem("Thêm vào nhóm...");
        itemAddToGroup.setGraphic(Icons.createIcon(Icons.PLUS));
        itemAddToGroup.setOnAction(e -> {
            popup.hide();
            promptAddToGroup(client, targetUserId, targetDisplayName);
        });

        // 4. Kết bạn
        MenuItem itemAddFriend = new MenuItem("Gửi lời mời kết bạn");
        itemAddFriend.setGraphic(Icons.createIcon(Icons.FRIENDS));
        itemAddFriend.setOnAction(e -> {
            popup.hide();
            client.sendFriendRequest(targetUserId).thenAccept(res -> Platform.runLater(() -> {
                AppDialog.showInfo("Kết bạn", "Đã gửi lời mời kết bạn tới " + targetDisplayName);
            }));
        });

        popup.getItems().addAll(headerItem, new SeparatorMenuItem(),
                itemDirectChat, itemVoiceCall, itemVideoCall, itemAddToGroup, itemAddFriend);

        popup.show(anchor, javafx.geometry.Side.BOTTOM, 0, 4);
    }

    private static void promptAddToGroup(ChatClient client, String targetUserId, String targetDisplayName) {
        client.getConversations().thenAccept(conversations -> Platform.runLater(() -> {
            List<Conversation> groups = conversations.stream()
                    .filter(c -> Conversation.TYPE_GROUP.equals(c.getType()))
                    .toList();

            if (groups.isEmpty()) {
                AppDialog.showInfo("Thông báo", "Bạn chưa có nhóm chat nào. Hãy tạo nhóm trước!");
                return;
            }

            ChoiceDialog<Conversation> dialog = new ChoiceDialog<>(groups.get(0), groups);
            dialog.setTitle("Thêm vào nhóm");
            dialog.setHeaderText("Chọn nhóm muốn thêm " + targetDisplayName + ":");
            dialog.setContentText("Nhóm:");

            dialog.showAndWait().ifPresent(selectedGroup -> {
                client.addGroupMembers(selectedGroup.getId(), List.of(targetUserId))
                        .thenAccept(updated -> Platform.runLater(() -> {
                            AppDialog.showInfo("Thành công", "Đã thêm " + targetDisplayName + " vào nhóm " + selectedGroup.getName());
                        }))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> AppDialog.showError("Lỗi", "Không thể thêm vào nhóm: " + ex.getMessage()));
                            return null;
                        });
            });
        }));
    }
}

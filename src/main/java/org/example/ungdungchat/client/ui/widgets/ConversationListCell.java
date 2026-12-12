package org.example.ungdungchat.client.ui.widgets;

import org.example.ungdungchat.client.ui.widgets.Avatar;
import org.example.ungdungchat.client.ui.widgets.Icons;
import org.example.ungdungchat.client.ui.theme.TimeFormatter;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import org.example.ungdungchat.shared.model.Conversation;

import java.util.function.Consumer;

/**
 * Custom ListCell hiển thị một cuộc hội thoại trong danh sách theo phong cách Messenger Desktop.
 *
 * <p>Hiển thị Avatar với chấm online, tiêu đề in đậm khi có tin chưa đọc, icon Ghim,
 * tin nhắn cuối cùng thu gọn, nhãn thời gian tương đối (vừa xong, N phút...),
 * badge số tin chưa đọc và Menu ngữ cảnh (Ghim, Tắt thông báo, Đánh dấu chưa đọc, Xoá).</p>
 *
 * @author Senior JavaFX Developer
 */
public class ConversationListCell extends ListCell<Conversation> {

    private final Consumer<Conversation> onPinToggle;
    private final Consumer<Conversation> onMuteToggle;
    private final Consumer<Conversation> onMarkUnread;
    private final Consumer<Conversation> onDelete;

    public ConversationListCell(Consumer<Conversation> onPinToggle,
                                Consumer<Conversation> onMuteToggle,
                                Consumer<Conversation> onMarkUnread,
                                Consumer<Conversation> onDelete) {
        this.onPinToggle = onPinToggle;
        this.onMuteToggle = onMuteToggle;
        this.onMarkUnread = onMarkUnread;
        this.onDelete = onDelete;
    }

    @Override
    protected void updateItem(Conversation item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setGraphic(null);
            setText(null);
            setContextMenu(null);
        } else {
            HBox box = new HBox(10);
            box.setAlignment(Pos.CENTER_LEFT);
            box.setPadding(new Insets(6, 6, 6, 6));

            // Avatar 36px với ảnh đại diện và chấm online (mặc định cho direct chat)
            Avatar avatar = new Avatar(item.getName(), item.getAvatarUrl(), 18, Conversation.TYPE_DIRECT.equals(item.getType()));

            VBox textCol = new VBox(3);
            textCol.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(textCol, Priority.ALWAYS);

            // Dòng trên: [Ghim] [Tên phòng] [Spacer] [Thời gian]
            HBox titleRow = new HBox(4);
            titleRow.setAlignment(Pos.CENTER_LEFT);

            if (item.isPinned()) {
                SVGPath pinIcon = Icons.createIcon(Icons.PIN);
                pinIcon.setStyle("-fx-fill: -color-accent; -fx-scale-x: 0.75; -fx-scale-y: 0.75;");
                titleRow.getChildren().add(pinIcon);
            }

            Label nameLbl = new Label(item.getName() != null ? item.getName() : "Phòng chat");
            nameLbl.getStyleClass().add("cell-name");
            nameLbl.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(nameLbl, Priority.ALWAYS);
            if (item.getUnreadCount() > 0) {
                nameLbl.setStyle("-fx-font-weight: 800; -fx-text-fill: -color-text;");
            }

            Label timeLbl = new Label(TimeFormatter.formatShort(item.getLastMessageAt()));
            timeLbl.getStyleClass().add("cell-time");
            timeLbl.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);

            titleRow.getChildren().addAll(nameLbl, timeLbl);

            // Dòng dưới: [Snippet tin nhắn] [Icon Mute] [Badge chưa đọc]
            HBox bottomRow = new HBox(4);
            bottomRow.setAlignment(Pos.CENTER_LEFT);

            Label snippetLbl = new Label(item.getLastMessageSnippet() != null ? item.getLastMessageSnippet() : "Chưa có tin nhắn");
            snippetLbl.getStyleClass().add("cell-snippet");
            snippetLbl.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(snippetLbl, Priority.ALWAYS);
            if (item.getUnreadCount() > 0) {
                snippetLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-text;");
            }

            bottomRow.getChildren().add(snippetLbl);

            if (item.isMuted()) {
                SVGPath muteIcon = Icons.createIcon(Icons.BELL_OFF);
                muteIcon.setStyle("-fx-fill: -color-text-secondary; -fx-scale-x: 0.7; -fx-scale-y: 0.7;");
                bottomRow.getChildren().add(muteIcon);
            }

            if (item.getUnreadCount() > 0) {
                String badgeText = item.getUnreadCount() > 99 ? "99+" : String.valueOf(item.getUnreadCount());
                Label badge = new Label(badgeText);
                badge.getStyleClass().add("unread-badge");
                badge.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
                bottomRow.getChildren().add(badge);
            }

            textCol.getChildren().addAll(titleRow, bottomRow);
            box.getChildren().addAll(avatar, textCol);
            setGraphic(box);

            // Context Menu
            ContextMenu menu = new ContextMenu();

            MenuItem pinItem = new MenuItem(item.isPinned() ? "Bỏ ghim" : "Ghim lên đầu");
            pinItem.setGraphic(Icons.createIcon(Icons.PIN));
            pinItem.setOnAction(e -> { if (onPinToggle != null) onPinToggle.accept(item); });

            MenuItem muteItem = new MenuItem(item.isMuted() ? "Bật thông báo" : "Tắt thông báo");
            muteItem.setGraphic(Icons.createIcon(Icons.BELL_OFF));
            muteItem.setOnAction(e -> { if (onMuteToggle != null) onMuteToggle.accept(item); });

            MenuItem unreadItem = new MenuItem("Đánh dấu chưa đọc");
            unreadItem.setGraphic(Icons.createIcon(Icons.CHECK));
            unreadItem.setOnAction(e -> { if (onMarkUnread != null) onMarkUnread.accept(item); });

            MenuItem deleteItem = new MenuItem("Xoá cuộc trò chuyện");
            deleteItem.setGraphic(Icons.createIcon(Icons.TRASH));
            deleteItem.setOnAction(e -> { if (onDelete != null) onDelete.accept(item); });

            menu.getItems().addAll(pinItem, muteItem, unreadItem, new SeparatorMenuItem(), deleteItem);
            setContextMenu(menu);
        }
    }
}

package org.example.ungdungchat.client.ui.widgets;

import org.example.ungdungchat.client.ui.widgets.Avatar;
import org.example.ungdungchat.client.ui.widgets.EmojiText;
import org.example.ungdungchat.client.ui.widgets.Icons;
import org.example.ungdungchat.client.ui.widgets.UserActionPopup;
import org.example.ungdungchat.client.ui.dialogs.ImagePreviewDialog;
import org.example.ungdungchat.client.ui.theme.TimeFormatter;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.client.media.AudioPlayer;
import org.example.ungdungchat.shared.model.CallSession;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.Message;
import org.example.ungdungchat.shared.protocol.Protocol;

import java.awt.Desktop;
import java.io.File;
import java.time.Instant;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lớp dựng Bubble tin nhắn:
 * - Tin nhắn của tôi: hiển thị bên PHẢI.
 * - Tin nhắn của người khác: hiển thị bên TRÁI, click avatar/tên mở popup gọi thoại, chat 1-1, thêm vào nhóm.
 * - Hỗ trợ đầy đủ phân cụm, date separator, system notices, hover action bar, lightbox ảnh, file và voice bubble.
 *
 * @author Senior JavaFX Developer
 */
public class MessageBubble {

    public enum ClusterPosition {
        SINGLE, FIRST, MIDDLE, LAST
    }

    private static final String[] QUICK_REACTIONS = {"👍", "\u2764", "😂", "😮", "😢", "😡"};

    private MessageBubble() {}

    /**
     * Tạo hàng phân cách ngày (Hôm nay, Hôm qua, dd/MM/yyyy).
     */
    public static HBox createDateSeparator(Instant timestamp) {
        HBox box = new HBox(12);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10, 20, 10, 20));

        Separator leftLine = new Separator();
        HBox.setHgrow(leftLine, Priority.ALWAYS);
        leftLine.setStyle("-fx-opacity: 0.35;");

        Label label = new Label(TimeFormatter.formatDateSeparator(timestamp));
        label.setStyle("-fx-font-size: 11px; -fx-text-fill: -color-text-secondary; "
                + "-fx-background-color: -color-surface; -fx-padding: 3 12; "
                + "-fx-background-radius: 12px; -fx-font-weight: bold;");

        Separator rightLine = new Separator();
        HBox.setHgrow(rightLine, Priority.ALWAYS);
        rightLine.setStyle("-fx-opacity: 0.35;");

        box.getChildren().addAll(leftLine, label, rightLine);
        return box;
    }

    /**
     * Tạo thông báo hệ thống canh giữa.
     */
    public static HBox createSystemNotice(String noticeText) {
        HBox box = new HBox();
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(6, 16, 6, 16));

        Label label = new Label(noticeText);
        label.setStyle("-fx-font-size: 11px; -fx-font-style: italic; -fx-text-fill: -color-text-secondary; "
                + "-fx-background-color: -color-hover; -fx-padding: 4 14; -fx-background-radius: 12px;");

        box.getChildren().add(label);
        return box;
    }

    /**
     * Dựng hàng hiển thị tin nhắn:
     * isMine == true: hiển thị bên PHẢI.
     * isMine == false: hiển thị bên TRÁI (kèm avatar có thể bấm mở UserActionPopup).
     */
    public static HBox createRow(Message msg,
                                 boolean isMine,
                                 boolean isGroup,
                                 ClusterPosition clusterPos,
                                 AudioPlayer audioPlayer,
                                 ChatClient client,
                                 Consumer<Conversation> onOpenConversation,
                                 Consumer<CallSession> onStartCall,
                                 Runnable onReply,
                                 Consumer<String> onReact,
                                 Runnable onEdit,
                                 Runnable onRecall) {
        HBox row = new HBox(6);
        // Tin nhắn của tôi: bên PHẢI, tin nhắn người khác: bên TRÁI
        row.setAlignment(isMine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        row.setPadding(new Insets(clusterPos == ClusterPosition.MIDDLE ? 1 : 3, 16,
                clusterPos == ClusterPosition.MIDDLE ? 1 : 3, 16));

        // Cột avatar cho người khác (hiển thị bên trái)
        Region avatarSlot = null;
        if (!isMine) {
            if (clusterPos == ClusterPosition.LAST || clusterPos == ClusterPosition.SINGLE) {
                Avatar av = new Avatar(msg.getSenderName() != null ? msg.getSenderName() : "U",
                        msg.getSenderAvatar(), 14, false);
                av.setStyle("-fx-cursor: hand;");
                av.setOnMouseClicked(e -> {
                    UserActionPopup.show(av, msg.getSenderId(), msg.getSenderName(), msg.getSenderAvatar(), client, onOpenConversation, onStartCall);
                });
                avatarSlot = av;
            } else {
                Region spacer = new Region();
                spacer.setMinWidth(28);
                spacer.setMaxWidth(28);
                avatarSlot = spacer;
            }
        }

        // Khung nội dung chính của bubble
        VBox bubble = new VBox(3);
        bubble.setMaxWidth(480);

        boolean isOnlyEmoji = Message.TYPE_TEXT.equals(msg.getMessageType()) && EmojiText.isOnlyEmojis(msg.getContent());
        boolean isImageCard = Message.TYPE_IMAGE.equals(msg.getMessageType())
                && msg.getAttachmentUrl() != null && new File(msg.getAttachmentUrl()).exists();

        if (isOnlyEmoji) {
            bubble.getStyleClass().add("bubble-box-emoji-only");
            bubble.setStyle("-fx-background-color: transparent; -fx-padding: 2;");
        } else if (isImageCard) {
            bubble.getStyleClass().add("bubble-box-image-only");
            bubble.setStyle("-fx-background-color: transparent; -fx-padding: 2;");
        } else {
            // isMine bên phải dùng bubble-box-right (accent), !isMine bên trái dùng bubble-box-left (trắng/xám)
            bubble.getStyleClass().add(isMine ? "bubble-box-right" : "bubble-box-left");
            applyClusterRadius(bubble, isMine, clusterPos);
        }

        // Tên người gửi trong nhóm (bên trái, bấm vào mở menu hành động)
        if (!isMine && isGroup && (clusterPos == ClusterPosition.FIRST || clusterPos == ClusterPosition.SINGLE)) {
            Label senderLbl = new Label(msg.getSenderName() != null ? msg.getSenderName() : "");
            senderLbl.getStyleClass().add("bubble-sender-name");
            senderLbl.setStyle("-fx-cursor: hand; -fx-font-weight: bold;");
            senderLbl.setOnMouseClicked(e -> {
                UserActionPopup.show(senderLbl, msg.getSenderId(), msg.getSenderName(), msg.getSenderAvatar(), client, onOpenConversation, onStartCall);
            });
            bubble.getChildren().add(senderLbl);
        }

        // Khung trích dẫn tin nhắn đang trả lời
        if (msg.getReplyToContent() != null && !msg.getReplyToContent().isBlank()) {
            VBox replyBox = new VBox(2);
            replyBox.getStyleClass().add("bubble-reply-box");
            Label replySender = new Label("↩ " + (msg.getReplyToSender() != null ? msg.getReplyToSender() : ""));
            replySender.getStyleClass().add("bubble-reply-sender");
            Label replyContent = new Label(msg.getReplyToContent());
            replyContent.getStyleClass().add("bubble-reply-text");
            replyBox.getChildren().addAll(replySender, replyContent);
            bubble.getChildren().add(replyBox);
        }

        // Nội dung theo loại tin nhắn
        if (Message.TYPE_VOICE.equals(msg.getMessageType())) {
            HBox voiceCard = createVoiceCard(msg, audioPlayer, isMine);
            bubble.getChildren().add(voiceCard);
        } else if (Message.TYPE_IMAGE.equals(msg.getMessageType())) {
            Node imgCard = createImageCard(msg, isMine);
            bubble.getChildren().add(imgCard);
        } else if (Message.TYPE_FILE.equals(msg.getMessageType())) {
            HBox fileCard = createFileCard(msg, isMine);
            bubble.getChildren().add(fileCard);
        } else {
            Node textNode = EmojiText.createTextNode(msg.getContent(), isMine);
            bubble.getChildren().add(textNode);
        }

        // Dòng giờ & trạng thái
        if (clusterPos == ClusterPosition.LAST || clusterPos == ClusterPosition.SINGLE || isOnlyEmoji || isImageCard) {
            String timeStr = TimeFormatter.formatTime(msg.getCreatedAt());
            Label timeLbl = new Label(timeStr + statusMarker(msg, isMine));
            timeLbl.getStyleClass().add(isMine ? "bubble-time-right" : "bubble-time-left");
            if (isOnlyEmoji || isImageCard) {
                timeLbl.setStyle("-fx-text-fill: -color-text-secondary; -fx-font-size: 10px;");
            }
            bubble.getChildren().add(timeLbl);
        }

        // Huy hiệu Reactions
        if (msg.getReactions() != null && !msg.getReactions().isEmpty()) {
            StringBuilder sb = new StringBuilder();
            msg.getReactions().forEach((k, v) -> {
                if (v != null && !v.isEmpty()) {
                    String cleanK = EmojiText.cleanEmoji(k);
                    sb.append(cleanK).append(" ").append(v.size()).append(" ");
                }
            });
            if (!sb.toString().trim().isEmpty()) {
                Label rLbl = new Label(sb.toString().trim());
                rLbl.getStyleClass().add("reaction-badge");
                bubble.getChildren().add(rLbl);
            }
        }

        // Hover Action Bar
        HBox hoverBar = createHoverActionBar(msg, isMine, onReply, onReact, onEdit, onRecall);
        hoverBar.setVisible(false);
        hoverBar.setManaged(false);

        row.setOnMouseEntered(e -> {
            hoverBar.setVisible(true);
            hoverBar.setManaged(true);
        });
        row.setOnMouseExited(e -> {
            hoverBar.setVisible(false);
            hoverBar.setManaged(false);
        });

        // Context Menu chuột phải
        setupContextMenu(bubble, msg, isMine, onReply, onReact, onEdit, onRecall);

        // Ghép thứ tự các thành phần vào row
        if (isMine) {
            // Tôi: Bên phải -> hoverBar trước (ở bên trái bubble), rồi đến bubble
            row.getChildren().addAll(hoverBar, bubble);
        } else {
            // Người khác: Bên trái -> avatar trước (ở ngoài cùng bên trái), rồi đến bubble, rồi đến hoverBar
            if (avatarSlot != null) {
                row.getChildren().add(avatarSlot);
            }
            row.getChildren().add(bubble);
            row.getChildren().add(hoverBar);
        }

        return row;
    }

    private static void applyClusterRadius(VBox bubble, boolean isMine, ClusterPosition pos) {
        if (isMine) {
            // Tôi ở bên phải: đuôi bo nhỏ ở góc dưới-phải (18 18 4 18)
            switch (pos) {
                case FIRST -> bubble.setStyle("-fx-background-radius: 18 18 4 18;");
                case MIDDLE -> bubble.setStyle("-fx-background-radius: 18 4 4 18;");
                case LAST -> bubble.setStyle("-fx-background-radius: 18 4 18 18;");
                default -> bubble.setStyle("-fx-background-radius: 18 18 4 18;");
            }
        } else {
            // Người khác ở bên trái: đuôi bo nhỏ ở góc dưới-trái (18 18 18 4)
            switch (pos) {
                case FIRST -> bubble.setStyle("-fx-background-radius: 18 18 18 4;");
                case MIDDLE -> bubble.setStyle("-fx-background-radius: 4 18 18 4;");
                case LAST -> bubble.setStyle("-fx-background-radius: 4 18 18 18;");
                default -> bubble.setStyle("-fx-background-radius: 18 18 18 4;");
            }
        }
    }

    private static HBox createHoverActionBar(Message msg, boolean isMine,
                                             Runnable onReply, Consumer<String> onReact,
                                             Runnable onEdit, Runnable onRecall) {
        HBox bar = new HBox(2);
        bar.setAlignment(Pos.CENTER);
        bar.getStyleClass().add("hover-action-bar");
        bar.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        bar.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);

        for (String r : QUICK_REACTIONS) {
            String cleanR = EmojiText.cleanEmoji(r);
            Button btn = new Button(cleanR);
            btn.getStyleClass().add("hover-action-btn");
            btn.setMinSize(javafx.scene.layout.Region.USE_PREF_SIZE, javafx.scene.layout.Region.USE_PREF_SIZE);
            btn.setOnAction(e -> {
                if (onReact != null) onReact.accept(cleanR);
            });
            bar.getChildren().add(btn);
        }

        Button btnReply = new Button();
        btnReply.setGraphic(Icons.createIcon(Icons.REPLY, 14));
        btnReply.getStyleClass().add("hover-action-btn");
        btnReply.setMinSize(javafx.scene.layout.Region.USE_PREF_SIZE, javafx.scene.layout.Region.USE_PREF_SIZE);
        btnReply.setTooltip(new Tooltip("Trả lời tin nhắn"));
        btnReply.setOnAction(e -> {
            if (onReply != null) onReply.run();
        });
        bar.getChildren().add(btnReply);

        Button btnCopy = new Button();
        btnCopy.setGraphic(Icons.createIcon(Icons.COPY, 14));
        btnCopy.getStyleClass().add("hover-action-btn");
        btnCopy.setMinSize(javafx.scene.layout.Region.USE_PREF_SIZE, javafx.scene.layout.Region.USE_PREF_SIZE);
        btnCopy.setTooltip(new Tooltip("Sao chép văn bản"));
        btnCopy.setOnAction(e -> {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            ClipboardContent content = new ClipboardContent();
            content.putString(msg.getContent() != null ? msg.getContent() : "");
            clipboard.setContent(content);
        });
        bar.getChildren().add(btnCopy);

        return bar;
    }

    private static void setupContextMenu(VBox bubble, Message msg, boolean isMine,
                                         Runnable onReply, Consumer<String> onReact,
                                         Runnable onEdit, Runnable onRecall) {
        ContextMenu menu = new ContextMenu();

        MenuItem itemReply = new MenuItem("Trả lời");
        itemReply.setGraphic(Icons.createIcon(Icons.REPLY, 14));
        itemReply.setOnAction(e -> { if (onReply != null) onReply.run(); });

        MenuItem itemCopy = new MenuItem("Sao chép");
        itemCopy.setGraphic(Icons.createIcon(Icons.COPY, 14));
        itemCopy.setOnAction(e -> {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            ClipboardContent content = new ClipboardContent();
            content.putString(msg.getContent() != null ? msg.getContent() : "");
            clipboard.setContent(content);
        });

        menu.getItems().addAll(itemReply, itemCopy);

        Menu menuReact = new Menu("Bày tỏ cảm xúc");
        for (String r : QUICK_REACTIONS) {
            String cleanR = EmojiText.cleanEmoji(r);
            MenuItem ri = new MenuItem(cleanR);
            ri.setOnAction(e -> { if (onReact != null) onReact.accept(cleanR); });
            menuReact.getItems().add(ri);
        }
        menu.getItems().add(menuReact);

        if (isMine) {
            MenuItem itemEdit = new MenuItem("Chỉnh sửa");
            itemEdit.setGraphic(Icons.createIcon(Icons.EDIT));
            itemEdit.setOnAction(e -> { if (onEdit != null) onEdit.run(); });

            MenuItem itemRecall = new MenuItem("Thu hồi");
            itemRecall.setGraphic(Icons.createIcon(Icons.TRASH));
            itemRecall.setOnAction(e -> { if (onRecall != null) onRecall.run(); });

            menu.getItems().addAll(new SeparatorMenuItem(), itemEdit, itemRecall);
        }

        bubble.setOnContextMenuRequested(e -> menu.show(bubble, e.getScreenX(), e.getScreenY()));
    }

    private static Node createImageCard(Message msg, boolean isMine) {
        if (msg.getAttachmentUrl() != null) {
            File file = new File(msg.getAttachmentUrl());
            if (file.exists()) {
                double targetWidth = 260;
                Image img = new Image(file.toURI().toString(), 400, 0, true, true);
                ImageView imgView = new ImageView(img);
                imgView.setPreserveRatio(true);
                imgView.setFitWidth(targetWidth);

                Rectangle clip = new Rectangle();
                clip.setArcWidth(16);
                clip.setArcHeight(16);

                imgView.layoutBoundsProperty().addListener((obs, oldVal, newVal) -> {
                    if (newVal != null && newVal.getWidth() > 0 && newVal.getHeight() > 0) {
                        clip.setWidth(newVal.getWidth());
                        clip.setHeight(newVal.getHeight());
                    }
                });

                if (img.getWidth() > 0 && img.getHeight() > 0) {
                    clip.setWidth(targetWidth);
                    clip.setHeight(targetWidth * (img.getHeight() / img.getWidth()));
                } else {
                    clip.setWidth(targetWidth);
                    clip.setHeight(180);
                }
                imgView.setClip(clip);

                imgView.setStyle("-fx-cursor: hand;");
                imgView.setOnMouseClicked(e -> ImagePreviewDialog.show(file, msg.getAttachmentName()));

                return imgView;
            }
        }
        return createFileCard(msg, isMine);
    }

    private static HBox createFileCard(Message msg, boolean isMine) {
        HBox card = new HBox(10);
        card.getStyleClass().add("attachment-card");
        card.setAlignment(Pos.CENTER_LEFT);

        String ext = getFileExtension(msg.getAttachmentName());
        SVGPath icon = Icons.createIcon(Icons.FILE_TEXT);
        if (isMine) {
            icon.setStyle("-fx-fill: -color-bubble-out-text;");
        } else {
            if ("pdf".equalsIgnoreCase(ext)) {
                icon.setStyle("-fx-fill: #E53935;");
            } else if ("zip".equalsIgnoreCase(ext) || "rar".equalsIgnoreCase(ext) || "7z".equalsIgnoreCase(ext)) {
                icon.setStyle("-fx-fill: #FB8C00;");
            } else if ("doc".equalsIgnoreCase(ext) || "docx".equalsIgnoreCase(ext)) {
                icon.setStyle("-fx-fill: #1E88E5;");
            } else {
                icon.setStyle("-fx-fill: -color-accent;");
            }
        }

        VBox meta = new VBox(2);
        Label name = new Label(msg.getAttachmentName() != null ? msg.getAttachmentName() : "Tệp tin");
        name.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: " + (isMine ? "-color-bubble-out-text;" : "-color-text;"));
        Label size = new Label(Protocol.formatSize(msg.getAttachmentSize()));
        size.setStyle("-fx-font-size: 10px; -fx-text-fill: " + (isMine ? "-color-bubble-out-subtext;" : "-color-text-secondary;"));
        meta.getChildren().addAll(name, size);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnDownload = new Button();
        btnDownload.getStyleClass().add("btn-download-file");
        SVGPath downloadIcon = Icons.createIcon(Icons.DOWNLOAD);
        if (isMine) downloadIcon.setStyle("-fx-fill: -color-bubble-out-text;");
        btnDownload.setGraphic(downloadIcon);
        btnDownload.setTooltip(new Tooltip("Mở tệp"));
        btnDownload.setOnAction(e -> {
            if (msg.getAttachmentUrl() != null) {
                try {
                    File f = new File(msg.getAttachmentUrl());
                    if (f.exists() && Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(f);
                    }
                } catch (Exception ignored) {}
            }
        });

        card.getChildren().addAll(icon, meta, spacer, btnDownload);
        return card;
    }

    private static HBox createVoiceCard(Message msg, AudioPlayer audioPlayer, boolean isMine) {
        File f = msg.getAttachmentUrl() != null ? new File(msg.getAttachmentUrl()) : null;
        int durationSec = 15;
        if (msg.getAttachmentSize() > 0) {
            durationSec = Math.max(1, (int) (msg.getAttachmentSize() / 32000));
        }
        return new VoiceBubble(f, durationSec, audioPlayer, isMine);
    }

    private static String getFileExtension(String name) {
        if (name == null || !name.contains(".")) return "";
        return name.substring(name.lastIndexOf(".") + 1);
    }

    private static String statusMarker(Message message, boolean isMine) {
        if (!isMine) return "";
        if (Message.STATUS_SENDING.equals(message.getStatus())) return " …";
        if (Message.STATUS_FAILED.equals(message.getStatus())) return " !";
        return Message.STATUS_SEEN.equals(message.getStatus()) ? " ✓✓" : " ✓";
    }
}

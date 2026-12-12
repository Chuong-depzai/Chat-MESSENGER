package org.example.ungdungchat.client.ui.widgets;

import org.example.ungdungchat.client.ui.widgets.Avatar;
import org.example.ungdungchat.client.ui.widgets.Icons;
import org.example.ungdungchat.client.ui.dialogs.AppDialog;
import org.example.ungdungchat.client.ui.dialogs.ImagePreviewDialog;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.client.media.AudioPlayer;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.Message;
import org.example.ungdungchat.shared.model.User;

import java.awt.Desktop;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;

/**
 * Cột thông tin chi tiết hội thoại bên phải (InfoPanel) theo chuẩn Messenger/Telegram Desktop.
 *
 * <p>Hiển thị Avatar lớn, quản lý tệp phương tiện chia sẻ (Ảnh / File / Voice),
 * danh sách thành viên nhóm, các quyền quản trị (đổi tên, thêm/xoá thành viên)
 * và các hành động rời nhóm / giải tán nhóm / xoá đoạn chat.</p>
 *
 * @author Senior JavaFX Developer
 */
public class InfoPanel extends VBox {

    private final ChatClient client;
    private final Conversation conversation;
    private final List<Message> messages;
    private final AudioPlayer audioPlayer;
    private final Runnable onCloseCallback;
    private final Consumer<Conversation> onConversationUpdatedCallback;
    private final Runnable onConversationDeletedCallback;

    public InfoPanel(ChatClient client,
                     Conversation conversation,
                     List<Message> messages,
                     AudioPlayer audioPlayer,
                     Runnable onCloseCallback,
                     Consumer<Conversation> onConversationUpdatedCallback,
                     Runnable onConversationDeletedCallback) {
        super(14);
        this.client = client;
        this.conversation = conversation;
        this.messages = messages;
        this.audioPlayer = audioPlayer;
        this.onCloseCallback = onCloseCallback;
        this.onConversationUpdatedCallback = onConversationUpdatedCallback;
        this.onConversationDeletedCallback = onConversationDeletedCallback;

        setPrefWidth(275);
        setMinWidth(250);
        setMaxWidth(300);
        setPadding(new Insets(16));
        setSpacing(10);
        getStyleClass().add("info-panel");

        buildUI();
    }

    private void buildUI() {
        getChildren().clear();

        // 1. Header với nút đóng (cố định trên cùng)
        HBox topBar = new HBox(8);
        topBar.setAlignment(Pos.CENTER_LEFT);
        Label lblHeader = new Label("Thông tin đoạn chat");
        lblHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: -color-text;");

        Region spacerTop = new Region();
        HBox.setHgrow(spacerTop, Priority.ALWAYS);

        Button btnClose = new Button();
        btnClose.getStyleClass().add("btn-icon-round");
        btnClose.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        btnClose.setGraphic(Icons.createIcon(Icons.CLOSE, 16));
        btnClose.setOnAction(e -> {
            if (onCloseCallback != null) onCloseCallback.run();
        });

        topBar.getChildren().addAll(lblHeader, spacerTop, btnClose);
        getChildren().add(topBar);

        VBox bodyBox = new VBox(12);
        bodyBox.setPadding(new Insets(2, 2, 8, 0));

        // 2. Avatar lớn + Tên hội thoại + Trạng thái
        VBox profileBox = new VBox(8);
        profileBox.setAlignment(Pos.CENTER);
        profileBox.setPadding(new Insets(8, 0, 8, 0));

        Avatar bigAvatar = new Avatar(conversation.getName(), conversation.getAvatarUrl(), 36, Conversation.TYPE_DIRECT.equals(conversation.getType()));
        Label lblName = new Label(conversation.getName() != null ? conversation.getName() : "Hội thoại");
        lblName.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: -color-text;");
        lblName.setWrapText(true);
        lblName.setAlignment(Pos.CENTER);

        String statusStr = Conversation.TYPE_DIRECT.equals(conversation.getType()) ? "Đang hoạt động"
                : (conversation.getMemberIds() != null ? conversation.getMemberIds().size() : 1) + " thành viên";
        Label lblStatus = new Label(statusStr);
        lblStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-text-secondary;");

        profileBox.getChildren().addAll(bigAvatar, lblName, lblStatus);
        bodyBox.getChildren().add(profileBox);

        // 3. Phương tiện đã chia sẻ (Pill Tabs thay thế TabPane mặc định)
        Label lblMediaTitle = new Label("Phương tiện đã chia sẻ");
        lblMediaTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: -color-text;");

        HBox mediaPillBar = new HBox(4);
        mediaPillBar.getStyleClass().add("dialog-pill-tabs");
        mediaPillBar.setAlignment(Pos.CENTER);

        Button btnTabImages = new Button("Ảnh");
        btnTabImages.getStyleClass().addAll("dialog-pill-tab", "dialog-pill-tab-active");
        btnTabImages.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnTabImages, Priority.ALWAYS);

        Button btnTabFiles = new Button("Tệp");
        btnTabFiles.getStyleClass().add("dialog-pill-tab");
        btnTabFiles.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnTabFiles, Priority.ALWAYS);

        mediaPillBar.getChildren().addAll(btnTabImages, btnTabFiles);

        FlowPane flowImages = new FlowPane(6, 6);
        flowImages.setPadding(new Insets(8));
        for (Message m : messages) {
            if (Message.TYPE_IMAGE.equals(m.getMessageType()) && m.getAttachmentUrl() != null) {
                File imgFile = new File(m.getAttachmentUrl());
                if (imgFile.exists()) {
                    Image thumb = new Image(imgFile.toURI().toString(), 60, 60, true, true);
                    ImageView iv = new ImageView(thumb);
                    iv.setFitWidth(60);
                    iv.setFitHeight(60);
                    Rectangle clip = new Rectangle(60, 60);
                    clip.setArcWidth(8);
                    clip.setArcHeight(8);
                    iv.setClip(clip);
                    iv.setStyle("-fx-cursor: hand;");
                    iv.setOnMouseClicked(e -> ImagePreviewDialog.show(imgFile, m.getAttachmentName()));
                    flowImages.getChildren().add(iv);
                }
            }
        }
        if (flowImages.getChildren().isEmpty()) {
            Label emptyImg = new Label("Chưa có ảnh nào");
            emptyImg.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-text-secondary;");
            flowImages.getChildren().add(emptyImg);
        }
        ScrollPane scrollImages = new ScrollPane(flowImages);
        scrollImages.setFitToWidth(true);
        scrollImages.setPrefHeight(120);
        scrollImages.setStyle("-fx-background-color: -color-card-bg; -fx-background: -color-card-bg; -fx-border-color: -color-divider; -fx-border-radius: 10; -fx-background-radius: 10;");

        VBox boxFiles = new VBox(6);
        boxFiles.setPadding(new Insets(8));
        for (Message m : messages) {
            if (Message.TYPE_FILE.equals(m.getMessageType())) {
                HBox row = new HBox(6);
                row.setAlignment(Pos.CENTER_LEFT);
                SVGPath ic = Icons.createIcon(Icons.FILE_TEXT);
                Label fn = new Label(m.getAttachmentName() != null ? m.getAttachmentName() : "Tệp tin");
                fn.setStyle("-fx-font-size: 11px; -fx-text-fill: -color-text;");
                fn.setMaxWidth(150);
                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);
                Button btnDown = new Button();
                btnDown.setGraphic(Icons.createIcon(Icons.DOWNLOAD, 14));
                btnDown.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 2;");
                btnDown.setOnAction(e -> {
                    if (m.getAttachmentUrl() != null) {
                        try {
                            File f = new File(m.getAttachmentUrl());
                            if (f.exists() && Desktop.isDesktopSupported()) Desktop.getDesktop().open(f);
                        } catch (Exception ignored) {}
                    }
                });
                row.getChildren().addAll(ic, fn, sp, btnDown);
                boxFiles.getChildren().add(row);
            }
        }
        if (boxFiles.getChildren().isEmpty()) {
            Label emptyFiles = new Label("Chưa có tệp nào");
            emptyFiles.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-text-secondary;");
            boxFiles.getChildren().add(emptyFiles);
        }
        ScrollPane scrollFiles = new ScrollPane(boxFiles);
        scrollFiles.setFitToWidth(true);
        scrollFiles.setPrefHeight(120);
        scrollFiles.setStyle("-fx-background-color: -color-card-bg; -fx-background: -color-card-bg; -fx-border-color: -color-divider; -fx-border-radius: 10; -fx-background-radius: 10;");
        scrollFiles.setVisible(false);
        scrollFiles.setManaged(false);

        btnTabImages.setOnAction(e -> {
            btnTabImages.getStyleClass().add("dialog-pill-tab-active");
            btnTabFiles.getStyleClass().remove("dialog-pill-tab-active");
            scrollImages.setVisible(true);
            scrollImages.setManaged(true);
            scrollFiles.setVisible(false);
            scrollFiles.setManaged(false);
        });
        btnTabFiles.setOnAction(e -> {
            btnTabFiles.getStyleClass().add("dialog-pill-tab-active");
            btnTabImages.getStyleClass().remove("dialog-pill-tab-active");
            scrollFiles.setVisible(true);
            scrollFiles.setManaged(true);
            scrollImages.setVisible(false);
            scrollImages.setManaged(false);
        });

        StackPane mediaContent = new StackPane(scrollImages, scrollFiles);
        bodyBox.getChildren().addAll(lblMediaTitle, mediaPillBar, mediaContent);

        // 4. Nếu là nhóm: hiển thị danh sách thành viên và hành động quản trị
        if (Conversation.TYPE_GROUP.equals(conversation.getType())) {
            boolean isCreator = client.getCurrentUser() != null && client.getCurrentUser().getId().equals(conversation.getCreatedBy());

            HBox memberHeader = new HBox(6);
            memberHeader.setAlignment(Pos.CENTER_LEFT);
            Label lblMembers = new Label("Thành viên nhóm");
            lblMembers.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: -color-text;");

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);

            Button btnAddMember = new Button("+ Thêm");
            btnAddMember.getStyleClass().add("btn-secondary");
            btnAddMember.setStyle("-fx-font-size: 11px; -fx-padding: 2 8;");
            btnAddMember.setOnAction(e -> onPromptAddMember());

            memberHeader.getChildren().addAll(lblMembers, sp, btnAddMember);
            bodyBox.getChildren().add(memberHeader);

            VBox boxMemberList = new VBox(6);
            for (String mId : conversation.getMemberIds()) {
                HBox mRow = new HBox(8);
                mRow.setAlignment(Pos.CENTER_LEFT);

                String username = conversation.getMemberUsername(mId);
                if (username == null || username.equals(mId)) {
                    username = client.getUsernameById(mId);
                }
                if ((username == null || username.isBlank() || username.equals(mId)) && client.getCurrentUser() != null && mId.equals(client.getCurrentUser().getId())) {
                    username = client.getCurrentUser().getUsername();
                }
                if (username == null || username.isBlank()) {
                    username = mId;
                }

                Avatar mAv = new Avatar(username, 12, false);
                String displayName = mId.equals(conversation.getCreatedBy())
                        ? "Trưởng nhóm (" + username + ")"
                        : username;
                Label mName = new Label(displayName);
                mName.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-text;");

                Region spacerM = new Region();
                HBox.setHgrow(spacerM, Priority.ALWAYS);

                mRow.getChildren().addAll(mAv, mName, spacerM);

                if (isCreator && !mId.equals(client.getCurrentUser().getId())) {
                    Button btnKick = new Button("Xoá");
                    btnKick.setStyle("-fx-text-fill: -color-danger; -fx-background-color: transparent; -fx-font-size: 10px; -fx-cursor: hand;");
                    btnKick.setOnAction(e -> {
                        if (AppDialog.showConfirm("Xoá thành viên", "Xoá thành viên này khỏi nhóm?")) {
                            client.removeGroupMember(conversation.getId(), mId)
                                    .thenAccept(updated -> Platform.runLater(() -> {
                                        if (onConversationUpdatedCallback != null) onConversationUpdatedCallback.accept(updated);
                                    }));
                        }
                    });
                    mRow.getChildren().add(btnKick);
                }
                boxMemberList.getChildren().add(mRow);
            }
            bodyBox.getChildren().add(boxMemberList);

            // Nút Đổi tên nhóm
            Button btnRename = new Button("Đổi tên nhóm");
            btnRename.getStyleClass().add("btn-secondary");
            btnRename.setMaxWidth(Double.MAX_VALUE);
            btnRename.setOnAction(e -> onPromptRenameGroup());
            bodyBox.getChildren().add(btnRename);
        }

        // 5. Các hành động nguy hiểm (Màu đỏ)
        VBox dangerBox = new VBox(8);
        dangerBox.setPadding(new Insets(6, 0, 0, 0));
        if (Conversation.TYPE_GROUP.equals(conversation.getType())) {
            Button btnLeave = new Button("Rời khỏi nhóm");
            btnLeave.setStyle("-fx-background-color: transparent; -fx-border-color: -color-danger; -fx-border-radius: 10; -fx-text-fill: -color-danger; -fx-font-weight: bold; -fx-padding: 7 12; -fx-cursor: hand;");
            btnLeave.setMaxWidth(Double.MAX_VALUE);
            btnLeave.setOnAction(e -> {
                if (AppDialog.showConfirm("Rời nhóm", "Bạn có chắc chắn muốn rời khỏi nhóm này?")) {
                    client.leaveGroup(conversation.getId()).thenAccept(p -> Platform.runLater(() -> {
                        if (onConversationDeletedCallback != null) onConversationDeletedCallback.run();
                    }));
                }
            });
            dangerBox.getChildren().add(btnLeave);
        }

        Button btnDeleteConv = new Button("Xoá cuộc trò chuyện");
        btnDeleteConv.setStyle("-fx-background-color: transparent; -fx-border-color: -color-danger; -fx-border-radius: 10; -fx-text-fill: -color-danger; -fx-font-weight: bold; -fx-padding: 7 12; -fx-cursor: hand;");
        btnDeleteConv.setMaxWidth(Double.MAX_VALUE);
        btnDeleteConv.setOnAction(e -> {
            if (AppDialog.showConfirm("Xoá trò chuyện", "Bạn có chắc chắn muốn xoá toàn bộ cuộc trò chuyện này?")) {
                if (onConversationDeletedCallback != null) onConversationDeletedCallback.run();
            }
        });
        dangerBox.getChildren().add(btnDeleteConv);

        bodyBox.getChildren().add(dangerBox);

        ScrollPane bodyScroll = new ScrollPane(bodyBox);
        bodyScroll.setFitToWidth(true);
        bodyScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bodyScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
        VBox.setVgrow(bodyScroll, Priority.ALWAYS);
        getChildren().add(bodyScroll);
    }

    private void onPromptRenameGroup() {
        AppDialog.showTextInput("Đổi tên nhóm", "Nhập tên mới cho nhóm:", conversation.getName())
                .ifPresent(newName -> {
                    if (!newName.trim().isEmpty()) {
                        client.renameGroup(conversation.getId(), newName.trim())
                                .thenAccept(updated -> Platform.runLater(() -> {
                                    conversation.setName(newName.trim());
                                    buildUI();
                                    if (onConversationUpdatedCallback != null) onConversationUpdatedCallback.accept(updated);
                                }));
                    }
                });
    }

    private void onPromptAddMember() {
        AppDialog.showTextInput("Thêm thành viên", "Nhập username người dùng cần thêm:", "")
                .ifPresent(username -> {
                    if (!username.trim().isEmpty()) {
                        client.searchUsers(username.trim()).thenAccept(users -> Platform.runLater(() -> {
                            if (!users.isEmpty()) {
                                User target = users.get(0);
                                client.addGroupMembers(conversation.getId(), List.of(target.getId()))
                                        .thenAccept(updated -> Platform.runLater(() -> {
                                            client.cacheUsername(target.getId(), target.getUsername());
                                            conversation.getMemberIds().add(target.getId());
                                            conversation.getMemberUsernames().put(target.getId(), target.getUsername());
                                            buildUI();
                                            if (onConversationUpdatedCallback != null) onConversationUpdatedCallback.accept(updated);
                                        }));
                            } else {
                                AppDialog.showError("Không tìm thấy", "Không tìm thấy người dùng có tên: " + username);
                            }
                        }));
                    }
                });
    }
}

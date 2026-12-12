/*
 * From Uiverse.io by Cobp - https://uiverse.io/cowardly-goat-90
 * MIT License, Copyright (c) Cobp (Fabio Cobb)
 *
 * From Uiverse.io by KSAplay - https://uiverse.io/KSAplay/angry-wasp-95
 * MIT License, Copyright (c) KSAplay (Kenny)
 */
package org.example.ungdungchat.client.ui;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.client.net.ClientListener;
import org.example.ungdungchat.client.media.AudioPlayer;
import org.example.ungdungchat.client.media.AudioRecorder;
import org.example.ungdungchat.client.ui.theme.NotificationService;
import org.example.ungdungchat.client.ui.widgets.*;
import org.example.ungdungchat.client.ui.dialogs.*;
import org.example.ungdungchat.client.ui.theme.*;
import org.example.ungdungchat.shared.model.CallSession;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.FriendRequest;
import org.example.ungdungchat.shared.model.Message;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.EventType;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller chính điều phối toàn bộ giao diện Messenger Desktop Client.
 *
 * <p>Quản lý danh sách hội thoại có Ghim/Mute/Chưa đọc, luồng tin nhắn phân cụm (clustering),
 * date separator, thanh soạn thảo composer tự giãn độ cao, popup emoji có tab,
 * thanh ghi âm thoại thời gian thực và cuộc gọi thoại TCP.</p>
 *
 * @author Senior JavaFX Developer
 */
public class ChatController implements ClientListener {
    private static final Logger LOGGER = Logger.getLogger(ChatController.class.getName());

    @FXML private BorderPane rootPane;
    @FXML private Button btnMyProfile;
    @FXML private Label lblMyAvatarInitial;

    // Thanh điều hướng trái
    @FXML private Button navBtnChats;
    @FXML private Button navBtnFriends;
    @FXML private TorchToggle torchToggle;

    // Cột danh sách hội thoại
    @FXML private Label lblMasterTitle;
    @FXML private TextField txtSearch;
    @FXML private Button filterAll;
    @FXML private Button filterUnread;
    @FXML private Button filterGroups;
    @FXML private ListView<Conversation> listConversations;

    // Cột khung chat chính
    @FXML private BorderPane chatPane;
    @FXML private Label lblChatHeaderAvatar;
    @FXML private Region dotChatHeaderOnline;
    @FXML private Label lblChatHeaderTitle;
    @FXML private Label lblChatHeaderStatus;
    @FXML private Button btnAddUserToGroup;
    @FXML private Button btnVoiceCall;
    @FXML private Button btnVideoCall;

    @FXML private StackPane stackChatCenter;
    @FXML private ScrollPane scrollMessages;
    @FXML private VBox boxMessages;
    @FXML private Button btnLoadMore;
    @FXML private Button btnScrollToBottom;
    @FXML private VoiceOrbPanel voiceOrbPanel;

    @FXML private Label lblTypingIndicator;
    @FXML private HBox barReplyPreview;
    @FXML private Label lblReplyTargetText;

    @FXML private StackPane paneVoiceRecord;
    @FXML private HBox boxNormalComposer;
    @FXML private HBox boxIdleActions;
    @FXML private Button btnPlusAction;
    @FXML private TextArea txtComposer;
    @FXML private Button btnVoiceRecord;
    @FXML private Button btnSend;

    private final AudioRecorder audioRecorder = new AudioRecorder();
    private final AudioPlayer audioPlayer = new AudioPlayer();

    private ChatClient client;
    private Stage stage;
    private Conversation activeConversation;
    private List<Conversation> allConversations = new ArrayList<>();
    private final List<Message> currentMessages = new ArrayList<>();

    private final Map<String, VBox> bubbleNodes = new ConcurrentHashMap<>();
    private final Map<String, VBox> bubbleNodesByClientMessageId = new ConcurrentHashMap<>();
    private final Map<String, Message> displayedMessagesByClientMessageId = new ConcurrentHashMap<>();

    private Message replyingMessage = null;
    private VoiceRecordBar voiceRecordBar;
    private boolean isLoadingMore = false;
    private volatile VideoCallStage activeCallStage;

    /** Khởi tạo Controller với ChatClient và Stage chính */
    public void init(ChatClient client, Stage stage) {
        this.client = client;
        this.stage = stage;
        client.setListener(this);

        User me = client.getCurrentUser();
        updateMyAvatarDisplay(me);

        setupComposer();
        setupConversationListRendering();
        setupMessageStreamScroll();
        loadConversations();

        if (torchToggle != null) {
            torchToggle.setSelected(!ThemeManager.isDarkMode());
            torchToggle.selectedProperty().addListener((obs, oldVal, newVal) -> {
                boolean isDark = !newVal;
                if (isDark != ThemeManager.isDarkMode()) {
                    Scene sc = rootPane != null ? rootPane.getScene() : torchToggle.getScene();
                    ThemeManager.setDarkMode(isDark, sc);
                }
            });
        }

        if (voiceOrbPanel != null) {
            voiceOrbPanel.setOnSend(() -> {
                if (voiceRecordBar != null) voiceRecordBar.finishAndSendRecording();
                voiceOrbPanel.stop();
            });
            voiceOrbPanel.setOnCancel(() -> {
                if (voiceRecordBar != null) voiceRecordBar.cancelRecording();
                voiceOrbPanel.stop();
            });
        }

        stage.setOnCloseRequest(e -> {
            if (activeCallStage != null) {
                activeCallStage.closeSilently();
            }
            audioRecorder.close();
            audioPlayer.close();
            client.close();
            Platform.exit();
            System.exit(0);
        });
    }

    private void setupComposer() {
        if (txtComposer == null) return;

        txtComposer.setStyle("-fx-control-inner-background: transparent; -fx-background-color: transparent;");

        // Dynamic Send button ban đầu hiển thị LIKE
        if (btnSend != null) {
            btnSend.setTooltip(new Tooltip("Gửi tin nhắn (Enter)"));
        }

        // Tự động giãn nở độ cao của TextArea và cập nhật animation mở rộng composer
        txtComposer.textProperty().addListener((obs, oldV, newV) -> {
            int lines = newV.isEmpty() ? 1 : newV.split("\n", -1).length;
            double targetHeight = Math.min(120, Math.max(38, lines * 20 + 16));
            txtComposer.setPrefHeight(targetHeight);
            updateComposerActionState();
        });

        txtComposer.focusedProperty().addListener((obs, oldV, focused) -> updateComposerActionState());

        // Bắt phím Enter / Shift+Enter
        txtComposer.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                if (event.isShiftDown()) {
                    txtComposer.appendText("\n");
                } else {
                    event.consume();
                    onSendMessage();
                }
            } else {
                if (activeConversation != null) {
                    client.sendTyping(activeConversation.getId(), true);
                }
            }
        });

        // Khởi tạo VoiceRecordBar nhúng trong composer
        if (paneVoiceRecord != null) {
            voiceRecordBar = new VoiceRecordBar(
                    audioRecorder,
                    () -> {
                        paneVoiceRecord.setVisible(false);
                        paneVoiceRecord.setManaged(false);
                        if (voiceOrbPanel != null) voiceOrbPanel.stop();
                        if (boxNormalComposer != null) {
                            boxNormalComposer.setVisible(true);
                            boxNormalComposer.setManaged(true);
                        }
                    },
                    (file, durationSec) -> {
                        paneVoiceRecord.setVisible(false);
                        paneVoiceRecord.setManaged(false);
                        if (voiceOrbPanel != null) voiceOrbPanel.stop();
                        if (boxNormalComposer != null) {
                            boxNormalComposer.setVisible(true);
                            boxNormalComposer.setManaged(true);
                        }
                        if (activeConversation != null && file != null) {
                            Message optimisticVoice = new Message(activeConversation.getId(),
                                    client.getCurrentUser().getId(), client.getCurrentUser().getDisplayName(), "Tin nhắn thoại");
                            optimisticVoice.setSenderAvatar(client.getCurrentUser().getAvatarUrl());
                            optimisticVoice.setMessageType(Message.TYPE_VOICE);
                            optimisticVoice.setAttachmentName(file.getName());
                            optimisticVoice.setAttachmentSize(file.length());
                            optimisticVoice.setAttachmentUrl(file.getAbsolutePath());
                            optimisticVoice.setStatus(Message.STATUS_SENDING);
                            currentMessages.add(optimisticVoice);
                            renderAllMessages();
                            scrollToLatestMessage();

                            client.sendFileChunked(activeConversation.getId(), file, null);
                        }
                    }
            );
            paneVoiceRecord.getChildren().setAll(voiceRecordBar);
        }
    }

    private void updateComposerActionState() {
        boolean hasText = txtComposer != null && !txtComposer.getText().trim().isEmpty();
        boolean focused = txtComposer != null && txtComposer.isFocused();
        boolean expanded = hasText || focused;

        if (boxIdleActions != null && btnPlusAction != null) {
            if (expanded) {
                if (boxIdleActions.isVisible()) {
                    FadeTransition ft = new FadeTransition(Duration.millis(300), boxIdleActions);
                    ft.setFromValue(1.0);
                    ft.setToValue(0.0);
                    ft.setOnFinished(e -> {
                        boxIdleActions.setVisible(false);
                        boxIdleActions.setManaged(false);
                        btnPlusAction.setVisible(true);
                        btnPlusAction.setManaged(true);
                        btnPlusAction.setOpacity(0.0);
                        FadeTransition ftPlus = new FadeTransition(Duration.millis(200), btnPlusAction);
                        ftPlus.setToValue(1.0);
                        ftPlus.play();
                    });
                    ft.play();
                }
            } else {
                if (btnPlusAction.isVisible()) {
                    FadeTransition ft = new FadeTransition(Duration.millis(200), btnPlusAction);
                    ft.setToValue(0.0);
                    ft.setOnFinished(e -> {
                        btnPlusAction.setVisible(false);
                        btnPlusAction.setManaged(false);
                        boxIdleActions.setVisible(true);
                        boxIdleActions.setManaged(true);
                        boxIdleActions.setOpacity(0.0);
                        FadeTransition ftIdle = new FadeTransition(Duration.millis(300), boxIdleActions);
                        ftIdle.setToValue(1.0);
                        ftIdle.play();
                    });
                    ft.play();
                }
            }
        }

        if (btnVoiceRecord != null && btnSend != null) {
            if (hasText) {
                if (btnVoiceRecord.isVisible()) {
                    ScaleTransition st = new ScaleTransition(Duration.millis(250), btnVoiceRecord);
                    st.setToX(0.2);
                    st.setToY(0.2);
                    st.setOnFinished(e -> {
                        btnVoiceRecord.setVisible(false);
                        btnVoiceRecord.setManaged(false);
                        btnVoiceRecord.setScaleX(1.0);
                        btnVoiceRecord.setScaleY(1.0);

                        btnSend.setVisible(true);
                        btnSend.setManaged(true);
                        btnSend.setScaleX(0.2);
                        btnSend.setScaleY(0.2);
                        ScaleTransition stSend = new ScaleTransition(Duration.millis(250), btnSend);
                        stSend.setToX(1.0);
                        stSend.setToY(1.0);
                        stSend.play();
                    });
                    st.play();
                }
            } else {
                if (btnSend.isVisible()) {
                    ScaleTransition st = new ScaleTransition(Duration.millis(250), btnSend);
                    st.setToX(0.2);
                    st.setToY(0.2);
                    st.setOnFinished(e -> {
                        btnSend.setVisible(false);
                        btnSend.setManaged(false);
                        btnSend.setScaleX(1.0);
                        btnSend.setScaleY(1.0);

                        btnVoiceRecord.setVisible(true);
                        btnVoiceRecord.setManaged(true);
                        btnVoiceRecord.setScaleX(0.2);
                        btnVoiceRecord.setScaleY(0.2);
                        ScaleTransition stMic = new ScaleTransition(Duration.millis(250), btnVoiceRecord);
                        stMic.setToX(1.0);
                        stMic.setToY(1.0);
                        stMic.play();
                    });
                    st.play();
                }
            }
        }
    }

    /** Mở ContextMenu của nút dấu cộng khi thanh composer đang mở rộng */
    @FXML
    protected void onOpenPlusActionMenu() {
        if (btnPlusAction == null) return;
        ContextMenu menu = new ContextMenu();
        MenuItem itemImage = new MenuItem("Gửi hình ảnh");
        itemImage.setGraphic(Icons.createIcon(Icons.IMAGE));
        itemImage.setOnAction(e -> onAttachImage());

        MenuItem itemFile = new MenuItem("Gửi tệp tin");
        itemFile.setGraphic(Icons.createIcon(Icons.FILE_TEXT));
        itemFile.setOnAction(e -> onAttachFile());

        MenuItem itemEmoji = new MenuItem("Chọn biểu cảm");
        itemEmoji.setGraphic(Icons.createIcon(Icons.EMOJI));
        itemEmoji.setOnAction(e -> onOpenEmojiPicker());

        menu.getItems().addAll(itemImage, itemFile, itemEmoji);
        menu.show(btnPlusAction, javafx.geometry.Side.TOP, 0, -10);
    }

    private void setupConversationListRendering() {
        if (listConversations == null) return;

        listConversations.setCellFactory(param -> new ConversationListCell(
                conv -> {
                    conv.setPinned(!conv.isPinned());
                    resortConversations();
                },
                conv -> {
                    conv.setMuted(!conv.isMuted());
                    listConversations.refresh();
                },
                conv -> {
                    conv.setUnreadCount(conv.getUnreadCount() > 0 ? 0 : 1);
                    listConversations.refresh();
                },
                conv -> {
                    if (AppDialog.showConfirm("Xoá cuộc trò chuyện", "Bạn có chắc muốn xoá hội thoại \"" + conv.getName() + "\"?")) {
                        allConversations.remove(conv);
                        listConversations.getItems().remove(conv);
                        if (activeConversation != null && activeConversation.getId().equals(conv.getId())) {
                            activeConversation = null;
                            boxMessages.getChildren().clear();
                            if (lblChatHeaderTitle != null) lblChatHeaderTitle.setText("Chọn một cuộc trò chuyện");
                        }
                    }
                }
        ));

        listConversations.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                selectConversation(newVal);
            }
        });

        if (txtSearch != null) {
            txtSearch.textProperty().addListener((obs, oldVal, newVal) -> filterConversations(newVal));
        }
    }

    private void setupMessageStreamScroll() {
        if (scrollMessages == null) return;

        scrollMessages.vvalueProperty().addListener((obs, oldVal, newVal) -> {
            double v = newVal.doubleValue();
            if (btnScrollToBottom != null) {
                if (v >= 0.92) {
                    btnScrollToBottom.setVisible(false);
                    btnScrollToBottom.setManaged(false);
                }
            }

            // Tải thêm tin nhắn cũ khi cuộn lên đỉnh (Infinite scroll ngược)
            if (v <= 0.02 && !isLoadingMore && currentMessages.size() >= 30) {
                onLoadMoreMessages();
            }
        });
    }

    private void resortConversations() {
        allConversations.sort((a, b) -> {
            if (a.isPinned() != b.isPinned()) {
                return a.isPinned() ? -1 : 1;
            }
            Instant ta = a.getLastMessageAt() != null ? a.getLastMessageAt() : a.getCreatedAt();
            Instant tb = b.getLastMessageAt() != null ? b.getLastMessageAt() : b.getCreatedAt();
            if (ta == null && tb == null) return 0;
            if (ta == null) return 1;
            if (tb == null) return -1;
            return tb.compareTo(ta);
        });
        filterConversations(txtSearch != null ? txtSearch.getText() : "");
    }

    private void filterConversations(String query) {
        if (query == null || query.isBlank()) {
            listConversations.getItems().setAll(allConversations);
            return;
        }
        String q = query.trim().toLowerCase();
        List<Conversation> filtered = new ArrayList<>();
        for (Conversation c : allConversations) {
            if (c.getName() != null && c.getName().toLowerCase().contains(q)) {
                filtered.add(c);
            }
        }
        listConversations.getItems().setAll(filtered);
    }

    /** Tải danh sách hội thoại từ máy chủ */
    public void loadConversations() {
        client.getConversations().thenAccept(list -> Platform.runLater(() -> {
            allConversations = new ArrayList<>(list);
            resortConversations();
            if (!allConversations.isEmpty() && activeConversation == null) {
                listConversations.getSelectionModel().select(0);
            }
        }));
    }

    private void loadConversationsForIncomingMessage(String conversationId) {
        client.getConversations().thenAccept(conversations -> Platform.runLater(() -> {
            allConversations = new ArrayList<>(conversations);
            resortConversations();

            Conversation incomingConversation = allConversations.stream()
                    .filter(conversation -> conversationId.equals(conversation.getId()))
                    .findFirst()
                    .orElse(null);
            if (incomingConversation != null) {
                int index = listConversations.getItems().indexOf(incomingConversation);
                if (index >= 0) {
                    listConversations.getSelectionModel().select(index);
                }
            }
        }));
    }

    private void selectConversation(Conversation conv) {
        activeConversation = conv;
        conv.setUnreadCount(0);
        if (listConversations != null) {
            listConversations.refresh();
        }

        if (lblChatHeaderTitle != null) {
            lblChatHeaderTitle.setText(conv.getName() != null ? conv.getName() : "Hội thoại");
        }
        updateChatHeaderAvatar(conv);
        if (lblChatHeaderStatus != null) {
            if (Conversation.TYPE_DIRECT.equals(conv.getType())) {
                lblChatHeaderStatus.setText("Đang hoạt động");
            } else {
                lblChatHeaderStatus.setText((conv.getMemberIds() != null ? conv.getMemberIds().size() : 1) + " thành viên");
            }
        }

        currentMessages.clear();
        boxMessages.getChildren().clear();
        bubbleNodes.clear();
        bubbleNodesByClientMessageId.clear();
        displayedMessagesByClientMessageId.clear();

        String conversationId = conv.getId();
        client.getMessageHistory(conversationId, 50).thenAccept(messages -> Platform.runLater(() -> {
            if (activeConversation == null || !conversationId.equals(activeConversation.getId())) {
                return;
            }
            currentMessages.addAll(messages);
            resolveDirectConversationDetails(conv, currentMessages);
            renderAllMessages();
            scrollToLatestMessage();
        }));

        client.markMessageRead(conv.getId(), null);
    }

    private void resolveDirectConversationDetails(Conversation conv, List<Message> messages) {
        if (conv == null || messages == null) return;
        User me = client.getCurrentUser();
        if (me == null) return;

        boolean isDirect = Conversation.TYPE_DIRECT.equals(conv.getType());
        String otherName = null;
        String otherAvatar = null;

        if (isDirect) {
            for (int i = messages.size() - 1; i >= 0; i--) {
                Message m = messages.get(i);
                if (m.getSenderId() != null && !m.getSenderId().equals(me.getId())) {
                    if (otherName == null && m.getSenderName() != null && !m.getSenderName().isBlank()) {
                        otherName = m.getSenderName();
                    }
                    if (otherAvatar == null && m.getSenderAvatar() != null && !m.getSenderAvatar().isBlank()) {
                        otherAvatar = m.getSenderAvatar();
                    }
                    if (otherName != null && otherAvatar != null) break;
                }
            }

            // Sửa tên hội thoại nếu vô tình bị mang tên của chính mình
            boolean nameIsMine = conv.getName() != null && (conv.getName().equalsIgnoreCase(me.getDisplayName())
                    || conv.getName().equalsIgnoreCase(me.getUsername()));
            if (otherName != null && (nameIsMine || conv.getName() == null || conv.getName().isBlank())) {
                conv.setName(otherName);
                if (lblChatHeaderTitle != null) {
                    lblChatHeaderTitle.setText(otherName);
                }
            }

            if (otherAvatar != null && (conv.getAvatarUrl() == null || conv.getAvatarUrl().isBlank())) {
                conv.setAvatarUrl(otherAvatar);
                updateChatHeaderAvatar(conv);
                if (listConversations != null) {
                    listConversations.refresh();
                }
            }
        }

        // Bổ sung senderAvatar cho tất cả các tin nhắn cũ chưa có avatar
        for (Message m : messages) {
            if (m.getSenderAvatar() == null || m.getSenderAvatar().isBlank()) {
                if (m.getSenderId() != null && m.getSenderId().equals(me.getId())) {
                    m.setSenderAvatar(me.getAvatarUrl());
                } else if (isDirect && (conv.getAvatarUrl() != null || otherAvatar != null)) {
                    m.setSenderAvatar(conv.getAvatarUrl() != null ? conv.getAvatarUrl() : otherAvatar);
                }
            }
        }
    }

    private void renderAllMessages() {
        boxMessages.getChildren().clear();
        if (btnLoadMore != null) {
            boxMessages.getChildren().add(new HBox(btnLoadMore));
        }

        LocalDate lastDate = null;
        for (int i = 0; i < currentMessages.size(); i++) {
            Message msg = currentMessages.get(i);
            if (msg.getCreatedAt() != null) {
                LocalDate msgDate = msg.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDate();
                if (lastDate == null || !lastDate.equals(msgDate)) {
                    boxMessages.getChildren().add(MessageBubble.createDateSeparator(msg.getCreatedAt()));
                    lastDate = msgDate;
                }
            }

            if (Message.TYPE_SYSTEM.equals(msg.getMessageType())) {
                boxMessages.getChildren().add(MessageBubble.createSystemNotice(msg.getContent()));
                continue;
            }

            Message prev = (i > 0) ? currentMessages.get(i - 1) : null;
            Message next = (i < currentMessages.size() - 1) ? currentMessages.get(i + 1) : null;

            MessageBubble.ClusterPosition clusterPos = getClusterPosition(msg, prev, next);
            appendMessageBubble(msg, clusterPos);
        }
    }

    private MessageBubble.ClusterPosition getClusterPosition(Message curr, Message prev, Message next) {
        boolean samePrev = isSameCluster(curr, prev);
        boolean sameNext = isSameCluster(curr, next);

        if (samePrev && sameNext) return MessageBubble.ClusterPosition.MIDDLE;
        if (samePrev) return MessageBubble.ClusterPosition.LAST;
        if (sameNext) return MessageBubble.ClusterPosition.FIRST;
        return MessageBubble.ClusterPosition.SINGLE;
    }

    private boolean isSameCluster(Message a, Message b) {
        if (a == null || b == null) return false;
        if (Message.TYPE_SYSTEM.equals(a.getMessageType()) || Message.TYPE_SYSTEM.equals(b.getMessageType())) return false;
        if (a.getSenderId() == null || !a.getSenderId().equals(b.getSenderId())) return false;
        if (a.getCreatedAt() == null || b.getCreatedAt() == null) return false;
        long minutes = Math.abs(java.time.Duration.between(a.getCreatedAt(), b.getCreatedAt()).toMinutes());
        return minutes < 2;
    }

    private void appendMessageBubble(Message msg, MessageBubble.ClusterPosition clusterPos) {
        boolean isMine = msg.getSenderId() != null && client.getCurrentUser() != null
                && msg.getSenderId().equals(client.getCurrentUser().getId());
        boolean isGroup = activeConversation != null && !Conversation.TYPE_DIRECT.equals(activeConversation.getType());

        HBox row = MessageBubble.createRow(
                msg, isMine, isGroup, clusterPos, audioPlayer,
                client,
                conv -> {
                    loadConversations();
                    selectConversation(conv);
                },
                this::startOutgoingCall,
                () -> setReplyingMessage(msg),
                emoji -> client.reactMessage(msg.getId(), emoji, "ADD"),
                () -> onPromptEditMessage(msg),
                () -> client.recallMessage(msg.getId())
        );

        boxMessages.getChildren().add(row);
        for (javafx.scene.Node n : row.getChildren()) {
            if (n instanceof VBox b) {
                if (msg.getId() != null) bubbleNodes.put(msg.getId(), b);
                if (msg.getClientMessageId() != null) {
                    bubbleNodesByClientMessageId.put(msg.getClientMessageId(), b);
                    displayedMessagesByClientMessageId.put(msg.getClientMessageId(), msg);
                }
                break;
            }
        }
    }

    private void scrollToLatestMessage() {
        Platform.runLater(() -> {
            if (scrollMessages != null && scrollMessages.getScene() != null) {
                scrollMessages.applyCss();
                scrollMessages.layout();
                scrollMessages.setVvalue(1.0);
            }
        });
    }

    /** Cuộn xuống đáy khi bấm nút Tin nhắn mới ↓ */
    @FXML
    protected void onScrollToBottom() {
        scrollToLatestMessage();
        if (btnScrollToBottom != null) {
            btnScrollToBottom.setVisible(false);
            btnScrollToBottom.setManaged(false);
        }
    }

    private void setReplyingMessage(Message msg) {
        this.replyingMessage = msg;
        if (barReplyPreview != null) {
            barReplyPreview.setVisible(true);
            barReplyPreview.setManaged(true);
        }
        if (lblReplyTargetText != null) {
            lblReplyTargetText.setText(msg.getSenderName() + ": " + msg.getContent());
        }
        if (txtComposer != null) {
            txtComposer.requestFocus();
        }
    }

    /** Huỷ bỏ trích dẫn trả lời */
    @FXML
    protected void onCancelReply() {
        this.replyingMessage = null;
        if (barReplyPreview != null) {
            barReplyPreview.setVisible(false);
            barReplyPreview.setManaged(false);
        }
    }

    private void onPromptEditMessage(Message msg) {
        AppDialog.showTextInput("Chỉnh sửa tin nhắn", "Cập nhật nội dung tin nhắn:", msg.getContent())
                .ifPresent(newContent -> {
                    if (!newContent.trim().isEmpty() && !newContent.equals(msg.getContent())) {
                        client.editMessage(msg.getId(), newContent.trim());
                    }
                });
    }

    /** Gửi tin nhắn văn bản (hoặc gửi icon Like 👍 nếu composer trống) */
    @FXML
    protected void onSendMessage() {
        if (txtComposer == null || activeConversation == null) return;
        String content = txtComposer.getText().trim();
        if (content.isEmpty()) {
            // Khi ô trống, nút gửi hoạt động như nút Thích 👍
            content = "👍";
        }

        Conversation conversation = activeConversation;
        Message msg = new Message(conversation.getId(), client.getCurrentUser().getId(), client.getCurrentUser().getDisplayName(), content);
        msg.setSenderAvatar(client.getCurrentUser().getAvatarUrl());
        msg.setStatus(Message.STATUS_SENDING);

        if (replyingMessage != null) {
            msg.setReplyToId(replyingMessage.getId());
            msg.setReplyToSender(replyingMessage.getSenderName());
            msg.setReplyToContent(replyingMessage.getContent());
            onCancelReply();
        }

        txtComposer.clear();
        currentMessages.add(msg);
        renderAllMessages();
        scrollToLatestMessage();
        updateConversationPreview(conversation.getId(), content, msg.getCreatedAt());

        client.sendMessage(msg).whenComplete((sentMessage, error) -> Platform.runLater(() -> {
            if (error != null) {
                msg.setStatus(Message.STATUS_FAILED);
                if (lblChatHeaderStatus != null) {
                    lblChatHeaderStatus.setText("Gửi tin nhắn thất bại: " + error.getMessage());
                }
            }
        }));
        client.sendTyping(conversation.getId(), false);
    }

    private void updateConversationPreview(String conversationId, String content, Instant createdAt) {
        for (Conversation conversation : allConversations) {
            if (conversation.getId().equals(conversationId)) {
                conversation.setLastMessageSnippet(content);
                conversation.setLastMessageAt(createdAt);
                break;
            }
        }
        resortConversations();
    }

    /** Mở hộp thoại đính kèm file */
    @FXML
    protected void onAttachFile() {
        if (activeConversation == null) return;
        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn tệp tin gửi");
        File file = fc.showOpenDialog(stage);
        if (file == null) return;

        Message optimisticFile = new Message(activeConversation.getId(),
                client.getCurrentUser().getId(), client.getCurrentUser().getDisplayName(), "[Tệp đính kèm: " + file.getName() + "]");
        optimisticFile.setSenderAvatar(client.getCurrentUser().getAvatarUrl());
        optimisticFile.setMessageType(Message.TYPE_FILE);
        optimisticFile.setAttachmentName(file.getName());
        optimisticFile.setAttachmentSize(file.length());
        optimisticFile.setAttachmentUrl(file.getAbsolutePath());
        optimisticFile.setStatus(Message.STATUS_SENDING);
        currentMessages.add(optimisticFile);
        renderAllMessages();
        scrollToLatestMessage();

        client.sendFileChunked(activeConversation.getId(), file, progress -> {
            LOGGER.log(Level.INFO, "Đang gửi file: {0}%", (int)(progress * 100));
        });
    }

    /** Mở hộp thoại đính kèm ảnh */
    @FXML
    protected void onAttachImage() {
        if (activeConversation == null) return;
        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn ảnh gửi");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Ảnh (*.png, *.jpg, *.jpeg, *.gif)", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = fc.showOpenDialog(stage);
        if (file == null) return;

        Message optimisticImg = new Message(activeConversation.getId(),
                client.getCurrentUser().getId(), client.getCurrentUser().getDisplayName(), "[Hình ảnh: " + file.getName() + "]");
        optimisticImg.setSenderAvatar(client.getCurrentUser().getAvatarUrl());
        optimisticImg.setMessageType(Message.TYPE_IMAGE);
        optimisticImg.setAttachmentName(file.getName());
        optimisticImg.setAttachmentSize(file.length());
        optimisticImg.setAttachmentUrl(file.getAbsolutePath());
        optimisticImg.setStatus(Message.STATUS_SENDING);
        currentMessages.add(optimisticImg);
        renderAllMessages();
        scrollToLatestMessage();

        client.sendFileChunked(activeConversation.getId(), file, null);
    }

    /** Bắt đầu hoặc dừng ghi âm tin nhắn thoại */
    @FXML
    protected void onToggleVoiceRecording() {
        if (activeConversation == null || voiceRecordBar == null) return;

        if (voiceOrbPanel != null) {
            voiceOrbPanel.start();
        }
        voiceRecordBar.startRecording();
    }

    /** Mở popup chọn emoji có tab theo chủ đề */
    @FXML
    protected void onOpenEmojiPicker() {
        if (txtComposer != null) {
            EmojiPicker.show(txtComposer, emoji -> {
                int caret = txtComposer.getCaretPosition();
                String text = txtComposer.getText();
                String updated = text.substring(0, caret) + emoji + text.substring(caret);
                txtComposer.setText(updated);
                txtComposer.positionCaret(caret + emoji.length());
                txtComposer.requestFocus();
            });
        }
    }

    /** Thêm người dùng từ server vào nhóm hoặc nhắn tin trực tiếp */
    @FXML
    protected void onAddUserToGroup() {
        if (activeConversation == null) return;

        Stage dialog = new Stage();
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        dialog.setTitle("Thêm thành viên / Nhắn tin trực tiếp");

        VBox root = new VBox(12);
        root.setPadding(new Insets(18));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) root.getStyleClass().add("dark-mode");

        Label title = new Label("Người dùng trên hệ thống");
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: -color-text;");

        TextField txtSearchBox = new TextField();
        txtSearchBox.setPromptText("Tìm kiếm theo tên hoặc username...");
        txtSearchBox.getStyleClass().add("txt-dialog-input");

        ListView<User> list = new ListView<>();
        list.setPrefHeight(280);
        list.setStyle("-fx-background-color: -color-card-bg; -fx-background-radius: 12; -fx-border-color: -color-divider; -fx-border-radius: 12;");

        list.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    HBox row = new HBox(10);
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(4, 6, 4, 6));

                    Avatar av = new Avatar(item.getDisplayName(), item.getAvatarUrl(), 16, "ONLINE".equals(item.getStatus()));

                    VBox names = new VBox(2);
                    Label nl = new Label(item.getDisplayName());
                    nl.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-text; -fx-font-size: 13px;");
                    Label ul = new Label("@" + item.getUsername());
                    ul.setStyle("-fx-text-fill: -color-text-secondary; -fx-font-size: 11px;");
                    names.getChildren().addAll(nl, ul);

                    Region sp = new Region();
                    HBox.setHgrow(sp, Priority.ALWAYS);

                    // Nút Nhắn tin trực tiếp 1-1
                    Button btnDirect = new Button("Nhắn tin");
                    btnDirect.getStyleClass().add("btn-secondary");
                    btnDirect.setStyle("-fx-font-size: 11px; -fx-padding: 4 8;");
                    btnDirect.setOnAction(e -> {
                        dialog.close();
                        client.createConversation(Conversation.TYPE_DIRECT, item.getDisplayName(),
                                List.of(client.getCurrentUser().getId(), item.getId()))
                                .thenAccept(conv -> Platform.runLater(() -> {
                                    loadConversations();
                                    selectConversation(conv);
                                }));
                    });

                    // Nút Thêm vào nhóm
                    Button btnAdd = new Button("+ Thêm vào nhóm");
                    btnAdd.getStyleClass().add("btn-primary");
                    btnAdd.setStyle("-fx-font-size: 11px; -fx-padding: 4 8;");
                    btnAdd.setOnAction(e -> {
                        client.addGroupMembers(activeConversation.getId(), List.of(item.getId()))
                                .thenAccept(updated -> Platform.runLater(() -> {
                                    if (activeConversation.getMemberIds() != null) {
                                        activeConversation.getMemberIds().add(item.getId());
                                    }
                                    loadConversations();
                                    AppDialog.showInfo("Thành công", "Đã thêm " + item.getDisplayName() + " vào nhóm!");
                                }))
                                .exceptionally(ex -> {
                                    Platform.runLater(() -> AppDialog.showError("Lỗi", "Không thể thêm: " + ex.getMessage()));
                                    return null;
                                });
                    });

                    row.getChildren().addAll(av, names, sp, btnDirect, btnAdd);
                    setGraphic(row);
                }
            }
        });

        Runnable loadUsers = () -> {
            client.searchUsers(txtSearchBox.getText().trim()).thenAccept(res -> Platform.runLater(() -> {
                res.removeIf(u -> client.getCurrentUser() != null && u.getId().equals(client.getCurrentUser().getId()));
                list.getItems().setAll(res);
            }));
        };

        txtSearchBox.textProperty().addListener((obs, o, n) -> loadUsers.run());
        loadUsers.run();

        root.getChildren().addAll(title, txtSearchBox, list);
        Scene scene = new Scene(root, 480, 420);
        ThemeManager.applyTheme(scene);
        dialog.setScene(scene);
        dialog.show();
    }

    /** Bắt đầu cuộc gọi thoại */
    @FXML
    protected void onStartVoiceCall() {
        startCallInActiveConversation(CallSession.CALL_VOICE);
    }

    /** Bắt đầu cuộc gọi video */
    @FXML
    protected void onStartVideoCall() {
        startCallInActiveConversation(CallSession.CALL_VIDEO);
    }

    private void startCallInActiveConversation(String callType) {
        if (client.getCurrentUser() == null) return;
        if (activeConversation == null) {
            NotificationService.getInstance().showToast(stackChatCenter, "Vui lòng chọn một cuộc trò chuyện để gọi", true);
            return;
        }
        if (activeCallStage != null && activeCallStage.isShowing()) {
            activeCallStage.show();
            return;
        }

        User me = client.getCurrentUser();
        String otherUid = null;
        if (activeConversation.getMemberIds() != null && !activeConversation.getMemberIds().isEmpty()) {
            otherUid = activeConversation.getMemberIds().stream()
                    .filter(id -> !id.equals(me.getId()))
                    .findFirst().orElse(null);
        }

        CallSession call = new CallSession(UUID.randomUUID().toString(),
                me.getId(), me.getDisplayName(),
                otherUid != null ? otherUid : "", activeConversation.getName());
        call.setConversationId(activeConversation.getId());
        call.setCallType(callType);
        call.setCallerAvatar(me.getAvatarUrl());
        call.setReceiverAvatar(activeConversation.getAvatarUrl());
        call.setVideoEnabled(CallSession.CALL_VIDEO.equals(callType));

        startOutgoingCall(call);
    }

    private void startOutgoingCall(CallSession call) {
        if (call == null) return;
        if (activeCallStage != null && activeCallStage.isShowing()) {
            activeCallStage.show();
            return;
        }
        client.sendCallSignal(call, EventType.CALL_REQUEST);
        openCallStage(call, true);
    }

    private void openCallStage(CallSession call, boolean isCaller) {
        activeCallStage = new VideoCallStage(client, audioRecorder, audioPlayer, call, isCaller, this::handleCallFinished);
        activeCallStage.show();
    }

    private void handleCallFinished(CallSession call, int durationSec) {
        activeCallStage = null;
        if (call == null || client.getCurrentUser() == null) return;

        boolean isVideo = CallSession.CALL_VIDEO.equalsIgnoreCase(call.getCallType());
        String summary;
        if (durationSec > 0) {
            summary = (isVideo ? "📹 Cuộc gọi video · " : "📞 Cuộc gọi thoại · ")
                    + TimeFormatter.formatDuration(durationSec);
        } else if (CallSession.STATUS_REJECTED.equals(call.getStatus())) {
            summary = isVideo ? "📹 Cuộc gọi video bị từ chối" : "📞 Cuộc gọi thoại bị từ chối";
        } else {
            summary = isVideo ? "📹 Cuộc gọi video nhỡ" : "📞 Cuộc gọi thoại nhỡ";
        }

        String convId = call.getConversationId();
        boolean isCaller = client.getCurrentUser().getId().equals(call.getCallerId());

        if (convId != null && !convId.isBlank() && isCaller) {
            Message sysMsg = new Message(convId, client.getCurrentUser().getId(),
                    client.getCurrentUser().getDisplayName(), summary);
            sysMsg.setMessageType(Message.TYPE_SYSTEM);
            sysMsg.setStatus(Message.STATUS_SENDING);

            if (activeConversation != null && convId.equals(activeConversation.getId())) {
                currentMessages.add(sysMsg);
                renderAllMessages();
                scrollToLatestMessage();
            }
            updateConversationPreview(convId, summary, sysMsg.getCreatedAt());
            client.sendMessage(sysMsg);
        } else if (durationSec > 0 && activeConversation != null && convId == null) {
            Message sysMsg = new Message(activeConversation.getId(), null, "Hệ thống", summary);
            sysMsg.setMessageType(Message.TYPE_SYSTEM);
            currentMessages.add(sysMsg);
            renderAllMessages();
            scrollToLatestMessage();
        }
    }

    /** Mở Menu ngữ cảnh trên Avatar: Hồ sơ, Đăng xuất */
    @FXML
    protected void onOpenProfileMenu() {
        ContextMenu menu = new ContextMenu();

        MenuItem itemProfile = new MenuItem("Hồ sơ cá nhân");
        itemProfile.setGraphic(Icons.createIcon(Icons.EDIT));
        itemProfile.setOnAction(e -> onOpenProfile());

        MenuItem itemLogout = new MenuItem("Đăng xuất");
        itemLogout.setGraphic(Icons.createIcon(Icons.LOGOUT));
        itemLogout.setOnAction(e -> onLogout());

        menu.getItems().addAll(itemProfile, new SeparatorMenuItem(), itemLogout);
        menu.show(btnMyProfile, javafx.geometry.Side.RIGHT, 10, 0);
    }

    private void setActiveNavTab(Button activeButton) {
        if (navBtnChats != null) navBtnChats.getStyleClass().remove("nav-active");
        if (navBtnFriends != null) navBtnFriends.getStyleClass().remove("nav-active");
        if (activeButton != null && !activeButton.getStyleClass().contains("nav-active")) {
            activeButton.getStyleClass().add("nav-active");
        }
    }

    /** Chuyển tab Đoạn chat */
    @FXML
    protected void onNavChats() {
        setActiveNavTab(navBtnChats);
        if (lblMasterTitle != null) lblMasterTitle.setText("Đoạn chat");
        loadConversations();
    }

    /** Chuyển tab Bạn bè */
    @FXML
    protected void onNavFriends() {
        setActiveNavTab(navBtnFriends);
        if (lblMasterTitle != null) lblMasterTitle.setText("Bạn bè & Danh bạ");
        client.getFriends().thenAccept(friends -> Platform.runLater(() -> {
            listConversations.getItems().clear();
            for (User f : friends) {
                Conversation fakeConv = new Conversation(f.getId(), Conversation.TYPE_DIRECT, f.getDisplayName());
                fakeConv.setLastMessageSnippet(f.getStatus() != null ? f.getStatus() : "Offline");
                listConversations.getItems().add(fakeConv);
            }
        }));
    }

    /** Mở modal thông tin cá nhân */
    @FXML
    protected void onOpenProfile() {
        User u = client.getCurrentUser();
        if (u == null) return;

        ProfileDialog.show(client, updated -> Platform.runLater(() -> {
            client.setCurrentUser(updated);
            updateMyAvatarDisplay(updated);
            if (activeConversation != null) {
                renderAllMessages();
            }
            if (rootPane != null && rootPane.getParent() instanceof StackPane parent) {
                NotificationService.getInstance().showToast(parent, "Đã cập nhật hồ sơ cá nhân!", false);
            }
        }));
    }

    /** Cập nhật hiển thị avatar của chính mình trên thanh Navigation Sidebar */
    private void updateMyAvatarDisplay(User user) {
        if (user == null || btnMyProfile == null) return;
        String avatarUrl = user.getAvatarUrl();
        if (avatarUrl == null || avatarUrl.isBlank()) {
            avatarUrl = "/org/example/ungdungchat/ui/images/default_avatar.jpg";
        }
        Avatar myAvatar = new Avatar(user.getDisplayName(), avatarUrl, 20, true);
        myAvatar.setMouseTransparent(true);
        btnMyProfile.setGraphic(myAvatar);
        btnMyProfile.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
    }

    /** Cập nhật avatar phòng chat trên thanh Chat Header */
    private void updateChatHeaderAvatar(Conversation conv) {
        if (conv == null || lblChatHeaderAvatar == null) return;
        String name = conv.getName() != null && !conv.getName().isBlank() ? conv.getName() : "Chat";
        boolean isDirect = Conversation.TYPE_DIRECT.equals(conv.getType());
        Avatar headerAvatar = new Avatar(name, conv.getAvatarUrl(), 20, isDirect);
        headerAvatar.setMouseTransparent(true);
        lblChatHeaderAvatar.setGraphic(headerAvatar);
        lblChatHeaderAvatar.setText("");
        lblChatHeaderAvatar.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        if (dotChatHeaderOnline != null) {
            dotChatHeaderOnline.setVisible(false);
            dotChatHeaderOnline.setManaged(false);
        }
    }

    /** Mở dialog tạo cuộc hội thoại mới với 2 tab: Nhắn tin 1-1 và Tạo nhóm */
    @FXML
    protected void onOpenNewChatModal() {
        NewChatDialog.show(client, conv -> {
            loadConversations();
            selectConversation(conv);
        });
    }

    /** Chuyển đổi giao diện Sáng / Tối */
    @FXML
    protected void onToggleTheme() {
        boolean dark = ThemeManager.toggleTheme(rootPane.getScene());
        if (torchToggle != null) {
            torchToggle.setSelected(!dark);
        }
    }

    /** Đăng xuất tài khoản: đóng phiên Socket hiện tại và chuyển sang màn hình Đăng xuất */
    @FXML
    protected void onLogout() {
        String displayName = client.getCurrentUser() != null ? client.getCurrentUser().getDisplayName() : null;
        audioRecorder.close();
        audioPlayer.close();
        client.logout();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(ClientApplication.LOGOUT_VIEW));
            Scene scene = new Scene(loader.load(), 1060, 680);
            var authCssUrl = getClass().getResource(ClientApplication.AUTH_CSS);
            if (authCssUrl != null) {
                scene.getStylesheets().add(authCssUrl.toExternalForm());
            }

            LogoutController logoutController = loader.getController();
            logoutController.init(stage, displayName);

            stage.setScene(scene);
            stage.setTitle("Messenger - Đã đăng xuất");
            stage.setMinWidth(860);
            stage.setMinHeight(600);
            stage.centerOnScreen();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Lỗi chuyển sang màn hình đăng xuất: {0}", e.getMessage());
        }
    }

    /** Tải thêm tin nhắn cũ (Infinite scroll) */
    @FXML
    protected void onLoadMoreMessages() {
        if (activeConversation == null || isLoadingMore || currentMessages.isEmpty()) return;
        isLoadingMore = true;
        String oldestId = currentMessages.get(0).getId();

        client.getMessageHistory(activeConversation.getId(), 30).thenAccept(olderMessages -> Platform.runLater(() -> {
            isLoadingMore = false;
            if (olderMessages.isEmpty()) {
                if (btnLoadMore != null) btnLoadMore.setVisible(false);
                return;
            }

            // Gộp tin nhắn cũ lên đầu danh sách
            List<Message> newBatch = new ArrayList<>(olderMessages);
            newBatch.addAll(currentMessages);
            currentMessages.clear();
            currentMessages.addAll(newBatch);
            renderAllMessages();
        })).exceptionally(ex -> {
            isLoadingMore = false;
            return null;
        });
    }

    /** Lọc tất cả hội thoại */
    @FXML
    protected void onFilterAll() {
        if (filterAll != null) filterAll.getStyleClass().add("filter-active");
        if (filterUnread != null) filterUnread.getStyleClass().remove("filter-active");
        if (filterGroups != null) filterGroups.getStyleClass().remove("filter-active");
        listConversations.getItems().setAll(allConversations);
    }

    /** Lọc hội thoại chưa đọc */
    @FXML
    protected void onFilterUnread() {
        if (filterAll != null) filterAll.getStyleClass().remove("filter-active");
        if (filterUnread != null) filterUnread.getStyleClass().add("filter-active");
        if (filterGroups != null) filterGroups.getStyleClass().remove("filter-active");
        List<Conversation> unread = new ArrayList<>();
        for (Conversation c : allConversations) {
            if (c.getUnreadCount() > 0) unread.add(c);
        }
        listConversations.getItems().setAll(unread);
    }

    /** Lọc hội thoại nhóm */
    @FXML
    protected void onFilterGroups() {
        if (filterAll != null) filterAll.getStyleClass().remove("filter-active");
        if (filterUnread != null) filterUnread.getStyleClass().remove("filter-active");
        if (filterGroups != null) filterGroups.getStyleClass().add("filter-active");
        List<Conversation> groups = new ArrayList<>();
        for (Conversation c : allConversations) {
            if (Conversation.TYPE_GROUP.equals(c.getType()) || Conversation.TYPE_PUBLIC.equals(c.getType())) {
                groups.add(c);
            }
        }
        listConversations.getItems().setAll(groups);
    }

    /** Mở hoặc đóng cột thông tin hội thoại (InfoPanel) */
    @FXML
    protected void onToggleConversationInfo() {
        if (activeConversation == null) return;
        if (chatPane.getRight() != null) {
            chatPane.setRight(null);
        } else {
            InfoPanel infoPanel = new InfoPanel(
                    client,
                    activeConversation,
                    currentMessages,
                    audioPlayer,
                    () -> chatPane.setRight(null),
                    updatedConv -> {
                        selectConversation(updatedConv);
                        loadConversations();
                    },
                    () -> {
                        chatPane.setRight(null);
                        allConversations.remove(activeConversation);
                        activeConversation = null;
                        boxMessages.getChildren().clear();
                        loadConversations();
                    }
            );
            chatPane.setRight(infoPanel);
        }
    }

    @FXML
    protected void onToggleInfoPanel() {
        onToggleConversationInfo();
    }



    // =========================================================================
    // ClientListener Callbacks
    // =========================================================================

    @Override
    public void onMessageReceived(Message message) {
        Platform.runLater(() -> {
            boolean conversationKnown = allConversations.stream()
                    .anyMatch(conversation -> conversation.getId().equals(message.getConversationId()));

            if (activeConversation != null && activeConversation.getId().equals(message.getConversationId())) {
                double currentV = (scrollMessages != null) ? scrollMessages.getVvalue() : 1.0;
                boolean atBottom = currentV >= 0.88 || boxMessages.getChildren().size() <= 4;

                boolean found = false;
                for (int i = 0; i < currentMessages.size(); i++) {
                    Message m = currentMessages.get(i);
                    // 1. Trùng ID từ server
                    if (message.getId() != null && message.getId().equals(m.getId())) {
                        currentMessages.set(i, message);
                        found = true;
                        break;
                    }
                    // 2. Khớp tin nhắn tạm (optimistic) đang gửi
                    boolean isOptimistic = (m.getId() == null || Message.STATUS_SENDING.equals(m.getStatus()));
                    if (isOptimistic && m.getSenderId() != null && m.getSenderId().equals(message.getSenderId())) {
                        // Khớp tin nhắn đính kèm theo tên file
                        if (message.getAttachmentName() != null && message.getAttachmentName().equals(m.getAttachmentName())) {
                            if (m.getAttachmentUrl() != null && new File(m.getAttachmentUrl()).exists()) {
                                message.setAttachmentUrl(m.getAttachmentUrl());
                            }
                            currentMessages.set(i, message);
                            found = true;
                            break;
                        }
                        // Khớp tin nhắn văn bản theo nội dung
                        if (m.getContent() != null && m.getContent().equals(message.getContent())) {
                            currentMessages.set(i, message);
                            found = true;
                            break;
                        }
                    }
                }

                if (!found) {
                    currentMessages.add(message);
                }
                renderAllMessages();

                if (atBottom) {
                    scrollToLatestMessage();
                } else {
                    if (btnScrollToBottom != null) {
                        btnScrollToBottom.setVisible(true);
                        btnScrollToBottom.setManaged(true);
                    }
                }
                client.markMessageRead(message.getConversationId(), message.getId());
            } else {
                // Tăng số tin chưa đọc cho hội thoại khác
                for (Conversation c : allConversations) {
                    if (c.getId().equals(message.getConversationId())) {
                        c.setUnreadCount(c.getUnreadCount() + 1);
                        break;
                    }
                }
            }

            updateConversationPreview(message.getConversationId(), message.getContent(), message.getCreatedAt());

            // Tự động đồng bộ hóa Tên và Avatar của người đối diện từ message
            for (Conversation c : allConversations) {
                if (c.getId().equals(message.getConversationId()) && Conversation.TYPE_DIRECT.equals(c.getType())) {
                    if (message.getSenderId() != null && client.getCurrentUser() != null && !message.getSenderId().equals(client.getCurrentUser().getId())) {
                        if (message.getSenderName() != null && !message.getSenderName().isBlank()) {
                            c.setName(message.getSenderName());
                        }
                        if (message.getSenderAvatar() != null && !message.getSenderAvatar().isBlank()) {
                            c.setAvatarUrl(message.getSenderAvatar());
                        }
                        if (activeConversation != null && activeConversation.getId().equals(c.getId())) {
                            if (lblChatHeaderTitle != null) lblChatHeaderTitle.setText(c.getName());
                            updateChatHeaderAvatar(c);
                        }
                        if (listConversations != null) {
                            listConversations.refresh();
                        }
                    }
                    break;
                }
            }

            if (!conversationKnown) {
                loadConversationsForIncomingMessage(message.getConversationId());
            }
        });
    }

    @Override
    public void onMessageEdited(String messageId, String newContent) {
        Platform.runLater(() -> {
            for (Message m : currentMessages) {
                if (m.getId() != null && m.getId().equals(messageId)) {
                    m.setContent(newContent);
                    break;
                }
            }
            renderAllMessages();
        });
    }

    @Override
    public void onMessageRecalled(String messageId) {
        Platform.runLater(() -> {
            for (Message m : currentMessages) {
                if (m.getId() != null && m.getId().equals(messageId)) {
                    m.setContent("Tin nhắn đã được thu hồi");
                    m.setMessageType(Message.TYPE_SYSTEM);
                    break;
                }
            }
            renderAllMessages();
        });
    }

    @Override
    public void onMessageReacted(String messageId, Map<String, List<String>> reactions) {
        Platform.runLater(() -> {
            for (Message m : currentMessages) {
                if (m.getId() != null && m.getId().equals(messageId)) {
                    m.setReactions(reactions);
                    break;
                }
            }
            renderAllMessages();
        });
    }

    @Override
    public void onMessageRead(String messageId, String userId) {}

    @Override
    public void onTyping(String conversationId, String userId, String userName, boolean isTyping) {
        Platform.runLater(() -> {
            if (activeConversation != null && activeConversation.getId().equals(conversationId) && lblTypingIndicator != null) {
                if (isTyping) {
                    lblTypingIndicator.setText(userName + " đang nhập...");
                    lblTypingIndicator.setVisible(true);
                    lblTypingIndicator.setManaged(true);
                } else {
                    lblTypingIndicator.setVisible(false);
                    lblTypingIndicator.setManaged(false);
                }

                // Nếu tên hội thoại DIRECT vô tình mang tên của chính mình, cập nhật lại thành userName
                if (Conversation.TYPE_DIRECT.equals(activeConversation.getType()) && client.getCurrentUser() != null
                        && !userId.equals(client.getCurrentUser().getId())) {
                    boolean nameIsMine = activeConversation.getName() != null
                            && (activeConversation.getName().equalsIgnoreCase(client.getCurrentUser().getDisplayName())
                            || activeConversation.getName().equalsIgnoreCase(client.getCurrentUser().getUsername()));
                    if (nameIsMine && userName != null && !userName.isBlank()) {
                        activeConversation.setName(userName);
                        if (lblChatHeaderTitle != null) lblChatHeaderTitle.setText(userName);
                        if (listConversations != null) listConversations.refresh();
                    }
                }
            }
        });
    }

    @Override
    public void onUserOnline(String userId, String username, String displayName) {
        Platform.runLater(() -> {
            if (dotChatHeaderOnline != null) {
                dotChatHeaderOnline.setVisible(false);
                dotChatHeaderOnline.setManaged(false);
            }
            if (activeConversation != null && Conversation.TYPE_DIRECT.equals(activeConversation.getType())) {
                boolean isPartner = (activeConversation.getMemberIds() != null && activeConversation.getMemberIds().contains(userId))
                        || (activeConversation.getName() != null && (activeConversation.getName().equalsIgnoreCase(displayName) || activeConversation.getName().equalsIgnoreCase(username)));
                if (isPartner) {
                    if (lblChatHeaderStatus != null) {
                        lblChatHeaderStatus.setText("Đang hoạt động");
                    }
                    if (lblChatHeaderAvatar != null && lblChatHeaderAvatar.getGraphic() instanceof Avatar av) {
                        av.setOnline(true);
                    }
                }
            }
            if (listConversations != null) {
                listConversations.refresh();
            }
        });
    }

    @Override
    public void onUserOffline(String userId) {
        Platform.runLater(() -> {
            if (dotChatHeaderOnline != null) {
                dotChatHeaderOnline.setVisible(false);
                dotChatHeaderOnline.setManaged(false);
            }
            if (activeConversation != null && Conversation.TYPE_DIRECT.equals(activeConversation.getType())) {
                boolean isPartner = (activeConversation.getMemberIds() != null && activeConversation.getMemberIds().contains(userId));
                if (isPartner) {
                    if (lblChatHeaderStatus != null) {
                        lblChatHeaderStatus.setText("Hoạt động gần đây");
                    }
                    if (lblChatHeaderAvatar != null && lblChatHeaderAvatar.getGraphic() instanceof Avatar av) {
                        av.setOnline(false);
                    }
                }
            }
            if (listConversations != null) {
                listConversations.refresh();
            }
        });
    }

    @Override
    public void onFriendRequestReceived(FriendRequest req) {
        Platform.runLater(() -> {
            AppDialog.showInfo("Lời mời kết bạn", req.getFromUserName() + " muốn kết bạn với bạn!");
        });
    }

    @Override
    public void onCallSignal(CallSession call, String signalType) {
        Platform.runLater(() -> {
            if (EventType.CALL_REQUEST.equals(signalType)) {
                if (activeCallStage != null && activeCallStage.isShowing()) {
                    client.sendCallSignal(call, EventType.CALL_REJECT);
                    return;
                }
                openCallStage(call, false);
            } else if (EventType.CALL_ACCEPT.equals(signalType)) {
                if (activeCallStage != null && call.getCallId() != null
                        && call.getCallId().equals(activeCallStage.getCall().getCallId())) {
                    activeCallStage.onPeerAccepted(call);
                }
            } else if (EventType.CALL_MEDIA_STATE.equals(signalType)) {
                if (activeCallStage != null && call.getCallId() != null
                        && call.getCallId().equals(activeCallStage.getCall().getCallId())) {
                    activeCallStage.onPeerMediaStateChanged(call);
                }
            } else if (EventType.CALL_END.equals(signalType) || EventType.CALL_REJECT.equals(signalType)) {
                if (activeCallStage != null && (call.getCallId() == null
                        || call.getCallId().equals(activeCallStage.getCall().getCallId()))) {
                    activeCallStage.onPeerEnded(signalType, call.getStatus());
                } else {
                    audioRecorder.stopCallAudioStreaming();
                    audioPlayer.stopPlayback();
                }
            }
        });
    }

    @Override
    public void onAudioReceived(byte[] audioData) {
        audioPlayer.playPcmChunk(audioData);
    }

    @Override
    public void onVideoReceived(byte[] videoData) {
        VideoCallStage stageRef = activeCallStage;
        if (stageRef != null) {
            stageRef.onRemoteVideoFrame(videoData);
        }
    }

    @Override
    public void onServerNotice(String message) {
        Platform.runLater(() -> {
            NotificationService.getInstance().showToast((StackPane) rootPane.getParent(), message, false);
            AppDialog.showInfo("Thông báo từ Quản trị viên", message);
        });
    }

    @Override
    public void onConversationUpdated(Conversation conv) {
        Platform.runLater(this::loadConversations);
    }

    @Override
    public void onDisconnected() {
        Platform.runLater(() -> {
            if (lblChatHeaderStatus != null) lblChatHeaderStatus.setText("Đã mất kết nối tới máy chủ");
        });
    }

    @Override
    public void onReconnected() {
        Platform.runLater(() -> {
            if (lblChatHeaderStatus != null) lblChatHeaderStatus.setText("Đã kết nối lại");
        });
    }
}

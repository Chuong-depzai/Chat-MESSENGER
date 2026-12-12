package org.example.ungdungchat.client.ui.dialogs;

import org.example.ungdungchat.client.ui.ChatController;

import org.example.ungdungchat.client.ui.widgets.Avatar;
import org.example.ungdungchat.client.ui.widgets.Icons;
import org.example.ungdungchat.client.ui.theme.ThemeManager;
import org.example.ungdungchat.client.ui.theme.TimeFormatter;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.client.media.AudioPlayer;
import org.example.ungdungchat.client.media.AudioRecorder;
import org.example.ungdungchat.client.media.CallTonePlayer;
import org.example.ungdungchat.client.media.VideoCaptureService;
import org.example.ungdungchat.shared.model.CallSession;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.EventType;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

/**
 * Cửa sổ cuộc gọi Video / Thoại thời gian thực qua Socket TCP với giao diện dark glassmorphism.
 *
 * <p>Tính năng: xem trước webcam cục bộ lật gương (PiP bo góc crop chuẩn tỉ lệ, kéo thả và bấm để hoán đổi),
 * luồng video đối phương HD, âm chuông chờ/đến tổng hợp, tự động hết chuông sau 45s, chụp ảnh cuộc gọi,
 * hiển thị FPS/băng thông, chỉ báo đối phương tắt mic và đồng bộ Camera/Mic hai chiều.</p>
 */
public class VideoCallStage {

    public enum CallState {
        RINGING_OUTGOING,
        RINGING_INCOMING,
        CONNECTED,
        ENDED
    }

    private static final int OUTGOING_TIMEOUT_SECONDS = 45;
    private static final double PIP_WIDTH = 228;
    private static final double PIP_HEIGHT = 148;

    private final ChatClient client;
    private final AudioRecorder audioRecorder;
    private final AudioPlayer audioPlayer;
    private final CallSession call;
    private final boolean isCaller;
    private final BiConsumer<CallSession, Integer> onCallFinished;

    private final VideoCaptureService videoCaptureService = new VideoCaptureService();
    private final CallTonePlayer tonePlayer = new CallTonePlayer();
    private final Stage stage = new Stage();

    private CallState state;
    private boolean localVideoEnabled;
    private boolean localAudioMuted = false;
    private boolean remoteVideoEnabled;
    private boolean remoteAudioMuted = false;
    private boolean hasReceivedRemoteVideoFrame = false;
    private boolean swappedView = false;
    private int currentCameraIndex = 0;

    private Image latestLocalFxImage;
    private Image latestRemoteFxImage;

    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicBoolean mediaStarted = new AtomicBoolean(false);
    private final AtomicInteger callSeconds = new AtomicInteger(0);
    private final AtomicInteger ringingSeconds = new AtomicInteger(0);

    // Conflating async sender/decoder để tránh nghẽn TCP hoặc lag UI
    private final AtomicReference<byte[]> pendingOutgoingVideo = new AtomicReference<>();
    private final Semaphore outgoingSignal = new Semaphore(0);
    private final AtomicReference<byte[]> pendingIncomingVideo = new AtomicReference<>();
    private final Semaphore incomingSignal = new Semaphore(0);
    private Thread outgoingThread;
    private Thread decodeThread;
    private final AtomicInteger receivedFrameCount = new AtomicInteger(0);
    private final AtomicLong receivedBytesPerSec = new AtomicLong(0);

    // UI nodes
    private StackPane rootStack;
    private ImageView mainImageView;
    private ImageView ringingBackdropView;
    private VBox mainFallbackBox;
    private Avatar mainFallbackAvatar;
    private Label lblMainFallbackName;
    private Label lblMainFallbackSub;
    private Label lblRemoteMutedBadge;

    private StackPane ringingOverlay;
    private Label lblRingingStatus;
    private Timeline pulseTimeline;
    private Timeline ringingTimeoutTimer;

    private HBox topBar;
    private Circle liveStatusDot;
    private Label lblCallTypeBadge;
    private Label lblTimer;
    private Label lblStatsBadge;
    private Button btnRetryCam;
    private Button btnSnapshot;

    private StackPane pipCard;
    private ImageView pipImageView;
    private VBox pipOffFallback;
    private Avatar pipFallbackAvatar;
    private Label lblPipStatus;
    private Label lblPipNameTag;
    private Label lblPipMuteBadge;
    private Label lblPipSwapHint;

    private HBox controlDock;
    private Button btnMic;
    private Button btnCam;
    private Button btnSwitchCam;

    private Timeline callTimer;
    private Timeline statsTimer;

    public VideoCallStage(ChatClient client,
                          AudioRecorder audioRecorder,
                          AudioPlayer audioPlayer,
                          CallSession call,
                          boolean isCaller,
                          BiConsumer<CallSession, Integer> onCallFinished) {
        this.client = client;
        this.audioRecorder = audioRecorder;
        this.audioPlayer = audioPlayer;
        this.call = call;
        this.isCaller = isCaller;
        this.onCallFinished = onCallFinished;

        boolean isVideo = CallSession.CALL_VIDEO.equalsIgnoreCase(call.getCallType());
        this.localVideoEnabled = isVideo;
        this.remoteVideoEnabled = isVideo;
        this.state = isCaller ? CallState.RINGING_OUTGOING : CallState.RINGING_INCOMING;

        buildUI();
        startWorkerThreads();

        if (isCaller) {
            tonePlayer.startRingback();
            startOutgoingRingTimeout();
            if (isVideo) {
                startLocalCameraCapture(false);
            }
        } else {
            tonePlayer.startRingtone();
        }
    }

    public CallSession getCall() {
        return call;
    }

    public boolean isShowing() {
        return stage.isShowing();
    }

    public void show() {
        stage.show();
        stage.toFront();
    }

    private boolean isVideoCall() {
        return CallSession.CALL_VIDEO.equalsIgnoreCase(call.getCallType())
                || localVideoEnabled || remoteVideoEnabled || hasReceivedRemoteVideoFrame;
    }

    private String getLocalDisplayName() {
        User me = client.getCurrentUser();
        return (me != null && me.getDisplayName() != null) ? me.getDisplayName() : "Bạn";
    }

    private String getLocalAvatarUrl() {
        User me = client.getCurrentUser();
        return me != null ? me.getAvatarUrl() : null;
    }

    private String getPartnerName() {
        String name = isCaller ? call.getReceiverName() : call.getCallerName();
        return (name != null && !name.isBlank()) ? name : "Người dùng";
    }

    private String getPartnerAvatar() {
        return isCaller ? call.getReceiverAvatar() : call.getCallerAvatar();
    }

    private String getPeerUserId() {
        if (client.getCurrentUser() == null) return "";
        String myId = client.getCurrentUser().getId();
        if (myId.equals(call.getCallerId())) {
            return call.getReceiverId() != null ? call.getReceiverId() : "";
        }
        return call.getCallerId() != null ? call.getCallerId() : "";
    }

    private void buildUI() {
        boolean isVideo = CallSession.CALL_VIDEO.equalsIgnoreCase(call.getCallType());
        String partnerName = getPartnerName();
        String partnerAvatar = getPartnerAvatar();

        stage.setTitle((isVideo ? "Cuộc gọi Video" : "Cuộc gọi thoại") + " — " + partnerName);
        stage.setMinWidth(680);
        stage.setMinHeight(480);

        rootStack = new StackPane();
        rootStack.getStyleClass().add("call-stage-root");

        // 1. Lớp Video chính (mặc định là đối phương, có thể hoán đổi sang bản thân)
        mainImageView = new ImageView();
        mainImageView.setPreserveRatio(true);
        mainImageView.setSmooth(true);
        mainImageView.fitWidthProperty().bind(rootStack.widthProperty().subtract(24));
        mainImageView.fitHeightProperty().bind(rootStack.heightProperty().subtract(24));
        mainImageView.setVisible(false);

        // Double-click để bật/tắt toàn màn hình
        rootStack.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && state == CallState.CONNECTED) {
                stage.setFullScreen(!stage.isFullScreen());
            }
        });

        // 2. Lớp Fallback cho vùng Video chính
        mainFallbackBox = new VBox(14);
        mainFallbackBox.setAlignment(Pos.CENTER);
        mainFallbackBox.setVisible(false);

        mainFallbackAvatar = new Avatar(partnerName, partnerAvatar, 54, true);
        lblMainFallbackName = new Label(partnerName);
        lblMainFallbackName.getStyleClass().add("call-ringing-name");
        lblMainFallbackSub = new Label(isVideo ? "Camera đối phương đang tắt" : "Đang kết nối âm thanh HD...");
        lblMainFallbackSub.getStyleClass().add("call-ringing-status");
        mainFallbackBox.getChildren().addAll(mainFallbackAvatar, lblMainFallbackName, lblMainFallbackSub);

        // 3. Huy hiệu nổi khi đối phương tắt micro (luôn nhìn thấy dù cam bật hay tắt)
        lblRemoteMutedBadge = new Label("🔇 " + partnerName + " đang tắt micro");
        lblRemoteMutedBadge.getStyleClass().add("call-remote-muted-pill");
        lblRemoteMutedBadge.setVisible(false);
        lblRemoteMutedBadge.setManaged(false);
        StackPane.setAlignment(lblRemoteMutedBadge, Pos.TOP_CENTER);
        StackPane.setMargin(lblRemoteMutedBadge, new Insets(74, 0, 0, 0));

        // 4. Lớp Ringing Overlay (đổ chuông gọi đi / gọi đến)
        ringingOverlay = buildRingingOverlay(partnerName, partnerAvatar, isVideo);

        // 5. Thanh Header Glass phía trên
        topBar = buildTopBar(partnerName, isVideo);
        StackPane.setAlignment(topBar, Pos.TOP_CENTER);
        StackPane.setMargin(topBar, new Insets(16, 20, 0, 20));

        // 6. Khung PiP (góc phải dưới, kéo thả & bấm để hoán đổi)
        pipCard = buildPipCard();
        StackPane.setAlignment(pipCard, Pos.BOTTOM_RIGHT);
        pipCard.setTranslateX(-24);
        pipCard.setTranslateY(-106);
        pipCard.setVisible(false);

        // 7. Thanh điều khiển trung tâm phía dưới
        controlDock = buildControlDock(isVideo);
        StackPane.setAlignment(controlDock, Pos.BOTTOM_CENTER);
        StackPane.setMargin(controlDock, new Insets(0, 0, 22, 0));

        rootStack.getChildren().addAll(
                mainImageView,
                mainFallbackBox,
                ringingOverlay,
                pipCard,
                topBar,
                lblRemoteMutedBadge,
                controlDock
        );

        double initW = isVideo ? 960 : 560;
        double initH = isVideo ? 640 : 600;
        Scene scene = new Scene(rootStack, initW, initH);
        var cssUrl = getClass().getResource("/org/example/ungdungchat/ui/styles/base.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        ThemeManager.applyTheme(scene);
        stage.setScene(scene);

        stage.setOnCloseRequest(e -> {
            e.consume();
            handleLocalHangupOrReject();
        });

        refreshStateUI();
    }

    private StackPane buildRingingOverlay(String partnerName, String partnerAvatar, boolean isVideo) {
        StackPane overlay = new StackPane();

        ringingBackdropView = new ImageView();
        ringingBackdropView.setPreserveRatio(true);
        ringingBackdropView.setScaleX(-1);
        ringingBackdropView.fitWidthProperty().bind(overlay.widthProperty());
        ringingBackdropView.fitHeightProperty().bind(overlay.heightProperty());
        ringingBackdropView.setOpacity(0.32);
        ringingBackdropView.setEffect(new GaussianBlur(18));

        Region scrim = new Region();
        scrim.setStyle("-fx-background-color: rgba(8, 11, 18, 0.55);");

        VBox centerBox = new VBox(18);
        centerBox.setAlignment(Pos.CENTER);

        StackPane avatarPulsePane = new StackPane();
        avatarPulsePane.setMinSize(180, 180);
        avatarPulsePane.setMaxSize(180, 180);

        Circle ring1 = new Circle(58);
        ring1.setFill(Color.TRANSPARENT);
        ring1.setStroke(Color.web("#3888FF", 0.55));
        ring1.setStrokeWidth(2.5);

        Circle ring2 = new Circle(58);
        ring2.setFill(Color.TRANSPARENT);
        ring2.setStroke(Color.web("#60A5FA", 0.40));
        ring2.setStrokeWidth(2.0);

        Avatar bigAvatar = new Avatar(partnerName, partnerAvatar, 54, false);
        avatarPulsePane.getChildren().addAll(ring1, ring2, bigAvatar);

        startPulseAnimation(ring1, ring2);

        Label lblName = new Label(partnerName);
        lblName.getStyleClass().add("call-ringing-name");

        String statusText;
        if (isCaller) {
            statusText = isVideo ? "Đang gọi video... Vui lòng chờ phản hồi" : "Đang đổ chuông...";
        } else {
            statusText = isVideo ? "Cuộc gọi Video đến..." : "Cuộc gọi thoại đến...";
        }
        lblRingingStatus = new Label(statusText);
        lblRingingStatus.getStyleClass().add("call-ringing-status");

        centerBox.getChildren().addAll(avatarPulsePane, lblName, lblRingingStatus);

        if (!isCaller) {
            HBox incomingBtns = new HBox(34);
            incomingBtns.setAlignment(Pos.CENTER);
            incomingBtns.setPadding(new Insets(14, 0, 0, 0));

            Button btnReject = createRoundCallButton(Icons.CALL_END, "Từ chối cuộc gọi", "call-ctrl-btn-end");
            btnReject.setOnAction(e -> handleLocalHangupOrReject());
            VBox rejectCol = wrapWithCaption(btnReject, "Từ chối");

            Button btnAccept = createRoundCallButton(isVideo ? Icons.VIDEO_CALL : Icons.PHONE,
                    isVideo ? "Trả lời với Camera" : "Nghe cuộc gọi", "call-ctrl-btn-accept");
            btnAccept.setOnAction(e -> acceptIncomingCall(isVideo));
            VBox acceptCol = wrapWithCaption(btnAccept, isVideo ? "Bật Cam & Nghe" : "Nghe");

            incomingBtns.getChildren().addAll(rejectCol, acceptCol);
            centerBox.getChildren().add(incomingBtns);

            if (isVideo) {
                Button btnAcceptAudioOnly = new Button("Trả lời (Tắt Camera)");
                btnAcceptAudioOnly.getStyleClass().add("call-sub-action-pill");
                btnAcceptAudioOnly.setOnAction(e -> acceptIncomingCall(false));
                centerBox.getChildren().add(btnAcceptAudioOnly);
            }
        }

        overlay.getChildren().addAll(ringingBackdropView, scrim, centerBox);
        return overlay;
    }

    private VBox wrapWithCaption(Button btn, String text) {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);
        Label lbl = new Label(text);
        lbl.setStyle("-fx-text-fill: #E2E8F0; -fx-font-size: 12px; -fx-font-weight: 600;");
        box.getChildren().addAll(btn, lbl);
        return box;
    }

    private void startPulseAnimation(Circle r1, Circle r2) {
        final double[] t = {0.0};
        pulseTimeline = new Timeline(new KeyFrame(Duration.millis(33), e -> {
            t[0] += 0.025;
            double p1 = t[0] % 1.0;
            double p2 = (t[0] + 0.5) % 1.0;

            r1.setScaleX(1.0 + p1 * 0.65);
            r1.setScaleY(1.0 + p1 * 0.65);
            r1.setOpacity(1.0 - p1);

            r2.setScaleX(1.0 + p2 * 0.65);
            r2.setScaleY(1.0 + p2 * 0.65);
            r2.setOpacity(1.0 - p2);
        }));
        pulseTimeline.setCycleCount(Animation.INDEFINITE);
        pulseTimeline.play();
    }

    private void startOutgoingRingTimeout() {
        ringingTimeoutTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (state != CallState.RINGING_OUTGOING || closed.get()) return;
            int sec = ringingSeconds.incrementAndGet();
            if (sec >= OUTGOING_TIMEOUT_SECONDS) {
                ringingTimeoutTimer.stop();
                tonePlayer.playEndTone();
                call.setStatus(CallSession.STATUS_MISSED);
                if (lblRingingStatus != null) {
                    lblRingingStatus.setText("Không có phản hồi — Đã kết thúc");
                }
                client.sendCallSignal(call, EventType.CALL_END);
                PauseTransition delay = new PauseTransition(Duration.millis(1200));
                delay.setOnFinished(ev -> closeSilently());
                delay.play();
            }
        }));
        ringingTimeoutTimer.setCycleCount(Animation.INDEFINITE);
        ringingTimeoutTimer.play();
    }

    private HBox buildTopBar(String partnerName, boolean isVideo) {
        HBox bar = new HBox(10);
        bar.getStyleClass().add("call-top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setMaxHeight(48);
        bar.setMaxWidth(900);

        liveStatusDot = new Circle(5, Color.web("#F59E0B"));
        Label lblPartner = new Label(partnerName);
        lblPartner.getStyleClass().add("call-partner-title");

        lblCallTypeBadge = new Label(isVideo ? "VIDEO HD" : "THOẠI TCP");
        lblCallTypeBadge.getStyleClass().add("call-type-badge");

        lblTimer = new Label("Đang đổ chuông");
        lblTimer.getStyleClass().add("call-timer-pill");

        lblStatsBadge = new Label("0 FPS");
        lblStatsBadge.getStyleClass().add("call-fps-pill");
        lblStatsBadge.setVisible(false);
        lblStatsBadge.setManaged(false);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        btnRetryCam = new Button("Mở lại Cam");
        btnRetryCam.getStyleClass().add("call-sub-action-pill");
        btnRetryCam.setVisible(false);
        btnRetryCam.setManaged(false);
        btnRetryCam.setOnAction(e -> {
            btnRetryCam.setVisible(false);
            btnRetryCam.setManaged(false);
            if (lblPipStatus != null) lblPipStatus.setText("Đang mở camera...");
            videoCaptureService.retryOpenCamera();
        });

        btnSnapshot = new Button();
        btnSnapshot.getStyleClass().add("call-top-icon-btn");
        btnSnapshot.setGraphic(Icons.createIcon(Icons.CAMERA));
        btnSnapshot.setTooltip(new Tooltip("Chụp ảnh khung hình cuộc gọi"));
        btnSnapshot.setVisible(false);
        btnSnapshot.setManaged(false);
        btnSnapshot.setOnAction(e -> takeVideoSnapshot());

        Button btnFullscreen = new Button();
        btnFullscreen.getStyleClass().add("call-top-icon-btn");
        btnFullscreen.setGraphic(Icons.createIcon(Icons.FULLSCREEN));
        btnFullscreen.setTooltip(new Tooltip("Toàn màn hình (hoặc nhấp đúp)"));
        btnFullscreen.setOnAction(e -> stage.setFullScreen(!stage.isFullScreen()));

        bar.getChildren().addAll(
                liveStatusDot, lblPartner, lblCallTypeBadge, lblTimer, lblStatsBadge,
                spacer, btnRetryCam, btnSnapshot, btnFullscreen
        );
        return bar;
    }

    private StackPane buildPipCard() {
        StackPane card = new StackPane();
        card.getStyleClass().add("call-pip-card");
        card.setMinSize(PIP_WIDTH, PIP_HEIGHT);
        card.setPrefSize(PIP_WIDTH, PIP_HEIGHT);
        card.setMaxSize(PIP_WIDTH, PIP_HEIGHT);

        pipImageView = new ImageView();
        pipImageView.setFitWidth(PIP_WIDTH - 4);
        pipImageView.setFitHeight(PIP_HEIGHT - 4);
        pipImageView.setPreserveRatio(false);
        pipImageView.setSmooth(true);
        pipImageView.setScaleX(-1);

        Rectangle clip = new Rectangle(PIP_WIDTH - 4, PIP_HEIGHT - 4);
        clip.setArcWidth(28);
        clip.setArcHeight(28);
        pipImageView.setClip(clip);

        pipOffFallback = new VBox(6);
        pipOffFallback.setAlignment(Pos.CENTER);
        pipFallbackAvatar = new Avatar(getLocalDisplayName(), getLocalAvatarUrl(), 24, false);
        lblPipStatus = new Label("Đang khởi động cam...");
        lblPipStatus.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 11px;");
        pipOffFallback.getChildren().addAll(pipFallbackAvatar, lblPipStatus);

        HBox badgeRow = new HBox(6);
        badgeRow.setAlignment(Pos.CENTER_LEFT);
        badgeRow.setPickOnBounds(false);
        lblPipNameTag = new Label("Bạn");
        lblPipNameTag.getStyleClass().add("call-pip-badge");

        lblPipMuteBadge = new Label("🔇");
        lblPipMuteBadge.getStyleClass().add("call-pip-badge");
        lblPipMuteBadge.setStyle("-fx-background-color: rgba(239, 68, 68, 0.85); -fx-text-fill: white; -fx-background-radius: 10; -fx-padding: 2 6; -fx-font-size: 10px;");
        lblPipMuteBadge.setVisible(false);
        lblPipMuteBadge.setManaged(false);
        badgeRow.getChildren().addAll(lblPipNameTag, lblPipMuteBadge);

        StackPane.setAlignment(badgeRow, Pos.BOTTOM_LEFT);
        StackPane.setMargin(badgeRow, new Insets(0, 0, 8, 8));

        lblPipSwapHint = new Label("⇄ Đổi góc nhìn");
        lblPipSwapHint.getStyleClass().add("call-pip-hint");
        lblPipSwapHint.setVisible(false);
        StackPane.setAlignment(lblPipSwapHint, Pos.TOP_RIGHT);
        StackPane.setMargin(lblPipSwapHint, new Insets(8, 8, 0, 0));

        card.setOnMouseEntered(e -> lblPipSwapHint.setVisible(state == CallState.CONNECTED));
        card.setOnMouseExited(e -> lblPipSwapHint.setVisible(false));

        card.getChildren().addAll(pipImageView, pipOffFallback, badgeRow, lblPipSwapHint);
        enablePipDragAndSwap(card);
        return card;
    }

    private void enablePipDragAndSwap(StackPane card) {
        final double[] dragState = new double[5]; // startX, startY, tx, ty, movedDist
        card.setOnMousePressed(e -> {
            dragState[0] = e.getSceneX();
            dragState[1] = e.getSceneY();
            dragState[2] = card.getTranslateX();
            dragState[3] = card.getTranslateY();
            dragState[4] = 0;
        });
        card.setOnMouseDragged(e -> {
            double dx = e.getSceneX() - dragState[0];
            double dy = e.getSceneY() - dragState[1];
            dragState[4] = Math.hypot(dx, dy);
            double maxLeft = -(rootStack.getWidth() - card.getWidth() - 16);
            double maxUp = -(rootStack.getHeight() - card.getHeight() - 80);
            double nextX = Math.max(maxLeft, Math.min(-12, dragState[2] + dx));
            double nextY = Math.max(maxUp, Math.min(-92, dragState[3] + dy));
            card.setTranslateX(nextX);
            card.setTranslateY(nextY);
        });
        card.setOnMouseReleased(e -> {
            if (dragState[4] < 6.0 && state == CallState.CONNECTED) {
                swappedView = !swappedView;
                renderConnectedVideoViews();
            }
        });
    }

    /** Tính viewport crop chính giữa để ảnh camera không bị méo tỉ lệ trong khung PiP */
    private static void applyCoverViewport(ImageView view, Image img, double boxW, double boxH) {
        if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) {
            view.setViewport(null);
            return;
        }
        double imgW = img.getWidth();
        double imgH = img.getHeight();
        double boxRatio = boxW / boxH;
        double imgRatio = imgW / imgH;

        if (Math.abs(imgRatio - boxRatio) < 0.01) {
            view.setViewport(null);
            return;
        }

        if (imgRatio > boxRatio) {
            double cropW = imgH * boxRatio;
            double x = (imgW - cropW) / 2.0;
            view.setViewport(new Rectangle2D(x, 0, cropW, imgH));
        } else {
            double cropH = imgW / boxRatio;
            double y = (imgH - cropH) / 2.0;
            view.setViewport(new Rectangle2D(0, y, imgW, cropH));
        }
    }

    private HBox buildControlDock(boolean isVideo) {
        HBox dock = new HBox(16);
        dock.getStyleClass().add("call-control-dock");
        dock.setAlignment(Pos.CENTER);
        dock.setMaxHeight(72);
        dock.setMaxWidth(Region.USE_PREF_SIZE);

        btnMic = createRoundCallButton(Icons.MIC, "Tắt / Bật Micro", "call-ctrl-btn");
        btnMic.setOnAction(e -> toggleMic());

        btnCam = createRoundCallButton(localVideoEnabled ? Icons.VIDEO_CALL : Icons.VIDEO_OFF,
                "Bật / Tắt Camera", "call-ctrl-btn");
        if (!localVideoEnabled) {
            btnCam.getStyleClass().add("call-ctrl-btn-off");
        }
        btnCam.setOnAction(e -> toggleCamera());

        btnSwitchCam = createRoundCallButton(Icons.SWITCH_CAMERA, "Đổi / Thử lại Camera", "call-ctrl-btn");
        btnSwitchCam.setOnAction(e -> switchOrRetryCamera());
        btnSwitchCam.setVisible(isVideo);
        btnSwitchCam.setManaged(isVideo);

        Button btnHangup = createRoundCallButton(Icons.CALL_END, "Kết thúc cuộc gọi", "call-ctrl-btn-end");
        btnHangup.setOnAction(e -> handleLocalHangupOrReject());

        dock.getChildren().addAll(btnMic, btnCam, btnSwitchCam, btnHangup);
        return dock;
    }

    private Button createRoundCallButton(String iconPath, String tooltip, String styleClass) {
        Button btn = new Button();
        btn.getStyleClass().add(styleClass);
        SVGPath svg = Icons.createIcon(iconPath);
        svg.setScaleX(1.15);
        svg.setScaleY(1.15);
        btn.setGraphic(svg);
        btn.setTooltip(new Tooltip(tooltip));
        return btn;
    }

    private void setButtonIcon(Button btn, String iconPath) {
        if (btn == null) return;
        SVGPath svg = Icons.createIcon(iconPath);
        svg.setScaleX(1.15);
        svg.setScaleY(1.15);
        btn.setGraphic(svg);
    }

    // =========================================================================
    // Call Lifecycle Transitions
    // =========================================================================

    private void acceptIncomingCall(boolean withVideo) {
        if (closed.get() || state != CallState.RINGING_INCOMING) return;
        tonePlayer.stop();

        User me = client.getCurrentUser();
        if (me != null) {
            call.setReceiverId(me.getId());
            call.setReceiverName(me.getDisplayName());
            call.setReceiverAvatar(me.getAvatarUrl());
        }
        this.localVideoEnabled = withVideo;
        call.setVideoEnabled(withVideo);
        call.setAudioMuted(localAudioMuted);
        call.setStatus(CallSession.STATUS_CONNECTED);

        setButtonIcon(btnCam, withVideo ? Icons.VIDEO_CALL : Icons.VIDEO_OFF);
        if (withVideo) {
            btnCam.getStyleClass().remove("call-ctrl-btn-off");
        } else if (!btnCam.getStyleClass().contains("call-ctrl-btn-off")) {
            btnCam.getStyleClass().add("call-ctrl-btn-off");
        }

        client.sendCallSignal(call, EventType.CALL_ACCEPT);
        transitionToConnected();
    }

    /** Gọi từ ChatController khi nhận CALL_ACCEPT từ người nhận */
    public void onPeerAccepted(CallSession updatedCall) {
        if (closed.get()) return;
        if (updatedCall != null) {
            if (updatedCall.getReceiverId() != null && !updatedCall.getReceiverId().isBlank()) {
                call.setReceiverId(updatedCall.getReceiverId());
            }
            if (updatedCall.getReceiverName() != null && !updatedCall.getReceiverName().isBlank()) {
                call.setReceiverName(updatedCall.getReceiverName());
            }
            this.remoteVideoEnabled = updatedCall.isVideoEnabled();
            this.remoteAudioMuted = updatedCall.isAudioMuted();
        }
        Platform.runLater(this::transitionToConnected);
    }

    /** Gọi từ ChatController khi nhận CALL_MEDIA_STATE từ đối phương */
    public void onPeerMediaStateChanged(CallSession mediaUpdate) {
        if (closed.get() || mediaUpdate == null) return;
        Platform.runLater(() -> {
            this.remoteVideoEnabled = mediaUpdate.isVideoEnabled();
            this.remoteAudioMuted = mediaUpdate.isAudioMuted();
            if (!remoteVideoEnabled) {
                hasReceivedRemoteVideoFrame = false;
                latestRemoteFxImage = null;
            }
            updateCallTypeBadge();
            renderConnectedVideoViews();
        });
    }

    /** Gọi từ ChatController khi đối phương từ chối hoặc kết thúc cuộc gọi */
    public void onPeerEnded(String signalType, String statusHint) {
        Platform.runLater(() -> {
            if (closed.get()) return;
            tonePlayer.playEndTone();
            if (ringingTimeoutTimer != null) ringingTimeoutTimer.stop();

            if (state != CallState.CONNECTED) {
                String reason;
                if (CallSession.STATUS_MISSED.equals(statusHint)) {
                    call.setStatus(CallSession.STATUS_MISSED);
                    reason = "Người nhận hiện không trực tuyến";
                } else if (EventType.CALL_REJECT.equals(signalType)) {
                    call.setStatus(CallSession.STATUS_REJECTED);
                    reason = "Cuộc gọi bị từ chối";
                } else {
                    call.setStatus(CallSession.STATUS_MISSED);
                    reason = "Cuộc gọi đã kết thúc";
                }
                if (lblRingingStatus != null) {
                    lblRingingStatus.setText(reason);
                }
                if (lblTimer != null) {
                    lblTimer.setText(reason);
                }
                PauseTransition delay = new PauseTransition(Duration.millis(1250));
                delay.setOnFinished(e -> closeSilently());
                delay.play();
            } else {
                call.setStatus(CallSession.STATUS_ENDED);
                closeSilently();
            }
        });
    }

    /** Nhận khung hình JPEG từ ChatClient receive thread */
    public void onRemoteVideoFrame(byte[] jpegBytes) {
        if (closed.get() || jpegBytes == null || jpegBytes.length == 0) return;
        receivedBytesPerSec.addAndGet(jpegBytes.length);
        pendingIncomingVideo.set(jpegBytes);
        incomingSignal.release();
    }

    private void transitionToConnected() {
        if (state == CallState.CONNECTED || closed.get()) return;
        state = CallState.CONNECTED;
        call.setStatus(CallSession.STATUS_CONNECTED);

        tonePlayer.stop();
        if (ringingTimeoutTimer != null) ringingTimeoutTimer.stop();
        if (pulseTimeline != null) pulseTimeline.stop();

        if (stage.getWidth() < 800 && (localVideoEnabled || remoteVideoEnabled)) {
            stage.setWidth(960);
            stage.setHeight(640);
            stage.centerOnScreen();
        }

        startConnectedMedia();
        startCallTimers();
        refreshStateUI();
    }

    private void startConnectedMedia() {
        if (!mediaStarted.compareAndSet(false, true)) return;

        String peerId = getPeerUserId();
        audioRecorder.setCallAudioMuted(localAudioMuted);
        audioRecorder.setCallAudioLevelConsumer(level -> Platform.runLater(() -> {
            if (closed.get() || pipCard == null) return;
            boolean speaking = !localAudioMuted && level > 0.08;
            if (speaking) {
                if (!pipCard.getStyleClass().contains("call-pip-speaking")) {
                    pipCard.getStyleClass().add("call-pip-speaking");
                }
            } else {
                pipCard.getStyleClass().remove("call-pip-speaking");
            }
        }));
        audioRecorder.startCallAudioStreaming(chunk -> {
            if (!closed.get() && state == CallState.CONNECTED) {
                client.sendAudioData(peerId, chunk);
            }
        });

        if (localVideoEnabled) {
            startLocalCameraCapture(true);
        } else {
            videoCaptureService.setNetworkStreamingEnabled(false);
        }

        sendMediaStateSignal();
    }

    private void startLocalCameraCapture(boolean enableNetworkStream) {
        videoCaptureService.setNetworkStreamingEnabled(enableNetworkStream);
        videoCaptureService.start(
                fxImg -> Platform.runLater(() -> {
                    if (closed.get()) return;
                    latestLocalFxImage = fxImg;
                    if (state == CallState.RINGING_OUTGOING && ringingBackdropView != null) {
                        ringingBackdropView.setImage(fxImg);
                    }
                    if (localVideoEnabled && state == CallState.CONNECTED) {
                        renderConnectedVideoViews();
                    }
                }),
                jpegBytes -> {
                    if (closed.get() || state != CallState.CONNECTED || !localVideoEnabled) return;
                    pendingOutgoingVideo.set(jpegBytes);
                    outgoingSignal.release();
                },
                status -> Platform.runLater(() -> {
                    if (closed.get()) return;
                    if (status.startsWith("CAMERA_READY:")) {
                        if (btnRetryCam != null) {
                            btnRetryCam.setVisible(false);
                            btnRetryCam.setManaged(false);
                        }
                        renderConnectedVideoViews();
                    } else if ("CAMERA_OFF".equals(status)) {
                        latestLocalFxImage = null;
                        renderConnectedVideoViews();
                    } else {
                        latestLocalFxImage = null;
                        if (lblPipStatus != null) lblPipStatus.setText(status);
                        if (btnRetryCam != null && state == CallState.CONNECTED) {
                            btnRetryCam.setVisible(true);
                            btnRetryCam.setManaged(true);
                        }
                        renderConnectedVideoViews();
                    }
                })
        );
    }

    private void startWorkerThreads() {
        outgoingThread = new Thread(() -> {
            while (!closed.get()) {
                try {
                    outgoingSignal.acquire();
                    outgoingSignal.drainPermits();
                    byte[] frame = pendingOutgoingVideo.getAndSet(null);
                    if (frame != null && state == CallState.CONNECTED && localVideoEnabled) {
                        String peerId = getPeerUserId();
                        if (!peerId.isEmpty()) {
                            client.sendVideoData(peerId, frame);
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "video-call-send-thread");
        outgoingThread.setDaemon(true);
        outgoingThread.start();

        decodeThread = new Thread(() -> {
            while (!closed.get()) {
                try {
                    incomingSignal.acquire();
                    incomingSignal.drainPermits();
                    byte[] jpeg = pendingIncomingVideo.getAndSet(null);
                    if (jpeg != null && !closed.get()) {
                        Image img = new Image(new ByteArrayInputStream(jpeg));
                        if (!img.isError()) {
                            receivedFrameCount.incrementAndGet();
                            Platform.runLater(() -> {
                                if (closed.get()) return;
                                remoteVideoEnabled = true;
                                hasReceivedRemoteVideoFrame = true;
                                latestRemoteFxImage = img;
                                updateCallTypeBadge();
                                renderConnectedVideoViews();
                            });
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception ignored) {}
            }
        }, "video-call-decode-thread");
        decodeThread.setDaemon(true);
        decodeThread.start();
    }

    private void startCallTimers() {
        callTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            int sec = callSeconds.incrementAndGet();
            if (lblTimer != null) {
                lblTimer.setText(TimeFormatter.formatDuration(sec));
            }
        }));
        callTimer.setCycleCount(Animation.INDEFINITE);
        callTimer.play();

        statsTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            int fps = receivedFrameCount.getAndSet(0);
            long bytes = receivedBytesPerSec.getAndSet(0);
            if (lblStatsBadge != null) {
                boolean showStats = state == CallState.CONNECTED && (remoteVideoEnabled || fps > 0);
                lblStatsBadge.setVisible(showStats);
                lblStatsBadge.setManaged(showStats);
                long kbps = bytes / 1024;
                lblStatsBadge.setText(fps + " FPS · " + kbps + " KB/s");
            }
        }));
        statsTimer.setCycleCount(Animation.INDEFINITE);
        statsTimer.play();
    }

    private void updateCallTypeBadge() {
        if (lblCallTypeBadge != null) {
            lblCallTypeBadge.setText(isVideoCall() ? "VIDEO HD" : "THOẠI TCP");
        }
    }

    private void refreshStateUI() {
        boolean isConnected = (state == CallState.CONNECTED);
        ringingOverlay.setVisible(!isConnected);
        ringingOverlay.setManaged(!isConnected);

        boolean showDock = (state == CallState.RINGING_OUTGOING || state == CallState.CONNECTED);
        controlDock.setVisible(showDock);
        controlDock.setManaged(showDock);

        updateCallTypeBadge();

        if (isConnected) {
            liveStatusDot.setFill(Color.web("#22C55E"));
            lblTimer.setText("00:00");
            boolean showPip = localVideoEnabled || isVideoCall();
            pipCard.setVisible(showPip);
            pipCard.setManaged(showPip);
            if (btnSwitchCam != null) {
                btnSwitchCam.setVisible(localVideoEnabled);
                btnSwitchCam.setManaged(localVideoEnabled);
            }
            if (btnSnapshot != null) {
                boolean canSnap = isVideoCall();
                btnSnapshot.setVisible(canSnap);
                btnSnapshot.setManaged(canSnap);
            }
            renderConnectedVideoViews();
        } else {
            liveStatusDot.setFill(Color.web("#F59E0B"));
            pipCard.setVisible(false);
        }
    }

    /** Cập nhật hiển thị cho cả khung chính và khung PiP (hỗ trợ hoán đổi vị trí) */
    private void renderConnectedVideoViews() {
        if (state != CallState.CONNECTED) {
            mainImageView.setVisible(false);
            mainFallbackBox.setVisible(false);
            return;
        }

        boolean showLocalInMain = swappedView;
        boolean mainHasVideo = showLocalInMain
                ? (localVideoEnabled && latestLocalFxImage != null)
                : (remoteVideoEnabled && hasReceivedRemoteVideoFrame && latestRemoteFxImage != null);

        if (mainHasVideo) {
            Image mainImg = showLocalInMain ? latestLocalFxImage : latestRemoteFxImage;
            mainImageView.setImage(mainImg);
            mainImageView.setScaleX(showLocalInMain ? -1 : 1);
            mainImageView.setVisible(true);
            mainFallbackBox.setVisible(false);
        } else {
            mainImageView.setVisible(false);
            mainFallbackBox.setVisible(true);
            if (showLocalInMain) {
                mainFallbackAvatar.setAvatar(getLocalDisplayName(), getLocalAvatarUrl());
                lblMainFallbackName.setText(getLocalDisplayName() + " (Bạn)");
                lblMainFallbackSub.setText(localVideoEnabled ? "Đang mở camera..." : "Camera của bạn đang tắt");
            } else {
                mainFallbackAvatar.setAvatar(getPartnerName(), getPartnerAvatar());
                lblMainFallbackName.setText(getPartnerName());
                if (!remoteVideoEnabled) {
                    lblMainFallbackSub.setText(isVideoCall() ? "Đối phương đã tắt camera" : "Cuộc gọi thoại đang diễn ra");
                } else {
                    lblMainFallbackSub.setText("Đang kết nối hình ảnh từ đối phương...");
                }
            }
        }

        // Cập nhật PiP (hiển thị bên còn lại so với main)
        boolean pipShowRemote = swappedView;
        boolean pipHasVideo = pipShowRemote
                ? (remoteVideoEnabled && hasReceivedRemoteVideoFrame && latestRemoteFxImage != null)
                : (localVideoEnabled && latestLocalFxImage != null);

        if (pipHasVideo) {
            Image pipImg = pipShowRemote ? latestRemoteFxImage : latestLocalFxImage;
            pipImageView.setImage(pipImg);
            applyCoverViewport(pipImageView, pipImg, PIP_WIDTH - 4, PIP_HEIGHT - 4);
            pipImageView.setScaleX(pipShowRemote ? 1 : -1);
            pipImageView.setVisible(true);
            pipOffFallback.setVisible(false);
        } else {
            pipImageView.setVisible(false);
            pipOffFallback.setVisible(true);
            if (pipShowRemote) {
                pipFallbackAvatar.setAvatar(getPartnerName(), getPartnerAvatar());
                lblPipStatus.setText(remoteVideoEnabled ? "Chờ hình ảnh..." : "Cam đối phương tắt");
            } else {
                pipFallbackAvatar.setAvatar(getLocalDisplayName(), getLocalAvatarUrl());
                if (!localVideoEnabled) {
                    lblPipStatus.setText("Camera đang tắt");
                }
            }
        }

        if (lblPipNameTag != null) {
            lblPipNameTag.setText(pipShowRemote ? getPartnerName() : "Bạn");
        }
        if (lblPipMuteBadge != null) {
            boolean pipMuted = pipShowRemote ? remoteAudioMuted : localAudioMuted;
            lblPipMuteBadge.setVisible(pipMuted);
            lblPipMuteBadge.setManaged(pipMuted);
        }
        if (lblRemoteMutedBadge != null) {
            lblRemoteMutedBadge.setVisible(remoteAudioMuted);
            lblRemoteMutedBadge.setManaged(remoteAudioMuted);
        }
        if (btnSnapshot != null) {
            boolean hasAnyFrame = (latestRemoteFxImage != null || latestLocalFxImage != null);
            btnSnapshot.setVisible(isVideoCall());
            btnSnapshot.setManaged(isVideoCall());
            btnSnapshot.setDisable(!hasAnyFrame);
        }
    }

    // =========================================================================
    // User Actions (Mic, Cam, Switch Cam, Snapshot, Hangup)
    // =========================================================================

    private void toggleMic() {
        localAudioMuted = !localAudioMuted;
        audioRecorder.setCallAudioMuted(localAudioMuted);
        setButtonIcon(btnMic, localAudioMuted ? Icons.MIC_OFF : Icons.MIC);
        if (localAudioMuted) {
            if (!btnMic.getStyleClass().contains("call-ctrl-btn-off")) {
                btnMic.getStyleClass().add("call-ctrl-btn-off");
            }
        } else {
            btnMic.getStyleClass().remove("call-ctrl-btn-off");
        }
        if (state == CallState.CONNECTED) {
            renderConnectedVideoViews();
            sendMediaStateSignal();
        }
    }

    private void toggleCamera() {
        localVideoEnabled = !localVideoEnabled;
        setButtonIcon(btnCam, localVideoEnabled ? Icons.VIDEO_CALL : Icons.VIDEO_OFF);
        if (localVideoEnabled) {
            btnCam.getStyleClass().remove("call-ctrl-btn-off");
            if (state == CallState.CONNECTED) {
                if (stage.getWidth() < 800) {
                    stage.setWidth(960);
                    stage.setHeight(640);
                    stage.centerOnScreen();
                }
                pipCard.setVisible(true);
                pipCard.setManaged(true);
            }
            if (btnSwitchCam != null) {
                btnSwitchCam.setVisible(true);
                btnSwitchCam.setManaged(true);
            }
            startLocalCameraCapture(state == CallState.CONNECTED);
            videoCaptureService.setCameraEnabled(true);
        } else {
            if (!btnCam.getStyleClass().contains("call-ctrl-btn-off")) {
                btnCam.getStyleClass().add("call-ctrl-btn-off");
            }
            latestLocalFxImage = null;
            videoCaptureService.setCameraEnabled(false);
            if (ringingBackdropView != null) ringingBackdropView.setImage(null);
        }
        updateCallTypeBadge();
        if (state == CallState.CONNECTED) {
            renderConnectedVideoViews();
            sendMediaStateSignal();
        }
    }

    private void switchOrRetryCamera() {
        List<String> cams = VideoCaptureService.getAvailableCameraNames();
        if (cams.size() > 1) {
            currentCameraIndex = (currentCameraIndex + 1) % cams.size();
            videoCaptureService.switchCamera(currentCameraIndex);
            if (lblPipStatus != null) lblPipStatus.setText("Đang chuyển camera...");
        } else {
            videoCaptureService.retryOpenCamera();
            if (lblPipStatus != null) lblPipStatus.setText("Đang kết nối lại camera...");
        }
    }

    private void takeVideoSnapshot() {
        Image target = swappedView
                ? (latestLocalFxImage != null ? latestLocalFxImage : latestRemoteFxImage)
                : (latestRemoteFxImage != null ? latestRemoteFxImage : latestLocalFxImage);
        if (target == null) {
            showInCallToast("Chưa có khung hình để chụp");
            return;
        }

        try {
            File dir = new File("call_snapshots");
            if (!dir.exists()) dir.mkdirs();
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            File outFile = new File(dir, "call_snap_" + ts + ".png");

            int w = (int) target.getWidth();
            int h = (int) target.getHeight();
            PixelReader pr = target.getPixelReader();
            if (pr == null || w <= 0 || h <= 0) return;

            BufferedImage bImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            int[] row = new int[w];
            for (int y = 0; y < h; y++) {
                pr.getPixels(0, y, w, 1, javafx.scene.image.PixelFormat.getIntArgbInstance(), row, 0, w);
                bImg.setRGB(0, y, w, 1, row, 0, w);
            }
            ImageIO.write(bImg, "png", outFile);
            showInCallToast("📸 Đã lưu ảnh chụp: " + outFile.getPath());
        } catch (Exception ex) {
            showInCallToast("Không thể lưu ảnh: " + ex.getMessage());
        }
    }

    private void showInCallToast(String text) {
        Label toast = new Label(text);
        toast.getStyleClass().add("call-in-toast");
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 108, 0));
        toast.setOpacity(0);
        rootStack.getChildren().add(toast);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(180), toast);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        PauseTransition hold = new PauseTransition(Duration.millis(2200));
        FadeTransition fadeOut = new FadeTransition(Duration.millis(250), toast);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        SequentialTransition seq = new SequentialTransition(fadeIn, hold, fadeOut);
        seq.setOnFinished(e -> rootStack.getChildren().remove(toast));
        seq.play();
    }

    private void sendMediaStateSignal() {
        call.setVideoEnabled(localVideoEnabled);
        call.setAudioMuted(localAudioMuted);
        client.sendCallSignal(call, EventType.CALL_MEDIA_STATE);
    }

    private void handleLocalHangupOrReject() {
        if (closed.get()) return;
        tonePlayer.playEndTone();
        String signal = (state == CallState.RINGING_INCOMING) ? EventType.CALL_REJECT : EventType.CALL_END;
        if (state == CallState.RINGING_INCOMING) {
            call.setStatus(CallSession.STATUS_REJECTED);
        } else if (state == CallState.RINGING_OUTGOING) {
            call.setStatus(CallSession.STATUS_MISSED);
        } else {
            call.setStatus(CallSession.STATUS_ENDED);
        }
        client.sendCallSignal(call, signal);
        closeSilently();
    }

    public void closeSilently() {
        if (!closed.compareAndSet(false, true)) return;
        CallState prevState = state;
        state = CallState.ENDED;

        tonePlayer.stop();
        if (ringingTimeoutTimer != null) ringingTimeoutTimer.stop();
        if (pulseTimeline != null) pulseTimeline.stop();
        if (callTimer != null) callTimer.stop();
        if (statsTimer != null) statsTimer.stop();

        videoCaptureService.stop();
        audioRecorder.stopCallAudioStreaming();
        audioPlayer.stopPlayback();

        if (outgoingThread != null) outgoingThread.interrupt();
        if (decodeThread != null) decodeThread.interrupt();

        Platform.runLater(() -> {
            if (stage.isShowing()) {
                stage.close();
            }
            if (onCallFinished != null) {
                int duration = (prevState == CallState.CONNECTED) ? Math.max(1, callSeconds.get()) : 0;
                onCallFinished.accept(call, duration);
            }
        });
    }
}

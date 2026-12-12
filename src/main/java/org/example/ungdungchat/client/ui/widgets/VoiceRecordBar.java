package org.example.ungdungchat.client.ui.widgets;

import org.example.ungdungchat.client.ui.widgets.Icons;
import org.example.ungdungchat.client.ui.theme.TimeFormatter;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import org.example.ungdungchat.client.media.AudioRecorder;

import java.io.File;
import java.util.function.BiConsumer;

/**
 * Thanh ghi âm tin nhắn thoại thời gian thực (VoiceRecordBar) theo chuẩn Telegram/Messenger.
 *
 * <p>Thay thế khung nhập tin khi người dùng nhấn nút Micro, hiển thị chấm đỏ nhấp nháy,
 * đồng hồ đếm giây thời gian thực (0:01, 0:02...), nút huỷ (thùng rác) và nút gửi.</p>
 *
 * @author Senior JavaFX Developer
 */
public class VoiceRecordBar extends HBox {

    private final AudioRecorder audioRecorder;
    private final Runnable onCancelCallback;
    private final BiConsumer<File, Integer> onSendCallback;

    private final Label lblTime;
    private final Timeline recordTimeline;
    private int elapsedSeconds = 0;

    public VoiceRecordBar(AudioRecorder audioRecorder,
                          Runnable onCancelCallback,
                          BiConsumer<File, Integer> onSendCallback) {
        super(12);
        this.audioRecorder = audioRecorder;
        this.onCancelCallback = onCancelCallback;
        this.onSendCallback = onSendCallback;

        setAlignment(Pos.CENTER_LEFT);
        setStyle("-fx-background-color: -color-surface; -fx-padding: 6 12; "
                + "-fx-background-radius: 20px; -fx-border-color: -color-danger; -fx-border-radius: 20px;");

        // Chấm đỏ nhấp nháy
        Circle redDot = new Circle(5, javafx.scene.paint.Color.web("#FA383E"));
        Timeline blinkTimeline = new Timeline(
                new KeyFrame(Duration.millis(500), e -> redDot.setOpacity(0.2)),
                new KeyFrame(Duration.millis(1000), e -> redDot.setOpacity(1.0))
        );
        blinkTimeline.setCycleCount(Timeline.INDEFINITE);
        blinkTimeline.play();

        Label lblStatus = new Label("Đang ghi âm thoại...");
        lblStatus.setStyle("-fx-text-fill: -color-danger; -fx-font-weight: bold; -fx-font-size: 13px;");

        lblTime = new Label("00:00");
        lblTime.setStyle("-fx-text-fill: -color-text; -fx-font-weight: bold; -fx-font-size: 13px;");

        recordTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            elapsedSeconds++;
            lblTime.setText(TimeFormatter.formatDuration(elapsedSeconds));
        }));
        recordTimeline.setCycleCount(Timeline.INDEFINITE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Nút Huỷ (Thùng rác)
        Button btnCancel = new Button();
        btnCancel.getStyleClass().add("btn-icon-round");
        btnCancel.setGraphic(Icons.createIcon(Icons.TRASH));
        btnCancel.setTooltip(new Tooltip("Huỷ ghi âm"));
        btnCancel.setOnAction(e -> cancelRecording());

        // Nút Gửi (Mũi tên gửi)
        Button btnSend = new Button();
        btnSend.getStyleClass().addAll("btn-icon-round", "btn-primary");
        btnSend.setGraphic(Icons.createIcon(Icons.SEND));
        btnSend.setTooltip(new Tooltip("Gửi tin nhắn thoại"));
        btnSend.setOnAction(e -> finishAndSendRecording());

        getChildren().addAll(redDot, lblStatus, lblTime, spacer, btnCancel, btnSend);
    }

    /** Bắt đầu phiên ghi âm mới */
    public void startRecording() {
        elapsedSeconds = 0;
        lblTime.setText("00:00");
        recordTimeline.playFromStart();
        boolean started = audioRecorder.startVoiceRecording();
        if (!started) {
            cancelRecording();
        }
    }

    /** Huỷ phiên ghi âm và xóa file tạm */
    public void cancelRecording() {
        recordTimeline.stop();
        File file = audioRecorder.stopVoiceRecording();
        if (file != null && file.exists()) {
            file.delete();
        }
        if (onCancelCallback != null) {
            onCancelCallback.run();
        }
    }

    /** Kết thúc ghi âm và kích hoạt gửi file */
    public void finishAndSendRecording() {
        recordTimeline.stop();
        File file = audioRecorder.stopVoiceRecording();
        int finalDuration = Math.max(1, elapsedSeconds);
        if (onSendCallback != null && file != null && file.exists()) {
            onSendCallback.accept(file, finalDuration);
        }
    }
}

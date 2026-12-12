package org.example.ungdungchat.client.ui.widgets;

import org.example.ungdungchat.client.ui.widgets.Icons;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.example.ungdungchat.client.media.AudioPlayer;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Component hiển thị tin nhắn âm thanh thoại với sóng âm (waveform thanh dọc),
 * nút play/pause vector và thời lượng dạng mm:ss.
 *
 * @author Senior JavaFX Developer
 */
public class VoiceBubble extends HBox {

    private static final int[] WAVEFORM_HEIGHTS = {
            6, 10, 16, 22, 14, 8, 18, 24, 16, 12, 20, 26, 18, 10, 14, 22, 28, 16, 8, 12, 18, 14, 8, 6
    };

    private final Button btnPlayPause;
    private final Label lblDuration;
    private final List<Region> waveBars = new ArrayList<>();
    private final Timeline playAnimation;
    private final boolean isMine;
    private boolean isPlaying = false;
    private int playStep = 0;

    public VoiceBubble(File audioFile, int durationSeconds, AudioPlayer audioPlayer) {
        this(audioFile, durationSeconds, audioPlayer, false);
    }

    public VoiceBubble(File audioFile, int durationSeconds, AudioPlayer audioPlayer, boolean isMine) {
        super(10);
        this.isMine = isMine;
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("voice-bubble-card");

        btnPlayPause = new Button();
        btnPlayPause.getStyleClass().add("btn-voice-play");
        updatePlayButtonGraphic(false);

        // Thanh sóng âm dạng các cột dọc
        HBox waveformBox = new HBox(3);
        waveformBox.setAlignment(Pos.CENTER_LEFT);
        waveformBox.setPrefHeight(30);

        for (int h : WAVEFORM_HEIGHTS) {
            Region bar = new Region();
            bar.setPrefWidth(3);
            bar.setMinWidth(3);
            bar.setMaxWidth(3);
            bar.setPrefHeight(h);
            bar.setMaxHeight(h);
            bar.setStyle(getWaveBarStyle(false));
            waveBars.add(bar);
            waveformBox.getChildren().add(bar);
        }

        String timeText = String.format("%02d:%02d", durationSeconds / 60, durationSeconds % 60);
        lblDuration = new Label(timeText);
        lblDuration.getStyleClass().add("voice-duration-lbl");
        if (isMine) {
            lblDuration.setStyle("-fx-font-size: 11px; -fx-text-fill: rgba(255, 255, 255, 0.9); -fx-font-weight: bold;");
        } else {
            lblDuration.setStyle("-fx-font-size: 11px; -fx-text-fill: -color-text-secondary; -fx-font-weight: bold;");
        }

        VBox contentBox = new VBox(3);
        contentBox.setAlignment(Pos.CENTER_LEFT);
        contentBox.getChildren().addAll(waveformBox, lblDuration);

        // Hiệu ứng chạy sóng âm khi phát nhạc
        playAnimation = new Timeline(new KeyFrame(Duration.millis(120), e -> {
            playStep = (playStep + 1) % (waveBars.size() + 1);
            for (int i = 0; i < waveBars.size(); i++) {
                waveBars.get(i).setStyle(getWaveBarStyle(i <= playStep));
            }
        }));
        playAnimation.setCycleCount(Timeline.INDEFINITE);

        btnPlayPause.setOnAction(e -> {
            if (!isPlaying) {
                if (audioFile != null && audioFile.exists() && audioPlayer != null) {
                    audioPlayer.playWavFile(audioFile);
                    isPlaying = true;
                    updatePlayButtonGraphic(true);
                    playStep = 0;
                    playAnimation.play();
                }
            } else {
                if (audioPlayer != null) {
                    audioPlayer.stopPlayback();
                }
                stopPlaybackVisual();
            }
        });

        getChildren().addAll(btnPlayPause, contentBox);
    }

    private void updatePlayButtonGraphic(boolean paused) {
        javafx.scene.shape.SVGPath icon = Icons.createIcon(paused ? Icons.PAUSE : Icons.PLAY);
        if (isMine) {
            icon.setStyle("-fx-fill: white;");
        } else {
            icon.setStyle("-fx-fill: -color-accent;");
        }
        btnPlayPause.setGraphic(icon);
    }

    private String getWaveBarStyle(boolean active) {
        if (isMine) {
            return active
                    ? "-fx-background-color: rgba(255, 255, 255, 1.0); -fx-background-radius: 2px;"
                    : "-fx-background-color: rgba(255, 255, 255, 0.55); -fx-background-radius: 2px;";
        } else {
            return active
                    ? "-fx-background-color: -color-accent; -fx-background-radius: 2px; -fx-opacity: 1.0;"
                    : "-fx-background-color: -color-accent; -fx-background-radius: 2px; -fx-opacity: 0.45;";
        }
    }

    /** Dừng hiệu ứng sóng âm và đặt lại nút Play */
    public void stopPlaybackVisual() {
        isPlaying = false;
        updatePlayButtonGraphic(false);
        playAnimation.stop();
        for (Region bar : waveBars) {
            bar.setStyle(getWaveBarStyle(false));
        }
    }
}

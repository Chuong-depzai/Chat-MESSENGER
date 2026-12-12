/*
 * From Uiverse.io by Cobp - https://uiverse.io/cowardly-goat-90
 * MIT License, Copyright (c) Cobp (Fabio Cobb)
 */
package org.example.ungdungchat.client.ui.widgets;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.*;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/**
 * Animated AI Voice Orb Panel (adapted from Uiverse cowardly-goat-90).
 * Displays a 300x300 floating modal with orbiting color gradients,
 * spinning ring outlines, pulsing wave circles, and Send/Cancel controls.
 */
public class VoiceOrbPanel extends VBox {

    private final Label lblTitle = new Label("Đang ghi âm...");
    private final Label lblHint = new Label("Bấm để huỷ");

    private final Circle waveCircle1 = new Circle(45);
    private final Circle waveCircle2 = new Circle(45);

    private final Circle orbC1 = new Circle(50);
    private final Circle orbC2 = new Circle(35);
    private final Circle orbC3 = new Circle(45);
    private final Circle ring1 = new Circle(52);
    private final Circle ring2 = new Circle(52);

    private Timeline shimmerTimeline;
    private Timeline waveTimeline1;
    private Timeline waveTimeline2;
    private RotateTransition rotC1;
    private RotateTransition rotC2;
    private RotateTransition rotC3;
    private RotateTransition rotRing1;
    private RotateTransition rotRing2;
    private ScaleTransition scaleRing1;

    private Runnable onSendCallback;
    private Runnable onCancelCallback;

    public VoiceOrbPanel() {
        setAlignment(Pos.CENTER);
        setSpacing(12);
        getStyleClass().add("voice-orb-panel");
        setPadding(new Insets(20));

        lblTitle.getStyleClass().add("voice-title-shimmer");
        lblHint.getStyleClass().add("voice-cancel-hint");

        StackPane orbContainer = buildOrbContainer();

        // Control buttons
        HBox buttonBox = new HBox(18);
        buttonBox.setAlignment(Pos.CENTER);

        Button btnCancel = new Button("Huỷ");
        btnCancel.setStyle("-fx-background-color: transparent; -fx-text-fill: -color-danger; "
                + "-fx-border-color: -color-danger; -fx-border-radius: 20px; -fx-background-radius: 20px; "
                + "-fx-padding: 6px 16px; -fx-cursor: hand; -fx-font-weight: bold;");
        btnCancel.setOnAction(e -> {
            stop();
            if (onCancelCallback != null) onCancelCallback.run();
        });

        Button btnSend = new Button("Gửi");
        btnSend.setStyle("-fx-background-color: linear-gradient(to top right, #9147ff, #ff4141); "
                + "-fx-text-fill: white; -fx-background-radius: 20px; -fx-border-radius: 20px; "
                + "-fx-padding: 6px 20px; -fx-cursor: hand; -fx-font-weight: bold; "
                + "-fx-effect: dropshadow(three-pass-box, rgba(145, 71, 255, 0.4), 8, 0, 0, 2);");
        btnSend.setOnAction(e -> {
            stop();
            if (onSendCallback != null) onSendCallback.run();
        });

        buttonBox.getChildren().addAll(btnCancel, btnSend);

        getChildren().addAll(lblTitle, orbContainer, lblHint, buttonBox);

        initAnimations();
    }

    private StackPane buildOrbContainer() {
        StackPane centerStack = new StackPane();
        centerStack.setPrefSize(160, 160);
        centerStack.setMaxSize(160, 160);
        centerStack.setAlignment(Pos.CENTER);

        // 1. Expanding wave circles
        Color waveColor = Color.rgb(234, 170, 255, 0.85);
        waveCircle1.setFill(Color.TRANSPARENT);
        waveCircle1.setStroke(waveColor);
        waveCircle1.setStrokeWidth(2.5);
        waveCircle1.setEffect(new GaussianBlur(4));

        waveCircle2.setFill(Color.TRANSPARENT);
        waveCircle2.setStroke(waveColor);
        waveCircle2.setStrokeWidth(2.5);
        waveCircle2.setEffect(new GaussianBlur(4));

        // 2. Clipped inner sphere
        StackPane clippedSphere = new StackPane();
        clippedSphere.setPrefSize(130, 130);
        clippedSphere.setMaxSize(130, 130);
        clippedSphere.setAlignment(Pos.CENTER);
        clippedSphere.setClip(new Circle(65, 65, 65));
        clippedSphere.setStyle("-fx-background-color: #b6a9f8; -fx-background-radius: 65px;");

        // Base C4
        Circle c4 = new Circle(65, Color.web("#6d67c8"));

        // Radial gradient layers C1, C2, C3
        RadialGradient grad1 = new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#c979ee")),
                new Stop(1.0, Color.web("#74bcd6")));
        orbC1.setFill(grad1);
        orbC1.setTranslateX(20);

        RadialGradient grad2 = new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#ef788c")),
                new Stop(1.0, Color.web("#e7e7fb")));
        orbC2.setFill(grad2);
        orbC2.setTranslateY(-20);

        RadialGradient grad3 = new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#eb7fc6", 0.7)),
                new Stop(1.0, Color.TRANSPARENT));
        orbC3.setFill(grad3);
        orbC3.setTranslateX(-18);

        // Gradient spinning ring outlines
        LinearGradient ringGrad = new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.WHITE),
                new Stop(0.25, Color.web("#74bcd6")),
                new Stop(0.5, Color.web("#ff70b0")),
                new Stop(0.75, Color.web("#9147ff")),
                new Stop(1.0, Color.web("#ffffaa")));

        ring1.setFill(Color.TRANSPARENT);
        ring1.setStroke(ringGrad);
        ring1.setStrokeWidth(3.5);

        ring2.setFill(Color.TRANSPARENT);
        ring2.setStroke(ringGrad);
        ring2.setStrokeWidth(3.0);

        // Glass highlight
        RadialGradient glassGrad = new RadialGradient(0, 0, 0.7, 0.3, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(255, 255, 255, 0.75)),
                new Stop(1.0, Color.TRANSPARENT));
        Circle glass = new Circle(65, glassGrad);
        glass.setEffect(new GaussianBlur(3));

        clippedSphere.getChildren().addAll(c4, orbC1, orbC2, orbC3, ring1, ring2, glass);

        centerStack.getChildren().addAll(waveCircle1, waveCircle2, clippedSphere);
        return centerStack;
    }

    private void initAnimations() {
        // Text shimmer timeline
        Color[] shimmerColors = {
                Color.web("#e770cd"),
                Color.web("#ffcef4"),
                Color.web("#959595"),
                Color.web("#e770cd")
        };
        shimmerTimeline = new Timeline(
                new KeyFrame(Duration.millis(0), e -> lblTitle.setTextFill(shimmerColors[0])),
                new KeyFrame(Duration.millis(800), e -> lblTitle.setTextFill(shimmerColors[1])),
                new KeyFrame(Duration.millis(1600), e -> lblTitle.setTextFill(shimmerColors[2])),
                new KeyFrame(Duration.millis(2400), e -> lblTitle.setTextFill(shimmerColors[3]))
        );
        shimmerTimeline.setCycleCount(Timeline.INDEFINITE);

        // Wave circle 1 (scale 1.0 -> 1.6, opacity 0.9 -> 0.0)
        waveTimeline1 = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(waveCircle1.scaleXProperty(), 1.0),
                        new KeyValue(waveCircle1.scaleYProperty(), 1.0),
                        new KeyValue(waveCircle1.opacityProperty(), 0.9)
                ),
                new KeyFrame(Duration.millis(1500),
                        new KeyValue(waveCircle1.scaleXProperty(), 1.65, Interpolator.EASE_OUT),
                        new KeyValue(waveCircle1.scaleYProperty(), 1.65, Interpolator.EASE_OUT),
                        new KeyValue(waveCircle1.opacityProperty(), 0.0, Interpolator.EASE_OUT)
                )
        );
        waveTimeline1.setCycleCount(Timeline.INDEFINITE);

        // Wave circle 2 with 400ms delay
        waveTimeline2 = new Timeline(
                new KeyFrame(Duration.millis(400),
                        new KeyValue(waveCircle2.scaleXProperty(), 1.0),
                        new KeyValue(waveCircle2.scaleYProperty(), 1.0),
                        new KeyValue(waveCircle2.opacityProperty(), 0.9)
                ),
                new KeyFrame(Duration.millis(1900),
                        new KeyValue(waveCircle2.scaleXProperty(), 1.65, Interpolator.EASE_OUT),
                        new KeyValue(waveCircle2.scaleYProperty(), 1.65, Interpolator.EASE_OUT),
                        new KeyValue(waveCircle2.opacityProperty(), 0.0, Interpolator.EASE_OUT)
                )
        );
        waveTimeline2.setCycleCount(Timeline.INDEFINITE);

        // Orb gradient rotation orbits
        rotC1 = new RotateTransition(Duration.millis(5500), orbC1);
        rotC1.setByAngle(360);
        rotC1.setInterpolator(Interpolator.LINEAR);
        rotC1.setCycleCount(Timeline.INDEFINITE);

        rotC2 = new RotateTransition(Duration.millis(6000), orbC2);
        rotC2.setByAngle(-360);
        rotC2.setInterpolator(Interpolator.LINEAR);
        rotC2.setCycleCount(Timeline.INDEFINITE);

        rotC3 = new RotateTransition(Duration.millis(4800), orbC3);
        rotC3.setByAngle(360);
        rotC3.setInterpolator(Interpolator.LINEAR);
        rotC3.setCycleCount(Timeline.INDEFINITE);

        // Ring 1 & Ring 2 rotation and pulsing
        rotRing1 = new RotateTransition(Duration.millis(8000), ring1);
        rotRing1.setByAngle(360);
        rotRing1.setInterpolator(Interpolator.LINEAR);
        rotRing1.setCycleCount(Timeline.INDEFINITE);

        rotRing2 = new RotateTransition(Duration.millis(10000), ring2);
        rotRing2.setByAngle(-360);
        rotRing2.setInterpolator(Interpolator.LINEAR);
        rotRing2.setCycleCount(Timeline.INDEFINITE);

        scaleRing1 = new ScaleTransition(Duration.millis(2500), ring1);
        scaleRing1.setFromX(1.0);
        scaleRing1.setToX(0.7);
        scaleRing1.setFromY(1.0);
        scaleRing1.setToY(1.1);
        scaleRing1.setAutoReverse(true);
        scaleRing1.setCycleCount(Timeline.INDEFINITE);
    }

    /** Bắt đầu chạy các animation */
    public void start() {
        setVisible(true);
        setManaged(true);
        shimmerTimeline.playFromStart();
        waveTimeline1.playFromStart();
        waveTimeline2.playFromStart();
        rotC1.playFromStart();
        rotC2.playFromStart();
        rotC3.playFromStart();
        rotRing1.playFromStart();
        rotRing2.playFromStart();
        scaleRing1.playFromStart();
    }

    /** Dừng tất cả animation khi ẩn */
    public void stop() {
        setVisible(false);
        setManaged(false);
        if (shimmerTimeline != null) shimmerTimeline.stop();
        if (waveTimeline1 != null) waveTimeline1.stop();
        if (waveTimeline2 != null) waveTimeline2.stop();
        if (rotC1 != null) rotC1.stop();
        if (rotC2 != null) rotC2.stop();
        if (rotC3 != null) rotC3.stop();
        if (rotRing1 != null) rotRing1.stop();
        if (rotRing2 != null) rotRing2.stop();
        if (scaleRing1 != null) scaleRing1.stop();
    }

    public void setOnSend(Runnable callback) {
        this.onSendCallback = callback;
    }

    public void setOnCancel(Runnable callback) {
        this.onCancelCallback = callback;
    }
}

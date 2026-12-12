/*
 * From Uiverse.io by KSAplay - https://uiverse.io/KSAplay/angry-wasp-95
 * MIT License, Copyright (c) KSAplay (Kenny)
 */
package org.example.ungdungchat.client.ui.widgets;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.Transition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Reusable pixel-art isometric torch toggle control (adapted from Uiverse angry-wasp-95).
 * ON = Light theme (bright cells + glowing head), OFF = Dark theme (dim cells, no glow).
 */
public class TorchToggle extends StackPane {

    private final BooleanProperty selected = new SimpleBooleanProperty(false);
    private final DoubleProperty torchScale = new SimpleDoubleProperty(0.35);

    private final Group torchGroup = new Group();
    private final Group headGroup = new Group();
    private final Group stickGroup = new Group();

    private final List<Polygon> headPolygons = new ArrayList<>();
    private final List<Color> headOffColors = new ArrayList<>();
    private final List<Color> headOnColors = new ArrayList<>();

    private final List<Polygon> stickPolygons = new ArrayList<>();
    private final List<Color> stickOffColors = new ArrayList<>();
    private final List<Color> stickOnColors = new ArrayList<>();

    private Transition colorTransition;

    public TorchToggle() {
        this(false);
    }

    public TorchToggle(boolean isLightMode) {
        setAlignment(Pos.CENTER);
        setCursor(Cursor.HAND);
        Tooltip.install(this, new Tooltip("Chế độ sáng / tối"));

        setMinSize(48, 48);
        setPrefSize(48, 48);
        setMaxSize(48, 48);

        buildTorchGeometry();

        torchGroup.getChildren().addAll(stickGroup, headGroup);
        torchGroup.setManaged(false);
        torchGroup.scaleXProperty().bind(torchScale);
        torchGroup.scaleYProperty().bind(torchScale);
        getChildren().add(torchGroup);

        // Click to toggle
        setOnMouseClicked(e -> setSelected(!isSelected()));

        selected.addListener((obs, oldVal, newVal) -> animateState(newVal));

        setSelected(isLightMode);
        updateColorsImmediate(isLightMode);
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        double w = getWidth();
        double h = getHeight();
        // Căn chính xác tâm khối đuốc isometric (originX=50, originY=35) vào giữa nút 48x48
        torchGroup.setLayoutX(w / 2.0 - 50.0);
        torchGroup.setLayoutY(h / 2.0 - 35.0);
    }

    @Override
    protected double computePrefWidth(double height) { return 48.0; }
    @Override
    protected double computePrefHeight(double width) { return 48.0; }
    @Override
    protected double computeMinWidth(double height) { return 48.0; }
    @Override
    protected double computeMinHeight(double width) { return 48.0; }
    @Override
    protected double computeMaxWidth(double height) { return 48.0; }
    @Override
    protected double computeMaxHeight(double width) { return 48.0; }

    public BooleanProperty selectedProperty() {
        return selected;
    }

    public boolean isSelected() {
        return selected.get();
    }

    public void setSelected(boolean val) {
        selected.set(val);
    }

    public DoubleProperty torchScaleProperty() {
        return torchScale;
    }

    public double getTorchScale() {
        return torchScale.get();
    }

    public void setTorchScale(double scale) {
        torchScale.set(scale);
    }

    private void buildTorchGeometry() {
        final double unitX = 14.0;
        final double unitY = 7.0;
        final double unitZ = 10.0;
        final double originX = 50.0;
        final double originY = 35.0;

        // Head Top Face (2x2 grid = 4 cells): iz = 10
        // Top Face div 1..4 colors:
        // div 1 (ix=0, iy=0): #ffff97
        // div 2 (ix=1, iy=0): #ffd800
        // div 3 (ix=0, iy=1): #ffffff
        // div 4 (ix=1, iy=1): #ff8f00
        Color[] topOn = {
                Color.web("#ffff97"),
                Color.web("#ffd800"),
                Color.web("#ffffff"),
                Color.web("#ff8f00")
        };
        Color[] topOff = {
                Color.web("#ffff97", 0.38),
                Color.web("#ffd800", 0.38),
                Color.web("#ffffff", 0.38),
                Color.web("#ff8f00", 0.38)
        };

        int idx = 0;
        for (int iy = 0; iy < 2; iy++) {
            for (int ix = 0; ix < 2; ix++) {
                Polygon p = createIsometricPolygon(
                        isoPoint(originX, originY, ix, iy, 10, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ix + 1, iy, 10, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ix + 1, iy + 1, 10, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ix, iy + 1, 10, unitX, unitY, unitZ)
                );
                headGroup.getChildren().add(p);
                headPolygons.add(p);
                headOffColors.add(topOff[idx]);
                headOnColors.add(topOn[idx]);
                idx++;
            }
        }

        // Head Left Face (ix=0, iy from 1 down to 0, iz from 8 to 10): 2 cols x 2 rows
        // In CSS:
        // left div:nth-child(1) -> #ffd800
        // left div:nth-child(2) -> #ff8f00
        // left div:nth-child(3) -> #ffff97
        // left div:nth-child(4) -> #ffffff
        Color[] leftOn = {
                Color.web("#ffd800"),
                Color.web("#ff8f00"),
                Color.web("#ffff97"),
                Color.web("#ffffff")
        };
        Color[] leftOff = {
                Color.web("#ffd800", 0.38),
                Color.web("#ff8f00", 0.38),
                Color.web("#ffff97", 0.38),
                Color.web("#ffffff", 0.38)
        };

        idx = 0;
        for (int r = 0; r < 2; r++) { // iz: top row r=0 -> iz=9..10, bottom row r=1 -> iz=8..9
            int izBottom = 9 - r;
            int izTop = 10 - r;
            for (int col = 0; col < 2; col++) { // iy from 0 to 2
                int iyLeft = col;
                int iyRight = col + 1;
                Polygon p = createIsometricPolygon(
                        isoPoint(originX, originY, 0, iyLeft, izTop, unitX, unitY, unitZ),
                        isoPoint(originX, originY, 0, iyRight, izTop, unitX, unitY, unitZ),
                        isoPoint(originX, originY, 0, iyRight, izBottom, unitX, unitY, unitZ),
                        isoPoint(originX, originY, 0, iyLeft, izBottom, unitX, unitY, unitZ)
                );
                headGroup.getChildren().add(p);
                headPolygons.add(p);
                headOffColors.add(leftOff[idx]);
                headOnColors.add(leftOn[idx]);
                idx++;
            }
        }

        // Head Right Face (iy=2, ix from 0 to 2, iz from 8 to 10): 2 cols x 2 rows
        // In CSS:
        // right div:nth-child(1) -> #ffd800
        // right div:nth-child(2) -> #ff8f00
        // right div:nth-child(3) -> #ffff97
        // right div:nth-child(4) -> #ffffff
        Color[] rightOn = {
                Color.web("#ffd800"),
                Color.web("#ff8f00"),
                Color.web("#ffff97"),
                Color.web("#ffffff")
        };
        Color[] rightOff = {
                Color.web("#ffd800", 0.38),
                Color.web("#ff8f00", 0.38),
                Color.web("#ffff97", 0.38),
                Color.web("#ffffff", 0.38)
        };

        idx = 0;
        for (int r = 0; r < 2; r++) {
            int izBottom = 9 - r;
            int izTop = 10 - r;
            for (int col = 0; col < 2; col++) {
                int ixLeft = col;
                int ixRight = col + 1;
                Polygon p = createIsometricPolygon(
                        isoPoint(originX, originY, ixLeft, 2, izTop, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ixRight, 2, izTop, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ixRight, 2, izBottom, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ixLeft, 2, izBottom, unitX, unitY, unitZ)
                );
                headGroup.getChildren().add(p);
                headPolygons.add(p);
                headOffColors.add(rightOff[idx]);
                headOnColors.add(rightOn[idx]);
                idx++;
            }
        }

        // Stick Left Side (16 cells: 8 rows x 2 cols, iz from 0 to 8)
        // CSS side div colors unchecked:
        // 1: #443622, 2: #2e2517, 3: #4b3b23, 4: #251e12, 5: #4b3b23, 6: #292115, 7: #4b3c26, 8: #292115
        // 9: #4b3a21, 10: #251e12, 11: #3d311d, 12: #2c2315, 13: #493a22, 14: #2b2114, 15: #3d311d, 16: #271e10
        String[] stickOffHex = {
                "#443622", "#2e2517", "#4b3b23", "#251e12",
                "#4b3b23", "#292115", "#4b3c26", "#292115",
                "#4b3a21", "#251e12", "#3d311d", "#2c2315",
                "#493a22", "#2b2114", "#3d311d", "#271e10"
        };
        // CSS side div colors checked:
        // 1: #7c623e, 2: #4c3d26, 3: #937344, 4: #3c2f1c, 5: #937344, 6: #423522, 7: #9f7f50, 8: #403320
        // 9: #977748, 10: #3c2f1c, 11: #675231, 12: #3d301d, 13: #987849, 14: #3b2e1b, 15: #675231, 16: #372a17
        String[] stickOnHex = {
                "#7c623e", "#4c3d26", "#937344", "#3c2f1c",
                "#937344", "#423522", "#9f7f50", "#403320",
                "#977748", "#3c2f1c", "#675231", "#3d301d",
                "#987849", "#3b2e1b", "#675231", "#372a17"
        };

        idx = 0;
        for (int r = 0; r < 8; r++) {
            int izBottom = 7 - r;
            int izTop = 8 - r;
            for (int col = 0; col < 2; col++) {
                int iyLeft = col;
                int iyRight = col + 1;
                Polygon p = createIsometricPolygon(
                        isoPoint(originX, originY, 0, iyLeft, izTop, unitX, unitY, unitZ),
                        isoPoint(originX, originY, 0, iyRight, izTop, unitX, unitY, unitZ),
                        isoPoint(originX, originY, 0, iyRight, izBottom, unitX, unitY, unitZ),
                        isoPoint(originX, originY, 0, iyLeft, izBottom, unitX, unitY, unitZ)
                );
                stickGroup.getChildren().add(p);
                stickPolygons.add(p);
                stickOffColors.add(Color.web(stickOffHex[idx]));
                stickOnColors.add(Color.web(stickOnHex[idx]));
                idx++;
            }
        }

        // Stick Right Side (16 cells: 8 rows x 2 cols, iz from 0 to 8)
        idx = 0;
        for (int r = 0; r < 8; r++) {
            int izBottom = 7 - r;
            int izTop = 8 - r;
            for (int col = 0; col < 2; col++) {
                int ixLeft = col;
                int ixRight = col + 1;
                Polygon p = createIsometricPolygon(
                        isoPoint(originX, originY, ixLeft, 2, izTop, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ixRight, 2, izTop, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ixRight, 2, izBottom, unitX, unitY, unitZ),
                        isoPoint(originX, originY, ixLeft, 2, izBottom, unitX, unitY, unitZ)
                );
                stickGroup.getChildren().add(p);
                stickPolygons.add(p);
                stickOffColors.add(Color.web(stickOffHex[idx]));
                stickOnColors.add(Color.web(stickOnHex[idx]));
                idx++;
            }
        }
    }

    private static double[] isoPoint(double ox, double oy, double ix, double iy, double iz, double ux, double uy, double uz) {
        double sx = ox + (ix - iy) * ux;
        double sy = oy + (ix + iy) * uy - iz * uz;
        return new double[]{sx, sy};
    }

    private static Polygon createIsometricPolygon(double[] p1, double[] p2, double[] p3, double[] p4) {
        Polygon poly = new Polygon(
                p1[0], p1[1],
                p2[0], p2[1],
                p3[0], p3[1],
                p4[0], p4[1]
        );
        poly.setStroke(Color.TRANSPARENT);
        poly.setStrokeWidth(0.5);
        return poly;
    }

    private void updateColorsImmediate(boolean on) {
        for (int i = 0; i < headPolygons.size(); i++) {
            headPolygons.get(i).setFill(on ? headOnColors.get(i) : headOffColors.get(i));
        }
        for (int i = 0; i < stickPolygons.size(); i++) {
            stickPolygons.get(i).setFill(on ? stickOnColors.get(i) : stickOffColors.get(i));
        }
        applyHeadGlow(on);
    }

    private void animateState(boolean on) {
        if (colorTransition != null && colorTransition.getStatus() == Animation.Status.RUNNING) {
            colorTransition.stop();
        }

        colorTransition = new Transition() {
            {
                setCycleDuration(Duration.millis(200));
                setInterpolator(Interpolator.EASE_BOTH);
            }

            @Override
            protected void interpolate(double frac) {
                double t = on ? frac : (1.0 - frac);
                for (int i = 0; i < headPolygons.size(); i++) {
                    headPolygons.get(i).setFill(interpolateColor(headOffColors.get(i), headOnColors.get(i), t));
                }
                for (int i = 0; i < stickPolygons.size(); i++) {
                    stickPolygons.get(i).setFill(interpolateColor(stickOffColors.get(i), stickOnColors.get(i), t));
                }
            }
        };

        applyHeadGlow(on);
        colorTransition.play();
    }

    private void applyHeadGlow(boolean on) {
        if (on) {
            // Stacked DropShadow (white r2, rgba(255,237,156,.7) r10, rgba(255,227,101,.4) r25)
            DropShadow glow3 = new DropShadow(BlurType.GAUSSIAN, Color.rgb(255, 227, 101, 0.4), 25, 0, 0, 0);
            DropShadow glow2 = new DropShadow(BlurType.GAUSSIAN, Color.rgb(255, 237, 156, 0.7), 10, 0, 0, 0);
            glow2.setInput(glow3);
            DropShadow glow1 = new DropShadow(BlurType.GAUSSIAN, Color.rgb(255, 255, 255, 1.0), 2, 0, 0, 0);
            glow1.setInput(glow2);
            headGroup.setEffect(glow1);
        } else {
            headGroup.setEffect(null);
        }
    }

    private static Color interpolateColor(Color c1, Color c2, double t) {
        double r = c1.getRed() + (c2.getRed() - c1.getRed()) * t;
        double g = c1.getGreen() + (c2.getGreen() - c1.getGreen()) * t;
        double b = c1.getBlue() + (c2.getBlue() - c1.getBlue()) * t;
        double a = c1.getOpacity() + (c2.getOpacity() - c1.getOpacity()) * t;
        return new Color(
                Math.min(1.0, Math.max(0.0, r)),
                Math.min(1.0, Math.max(0.0, g)),
                Math.min(1.0, Math.max(0.0, b)),
                Math.min(1.0, Math.max(0.0, a))
        );
    }
}

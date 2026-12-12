package org.example.ungdungchat.client.ui.widgets;

import javafx.animation.AnimationTimer;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Thành phần nền nước chuyển động kèm thấu kính ký tự Braille/ASCII (chuyển thể từ AsciiLiquidLogin).
 *
 * <p>Gồm 2 lớp hiển thị chính:
 * <ul>
 *   <li>Lớp nền toàn màn hình: mặt hồ nước chuyển động (hoặc ảnh người dùng tải lên) phủ lớp ký tự Braille mờ.</li>
 *   <li>Lớp thấu kính bên trái thẻ đăng nhập: lấy mẫu vùng nước ngay bên dưới thẻ và vẽ lại bằng lưới chấm Braille đa sắc.</li>
 * </ul>
 * Hỗ trợ tương tác chuột: rê chuột tạo gợn sóng nhẹ trong thấu kính, nhấn/giữ trên mặt nước tạo sóng lan tỏa.</p>
 */
public class AsciiLiquidCanvas extends Pane {

    private static final int MAX_RIPPLES = 16;
    private static final double RIPPLE_LIFE = 2.2;
    private static final double WAKE_INTENSITY = 0.18;
    private static final double CHOP = 1.28;
    private static final double GLARE = 1.22;
    private static final double PREVIEW_REFRACT_BOOST = 2.6;
    private static final double BG_GLYPH_OPACITY = 0.28;
    private static final int PAINT_SCALE = 6;

    // Thứ tự bật 8 chấm trong một ô Braille (2 cột x 4 hàng) theo độ sáng tăng dần
    private static final int[][] BRAILLE_ORDER = {
            {0, 0}, {0, 1}, {0, 2}, {1, 0}, {1, 1}, {1, 2}, {0, 3}, {1, 3}
    };

    private static final class Blob {
        final double x, y, rx, ry, cos, sin, weight;
        final int r, g, b;

        Blob(double x, double y, double rx, double ry, double angle, int r, int g, int b, double weight) {
            this.x = x;
            this.y = y;
            this.rx = rx;
            this.ry = ry;
            this.cos = Math.cos(angle);
            this.sin = Math.sin(angle);
            this.r = r;
            this.g = g;
            this.b = b;
            this.weight = weight;
        }
    }

    // Bảng màu hồ cá Koi & đá cuội dưới làn nước
    private static final Blob[] SUBMERGED_BLOBS = {
            new Blob(0.06, 0.27, 0.07, 0.025, -0.20, 165, 38, 28, 1.20),
            new Blob(0.08, 0.42, 0.09, 0.040, -0.35, 18, 32, 52, 1.30),
            new Blob(0.14, 0.40, 0.08, 0.035, -0.30, 220, 92, 28, 1.15),
            new Blob(0.28, 0.36, 0.13, 0.050, -0.25, 242, 175, 52, 1.10),
            new Blob(0.45, 0.40, 0.12, 0.045, -0.20, 215, 168, 58, 1.00),
            new Blob(0.26, 0.54, 0.14, 0.055, -0.35, 235, 98, 24, 1.35),
            new Blob(0.18, 0.57, 0.09, 0.045, -0.40, 212, 58, 26, 1.30),
            new Blob(0.08, 0.59, 0.08, 0.040, -0.30, 15, 45, 92, 1.30),
            new Blob(0.36, 0.61, 0.08, 0.050, 0.15, 215, 64, 28, 1.30),
            new Blob(0.47, 0.55, 0.11, 0.050, -0.15, 230, 135, 35, 1.10),
            new Blob(0.12, 0.72, 0.07, 0.060, 0.10, 198, 38, 24, 1.40),
            new Blob(0.04, 0.74, 0.06, 0.070, 0.00, 10, 18, 28, 1.50),
            new Blob(0.21, 0.69, 0.09, 0.065, -0.20, 38, 102, 205, 1.25),
            new Blob(0.30, 0.73, 0.08, 0.055, 0.25, 238, 132, 32, 1.25),
            new Blob(0.45, 0.72, 0.11, 0.070, -0.10, 162, 196, 118, 1.15),
            new Blob(0.56, 0.68, 0.09, 0.060, 0.20, 235, 178, 50, 1.20),
            new Blob(0.38, 0.84, 0.12, 0.080, -0.25, 95, 135, 78, 1.25),
            new Blob(0.42, 0.92, 0.08, 0.060, 0.10, 58, 122, 56, 1.30),
            new Blob(0.76, 0.66, 0.09, 0.055, -0.10, 14, 48, 96, 1.35),
            new Blob(0.85, 0.82, 0.13, 0.090, 0.15, 44, 98, 52, 1.35),
            new Blob(0.72, 0.85, 0.10, 0.080, -0.15, 52, 108, 84, 1.20),
            new Blob(0.26, 0.90, 0.08, 0.060, -0.30, 238, 115, 28, 1.40),
            new Blob(0.14, 0.92, 0.10, 0.070, -0.35, 16, 38, 72, 1.45),
            new Blob(0.58, 0.89, 0.09, 0.075, 0.08, 236, 112, 24, 1.45),
            new Blob(0.68, 0.95, 0.08, 0.060, 0.00, 175, 38, 24, 1.40),
            new Blob(0.80, 0.95, 0.07, 0.060, -0.10, 12, 26, 58, 1.45),
            new Blob(0.93, 0.94, 0.08, 0.060, 0.20, 230, 118, 28, 1.35)
    };

    private static final class Ripple {
        final double x, y, maxAge, strength;
        final boolean affectBackground;
        double age = 0;

        Ripple(double x, double y, double strength, double maxAge, boolean affectBackground) {
            this.x = x;
            this.y = y;
            this.strength = strength;
            this.maxAge = maxAge;
            this.affectBackground = affectBackground;
        }
    }

    private final Canvas bgCanvas = new Canvas();
    private final Canvas bgGlyphCanvas = new Canvas();
    private final Canvas lensCanvas = new Canvas();
    private Node lensAnchorNode;

    private final List<Ripple> ripples = new ArrayList<>();
    private double simTime = 0;
    private long lastNanos = 0;
    private long lastRenderNanos = 0;
    private int frameNo = 0;
    private double lastGlyphW = -1, lastGlyphH = -1;

    // Trạng thái giữ chuột tạo sóng
    private boolean holding = false;
    private double holdX, holdY;
    private long holdStartMs = 0;
    private long lastHoldEmitMs = 0;
    private double lastPointerNx = -1, lastPointerNy = -1;

    // Bộ đệm vẽ nền độ phân giải thấp để mượt 60fps
    private WritableImage paintedBuffer;
    private int[] argbBuffer;
    private int bufW, bufH;

    // Ảnh tùy chỉnh do người dùng tải lên (null = dùng hồ nước mặc định)
    private int[] customImgPixels;
    private int customImgW, customImgH;
    private boolean darkOceanOnly = false;

    private final AnimationTimer timer = new AnimationTimer() {
        @Override
        public void handle(long now) {
            if (lastNanos == 0) {
                lastNanos = now;
                lastRenderNanos = now;
                return;
            }
            double dt = Math.min(0.05, (now - lastNanos) / 1_000_000_000.0);
            lastNanos = now;
            simTime += dt;

            updateRipples(dt);
            updateHoldCharge();

            // Giới hạn tốc độ vẽ lại ở mức ~30 FPS để mượt mà và nhẹ CPU trên laptop
            if (now - lastRenderNanos >= 33_000_000L) {
                lastRenderNanos = now;
                renderFrame();
            }
        }
    };

    public AsciiLiquidCanvas() {
        setStyle("-fx-background-color: #06111c;");

        bgCanvas.widthProperty().bind(widthProperty());
        bgCanvas.heightProperty().bind(heightProperty());
        bgCanvas.setManaged(false);

        bgGlyphCanvas.widthProperty().bind(widthProperty());
        bgGlyphCanvas.heightProperty().bind(heightProperty());
        bgGlyphCanvas.setManaged(false);
        bgGlyphCanvas.setMouseTransparent(true);

        getChildren().addAll(bgCanvas, bgGlyphCanvas);

        // Tự động bật/tắt vòng lặp render khi gắn hoặc gỡ khỏi Scene
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                stop();
            } else {
                start();
            }
        });
    }

    /** Chế độ nền tối đại dương (dùng cho màn hình Đăng xuất) */
    public void setDarkOceanOnly(boolean darkOceanOnly) {
        this.darkOceanOnly = darkOceanOnly;
    }

    /** Gắn Canvas thấu kính vào khung bên trái của Split Card */
    public void attachLensCanvas(Pane lensContainer) {
        this.lensAnchorNode = lensContainer;
        lensCanvas.widthProperty().bind(lensContainer.widthProperty());
        lensCanvas.heightProperty().bind(lensContainer.heightProperty());
        lensCanvas.setManaged(false);
        lensCanvas.setMouseTransparent(true);
        if (!lensContainer.getChildren().contains(lensCanvas)) {
            lensContainer.getChildren().add(0, lensCanvas);
        }
    }

    /** Gắn sự kiện tương tác chuột lên vùng nền bên ngoài form */
    public void attachPointerInteraction(Node target) {
        target.addEventHandler(MouseEvent.MOUSE_MOVED, e -> {
            double w = Math.max(1, getWidth());
            double h = Math.max(1, getHeight());
            double nx = e.getSceneX() / w;
            double ny = e.getSceneY() / h;
            double dx = nx - lastPointerNx;
            double dy = ny - lastPointerNy;
            if (dx * dx + dy * dy > 0.0009) {
                spawnRipple(nx, ny, 0.32, RIPPLE_LIFE, false);
                lastPointerNx = nx;
                lastPointerNy = ny;
            }
        });

        target.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            double w = Math.max(1, getWidth());
            double h = Math.max(1, getHeight());
            holdX = e.getSceneX();
            holdY = e.getSceneY();
            holding = true;
            holdStartMs = System.currentTimeMillis();
            lastHoldEmitMs = holdStartMs;
            spawnRipple(holdX / w, holdY / h, 1.2, RIPPLE_LIFE, true);
        });

        target.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            if (holding) {
                holdX = e.getSceneX();
                holdY = e.getSceneY();
            }
        });

        target.addEventHandler(MouseEvent.MOUSE_RELEASED, e -> {
            if (!holding) return;
            holding = false;
            double charge = clamp((System.currentTimeMillis() - holdStartMs) / 1400.0, 0, 1);
            if (charge > 0.25) {
                double w = Math.max(1, getWidth());
                double h = Math.max(1, getHeight());
                spawnRipple(holdX / w, holdY / h, 2.0 + 3.5 * charge, 3.2, true);
            }
        });
    }

    /** Tạo gợn sóng từ tâm thấu kính khi bấm Đăng nhập / Đăng ký */
    public void triggerLensRipple(double strength) {
        if (lensAnchorNode == null || getWidth() <= 0 || getHeight() <= 0) {
            spawnRipple(0.32, 0.5, strength, RIPPLE_LIFE, true);
            return;
        }
        Bounds b = lensAnchorNode.localToScene(lensAnchorNode.getBoundsInLocal());
        double cx = (b.getMinX() + b.getWidth() * 0.5) / getWidth();
        double cy = (b.getMinY() + b.getHeight() * 0.5) / getHeight();
        spawnRipple(clamp(cx, 0, 1), clamp(cy, 0, 1), strength, RIPPLE_LIFE, true);
    }

    /** Nạp ảnh nền tùy chỉnh do người dùng chọn */
    public boolean setCustomImage(File file) {
        if (file == null || !file.exists()) return false;
        try (FileInputStream fis = new FileInputStream(file)) {
            Image img = new Image(fis, 720, 720, true, true);
            if (img.isError() || img.getWidth() <= 0 || img.getHeight() <= 0) {
                return false;
            }
            int w = (int) img.getWidth();
            int h = (int) img.getHeight();
            int[] pixels = new int[w * h];
            PixelReader reader = img.getPixelReader();
            if (reader == null) return false;
            reader.getPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), pixels, 0, w);

            this.customImgPixels = pixels;
            this.customImgW = w;
            this.customImgH = h;
            triggerLensRipple(1.8);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Xóa ảnh nền tùy chỉnh để quay lại hồ nước mặc định */
    public void clearCustomImage() {
        this.customImgPixels = null;
        this.customImgW = 0;
        this.customImgH = 0;
        triggerLensRipple(1.4);
    }

    public boolean hasCustomImage() {
        return customImgPixels != null;
    }

    public void start() {
        lastNanos = 0;
        timer.start();
    }

    public void stop() {
        timer.stop();
        holding = false;
    }

    private void spawnRipple(double nx, double ny, double baseStrength, double maxAge, boolean affectBg) {
        ripples.add(new Ripple(nx, ny, baseStrength * WAKE_INTENSITY, maxAge, affectBg));
        if (ripples.size() > MAX_RIPPLES) {
            ripples.remove(0);
        }
    }

    private void updateRipples(double dt) {
        if (ripples.isEmpty()) return;
        Iterator<Ripple> it = ripples.iterator();
        while (it.hasNext()) {
            Ripple rp = it.next();
            rp.age += dt;
            if (rp.age >= rp.maxAge) {
                it.remove();
            }
        }
    }

    private void updateHoldCharge() {
        if (!holding || getWidth() <= 0 || getHeight() <= 0) return;
        long now = System.currentTimeMillis();
        double charge = clamp((now - holdStartMs) / 1400.0, 0, 1);
        if (now - lastHoldEmitMs > 170) {
            lastHoldEmitMs = now;
            spawnRipple(holdX / getWidth(), holdY / getHeight(), 0.5 + 1.3 * charge, 1.6, true);
        }
    }

    private void renderFrame() {
        double vw = getWidth();
        double vh = getHeight();
        if (vw < 32 || vh < 32) return;

        frameNo++;
        renderBackground(vw, vh);

        if (lensAnchorNode != null && lensCanvas.getWidth() > 10 && lensCanvas.getHeight() > 10) {
            renderLensBraille(vw, vh);
        }
    }

    /** Vẽ lớp nền toàn màn hình (mặt hồ chuyển động + lưới ký tự mờ + tối viền) */
    private void renderBackground(double vw, double vh) {
        GraphicsContext gc = bgCanvas.getGraphicsContext2D();

        int pw = Math.max(16, (int) Math.ceil(vw / PAINT_SCALE));
        int ph = Math.max(16, (int) Math.ceil(vh / PAINT_SCALE));
        if (paintedBuffer == null || bufW != pw || bufH != ph) {
            bufW = pw;
            bufH = ph;
            paintedBuffer = new WritableImage(pw, ph);
            argbBuffer = new int[pw * ph];
        }

        boolean waves = customImgPixels == null;
        int idx = 0;
        for (int y = 0; y < ph; y++) {
            double v = clamp((double) y / (ph - 1), 0, 1);
            for (int x = 0; x < pw; x++) {
                double u = clamp((double) x / (pw - 1), 0, 1);
                int rgb = sampleAt(u, v, vw, vh, waves, true, 1.0);
                if (darkOceanOnly) {
                    int r = ((rgb >> 16) & 0xFF) / 3;
                    int g = ((rgb >> 8) & 0xFF) / 2;
                    int b = Math.min(255, ((rgb & 0xFF) * 3) / 4 + 12);
                    rgb = (0xFF << 24) | (r << 16) | (g << 8) | b;
                }
                argbBuffer[idx++] = rgb;
            }
        }
        paintedBuffer.getPixelWriter().setPixels(
                0, 0, pw, ph, PixelFormat.getIntArgbInstance(), argbBuffer, 0, pw);

        gc.setImageSmoothing(true);
        gc.drawImage(paintedBuffer, 0, 0, vw, vh);

        // Lớp tối nhẹ ở viền giống vignette
        gc.setFill(Color.rgb(3, 10, 18, darkOceanOnly ? 0.55 : 0.25));
        gc.fillRect(0, 0, vw, vh);

        // Vòng tròn sạc sóng khi đang nhấn giữ chuột
        if (holding) {
            double charge = clamp((System.currentTimeMillis() - holdStartMs) / 1400.0, 0, 1);
            double size = 28 + 90 * charge;
            gc.setStroke(Color.rgb(255, 255, 255, 0.25 + 0.6 * charge));
            gc.setLineWidth(1.5);
            gc.strokeOval(holdX - size / 2.0, holdY - size / 2.0, size, size);
        }

        // Lớp ký tự Braille mờ trên nền chỉ cần cập nhật mỗi 3 khung hình hoặc khi đổi kích thước
        boolean resized = (vw != lastGlyphW || vh != lastGlyphH);
        if (resized || frameNo % 3 == 0) {
            lastGlyphW = vw;
            lastGlyphH = vh;
            renderBackgroundGlyphs(bgGlyphCanvas.getGraphicsContext2D(), vw, vh);
        }
    }

    /** Vẽ lưới chấm Braille mờ trên nền toàn màn hình */
    private void renderBackgroundGlyphs(GraphicsContext gc, double vw, double vh) {
        gc.clearRect(0, 0, vw, vh);
        double cellH = 14.0;
        double cellW = cellH * 0.6;
        double dotSize = Math.max(1.2, cellW * 0.22);
        double halfDot = dotSize * 0.5;

        gc.setFill(Color.rgb(238, 241, 244, darkOceanOnly ? 0.16 : BG_GLYPH_OPACITY));

        for (double py = 0; py < vh; py += cellH) {
            double v = clamp((py + cellH * 0.5) / vh, 0, 1);
            int sy = clampInt((int) Math.round(v * (bufH - 1)), 0, bufH - 1);
            for (double px = 0; px < vw; px += cellW) {
                double u = clamp((px + cellW * 0.5) / vw, 0, 1);
                int sx = clampInt((int) Math.round(u * (bufW - 1)), 0, bufW - 1);
                int argb = argbBuffer[sy * bufW + sx];
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;

                double lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
                int dots = clampInt((int) Math.floor(lum * 8 + 0.5), 1, 8);
                for (int i = 0; i < dots; i++) {
                    int[] pos = BRAILLE_ORDER[i];
                    gc.fillRect(
                            px + cellW * (0.3 + 0.4 * pos[0]) - halfDot,
                            py + cellH * (0.14 + 0.24 * pos[1]) - halfDot,
                            dotSize, dotSize
                    );
                }
            }
        }
    }

    /** Vẽ thấu kính Braille đa sắc ở nửa trái Split Card */
    private void renderLensBraille(double vw, double vh) {
        GraphicsContext gc = lensCanvas.getGraphicsContext2D();
        double lw = lensCanvas.getWidth();
        double lh = lensCanvas.getHeight();

        // Nền tối sâu của thấu kính
        gc.setFill(Color.web("#070f17"));
        gc.fillRect(0, 0, lw, lh);

        Bounds bounds = lensAnchorNode.localToScene(lensAnchorNode.getBoundsInLocal());
        double left = bounds.getMinX();
        double top = bounds.getMinY();

        double inset = lw < 400 ? 18.0 : 28.0;
        double cellH = 11.5;
        double cellW = cellH * 0.6;
        double gw = Math.max(0, lw - inset * 2);
        double gh = Math.max(0, lh - inset * 2);
        int cols = (int) Math.floor(gw / cellW);
        int rows = (int) Math.floor(gh / cellH);
        double ox = inset + (gw - cols * cellW) * 0.5;
        double oy = inset + (gh - rows * cellH) * 0.5;
        double dotSize = Math.max(1.3, cellW * 0.25);
        double halfDot = dotSize * 0.5;

        for (int rIdx = 0; rIdx < rows; rIdx++) {
            double py = oy + rIdx * cellH;
            double v = clamp((top + py + cellH * 0.5) / vh, 0, 1);
            for (int cIdx = 0; cIdx < cols; cIdx++) {
                double px = ox + cIdx * cellW;
                double u = clamp((left + px + cellW * 0.5) / vw, 0, 1);

                int argb = sampleAt(u, v, vw, vh, true, false, PREVIEW_REFRACT_BOOST);
                int cr = (argb >> 16) & 0xFF;
                int cg = (argb >> 8) & 0xFF;
                int cb = argb & 0xFF;

                double lum = Math.pow((0.299 * cr + 0.587 * cg + 0.114 * cb) / 255.0, 0.8);
                int dots = clampInt((int) Math.floor(lum * 8 + 0.5), 1, 8);

                int lr = Math.min(255, (int) (cr * 1.08 + 44));
                int lg = Math.min(255, (int) (cg * 1.08 + 44));
                int lb = Math.min(255, (int) (cb * 1.08 + 50));
                gc.setFill(Color.rgb(lr, lg, lb));

                for (int i = 0; i < dots; i++) {
                    int[] pos = BRAILLE_ORDER[i];
                    gc.fillRect(
                            px + cellW * (0.3 + 0.4 * pos[0]) - halfDot,
                            py + cellH * (0.14 + 0.24 * pos[1]) - halfDot,
                            dotSize, dotSize
                    );
                }
            }
        }
    }

    /** Tính toán độ cao và độ dốc sóng nước tại tọa độ chuẩn hóa (u, v) */
    private int sampleAt(double u, double v, double vw, double vh,
                         boolean waves, boolean bgOnly, double refractBoost) {
        double height = 0;
        double slopeX = 0;
        double slopeY = 0;

        if (waves || !ripples.isEmpty()) {
            double depthScale = 0.22 + 0.78 * Math.pow(v, 1.15);
            double invDepth = 1.0 / depthScale;
            double px = ((u - 0.5) * 9.0) / Math.sqrt(depthScale);
            double py = Math.pow(v, 0.52) * 26.0;
            double t = simTime;

            if (waves) {
                double a1 = px * 1.35 + py * 1.85 - t * 2.1;
                double a2 = px * 2.4 - py * 1.45 - t * 1.65;
                double a3 = px * 3.8 + py * 2.9 - t * 2.8;

                double w1 = Math.sin(a1 + 0.7 * Math.sin(px * 0.9 - t * 0.8));
                double w2 = Math.sin(a2 + 0.55 * Math.cos(py * 1.2 + t * 0.9));
                double w3 = Math.cos(a3) * 0.45;
                double w4 = Math.sin((px - py * 0.6) * 4.5 + t * 3.1) * 0.25 * (0.4 + 0.6 * v);

                double c1 = Math.cos(a1);
                double c2 = Math.cos(a2);
                double s3 = Math.sin(a3);
                double yk = invDepth * 0.45;

                height = (w1 + w2 * 0.75 + w3 + w4) * 0.45;
                slopeX = (1.35 * c1 + 1.8 * c2 - 1.71 * s3) * 0.35;
                slopeY = (1.85 * c1 - 1.0875 * c2 - 1.305 * s3) * yk * 0.35;
            }

            double aspect = vw / Math.max(1.0, vh);
            for (int i = 0; i < ripples.size(); i++) {
                Ripple rp = ripples.get(i);
                if (bgOnly && !rp.affectBackground) continue;
                double dx = (u - rp.x) * aspect;
                double dy = (v - rp.y) / (0.48 + 0.52 * v);
                double dist = Math.sqrt(dx * dx + dy * dy) + 0.0001;
                double band = dist - rp.age * 0.23;

                if (Math.abs(band) < 0.09) {
                    double fade = Math.pow(Math.max(0, 1.0 - rp.age / rp.maxAge), 1.5);
                    double env = Math.exp(-band * band * 260.0) * fade * rp.strength;
                    double phase = band * 85.0 - rp.age * 11.0;
                    double c = Math.cos(phase) * env * 3.2;
                    height += Math.sin(phase) * env * 0.24;
                    slopeX += (dx / dist) * c;
                    slopeY += (dy / dist) * c;
                }
            }
        }

        // Nếu người dùng đã tải ảnh lên thì khúc xạ trực tiếp từ ảnh đó
        if (customImgPixels != null) {
            double refract = (0.004 + 0.008 * v) * CHOP * refractBoost;
            double ru = clamp(u + slopeX * refract, 0, 1);
            double rv = clamp(v + slopeY * refract, 0, 1);
            double sc = Math.max(vw / customImgW, vh / customImgH);
            int ix = clampInt((int) Math.floor((ru * vw - (vw - customImgW * sc) * 0.5) / sc), 0, customImgW - 1);
            int iy = clampInt((int) Math.floor((rv * vh - (vh - customImgH * sc) * 0.5) / sc), 0, customImgH - 1);
            int argb = customImgPixels[iy * customImgW + ix];

            double r = (argb >> 16) & 0xFF;
            double g = (argb >> 8) & 0xFF;
            double b = argb & 0xFF;
            double spec = clamp((height * 0.42 + slopeY * 0.36) * GLARE * 0.18, -0.15, 0.35);
            if (spec > 0) {
                r = mix(r, 255, spec);
                g = mix(g, 248, spec);
                b = mix(b, 220, spec * 0.85);
            } else {
                r = mix(r, 8, -spec);
                g = mix(g, 20, -spec);
                b = mix(b, 36, -spec);
            }
            return (0xFF << 24) | (clampByte(r) << 16) | (clampByte(g) << 8) | clampByte(b);
        }

        // Hồ nước vẽ theo thuật toán (phản chiếu bầu trời + cá Koi chìm + lấp lánh ánh nắng)
        double refractScale = (0.022 + 0.045 * v) * CHOP;
        double ru = clamp(u + slopeX * refractScale, 0.0, 1.0);
        double rv = clamp(v + slopeY * refractScale * 0.85, 0.0, 1.0);

        double vPow = Math.pow(v, 0.75);
        double skyR = mix(158, 72, vPow);
        double skyG = mix(206, 146, vPow);
        double skyB = mix(236, 204, vPow);

        double skyTilt = clamp((slopeY * 0.45 + height * 0.55) * CHOP, -1.0, 1.0);
        if (skyTilt > 0) {
            skyR = mix(skyR, 208, skyTilt * 0.65);
            skyG = mix(skyG, 232, skyTilt * 0.65);
            skyB = mix(skyB, 248, skyTilt * 0.65);
        } else {
            double deepT = -skyTilt * 0.7;
            skyR = mix(skyR, 28, deepT);
            skyG = mix(skyG, 88, deepT);
            skyB = mix(skyB, 142, deepT);
        }

        double subR = 28, subG = 88, subB = 142;
        double totalBlobWeight = 0.0;
        for (Blob blob : SUBMERGED_BLOBS) {
            double dx = ru - blob.x;
            double dy = rv - blob.y;
            if (Math.abs(dx) > blob.rx * 2.4 || Math.abs(dy) > blob.ry * 2.4) continue;
            double lx = (dx * blob.cos - dy * blob.sin) / blob.rx;
            double ly = (dx * blob.sin + dy * blob.cos) / blob.ry;
            double d2 = lx * lx + ly * ly;
            if (d2 < 3.2) {
                double w = Math.exp(-d2 * 1.35) * blob.weight;
                double k = clamp(w, 0, 1);
                subR = mix(subR, blob.r, k);
                subG = mix(subG, blob.g, k);
                subB = mix(subB, blob.b, k);
                totalBlobWeight += w;
            }
        }

        double depthVisibility = clamp(
                Math.pow(v, 0.85) * 0.78 + (0.25 - height * 0.38) * CHOP + clamp(totalBlobWeight * 0.22, 0, 0.38),
                0.06, 0.92
        );

        double r = mix(skyR, subR, depthVisibility);
        double g = mix(skyG, subG, depthVisibility);
        double b = mix(skyB, subB, depthVisibility);

        double slopeMag = Math.sqrt(slopeX * slopeX + slopeY * slopeY);
        double causticRidge = clamp((slopeMag - 0.65) * 1.4 * CHOP, 0.0, 1.0);
        if (causticRidge > 0.05) {
            r = mix(r, 235, causticRidge * 0.42);
            g = mix(g, 168, causticRidge * 0.38);
            b = mix(b, 48, causticRidge * 0.35);
        }

        double sunCenterX = 0.64 - 0.1 * v;
        double distToSun = Math.abs(u + slopeX * 0.08 * CHOP - sunCenterX);
        double colWidth = 0.19 * (1.0 - 0.42 * v) + 0.05;
        double sunFactor = Math.exp(-Math.pow(distToSun / colWidth, 2.0)) * Math.pow(1.0 - v * 0.55, 1.15);
        double facet = clamp((height * 0.65 + slopeY * 0.55 + 0.35) * CHOP, 0.0, 1.6);
        double glint = clamp(sunFactor * facet * GLARE, 0.0, 1.35);

        if (glint > 0.02) {
            double gold = clamp(glint * 1.1, 0.0, 1.0);
            r = mix(r, 255, gold);
            g = mix(g, 212, gold * 0.92);
            b = mix(b, 82, gold * 0.75);
            if (glint > 0.52) {
                double core = clamp((glint - 0.52) * 1.9, 0.0, 1.0);
                r = mix(r, 255, core);
                g = mix(g, 250, core);
                b = mix(b, 232, core);
            }
        }

        return (0xFF << 24) | (clampByte(r) << 16) | (clampByte(g) << 8) | clampByte(b);
    }

    private static double clamp(double v, double min, double max) {
        return v < min ? min : (v > max ? max : v);
    }

    private static int clampInt(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }

    private static int clampByte(double v) {
        int i = (int) Math.round(v);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }
}

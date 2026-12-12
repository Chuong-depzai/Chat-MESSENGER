package org.example.ungdungchat.client.media;

import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamResolution;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service thu hình từ Webcam thời gian thực, xuất khung hình JavaFX cho xem trước cục bộ
 * và nén JPEG chất lượng tối ưu để truyền qua Socket TCP.
 */
public class VideoCaptureService implements AutoCloseable {
    private static final Logger LOGGER = Logger.getLogger(VideoCaptureService.class.getName());

    private static final int TARGET_WIDTH = 640;
    private static final int TARGET_HEIGHT = 480;
    private static final int FRAME_INTERVAL_MS = 55; // ~18 FPS
    private static final float JPEG_QUALITY = 0.62f;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean cameraEnabled = new AtomicBoolean(true);
    private final Object webcamLock = new Object();

    private Webcam webcam;
    private volatile int selectedCameraIndex = 0;
    private volatile boolean networkStreamingEnabled = false;
    private Thread captureThread;

    private Consumer<Image> localFrameConsumer;
    private Consumer<byte[]> encodedFrameConsumer;
    private Consumer<String> cameraStatusConsumer;

    private int[] argbBuffer;

    static {
        ensureNativeGrabberLoaded();
    }

    /**
     * Giải nén thư viện native OpenIMAJGrabber từ module webcam.capture ra thư mục tạm
     * và khai báo đường dẫn qua system property cho BridJ (khắc phục lỗi không tìm thấy DLL khi chạy JPMS module-path).
     */
    private static void ensureNativeGrabberLoaded() {
        if (System.getProperty("bridj.OpenIMAJGrabber.library") != null) {
            return;
        }
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            String arch = System.getProperty("os.arch", "").toLowerCase();
            boolean is64 = arch.contains("64");

            String resourcePath;
            String fileName;
            if (os.contains("win")) {
                resourcePath = "/com/github/sarxos/webcam/ds/buildin/lib/" + (is64 ? "win64" : "win32") + "/OpenIMAJGrabber.dll";
                fileName = "OpenIMAJGrabber.dll";
            } else if (os.contains("mac")) {
                resourcePath = "/com/github/sarxos/webcam/ds/buildin/lib/darwin_universal/libOpenIMAJGrabber.dylib";
                fileName = "libOpenIMAJGrabber.dylib";
            } else {
                resourcePath = "/com/github/sarxos/webcam/ds/buildin/lib/" + (is64 ? "linux_x64" : "linux_x86") + "/OpenIMAJGrabber.so";
                fileName = "OpenIMAJGrabber.so";
            }

            try (InputStream is = Webcam.class.getResourceAsStream(resourcePath)) {
                if (is == null) return;
                Path tempDir = Files.createTempDirectory("ungdungchat-cam-natives");
                tempDir.toFile().deleteOnExit();
                Path targetLib = tempDir.resolve(fileName);
                Files.copy(is, targetLib, StandardCopyOption.REPLACE_EXISTING);
                targetLib.toFile().deleteOnExit();
                System.setProperty("bridj.OpenIMAJGrabber.library", targetLib.toAbsolutePath().toString());
            }
        } catch (Throwable t) {
            LOGGER.log(Level.WARNING, "Không thể nạp trước thư viện native camera: {0}", t.getMessage());
        }
    }

    /** Lấy danh sách tên các camera khả dụng trên máy */
    public static List<String> getAvailableCameraNames() {
        try {
            List<Webcam> cams = Webcam.getWebcams(3000);
            if (cams == null || cams.isEmpty()) return Collections.emptyList();
            return cams.stream().map(Webcam::getName).toList();
        } catch (Throwable t) {
            LOGGER.log(Level.WARNING, "Không thể liệt kê webcam: {0}", t.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Bắt đầu thu hình từ webcam.
     *
     * @param localFrameConsumer   nhận khung hình JavaFX cho PiP xem trước cục bộ
     * @param encodedFrameConsumer nhận mảng byte JPEG để gửi qua TCP (chỉ gọi khi networkStreamingEnabled = true)
     * @param cameraStatusConsumer thông báo trạng thái hoặc lỗi camera
     */
    public synchronized void start(Consumer<Image> localFrameConsumer,
                                   Consumer<byte[]> encodedFrameConsumer,
                                   Consumer<String> cameraStatusConsumer) {
        this.localFrameConsumer = localFrameConsumer;
        this.encodedFrameConsumer = encodedFrameConsumer;
        this.cameraStatusConsumer = cameraStatusConsumer;

        if (running.get()) {
            return;
        }
        running.set(true);
        cameraEnabled.set(true);

        captureThread = new Thread(this::captureLoop, "video-capture-thread");
        captureThread.setDaemon(true);
        captureThread.start();
    }

    /** Bật hoặc tắt việc gửi khung hình lên mạng (tắt khi đang đổ chuông, bật khi đã kết nối) */
    public void setNetworkStreamingEnabled(boolean enabled) {
        this.networkStreamingEnabled = enabled;
    }

    /** Bật hoặc tắt camera (khi tắt sẽ giải phóng thiết bị phần cứng ngay) */
    public void setCameraEnabled(boolean enabled) {
        cameraEnabled.set(enabled);
        if (!enabled) {
            closeCurrentWebcam();
            notifyStatus("CAMERA_OFF");
        }
    }

    public boolean isCameraEnabled() {
        return cameraEnabled.get();
    }

    /** Chuyển đổi sang camera khác theo chỉ số */
    public void switchCamera(int index) {
        this.selectedCameraIndex = Math.max(0, index);
        closeCurrentWebcam();
    }

    /** Thử mở lại camera (hữu ích khi thiết bị vừa được giải phóng) */
    public void retryOpenCamera() {
        closeCurrentWebcam();
        cameraEnabled.set(true);
    }

    private void captureLoop() {
        while (running.get()) {
            long frameStart = System.currentTimeMillis();

            if (!cameraEnabled.get()) {
                sleepQuietly(120);
                continue;
            }

            Webcam activeCam = ensureWebcamOpen();
            if (activeCam == null) {
                sleepQuietly(1200);
                continue;
            }

            try {
                BufferedImage raw = activeCam.getImage();
                if (raw != null) {
                    BufferedImage scaled = scaleToMaxBounds(raw, TARGET_WIDTH, TARGET_HEIGHT);

                    if (localFrameConsumer != null) {
                        Image fxImg = toFxImage(scaled);
                        if (fxImg != null) {
                            localFrameConsumer.accept(fxImg);
                        }
                    }

                    if (networkStreamingEnabled && encodedFrameConsumer != null && cameraEnabled.get()) {
                        byte[] jpeg = encodeJpeg(scaled, JPEG_QUALITY);
                        if (jpeg != null && jpeg.length > 0) {
                            encodedFrameConsumer.accept(jpeg);
                        }
                    }
                }
            } catch (Throwable t) {
                LOGGER.log(Level.WARNING, "Lỗi đọc khung hình webcam: {0}", t.getMessage());
                closeCurrentWebcam();
                notifyStatus("Lỗi đọc camera: " + t.getMessage());
                sleepQuietly(500);
                continue;
            }

            long elapsed = System.currentTimeMillis() - frameStart;
            long remaining = FRAME_INTERVAL_MS - elapsed;
            if (remaining > 0) {
                sleepQuietly(remaining);
            }
        }

        closeCurrentWebcam();
    }

    private Webcam ensureWebcamOpen() {
        synchronized (webcamLock) {
            if (!running.get() || !cameraEnabled.get()) return null;
            if (webcam != null && webcam.isOpen()) {
                return webcam;
            }

            try {
                List<Webcam> cams = Webcam.getWebcams(3000);
                if (cams == null || cams.isEmpty()) {
                    notifyStatus("Không tìm thấy camera trên thiết bị");
                    return null;
                }

                int idx = Math.min(selectedCameraIndex, cams.size() - 1);
                Webcam candidate = cams.get(idx);
                if (candidate.getLock().isLocked()) {
                    notifyStatus("Camera đang được dùng bởi cửa sổ khác");
                    return null;
                }

                Dimension bestSize = pickBestSize(candidate);
                candidate.setViewSize(bestSize);
                if (!candidate.open(true)) {
                    notifyStatus("Không thể mở camera " + candidate.getName());
                    return null;
                }

                webcam = candidate;
                notifyStatus("CAMERA_READY:" + candidate.getName());
                return webcam;
            } catch (Throwable t) {
                LOGGER.log(Level.WARNING, "Không thể mở webcam: {0}", t.getMessage());
                notifyStatus("Camera bận hoặc không khả dụng");
                return null;
            }
        }
    }

    private Dimension pickBestSize(Webcam cam) {
        Dimension[] sizes = cam.getViewSizes();
        if (sizes != null && sizes.length > 0) {
            Dimension best = sizes[0];
            for (Dimension d : sizes) {
                if (d.width == 640 && d.height == 480) return d;
                if (d.width <= 640 && d.width > best.width) {
                    best = d;
                }
            }
            if (best.width <= 800) return best;
        }
        return WebcamResolution.VGA.getSize();
    }

    private void closeCurrentWebcam() {
        synchronized (webcamLock) {
            if (webcam != null) {
                try {
                    if (webcam.isOpen()) {
                        webcam.close();
                    }
                } catch (Throwable ignored) {}
                webcam = null;
            }
        }
    }

    private void notifyStatus(String status) {
        if (cameraStatusConsumer != null) {
            cameraStatusConsumer.accept(status);
        }
    }

    private static BufferedImage scaleToMaxBounds(BufferedImage src, int maxW, int maxH) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxW && h <= maxH) {
            return src;
        }
        double scale = Math.min((double) maxW / w, (double) maxH / h);
        int nw = Math.max(1, (int) Math.round(w * scale));
        int nh = Math.max(1, (int) Math.round(h * scale));
        BufferedImage dst = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, nw, nh, null);
        g.dispose();
        return dst;
    }

    private Image toFxImage(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        if (w <= 0 || h <= 0) return null;

        int needed = w * h;
        if (argbBuffer == null || argbBuffer.length != needed) {
            argbBuffer = new int[needed];
        }
        img.getRGB(0, 0, w, h, argbBuffer, 0, w);

        WritableImage fx = new WritableImage(w, h);
        PixelWriter pw = fx.getPixelWriter();
        pw.setPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), argbBuffer, 0, w);
        return fx;
    }

    private static byte[] encodeJpeg(BufferedImage src, float quality) {
        BufferedImage rgbImage = src;
        if (src.getType() != BufferedImage.TYPE_INT_RGB && src.getType() != BufferedImage.TYPE_3BYTE_BGR) {
            rgbImage = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgbImage.createGraphics();
            g.drawImage(src, 0, 0, null);
            g.dispose();
        }

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) return null;

        ImageWriter writer = writers.next();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(24 * 1024);
             MemoryCacheImageOutputStream mcios = new MemoryCacheImageOutputStream(baos)) {
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
            }
            writer.setOutput(mcios);
            writer.write(null, new IIOImage(rgbImage, null, null), param);
            mcios.flush();
            return baos.toByteArray();
        } catch (Exception e) {
            return null;
        } finally {
            writer.dispose();
        }
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Dừng thu hình và giải phóng webcam */
    public synchronized void stop() {
        running.set(false);
        networkStreamingEnabled = false;
        if (captureThread != null) {
            captureThread.interrupt();
            captureThread = null;
        }
        closeCurrentWebcam();
    }

    @Override
    public void close() {
        stop();
    }
}

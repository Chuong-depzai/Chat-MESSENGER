package org.example.ungdungchat.client.media;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service ghi âm microphone phục vụ gửi tin nhắn thoại WAV và stream âm thanh cuộc gọi.
 *
 * <p>Định dạng ghi âm chuẩn: PCM_SIGNED 16000Hz, 16-bit, Mono, Little-Endian.</p>
 *
 * @author Senior JavaFX Developer
 */
public class AudioRecorder implements AutoCloseable {
    private static final Logger LOGGER = Logger.getLogger(AudioRecorder.class.getName());

    public static final AudioFormat FORMAT = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            16000.0f,
            16,
            1,
            2,
            16000.0f,
            false
    );

    private TargetDataLine targetLine;
    private final AtomicBoolean isRecordingVoiceMessage = new AtomicBoolean(false);
    private final AtomicBoolean isCallStreaming = new AtomicBoolean(false);
    private final AtomicBoolean isCallMuted = new AtomicBoolean(false);
    private volatile Consumer<Double> callLevelConsumer;
    private ByteArrayOutputStream voiceMessageBuffer;

    /** Bắt đầu ghi âm tin nhắn thoại */
    public boolean startVoiceRecording() {
        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
            if (!AudioSystem.isLineSupported(info)) {
                LOGGER.warning("Không tìm thấy thiết bị Microphone hỗ trợ định dạng.");
                return false;
            }
            targetLine = (TargetDataLine) AudioSystem.getLine(info);
            targetLine.open(FORMAT);
            targetLine.start();

            isRecordingVoiceMessage.set(true);
            voiceMessageBuffer = new ByteArrayOutputStream();

            Thread recordThread = new Thread(() -> {
                byte[] buffer = new byte[1024];
                while (isRecordingVoiceMessage.get() && targetLine != null && targetLine.isOpen()) {
                    int read = targetLine.read(buffer, 0, buffer.length);
                    if (read > 0) {
                        voiceMessageBuffer.write(buffer, 0, read);
                    }
                }
            }, "voice-record-thread");
            recordThread.setDaemon(true);
            recordThread.start();
            return true;
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Lỗi bắt đầu ghi âm: {0}", e.getMessage());
            return false;
        }
    }

    /** Dừng ghi âm và xuất ra file WAV tạm thời */
    public File stopVoiceRecording() {
        isRecordingVoiceMessage.set(false);
        if (targetLine != null) {
            targetLine.stop();
            targetLine.close();
            targetLine = null;
        }

        if (voiceMessageBuffer == null || voiceMessageBuffer.size() == 0) {
            return null;
        }

        try {
            byte[] audioBytes = voiceMessageBuffer.toByteArray();
            ByteArrayInputStream bais = new ByteArrayInputStream(audioBytes);
            AudioInputStream ais = new AudioInputStream(bais, FORMAT, audioBytes.length / FORMAT.getFrameSize());

            File tempFile = File.createTempFile("voice_record_", ".wav");
            tempFile.deleteOnExit();
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, tempFile);
            return tempFile;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Lỗi ghi file WAV: {0}", e.getMessage());
            return null;
        }
    }

    /** Kiểm tra xem đang trong trạng thái ghi âm thoại không */
    public boolean isRecording() {
        return isRecordingVoiceMessage.get();
    }

    /** Bắt đầu thu âm và stream trực tiếp gói PCM cho cuộc gọi thoại */
    public void startCallAudioStreaming(Consumer<byte[]> pcmChunkConsumer) {
        if (isCallStreaming.get()) return;
        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
            if (!AudioSystem.isLineSupported(info)) return;

            TargetDataLine callLine = (TargetDataLine) AudioSystem.getLine(info);
            callLine.open(FORMAT);
            callLine.start();
            isCallStreaming.set(true);

            Thread streamThread = new Thread(() -> {
                byte[] buffer = new byte[640]; // 20ms chunk tại 16kHz 16-bit mono
                while (isCallStreaming.get()) {
                    int read = callLine.read(buffer, 0, buffer.length);
                    if (read > 0 && !isCallMuted.get()) {
                        byte[] chunk = new byte[read];
                        System.arraycopy(buffer, 0, chunk, 0, read);
                        pcmChunkConsumer.accept(chunk);

                        Consumer<Double> lvlConsumer = callLevelConsumer;
                        if (lvlConsumer != null) {
                            lvlConsumer.accept(computeRmsLevel(chunk));
                        }
                    } else if (callLevelConsumer != null) {
                        callLevelConsumer.accept(0.0);
                    }
                }
                callLine.stop();
                callLine.close();
            }, "call-audio-stream-thread");
            streamThread.setDaemon(true);
            streamThread.start();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Lỗi streaming âm thanh cuộc gọi: {0}", e.getMessage());
        }
    }

    /** Bật/tắt tiếng micro trong khi đang gọi */
    public void setCallAudioMuted(boolean muted) {
        isCallMuted.set(muted);
    }

    /** Kiểm tra micro có đang bị tắt tiếng trong cuộc gọi không */
    public boolean isCallAudioMuted() {
        return isCallMuted.get();
    }

    /** Đặt callback nhận mức âm lượng micro thời gian thực (0.0 -> 1.0) trong cuộc gọi */
    public void setCallAudioLevelConsumer(Consumer<Double> consumer) {
        this.callLevelConsumer = consumer;
    }

    private static double computeRmsLevel(byte[] pcm) {
        if (pcm == null || pcm.length < 2) return 0.0;
        long sumSq = 0;
        int samples = pcm.length / 2;
        for (int i = 0; i < samples; i++) {
            short sample = (short) ((pcm[i * 2] & 0xFF) | (pcm[i * 2 + 1] << 8));
            sumSq += (long) sample * sample;
        }
        double rms = Math.sqrt((double) sumSq / samples);
        return Math.min(1.0, rms / 6500.0);
    }

    /** Dừng streaming âm thanh cuộc gọi */
    public void stopCallAudioStreaming() {
        isCallStreaming.set(false);
        isCallMuted.set(false);
        callLevelConsumer = null;
    }

    @Override
    public void close() {
        stopCallAudioStreaming();
        if (isRecordingVoiceMessage.get()) {
            stopVoiceRecording();
        }
    }
}

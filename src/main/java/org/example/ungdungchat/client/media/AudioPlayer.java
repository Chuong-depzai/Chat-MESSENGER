package org.example.ungdungchat.client.media;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service phát âm thanh qua loa (tin nhắn thoại WAV và luồng PCM cuộc gọi thoại).
 *
 * @author Senior JavaFX Developer
 */
public class AudioPlayer implements AutoCloseable {
    private static final Logger LOGGER = Logger.getLogger(AudioPlayer.class.getName());

    public static final AudioFormat FORMAT = AudioRecorder.FORMAT;

    private SourceDataLine speakerLine;
    private Clip activeClip;
    private final BlockingQueue<byte[]> pcmQueue = new ArrayBlockingQueue<>(20);
    private volatile boolean running = true;
    private Thread pcmPlaybackThread;

    public AudioPlayer() {
        initSpeaker();
        startPcmWorker();
    }

    private void initSpeaker() {
        try {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, FORMAT);
            if (AudioSystem.isLineSupported(info)) {
                speakerLine = (SourceDataLine) AudioSystem.getLine(info);
                speakerLine.open(FORMAT);
                speakerLine.start();
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Không thể khởi tạo line loa: {0}", e.getMessage());
        }
    }

    private void startPcmWorker() {
        pcmPlaybackThread = new Thread(() -> {
            while (running) {
                try {
                    byte[] chunk = pcmQueue.take();
                    if (speakerLine != null && speakerLine.isOpen()) {
                        speakerLine.write(chunk, 0, chunk.length);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception ignored) {}
            }
        }, "audio-pcm-playback-thread");
        pcmPlaybackThread.setDaemon(true);
        pcmPlaybackThread.start();
    }

    /** Phát gói tin PCM nhị phân nhận được từ cuộc gọi thoại/video (không block luồng mạng) */
    public void playPcmChunk(byte[] pcmData) {
        if (pcmData == null || pcmData.length == 0 || speakerLine == null || !speakerLine.isOpen()) {
            return;
        }
        if (!pcmQueue.offer(pcmData)) {
            pcmQueue.poll();
            pcmQueue.offer(pcmData);
        }
    }

    /** Phát file âm thanh WAV */
    public synchronized void playWavFile(File wavFile) {
        stopPlayback();
        new Thread(() -> {
            try (AudioInputStream audioStream = AudioSystem.getAudioInputStream(wavFile)) {
                Clip clip = AudioSystem.getClip();
                clip.open(audioStream);
                synchronized (this) {
                    activeClip = clip;
                }
                clip.start();
            } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
                LOGGER.log(Level.WARNING, "Lỗi phát file WAV: {0}", e.getMessage());
            }
        }, "audio-play-thread").start();
    }

    /** Dừng phát âm thanh hiện tại */
    public synchronized void stopPlayback() {
        pcmQueue.clear();
        if (activeClip != null) {
            try {
                if (activeClip.isRunning()) {
                    activeClip.stop();
                }
                activeClip.close();
            } catch (Exception ignored) {}
            activeClip = null;
        }
    }

    @Override
    public void close() {
        running = false;
        if (pcmPlaybackThread != null) {
            pcmPlaybackThread.interrupt();
        }
        pcmQueue.clear();
        stopPlayback();
        if (speakerLine != null) {
            speakerLine.stop();
            speakerLine.close();
            speakerLine = null;
        }
    }
}

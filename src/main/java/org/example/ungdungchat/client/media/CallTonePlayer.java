package org.example.ungdungchat.client.media;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Trình phát âm thanh tổng hợp nhẹ cho cuộc gọi (nhạc chuông đến, tiếng chuông chờ, tiếng kết thúc).
 * Không phụ thuộc file WAV/MP3 ngoài, tự ngắt ngay lập tức khi có cuộc gọi được trả lời hoặc kết thúc.
 */
public final class CallTonePlayer {

    private static final float SAMPLE_RATE = 16000.0f;
    private static final AudioFormat FORMAT = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED, SAMPLE_RATE, 16, 1, 2, SAMPLE_RATE, false
    );

    private final AtomicBoolean playing = new AtomicBoolean(false);
    private Thread toneThread;

    /** Phát âm chuông chờ cho người gọi (beep nhẹ mỗi 3 giây) */
    public synchronized void startRingback() {
        stop();
        playing.set(true);
        toneThread = new Thread(() -> {
            try (SourceDataLine line = openLine()) {
                if (line == null) return;
                byte[] tone = synthesizeTone(440.0, 480.0, 650, 0.14);
                while (playing.get()) {
                    writeInterruptibly(line, tone);
                    sleepInterruptibly(2200);
                }
            } catch (Exception ignored) {}
        }, "call-ringback-thread");
        toneThread.setDaemon(true);
        toneThread.start();
    }

    /** Phát nhạc chuông cuộc gọi đến (âm đôi êm dịu lặp lại) */
    public synchronized void startRingtone() {
        stop();
        playing.set(true);
        toneThread = new Thread(() -> {
            try (SourceDataLine line = openLine()) {
                if (line == null) return;
                byte[] chime1 = synthesizeTone(587.33, 880.0, 220, 0.22);
                byte[] chime2 = synthesizeTone(783.99, 1046.50, 320, 0.22);
                byte[] silenceShort = new byte[(int) (SAMPLE_RATE * 0.08) * 2];
                while (playing.get()) {
                    writeInterruptibly(line, chime1);
                    writeInterruptibly(line, silenceShort);
                    writeInterruptibly(line, chime2);
                    sleepInterruptibly(2000);
                }
            } catch (Exception ignored) {}
        }, "call-ringtone-thread");
        toneThread.setDaemon(true);
        toneThread.start();
    }

    /** Phát một tiếng bíp ngắn khi kết thúc cuộc gọi */
    public synchronized void playEndTone() {
        stop();
        Thread t = new Thread(() -> {
            try (SourceDataLine line = openLine()) {
                if (line == null) return;
                byte[] endTone = synthesizeTone(380.0, 290.0, 180, 0.16);
                line.write(endTone, 0, endTone.length);
                line.drain();
            } catch (Exception ignored) {}
        }, "call-endtone-thread");
        t.setDaemon(true);
        t.start();
    }

    /** Dừng ngay lập tức âm chuông hiện tại */
    public synchronized void stop() {
        playing.set(false);
        if (toneThread != null) {
            toneThread.interrupt();
            toneThread = null;
        }
    }

    private SourceDataLine openLine() {
        try {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, FORMAT);
            if (!AudioSystem.isLineSupported(info)) return null;
            SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(FORMAT);
            line.start();
            return line;
        } catch (Exception e) {
            return null;
        }
    }

    private void writeInterruptibly(SourceDataLine line, byte[] pcm) {
        int offset = 0;
        int chunk = 640;
        while (playing.get() && offset < pcm.length) {
            int len = Math.min(chunk, pcm.length - offset);
            line.write(pcm, offset, len);
            offset += len;
        }
    }

    private void sleepInterruptibly(long ms) {
        long end = System.currentTimeMillis() + ms;
        while (playing.get() && System.currentTimeMillis() < end) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private static byte[] synthesizeTone(double freq1, double freq2, int durationMs, double volume) {
        int samples = (int) (SAMPLE_RATE * durationMs / 1000.0);
        byte[] pcm = new byte[samples * 2];
        int fadeSamples = Math.min(samples / 4, (int) (SAMPLE_RATE * 0.025));

        for (int i = 0; i < samples; i++) {
            double t = i / SAMPLE_RATE;
            double env = 1.0;
            if (i < fadeSamples) {
                env = (double) i / fadeSamples;
            } else if (i > samples - fadeSamples) {
                env = (double) (samples - i) / fadeSamples;
            }
            double wave = 0.5 * (Math.sin(2.0 * Math.PI * freq1 * t) + Math.sin(2.0 * Math.PI * freq2 * t));
            short val = (short) (wave * env * volume * Short.MAX_VALUE);
            pcm[i * 2] = (byte) (val & 0xFF);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return pcm;
    }
}

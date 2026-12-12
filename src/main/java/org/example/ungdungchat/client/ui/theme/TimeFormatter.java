package org.example.ungdungchat.client.ui.theme;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Tiện ích định dạng thời gian chuẩn Messenger Desktop:
 * vừa xong, N phút, N giờ, Hôm qua, dd/MM, dd/MM/yyyy.
 *
 * @author Senior JavaFX Developer
 */
public final class TimeFormatter {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_SHORT_FORMAT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DATE_FULL_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private TimeFormatter() {}

    /**
     * Định dạng thời gian ngắn gọn cho danh sách hội thoại.
     *
     * @param instant Thời điểm cần định dạng
     * @return Chuỗi thời gian trực quan (vừa xong, 5 phút, 2 giờ, Hôm qua, 12/03)
     */
    public static String formatShort(Instant instant) {
        if (instant == null) return "";
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime time = instant.atZone(ZoneId.systemDefault());

        long diffSec = ChronoUnit.SECONDS.between(time, now);
        if (diffSec < 60) return "vừa xong";

        long diffMin = ChronoUnit.MINUTES.between(time, now);
        if (diffMin < 60) return diffMin + " phút";

        long diffHours = ChronoUnit.HOURS.between(time, now);
        if (diffHours < 24 && time.toLocalDate().equals(now.toLocalDate())) {
            return diffHours + " giờ";
        }

        if (time.toLocalDate().equals(now.toLocalDate().minusDays(1))) {
            return "Hôm qua";
        }

        if (time.getYear() == now.getYear()) {
            return time.format(DATE_SHORT_FORMAT);
        }

        return time.format(DATE_FULL_FORMAT);
    }

    /**
     * Định dạng nhãn phân cách ngày trong luồng tin nhắn (Hôm nay, Hôm qua, dd/MM/yyyy).
     *
     * @param instant Thời điểm của tin nhắn
     * @return Tên ngày phân cách
     */
    public static String formatDateSeparator(Instant instant) {
        if (instant == null) return "Hôm nay";
        LocalDate today = LocalDate.now();
        LocalDate msgDate = instant.atZone(ZoneId.systemDefault()).toLocalDate();

        if (msgDate.equals(today)) {
            return "Hôm nay";
        }
        if (msgDate.equals(today.minusDays(1))) {
            return "Hôm qua";
        }
        return msgDate.format(DATE_FULL_FORMAT);
    }

    /**
     * Định dạng giờ phút hiển thị trên bubble (HH:mm).
     */
    public static String formatTime(Instant instant) {
        if (instant == null) return "";
        return instant.atZone(ZoneId.systemDefault()).format(TIME_FORMAT);
    }

    /**
     * Định dạng thời lượng âm thanh (mm:ss).
     */
    public static String formatDuration(int seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }
}

package com.example.appointmentbooking.util;

import com.example.appointmentbooking.model.Appointment;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AppointmentValidator {

    private static final String PATTERN = "dd/MM/yyyy HH:mm";
    public static final String WORK_START = "08:00";
    public static final String WORK_END = "17:00";

    private static SimpleDateFormat newFormat(String pattern) {
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.getDefault());
        f.setLenient(false); // 31/02/2026 sẽ bị coi là sai
        return f;
    }

    /** Ngày giờ đúng định dạng và tồn tại thật. */
    public static boolean isValidDateTime(String date, String time) {
        return parse(date, time) != null;
    }

    /** true nếu thời điểm đã qua. Dữ liệu sai định dạng cũng coi là không hợp lệ. */
    public static boolean isInPast(String date, String time) {
        Date d = parse(date, time);
        return d == null || d.getTime() < System.currentTimeMillis();
    }

    /** Giờ nằm trong khung làm việc 08:00 - 17:00 (so sánh chuỗi HH:mm). */
    public static boolean isWithinWorkingHours(String time) {
        return time.compareTo(WORK_START) >= 0 && time.compareTo(WORK_END) <= 0;
    }

    /** Đổi sang mili-giây để sắp xếp; -1 nếu sai định dạng. */
    public static long toMillis(String date, String time) {
        Date d = parse(date, time);
        return d == null ? -1 : d.getTime();
    }

    /** Đếm số lịch theo trạng thái. */
    public static int countByStatus(List<Appointment> list, String status) {
        int count = 0;
        for (Appointment a : list) {
            if (a.getStatus().equals(status)) count++;
        }
        return count;
    }

    /** Lịch "Sắp tới": đang ở trạng thái Đã đặt và chưa qua giờ hẹn. */
    public static boolean isUpcoming(Appointment a) {
        return Appointment.STATUS_BOOKED.equals(a.getStatus())
                && toMillis(a.getDate(), a.getTime()) >= System.currentTimeMillis();
    }

    public static boolean isToday(String date) {
        return date.equals(formatDate(Calendar.getInstance()));
    }

    public static String formatDate(Calendar c) {
        return String.format(Locale.getDefault(), "%02d/%02d/%04d",
                c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR));
    }

    /**
     * Trùng khung giờ: cùng dịch vụ + cùng ngày + cùng giờ.
     * Lịch đã hủy không tính. excludeId dùng khi chỉnh sửa (bỏ qua chính nó),
     * đặt mới thì truyền 0.
     */
    public static boolean hasConflict(List<Appointment> list, String service,
                                      String date, String time, int excludeId) {
        for (Appointment a : list) {
            if (a.getId() == excludeId) continue;
            if (Appointment.STATUS_CANCELLED.equals(a.getStatus())) continue;
            if (a.getService().equals(service)
                    && a.getDate().equals(date)
                    && a.getTime().equals(time)) {
                return true;
            }
        }
        return false;
    }

    /** Thứ Hai của tuần chứa ngày c, lúc 00:00. */
    public static Calendar mondayOf(Calendar c) {
        Calendar m = (Calendar) c.clone();
        m.set(Calendar.HOUR_OF_DAY, 0);
        m.set(Calendar.MINUTE, 0);
        m.set(Calendar.SECOND, 0);
        m.set(Calendar.MILLISECOND, 0);
        int dow = (m.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Thứ Hai = 0 ... Chủ nhật = 6
        m.add(Calendar.DAY_OF_MONTH, -dow);
        return m;
    }

    /** Số thứ tự tuần tính từ tuần hiện tại (Tuần 1). Ngày cũ hơn gộp vào Tuần 1. */
    public static int weekIndex(String date) {
        try {
            Date d = newFormat("dd/MM/yyyy").parse(date);
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            long diff = mondayOf(c).getTimeInMillis()
                    - mondayOf(Calendar.getInstance()).getTimeInMillis();
            int w = (int) Math.round(diff / (7 * 24 * 3600 * 1000.0)) + 1;
            return Math.max(1, w);
        } catch (ParseException | NullPointerException e) {
            return 1;
        }
    }

    private static Date parse(String date, String time) {
        if (date == null || time == null
                || date.trim().isEmpty() || time.trim().isEmpty()) return null;
        try {
            return newFormat(PATTERN).parse(date.trim() + " " + time.trim());
        } catch (ParseException e) {
            return null;
        }
    }
}

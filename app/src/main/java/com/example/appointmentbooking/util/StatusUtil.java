package com.example.appointmentbooking.util;

import android.content.Context;

import androidx.annotation.ColorRes;
import androidx.core.content.ContextCompat;

import com.example.appointmentbooking.R;
import com.example.appointmentbooking.model.Appointment;

public class StatusUtil {

    public static String label(Context c, String status) {
        if (Appointment.STATUS_DONE.equals(status)) return c.getString(R.string.status_done);
        if (Appointment.STATUS_CANCELLED.equals(status)) return c.getString(R.string.status_cancelled);
        return c.getString(R.string.status_booked);
    }

    /** Màu chữ của nhãn trạng thái. */
    public static int color(Context c, String status) {
        return ContextCompat.getColor(c, colorRes(status, R.color.accent, R.color.ok, R.color.bad));
    }

    /** Màu nền nhạt của nhãn trạng thái. */
    public static int tint(Context c, String status) {
        return ContextCompat.getColor(c, colorRes(status, R.color.tint, R.color.ok_tint, R.color.bad_tint));
    }

    /** Màu chấm tròn trong danh sách tuần. */
    public static int dot(Context c, String status) {
        return ContextCompat.getColor(c, colorRes(status, R.color.warn, R.color.ok, R.color.hint));
    }

    @ColorRes
    private static int colorRes(String status, int booked, int done, int cancelled) {
        if (Appointment.STATUS_DONE.equals(status)) return done;
        if (Appointment.STATUS_CANCELLED.equals(status)) return cancelled;
        return booked;
    }
}

package com.example.appointmentbooking.util;

import android.content.Intent;
import android.os.Build;

import com.example.appointmentbooking.model.Appointment;

public class IntentHelper {
    public static final String EXTRA_APPOINTMENT = "appointment";

    /** Lấy Appointment từ Intent (xử lý khác biệt API 33+). Trả về null nếu không có. */
    public static Appointment getAppointment(Intent intent) {
        if (intent == null) return null;
        if (Build.VERSION.SDK_INT >= 33) {
            return intent.getSerializableExtra(EXTRA_APPOINTMENT, Appointment.class);
        }
        Object o = intent.getSerializableExtra(EXTRA_APPOINTMENT);
        return (o instanceof Appointment) ? (Appointment) o : null;
    }
}

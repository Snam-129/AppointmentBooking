package com.example.appointmentbooking;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.appointmentbooking.db.AppointmentDbHelper;
import com.example.appointmentbooking.model.Appointment;
import com.example.appointmentbooking.util.AppointmentValidator;
import com.example.appointmentbooking.util.IntentHelper;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Màn hình 2: đặt lịch mới hoặc sửa lịch (khi Intent có kèm Appointment). */
public class BookingActivity extends AppCompatActivity {
    private static final String KEY_SVC = "svc";
    private static final String KEY_YEAR = "year";
    private static final String KEY_MONTH = "month";
    private static final String KEY_DAY = "day";
    private static final String KEY_TIME = "time";

    /** Khung giờ làm việc: 08:00, 08:30 ... 16:30 */
    private static final List<String> WORK = new ArrayList<>();
    static {
        for (int m = 8 * 60; m <= 16 * 60 + 30; m += 30) {
            WORK.add(String.format(Locale.getDefault(), "%02d:%02d", m / 60, m % 60));
        }
    }

    private AppointmentDbHelper db;
    private Appointment editing; // null = đặt mới
    private String[] services;
    private LayoutInflater inflater;

    private EditText etName;
    private LinearLayout llServices;
    private TextView tvDate;
    private GridLayout gridChips;
    private MaterialButton btnOtherTime;

    // Trạng thái cần khôi phục khi xoay màn hình
    private int svcIndex = 0;
    private int year, month, day;
    private String time = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        db = new AppointmentDbHelper(this);
        inflater = LayoutInflater.from(this);
        services = getResources().getStringArray(R.array.services);

        etName = findViewById(R.id.etName);
        llServices = findViewById(R.id.llServices);
        tvDate = findViewById(R.id.tvDate);
        gridChips = findViewById(R.id.gridChips);
        btnOtherTime = findViewById(R.id.btnOtherTime);
        TextView tvTitle = findViewById(R.id.tvTitle);

        editing = IntentHelper.getAppointment(getIntent());
        tvTitle.setText(editing == null ? R.string.title_booking : R.string.title_edit);

        if (savedInstanceState != null) {
            // Xoay màn hình: khôi phục dịch vụ, ngày, giờ đã chọn
            // (EditText có id nên hệ thống tự khôi phục tên)
            svcIndex = savedInstanceState.getInt(KEY_SVC, 0);
            year = savedInstanceState.getInt(KEY_YEAR);
            month = savedInstanceState.getInt(KEY_MONTH);
            day = savedInstanceState.getInt(KEY_DAY);
            time = savedInstanceState.getString(KEY_TIME, "");
        } else if (editing != null) {
            fillFromAppointment();
        } else {
            Calendar today = Calendar.getInstance();
            year = today.get(Calendar.YEAR);
            month = today.get(Calendar.MONTH);
            day = today.get(Calendar.DAY_OF_MONTH);
        }

        findViewById(R.id.btnClose).setOnClickListener(v -> finish());
        tvDate.setOnClickListener(v -> pickDate());
        btnOtherTime.setOnClickListener(v -> pickOtherTime());
        findViewById(R.id.btnSave).setOnClickListener(v -> onSaveClicked());

        paintServices();
        paintDate();
        paintChips();
    }

    private void fillFromAppointment() {
        etName.setText(editing.getCustomerName());
        for (int i = 0; i < services.length; i++) {
            if (services[i].equals(editing.getService())) svcIndex = i;
        }
        try {
            String[] d = editing.getDate().split("/");
            day = Integer.parseInt(d[0]);
            month = Integer.parseInt(d[1]) - 1;
            year = Integer.parseInt(d[2]);
        } catch (Exception e) {
            Calendar today = Calendar.getInstance();
            year = today.get(Calendar.YEAR);
            month = today.get(Calendar.MONTH);
            day = today.get(Calendar.DAY_OF_MONTH);
        }
        time = editing.getTime();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_SVC, svcIndex);
        outState.putInt(KEY_YEAR, year);
        outState.putInt(KEY_MONTH, month);
        outState.putInt(KEY_DAY, day);
        outState.putString(KEY_TIME, time);
    }

    private String dateString() {
        return String.format(Locale.getDefault(), "%02d/%02d/%04d", day, month + 1, year);
    }

    private void paintServices() {
        llServices.removeAllViews();
        for (int i = 0; i < services.length; i++) {
            TextView opt = (TextView) inflater.inflate(R.layout.item_option, llServices, false);
            opt.setText(services[i]);
            opt.setSelected(i == svcIndex);
            final int index = i;
            opt.setOnClickListener(v -> {
                svcIndex = index;
                paintServices();
                paintChips(); // dịch vụ khác -> khung giờ trống khác
            });
            llServices.addView(opt);
        }
    }

    private void paintDate() {
        tvDate.setText(getString(R.string.date_format, dateString()));
    }

    private boolean isBlocked(List<Appointment> all, String t) {
        return AppointmentValidator.hasConflict(all, services[svcIndex], dateString(), t,
                editing == null ? 0 : editing.getId())
                || AppointmentValidator.isInPast(dateString(), t);
    }

    /** Vẽ lại các chip giờ: chip đã có lịch (cùng dịch vụ + ngày) hoặc đã qua bị làm mờ. */
    private void paintChips() {
        List<Appointment> all = db.getAll();
        if (!time.isEmpty() && isBlocked(all, time)) time = "";

        gridChips.removeAllViews();
        for (String t : WORK) {
            TextView chip = (TextView) inflater.inflate(R.layout.item_chip, gridChips, false);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            chip.setLayoutParams(lp);
            chip.setText(t);

            boolean blocked = isBlocked(all, t);
            chip.setEnabled(!blocked);
            chip.setAlpha(blocked ? 0.35f : 1f);
            if (blocked) chip.setPaintFlags(chip.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            chip.setSelected(t.equals(time));
            chip.setOnClickListener(v -> {
                time = t;
                paintChips();
            });
            gridChips.addView(chip);
        }

        // Giờ chọn từ TimePickerDialog (không nằm trong các chip)
        if (!time.isEmpty() && !WORK.contains(time)) {
            btnOtherTime.setText(getString(R.string.other_time_set, time));
        } else {
            btnOtherTime.setText(R.string.other_time);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void pickDate() {
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, yy, mm, dd) -> {
                    year = yy;
                    month = mm;   // 0-11
                    day = dd;
                    paintDate();
                    paintChips();
                }, year, month, day);
        // Không cho chọn ngày trong quá khứ ngay từ bộ chọn
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void pickOtherTime() {
        int h, m;
        if (time.length() == 5) {
            h = Integer.parseInt(time.substring(0, 2));
            m = Integer.parseInt(time.substring(3, 5));
        } else {
            Calendar now = Calendar.getInstance();
            h = now.get(Calendar.HOUR_OF_DAY);
            m = now.get(Calendar.MINUTE);
        }
        new TimePickerDialog(this, (view, hh, mm) -> {
            time = String.format(Locale.getDefault(), "%02d:%02d", hh, mm);
            paintChips();
        }, h, m, true).show();
    }

    private void onSaveClicked() {
        String name = etName.getText().toString().trim().replaceAll("\\s+", " ");
        String service = services[svcIndex];
        String date = dateString();

        if (name.isEmpty()) {
            etName.setError(getString(R.string.error_name_empty));
            etName.requestFocus();
            return;
        }
        if (name.length() > 50) {
            etName.setError(getString(R.string.error_name_long));
            etName.requestFocus();
            return;
        }
        if (time.isEmpty()) {
            Toast.makeText(this, R.string.error_time_missing, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!AppointmentValidator.isValidDateTime(date, time)) {
            Toast.makeText(this, R.string.error_invalid_datetime, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!AppointmentValidator.isWithinWorkingHours(time)) {
            Toast.makeText(this, R.string.error_outside_hours, Toast.LENGTH_SHORT).show();
            return;
        }
        if (AppointmentValidator.isInPast(date, time)) {
            Toast.makeText(this, R.string.error_past, Toast.LENGTH_LONG).show();
            return;
        }
        if (AppointmentValidator.hasConflict(db.getAll(), service, date, time,
                editing == null ? 0 : editing.getId())) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.error_conflict_title)
                    .setMessage(getString(R.string.error_conflict, service, date, time))
                    .setPositiveButton(R.string.btn_ok, null)
                    .show();
            return;
        }
        confirmAndSave(name, service, date, time);
    }

    private void confirmAndSave(String name, String service, String date, String t) {
        int msgRes = editing == null ? R.string.confirm_booking_msg : R.string.confirm_update_msg;
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_title)
                .setMessage(getString(msgRes, name, service, date, t))
                .setPositiveButton(R.string.btn_yes, (d, w) -> save(name, service, date, t))
                .setNegativeButton(R.string.btn_no, null)
                .show();
    }

    private void save(String name, String service, String date, String t) {
        if (editing == null) {
            long id = db.insert(new Appointment(name, service, date, t));
            if (id == -1) {
                Toast.makeText(this, R.string.error_save_failed, Toast.LENGTH_LONG).show();
                return;
            }
            Toast.makeText(this, R.string.msg_booked_success, Toast.LENGTH_LONG).show();
        } else {
            editing.setCustomerName(name);
            editing.setService(service);
            editing.setDate(date);
            editing.setTime(t);
            db.update(editing);
            Toast.makeText(this, R.string.msg_updated, Toast.LENGTH_LONG).show();
        }
        finish();
    }
}

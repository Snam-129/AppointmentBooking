package com.example.appointmentbooking;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.appointmentbooking.db.AppointmentDbHelper;
import com.example.appointmentbooking.model.Appointment;
import com.example.appointmentbooking.util.IntentHelper;
import com.example.appointmentbooking.util.StatusUtil;

import java.util.Locale;

/** Màn hình 3: chi tiết lịch hẹn. */
public class DetailActivity extends AppCompatActivity {
    private AppointmentDbHelper db;
    private Appointment current;
    private int appointmentId;

    private TextView tvHeroCode, tvHeroStatus, tvHeroName, tvHeroService, tvHeroDateTime;
    private TextView tvCustomer, tvService, tvDate, tvTime, tvCode, tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);
        db = new AppointmentDbHelper(this);

        // Nhận dữ liệu từ Intent
        Appointment fromIntent = IntentHelper.getAppointment(getIntent());
        if (fromIntent == null) {
            finish();
            return;
        }
        appointmentId = fromIntent.getId();
        current = fromIntent;

        tvHeroCode = findViewById(R.id.tvHeroCode);
        tvHeroStatus = findViewById(R.id.tvHeroStatus);
        tvHeroName = findViewById(R.id.tvHeroName);
        tvHeroService = findViewById(R.id.tvHeroService);
        tvHeroDateTime = findViewById(R.id.tvHeroDateTime);
        tvCustomer = findViewById(R.id.tvTblCustomer);
        tvService = findViewById(R.id.tvTblService);
        tvDate = findViewById(R.id.tvTblDate);
        tvTime = findViewById(R.id.tvTblTime);
        tvCode = findViewById(R.id.tvTblCode);
        tvStatus = findViewById(R.id.tvTblStatus);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent i = new Intent(this, BookingActivity.class);
            i.putExtra(IntentHelper.EXTRA_APPOINTMENT, current);
            startActivity(i);
        });
        findViewById(R.id.btnCancelAppt).setOnClickListener(v -> confirmCancel());
    }

    /** Đọc lại từ DB để thấy thay đổi sau khi chỉnh sửa. */
    @Override
    protected void onResume() {
        super.onResume();
        if (current == null) return;
        Appointment fresh = db.getById(appointmentId);
        if (fresh == null) {
            finish();
            return;
        }
        current = fresh;
        bind();
    }

    private void bind() {
        String code = String.format(Locale.getDefault(), "LH-%04d", current.getId());
        String status = StatusUtil.label(this, current.getStatus());

        tvHeroCode.setText(getString(R.string.hero_code, code));
        tvHeroStatus.setText(status);
        tvHeroName.setText(current.getCustomerName());
        tvHeroService.setText(current.getService());
        tvHeroDateTime.setText(getString(R.string.hero_datetime, current.getDate(), current.getTime()));

        tvCustomer.setText(current.getCustomerName());
        tvService.setText(current.getService());
        tvDate.setText(current.getDate());
        tvTime.setText(current.getTime());
        tvCode.setText(code);
        tvStatus.setText(status);
        tvStatus.setTextColor(StatusUtil.color(this, current.getStatus()));

        // Chỉ lịch "Sắp diễn ra" mới được sửa / hủy
        int vis = Appointment.STATUS_BOOKED.equals(current.getStatus()) ? View.VISIBLE : View.GONE;
        findViewById(R.id.barLine).setVisibility(vis);
        findViewById(R.id.barActions).setVisibility(vis);
    }

    private void confirmCancel() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_title)
                .setMessage(getString(R.string.confirm_cancel_msg, current.getCustomerName()))
                .setPositiveButton(R.string.btn_yes, (d, w) -> {
                    db.updateStatus(current.getId(), Appointment.STATUS_CANCELLED);
                    Toast.makeText(this, R.string.msg_cancelled, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton(R.string.btn_no, null)
                .show();
    }
}

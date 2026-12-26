package com.example.appointmentbooking;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.appointmentbooking.db.AppointmentDbHelper;
import com.example.appointmentbooking.model.Appointment;
import com.example.appointmentbooking.util.AppointmentValidator;
import com.example.appointmentbooking.util.IntentHelper;
import com.example.appointmentbooking.util.StatusUtil;
import com.example.appointmentbooking.util.ThemeHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Màn hình 1: tổng quan, lọc theo trạng thái, danh sách gom theo tuần. */
public class MainActivity extends AppCompatActivity {
    private static final String KEY_FILTER = "filter";
    private static final String KEY_WEEK = "week";

    private static final int F_ALL = 0, F_TODAY = 1, F_UP = 2, F_DONE = 3, F_CANCEL = 4;

    private AppointmentDbHelper db;
    private final List<Appointment> all = new ArrayList<>();
    private int filter = F_ALL;
    private int openWeek = 1;

    private View tileAll, tileToday, tileUp, tileDone, tileCancel;
    private TextView tvAll, tvToday, tvUp, tvDone, tvCancel;
    private LinearLayout weeksContainer;
    private LayoutInflater inflater;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        db = new AppointmentDbHelper(this);
        inflater = LayoutInflater.from(this);

        if (savedInstanceState != null) {
            filter = savedInstanceState.getInt(KEY_FILTER, F_ALL);
            openWeek = savedInstanceState.getInt(KEY_WEEK, 1);
        }

        tileAll = findViewById(R.id.tileAll);
        tileToday = findViewById(R.id.tileToday);
        tileUp = findViewById(R.id.tileUp);
        tileDone = findViewById(R.id.tileDone);
        tileCancel = findViewById(R.id.tileCancel);
        tvAll = findViewById(R.id.tvAll);
        tvToday = findViewById(R.id.tvToday);
        tvUp = findViewById(R.id.tvUp);
        tvDone = findViewById(R.id.tvDone);
        tvCancel = findViewById(R.id.tvCancel);
        weeksContainer = findViewById(R.id.weeksContainer);

        // Bấm ô số liệu: lọc; bấm lại ô đang chọn: bỏ lọc
        tileAll.setOnClickListener(v -> setFilter(F_ALL));
        tileToday.setOnClickListener(v -> setFilter(F_TODAY));
        tileUp.setOnClickListener(v -> setFilter(F_UP));
        tileDone.setOnClickListener(v -> setFilter(F_DONE));
        tileCancel.setOnClickListener(v -> setFilter(F_CANCEL));

        findViewById(R.id.btnNew).setOnClickListener(v -> openBooking());
        findViewById(R.id.btnMore).setOnClickListener(this::showMenu);

        TextView btnTheme = findViewById(R.id.btnTheme);
        boolean night = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        btnTheme.setText(night ? R.string.theme_to_light : R.string.theme_to_dark);
        btnTheme.setOnClickListener(v -> ThemeHelper.toggle(this));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_FILTER, filter);
        outState.putInt(KEY_WEEK, openWeek);
    }

    /** Luôn đọc lại SQLite khi quay về màn hình này. */
    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        all.clear();
        all.addAll(db.getAll());
        render();
    }

    private void setFilter(int f) {
        filter = (filter == f && f != F_ALL) ? F_ALL : f;
        render();
    }

    private boolean matches(Appointment a, int f) {
        switch (f) {
            case F_TODAY: return AppointmentValidator.isToday(a.getDate());
            case F_UP: return AppointmentValidator.isUpcoming(a);
            case F_DONE: return Appointment.STATUS_DONE.equals(a.getStatus());
            case F_CANCEL: return Appointment.STATUS_CANCELLED.equals(a.getStatus());
            default: return true;
        }
    }

    private int count(int f) {
        int n = 0;
        for (Appointment a : all) if (matches(a, f)) n++;
        return n;
    }

    private void render() {
        // Ô thống kê (đồng thời là bộ đếm theo trạng thái)
        tvAll.setText(String.valueOf(count(F_ALL)));
        Calendar now = Calendar.getInstance();
        tvToday.setText(String.format(Locale.getDefault(), "%02d/%02d",
                now.get(Calendar.DAY_OF_MONTH), now.get(Calendar.MONTH) + 1));
        tvUp.setText(String.valueOf(count(F_UP)));
        tvDone.setText(String.valueOf(count(F_DONE)));
        tvCancel.setText(String.valueOf(count(F_CANCEL)));
        tileAll.setSelected(filter == F_ALL);
        tileToday.setSelected(filter == F_TODAY);
        tileUp.setSelected(filter == F_UP);
        tileDone.setSelected(filter == F_DONE);
        tileCancel.setSelected(filter == F_CANCEL);

        // Danh sách tuần
        List<Appointment> shown = new ArrayList<>();
        int maxWeek = 4;
        for (Appointment a : all) {
            if (matches(a, filter)) shown.add(a);
            maxWeek = Math.max(maxWeek, AppointmentValidator.weekIndex(a.getDate()));
        }
        Calendar thisMonday = AppointmentValidator.mondayOf(now);

        weeksContainer.removeAllViews();
        for (int w = 1; w <= maxWeek; w += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int k = 0; k < 2; k++) {
                int wk = w + k;
                if (wk <= maxWeek) {
                    row.addView(buildWeekCard(wk, itemsOfWeek(shown, wk), thisMonday));
                } else {
                    View spacer = new View(this);
                    spacer.setLayoutParams(cardParams());
                    row.addView(spacer);
                }
            }
            weeksContainer.addView(row);
            for (int k = 0; k < 2; k++) {
                if (openWeek == w + k && w + k <= maxWeek) {
                    weeksContainer.addView(buildPanel(itemsOfWeek(shown, w + k)));
                }
            }
        }
    }

    private List<Appointment> itemsOfWeek(List<Appointment> list, int week) {
        List<Appointment> r = new ArrayList<>();
        for (Appointment a : list) {
            if (AppointmentValidator.weekIndex(a.getDate()) == week) r.add(a);
        }
        return r;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(6), 0, dp(6), dp(12));
        return lp;
    }

    private View buildWeekCard(int week, List<Appointment> items, Calendar thisMonday) {
        View card = inflater.inflate(R.layout.item_week, weeksContainer, false);
        card.setLayoutParams(cardParams());

        Calendar start = (Calendar) thisMonday.clone();
        start.add(Calendar.DAY_OF_MONTH, (week - 1) * 7);
        boolean open = openWeek == week;
        int main = ContextCompat.getColor(this, open ? R.color.on_accent : R.color.text);
        int sub = ContextCompat.getColor(this, open ? R.color.on_accent : R.color.hint);

        TextView label = card.findViewById(R.id.tvWeekLabel);
        TextView date = card.findViewById(R.id.tvWeekDate);
        TextView cnt = card.findViewById(R.id.tvWeekCount);
        TextView chev = card.findViewById(R.id.tvChevron);
        label.setText(getString(R.string.week_label, week));
        date.setText(String.format(Locale.getDefault(), "%02d/%02d",
                start.get(Calendar.DAY_OF_MONTH), start.get(Calendar.MONTH) + 1));
        cnt.setText(getString(R.string.week_count, items.size()));
        chev.setText(open ? "⌃" : "⌄");
        label.setTextColor(sub);
        date.setTextColor(main);
        cnt.setTextColor(sub);
        chev.setTextColor(sub);

        LinearLayout dots = card.findViewById(R.id.dots);
        for (int i = 0; i < Math.min(4, items.size()); i++) {
            int color = open ? ContextCompat.getColor(this, R.color.on_accent)
                    : StatusUtil.dot(this, items.get(i).getStatus());
            dots.addView(makeDot(color, 7, i == 0 ? 0 : 4));
        }

        card.setSelected(open);
        card.setOnClickListener(v -> {
            openWeek = open ? 0 : week;
            render();
        });
        return card;
    }

    private View buildPanel(List<Appointment> items) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundResource(R.drawable.bg_panel);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(6), 0, dp(6), dp(12));
        panel.setLayoutParams(lp);

        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.week_empty);
            empty.setTextColor(ContextCompat.getColor(this, R.color.hint));
            empty.setTextSize(14);
            empty.setPadding(dp(16), dp(20), dp(16), dp(20));
            empty.setGravity(android.view.Gravity.CENTER);
            panel.addView(empty);
            return panel;
        }

        for (int i = 0; i < items.size(); i++) {
            Appointment a = items.get(i);
            View row = inflater.inflate(R.layout.item_week_row, panel, false);
            ((TextView) row.findViewById(R.id.tvRowTime)).setText(a.getTime());
            ((TextView) row.findViewById(R.id.tvRowName)).setText(a.getCustomerName());
            ((TextView) row.findViewById(R.id.tvRowSub)).setText(getString(R.string.row_sub,
                    a.getDate().substring(0, 5), a.getService()));

            View dot = row.findViewById(R.id.rowDot);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(StatusUtil.dot(this, a.getStatus()));
            dot.setBackground(g);

            TextView st = row.findViewById(R.id.tvRowStatus);
            st.setText(StatusUtil.label(this, a.getStatus()));
            st.setTextColor(StatusUtil.color(this, a.getStatus()));
            st.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    StatusUtil.tint(this, a.getStatus())));

            row.findViewById(R.id.rowDivider)
                    .setVisibility(i == items.size() - 1 ? View.GONE : View.VISIBLE);

            // Chạm: mở chi tiết, truyền cả đối tượng qua Intent
            row.setOnClickListener(v -> {
                Intent it = new Intent(this, DetailActivity.class);
                it.putExtra(IntentHelper.EXTRA_APPOINTMENT, a);
                startActivity(it);
            });
            // Nhấn giữ: hủy nhanh (tương tác bổ sung)
            row.setOnLongClickListener(v -> {
                if (Appointment.STATUS_CANCELLED.equals(a.getStatus())) {
                    confirmDelete(a);
                } else {
                    confirmCancel(a);
                }
                return true;
            });
            panel.addView(row);
        }
        return panel;
    }

    private View makeDot(int color, int sizeDp, int marginStartDp) {
        View v = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        v.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        lp.setMarginStart(dp(marginStartDp));
        v.setLayoutParams(lp);
        return v;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void openBooking() {
        startActivity(new Intent(this, BookingActivity.class));
    }

    private void confirmCancel(Appointment a) {
        if (!Appointment.STATUS_BOOKED.equals(a.getStatus())) {
            Toast.makeText(this, R.string.msg_only_booked_cancel, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_title)
                .setMessage(getString(R.string.confirm_cancel_msg, a.getCustomerName()))
                .setPositiveButton(R.string.btn_yes, (d, w) -> {
                    db.updateStatus(a.getId(), Appointment.STATUS_CANCELLED);
                    Toast.makeText(this, R.string.msg_cancelled, Toast.LENGTH_SHORT).show();
                    loadData();
                })
                .setNegativeButton(R.string.btn_no, null)
                .show();
    }

    private void confirmDelete(Appointment a) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete)
                .setMessage(getString(R.string.confirm_delete_msg, a.getCustomerName()))
                .setPositiveButton(R.string.btn_yes, (dialog, which) -> {
                    db.delete(a.getId());

                    Toast.makeText(
                            this,
                            R.string.msg_detele,
                            Toast.LENGTH_SHORT
                    ).show();
                    loadData();


                })
                .setNegativeButton(R.string.btn_no, null)
                .show();
    }

    /** Menu ⋮ (menu/main_menu.xml) hiển thị bằng PopupMenu. */
    private void showMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenuInflater().inflate(R.menu.main_menu, pm.getMenu());
        pm.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_add) {
                openBooking();
            } else if (id == R.id.action_sample) {
                addSamples();
            } else if (id == R.id.action_clear) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.confirm_title)
                        .setMessage(R.string.confirm_clear_msg)
                        .setPositiveButton(R.string.btn_yes, (d, w) -> {
                            db.deleteAll();
                            Toast.makeText(this, R.string.msg_cleared, Toast.LENGTH_SHORT).show();
                            loadData();
                        })
                        .setNegativeButton(R.string.btn_no, null)
                        .show();
            }
            return true;
        });
        pm.show();
    }

    /** Dữ liệu mẫu để demo nhanh (ngày tính theo hôm nay). */
    private void addSamples() {
        String[] services = getResources().getStringArray(R.array.services);
        String[] names = {"Nguyễn Thị Lan", "Trần Văn Minh", "Lê Hoàng Nam",
                "Phạm Thu Hà", "Đỗ Quang Huy", "Vũ Mai Anh"};
        int[] svc = {0, 1, 2, 3, 0, 1};
        int[] offset = {1, 2, -1, 4, 8, 15};
        String[] times = {"09:00", "14:30", "11:00", "10:00", "15:00", "13:30"};
        String[] st = {Appointment.STATUS_BOOKED, Appointment.STATUS_BOOKED,
                Appointment.STATUS_DONE, Appointment.STATUS_CANCELLED,
                Appointment.STATUS_BOOKED, Appointment.STATUS_BOOKED};
        for (int i = 0; i < names.length; i++) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_MONTH, offset[i]);
            db.insert(new Appointment(0, names[i], services[svc[i]],
                    AppointmentValidator.formatDate(c), times[i], st[i]));
        }
        Toast.makeText(this, R.string.msg_sample_added, Toast.LENGTH_SHORT).show();
        loadData();
    }
}

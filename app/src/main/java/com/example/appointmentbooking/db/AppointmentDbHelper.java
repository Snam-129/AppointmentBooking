package com.example.appointmentbooking.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.appointmentbooking.model.Appointment;
import com.example.appointmentbooking.util.AppointmentValidator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AppointmentDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "appointments.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE = "appointments";
    private static final String COL_ID = "id";
    private static final String COL_CUSTOMER = "customer_name";
    private static final String COL_SERVICE = "service";
    private static final String COL_DATE = "date";
    private static final String COL_TIME = "time";
    private static final String COL_STATUS = "status";

    public AppointmentDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CUSTOMER + " TEXT NOT NULL, "
                + COL_SERVICE + " TEXT NOT NULL, "
                + COL_DATE + " TEXT NOT NULL, "
                + COL_TIME + " TEXT NOT NULL, "
                + COL_STATUS + " TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    private ContentValues toValues(Appointment a) {
        ContentValues v = new ContentValues();
        v.put(COL_CUSTOMER, a.getCustomerName());
        v.put(COL_SERVICE, a.getService());
        v.put(COL_DATE, a.getDate());
        v.put(COL_TIME, a.getTime());
        v.put(COL_STATUS, a.getStatus());
        return v;
    }

    private Appointment fromCursor(Cursor c) {
        return new Appointment(
                c.getInt(c.getColumnIndexOrThrow(COL_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_CUSTOMER)),
                c.getString(c.getColumnIndexOrThrow(COL_SERVICE)),
                c.getString(c.getColumnIndexOrThrow(COL_DATE)),
                c.getString(c.getColumnIndexOrThrow(COL_TIME)),
                c.getString(c.getColumnIndexOrThrow(COL_STATUS)));
    }

    /** Thêm lịch mới, trả về id (-1 nếu lỗi). */
    public long insert(Appointment a) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insert(TABLE, null, toValues(a));
    }

    public int update(Appointment a) {
        SQLiteDatabase db = getWritableDatabase();
        return db.update(TABLE, toValues(a), COL_ID + " = ?",
                new String[]{String.valueOf(a.getId())});
    }

    public int updateStatus(int id, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COL_STATUS, status);
        return db.update(TABLE, v, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public int delete(int id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public int deleteAll() {
        return getWritableDatabase().delete(TABLE, null, null);
    }

    public Appointment getById(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query(TABLE, null, COL_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null);
        try {
            return c.moveToFirst() ? fromCursor(c) : null;
        } finally {
            c.close();
        }
    }

    /** Toàn bộ lịch, sắp xếp theo thời điểm hẹn tăng dần. */
    public List<Appointment> getAll() {
        List<Appointment> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query(TABLE, null, null, null, null, null, null);
        try {
            while (c.moveToNext()) list.add(fromCursor(c));
        } finally {
            c.close();
        }
        // Ngày lưu dạng dd/MM/yyyy nên không ORDER BY trực tiếp được -> sắp xếp bằng Java
        Collections.sort(list, (x, y) -> Long.compare(
                AppointmentValidator.toMillis(x.getDate(), x.getTime()),
                AppointmentValidator.toMillis(y.getDate(), y.getTime())));
        return list;
    }
}

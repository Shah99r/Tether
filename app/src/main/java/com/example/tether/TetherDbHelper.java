package com.example.tether;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class TetherDbHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "tether_security.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_LOGS = "security_logs";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_EVENT_TYPE = "event_type";
    public static final String COLUMN_SEVERITY = "severity";
    public static final String COLUMN_DETAILS = "details";
    public static final String COLUMN_LOCATION_LINK = "location_link";
    public static final String COLUMN_PHOTO_PATH = "photo_path";
    public static final String COLUMN_TIMESTAMP = "timestamp";

    public TetherDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_TABLE = "CREATE TABLE " + TABLE_LOGS + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_EVENT_TYPE + " TEXT NOT NULL, "
                + COLUMN_SEVERITY + " TEXT NOT NULL, "
                + COLUMN_DETAILS + " TEXT, "
                + COLUMN_LOCATION_LINK + " TEXT, "
                + COLUMN_PHOTO_PATH + " TEXT, "
                + COLUMN_TIMESTAMP + " INTEGER NOT NULL)";
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_LOGS);
        onCreate(db);
    }

    public void insertLog(String eventType, String severity, String details, String locationLink, String photoPath) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_EVENT_TYPE, eventType);
        values.put(COLUMN_SEVERITY, severity != null ? severity : "INFO");
        values.put(COLUMN_DETAILS, details);
        values.put(COLUMN_LOCATION_LINK, locationLink);
        values.put(COLUMN_PHOTO_PATH, photoPath);
        values.put(COLUMN_TIMESTAMP, System.currentTimeMillis());
        try {
            db.insert(TABLE_LOGS, null, values);
        } catch (Throwable ignored) {
        } finally {
            db.close();
        }
    }

    public List<SecurityLog> getAllLogs() {
        List<SecurityLog> logs = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.query(TABLE_LOGS, null, null, null, null, null, COLUMN_ID + " DESC");
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
                    String eventType = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EVENT_TYPE));
                    String severity = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SEVERITY));
                    String details = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DETAILS));
                    String locationLink = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LOCATION_LINK));
                    String photoPath = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PHOTO_PATH));
                    long timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP));
                    logs.add(new SecurityLog(id, eventType, severity, details, locationLink, photoPath, timestamp));
                } while (cursor.moveToNext());
            }
        } catch (Throwable ignored) {
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return logs;
    }

    public void clearAllLogs() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.delete(TABLE_LOGS, null, null);
        } catch (Throwable ignored) {
        } finally {
            db.close();
        }
    }
}

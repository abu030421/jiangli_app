package com.example.jiangli_app.db;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 数据库辅助类（线程安全单例）
 * 管理用户表（users）和申请表（requests）的创建与升级
 * 首次创建时预置管理员账号 admin/admin123
 */
public class UserDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "user_system.db";
    private static final int DATABASE_VERSION = 3;

    private static volatile UserDatabaseHelper instance;
    private static final Object LOCK = new Object();
    private static Context appContext;

    /** 后台写操作线程池（单线程，保证写入顺序） */
    private static final ExecutorService writeExecutor = Executors.newSingleThreadExecutor();

    // ==================== 用户表 ====================
    public static final String TABLE_USERS = "users";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_USERNAME = "username";
    public static final String COLUMN_PASSWORD = "password";
    public static final String COLUMN_GENDER = "gender";
    public static final String COLUMN_ROLE = "role";
    public static final String COLUMN_IS_PROTECTED = "is_protected";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_UPDATED_AT = "updated_at";

    private static final String SQL_CREATE_USERS =
            "CREATE TABLE " + TABLE_USERS + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_USERNAME + " TEXT UNIQUE NOT NULL, " +
                    COLUMN_PASSWORD + " TEXT NOT NULL, " +
                    COLUMN_GENDER + " TEXT, " +
                    COLUMN_ROLE + " TEXT NOT NULL DEFAULT 'student', " +
                    COLUMN_IS_PROTECTED + " INTEGER NOT NULL DEFAULT 0, " +
                    COLUMN_CREATED_AT + " TEXT DEFAULT CURRENT_TIMESTAMP, " +
                    COLUMN_UPDATED_AT + " TEXT DEFAULT CURRENT_TIMESTAMP" +
                    ");";

    // ==================== 申请表 ====================
    public static final String TABLE_REQUESTS = "requests";
    public static final String REQ_COL_ID = "_id";
    public static final String REQ_COL_REQUESTER_ID = "requester_id";
    public static final String REQ_COL_REQUESTER_NAME = "requester_name";
    public static final String REQ_COL_TARGET_USER_ID = "target_user_id";
    public static final String REQ_COL_TARGET_USER_NAME = "target_user_name";
    public static final String REQ_COL_TYPE = "request_type";
    public static final String REQ_COL_NEW_USERNAME = "new_username";
    public static final String REQ_COL_NEW_PASSWORD = "new_password";
    public static final String REQ_COL_NEW_GENDER = "new_gender";
    public static final String REQ_COL_STATUS = "status";
    public static final String REQ_COL_ADMIN_COMMENT = "admin_comment";
    public static final String REQ_COL_CREATED_AT = "created_at";

    private static final String SQL_CREATE_REQUESTS =
            "CREATE TABLE " + TABLE_REQUESTS + " (" +
                    REQ_COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    REQ_COL_REQUESTER_ID + " INTEGER NOT NULL, " +
                    REQ_COL_REQUESTER_NAME + " TEXT NOT NULL, " +
                    REQ_COL_TARGET_USER_ID + " INTEGER, " +
                    REQ_COL_TARGET_USER_NAME + " TEXT, " +
                    REQ_COL_TYPE + " TEXT NOT NULL, " +
                    REQ_COL_NEW_USERNAME + " TEXT, " +
                    REQ_COL_NEW_PASSWORD + " TEXT, " +
                    REQ_COL_NEW_GENDER + " TEXT, " +
                    REQ_COL_STATUS + " TEXT NOT NULL DEFAULT 'pending', " +
                    REQ_COL_ADMIN_COMMENT + " TEXT, " +
                    REQ_COL_CREATED_AT + " TEXT DEFAULT CURRENT_TIMESTAMP" +
                    ");";

    // 预置管理员种子
    private static final String SQL_SEED_ADMIN =
            "INSERT OR IGNORE INTO " + TABLE_USERS +
                    " (" + COLUMN_USERNAME + ", " + COLUMN_PASSWORD + ", "
                    + COLUMN_GENDER + ", " + COLUMN_ROLE + ", " + COLUMN_IS_PROTECTED + ") " +
                    "VALUES ('admin', 'admin123', '男', 'admin', 1);";

    private UserDatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    /** 获取线程安全单例 */
    public static UserDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (LOCK) {
                if (instance == null) {
                    appContext = context.getApplicationContext();
                    instance = new UserDatabaseHelper(appContext);
                }
            }
        }
        return instance;
    }

    /** 获取后台写线程池 */
    public static ExecutorService getWriteExecutor() {
        return writeExecutor;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_USERS);
        db.execSQL(SQL_CREATE_REQUESTS);
        db.execSQL(SQL_SEED_ADMIN);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL(SQL_CREATE_REQUESTS);
            Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_USERS
                    + " WHERE " + COLUMN_USERNAME + "='admin'", null);
            boolean hasAdmin = false;
            if (c.moveToFirst()) hasAdmin = c.getInt(0) > 0;
            c.close();
            if (!hasAdmin) db.execSQL(SQL_SEED_ADMIN);
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN "
                    + COLUMN_IS_PROTECTED + " INTEGER NOT NULL DEFAULT 0");
            db.execSQL("UPDATE " + TABLE_USERS + " SET " + COLUMN_IS_PROTECTED
                    + " = 1 WHERE " + COLUMN_USERNAME + " = 'admin'");
        }
    }
}

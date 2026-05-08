package com.example.jiangli_app.dao;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.example.jiangli_app.db.UserDatabaseHelper;

/**
 * DAO 基类 — 提供统一的数据库访问和后台写操作支持
 */
public abstract class BaseDao {

    protected final UserDatabaseHelper dbHelper;

    public BaseDao(Context context) {
        this.dbHelper = UserDatabaseHelper.getInstance(context);
    }

    protected SQLiteDatabase getReadableDb() {
        return dbHelper.getReadableDatabase();
    }

    protected SQLiteDatabase getWritableDb() {
        return dbHelper.getWritableDatabase();
    }

    /** 在后台线程执行写操作 */
    protected void executeWrite(Runnable task) {
        UserDatabaseHelper.getWriteExecutor().execute(task);
    }
}

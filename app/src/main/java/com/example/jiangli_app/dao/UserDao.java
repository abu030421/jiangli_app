package com.example.jiangli_app.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.jiangli_app.db.UserDatabaseHelper;
import com.example.jiangli_app.model.User;
import com.example.jiangli_app.storage.PasswordUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 用户数据访问对象 —— 含权限感知的 CRUD
 */
public class UserDao extends BaseDao {

    public UserDao(Context context) {
        super(context);
    }

    // ==================== 认证 ====================

    /** 登录验证：成功返回 User，失败返回 null。支持明文和哈希密码 */
    public User authenticate(String username, String password) {
        User user = queryByUsername(username);
        if (user == null) return null;

        String stored = user.getPassword();
        if (PasswordUtil.isHashed(stored)) {
            // 哈希密码：提取盐值验证
            String salt = PasswordUtil.extractSalt(stored);
            String expectedHash = PasswordUtil.extractHash(stored);
            if (salt != null && PasswordUtil.verify(password, salt, expectedHash)) {
                return user;
            }
        } else {
            // 旧版明文密码：直接比对，成功后自动迁移为哈希
            if (password.equals(stored)) {
                String salt = PasswordUtil.generateSalt();
                String hash = PasswordUtil.hash(password, salt);
                String newStored = PasswordUtil.combine(salt, hash);
                user.setPassword(newStored);
                updatePasswordOnly(user.getId(), newStored);
                migrateAllPlaintextPasswords();
                return user;
            }
        }
        return null;
    }

    /** 仅更新密码字段（不改变其他字段） */
    private void updatePasswordOnly(long userId, String newPassword) {
        SQLiteDatabase db = getWritableDb();
        ContentValues values = new ContentValues();
        values.put(UserDatabaseHelper.COLUMN_PASSWORD, newPassword);
        values.put(UserDatabaseHelper.COLUMN_UPDATED_AT,
                new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
        db.update(UserDatabaseHelper.TABLE_USERS, values,
                UserDatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(userId)});
        db.close();
    }

    /** 批量迁移所有明文密码为哈希 */
    public void migrateAllPlaintextPasswords() {
        new Thread(() -> {
            SQLiteDatabase db = getWritableDb();
            Cursor cursor = db.query(UserDatabaseHelper.TABLE_USERS, null, null, null, null, null, null);
            while (cursor.moveToNext()) {
                String storedPwd = cursor.getString(
                        cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_PASSWORD));
                if (!PasswordUtil.isHashed(storedPwd)) {
                    long id = cursor.getLong(
                            cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_ID));
                    String salt = PasswordUtil.generateSalt();
                    String hash = PasswordUtil.hash(storedPwd, salt);
                    ContentValues values = new ContentValues();
                    values.put(UserDatabaseHelper.COLUMN_PASSWORD,
                            PasswordUtil.combine(salt, hash));
                    db.update(UserDatabaseHelper.TABLE_USERS, values,
                            UserDatabaseHelper.COLUMN_ID + " = ?",
                            new String[]{String.valueOf(id)});
                }
            }
            cursor.close();
            db.close();
        }).start();
    }

    /** 检查用户名是否已被注册 */
    public boolean isUsernameTaken(String username) {
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_USERS,
                new String[]{UserDatabaseHelper.COLUMN_ID},
                UserDatabaseHelper.COLUMN_USERNAME + " = ?",
                new String[]{username},
                null, null, null
        );
        boolean taken = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return taken;
    }

    // ==================== 插入 ====================

    /** 注册新用户（角色由调用者指定，注册页不允许选 admin）。密码自动哈希 */
    public long insert(User user) {
        String rawPwd = user.getPassword();
        if (!PasswordUtil.isHashed(rawPwd)) {
            String salt = PasswordUtil.generateSalt();
            String hash = PasswordUtil.hash(rawPwd, salt);
            user.setPassword(PasswordUtil.combine(salt, hash));
        }
        SQLiteDatabase db = getWritableDb();
        ContentValues values = new ContentValues();
        values.put(UserDatabaseHelper.COLUMN_USERNAME, user.getUsername());
        values.put(UserDatabaseHelper.COLUMN_PASSWORD, user.getPassword());
        values.put(UserDatabaseHelper.COLUMN_GENDER, user.getGender());
        values.put(UserDatabaseHelper.COLUMN_ROLE, user.getRole());
        values.put(UserDatabaseHelper.COLUMN_IS_PROTECTED, user.isProtected() ? 1 : 0);
        values.put(UserDatabaseHelper.COLUMN_CREATED_AT, user.getCreatedAt());
        values.put(UserDatabaseHelper.COLUMN_UPDATED_AT, user.getUpdatedAt());
        long id = db.insert(UserDatabaseHelper.TABLE_USERS, null, values);
        db.close();
        return id;
    }

    // ==================== 查询 ====================

    public List<User> queryAll() {
        List<User> users = new ArrayList<>();
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_USERS,
                null, null, null, null, null,
                UserDatabaseHelper.COLUMN_ROLE + " ASC, " + UserDatabaseHelper.COLUMN_ID + " DESC"
        );
        while (cursor.moveToNext()) {
            users.add(cursorToUser(cursor));
        }
        cursor.close();
        db.close();
        return users;
    }

    public User queryById(long id) {
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_USERS,
                null,
                UserDatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null
        );
        User user = null;
        if (cursor.moveToFirst()) user = cursorToUser(cursor);
        cursor.close();
        db.close();
        return user;
    }

    public User queryByUsername(String username) {
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_USERS,
                null,
                UserDatabaseHelper.COLUMN_USERNAME + " = ?",
                new String[]{username},
                null, null, null
        );
        User user = null;
        if (cursor.moveToFirst()) user = cursorToUser(cursor);
        cursor.close();
        db.close();
        return user;
    }

    // ==================== 更新 ====================

    /** 管理员直接更新任意用户（受保护账号的角色不可更改） */
    public int updateByAdmin(User target) {
        if (isUserProtected(target.getId())) {
            // 受保护账号不允许修改角色
            User original = queryById(target.getId());
            if (original != null && !original.getRole().equals(target.getRole())) {
                return -2; // 受保护账号角色不可更改
            }
        }
        // 如果将管理员降级为非管理员，检查是否为末位管理员
        User original = queryById(target.getId());
        if (original != null && original.isAdmin() && !"admin".equals(target.getRole())) {
            if (getAdminCount() <= 1) return -3; // 末位管理员不可降级
        }
        // 密码哈希处理
        String rawPwd = target.getPassword();
        if (!PasswordUtil.isHashed(rawPwd)) {
            String salt = PasswordUtil.generateSalt();
            String hash = PasswordUtil.hash(rawPwd, salt);
            target.setPassword(PasswordUtil.combine(salt, hash));
        }
        SQLiteDatabase db = getWritableDb();
        ContentValues values = new ContentValues();
        values.put(UserDatabaseHelper.COLUMN_USERNAME, target.getUsername());
        values.put(UserDatabaseHelper.COLUMN_PASSWORD, target.getPassword());
        values.put(UserDatabaseHelper.COLUMN_GENDER, target.getGender());
        values.put(UserDatabaseHelper.COLUMN_ROLE, target.getRole());
        values.put(UserDatabaseHelper.COLUMN_UPDATED_AT,
                new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
        int rows = db.update(
                UserDatabaseHelper.TABLE_USERS,
                values,
                UserDatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(target.getId())}
        );
        db.close();
        return rows;
    }

    // ==================== 删除 ====================

    /** 管理员直接删除（受保护账号和末位管理员不可删除） */
    public int deleteByAdmin(long targetId) {
        if (isUserProtected(targetId)) return -2; // 受保护账号不可删除
        if (getAdminCount() <= 1) {
            // 检查被删除的账号是否为最后一个管理员
            User target = queryById(targetId);
            if (target != null && target.isAdmin()) return -3; // 末位管理员不可删除
        }
        SQLiteDatabase db = getWritableDb();
        int rows = db.delete(
                UserDatabaseHelper.TABLE_USERS,
                UserDatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(targetId)}
        );
        db.close();
        return rows;
    }

    // ==================== 辅助 ====================

    public int getCount() {
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + UserDatabaseHelper.TABLE_USERS, null
        );
        int count = 0;
        if (cursor.moveToFirst()) count = cursor.getInt(0);
        cursor.close();
        db.close();
        return count;
    }

    /** 获取当前管理员数量 */
    public int getAdminCount() {
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + UserDatabaseHelper.TABLE_USERS
                        + " WHERE " + UserDatabaseHelper.COLUMN_ROLE + " = 'admin'", null);
        int count = 0;
        if (cursor.moveToFirst()) count = cursor.getInt(0);
        cursor.close();
        db.close();
        return count;
    }

    /** 检查指定用户是否为受保护账号 */
    public boolean isUserProtected(long userId) {
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_USERS,
                new String[]{UserDatabaseHelper.COLUMN_IS_PROTECTED},
                UserDatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null, null);
        boolean result = false;
        if (cursor.moveToFirst()) {
            result = cursor.getInt(0) == 1;
        }
        cursor.close();
        db.close();
        return result;
    }

    /** 重置用户密码（仅受保护管理员可操作）。密码自动哈希 */
    public int resetPassword(long userId, String newPassword) {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hash(newPassword, salt);
        String hashedPwd = PasswordUtil.combine(salt, hash);
        SQLiteDatabase db = getWritableDb();
        ContentValues values = new ContentValues();
        values.put(UserDatabaseHelper.COLUMN_PASSWORD, hashedPwd);
        values.put(UserDatabaseHelper.COLUMN_UPDATED_AT,
                new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
        int rows = db.update(
                UserDatabaseHelper.TABLE_USERS,
                values,
                UserDatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(userId)}
        );
        db.close();
        return rows;
    }

    private User cursorToUser(Cursor cursor) {
        User user = new User();
        user.setId(cursor.getLong(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_ID)));
        user.setUsername(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_USERNAME)));
        user.setPassword(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_PASSWORD)));
        user.setGender(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_GENDER)));
        user.setRole(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_ROLE)));
        int colProt = cursor.getColumnIndex(UserDatabaseHelper.COLUMN_IS_PROTECTED);
        if (colProt >= 0) user.setProtected(cursor.getInt(colProt) == 1);
        user.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_CREATED_AT)));
        int colUpd = cursor.getColumnIndex(UserDatabaseHelper.COLUMN_UPDATED_AT);
        if (colUpd >= 0) user.setUpdatedAt(cursor.getString(colUpd));
        return user;
    }
}

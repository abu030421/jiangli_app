package com.example.jiangli_app.storage;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 实验3(3)：基于 SharedPreferences 的登录会话管理
 * 记住当前登录用户、实现自动登录、记录登录次数
 */
public class SessionManager {

    private static final String PREFS_NAME = "app_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ROLE = "role";
    private static final String KEY_LOGIN_COUNT = "login_count";
    private static final String KEY_REMEMBER = "remember_login";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** 登录成功后保存会话 */
    public void saveSession(long userId, String username, String role) {
        int count = prefs.getInt(KEY_LOGIN_COUNT, 0);
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USERNAME, username)
                .putString(KEY_ROLE, role)
                .putBoolean(KEY_REMEMBER, true)
                .putInt(KEY_LOGIN_COUNT, count + 1)
                .apply();
    }

    /** 是否已登录 */
    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_REMEMBER, false) && prefs.getLong(KEY_USER_ID, -1) != -1;
    }

    public long getUserId()   { return prefs.getLong(KEY_USER_ID, -1); }
    public String getUsername() { return prefs.getString(KEY_USERNAME, ""); }
    public String getRole()     { return prefs.getString(KEY_ROLE, "student"); }
    public boolean isAdmin()    { return "admin".equals(getRole()); }
    public int getLoginCount()  { return prefs.getInt(KEY_LOGIN_COUNT, 0); }

    /** 退出登录 */
    public void logout() {
        prefs.edit()
                .remove(KEY_USER_ID)
                .remove(KEY_USERNAME)
                .remove(KEY_ROLE)
                .putBoolean(KEY_REMEMBER, false)
                .apply();
    }

    /** 获取会话摘要（用于展示） */
    public String getSessionInfo() {
        if (!isLoggedIn()) return "（未登录）";
        return "【SharedPreferences 会话信息】\n"
                + "用户ID：" + getUserId() + "\n"
                + "用户名：" + getUsername() + "\n"
                + "角  色：" + getRole() + "\n"
                + "累计登录次数：" + getLoginCount();
    }
}

package com.example.jiangli_app.model;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 用户实体类
 */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private long id;
    private String username;
    private String password;
    private String gender;
    private String role;       // "admin" | "teacher" | "student"
    private boolean isProtected; // 受保护账号，不可删除/不可改角色
    private String createdAt;
    private String updatedAt;

    public User() {
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date());
        this.createdAt = now;
        this.updatedAt = now;
    }

    public User(String username, String password, String gender, String role) {
        this();
        this.username = username;
        this.password = password;
        this.gender = gender;
        this.role = role;
    }

    // 是否管理员
    public boolean isAdmin() { return "admin".equals(role); }

    // 简易权限：是否可管理所有用户
    public boolean canManageAll() { return isAdmin(); }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isProtected() { return isProtected; }
    public void setProtected(boolean isProtected) { this.isProtected = isProtected; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    /** 不含密码的显示（对外展示用） */
    public String toDisplayString() {
        return "用户名：" + username + "\n"
                + "角  色：" + getRoleDisplay() + "\n"
                + "性  别：" + gender + "\n"
                + "注册时间：" + createdAt;
    }

    public String getRoleDisplay() {
        switch (role) {
            case "admin":   return "管理员";
            case "teacher":  return "教师";
            case "student":  return "学生";
            default:         return role;
        }
    }

    @Override
    public String toString() {
        return toDisplayString();
    }
}

package com.example.jiangli_app.model;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 申请单实体类
 * 普通用户发起的修改/删除申请
 */
public class Request {
    public static final String TYPE_EDIT = "edit";
    public static final String TYPE_DELETE = "delete";

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_REJECTED = "rejected";

    private long id;
    private long requesterId;
    private String requesterName;
    private long targetUserId;
    private String targetUserName;
    private String requestType;   // "edit" | "delete"
    private String newUsername;    // 编辑时的新用户名
    private String newPassword;    // 编辑时的新密码
    private String newGender;      // 编辑时的新性别
    private String status;         // pending | approved | rejected
    private String adminComment;
    private String createdAt;

    public Request() {
        this.createdAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date());
        this.status = STATUS_PENDING;
    }

    // --- Getters and Setters ---

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getRequesterId() { return requesterId; }
    public void setRequesterId(long requesterId) { this.requesterId = requesterId; }

    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String requesterName) { this.requesterName = requesterName; }

    public long getTargetUserId() { return targetUserId; }
    public void setTargetUserId(long targetUserId) { this.targetUserId = targetUserId; }

    public String getTargetUserName() { return targetUserName; }
    public void setTargetUserName(String targetUserName) { this.targetUserName = targetUserName; }

    public String getRequestType() { return requestType; }
    public void setRequestType(String requestType) { this.requestType = requestType; }

    public String getNewUsername() { return newUsername; }
    public void setNewUsername(String newUsername) { this.newUsername = newUsername; }

    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }

    public String getNewGender() { return newGender; }
    public void setNewGender(String newGender) { this.newGender = newGender; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAdminComment() { return adminComment; }
    public void setAdminComment(String adminComment) { this.adminComment = adminComment; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getStatusDisplay() {
        switch (status) {
            case STATUS_PENDING:  return "待审批";
            case STATUS_APPROVED: return "已批准";
            case STATUS_REJECTED: return "已拒绝";
            default:              return status;
        }
    }

    public String getTypeDisplay() {
        return TYPE_EDIT.equals(requestType) ? "修改信息" : "删除账号";
    }
}

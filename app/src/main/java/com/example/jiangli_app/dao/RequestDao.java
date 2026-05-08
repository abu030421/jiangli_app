package com.example.jiangli_app.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.jiangli_app.db.UserDatabaseHelper;
import com.example.jiangli_app.model.Request;

import java.util.ArrayList;
import java.util.List;

/**
 * 申请表数据访问对象
 */
public class RequestDao extends BaseDao {

    public RequestDao(Context context) {
        super(context);
    }

    /** 创建申请单 */
    public long insert(Request req) {
        SQLiteDatabase db = getWritableDb();
        ContentValues values = new ContentValues();
        values.put(UserDatabaseHelper.REQ_COL_REQUESTER_ID, req.getRequesterId());
        values.put(UserDatabaseHelper.REQ_COL_REQUESTER_NAME, req.getRequesterName());
        values.put(UserDatabaseHelper.REQ_COL_TARGET_USER_ID, req.getTargetUserId());
        values.put(UserDatabaseHelper.REQ_COL_TARGET_USER_NAME, req.getTargetUserName());
        values.put(UserDatabaseHelper.REQ_COL_TYPE, req.getRequestType());
        values.put(UserDatabaseHelper.REQ_COL_NEW_USERNAME, req.getNewUsername());
        values.put(UserDatabaseHelper.REQ_COL_NEW_PASSWORD, req.getNewPassword());
        values.put(UserDatabaseHelper.REQ_COL_NEW_GENDER, req.getNewGender());
        values.put(UserDatabaseHelper.REQ_COL_STATUS, req.getStatus());
        values.put(UserDatabaseHelper.REQ_COL_CREATED_AT, req.getCreatedAt());
        long id = db.insert(UserDatabaseHelper.TABLE_REQUESTS, null, values);
        db.close();
        return id;
    }

    /** 查询所有待审批的申请 */
    public List<Request> queryPending() {
        return queryByStatus(Request.STATUS_PENDING);
    }

    /** 查询某人发起的申请 */
    public List<Request> queryByRequester(long requesterId) {
        List<Request> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_REQUESTS,
                null,
                UserDatabaseHelper.REQ_COL_REQUESTER_ID + " = ?",
                new String[]{String.valueOf(requesterId)},
                null, null,
                UserDatabaseHelper.REQ_COL_ID + " DESC"
        );
        while (cursor.moveToNext()) list.add(cursorToRequest(cursor));
        cursor.close();
        db.close();
        return list;
    }

    /** 更新申请状态（审批） */
    public int updateStatus(long requestId, String newStatus, String comment) {
        SQLiteDatabase db = getWritableDb();
        ContentValues values = new ContentValues();
        values.put(UserDatabaseHelper.REQ_COL_STATUS, newStatus);
        values.put(UserDatabaseHelper.REQ_COL_ADMIN_COMMENT, comment);
        int rows = db.update(
                UserDatabaseHelper.TABLE_REQUESTS,
                values,
                UserDatabaseHelper.REQ_COL_ID + " = ?",
                new String[]{String.valueOf(requestId)}
        );
        db.close();
        return rows;
    }

    /** 检查是否已有相同类型的待审批申请 */
    public boolean hasPendingRequest(long requesterId, String type) {
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_REQUESTS,
                new String[]{UserDatabaseHelper.REQ_COL_ID},
                UserDatabaseHelper.REQ_COL_REQUESTER_ID + " = ? AND "
                        + UserDatabaseHelper.REQ_COL_TYPE + " = ? AND "
                        + UserDatabaseHelper.REQ_COL_STATUS + " = ?",
                new String[]{String.valueOf(requesterId), type, Request.STATUS_PENDING},
                null, null, null
        );
        boolean has = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return has;
    }

    public Request queryById(long id) {
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_REQUESTS, null,
                UserDatabaseHelper.REQ_COL_ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null
        );
        Request req = null;
        if (cursor.moveToFirst()) req = cursorToRequest(cursor);
        cursor.close();
        db.close();
        return req;
    }

    // --- private ---

    private List<Request> queryByStatus(String status) {
        List<Request> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDb();
        Cursor cursor = db.query(
                UserDatabaseHelper.TABLE_REQUESTS,
                null,
                UserDatabaseHelper.REQ_COL_STATUS + " = ?",
                new String[]{status},
                null, null,
                UserDatabaseHelper.REQ_COL_ID + " DESC"
        );
        while (cursor.moveToNext()) list.add(cursorToRequest(cursor));
        cursor.close();
        db.close();
        return list;
    }

    private Request cursorToRequest(Cursor cursor) {
        Request r = new Request();
        r.setId(cursor.getLong(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_ID)));
        r.setRequesterId(cursor.getLong(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_REQUESTER_ID)));
        r.setRequesterName(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_REQUESTER_NAME)));
        int colTid = cursor.getColumnIndex(UserDatabaseHelper.REQ_COL_TARGET_USER_ID);
        r.setTargetUserId(colTid >= 0 ? cursor.getLong(colTid) : 0);
        int colTnm = cursor.getColumnIndex(UserDatabaseHelper.REQ_COL_TARGET_USER_NAME);
        r.setTargetUserName(colTnm >= 0 ? cursor.getString(colTnm) : "");
        r.setRequestType(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_TYPE)));
        r.setNewUsername(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_NEW_USERNAME)));
        r.setNewPassword(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_NEW_PASSWORD)));
        r.setNewGender(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_NEW_GENDER)));
        r.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_STATUS)));
        int colCom = cursor.getColumnIndex(UserDatabaseHelper.REQ_COL_ADMIN_COMMENT);
        r.setAdminComment(colCom >= 0 ? cursor.getString(colCom) : null);
        r.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.REQ_COL_CREATED_AT)));
        return r;
    }
}

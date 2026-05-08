package com.example.jiangli_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.jiangli_app.adapter.RequestAdapter;
import com.example.jiangli_app.adapter.UserAdapter;
import com.example.jiangli_app.dao.RequestDao;
import com.example.jiangli_app.dao.UserDao;
import com.example.jiangli_app.model.Request;
import com.example.jiangli_app.model.User;
import com.example.jiangli_app.storage.LogUtil;
import com.example.jiangli_app.storage.SessionManager;
import com.example.jiangli_app.storage.XmlBackupUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 仪表盘 —— 角色自适应（管理员 / 教师 / 学生）
 * 实验2：事件处理（OnItemClick、OnItemLongClick、按钮回调）
 * 实验3：三种存储方式（通过操作按钮触发）
 * 实验4：基于 SQLite 的完整权限 CRUD
 */
public class DashboardActivity extends AppCompatActivity {

    private TextView tvWelcome, tvRoleTag, tvEmpty;
    private RecyclerView rvUsers;
    private EditText etSearch;
    private Spinner spRoleFilter;
    private Button btnLogout, btnAddUser, btnApprovals, btnLog, btnBackup;
    private Button btnMyInfo, btnMyRequests;
    private LinearLayout layoutAdminActions, layoutUserActions;

    private UserDao userDao;
    private RequestDao requestDao;
    private SessionManager session;
    private User currentUser;

    private UserAdapter userAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        userDao = new UserDao(this);
        requestDao = new RequestDao(this);
        session = new SessionManager(this);

        // 获取当前用户
        long userId = getIntent().getLongExtra("user_id", -1);
        if (userId == -1) userId = session.getUserId();
        currentUser = userDao.queryById(userId);
        if (currentUser == null) { logout(); return; }

        initViews();
        setupUI();
        loadUserList();
    }

    private void initViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        tvRoleTag = findViewById(R.id.tvRoleTag);
        tvEmpty = findViewById(R.id.tvEmpty);
        rvUsers = findViewById(R.id.rvUsers);
        etSearch = findViewById(R.id.etSearch);
        spRoleFilter = findViewById(R.id.spRoleFilter);
        btnLogout = findViewById(R.id.btnLogout);
        btnAddUser = findViewById(R.id.btnAddUser);
        btnApprovals = findViewById(R.id.btnApprovals);
        btnLog = findViewById(R.id.btnLog);
        btnBackup = findViewById(R.id.btnBackup);
        btnMyInfo = findViewById(R.id.btnMyInfo);
        btnMyRequests = findViewById(R.id.btnMyRequests);
        layoutAdminActions = findViewById(R.id.layoutAdminActions);
        layoutUserActions = findViewById(R.id.layoutUserActions);
    }

    private void setupUI() {
        tvWelcome.setText("欢迎，" + currentUser.getUsername());
        tvRoleTag.setText("当前身份：" + currentUser.getRoleDisplay());

        if (currentUser.isAdmin()) {
            layoutAdminActions.setVisibility(View.VISIBLE);
        }

        // RecyclerView 初始化
        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        userAdapter = new UserAdapter(currentUser,
                new UserAdapter.OnUserActionListener() {
                    @Override
                    public void onEdit(User user, int position) {
                        showEditDialog(user, position);
                    }
                    @Override
                    public void onDelete(User user, int position) {
                        confirmDelete(user, position);
                    }
                    @Override
                    public void onRequestEdit(User user, int position) {
                        submitEditRequest(user);
                    }
                    @Override
                    public void onRequestDelete(User user, int position) {
                        submitDeleteRequest(user);
                    }
                });
        rvUsers.setAdapter(userAdapter);

        // 搜索框监听
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                userAdapter.setSearchQuery(s.toString());
                updateEmptyView();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // 角色筛选监听
        spRoleFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String filter = "";
                switch (position) {
                    case 1: filter = "admin"; break;
                    case 2: filter = "teacher"; break;
                    case 3: filter = "student"; break;
                }
                userAdapter.setRoleFilter(filter);
                updateEmptyView();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnLogout.setOnClickListener(v -> logout());
        btnAddUser.setOnClickListener(v -> showEditDialog(null, -1));
        btnApprovals.setOnClickListener(v -> showApprovalsDialog());
        btnLog.setOnClickListener(v -> showOperationLog());
        btnBackup.setOnClickListener(v -> doBackup());
        btnMyInfo.setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.putExtra("user_id", currentUser.getId());
            startActivity(intent);
        });
        btnMyRequests.setOnClickListener(v -> showMyRequestsDialog());

        updateApprovalBadge();
    }

    /** 更新审批徽标 */
    private void updateApprovalBadge() {
        if (currentUser.isAdmin()) {
            int count = requestDao.queryPending().size();
            if (count > 0) {
                btnApprovals.setText("审批管理（" + count + "）");
            } else {
                btnApprovals.setText(getString(R.string.btn_approvals));
            }
        }
    }

    // ==================== 用户列表 ====================

    private void loadUserList() {
        List<User> userList = userDao.queryAll();
        userAdapter.setData(userList);
        updateEmptyView();
    }

    // ==================== 编辑用户（管理员/本人） ====================

    private void showEditDialog(User existingUser, int position) {
        boolean isEdit = (existingUser != null);

        // 权限前置检查
        if (isEdit && !currentUser.isAdmin() && currentUser.getId() != existingUser.getId()) {
            Toast.makeText(this, R.string.toast_permission_denied, Toast.LENGTH_SHORT).show();
            return;
        }

        View dv = getLayoutInflater().inflate(R.layout.dialog_user_edit, null);
        EditText etUname = dv.findViewById(R.id.etDialogUsername);
        EditText etPwd = dv.findViewById(R.id.etDialogPassword);
        RadioGroup rgGender = dv.findViewById(R.id.rgDialogGender);
        RadioButton rbMale = dv.findViewById(R.id.rbDialogMale);
        RadioButton rbAdmin = dv.findViewById(R.id.rbDialogAdmin);
        RadioButton rbTeacher = dv.findViewById(R.id.rbDialogTeacher);
        RadioButton rbStudent = dv.findViewById(R.id.rbDialogStudent);

        // 角色选择权限：仅管理员可修改角色
        boolean canChangeRole = currentUser.isAdmin();
        // 受保护账号或管理员自己，不允许改角色
        if (isEdit && (existingUser.isProtected()
                || existingUser.getId() == currentUser.getId())) {
            canChangeRole = false;
        }
        rbAdmin.setEnabled(canChangeRole);
        rbTeacher.setEnabled(canChangeRole);
        rbStudent.setEnabled(canChangeRole);

        if (isEdit) {
            etUname.setText(existingUser.getUsername());
            etPwd.setText(existingUser.getPassword());
            if ("女".equals(existingUser.getGender())) rgGender.check(R.id.rbDialogFemale);
            switch (existingUser.getRole()) {
                case "admin":   rbAdmin.setChecked(true); break;
                case "teacher": rbTeacher.setChecked(true); break;
                default:        rbStudent.setChecked(true); break;
            }
        }

        String title = getString(isEdit ? R.string.dialog_edit_title : R.string.dialog_add_title);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title).setView(dv)
                .setPositiveButton(R.string.dialog_save, null)
                .setNegativeButton(R.string.dialog_cancel, null).create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String uname = etUname.getText().toString().trim();
                String pwd = etPwd.getText().toString().trim();
                if (TextUtils.isEmpty(uname)) { etUname.setError("不能为空"); return; }
                if (TextUtils.isEmpty(pwd)) { etPwd.setError("不能为空"); return; }

                String gender = rbMale.isChecked() ? "男" : "女";
                String role = rbAdmin.isChecked() ? "admin"
                        : rbTeacher.isChecked() ? "teacher" : "student";

                if (isEdit) {
                    if (existingUser.isProtected() && !existingUser.getRole().equals(role)) {
                        Toast.makeText(this, "受保护账号不可更改角色", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (existingUser.getId() == currentUser.getId()
                            && !currentUser.isAdmin() != !"admin".equals(role)) {
                        Toast.makeText(this, "不可修改自己的角色", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    existingUser.setUsername(uname);
                    existingUser.setPassword(pwd);
                    existingUser.setGender(gender);
                    existingUser.setRole(role);
                    int rows = userDao.updateByAdmin(existingUser);
                    if (rows == -3) {
                        Toast.makeText(this, "当前仅有1位管理员，不可降级", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (rows == -2) {
                        Toast.makeText(this, "受保护账号不可更改角色", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (rows > 0) {
                        LogUtil.append(this, "修改用户",
                                currentUser.getUsername() + " 修改了 " + uname + " 的信息");
                        Toast.makeText(this, R.string.toast_save_success, Toast.LENGTH_SHORT).show();
                        loadUserList();
                    }
                } else {
                    User newUser = new User(uname, pwd, gender, role);
                    long id = userDao.insert(newUser);
                    if (id > 0) {
                        LogUtil.append(this, "添加用户",
                                currentUser.getUsername() + " 创建了用户 " + uname);
                        Toast.makeText(this, "添加成功", Toast.LENGTH_SHORT).show();
                        loadUserList();
                    }
                }
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    // ==================== 删除用户 ====================

    private void confirmDelete(User user, int position) {
        if (user.isProtected()) {
            Toast.makeText(this, "受保护账号不可删除", Toast.LENGTH_SHORT).show();
            return;
        }
        if (user.getId() == currentUser.getId()) {
            Toast.makeText(this, "不可删除自己", Toast.LENGTH_SHORT).show();
            return;
        }
        if (user.isAdmin() && userDao.getAdminCount() <= 1) {
            Toast.makeText(this, "当前仅有1位管理员，不可删除", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("确认删除")
                .setMessage("确定删除「" + user.getUsername() + "」？")
                .setPositiveButton("删除", (d, w) -> {
                    int rows = userDao.deleteByAdmin(user.getId());
                    if (rows == -2) {
                        Toast.makeText(this, "受保护账号不可删除", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (rows == -3) {
                        Toast.makeText(this, "当前仅有1位管理员，不可删除", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (rows > 0) {
                        LogUtil.append(this, "删除用户",
                                currentUser.getUsername() + " 删除了 " + user.getUsername());
                        loadUserList();
                        Toast.makeText(this, R.string.toast_delete_success, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    // ==================== 普通用户提交申请 ====================

    private void submitEditRequest(User targetUser) {
        if (requestDao.hasPendingRequest(currentUser.getId(), Request.TYPE_EDIT)) {
            Toast.makeText(this, R.string.toast_request_duplicate, Toast.LENGTH_SHORT).show();
            return;
        }

        View dv = getLayoutInflater().inflate(R.layout.dialog_user_edit, null);
        EditText etUname = dv.findViewById(R.id.etDialogUsername);
        EditText etPwd = dv.findViewById(R.id.etDialogPassword);
        RadioGroup rgGender = dv.findViewById(R.id.rgDialogGender);
        RadioButton rbMale = dv.findViewById(R.id.rbDialogMale);
        RadioButton rbAdmin = dv.findViewById(R.id.rbDialogAdmin);
        RadioButton rbTeacher = dv.findViewById(R.id.rbDialogTeacher);
        RadioButton rbStudent = dv.findViewById(R.id.rbDialogStudent);

        // 普通用户不能改角色
        rbAdmin.setVisibility(View.GONE);
        rbTeacher.setVisibility(View.GONE);
        rbStudent.setVisibility(View.GONE);
        dv.findViewById(R.id.rgDialogRole).setVisibility(View.GONE);

        etUname.setText(targetUser.getUsername());
        etPwd.setText(targetUser.getPassword());
        if ("女".equals(targetUser.getGender())) rgGender.check(R.id.rbDialogFemale);

        new AlertDialog.Builder(this)
                .setTitle("申请修改「" + targetUser.getUsername() + "」的信息")
                .setView(dv)
                .setPositiveButton("提交申请", (d, w) -> {
                    String uname = etUname.getText().toString().trim();
                    String pwd = etPwd.getText().toString().trim();
                    if (TextUtils.isEmpty(uname) || TextUtils.isEmpty(pwd)) {
                        Toast.makeText(this, "信息不能为空", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String gender = rbMale.isChecked() ? "男" : "女";

                    Request req = new Request();
                    req.setRequesterId(currentUser.getId());
                    req.setRequesterName(currentUser.getUsername());
                    req.setTargetUserId(targetUser.getId());
                    req.setTargetUserName(targetUser.getUsername());
                    req.setRequestType(Request.TYPE_EDIT);
                    req.setNewUsername(uname);
                    req.setNewPassword(pwd);
                    req.setNewGender(gender);
                    requestDao.insert(req);

                    LogUtil.append(this, "提交申请",
                            currentUser.getUsername() + " 申请修改 " + targetUser.getUsername());
                    Toast.makeText(this, R.string.toast_request_submitted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null).show();
    }

    private void submitDeleteRequest(User targetUser) {
        if (requestDao.hasPendingRequest(currentUser.getId(), Request.TYPE_DELETE)) {
            Toast.makeText(this, R.string.toast_request_duplicate, Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("申请删除")
                .setMessage("确定申请删除用户「" + targetUser.getUsername() + "」？\n管理员审批通过后才会执行。")
                .setPositiveButton("提交申请", (d, w) -> {
                    Request req = new Request();
                    req.setRequesterId(currentUser.getId());
                    req.setRequesterName(currentUser.getUsername());
                    req.setTargetUserId(targetUser.getId());
                    req.setTargetUserName(targetUser.getUsername());
                    req.setRequestType(Request.TYPE_DELETE);
                    requestDao.insert(req);

                    LogUtil.append(this, "提交申请",
                            currentUser.getUsername() + " 申请删除 " + targetUser.getUsername());
                    Toast.makeText(this, R.string.toast_request_submitted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null).show();
    }

    // ==================== 审批管理对话框 ====================

    private void showApprovalsDialog() {
        List<Request> pendingList = requestDao.queryPending();
        if (pendingList.isEmpty()) {
            Toast.makeText(this, "暂无待审批申请", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Request> mutableList = new ArrayList<>(pendingList);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("审批管理（" + mutableList.size() + " 条待审批）");

        ListView lv = new ListView(this);
        final RequestAdapter[] adapterRef = new RequestAdapter[1];
        adapterRef[0] = new RequestAdapter(this, mutableList, true,
                new RequestAdapter.OnApprovalListener() {
                    @Override
                    public void onApprove(Request req, int position) {
                        handleApproval(req, true, mutableList, adapterRef[0]);
                    }

                    @Override
                    public void onReject(Request req, int position) {
                        handleApproval(req, false, mutableList, adapterRef[0]);
                    }
                });
        lv.setAdapter(adapterRef[0]);
        builder.setView(lv);
        builder.setNegativeButton("关闭", null);
        builder.show();
    }

    private void handleApproval(Request req, boolean approved, List<Request> list,
                                RequestAdapter adapter) {
        if (approved) {
            boolean blocked = false;
            if (Request.TYPE_EDIT.equals(req.getRequestType())) {
                User target = userDao.queryById(req.getTargetUserId());
                if (target != null) {
                    target.setUsername(req.getNewUsername());
                    target.setPassword(req.getNewPassword());
                    target.setGender(req.getNewGender());
                    int rows = userDao.updateByAdmin(target);
                    if (rows == -2) {
                        Toast.makeText(this, "受保护账号不可更改角色", Toast.LENGTH_SHORT).show();
                        blocked = true;
                    } else if (rows == -3) {
                        Toast.makeText(this, "当前仅有1位管理员，不可降级", Toast.LENGTH_SHORT).show();
                        blocked = true;
                    }
                }
            } else if (Request.TYPE_DELETE.equals(req.getRequestType())) {
                int rows = userDao.deleteByAdmin(req.getTargetUserId());
                if (rows == -2) {
                    Toast.makeText(this, "受保护账号不可删除", Toast.LENGTH_SHORT).show();
                    blocked = true;
                } else if (rows == -3) {
                    Toast.makeText(this, "当前仅有1位管理员，不可删除", Toast.LENGTH_SHORT).show();
                    blocked = true;
                }
            }
            if (!blocked) {
                requestDao.updateStatus(req.getId(), Request.STATUS_APPROVED, "已批准");
                LogUtil.append(this, "审批通过",
                        currentUser.getUsername() + " 批准了 " + req.getRequesterName() + " 的" + req.getTypeDisplay());
                Toast.makeText(this, R.string.toast_request_approved, Toast.LENGTH_SHORT).show();
            }
            refreshApprovalList(list, adapter);
        } else {
            showRejectReasonDialog(req, list, adapter);
        }
    }

    /** 拒绝理由对话框 */
    private void showRejectReasonDialog(Request req, List<Request> list, RequestAdapter adapter) {
        final EditText etReason = new EditText(this);
        etReason.setHint("请输入拒绝理由（必填）");
        etReason.setMinLines(3);

        new AlertDialog.Builder(this)
                .setTitle("拒绝申请")
                .setView(etReason)
                .setPositiveButton("确认拒绝", (d, w) -> {
                    String reason = etReason.getText().toString().trim();
                    if (TextUtils.isEmpty(reason)) {
                        Toast.makeText(this, "拒绝理由不能为空", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    requestDao.updateStatus(req.getId(), Request.STATUS_REJECTED, reason);
                    LogUtil.append(this, "审批拒绝",
                            currentUser.getUsername() + " 拒绝了 " + req.getRequesterName()
                                    + " 的" + req.getTypeDisplay() + "，理由：" + reason);
                    Toast.makeText(this, R.string.toast_request_rejected, Toast.LENGTH_SHORT).show();
                    refreshApprovalList(list, adapter);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void refreshApprovalList(List<Request> list, RequestAdapter adapter) {
        list.clear();
        list.addAll(requestDao.queryPending());
        adapter.notifyDataSetChanged();
        loadUserList();
        updateApprovalBadge();
    }

    // ==================== 个人信息对话框 ====================

    private void showMyInfoDialog() {
        new AlertDialog.Builder(this)
                .setTitle("个人信息")
                .setMessage(currentUser.toDisplayString()
                        + "\n更新时间：" + currentUser.getUpdatedAt())
                .setPositiveButton("修改", (d, w) -> showEditDialog(currentUser, -1))
                .setNegativeButton("关闭", null)
                .setNeutralButton("申请删除账号", (d, w) -> {
                    if (currentUser.isProtected()) {
                        Toast.makeText(this, "受保护账号不可删除", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (currentUser.isAdmin() && userDao.getAdminCount() <= 1) {
                        Toast.makeText(this, "当前仅有1位管理员，不可删除", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    submitDeleteRequest(currentUser);
                })
                .show();
    }

    // ==================== 我的申请 ====================

    private void showMyRequestsDialog() {
        List<Request> myReqs = requestDao.queryByRequester(currentUser.getId());
        if (myReqs.isEmpty()) {
            Toast.makeText(this, R.string.no_requests, Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("我的申请（" + myReqs.size() + " 条）");
        ListView lv = new ListView(this);
        RequestAdapter adapter = new RequestAdapter(this, new ArrayList<>(myReqs), false, null);
        lv.setAdapter(adapter);
        builder.setView(lv);
        builder.setNegativeButton("关闭", null);
        builder.show();
    }

    // ==================== 操作日志 & 备份 ====================

    private void showOperationLog() {
        String log = LogUtil.readAll(this);
        new AlertDialog.Builder(this)
                .setTitle("操作日志（实验3：内部存储）")
                .setMessage(log.length() > 2000 ? log.substring(0, 2000) + "\n..." : log)
                .setPositiveButton("导出到外部存储", (d, w) -> {
                    String result = LogUtil.exportToExternal(this);
                    Toast.makeText(this, result, Toast.LENGTH_LONG).show();
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void doBackup() {
        // 实验3(2)：XML 备份
        String result = XmlBackupUtil.backupUsers(this);
        // 实验3(1)：同时导出到外部存储
        String exportResult = XmlBackupUtil.exportUsersToExternal(this);
        LogUtil.append(this, "数据备份", "管理员执行 XML 备份和数据导出");
        new AlertDialog.Builder(this)
                .setTitle("数据备份（实验3：XML + 外部存储）")
                .setMessage(result + "\n" + exportResult)
                .setPositiveButton("确定", null)
                .show();
    }

    // ==================== 辅助 ====================

    private void logout() {
        LogUtil.append(this, "退出登录", currentUser.getUsername() + " 退出系统");
        session.logout();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    private void updateEmptyView() {
        if (userAdapter.getCurrentList().isEmpty()) {
            rvUsers.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            rvUsers.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
        }
    }

}

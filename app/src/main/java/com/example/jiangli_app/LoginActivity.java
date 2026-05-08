package com.example.jiangli_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.jiangli_app.dao.UserDao;
import com.example.jiangli_app.model.User;
import com.example.jiangli_app.storage.LogUtil;
import com.example.jiangli_app.storage.SessionManager;

/**
 * 登录界面
 * 实验1：TextView、EditText、Button 控件
 * 实验2：OnClickListener 事件处理
 * 实验3(3)：SharedPreferences 登录会话
 */
public class LoginActivity extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private Button btnLogin;
    private TextView tvGoRegister;

    private UserDao userDao;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        userDao = new UserDao(this);
        session = new SessionManager(this);

        // 自动登录
        if (session.isLoggedIn()) {
            User user = userDao.queryById(session.getUserId());
            if (user != null) {
                goDashboard(user);
                return;
            } else {
                session.logout();
            }
        }

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvGoRegister = findViewById(R.id.tvGoRegister);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        // 实验2：基于监听的事件处理
        btnLogin.setOnClickListener(v -> handleLogin());
        tvGoRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void handleLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username)) {
            etUsername.setError(getString(R.string.toast_username_required));
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError(getString(R.string.toast_password_required));
            return;
        }

        User user = userDao.authenticate(username, password);
        if (user != null) {
            // 实验3(3)：保存登录会话到 SharedPreferences
            session.saveSession(user.getId(), user.getUsername(), user.getRole());

            // 实验3(1)：记录操作日志
            LogUtil.append(this, "登录", "用户 " + username + "（" + user.getRoleDisplay() + "）登录系统");

            Toast.makeText(this, R.string.toast_login_success, Toast.LENGTH_SHORT).show();
            goDashboard(user);
        } else {
            Toast.makeText(this, R.string.toast_login_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void showForgotPasswordDialog() {
        View dv = getLayoutInflater().inflate(R.layout.dialog_user_edit, null);
        EditText etUname = dv.findViewById(R.id.etDialogUsername);
        EditText etPwd = dv.findViewById(R.id.etDialogPassword);

        // 隐藏性别和角色选择
        dv.findViewById(R.id.rgDialogGender).setVisibility(View.GONE);
        dv.findViewById(R.id.tvDialogGender).setVisibility(View.GONE);
        dv.findViewById(R.id.rgDialogRole).setVisibility(View.GONE);
        dv.findViewById(R.id.tvDialogRole).setVisibility(View.GONE);

        etUname.setHint("请输入用户名");
        etPwd.setHint("请输入新密码");

        new AlertDialog.Builder(this)
                .setTitle("重置密码")
                .setMessage("仅受保护管理员可重置自己的密码。\n普通用户请联系管理员。")
                .setView(dv)
                .setPositiveButton("验证并重置", (d, w) -> {
                    String username = etUname.getText().toString().trim();
                    String newPwd = etPwd.getText().toString().trim();
                    if (TextUtils.isEmpty(username) || TextUtils.isEmpty(newPwd)) {
                        Toast.makeText(this, "用户名和密码不能为空", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    User user = userDao.queryByUsername(username);
                    if (user == null) {
                        Toast.makeText(this, "用户不存在", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!user.isProtected()) {
                        Toast.makeText(this, "仅受保护管理员可使用此功能，普通用户请联系管理员", Toast.LENGTH_LONG).show();
                        return;
                    }
                    // 受保护管理员：验证安全问题
                    showSecurityQuestion(user, newPwd);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showSecurityQuestion(User user, String newPwd) {
        final EditText etAnswer = new EditText(this);
        etAnswer.setHint("请输入答案");
        etAnswer.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                | android.text.InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(this)
                .setTitle("安全问题验证")
                .setMessage("问题：您最喜欢的编程语言是什么？")
                .setView(etAnswer)
                .setPositiveButton("确认", (d, w) -> {
                    String answer = etAnswer.getText().toString().trim().toLowerCase();
                    if ("java".equals(answer)) {
                        int rows = userDao.resetPassword(user.getId(), newPwd);
                        if (rows > 0) {
                            Toast.makeText(this, "密码重置成功，请重新登录", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "重置失败，请重试", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "安全问题答案错误", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void goDashboard(User user) {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.putExtra("user_id", user.getId());
        intent.putExtra("username", user.getUsername());
        intent.putExtra("role", user.getRole());
        startActivity(intent);
        finish();
    }
}

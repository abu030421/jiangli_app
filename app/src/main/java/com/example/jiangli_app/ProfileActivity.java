package com.example.jiangli_app;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.jiangli_app.dao.UserDao;
import com.example.jiangli_app.model.User;
import com.example.jiangli_app.storage.LogUtil;
import com.example.jiangli_app.storage.PasswordUtil;

/**
 * 个人中心 —— 查看信息、修改密码
 */
public class ProfileActivity extends AppCompatActivity {

    private TextView tvProfileUsername, tvProfileRole, tvProfileInfo;
    private ImageView ivAvatar;
    private EditText etOldPassword, etNewPassword, etNewPasswordConfirm;
    private Button btnChangePassword, btnBack;

    private UserDao userDao;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        userDao = new UserDao(this);

        long userId = getIntent().getLongExtra("user_id", -1);
        currentUser = userDao.queryById(userId);
        if (currentUser == null) { finish(); return; }

        initViews();
        displayProfile();
        setupListeners();
    }

    private void initViews() {
        ivAvatar = findViewById(R.id.ivAvatar);
        tvProfileUsername = findViewById(R.id.tvProfileUsername);
        tvProfileRole = findViewById(R.id.tvProfileRole);
        tvProfileInfo = findViewById(R.id.tvProfileInfo);
        etOldPassword = findViewById(R.id.etOldPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etNewPasswordConfirm = findViewById(R.id.etNewPasswordConfirm);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnBack = findViewById(R.id.btnBack);
    }

    private void displayProfile() {
        tvProfileUsername.setText(currentUser.getUsername());
        tvProfileRole.setText(currentUser.getRoleDisplay()
                + (currentUser.isProtected() ? "（受保护）" : ""));
        tvProfileInfo.setText(currentUser.toDisplayString()
                + "\n更新时间：" + currentUser.getUpdatedAt());
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnChangePassword.setOnClickListener(v -> {
            String oldPwd = etOldPassword.getText().toString().trim();
            String newPwd = etNewPassword.getText().toString().trim();
            String newPwdConfirm = etNewPasswordConfirm.getText().toString().trim();

            if (TextUtils.isEmpty(oldPwd)) {
                etOldPassword.setError("请输入旧密码");
                return;
            }
            if (TextUtils.isEmpty(newPwd)) {
                etNewPassword.setError("请输入新密码");
                return;
            }
            if (!newPwd.equals(newPwdConfirm)) {
                etNewPasswordConfirm.setError("两次密码不一致");
                return;
            }

            // 验证旧密码
            User auth = userDao.authenticate(currentUser.getUsername(), oldPwd);
            if (auth == null) {
                Toast.makeText(this, "旧密码错误", Toast.LENGTH_SHORT).show();
                return;
            }

            // 更新密码
            String salt = PasswordUtil.generateSalt();
            String hash = PasswordUtil.hash(newPwd, salt);
            String hashedPwd = PasswordUtil.combine(salt, hash);

            currentUser.setPassword(hashedPwd);
            int rows = userDao.updateByAdmin(currentUser);
            if (rows > 0) {
                LogUtil.append(this, "修改密码",
                        currentUser.getUsername() + " 修改了自己的密码");
                Toast.makeText(this, "密码修改成功", Toast.LENGTH_SHORT).show();
                etOldPassword.setText("");
                etNewPassword.setText("");
                etNewPasswordConfirm.setText("");
            } else {
                Toast.makeText(this, "修改失败", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

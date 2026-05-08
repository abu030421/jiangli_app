package com.example.jiangli_app;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.jiangli_app.dao.UserDao;
import com.example.jiangli_app.model.User;
import com.example.jiangli_app.storage.LogUtil;

/**
 * 注册界面
 * 实验1：TextView、EditText、Button、RadioButton 控件
 * 实验2：事件处理（输入校验、数据库写入）
 */
public class RegisterActivity extends AppCompatActivity {

    private EditText etUsername, etPassword, etPasswordConfirm;
    private RadioGroup rgGender, rgRole;
    private RadioButton rbMale, rbStudent;
    private Button btnRegister;
    private TextView tvGoLogin;

    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        userDao = new UserDao(this);

        etUsername = findViewById(R.id.etRegUsername);
        etPassword = findViewById(R.id.etRegPassword);
        etPasswordConfirm = findViewById(R.id.etRegPasswordConfirm);
        rgGender = findViewById(R.id.rgRegGender);
        rbMale = findViewById(R.id.rbRegMale);
        rgRole = findViewById(R.id.rgRegRole);
        rbStudent = findViewById(R.id.rbRegStudent);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoLogin = findViewById(R.id.tvGoLogin);

        // 实验2：事件处理
        btnRegister.setOnClickListener(v -> handleRegister());
        tvGoLogin.setOnClickListener(v -> finish());
    }

    private void handleRegister() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String passwordConfirm = etPasswordConfirm.getText().toString().trim();

        if (TextUtils.isEmpty(username)) {
            etUsername.setError(getString(R.string.toast_username_required));
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError(getString(R.string.toast_password_required));
            return;
        }
        if (!password.equals(passwordConfirm)) {
            etPasswordConfirm.setError(getString(R.string.toast_password_not_match));
            return;
        }

        // 检查用户名唯一性
        if (userDao.isUsernameTaken(username)) {
            Toast.makeText(this, R.string.toast_register_failed, Toast.LENGTH_SHORT).show();
            etUsername.setError("用户名已存在");
            return;
        }

        // 确定角色（注册不允许选管理员）
        String gender = rbMale.isChecked() ? "男" : "女";
        String role = rbStudent.isChecked() ? "student" : "teacher";

        User user = new User(username, password, gender, role);
        long id = userDao.insert(user);

        if (id > 0) {
            LogUtil.append(this, "注册", "新用户 " + username + "（" + user.getRoleDisplay() + "）注册成功");
            Toast.makeText(this, R.string.toast_register_success, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.toast_register_failed, Toast.LENGTH_SHORT).show();
        }
    }
}


package com.example.sharecare.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.sharecare.R;
import com.example.sharecare.utils.AuthSession;
import com.example.sharecare.utils.PasswordVisibilityHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private EditText edtEmail;
    private EditText edtPassword;
    private Button btnLogin;

    private boolean loggingIn = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Nếu đã đăng nhập thì kiểm tra role trước khi mở màn hình tương ứng
        if (AuthSession.isSignedIn()) {

            checkRoleAndNavigate();

            return;
        }

        setContentView(R.layout.activity_login);

        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);

        btnLogin = findViewById(R.id.btnLogin);

        ImageButton btnTogglePassword =
                findViewById(R.id.btnTogglePassword);

        TextView tvRegister =
                findViewById(R.id.tvRegister);

        PasswordVisibilityHelper.attach(
                edtPassword,
                btnTogglePassword
        );

        // Hiển thị email đã lưu nếu có
        String savedEmail =
                AuthSession.getSessionEmail(this);

        if (savedEmail != null) {
            edtEmail.setText(savedEmail);
        }

        // Xử lý nút đăng nhập
        btnLogin.setOnClickListener(v -> login());

        // Chuyển sang màn hình đăng ký
        tvRegister.setOnClickListener(v -> {

            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );

            startActivity(intent);
        });
    }

    private void login() {

        if (loggingIn) {
            return;
        }

        String email =
                edtEmail.getText().toString().trim();

        String password =
                edtPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Vui lòng nhập email và mật khẩu",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        loggingIn = true;

        btnLogin.setEnabled(false);
        btnLogin.setText("Đang đăng nhập...");

        AuthSession.signInWithEmail(
                email,
                password,
                success -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    loggingIn = false;

                    btnLogin.setEnabled(true);
                    btnLogin.setText("Đăng nhập");

                    if (success) {

                        AuthSession.saveSession(
                                LoginActivity.this,
                                email
                        );

                        checkRoleAndNavigate();

                    } else {

                        Toast.makeText(
                                LoginActivity.this,
                                "Đăng nhập thất bại. Vui lòng kiểm tra email, mật khẩu hoặc kết nối mạng.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    private void checkRoleAndNavigate() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.isAnonymous()) {
            openHome();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (document.exists()) {
                        String role = document.getString("role");
                        if ("ADMIN".equalsIgnoreCase(role)) {
                            openAdminDashboard();
                            return;
                        }
                    }

                    openHome();
                })
                .addOnFailureListener(e -> {
                    if (!isFinishing() && !isDestroyed()) {
                        openHome();
                    }
                });
    }

    private void openAdminDashboard() {
        Intent intent = new Intent(
                LoginActivity.this,
                AdminDashboardActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }

    // Chuyển vào trang chủ
    private void openHome() {

        Intent intent = new Intent(
                LoginActivity.this,
                HomeActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }
}

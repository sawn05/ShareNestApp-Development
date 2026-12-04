package com.example.sharecare.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import androidx.appcompat.app.AppCompatActivity;

import com.example.sharecare.R;
import com.example.sharecare.utils.BottomNavHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AccountInfoActivity extends AppCompatActivity {

    private TextView tvProfileName;
    private TextView tvProfileRole;
    private TextView tvFullName;
    private TextView tvAccountEmail;
    private TextView tvAccountRole;

    private View btnBack;
    private View btnChangePassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_info);

        BottomNavHelper.attach(this, BottomNavHelper.TAB_HOME);

        initViews();
        setupInteractions();
        loadAccountInfo();
    }

    private void initViews() {

        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileRole = findViewById(R.id.tvProfileRole);

        tvFullName = findViewById(R.id.tvFullName);
        tvAccountEmail = findViewById(R.id.tvAccountEmail);
        tvAccountRole = findViewById(R.id.tvAccountRole);

        btnBack = findViewById(R.id.btnBack);
        btnChangePassword = findViewById(R.id.btnChangePassword);
    }

    private void setupInteractions() {

        btnBack.setOnClickListener(v -> finish());

        View btnSettings = findViewById(R.id.btnSettings);
        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> {
                Intent intent = new Intent(
                        AccountInfoActivity.this,
                        ChangePasswordActivity.class
                );
                startActivity(intent);
            });
        }

        btnChangePassword.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AccountInfoActivity.this,
                    ChangePasswordActivity.class
            );

            startActivity(intent);
        });
    }

    private void loadAccountInfo() {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null || user.isAnonymous()) {

            tvProfileName.setText("Chưa đăng nhập");
            tvProfileRole.setText("Khách");
            tvFullName.setText("Chưa cập nhật");
            tvAccountEmail.setText("Chưa cập nhật");
            tvAccountRole.setText("Khách");

            btnChangePassword.setEnabled(false);

            return;
        }

        String email = user.getEmail();

        tvAccountEmail.setText(
                email != null ? email : "Chưa cập nhật"
        );

        String displayName = user.getDisplayName();

        if (displayName != null
                && !displayName.trim().isEmpty()) {

            tvProfileName.setText(displayName);
            tvFullName.setText(displayName);
        }

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (!document.exists()) {

                        tvFullName.setText("Chưa cập nhật");
                        tvAccountRole.setText("Chưa xác định");

                        return;
                    }

                    String fullName =
                            document.getString("full_name");

                    String role =
                            document.getString("role");

                    if (fullName != null
                            && !fullName.trim().isEmpty()) {

                        tvProfileName.setText(fullName);
                        tvFullName.setText(fullName);

                    } else if (displayName == null
                            || displayName.trim().isEmpty()) {

                        tvFullName.setText("Chưa cập nhật");
                    }

                    if ("ADMIN".equals(role)) {

                        tvProfileRole.setText("Quản trị viên");
                        tvAccountRole.setText("Quản trị viên");

                    } else {

                        tvProfileRole.setText("Thành viên ShareNest");
                        tvAccountRole.setText("Người dùng");
                    }
                })
                .addOnFailureListener(e -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (displayName == null
                            || displayName.trim().isEmpty()) {

                        tvFullName.setText("Không thể tải");
                    }

                    tvAccountRole.setText("Không thể tải");

                    Toast.makeText(
                            this,
                            "Không thể tải thông tin tài khoản",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }
}
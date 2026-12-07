
package com.example.sharecare.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.sharecare.R;

import com.example.sharecare.utils.BottomNavHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;

public class ChangePasswordActivity extends AppCompatActivity {

    private TextInputLayout layoutCurrentPassword;
    private TextInputLayout layoutNewPassword;
    private TextInputLayout layoutConfirmPassword;

    private TextInputEditText edtCurrentPassword;
    private TextInputEditText edtNewPassword;
    private TextInputEditText edtConfirmPassword;

    private MaterialButton btnSavePassword;
    private ProgressBar progressPassword;
    private View btnBack;

    private FirebaseAuth firebaseAuth;

    private boolean isProcessing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);


        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        setContentView(R.layout.activity_change_password);

        BottomNavHelper.attach(this, BottomNavHelper.TAB_HOME);

        firebaseAuth = FirebaseAuth.getInstance();

        initViews();
        setupInteractions();
    }

    // Ánh xạ giao diện
    private void initViews() {

        layoutCurrentPassword =
                findViewById(R.id.layoutCurrentPassword);

        layoutNewPassword =
                findViewById(R.id.layoutNewPassword);

        layoutConfirmPassword =
                findViewById(R.id.layoutConfirmPassword);

        edtCurrentPassword =
                findViewById(R.id.edtCurrentPassword);

        edtNewPassword =
                findViewById(R.id.edtNewPassword);

        edtConfirmPassword =
                findViewById(R.id.edtConfirmPassword);

        btnSavePassword =
                findViewById(R.id.btnSavePassword);

        progressPassword =
                findViewById(R.id.progressPassword);

        btnBack = findViewById(R.id.btnBack);
    }

    // Xử lý sự kiện
    private void setupInteractions() {

        btnBack.setOnClickListener(v -> {

            if (!isProcessing) {
                finish();
            }
        });

        btnSavePassword.setOnClickListener(v ->
                changePassword()
        );
    }

    // Xử lý đổi mật khẩu
    private void changePassword() {

        if (isProcessing) {
            return;
        }

        clearErrors();

        String currentPassword =
                getInputText(edtCurrentPassword);

        String newPassword =
                getInputText(edtNewPassword);

        String confirmPassword =
                getInputText(edtConfirmPassword);

        // Kiểm tra dữ liệu nhập
        if (!validateInputs(
                currentPassword,
                newPassword,
                confirmPassword)) {

            return;
        }

        FirebaseUser user = firebaseAuth.getCurrentUser();

        // Kiểm tra phiên đăng nhập
        if (user == null || user.isAnonymous()) {

            Toast.makeText(
                    this,
                    "Bạn cần đăng nhập lại",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String email = user.getEmail();

        if (email == null || email.isEmpty()) {

            Toast.makeText(
                    this,
                    "Không tìm thấy email tài khoản",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        setLoading(true);

        // Tạo thông tin xác thực
        AuthCredential credential =
                EmailAuthProvider.getCredential(
                        email,
                        currentPassword
                );

        // Xác thực lại mật khẩu hiện tại
        user.reauthenticate(credential)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (task.isSuccessful()) {

                        FirebaseUser activeUser =
                                firebaseAuth.getCurrentUser();

                        if (activeUser == null
                                || !user.getUid().equals(
                                activeUser.getUid())) {

                            setLoading(false);

                            Toast.makeText(
                                    this,
                                    "Phiên đăng nhập đã thay đổi",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        // Mật khẩu hiện tại chính xác
                        updatePassword(user, newPassword);

                    } else {

                        setLoading(false);

                        handleReauthenticationError(
                                task.getException()
                        );
                    }
                });
    }

    // Kiểm tra dữ liệu người dùng nhập
    private boolean validateInputs(
            String currentPassword,
            String newPassword,
            String confirmPassword) {

        if (currentPassword.isEmpty()) {

            layoutCurrentPassword.setError(
                    "Vui lòng nhập mật khẩu hiện tại"
            );

            edtCurrentPassword.requestFocus();

            return false;
        }

        if (newPassword.isEmpty()) {

            layoutNewPassword.setError(
                    "Vui lòng nhập mật khẩu mới"
            );

            edtNewPassword.requestFocus();

            return false;
        }

        if (newPassword.length() < 6) {

            layoutNewPassword.setError(
                    "Mật khẩu phải có ít nhất 6 ký tự"
            );

            edtNewPassword.requestFocus();

            return false;
        }

        if (newPassword.equals(currentPassword)) {

            layoutNewPassword.setError(
                    "Mật khẩu mới không được trùng mật khẩu hiện tại"
            );

            edtNewPassword.requestFocus();

            return false;
        }

        if (confirmPassword.isEmpty()) {

            layoutConfirmPassword.setError(
                    "Vui lòng xác nhận mật khẩu mới"
            );

            edtConfirmPassword.requestFocus();

            return false;
        }

        if (!newPassword.equals(confirmPassword)) {

            layoutConfirmPassword.setError(
                    "Mật khẩu xác nhận không khớp"
            );

            edtConfirmPassword.requestFocus();

            return false;
        }

        return true;
    }

    // Cập nhật mật khẩu trên Firebase
    private void updatePassword(
            FirebaseUser user,
            String newPassword) {

        user.updatePassword(newPassword)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setLoading(false);

                    if (task.isSuccessful()) {

                        // Xóa dữ liệu mật khẩu trên giao diện
                        edtCurrentPassword.setText("");
                        edtNewPassword.setText("");
                        edtConfirmPassword.setText("");

                        Toast.makeText(
                                this,
                                "Đổi mật khẩu thành công",
                                Toast.LENGTH_SHORT
                        ).show();

                        // Quay lại thông tin tài khoản
                        finish();

                    } else {

                        handleUpdatePasswordError(
                                task.getException()
                        );
                    }
                });
    }

    // Xử lý lỗi xác thực mật khẩu hiện tại
    private void handleReauthenticationError(
            Exception exception) {

        if (exception instanceof
                FirebaseAuthInvalidCredentialsException) {

            layoutCurrentPassword.setError(
                    "Mật khẩu hiện tại không chính xác"
            );

            edtCurrentPassword.requestFocus();

        } else if (exception instanceof
                FirebaseNetworkException) {

            Toast.makeText(
                    this,
                    "Không có kết nối mạng. Vui lòng thử lại",
                    Toast.LENGTH_SHORT
            ).show();

        } else if (exception instanceof
                FirebaseTooManyRequestsException) {

            Toast.makeText(
                    this,
                    "Bạn đã thử quá nhiều lần. Vui lòng thử lại sau",
                    Toast.LENGTH_LONG
            ).show();

        } else {

            Toast.makeText(
                    this,
                    "Không thể xác thực tài khoản. Vui lòng thử lại",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Xử lý lỗi cập nhật mật khẩu
    private void handleUpdatePasswordError(
            Exception exception) {

        if (exception instanceof
                FirebaseAuthWeakPasswordException) {

            layoutNewPassword.setError(
                    "Mật khẩu chưa đáp ứng yêu cầu bảo mật"
            );

            edtNewPassword.requestFocus();

        } else if (exception instanceof
                FirebaseNetworkException) {

            Toast.makeText(
                    this,
                    "Lỗi kết nối mạng. Vui lòng thử lại",
                    Toast.LENGTH_SHORT
            ).show();

        } else if (exception instanceof
                FirebaseTooManyRequestsException) {

            Toast.makeText(
                    this,
                    "Quá nhiều yêu cầu. Vui lòng thử lại sau",
                    Toast.LENGTH_LONG
            ).show();

        } else {

            Toast.makeText(
                    this,
                    "Đổi mật khẩu thất bại. Vui lòng thử lại",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Lấy nội dung ô nhập
    private String getInputText(TextInputEditText editText) {

        if (editText.getText() == null) {
            return "";
        }

        return editText.getText().toString();
    }

    // Xóa các thông báo lỗi cũ
    private void clearErrors() {

        layoutCurrentPassword.setError(null);
        layoutNewPassword.setError(null);
        layoutConfirmPassword.setError(null);
    }

    // Trạng thái đang xử lý
    private void setLoading(boolean loading) {

        isProcessing = loading;

        progressPassword.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnSavePassword.setEnabled(!loading);
        btnBack.setEnabled(!loading);

        layoutCurrentPassword.setEnabled(!loading);
        layoutNewPassword.setEnabled(!loading);
        layoutConfirmPassword.setEnabled(!loading);

        btnSavePassword.setText(
                loading
                        ? "Đang đổi mật khẩu..."
                        : "Lưu mật khẩu"
        );
    }
}

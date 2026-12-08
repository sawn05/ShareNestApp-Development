
package com.example.sharecare.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.sharecare.R;
import com.example.sharecare.activities.AccountInfoActivity;
import com.example.sharecare.activities.HomeActivity;
import com.example.sharecare.activities.LoginActivity;
import com.example.sharecare.activities.UserActivityLogActivity;
import com.example.sharecare.utils.AuthSession;

import com.example.sharecare.utils.BottomNavHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileFragment extends Fragment {

    // Thông tin người dùng
    private TextView tvProfileName;
    private TextView tvProfileRole;

    // Các chức năng
    private View btnAccountInfo;
    private View btnAppearance;
    private View btnLogout;

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.activity_profile_fragment,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        BottomNavHelper.attachNotifications(this);
        initViews(view);
        setupInteractions(view);
    }

    @Override
    public void onResume() {
        super.onResume();

        if (getView() != null) {
            loadProfile();
        }
    }

    // Ánh xạ giao diện
    private void initViews(View view) {

        tvProfileName =
                view.findViewById(R.id.tvProfileName);

        tvProfileRole =
                view.findViewById(R.id.tvProfileRole);

        btnAccountInfo =
                view.findViewById(R.id.btnAccountInfo);

        btnAppearance =
                view.findViewById(R.id.btnAppearance);

        btnLogout =
                view.findViewById(R.id.btnLogout);
    }

    // Xử lý sự kiện
    private void setupInteractions(View view) {

        // Icon Gear Settings - Mở sửa thông tin tài khoản
        View btnSettings = view.findViewById(R.id.btnSettings);
        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> {
                Intent intent = new Intent(
                        requireContext(),
                        AccountInfoActivity.class
                );
                startActivity(intent);
            });
        }

        // Icon Back - quay về Home
        View btnBack = view.findViewById(R.id.btnBack);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                if (getActivity() instanceof HomeActivity) {
                    ((HomeActivity) getActivity())
                            .openTab(BottomNavHelper.TAB_HOME);
                }
            });
        }

        // Mở trang thông tin tài khoản
        btnAccountInfo.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    AccountInfoActivity.class
            );

            startActivity(intent);
        });

        // Mở trang cài đặt giao diện
        btnAppearance.setOnClickListener(v -> {

            if (getActivity() instanceof HomeActivity) {

                HomeActivity homeActivity =
                        (HomeActivity) getActivity();

                homeActivity.openAppearanceSettings();
            }
        });

        // Nhật ký
        View btnActivityLog = view.findViewById(R.id.btnActivityLog);
        if (btnActivityLog != null) {
            btnActivityLog.setOnClickListener(v -> {
                Intent intent = new Intent(
                        requireContext(),
                        UserActivityLogActivity.class
                );
                startActivity(intent);
            });
        }

        // Đăng xuất
        btnLogout.setOnClickListener(v ->
                showLogoutConfirmation()
        );
    }
    // Lấy thông tin người dùng từ Firebase
    private void loadProfile() {

        FirebaseUser user = firebaseAuth.getCurrentUser();

        if (user == null || user.isAnonymous()) {

            tvProfileName.setText("Chưa đăng nhập");
            tvProfileRole.setText("Khách");

            btnAccountInfo.setEnabled(false);

            return;
        }

        btnAccountInfo.setEnabled(true);

        tvProfileName.setText("Người dùng ShareNest");
        tvProfileRole.setText("Thành viên ShareNest");

        String uid = user.getUid();
        String displayName = user.getDisplayName();

        // Hiển thị tên từ Firebase Authentication nếu có
        if (displayName != null
                && !displayName.trim().isEmpty()) {

            tvProfileName.setText(displayName);
        }

        // Lưu view hiện tại để kiểm tra vòng đời Fragment
        View currentView = getView();

        // Lấy họ tên từ Firestore
        firestore.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded()
                            || getView() != currentView
                            || tvProfileName == null) {
                        return;
                    }

                    FirebaseUser currentUser =
                            firebaseAuth.getCurrentUser();

                    if (currentUser == null
                            || !uid.equals(currentUser.getUid())) {
                        return;
                    }

                    if (!document.exists()) {
                        return;
                    }

                    String fullName =
                            document.getString("full_name");

                    if (fullName != null
                            && !fullName.trim().isEmpty()) {

                        tvProfileName.setText(fullName);
                    }
                })
                .addOnFailureListener(e -> {

                    if (!isAdded()
                            || getView() != currentView
                            || tvProfileName == null) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            "Không thể tải thông tin tài khoản",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    // Hộp thoại xác nhận đăng xuất
    private void showLogoutConfirmation() {

        new AlertDialog.Builder(requireContext())
                .setTitle("Đăng xuất")
                .setMessage(
                        "Bạn có chắc chắn muốn đăng xuất khỏi ShareNest?"
                )
                .setNegativeButton("Hủy", null)
                .setPositiveButton(
                        "Đăng xuất",
                        (dialog, which) -> logout()
                )
                .show();
    }

    // Xử lý đăng xuất
    private void logout() {

        if (!isAdded()) {
            return;
        }

        // Đăng xuất Firebase
        firebaseAuth.signOut();

        // Xóa phiên đăng nhập
        AuthSession.clearSession(requireContext());

        Toast.makeText(
                requireContext(),
                "Đăng xuất thành công",
                Toast.LENGTH_SHORT
        ).show();

        // Quay lại màn hình đăng nhập
        Intent intent = new Intent(
                requireContext(),
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        requireActivity().finish();
    }

    // Giải phóng tham chiếu giao diện
    @Override
    public void onDestroyView() {

        tvProfileName = null;
        tvProfileRole = null;

        btnAccountInfo = null;
        btnAppearance = null;
        btnLogout = null;

        super.onDestroyView();
    }
}

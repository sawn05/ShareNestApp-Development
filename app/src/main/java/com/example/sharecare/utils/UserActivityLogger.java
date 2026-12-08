package com.example.sharecare.utils;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.sharecare.models.UserActivityLog;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserActivityLogger {

    private static final Map<String, String> SCREEN_NAME_MAP = new HashMap<>();
    private static final List<UserActivityLog> localLogsCache = new ArrayList<>();
    private static boolean isInitialized = false;

    static {
        SCREEN_NAME_MAP.put("HomeActivity", "Trang chủ ShareNest");
        SCREEN_NAME_MAP.put("AddProductActivity", "Đăng vật phẩm mới");
        SCREEN_NAME_MAP.put("EditProductActivity", "Chỉnh sửa vật phẩm");
        SCREEN_NAME_MAP.put("SharenestProductDetailActivity", "Chi tiết vật phẩm");
        SCREEN_NAME_MAP.put("ProductDetailActivity", "Chi tiết vật phẩm");
        SCREEN_NAME_MAP.put("AccountInfoActivity", "Thông tin tài khoản");
        SCREEN_NAME_MAP.put("ChangePasswordActivity", "Đổi mật khẩu");
        SCREEN_NAME_MAP.put("LoginActivity", "Đăng nhập");
        SCREEN_NAME_MAP.put("RegisterActivity", "Đăng ký tài khoản");
        SCREEN_NAME_MAP.put("AdminDashboardActivity", "Bảng điều khiển Admin");
        SCREEN_NAME_MAP.put("AdminProductDetailActivity", "Chi tiết bài đăng (Admin)");
        SCREEN_NAME_MAP.put("SelectLocationActivity", "Chọn vị trí trên bản đồ");
        SCREEN_NAME_MAP.put("SendRequestActivity", "Gửi yêu cầu nhận vật phẩm");
        SCREEN_NAME_MAP.put("RequestSentActivity", "Gửi yêu cầu thành công");
        SCREEN_NAME_MAP.put("PublishSuccessActivity", "Đăng bài thành công");
        SCREEN_NAME_MAP.put("ProductListActivity", "Danh sách vật phẩm");
        SCREEN_NAME_MAP.put("ProductFilterActivity", "Bộ lọc vật phẩm");
        SCREEN_NAME_MAP.put("UserActivityLogActivity", "Nhật ký sử dụng hệ thống");
    }

    public static synchronized void init(Application application) {
        if (isInitialized || application == null) {
            return;
        }
        isInitialized = true;

        application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                String className = activity.getClass().getSimpleName();
                String screenName = SCREEN_NAME_MAP.containsKey(className)
                        ? SCREEN_NAME_MAP.get(className)
                        : className;
                logScreen(activity, screenName);
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
    }

    public static void logScreen(Context context, String screenName) {
        if (screenName == null || screenName.trim().isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        String userId = currentUser != null ? currentUser.getUid() : "guest";
        String initialUserName = "Chưa đăng nhập";

        if (currentUser != null) {
            if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().trim().isEmpty()) {
                initialUserName = currentUser.getDisplayName();
            } else if (currentUser.getEmail() != null) {
                initialUserName = currentUser.getEmail();
            } else {
                initialUserName = "Người dùng (" + currentUser.getUid().substring(0, Math.min(5, currentUser.getUid().length())) + ")";
            }
        }

        final String finalUserName = initialUserName;

        // Lưu vào bộ nhớ cục bộ để hiển thị tức thì
        UserActivityLog localLog = new UserActivityLog(
                "log_" + now,
                userId,
                finalUserName,
                screenName,
                now
        );
        synchronized (localLogsCache) {
            localLogsCache.add(0, localLog);
            if (localLogsCache.size() > 100) {
                localLogsCache.remove(localLogsCache.size() - 1);
            }
        }

        // Đẩy lên Firestore asynchronous
        if (currentUser != null && !currentUser.isAnonymous()) {
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(currentUser.getUid())
                    .get()
                    .addOnSuccessListener(document -> {
                        String nameToUse = finalUserName;
                        if (document.exists()) {
                            String fullName = document.getString("full_name");
                            if (fullName != null && !fullName.trim().isEmpty()) {
                                nameToUse = fullName;
                            }
                        }
                        sendToFirestore(userId, nameToUse, screenName, now);
                    })
                    .addOnFailureListener(e -> sendToFirestore(userId, finalUserName, screenName, now));
        } else {
            sendToFirestore(userId, finalUserName, screenName, now);
        }
    }

    private static void sendToFirestore(String userId, String userName, String screenName, long timestamp) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("userName", userName);
        data.put("screenName", screenName);
        data.put("timestamp", timestamp);
        data.put("createdAt", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance()
                .collection("user_activities")
                .add(data)
                .addOnFailureListener(e -> {
                    // Ignore background log errors
                });
    }

    public static List<UserActivityLog> getLocalLogsCache() {
        synchronized (localLogsCache) {
            return new ArrayList<>(localLogsCache);
        }
    }
}

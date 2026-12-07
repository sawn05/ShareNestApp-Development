
package com.example.sharecare.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public final class AuthSession {

    public interface Callback {
        void onReady(boolean signedIn);
    }

    private static final String PREFS = "sharecare_session";
    private static final String KEY_EMAIL = "session_email";

    private AuthSession() {
    }

    // Kiểm tra phiên đăng nhập hiện tại
    public static synchronized void ensureSignedIn(
            Context context,
            Callback callback) {

        if (callback != null) {
            callback.onReady(isSignedIn());
        }
    }

    // Đăng nhập bằng email và mật khẩu
    public static void signInWithEmail(
            String email,
            String password,
            Callback callback) {

        FirebaseAuth auth = FirebaseAuth.getInstance();

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    if (callback != null) {
                        callback.onReady(task.isSuccessful());
                    }
                });
    }

    // Kiểm tra người dùng đã đăng nhập
    public static boolean isSignedIn() {

        FirebaseUser user = FirebaseAuth
                .getInstance()
                .getCurrentUser();

        return user != null && !user.isAnonymous();
    }

    // Lấy UID của người dùng hiện tại
    public static String getCurrentUserId() {

        FirebaseUser user = FirebaseAuth
                .getInstance()
                .getCurrentUser();

        return user == null || user.isAnonymous()
                ? null
                : user.getUid();
    }

    // Lưu email người dùng
    public static void saveSession(
            Context context,
            String email) {

        if (context == null) {
            return;
        }

        SharedPreferences prefs =
                context.getSharedPreferences(
                        PREFS,
                        Context.MODE_PRIVATE
                );

        prefs.edit()
                .putString(KEY_EMAIL, email)
                .apply();
    }

    // Lấy email đã lưu
    public static String getSessionEmail(Context context) {

        if (context == null) {
            return null;
        }

        SharedPreferences prefs =
                context.getSharedPreferences(
                        PREFS,
                        Context.MODE_PRIVATE
                );

        return prefs.getString(KEY_EMAIL, null);
    }

    // Xóa thông tin phiên lưu cục bộ
    public static void clearSession(Context context) {

        if (context == null) {
            return;
        }

        SharedPreferences prefs =
                context.getSharedPreferences(
                        PREFS,
                        Context.MODE_PRIVATE
                );

        prefs.edit()
                .remove(KEY_EMAIL)
                .apply();
    }

    // Đăng xuất khỏi ứng dụng
    public static void signOut(Context context) {

        FirebaseAuth.getInstance().signOut();

        clearSession(context);
    }
}

package com.example.sharecare;

import android.app.Application;

import com.example.sharecare.utils.AppearancePreferences;
import com.example.sharecare.utils.AuthSession;

public class ShareCareApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppearancePreferences.applyStoredTheme(this);
        AuthSession.ensureSignedIn(this, null);
    }
}

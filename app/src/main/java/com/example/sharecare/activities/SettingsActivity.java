package com.example.sharecare.activities;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.sharecare.R;
import com.example.sharecare.utils.AppearanceModeResolver;
import com.example.sharecare.utils.AppearanceModeResolver.Band;
import com.example.sharecare.utils.AppearanceModeResolver.Mode;
import com.example.sharecare.utils.AppearanceModeResolver.Theme;
import com.example.sharecare.utils.AppearancePreferences;
import com.example.sharecare.utils.AuthSession;
import com.example.sharecare.utils.BottomNavHelper;
import com.google.firebase.auth.FirebaseAuth;

public class SettingsActivity extends AppCompatActivity implements SensorEventListener {

    private View optionAuto;
    private View optionLight;
    private View optionDark;
    private View sensorCard;
    private View hysteresisNote;
    private View noSensorWarning;
    private View segmentLow;
    private View segmentMid;
    private View segmentHigh;
    private RadioButton rbAuto;
    private RadioButton rbLight;
    private RadioButton rbDark;
    private TextView tvAutoSubtitle;
    private TextView tvLuxValue;
    private TextView tvSensorStatus;
    private TextView tvAccountEmail;
    private TextView tvAccountUid;
    private ImageView sensorIcon;
    private Button btnLogout;

    private SensorManager sensorManager;
    private Sensor lightSensor;
    private Mode currentMode;
    private Theme currentTheme;
    private Band currentBand;
    private float lastLux = -1f;
    private boolean hasLightSensor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        initViews();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        lightSensor = sensorManager == null ? null : sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        hasLightSensor = lightSensor != null;
        currentMode = AppearancePreferences.getMode(this);
        currentTheme = AppearancePreferences.getCurrentTheme(this);

        if (!hasLightSensor && currentMode == Mode.AUTO) {
            currentMode = Mode.LIGHT;
            currentTheme = Theme.LIGHT;
            AppearancePreferences.setMode(this, Mode.LIGHT);
            AppearancePreferences.setCurrentTheme(this, Theme.LIGHT);
            AppearancePreferences.applyNightMode(Theme.LIGHT);
        }

        setupInteractions();
        loadAccountInfo();
        BottomNavHelper.attach(this, BottomNavHelper.TAB_PROFILE);
        refreshUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasLightSensor) {
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override
    protected void onPause() {
        if (hasLightSensor && sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        super.onPause();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_LIGHT || event.values.length == 0) {
            return;
        }

        lastLux = event.values[0];
        applyThemeForMode();
        refreshSensorSection();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void initViews() {
        optionAuto = findViewById(R.id.optionAuto);
        optionLight = findViewById(R.id.optionLight);
        optionDark = findViewById(R.id.optionDark);
        sensorCard = findViewById(R.id.sensorCard);
        hysteresisNote = findViewById(R.id.hysteresisNote);
        noSensorWarning = findViewById(R.id.noSensorWarning);
        segmentLow = findViewById(R.id.segmentLow);
        segmentMid = findViewById(R.id.segmentMid);
        segmentHigh = findViewById(R.id.segmentHigh);
        rbAuto = findViewById(R.id.rbAuto);
        rbLight = findViewById(R.id.rbLight);
        rbDark = findViewById(R.id.rbDark);
        tvAutoSubtitle = findViewById(R.id.tvAutoSubtitle);
        tvLuxValue = findViewById(R.id.tvLuxValue);
        tvSensorStatus = findViewById(R.id.tvSensorStatus);
        tvAccountEmail = findViewById(R.id.tvAccountEmail);
        tvAccountUid = findViewById(R.id.tvAccountUid);
        sensorIcon = findViewById(R.id.sensorIcon);
        btnLogout = findViewById(R.id.btnLogout);
    }

    private void setupInteractions() {
        ((ImageButton) findViewById(R.id.btnBack)).setOnClickListener(v -> finish());
        optionAuto.setOnClickListener(v -> selectMode(Mode.AUTO));
        optionLight.setOnClickListener(v -> selectMode(Mode.LIGHT));
        optionDark.setOnClickListener(v -> selectMode(Mode.DARK));
        btnLogout.setOnClickListener(v -> logout());
    }

    private void loadAccountInfo() {
        String email = AuthSession.getSessionEmail(this);
        if (email != null) {
            tvAccountEmail.setText("Email: " + email);
        }

        FirebaseAuth auth = FirebaseAuth.getInstance();
        String uid = auth.getCurrentUser() == null ? "" : auth.getCurrentUser().getUid();
        tvAccountUid.setText("UID: " + uid);
    }

    private void selectMode(Mode mode) {
        if (mode == Mode.AUTO && !hasLightSensor) {
            return;
        }

        currentMode = mode;
        AppearancePreferences.setMode(this, mode);
        if (mode == Mode.AUTO) {
            applyThemeForMode();
        } else {
            applyTheme(mode == Mode.LIGHT ? Theme.LIGHT : Theme.DARK);
        }
        refreshUi();
    }

    private void applyThemeForMode() {
        applyTheme(AppearanceModeResolver.themeForModeSwitch(
                currentMode, lastLux, currentTheme));
    }

    private void applyTheme(Theme nextTheme) {
        if (nextTheme == currentTheme) {
            return;
        }
        currentTheme = nextTheme;
        AppearancePreferences.setCurrentTheme(this, nextTheme);
        AppearancePreferences.applyNightMode(nextTheme);
    }

    private void logout() {
        AuthSession.clearSession(this);
        FirebaseAuth.getInstance().signOut();
        Toast.makeText(this, "Đã đăng xuất", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void refreshUi() {
        refreshSelection();
        refreshSensorSection();
    }

    private void refreshSelection() {
        rbAuto.setChecked(currentMode == Mode.AUTO);
        rbLight.setChecked(currentMode == Mode.LIGHT);
        rbDark.setChecked(currentMode == Mode.DARK);
        setOptionBackground(optionAuto, currentMode == Mode.AUTO);
        setOptionBackground(optionLight, currentMode == Mode.LIGHT);
        setOptionBackground(optionDark, currentMode == Mode.DARK);

        optionAuto.setEnabled(hasLightSensor);
        optionAuto.setClickable(hasLightSensor);
        optionAuto.setAlpha(hasLightSensor ? 1f : 0.55f);
        rbAuto.setEnabled(hasLightSensor);
        tvAutoSubtitle.setText(hasLightSensor
                ? R.string.appearance_auto_subtitle
                : R.string.appearance_auto_unavailable);
    }

    private void refreshSensorSection() {
        if (!hasLightSensor) {
            sensorCard.setVisibility(View.GONE);
            hysteresisNote.setVisibility(View.GONE);
            noSensorWarning.setVisibility(View.VISIBLE);
            return;
        }

        sensorCard.setVisibility(View.VISIBLE);
        hysteresisNote.setVisibility(View.VISIBLE);
        noSensorWarning.setVisibility(View.GONE);

        if (lastLux < 0f) {
            tvLuxValue.setText(R.string.appearance_sensor_waiting);
            tvSensorStatus.setText("");
            sensorIcon.setImageResource(currentTheme == Theme.DARK
                    ? R.drawable.ic_moon
                    : R.drawable.ic_sun);
            paintGauge(null);
            return;
        }

        currentBand = AppearanceModeResolver.bandFor(lastLux);
        tvLuxValue.setText(getString(luxTextRes(currentBand), Math.round(lastLux)));
        sensorIcon.setImageResource(iconForBand(currentBand));
        tvSensorStatus.setText(statusTextFor(currentBand));
        paintGauge(currentBand);
    }

    private int luxTextRes(Band band) {
        if (band == Band.LOW) {
            return R.string.appearance_lux_low;
        }
        if (band == Band.HIGH) {
            return R.string.appearance_lux_high;
        }
        return R.string.appearance_lux_mid;
    }

    private int iconForBand(Band band) {
        if (band == Band.LOW) {
            return R.drawable.ic_moon;
        }
        if (band == Band.HIGH) {
            return R.drawable.ic_sun;
        }
        return currentTheme == Theme.DARK ? R.drawable.ic_moon : R.drawable.ic_sun;
    }

    private String statusTextFor(Band band) {
        if (currentMode != Mode.AUTO) {
            return getString(currentTheme == Theme.DARK
                    ? R.string.appearance_status_fixed_dark
                    : R.string.appearance_status_fixed_light);
        }
        if (band == Band.LOW) {
            return getString(R.string.appearance_status_low);
        }
        if (band == Band.HIGH) {
            return getString(R.string.appearance_status_high);
        }
        return getString(currentTheme == Theme.DARK
                ? R.string.appearance_status_mid_dark
                : R.string.appearance_status_mid_light);
    }

    private void paintGauge(Band band) {
        int activeColor = ContextCompat.getColor(this, R.color.appearance_gauge_active);
        int inactiveColor = ContextCompat.getColor(this, R.color.appearance_gauge_inactive);
        paintSegment(segmentLow, band == Band.LOW, activeColor, inactiveColor);
        paintSegment(segmentMid, band == Band.MID, activeColor, inactiveColor);
        paintSegment(segmentHigh, band == Band.HIGH, activeColor, inactiveColor);
    }

    private void paintSegment(View segment, boolean active, int activeColor, int inactiveColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(dpToPx(4f));
        drawable.setColor(active ? activeColor : inactiveColor);
        segment.setBackground(drawable);
    }

    private void setOptionBackground(View option, boolean selected) {
        option.setBackgroundResource(selected
                ? R.drawable.bg_appearance_option_selected
                : R.drawable.bg_appearance_option);
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }
}

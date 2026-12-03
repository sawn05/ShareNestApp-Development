
package com.example.sharecare.fragments;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.content.ContextCompat;

import com.example.sharecare.R;
import com.example.sharecare.activities.HomeActivity;
import com.example.sharecare.activities.LoginActivity;
import com.example.sharecare.utils.AppearanceModeResolver;
import com.example.sharecare.utils.AppearanceModeResolver.Band;
import com.example.sharecare.utils.AppearanceModeResolver.Mode;
import com.example.sharecare.utils.AppearanceModeResolver.Theme;
import com.example.sharecare.utils.AppearancePreferences;
import com.example.sharecare.utils.AuthSession;
import com.example.sharecare.utils.BottomNavHelper;
import com.google.firebase.auth.FirebaseAuth;

public class SettingsFragment extends Fragment
        implements SensorEventListener {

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


    private ImageView sensorIcon;

    private SensorManager sensorManager;
    private Sensor lightSensor;

    private Mode currentMode;
    private Theme currentTheme;
    private Band currentBand;

    private float lastLux = -1f;
    private boolean hasLightSensor;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_settings,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        initViews(view);

        sensorManager = (SensorManager) requireContext()
                .getSystemService(Context.SENSOR_SERVICE);

        lightSensor = sensorManager == null
                ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);

        hasLightSensor = lightSensor != null;

        currentMode = AppearancePreferences.getMode(
                requireContext()
        );

        currentTheme = AppearancePreferences.getCurrentTheme(
                requireContext()
        );

        if (!hasLightSensor && currentMode == Mode.AUTO) {

            currentMode = Mode.LIGHT;
            currentTheme = Theme.LIGHT;

            AppearancePreferences.setMode(
                    requireContext(),
                    Mode.LIGHT
            );

            AppearancePreferences.setCurrentTheme(
                    requireContext(),
                    Theme.LIGHT
            );

            AppearancePreferences.applyNightMode(Theme.LIGHT);
        }
        BottomNavHelper.attachNotifications(this);
        setupInteractions(view);
        refreshUi();
    }

    @Override
    public void onResume() {

        super.onResume();

        if (hasLightSensor && sensorManager != null) {

            sensorManager.registerListener(
                    this,
                    lightSensor,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }
    }

    @Override
    public void onPause() {

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }

        super.onPause();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (!isAdded() || getView() == null) {
            return;
        }

        if (event.sensor.getType() != Sensor.TYPE_LIGHT
                || event.values.length == 0) {
            return;
        }

        lastLux = event.values[0];

        applyThemeForMode();
        refreshSensorSection();
    }

    @Override
    public void onAccuracyChanged(
            Sensor sensor,
            int accuracy) {
    }

    private void initViews(View view) {

        optionAuto = view.findViewById(R.id.optionAuto);
        optionLight = view.findViewById(R.id.optionLight);
        optionDark = view.findViewById(R.id.optionDark);

        sensorCard = view.findViewById(R.id.sensorCard);
        hysteresisNote = view.findViewById(R.id.hysteresisNote);
        noSensorWarning = view.findViewById(R.id.noSensorWarning);

        segmentLow = view.findViewById(R.id.segmentLow);
        segmentMid = view.findViewById(R.id.segmentMid);
        segmentHigh = view.findViewById(R.id.segmentHigh);

        rbAuto = view.findViewById(R.id.rbAuto);
        rbLight = view.findViewById(R.id.rbLight);
        rbDark = view.findViewById(R.id.rbDark);

        tvAutoSubtitle = view.findViewById(R.id.tvAutoSubtitle);
        tvLuxValue = view.findViewById(R.id.tvLuxValue);
        tvSensorStatus = view.findViewById(R.id.tvSensorStatus);

        sensorIcon = view.findViewById(R.id.sensorIcon);

    }

    private void setupInteractions(View view) {

        View btnBack = view.findViewById(R.id.btnBack);

        if (btnBack != null) {

            btnBack.setOnClickListener(v -> {

                if (requireActivity() instanceof HomeActivity) {

                    ((HomeActivity) requireActivity())
                            .openTab(BottomNavHelper.TAB_PROFILE);

                } else {

                    requireActivity()
                            .getOnBackPressedDispatcher()
                            .onBackPressed();
                }
            });
        }

        optionAuto.setOnClickListener(v ->
                selectMode(Mode.AUTO));

        optionLight.setOnClickListener(v ->
                selectMode(Mode.LIGHT));

        optionDark.setOnClickListener(v ->
                selectMode(Mode.DARK));
    }


    private void selectMode(Mode mode) {

        if (mode == Mode.AUTO && !hasLightSensor) {
            return;
        }

        currentMode = mode;

        AppearancePreferences.setMode(
                requireContext(),
                mode
        );

        if (mode == Mode.AUTO) {

            applyThemeForMode();

        } else {

            applyTheme(
                    mode == Mode.LIGHT
                            ? Theme.LIGHT
                            : Theme.DARK
            );
        }

        refreshUi();
    }

    private void applyThemeForMode() {

        applyTheme(
                AppearanceModeResolver.themeForModeSwitch(
                        currentMode,
                        lastLux,
                        currentTheme
                )
        );
    }

    private void applyTheme(Theme nextTheme) {

        if (nextTheme == currentTheme) {
            return;
        }

        currentTheme = nextTheme;

        AppearancePreferences.setCurrentTheme(
                requireContext(),
                nextTheme
        );

        AppearancePreferences.applyNightMode(nextTheme);
    }



    private void refreshUi() {

        if (!isAdded() || getView() == null) {
            return;
        }

        refreshSelection();
        refreshSensorSection();
    }

    private void refreshSelection() {

        rbAuto.setChecked(currentMode == Mode.AUTO);
        rbLight.setChecked(currentMode == Mode.LIGHT);
        rbDark.setChecked(currentMode == Mode.DARK);

        setOptionBackground(
                optionAuto,
                currentMode == Mode.AUTO
        );

        setOptionBackground(
                optionLight,
                currentMode == Mode.LIGHT
        );

        setOptionBackground(
                optionDark,
                currentMode == Mode.DARK
        );

        optionAuto.setEnabled(hasLightSensor);
        optionAuto.setClickable(hasLightSensor);
        optionAuto.setAlpha(hasLightSensor ? 1f : 0.55f);

        rbAuto.setEnabled(hasLightSensor);

        tvAutoSubtitle.setText(
                hasLightSensor
                        ? R.string.appearance_auto_subtitle
                        : R.string.appearance_auto_unavailable
        );
    }

    private void refreshSensorSection() {

        if (!isAdded() || getView() == null) {
            return;
        }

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

            tvLuxValue.setText(
                    R.string.appearance_sensor_waiting
            );

            tvSensorStatus.setText("");

            sensorIcon.setImageResource(
                    currentTheme == Theme.DARK
                            ? R.drawable.ic_moon
                            : R.drawable.ic_sun
            );

            paintGauge(null);

            return;
        }

        currentBand = AppearanceModeResolver.bandFor(lastLux);

        tvLuxValue.setText(
                getString(
                        luxTextRes(currentBand),
                        Math.round(lastLux)
                )
        );

        sensorIcon.setImageResource(
                iconForBand(currentBand)
        );

        tvSensorStatus.setText(
                statusTextFor(currentBand)
        );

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

        return currentTheme == Theme.DARK
                ? R.drawable.ic_moon
                : R.drawable.ic_sun;
    }

    private String statusTextFor(Band band) {

        if (currentMode != Mode.AUTO) {

            return getString(
                    currentTheme == Theme.DARK
                            ? R.string.appearance_status_fixed_dark
                            : R.string.appearance_status_fixed_light
            );
        }

        if (band == Band.LOW) {
            return getString(
                    R.string.appearance_status_low
            );
        }

        if (band == Band.HIGH) {
            return getString(
                    R.string.appearance_status_high
            );
        }

        return getString(
                currentTheme == Theme.DARK
                        ? R.string.appearance_status_mid_dark
                        : R.string.appearance_status_mid_light
        );
    }

    private void paintGauge(Band band) {

        int activeColor = ContextCompat.getColor(
                requireContext(),
                R.color.appearance_gauge_active
        );

        int inactiveColor = ContextCompat.getColor(
                requireContext(),
                R.color.appearance_gauge_inactive
        );

        paintSegment(
                segmentLow,
                band == Band.LOW,
                activeColor,
                inactiveColor
        );

        paintSegment(
                segmentMid,
                band == Band.MID,
                activeColor,
                inactiveColor
        );

        paintSegment(
                segmentHigh,
                band == Band.HIGH,
                activeColor,
                inactiveColor
        );
    }

    private void paintSegment(
            View segment,
            boolean active,
            int activeColor,
            int inactiveColor) {

        GradientDrawable drawable = new GradientDrawable();

        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(dpToPx(4f));

        drawable.setColor(
                active ? activeColor : inactiveColor
        );

        segment.setBackground(drawable);
    }

    private void setOptionBackground(
            View option,
            boolean selected) {

        option.setBackgroundResource(
                selected
                        ? R.drawable.bg_appearance_option_selected
                        : R.drawable.bg_appearance_option
        );
    }

    private float dpToPx(float dp) {

        return dp * getResources()
                .getDisplayMetrics().density;
    }

    @Override
    public void onDestroyView() {

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }

        optionAuto = null;
        optionLight = null;
        optionDark = null;

        sensorCard = null;
        hysteresisNote = null;
        noSensorWarning = null;

        segmentLow = null;
        segmentMid = null;
        segmentHigh = null;

        rbAuto = null;
        rbLight = null;
        rbDark = null;

        tvAutoSubtitle = null;
        tvLuxValue = null;
        tvSensorStatus = null;


        sensorIcon = null;


        super.onDestroyView();
    }
}

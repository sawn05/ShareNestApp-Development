package com.example.sharecare.activities;

import android.app.DatePickerDialog;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharecare.R;
import com.example.sharecare.adapters.UserActivityAdapter;
import com.example.sharecare.models.UserActivityLog;
import com.example.sharecare.utils.ShakeDetector;
import com.example.sharecare.utils.UserActivityLogger;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class UserActivityLogActivity extends AppCompatActivity implements SensorEventListener {

    private RecyclerView recyclerActivityLogs;
    private TextView tvEmptyLogs;
    private TextView tvLogCountStatus;
    private EditText edtStartDate;
    private EditText edtEndDate;

    private UserActivityAdapter adapter;
    private FirebaseFirestore db;
    private ListenerRegistration logListener;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor lightSensor;
    private ShakeDetector shakeDetector;

    private final List<UserActivityLog> allLogsList = new ArrayList<>();
    private final List<UserActivityLog> filteredLogsList = new ArrayList<>();

    private Calendar startCalendar;
    private Calendar endCalendar;
    private int displayedCount = 3;
    private float lastLightLux = -1f;
    private long lastSensorTriggerMs = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_activity_log);

        db = FirebaseFirestore.getInstance();

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        }
        shakeDetector = new ShakeDetector();

        initViews();
        setupDatePickerInputs();
        setupRecyclerView();
        loadActivityLogs();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null) {
            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
            }
            if (lightSensor != null) {
                sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
            }
        }
    }

    @Override
    protected void onPause() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        super.onPause();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        long now = SystemClock.elapsedRealtime();

        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            if (event.values.length >= 3) {
                boolean isShake = shakeDetector.onAccelerometer(
                        event.values[0],
                        event.values[1],
                        event.values[2],
                        now
                );
                if (isShake) {
                    onSensorTriggered("Lắc thiết bị");
                }
            }
        } else if (event.sensor.getType() == Sensor.TYPE_LIGHT) {
            float lux = event.values[0];
            if (lastLightLux >= 0 && Math.abs(lux - lastLightLux) > 150f) {
                if (now - lastSensorTriggerMs > 2500) {
                    lastSensorTriggerMs = now;
                    onSensorTriggered("Cảm biến ánh sáng");
                }
            }
            lastLightLux = lux;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void onSensorTriggered(String source) {
        if (filteredLogsList.isEmpty()) {
            return;
        }

        if (displayedCount < filteredLogsList.size()) {
            displayedCount += 3;
            renderLogs();
            Toast.makeText(
                    this,
                    "⚡ " + source + ": Tải thêm 3 bản ghi ("
                            + Math.min(displayedCount, filteredLogsList.size())
                            + "/" + filteredLogsList.size() + ")",
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            Toast.makeText(
                    this,
                    "Đã hiển thị tất cả " + filteredLogsList.size() + " bản ghi",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void initViews() {
        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        recyclerActivityLogs = findViewById(R.id.recyclerActivityLogs);
        tvEmptyLogs = findViewById(R.id.tvEmptyLogs);
        tvLogCountStatus = findViewById(R.id.tvLogCountStatus);

        edtStartDate = findViewById(R.id.edtStartDate);
        edtEndDate = findViewById(R.id.edtEndDate);

        Button btnSearchFilter = findViewById(R.id.btnSearchFilter);
        Button btnResetFilter = findViewById(R.id.btnResetFilter);
        Button btnLoadMore3 = findViewById(R.id.btnLoadMore3);

        btnSearchFilter.setOnClickListener(v -> applyDateFilter());
        btnResetFilter.setOnClickListener(v -> resetDateFilter());
        btnLoadMore3.setOnClickListener(v -> onSensorTriggered("Nút bấm"));
    }

    private void setupDatePickerInputs() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        edtStartDate.setOnClickListener(v -> {
            Calendar calendar = startCalendar != null ? startCalendar : Calendar.getInstance();
            new DatePickerDialog(
                    UserActivityLogActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        startCalendar = Calendar.getInstance();
                        startCalendar.set(year, month, dayOfMonth, 0, 0, 0);
                        edtStartDate.setText(sdf.format(startCalendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        edtEndDate.setOnClickListener(v -> {
            Calendar calendar = endCalendar != null ? endCalendar : Calendar.getInstance();
            new DatePickerDialog(
                    UserActivityLogActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        endCalendar = Calendar.getInstance();
                        endCalendar.set(year, month, dayOfMonth, 23, 59, 59);
                        edtEndDate.setText(sdf.format(endCalendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            ).show();
        });
    }

    private void setupRecyclerView() {
        recyclerActivityLogs.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserActivityAdapter();
        recyclerActivityLogs.setAdapter(adapter);
    }

    private void loadActivityLogs() {
        logListener = db.collection("user_activities")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener((snapshot, error) -> {
                    if (isFinishing() || isDestroyed()) return;

                    allLogsList.clear();

                    if (snapshot != null && !snapshot.isEmpty()) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            UserActivityLog log = UserActivityLog.from(doc);
                            if (log != null) {
                                allLogsList.add(log);
                            }
                        }
                    }

                    if (allLogsList.isEmpty()) {
                        List<UserActivityLog> localCache = UserActivityLogger.getLocalLogsCache();
                        if (localCache != null && !localCache.isEmpty()) {
                            allLogsList.addAll(localCache);
                        }
                    }

                    applyDateFilter();
                });
    }

    private void applyDateFilter() {
        filteredLogsList.clear();

        long startMs = startCalendar != null ? startCalendar.getTimeInMillis() : 0;
        long endMs = endCalendar != null ? endCalendar.getTimeInMillis() : Long.MAX_VALUE;

        for (UserActivityLog log : allLogsList) {
            long logTime = log.getTimestamp() > 0
                    ? log.getTimestamp()
                    : (log.getCreatedAt() != null ? log.getCreatedAt().getTime() : 0);

            if (logTime >= startMs && logTime <= endMs) {
                filteredLogsList.add(log);
            }
        }

        displayedCount = 3;
        renderLogs();
    }

    private void resetDateFilter() {
        startCalendar = null;
        endCalendar = null;
        edtStartDate.setText("");
        edtEndDate.setText("");
        applyDateFilter();
    }

    private void renderLogs() {
        int totalFiltered = filteredLogsList.size();

        if (totalFiltered == 0) {
            adapter.submitList(new ArrayList<>());
            tvEmptyLogs.setVisibility(View.VISIBLE);
            recyclerActivityLogs.setVisibility(View.GONE);
            tvLogCountStatus.setText("Không tìm thấy bản ghi nào");
            return;
        }

        tvEmptyLogs.setVisibility(View.GONE);
        recyclerActivityLogs.setVisibility(View.VISIBLE);

        int endLimit = Math.min(displayedCount, totalFiltered);
        List<UserActivityLog> shownList = new ArrayList<>(filteredLogsList.subList(0, endLimit));

        adapter.submitList(shownList);

        tvLogCountStatus.setText(
                "Đang hiển thị " + endLimit + "/" + totalFiltered + " bản ghi • Lắc thiết bị để tải thêm 3 bản ghi"
        );
    }

    @Override
    protected void onDestroy() {
        if (logListener != null) {
            logListener.remove();
        }
        super.onDestroy();
    }
}

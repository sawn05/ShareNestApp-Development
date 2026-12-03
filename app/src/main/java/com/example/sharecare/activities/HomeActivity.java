package com.example.sharecare.activities;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharecare.R;
import com.example.sharecare.adapters.SharenestProductAdapter;
import com.example.sharecare.fragments.MyPostsFragment;
import com.example.sharecare.fragments.SearchFragment;
import com.example.sharecare.fragments.MyRequestsFragment;
import com.example.sharecare.fragments.SettingsFragment;
import com.example.sharecare.fragments.ProfileFragment;
import com.example.sharecare.fragments.NotificationFragment;
import com.example.sharecare.fragments.NotificationDetailFragment;
import com.example.sharecare.fragments.RequestDetailFragment;
import com.example.sharecare.fragments.ReceivedRequestsFragment;
import com.example.sharecare.models.SharenestProduct;
import com.example.sharecare.utils.BottomNavHelper;
import com.example.sharecare.utils.ShakeDetector;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import android.app.Activity;
import android.content.Intent;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
public class HomeActivity extends AppCompatActivity implements SensorEventListener {

    private static final int LOCATION_REQUEST = 101;
    private static final String TAG = "ShareNestHome";
    private static final long MIN_REFRESH_FEEDBACK_MS = 600L;

    private FirebaseFirestore firestore;
    private FusedLocationProviderClient locationClient;
    private ListenerRegistration productListener;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private ShakeDetector shakeDetector;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean refreshing;
    private boolean refreshCompletionScheduled;
    private long refreshStartedAt;
    private ObjectAnimator shakeIconAnimator;
    private final Runnable refreshCompletion = () -> {
        refreshing = false;
        refreshCompletionScheduled = false;
        setShakeUi(false);
    };

    private RecyclerView nearbyRecycler;
    private RecyclerView latestRecycler;
    private View shakeBanner;
    private ImageView shakeIcon;
    private TextView shakeBannerText;
    private View skeletonContainer;

    private SharenestProductAdapter nearbyAdapter;
    private SharenestProductAdapter latestAdapter;

    private ChipGroup categoryRow;
    private EditText searchInput;
    private TextView locationText;
    private TextView emptyText;
    private TextView nearbySubtitle;
    private static final String KEY_SELECTED_TAB = "selected_tab";

    private String currentSelectedTab = BottomNavHelper.TAB_HOME;
    private ActivityResultLauncher<Intent> locationPickerLauncher;
    private int selectedRadiusKm = 5;
    private final List<SharenestProduct> allProducts = new ArrayList<>();

    private String selectedCategory = "Tất cả";
    private Location currentLocation;
    private boolean userSelectedLocation = false;
    private final String[] categories = {
            "Tất cả",
            "Quần áo",
            "Đồ gia dụng",
            "Sách",
            "Đồ điện tử",
            "Thực phẩm",
            "Nội thất",
            "Khác"

    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_home);

        firestore = FirebaseFirestore.getInstance();

        locationClient =
                LocationServices.getFusedLocationProviderClient(this);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager == null
                ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        shakeDetector = new ShakeDetector();

        initViews();
        locationPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != Activity.RESULT_OK
                            || result.getData() == null) {
                        return;
                    }

                    Intent data = result.getData();

                    String address = data.getStringExtra("address");
                    double latitude = data.getDoubleExtra(
                            "latitude", Double.NaN
                    );
                    double longitude = data.getDoubleExtra(
                            "longitude", Double.NaN
                    );

                    if (Double.isNaN(latitude) ||
                            Double.isNaN(longitude)) {
                        return;
                    }

                    selectedRadiusKm = data.getIntExtra("radiusKm", 5);

                    Location selectedLocation =
                            new Location("selected");

                    selectedLocation.setLatitude(latitude);
                    selectedLocation.setLongitude(longitude);

                    currentLocation = selectedLocation;
                    userSelectedLocation = true;
                    locationText.setText(
                            address == null ? "Vị trí đã chọn" : address
                    );

                    filterProducts();
                }
        );
        setupRecyclerViews();
        setupCategories();
        setupSearch();
        setupNavigation(savedInstanceState);
        setupBackNavigation();

        loadProducts();
        requestLocation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accelerometer != null && sensorManager != null) {
            sensorManager.registerListener(
                    this,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }
    }

    @Override
    protected void onPause() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        stopShakeIconAnimation();
        super.onPause();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER
                || event.values.length < 3
                || refreshing) {
            return;
        }

        boolean shouldRefresh = shakeDetector.onAccelerometer(
                event.values[0],
                event.values[1],
                event.values[2],
                SystemClock.elapsedRealtime()
        );

        if (shouldRefresh) {
            refreshProducts();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void initViews() {

        nearbyRecycler = findViewById(R.id.nearbyRecycler);
        latestRecycler = findViewById(R.id.latestRecycler);
        shakeBanner = findViewById(R.id.shakeBanner);
        shakeIcon = findViewById(R.id.shakeIcon);
        shakeBannerText = findViewById(R.id.shakeBannerText);
        skeletonContainer = findViewById(R.id.skeletonContainer);

        categoryRow = findViewById(R.id.categoryRow);
        searchInput = findViewById(R.id.searchInput);

        locationText = findViewById(R.id.locationText);
        emptyText = findViewById(R.id.emptyText);
        nearbySubtitle = findViewById(R.id.nearbySubtitle);

        View locationHeader = findViewById(R.id.locationHeader);

        findViewById(R.id.btnAddProduct).setOnClickListener(v -> {
            Intent intent = new Intent(
                    HomeActivity.this,
                    AddProductActivity.class
            );
            startActivity(intent);
        });

        if (locationHeader != null) {
            locationHeader.setOnClickListener(v -> {
                Intent intent = new Intent(
                        HomeActivity.this,
                        SelectLocationActivity.class
                );
                locationPickerLauncher.launch(intent);
            });
        }

        if (nearbyRecycler == null || latestRecycler == null ||
                shakeBanner == null || shakeIcon == null ||
                shakeBannerText == null || skeletonContainer == null ||
                categoryRow == null || searchInput == null ||
                locationText == null || emptyText == null ||
                nearbySubtitle == null) {
            throw new IllegalStateException(
                    "activity_home.xml thiếu ID bắt buộc: nearbyRecycler, " +
                            "latestRecycler, shakeBanner, shakeIcon, shakeBannerText, " +
                            "skeletonContainer, categoryRow, searchInput, locationText, " +
                            "emptyText hoặc nearbySubtitle");
        }
    }

    // Cấu hình danh sách sản phẩm 2 cột
    private void setupRecyclerViews() {

        nearbyRecycler.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        latestRecycler.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        nearbyRecycler.setNestedScrollingEnabled(false);
        latestRecycler.setNestedScrollingEnabled(false);

        nearbyAdapter = new SharenestProductAdapter(
                SharenestProduct -> openProductDetail(SharenestProduct)
        );

        latestAdapter = new SharenestProductAdapter(
                SharenestProduct -> openProductDetail(SharenestProduct)
        );

        nearbyRecycler.setAdapter(nearbyAdapter);
        latestRecycler.setAdapter(latestAdapter);
    }

    // Tạo các nút danh mục

    // Tạo các nút danh mục
    private void setupCategories() {

        categoryRow.removeAllViews();

        // Chỉ cho phép chọn một danh mục
        categoryRow.setSingleSelection(true);
        categoryRow.setSelectionRequired(true);

        // Màu xanh chủ đạo
        int selectedColor = ContextCompat.getColor(
                this,
                R.color.brand_green_dark
        );

        // Màu nền khi chưa chọn
        int normalColor = ContextCompat.getColor(
                this,
                R.color.surface
        );

        // Màu chữ khi chưa chọn
        int normalTextColor = ContextCompat.getColor(
                this,
                R.color.text_primary
        );

        for (String categoryName : categories) {

            Chip chip = new Chip(
                    this,
                    null,
                    R.style.Widget_ShareCare_FilterChip
            );

            chip.setId(View.generateViewId());

            chip.setText(categoryName);
            chip.setTextSize(12);

            chip.setCheckable(true);
            chip.setClickable(true);

            // Không hiển thị dấu tích
            chip.setCheckedIconVisible(false);

            // Trạng thái được chọn và chưa được chọn
            int[][] states = new int[][]{
                    new int[]{android.R.attr.state_checked},
                    new int[]{}
            };

            // Thay đổi màu nền
            chip.setChipBackgroundColor(
                    new ColorStateList(
                            states,
                            new int[]{
                                    selectedColor,
                                    normalColor
                            }
                    )
            );

            // Thay đổi màu chữ
            chip.setTextColor(
                    new ColorStateList(
                            states,
                            new int[]{
                                    Color.WHITE,
                                    normalTextColor
                            }
                    )
            );

            // Thay đổi màu viền
            chip.setChipStrokeColor(
                    new ColorStateList(
                            states,
                            new int[]{
                                    selectedColor,
                                    Color.parseColor("#DDE3DF")
                            }
                    )
            );

            chip.setChipStrokeWidth(dp(1));

            categoryRow.addView(chip);

            // Chọn danh mục hiện tại
            chip.setChecked(
                    categoryName.equals(selectedCategory)
            );

            // Xử lý khi người dùng chọn danh mục
            chip.setOnClickListener(v -> {

                selectedCategory = categoryName;

                categoryRow.check(chip.getId());

                filterProducts();
            });
        }
    }


    // Tìm kiếm theo tên, danh mục, địa chỉ
    private void setupSearch() {

        searchInput.setFocusable(false);
        searchInput.setFocusableInTouchMode(false);
        searchInput.setClickable(true);

        searchInput.setOnClickListener(v -> {
            openTab("search");
        });
    }

    private void setupNavigation(Bundle savedInstanceState) {

        BottomNavHelper.attach(
                this,
                BottomNavHelper.TAB_HOME
        );

        if (savedInstanceState != null) {

            Fragment restoredFragment =
                    getSupportFragmentManager()
                            .findFragmentById(R.id.fragmentContainer);

            if (restoredFragment != null) {

                findViewById(R.id.homeContent)
                        .setVisibility(View.GONE);

                findViewById(R.id.fragmentContainer)
                        .setVisibility(View.VISIBLE);

                String restoredTab =
                        savedInstanceState.getString(KEY_SELECTED_TAB);

                updateSelectedTab(restoredTab);

                return;
            }

            showHomeContent();
            updateSelectedTab(BottomNavHelper.TAB_HOME);

            return;
        }

        String requestedTab =
                getIntent().getStringExtra("openTab");

        openTab(requestedTab);
    }
    private void showFragment(Fragment fragment) {

        findViewById(R.id.homeContent)
                .setVisibility(View.GONE);

        findViewById(R.id.fragmentContainer)
                .setVisibility(View.VISIBLE);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
    private void updateSelectedTab(String selectedTab) {

        currentSelectedTab = selectedTab;

        BottomNavHelper.highlight(this, selectedTab);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {

        outState.putString(
                KEY_SELECTED_TAB,
                currentSelectedTab
        );

        super.onSaveInstanceState(outState);
    }
    private void showHomeContent() {

        Fragment currentFragment =
                getSupportFragmentManager()
                        .findFragmentById(R.id.fragmentContainer);

        if (currentFragment != null) {

            getSupportFragmentManager()
                    .beginTransaction()
                    .remove(currentFragment)
                    .commit();
        }

        findViewById(R.id.fragmentContainer)
                .setVisibility(View.GONE);

        findViewById(R.id.homeContent)
                .setVisibility(View.VISIBLE);
    }
    // Đọc dữ liệu thật từ Firestore
    private void loadProducts() {

        if (!refreshing) {
            emptyText.setVisibility(View.VISIBLE);
            emptyText.setText("Đang tải vật phẩm...");
        }

        if (productListener != null) {
            productListener.remove();
        }

        productListener = firestore
                .collection("products")
                .orderBy(
                        "createdAt",
                        Query.Direction.DESCENDING
                )
                .addSnapshotListener((snapshot, error) -> {


                    if (error != null) {

                        finishRefresh();

                        emptyText.setVisibility(View.VISIBLE);

                        emptyText.setText(
                                "Không thể tải dữ liệu: "
                                        + error.getMessage()
                        );

                        return;
                    }

                    allProducts.clear();

                    if (snapshot != null) {

                        for (DocumentSnapshot document
                                : snapshot.getDocuments()) {

                            try {
                                SharenestProduct SharenestProduct = com.example.sharecare.models.SharenestProduct.from(document);
                                if (SharenestProduct != null) {
                                    allProducts.add(SharenestProduct);
                                }
                            } catch (RuntimeException e) {
                                Log.e(TAG, "Dữ liệu products/" + document.getId()
                                        + " không hợp lệ", e);
                            }
                        }
                    }

                    filterProducts();
                    finishRefresh();

                });
    }

    private void refreshProducts() {
        if (refreshing) {
            return;
        }

        refreshing = true;
        refreshCompletionScheduled = false;
        refreshStartedAt = SystemClock.elapsedRealtime();
        setShakeUi(true);
        loadProducts();
        requestLocation();
    }

    private void finishRefresh() {
        if (!refreshing || refreshCompletionScheduled) {
            return;
        }

        refreshCompletionScheduled = true;
        long elapsed = SystemClock.elapsedRealtime() - refreshStartedAt;
        long remaining = Math.max(0, MIN_REFRESH_FEEDBACK_MS - elapsed);
        mainHandler.postDelayed(refreshCompletion, remaining);
    }

    private void setShakeUi(boolean isRefreshing) {
        if (isRefreshing) {
            shakeBannerText.setText(R.string.shake_refreshing);
            shakeIcon.setImageResource(R.drawable.ic_refresh);
            shakeIcon.setColorFilter(ContextCompat.getColor(
                    this, R.color.green_dark));
            startShakeIconAnimation();
            nearbyRecycler.setVisibility(View.GONE);
            latestRecycler.setVisibility(View.GONE);
            skeletonContainer.setVisibility(View.VISIBLE);
            emptyText.setVisibility(View.GONE);
            return;
        }

        shakeBannerText.setText(R.string.shake_refresh_hint);
        shakeIcon.setImageResource(R.drawable.ic_shake_phone);
        shakeIcon.clearColorFilter();
        stopShakeIconAnimation();
        nearbyRecycler.setVisibility(View.VISIBLE);
        latestRecycler.setVisibility(View.VISIBLE);
        skeletonContainer.setVisibility(View.GONE);
    }

    private void startShakeIconAnimation() {
        stopShakeIconAnimation();
        shakeIconAnimator = ObjectAnimator.ofFloat(
                shakeIcon, "rotation", 0f, 360f);
        shakeIconAnimator.setDuration(900L);
        shakeIconAnimator.setInterpolator(new LinearInterpolator());
        shakeIconAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        shakeIconAnimator.start();
    }

    private void stopShakeIconAnimation() {
        if (shakeIconAnimator != null) {
            shakeIconAnimator.cancel();
            shakeIconAnimator = null;
        }
        shakeIcon.setRotation(0f);
    }

    // Lọc theo danh mục và từ khóa
    private void filterProducts() {

        String keyword = normalize(
                searchInput.getText().toString()
        );

        List<SharenestProduct> filtered = new ArrayList<>();

        for (SharenestProduct SharenestProduct : allProducts) {

            if (!selectedCategory.equals("Tất cả")) {

                if (SharenestProduct.category == null ||
                        !selectedCategory.equalsIgnoreCase(
                                SharenestProduct.category
                        )) {
                    continue;
                }
            }

            String name = SharenestProduct.name == null
                    ? "" : SharenestProduct.name;

            String category = SharenestProduct.category == null
                    ? "" : SharenestProduct.category;

            String address = SharenestProduct.address == null
                    ? "" : SharenestProduct.address;

            String searchable = normalize(
                    name + " " + category + " " + address
            );

            if (!keyword.isEmpty() &&
                    !searchable.contains(keyword)) {
                continue;
            }

            calculateDistance(SharenestProduct);

//            if (currentLocation != null) {
//                if (SharenestProduct.distanceKm < 0
//                        || SharenestProduct.distanceKm > selectedRadiusKm) {
//                    continue;
//                }
//            }

            filtered.add(SharenestProduct);
        }

        showProducts(filtered);
    }

    // Tính khoảng cách GPS
    private void calculateDistance(SharenestProduct SharenestProduct) {

        SharenestProduct.distanceKm = -1;

        if (currentLocation == null) {
            return;
        }

        if (SharenestProduct.latitude == 0 ||
                SharenestProduct.longitude == 0) {
            return;
        }

        float[] results = new float[1];

        Location.distanceBetween(
                currentLocation.getLatitude(),
                currentLocation.getLongitude(),
                SharenestProduct.latitude,
                SharenestProduct.longitude,
                results
        );

        SharenestProduct.distanceKm = results[0] / 1000.0;
    }

    // Hiển thị Gần bạn và Mới đăng
    private void showProducts(List<SharenestProduct> filtered) {

        List<SharenestProduct> nearbyProducts =
                new ArrayList<>(filtered);

        if (currentLocation != null) {

            Collections.sort(
                    nearbyProducts,
                    (a, b) -> {

                        double distanceA =
                                a.distanceKm < 0
                                        ? Double.MAX_VALUE
                                        : a.distanceKm;

                        double distanceB =
                                b.distanceKm < 0
                                        ? Double.MAX_VALUE
                                        : b.distanceKm;

                        return Double.compare(
                                distanceA,
                                distanceB
                        );
                    }
            );

            nearbySubtitle.setText(
                    "Theo khoảng cách GPS"
            );

        } else {

            nearbySubtitle.setText(
                    "Bật vị trí để xem vật phẩm gần bạn"
            );
        }

        List<SharenestProduct> nearbyDisplay =
                new ArrayList<>(
                        nearbyProducts.subList(
                                0,
                                Math.min(
                                        4,
                                        nearbyProducts.size()
                                )
                        )
                );

        nearbyAdapter.submit(nearbyDisplay);
        latestAdapter.submit(filtered);

        if (filtered.isEmpty()) {

            emptyText.setVisibility(View.VISIBLE);

            emptyText.setText(
                    "Chưa có vật phẩm phù hợp"
            );

        } else {

            emptyText.setVisibility(View.GONE);
        }
    }

    // Chuẩn hóa tiếng Việt để tìm kiếm không dấu
    private String normalize(String value) {

        String result = Normalizer.normalize(
                value.toLowerCase(Locale.ROOT),
                Normalizer.Form.NFD
        );

        return result
                .replaceAll("\\p{M}+", "")
                .trim();
    }

    // Yêu cầu quyền truy cập vị trí
    private void requestLocation() {

        boolean finePermission =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!finePermission && !coarsePermission) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_REQUEST
            );

            return;
        }


        try {
            if (locationClient == null) {
                locationClient =
                        LocationServices.getFusedLocationProviderClient(this);
            }

            if (ActivityCompat.checkSelfPermission(this,
                    Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED &&
                    ActivityCompat.checkSelfPermission(this,
                            Manifest.permission.ACCESS_COARSE_LOCATION)
                            != PackageManager.PERMISSION_GRANTED) {
                locationText.setText("Chưa cấp quyền vị trí");
                return;
            }

            locationClient.getLastLocation()
                    .addOnSuccessListener(location -> {

                        if (location != null && !userSelectedLocation) {
                            currentLocation = location;
                            locationText.setText("Vị trí hiện tại");

                            // Tính lại khoảng cách của các sản phẩm
                            filterProducts();

                        } else {
                            locationText.setText(
                                    "Chưa xác định được vị trí"
                            );
                        }
                    })
                    .addOnFailureListener(e -> {
                        locationText.setText("Không lấy được GPS");
                        Toast.makeText(
                                this,
                                "Lỗi GPS: " + e.getMessage(),
                                Toast.LENGTH_SHORT
                        ).show();
                    });

        } catch (SecurityException e) {
            Toast.makeText(
                    this,
                    "Ứng dụng chưa có quyền truy cập vị trí",
                    Toast.LENGTH_SHORT
            ).show();
        }

    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == LOCATION_REQUEST) {

            for (int result : grantResults) {

                if (result ==
                        PackageManager.PERMISSION_GRANTED) {

                    requestLocation();
                    return;
                }
            }

            locationText.setText(
                    "Chưa cấp quyền vị trí"
            );
        }
    }


    public void openTab(String tab) {

        if ("search".equals(tab)) {

            showFragment(new SearchFragment());
            updateSelectedTab(BottomNavHelper.TAB_HOME);

        } else if (BottomNavHelper.TAB_REQUESTS.equals(tab)) {

            showFragment(new MyRequestsFragment());
            updateSelectedTab(BottomNavHelper.TAB_REQUESTS);

        } else if (BottomNavHelper.TAB_POSTS.equals(tab)) {

            showFragment(new MyPostsFragment());
            updateSelectedTab(BottomNavHelper.TAB_POSTS);

        } else if (BottomNavHelper.TAB_PROFILE.equals(tab)) {

            showFragment(new ProfileFragment());

            updateSelectedTab(BottomNavHelper.TAB_PROFILE);


        } else if (BottomNavHelper.TAB_NOTIFICATIONS.equals(tab)) {

            showFragment(new NotificationFragment());
            updateSelectedTab(null);

        } else {

            showHomeContent();
            updateSelectedTab(BottomNavHelper.TAB_HOME);
        }
    }
    public void openNotificationDetail(String notificationId) {

        if (notificationId == null || notificationId.isEmpty()) {
            return;
        }

        showFragment(
                NotificationDetailFragment.newInstance(
                        notificationId
                )
        );

        updateSelectedTab(null);
    }
    public void openAppearanceSettings() {

        showFragment(new SettingsFragment());

        updateSelectedTab(BottomNavHelper.TAB_PROFILE);
    }
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openTab(intent.getStringExtra("openTab"));
    }

    private void openProductDetail(SharenestProduct sharenestProduct) {
        Intent intent = new Intent(
                HomeActivity.this,
                SharenestProductDetailActivity.class
        );
        intent.putExtra("productId", sharenestProduct.id);
        startActivity(intent);
    }

    private int dp(int value) {

        return (int) (
                value *
                        getResources()
                                .getDisplayMetrics()
                                .density + 0.5f
        );
    }

    public void openRequestDetail(String requestId) {

        openRequestDetail(
                requestId,
                "requests",
                null
        );
    }

    public void openCancelledRequests() {

        showFragment(
                MyRequestsFragment.newInstance(3)
        );

        updateSelectedTab(
                BottomNavHelper.TAB_REQUESTS
        );
    }

    public void openRequestDetail(
            String requestId,
            String source,
            String notificationId) {

        if (requestId == null || requestId.isEmpty()) {
            return;
        }

        showFragment(
                RequestDetailFragment.newInstance(
                        requestId,
                        source,
                        notificationId
                )
        );

        updateSelectedTab(
                "notification".equals(source)
                        ? null
                        : BottomNavHelper.TAB_REQUESTS
        );
    }
    public void openReceivedRequests() {

        showFragment(
                new ReceivedRequestsFragment()
        );

        updateSelectedTab(
                BottomNavHelper.TAB_REQUESTS
        );
    }
    private void setupBackNavigation() {

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {

                        Fragment currentFragment =
                                getSupportFragmentManager()
                                        .findFragmentById(
                                                R.id.fragmentContainer
                                        );

                        if (currentFragment != null) {

                            openTab(BottomNavHelper.TAB_HOME);

                        } else {

                            setEnabled(false);

                            getOnBackPressedDispatcher()
                                    .onBackPressed();

                            setEnabled(true);
                        }
                    }
                }
        );
    }
    @Override
    protected void onDestroy() {

        mainHandler.removeCallbacks(refreshCompletion);

        if (productListener != null) {
            productListener.remove();
        }

        super.onDestroy();
    }
}

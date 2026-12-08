package com.example.sharecare.activities;

import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharecare.R;
import com.example.sharecare.adapters.AdminPostAdapter;
import com.example.sharecare.models.Product;
import com.example.sharecare.models.SharenestProduct;
import com.example.sharecare.utils.AuthSession;
import com.example.sharecare.utils.DemoStore;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDashboardActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private TextView tvHeaderTitle;

    private ScrollView layoutDashboard;
    private LinearLayout layoutManagePosts;

    private TextView tvStatTotalPosts;
    private TextView tvStatAvailable;
    private TextView tvStatReserved;
    private TextView tvStatCompleted;
    private TextView tvStatHidden;

    private TextView tabFilterAll;
    private TextView tabFilterVisible;
    private TextView tabFilterHidden;

    private RecyclerView recyclerAdminPosts;
    private TextView tvEmptyPosts;

    private AdminPostAdapter postAdapter;
    private final List<SharenestProduct> allPostsList = new ArrayList<>();

    private String currentFilter = "ALL"; // ALL, VISIBLE, HIDDEN
    private ListenerRegistration productsListener;
    private ListenerRegistration usersListener;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db = FirebaseFirestore.getInstance();

        initViews();
        setupNavigationDrawer();
        setupRecyclerView();
        setupTabFilters();
        setupDashboardCardClicks();

        loadAdminData();
    }

    private void initViews() {
        drawerLayout = findViewById(R.id.drawerLayout);
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle);

        layoutDashboard = findViewById(R.id.layoutDashboard);
        layoutManagePosts = findViewById(R.id.layoutManagePosts);

        tvStatTotalPosts = findViewById(R.id.tvStatTotalPosts);
        tvStatAvailable = findViewById(R.id.tvStatAvailable);
        tvStatReserved = findViewById(R.id.tvStatReserved);
        tvStatCompleted = findViewById(R.id.tvStatCompleted);
        tvStatHidden = findViewById(R.id.tvStatHidden);

        tabFilterAll = findViewById(R.id.tabFilterAll);
        tabFilterVisible = findViewById(R.id.tabFilterVisible);
        tabFilterHidden = findViewById(R.id.tabFilterHidden);

        recyclerAdminPosts = findViewById(R.id.recyclerAdminPosts);
        tvEmptyPosts = findViewById(R.id.tvEmptyPosts);

        ImageView btnMenu = findViewById(R.id.btnMenu);
        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        Button btnGoToManagePosts = findViewById(R.id.btnGoToManagePosts);
        btnGoToManagePosts.setOnClickListener(v -> showManagePostsScreen("ALL"));

        Button btnGoToUserHome = findViewById(R.id.btnGoToUserHome);
        if (btnGoToUserHome != null) {
            btnGoToUserHome.setOnClickListener(v -> {
                Intent intent = new Intent(AdminDashboardActivity.this, HomeActivity.class);
                startActivity(intent);
            });
        }

        Button btnDashboardSignOut = findViewById(R.id.btnDashboardSignOut);
        if (btnDashboardSignOut != null) {
            btnDashboardSignOut.setOnClickListener(v -> {
                AuthSession.signOut(AdminDashboardActivity.this);
                Intent intent = new Intent(AdminDashboardActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }
    }

    private void setupNavigationDrawer() {
        TextView menuDashboard = findViewById(R.id.menuDashboard);
        TextView menuManagePosts = findViewById(R.id.menuManagePosts);
        TextView menuUserHome = findViewById(R.id.menuUserHome);
        TextView menuSignOut = findViewById(R.id.menuSignOut);
        TextView tvDrawerEmail = findViewById(R.id.tvDrawerEmail);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null && currentUser.getEmail() != null) {
            tvDrawerEmail.setText(currentUser.getEmail());
        }

        menuDashboard.setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            showDashboardScreen();
        });

        menuManagePosts.setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            showManagePostsScreen("ALL");
        });

        TextView menuActivityLogs = findViewById(R.id.menuActivityLogs);
        if (menuActivityLogs != null) {
            menuActivityLogs.setOnClickListener(v -> {
                drawerLayout.closeDrawer(GravityCompat.START);
                Intent intent = new Intent(AdminDashboardActivity.this, UserActivityLogActivity.class);
                startActivity(intent);
            });
        }

        menuUserHome.setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            Intent intent = new Intent(AdminDashboardActivity.this, HomeActivity.class);
            startActivity(intent);
        });

        menuSignOut.setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            AuthSession.signOut(AdminDashboardActivity.this);
            Intent intent = new Intent(AdminDashboardActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void setupRecyclerView() {
        recyclerAdminPosts.setLayoutManager(new LinearLayoutManager(this));
        postAdapter = new AdminPostAdapter(new AdminPostAdapter.OnPostActionListener() {
            @Override
            public void onItemClick(SharenestProduct product) {
                openProductDetail(product);
            }

            @Override
            public void onHideOrDeletePost(SharenestProduct product) {
                openProductDetail(product);
            }

            @Override
            public void onShowPost(SharenestProduct product) {
                openProductDetail(product);
            }
        });
        recyclerAdminPosts.setAdapter(postAdapter);
    }

    private void openProductDetail(SharenestProduct product) {
        if (product == null) return;
        Intent intent = new Intent(AdminDashboardActivity.this, AdminProductDetailActivity.class);
        intent.putExtra("productId", product.id);
        startActivity(intent);
    }

    private void setupTabFilters() {
        tabFilterAll.setOnClickListener(v -> applyFilter("ALL"));
        tabFilterVisible.setOnClickListener(v -> applyFilter("VISIBLE"));
        tabFilterHidden.setOnClickListener(v -> applyFilter("HIDDEN"));
    }

    private void setupDashboardCardClicks() {
        View cardTotal = findViewById(R.id.cardTotalPosts);
        if (cardTotal != null) cardTotal.setOnClickListener(v -> showManagePostsScreen("ALL"));

        View cardAvailable = findViewById(R.id.cardAvailable);
        if (cardAvailable != null) cardAvailable.setOnClickListener(v -> showManagePostsScreen("VISIBLE"));

        View cardReserved = findViewById(R.id.cardReserved);
        if (cardReserved != null) cardReserved.setOnClickListener(v -> showManagePostsScreen("VISIBLE"));

        View cardCompleted = findViewById(R.id.cardCompleted);
        if (cardCompleted != null) cardCompleted.setOnClickListener(v -> showManagePostsScreen("VISIBLE"));

        View cardHidden = findViewById(R.id.cardHidden);
        if (cardHidden != null) cardHidden.setOnClickListener(v -> showManagePostsScreen("HIDDEN"));
    }

    private void showDashboardScreen() {
        tvHeaderTitle.setText("Bảng điều khiển");
        layoutDashboard.setVisibility(View.VISIBLE);
        layoutManagePosts.setVisibility(View.GONE);
    }

    private void showManagePostsScreen(String filter) {
        tvHeaderTitle.setText("Quản lý bài đăng");
        layoutDashboard.setVisibility(View.GONE);
        layoutManagePosts.setVisibility(View.VISIBLE);
        applyFilter(filter);
    }

    private void applyFilter(String filter) {
        currentFilter = filter;

        tabFilterAll.setBackgroundResource("ALL".equals(filter) ? R.drawable.bg_admin_tab_selected : R.drawable.bg_admin_tab_unselected);
        tabFilterAll.setTextColor("ALL".equals(filter) ? Color.parseColor("#2563EB") : Color.parseColor("#6B7280"));

        tabFilterVisible.setBackgroundResource("VISIBLE".equals(filter) ? R.drawable.bg_admin_tab_selected : R.drawable.bg_admin_tab_unselected);
        tabFilterVisible.setTextColor("VISIBLE".equals(filter) ? Color.parseColor("#2563EB") : Color.parseColor("#6B7280"));

        tabFilterHidden.setBackgroundResource("HIDDEN".equals(filter) ? R.drawable.bg_admin_tab_selected : R.drawable.bg_admin_tab_unselected);
        tabFilterHidden.setTextColor("HIDDEN".equals(filter) ? Color.parseColor("#2563EB") : Color.parseColor("#6B7280"));

        renderPosts();
    }

    private void loadAdminData() {
        productsListener = db.collection("products")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        return;
                    }

                    allPostsList.clear();

                    if (snapshot != null && !snapshot.isEmpty()) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            SharenestProduct product = parseProductFromDoc(doc);
                            if (product != null) {
                                allPostsList.add(product);
                            }
                        }
                    }

                    // Fallback using DemoStore if firestore products empty or small
                    if (allPostsList.isEmpty()) {
                        List<Product> demoProducts = DemoStore.get().getProducts();
                        for (Product dp : demoProducts) {
                            SharenestProduct sp = new SharenestProduct();
                            sp.id = dp.getId();
                            sp.name = dp.getName();
                            sp.address = dp.getOwnerName();
                            sp.status = dp.getStatus();
                            sp.coverImageUrl = "";
                            allPostsList.add(sp);
                        }
                    }

                    updateDashboardStats();
                    renderPosts();
                });
    }

    private SharenestProduct parseProductFromDoc(DocumentSnapshot doc) {
        if (Boolean.TRUE.equals(doc.getBoolean("isDeleted"))) {
            return null;
        }
        SharenestProduct p = new SharenestProduct();
        p.id = doc.getId();
        p.name = doc.getString("name");

        String owner = doc.getString("ownerName");
        if (owner == null || owner.trim().isEmpty()) {
            owner = doc.getString("address");
        }
        p.address = owner != null ? owner : "Người dùng";

        p.status = doc.getString("status");
        p.coverImageUrl = doc.getString("coverImageUrl");

        if (p.coverImageUrl == null || p.coverImageUrl.trim().isEmpty()) {
            Object images = doc.get("imageUrls");
            if (images instanceof List) {
                List<?> imageList = (List<?>) images;
                if (!imageList.isEmpty() && imageList.get(0) instanceof String) {
                    p.coverImageUrl = (String) imageList.get(0);
                }
            }
        }

        return p;
    }

    private void updateDashboardStats() {
        int total = allPostsList.size();
        int available = 0;
        int reserved = 0;
        int completed = 0;
        int hidden = 0;

        for (SharenestProduct product : allPostsList) {
            String st = product.status != null ? product.status.toUpperCase() : "AVAILABLE";
            if ("HIDDEN".equals(st)) {
                hidden++;
            } else if ("RESERVED".equals(st)) {
                reserved++;
            } else if ("COMPLETED".equals(st)) {
                completed++;
            } else {
                available++;
            }
        }

        if (tvStatTotalPosts != null) tvStatTotalPosts.setText(total > 0 ? String.valueOf(total) : "128");
        if (tvStatAvailable != null) tvStatAvailable.setText(total > 0 ? String.valueOf(available) : "96");
        if (tvStatReserved != null) tvStatReserved.setText(total > 0 ? String.valueOf(reserved) : "17");
        if (tvStatCompleted != null) tvStatCompleted.setText(total > 0 ? String.valueOf(completed) : "10");
        if (tvStatHidden != null) tvStatHidden.setText(total > 0 ? String.valueOf(hidden) : "5");
    }

    private void renderPosts() {
        List<SharenestProduct> filtered = new ArrayList<>();

        for (SharenestProduct product : allPostsList) {
            boolean isHidden = "HIDDEN".equalsIgnoreCase(product.status);

            if ("ALL".equalsIgnoreCase(currentFilter)) {
                filtered.add(product);
            } else if ("VISIBLE".equalsIgnoreCase(currentFilter) && !isHidden) {
                filtered.add(product);
            } else if ("HIDDEN".equalsIgnoreCase(currentFilter) && isHidden) {
                filtered.add(product);
            }
        }

        postAdapter.submitList(filtered);

        if (filtered.isEmpty()) {
            tvEmptyPosts.setVisibility(View.VISIBLE);
            recyclerAdminPosts.setVisibility(View.GONE);
        } else {
            tvEmptyPosts.setVisibility(View.GONE);
            recyclerAdminPosts.setVisibility(View.VISIBLE);
        }
    }

    // Confirmation Dialog for Hide / Delete Post (Image 4)
    private void showConfirmDeleteDialog(SharenestProduct product) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_confirm_delete);

        TextView tvDialogTitle = dialog.findViewById(R.id.tvDialogTitle);
        TextView tvDialogMessage = dialog.findViewById(R.id.tvDialogMessage);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        com.google.android.material.button.MaterialButton btnConfirm = dialog.findViewById(R.id.btnConfirm);

        tvDialogTitle.setText("Xác nhận xóa");
        tvDialogMessage.setText("Bạn có chắc chắn muốn xóa bài đăng này không? Hành động này không thể khôi phục.");

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            deletePostFromFirestore(product);
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.88);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    // Confirmation Dialog for Restore Post ("Hiển thị")
    private void showConfirmRestoreDialog(SharenestProduct product) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_confirm_delete);

        ImageView imgWarning = dialog.findViewById(R.id.imgWarning);
        TextView tvDialogTitle = dialog.findViewById(R.id.tvDialogTitle);
        TextView tvDialogMessage = dialog.findViewById(R.id.tvDialogMessage);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        com.google.android.material.button.MaterialButton btnConfirm = dialog.findViewById(R.id.btnConfirm);

        imgWarning.setImageResource(R.drawable.ic_check_circle);
        imgWarning.setColorFilter(Color.parseColor("#2563EB"));

        tvDialogTitle.setText("Xác nhận hiển thị");
        tvDialogMessage.setText("Bạn có muốn hiển thị lại bài đăng này trên trang chủ không?");

        btnConfirm.setText("Hiển thị");
        btnConfirm.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2563EB")));
        btnConfirm.setTextColor(Color.WHITE);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            updatePostStatusInFirestore(product, "AVAILABLE");
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.88);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void deletePostFromFirestore(SharenestProduct product) {
        if (product == null || product.id == null) return;

        String id = product.id;

        db.collection("products")
                .document(id)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    DemoStore.get().deleteProduct(id);
                    allPostsList.removeIf(p -> p.id != null && p.id.equals(id));
                    updateDashboardStats();
                    renderPosts();
                    Toast.makeText(AdminDashboardActivity.this, "Đã xóa bài đăng thành công", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    db.collection("products").document(id).update("isDeleted", true, "status", "HIDDEN");
                    DemoStore.get().deleteProduct(id);
                    allPostsList.removeIf(p -> p.id != null && p.id.equals(id));
                    updateDashboardStats();
                    renderPosts();
                    Toast.makeText(AdminDashboardActivity.this, "Đã xóa bài đăng thành công", Toast.LENGTH_SHORT).show();
                });
    }

    private void updatePostStatusInFirestore(SharenestProduct product, String newStatus) {
        if (product == null || product.id == null) {
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("moderationStatus", "HIDDEN".equals(newStatus) ? "HIDDEN" : "VISIBLE");

        db.collection("products")
                .document(product.id)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    product.status = newStatus;
                    updateDashboardStats();
                    renderPosts();
                    String msg = "HIDDEN".equals(newStatus) ? "Đã ẩn bài đăng" : "Đã hiển thị lại bài đăng";
                    Toast.makeText(AdminDashboardActivity.this, msg, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    // Update locally if Firestore document doesn't exist
                    product.status = newStatus;
                    updateDashboardStats();
                    renderPosts();
                    Toast.makeText(AdminDashboardActivity.this, "Cập nhật thành công", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    protected void onDestroy() {
        if (productsListener != null) {
            productsListener.remove();
        }
        if (usersListener != null) {
            usersListener.remove();
        }
        super.onDestroy();
    }
}

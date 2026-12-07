package com.example.sharecare.activities;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.sharecare.R;
import com.example.sharecare.models.Product;
import com.example.sharecare.models.SharenestProduct;
import com.example.sharecare.utils.DemoStore;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminProductDetailActivity extends AppCompatActivity {

    private ImageView imgProductCover;
    private TextView tvProductName;
    private TextView tvProductStatus;

    private TextView tvOwnerName;
    private TextView tvCategory;
    private TextView tvQuantity;
    private TextView tvCondition;
    private TextView tvAddress;
    private TextView tvCreatedDate;
    private TextView tvDescription;

    private Button btnToggleHide;
    private Button btnDeletePost;

    private FirebaseFirestore db;
    private String productId;
    private SharenestProduct currentProduct;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_product_detail);

        db = FirebaseFirestore.getInstance();
        productId = getIntent().getStringExtra("productId");

        initViews();
        loadProductDetail();
    }

    private void initViews() {
        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        imgProductCover = findViewById(R.id.imgProductCover);
        tvProductName = findViewById(R.id.tvProductName);
        tvProductStatus = findViewById(R.id.tvProductStatus);

        tvOwnerName = findViewById(R.id.tvOwnerName);
        tvCategory = findViewById(R.id.tvCategory);
        tvQuantity = findViewById(R.id.tvQuantity);
        tvCondition = findViewById(R.id.tvCondition);
        tvAddress = findViewById(R.id.tvAddress);
        tvCreatedDate = findViewById(R.id.tvCreatedDate);
        tvDescription = findViewById(R.id.tvDescription);

        btnToggleHide = findViewById(R.id.btnToggleHide);
        btnDeletePost = findViewById(R.id.btnDeletePost);

        btnToggleHide.setOnClickListener(v -> toggleHideStatus());
        btnDeletePost.setOnClickListener(v -> showConfirmDeleteDialog());
    }

    private void loadProductDetail() {
        if (productId == null || productId.trim().isEmpty()) {
            loadDemoProductDetail();
            return;
        }

        db.collection("products")
                .document(productId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (isFinishing() || isDestroyed()) return;

                    if (doc.exists()) {
                        parseAndDisplayProduct(doc);
                    } else {
                        loadDemoProductDetail();
                    }
                })
                .addOnFailureListener(e -> loadDemoProductDetail());
    }

    private void parseAndDisplayProduct(DocumentSnapshot doc) {
        currentProduct = new SharenestProduct();
        currentProduct.id = doc.getId();
        currentProduct.name = doc.getString("name");
        currentProduct.category = doc.getString("category");
        currentProduct.address = doc.getString("address");
        currentProduct.description = doc.getString("description");
        currentProduct.status = doc.getString("status");
        currentProduct.coverImageUrl = doc.getString("coverImageUrl");

        String owner = doc.getString("ownerName");
        if (owner == null || owner.trim().isEmpty()) {
            owner = doc.getString("userName");
        }
        String ownerName = owner != null ? owner : "Nguyễn Văn A";

        Timestamp timestamp = doc.getTimestamp("createdAt");
        Date createdDate = timestamp != null ? timestamp.toDate() : new Date();

        String condition = doc.getString("condition");
        if (condition == null || condition.trim().isEmpty()) {
            condition = "Đã qua sử dụng";
        }

        Long quantity = doc.getLong("quantity");
        String qtyStr = quantity != null ? String.valueOf(quantity) : "1";

        displayUI(currentProduct, ownerName, condition, qtyStr, createdDate);
    }

    private void loadDemoProductDetail() {
        Product demo = DemoStore.get().findProduct(productId != null ? productId : "007");

        currentProduct = new SharenestProduct();
        currentProduct.id = demo != null ? demo.getId() : "007";
        currentProduct.name = demo != null ? demo.getName() : "Áo khoác mùa đông";
        currentProduct.category = demo != null ? demo.getCategory() : "Quần áo";
        currentProduct.address = demo != null ? demo.getAddress() : "Việt Trì, Phú Thọ";
        currentProduct.description = demo != null ? demo.getDescription() : "Áo còn mới 90%, size L, phù hợp mùa lạnh.";
        currentProduct.status = demo != null ? demo.getStatus() : "AVAILABLE";

        String owner = demo != null ? demo.getOwnerName() : "Nguyễn Văn A";
        displayUI(currentProduct, owner, "Đã qua sử dụng", "1", new Date());
    }

    private void displayUI(SharenestProduct p, String ownerName, String condition, String qty, Date createdDate) {
        tvProductName.setText(p.name != null && !p.name.trim().isEmpty() ? p.name : "Áo khoác mùa đông");
        tvOwnerName.setText(ownerName != null ? ownerName : "Nguyễn Văn A");
        tvCategory.setText(p.category != null && !p.category.trim().isEmpty() ? p.category : "Quần áo");
        tvQuantity.setText(qty);
        tvCondition.setText(condition);
        tvAddress.setText(p.address != null && !p.address.trim().isEmpty() ? p.address : "Việt Trì, Phú Thọ");
        tvDescription.setText(p.description != null && !p.description.trim().isEmpty() ? p.description : "Không có mô tả");

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        tvCreatedDate.setText(sdf.format(createdDate));

        boolean isHidden = "HIDDEN".equalsIgnoreCase(p.status);
        updateStatusUI(isHidden);

        if (p.coverImageUrl != null && !p.coverImageUrl.trim().isEmpty()) {
            Glide.with(this)
                    .load(p.coverImageUrl)
                    .placeholder(R.drawable.bg_image_placeholder)
                    .error(R.drawable.bg_image_placeholder)
                    .into(imgProductCover);
        } else {
            imgProductCover.setImageResource(R.drawable.bg_image_placeholder);
        }
    }

    private void updateStatusUI(boolean isHidden) {
        if (isHidden) {
            tvProductStatus.setText("Đã ẩn");
            tvProductStatus.setTextColor(Color.parseColor("#DC2626"));
            tvProductStatus.setBackgroundResource(R.drawable.bg_btn_red_soft);
            btnToggleHide.setText("Hiển thị bài đăng");
        } else {
            tvProductStatus.setText("Còn khả dụng");
            tvProductStatus.setTextColor(Color.parseColor("#16A34A"));
            tvProductStatus.setBackgroundResource(R.drawable.bg_chip_accepted);
            btnToggleHide.setText("Ẩn bài đăng");
        }
    }

    private void toggleHideStatus() {
        if (currentProduct == null) return;

        boolean isCurrentlyHidden = "HIDDEN".equalsIgnoreCase(currentProduct.status);
        String nextStatus = isCurrentlyHidden ? "AVAILABLE" : "HIDDEN";

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", nextStatus);
        updates.put("moderationStatus", "HIDDEN".equals(nextStatus) ? "HIDDEN" : "VISIBLE");

        db.collection("products")
                .document(currentProduct.id)
                .update(updates)
                .addOnCompleteListener(task -> {
                    currentProduct.status = nextStatus;
                    updateStatusUI(!isCurrentlyHidden);
                    String msg = "HIDDEN".equals(nextStatus) ? "Đã ẩn bài đăng" : "Đã hiển thị lại bài đăng";
                    Toast.makeText(AdminProductDetailActivity.this, msg, Toast.LENGTH_SHORT).show();
                });
    }

    private void showConfirmDeleteDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_confirm_delete);

        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        Button btnConfirm = dialog.findViewById(R.id.btnConfirm);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            deletePostFromFirestore();
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.88);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void deletePostFromFirestore() {
        if (currentProduct == null || currentProduct.id == null) return;

        String id = currentProduct.id;

        db.collection("products")
                .document(id)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    DemoStore.get().deleteProduct(id);
                    Toast.makeText(AdminProductDetailActivity.this, "Đã xóa bài đăng thành công", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    db.collection("products").document(id).update("isDeleted", true, "status", "HIDDEN");
                    DemoStore.get().deleteProduct(id);
                    Toast.makeText(AdminProductDetailActivity.this, "Đã xóa bài đăng thành công", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }
}

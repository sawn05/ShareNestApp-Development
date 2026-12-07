package com.example.sharecare.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.res.ColorStateList;
import android.graphics.Color;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AlertDialog;

import com.example.sharecare.R;
import com.example.sharecare.activities.HomeActivity;
import com.example.sharecare.models.Request;
import com.example.sharecare.utils.BottomNavHelper;
import com.example.sharecare.utils.DemoStore;
import com.example.sharecare.utils.ProductImageUi;
import com.example.sharecare.utils.RequestStatusUi;
import com.example.sharecare.utils.TimeUi;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.List;

public class RequestDetailFragment extends Fragment {

    private static final String ARG_REQUEST_ID = "requestId";
    private static final String ARG_SOURCE = "source";
    private static final String ARG_NOTIFICATION_ID = "notificationId";

    private TextView tvProductName;
    private TextView tvRequester;
    private TextView tvMessage;
    private TextView tvStatus;
    private TextView tvRequestTime;
    private ImageView imgProduct;

    // Khu vực thu hồi yêu cầu
    private View layoutCancelRequest;
    private Button btnCancelRequest;

    private boolean cancelling = false;

    public static RequestDetailFragment newInstance(
            String requestId,
            String source,
            String notificationId) {

        RequestDetailFragment fragment =
                new RequestDetailFragment();

        Bundle args = new Bundle();

        args.putString(ARG_REQUEST_ID, requestId);
        args.putString(ARG_SOURCE, source);
        args.putString(ARG_NOTIFICATION_ID, notificationId);

        fragment.setArguments(args);

        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_request_detail,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        tvProductName =
                view.findViewById(R.id.tvProductName);

        tvRequester =
                view.findViewById(R.id.tvRequester);

        tvMessage =
                view.findViewById(R.id.tvMessage);

        tvStatus =
                view.findViewById(R.id.tvStatus);

        tvRequestTime =
                view.findViewById(R.id.tvRequestTime);

        imgProduct =
                view.findViewById(R.id.imgRequestProduct);

        // Ánh xạ giao diện thu hồi yêu cầu
        layoutCancelRequest =
                view.findViewById(R.id.layoutCancelRequest);

        btnCancelRequest =
                view.findViewById(R.id.btnCancelRequest);

        // Mặc định ẩn nút thu hồi
        layoutCancelRequest.setVisibility(View.GONE);

        btnCancelRequest.setEnabled(!cancelling);

        btnCancelRequest.setOnClickListener(v ->
                showCancelConfirmation()
        );

        View btnBack =
                view.findViewById(R.id.btnBack);

        if (btnBack != null) {

            btnBack.setOnClickListener(v -> goBack());
        }

        String requestId = getArguments() == null
                ? null
                : getArguments().getString(ARG_REQUEST_ID);

        if (requestId == null || requestId.isEmpty()) {

            goBack();

            return;
        }

        if (FirebaseAuth.getInstance()
                .getCurrentUser() == null) {

            bindDemoRequest(requestId);

            return;
        }
        BottomNavHelper.attachNotifications(this);

        loadRequest(requestId);
    }

    // Quay lại trang trước

    private void goBack() {

        if (!isAdded()) {
            return;
        }

        if (requireActivity() instanceof HomeActivity) {

            HomeActivity homeActivity =
                    (HomeActivity) requireActivity();

            Bundle args = getArguments();

            String source = args == null
                    ? null
                    : args.getString(ARG_SOURCE);

            String notificationId = args == null
                    ? null
                    : args.getString(ARG_NOTIFICATION_ID);

            if ("notification".equals(source)
                    && notificationId != null
                    && !notificationId.isEmpty()) {

                homeActivity.openNotificationDetail(
                        notificationId
                );

            } else if ("received_requests".equals(source)) {

                homeActivity.openReceivedRequests();

            } else {

                homeActivity.openTab(
                        BottomNavHelper.TAB_REQUESTS
                );
            }

        } else {

            requireActivity()
                    .getOnBackPressedDispatcher()
                    .onBackPressed();
        }
    }

    // Hiển thị dữ liệu Demo
    private void bindDemoRequest(String requestId) {

        Request request =
                DemoStore.get().findRequest(requestId);

        if (request == null) {

            goBack();

            return;
        }

        tvProductName.setText(
                request.getProductName() == null
                        ? "Nhu yếu phẩm"
                        : request.getProductName()
        );

        tvRequester.setText(
                request.getRequesterName() == null
                        ? "Không xác định"
                        : request.getRequesterName()
        );

        tvMessage.setText(
                request.getMessage() == null
                        || request.getMessage().trim().isEmpty()
                        ? getString(R.string.no_message)
                        : request.getMessage()
        );

        renderStatus(request.getStatus());

        tvRequestTime.setText(
                TimeUi.relative(request.getCreatedAt())
        );

        ProductImageUi.load(
                imgProduct,
                request.getProductImageUrl(),
                request.getProductImageRes()
        );

        // Chưa hỗ trợ thu hồi trong chế độ Demo
        layoutCancelRequest.setVisibility(View.GONE);
    }

    // Hiển thị trạng thái yêu cầu
    private void renderStatus(String status) {

        if ("CANCELLED".equals(status)) {

            tvStatus.setText("Đã thu hồi");

            tvStatus.setBackgroundResource(
                    R.drawable.bg_chip_pending
            );

            tvStatus.setBackgroundTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#E5E7EB")
                    )
            );

            tvStatus.setTextColor(
                    Color.parseColor("#6B7280")
            );

            return;
        }

        tvStatus.setBackgroundTintList(null);

        tvStatus.setText(
                RequestStatusUi.label(status)
        );

        tvStatus.setBackgroundResource(
                RequestStatusUi.backgroundRes(status)
        );

        tvStatus.setTextColor(
                ContextCompat.getColor(
                        requireContext(),
                        RequestStatusUi.textColorRes(status)
                )
        );
    }

    // Kiểm tra quyền thu hồi yêu cầu
    private void updateCancelVisibility(
            String status,
            String requesterId) {

        if (layoutCancelRequest == null) {
            return;
        }

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        boolean isRequester = user != null
                && user.getUid().equals(requesterId);

        boolean canCancel = isRequester
                && "PENDING".equals(status);

        layoutCancelRequest.setVisibility(
                canCancel ? View.VISIBLE : View.GONE
        );

        btnCancelRequest.setEnabled(
                canCancel && !cancelling
        );
    }

    // Hộp thoại xác nhận thu hồi
    private void showCancelConfirmation() {

        if (!isAdded()
                || getView() == null
                || cancelling
                || layoutCancelRequest == null
                || layoutCancelRequest.getVisibility()
                != View.VISIBLE) {

            return;
        }

        AlertDialog dialog =
                new AlertDialog.Builder(requireContext())
                        .setTitle("Thu hồi yêu cầu")
                        .setMessage(
                                "Bạn có chắc chắn muốn thu hồi "
                                        + "yêu cầu nhận vật phẩm này không?"
                        )
                        .setNegativeButton(
                                "Quay lại",
                                null
                        )
                        .setPositiveButton(
                                "Thu hồi",
                                (d, which) -> cancelRequest()
                        )
                        .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(
                        Color.parseColor("#DC2626")
                );
    }

    // Xử lý thu hồi yêu cầu trên Firestore
    private void cancelRequest() {

        if (!isAdded()
                || getView() == null
                || cancelling) {

            return;
        }

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    requireContext(),
                    "Bạn cần đăng nhập để thu hồi yêu cầu",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String requestId = getArguments() == null
                ? null
                : getArguments().getString(ARG_REQUEST_ID);

        if (requestId == null || requestId.isEmpty()) {

            return;
        }

        String currentUserId = user.getUid();

        cancelling = true;

        btnCancelRequest.setEnabled(false);

        btnCancelRequest.setText("Đang thu hồi...");

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        DocumentReference requestRef =
                db.collection("requests")
                        .document(requestId);

        db.runTransaction(transaction -> {

            DocumentSnapshot snapshot =
                    transaction.get(requestRef);

            if (!snapshot.exists()) {

                throw new IllegalStateException(
                        "Yêu cầu không tồn tại"
                );
            }

            String requesterId =
                    snapshot.getString("requesterId");

            // Kiểm tra người gửi yêu cầu
            if (!currentUserId.equals(requesterId)) {

                throw new IllegalStateException(
                        "Bạn không có quyền thu hồi yêu cầu này"
                );
            }

            String status =
                    snapshot.getString("status");

            // Chỉ cho phép thu hồi khi đang chờ duyệt
            if (!"PENDING".equals(status)) {

                throw new IllegalStateException(
                        "Yêu cầu không còn ở trạng thái chờ duyệt"
                );
            }

            // Cập nhật trạng thái thu hồi
            transaction.update(
                    requestRef,
                    "status", "CANCELLED",
                    "cancelledAt",
                    FieldValue.serverTimestamp()
            );

            return null;

        }).addOnSuccessListener(unused -> {

            cancelling = false;

            if (!isAdded() || getView() == null) {

                return;
            }

            btnCancelRequest.setEnabled(true);

            btnCancelRequest.setText("Thu hồi yêu cầu");

            // Cập nhật trạng thái trên giao diện
            renderStatus("CANCELLED");

            // Ẩn nút thu hồi
            layoutCancelRequest.setVisibility(View.GONE);

            Toast.makeText(
                    requireContext(),
                    "Thu hồi yêu cầu thành công",
                    Toast.LENGTH_SHORT
            ).show();

            if (requireActivity() instanceof HomeActivity) {
                ((HomeActivity) requireActivity()).openCancelledRequests();
            }

        }).addOnFailureListener(e -> {

            cancelling = false;

            if (!isAdded() || getView() == null) {

                return;
            }

            btnCancelRequest.setEnabled(true);

            btnCancelRequest.setText("Thu hồi yêu cầu");

            Toast.makeText(
                    requireContext(),
                    "Không thể thu hồi: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            // Tải lại để kiểm tra trạng thái mới nhất
            loadRequest(requestId);
        });
    }

    // Lấy dữ liệu chuỗi từ Firestore
    private String firstString(
            DocumentSnapshot document,
            String... keys) {

        for (String key : keys) {

            String value = document.getString(key);

            if (value != null) {

                return value;
            }
        }

        return null;
    }

    // Lấy đường dẫn hình ảnh sản phẩm
    private String findImageUrl(
            DocumentSnapshot document) {

        String imageUrl = firstString(
                document,
                "coverImageUrl",
                "imageUrl",
                "image_url"
        );

        if (imageUrl != null
                && !imageUrl.trim().isEmpty()) {

            return imageUrl;
        }

        Object images = document.get("imageUrls");

        if (images instanceof List) {

            for (Object image : (List<?>) images) {

                if (image instanceof String
                        && !((String) image)
                        .trim().isEmpty()) {

                    return (String) image;
                }
            }
        }

        return null;
    }

    // Tải thông tin yêu cầu
    private void loadRequest(String requestId) {

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        db.collection("requests")
                .document(requestId)
                .get()
                .addOnSuccessListener(request -> {

                    if (!isAdded() || getView() == null) {

                        return;
                    }

                    if (!request.exists()) {

                        goBack();

                        return;
                    }

                    String productId =
                            request.getString("productId");

                    String productName =
                            request.getString("productName");

                    tvProductName.setText(
                            productName == null
                                    || productName.isEmpty()
                                    ? "Nhu yếu phẩm #" + productId
                                    : productName
                    );

                    String productImageUrl =
                            request.getString("productImageUrl");

                    ProductImageUi.load(
                            imgProduct,
                            productImageUrl,
                            0
                    );

                    String message =
                            request.getString("message");

                    tvMessage.setText(
                            message == null || message.isEmpty()
                                    ? "Không có lời nhắn"
                                    : message
                    );

                    String requesterName =
                            request.getString("requesterName");

                    if (requesterName == null
                            || requesterName.isEmpty()) {

                        requesterName =
                                request.getString("requesterId");
                    }

                    tvRequester.setText(
                            requesterName == null
                                    ? "Không xác định"
                                    : requesterName
                    );

                    // Lấy trạng thái yêu cầu
                    String status =
                            request.getString("status");

                    renderStatus(status);

                    // Kiểm tra quyền hiển thị nút thu hồi
                    updateCancelVisibility(
                            status,
                            request.getString("requesterId")
                    );

                    tvRequestTime.setText(
                            TimeUi.relative(
                                    request.getTimestamp(
                                            "createdAt"
                                    )
                            )
                    );

                    if (productId != null
                            && !productId.isEmpty()) {

                        loadProduct(db, productId);
                    }
                })
                .addOnFailureListener(e -> {

                    if (!isAdded() || getView() == null) {

                        return;
                    }

                    layoutCancelRequest.setVisibility(View.GONE);

                    Toast.makeText(
                            requireContext(),
                            e.getMessage(),
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    // Tải thông tin sản phẩm
    private void loadProduct(
            FirebaseFirestore db,
            String productId) {

        db.collection("products")
                .document(productId)
                .get()
                .addOnSuccessListener(product -> {

                    if (!isAdded() || getView() == null) {

                        return;
                    }

                    if (product.exists()) {

                        String name = firstString(
                                product,
                                "name",
                                "title"
                        );

                        if (name != null) {

                            tvProductName.setText(name);
                        }

                        String imageUrl =
                                findImageUrl(product);

                        if (imageUrl != null) {

                            ProductImageUi.load(
                                    imgProduct,
                                    imageUrl,
                                    0
                            );
                        }

                    } else {

                        tvProductName.setText(
                                "Nhu yếu phẩm #" + productId
                        );
                    }
                })
                .addOnFailureListener(e -> {

                    if (!isAdded() || getView() == null) {

                        return;
                    }

                    tvProductName.setText(
                            "Nhu yếu phẩm #" + productId
                    );
                });
    }

    @Override
    public void onDestroyView() {

        tvProductName = null;
        tvRequester = null;
        tvMessage = null;
        tvStatus = null;
        tvRequestTime = null;
        imgProduct = null;

        layoutCancelRequest = null;
        btnCancelRequest = null;

        super.onDestroyView();
    }
}

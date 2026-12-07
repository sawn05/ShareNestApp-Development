
package com.example.sharecare.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.content.ContextCompat;

import com.example.sharecare.R;
import com.example.sharecare.activities.HomeActivity;
import com.example.sharecare.activities.ProductDetailActivity;
import com.example.sharecare.models.Notification;
import com.example.sharecare.models.Product;
import com.example.sharecare.utils.BottomNavHelper;
import com.example.sharecare.utils.DemoStore;
import com.example.sharecare.utils.NotificationUi;
import com.example.sharecare.utils.TimeUi;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class NotificationDetailFragment extends Fragment {

    private TextView tvTitle, tvContent, tvTime;

    private Button btnViewRequest;

    private FrameLayout layoutDetailIcon;
    private ImageView ivDetailIcon;

    private String requestId;
    private String productId;
    private boolean demoNotification;

    private static final String ARG_NOTIFICATION_ID =
            "notificationId";

    public static NotificationDetailFragment newInstance(
            String notificationId) {

        NotificationDetailFragment fragment =
                new NotificationDetailFragment();

        Bundle args = new Bundle();

        args.putString(
                ARG_NOTIFICATION_ID,
                notificationId
        );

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
                R.layout.fragment_notification_detail,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        requestId = null;
        productId = null;
        demoNotification = false;

        tvTitle = view.findViewById(R.id.tvDetailTitle);
        tvContent = view.findViewById(R.id.tvDetailContent);
        tvTime = view.findViewById(R.id.tvDetailTime);

        btnViewRequest =
                view.findViewById(R.id.btnViewRequest);

        layoutDetailIcon =
                view.findViewById(R.id.layoutDetailIcon);

        ivDetailIcon =
                view.findViewById(R.id.ivDetailIcon);

        btnViewRequest.setVisibility(View.GONE);

        View btnBack = view.findViewById(R.id.btnBack);

        if (btnBack != null) {

            btnBack.setOnClickListener(v ->
                    backToNotifications()
            );
        }

        String notificationId = getArguments() == null
                ? null
                : getArguments().getString(
                ARG_NOTIFICATION_ID
        );

        if (notificationId == null
                || notificationId.isEmpty()) {

            backToNotifications();

            return;
        }

        if (FirebaseAuth.getInstance()
                .getCurrentUser() == null) {

            bindDemoNotification(notificationId);

        } else {

            loadNotification(notificationId);
        }

        btnViewRequest.setOnClickListener(v -> {

            if (requestId != null) {

                if (requireActivity() instanceof HomeActivity) {

                    ((HomeActivity) requireActivity())
                            .openRequestDetail(
                                    requestId,
                                    "notification",
                                    notificationId
                            );
                }

            } else if (productId != null) {

                openProductDetail();
            }
        });
    }

    private void backToNotifications() {

        if (!isAdded()) {
            return;
        }

        if (requireActivity() instanceof HomeActivity) {

            ((HomeActivity) requireActivity())
                    .openTab(
                            BottomNavHelper.TAB_NOTIFICATIONS
                    );

        } else {

            requireActivity()
                    .getOnBackPressedDispatcher()
                    .onBackPressed();
        }
    }

    private void bindDemoNotification(
            String notificationId) {

        demoNotification = true;

        Notification notification = DemoStore.get()
                .findNotification(notificationId);

        if (notification == null) {

            backToNotifications();

            return;
        }

        tvTitle.setText(notification.getTitle());

        tvContent.setText(notification.getContent());

        String type = notification.getType();

        layoutDetailIcon.setBackgroundResource(
                NotificationUi.circleRes(type)
        );

        ivDetailIcon.setImageResource(
                NotificationUi.iconRes(type)
        );

        ivDetailIcon.setColorFilter(
                ContextCompat.getColor(
                        requireContext(),
                        NotificationUi.tintRes(type)
                )
        );

        requestId = notification.getRequestId();

        productId = notification.getProductId();

        renderActionButton();

        tvTime.setText(
                TimeUi.relative(
                        notification.getCreatedAt()
                )
        );
    }

    private void renderActionButton() {

        if (requestId == null) {

            btnViewRequest.setText(
                    R.string.view_product
            );
        }

        if (requestId == null && productId == null) {

            btnViewRequest.setVisibility(View.GONE);

        } else {

            btnViewRequest.setVisibility(View.VISIBLE);
        }
    }

    private void openProductDetail() {

        Product product = demoNotification
                ? DemoStore.get().findProduct(productId)
                : null;

        Intent intent = new Intent(
                requireContext(),
                ProductDetailActivity.class
        );

        intent.putExtra("productId", productId);

        if (product == null) {

            startActivity(intent);

            return;
        }

        intent.putExtra(
                "productName",
                product.getName()
        );

        intent.putExtra(
                "productCategory",
                product.getCategory()
        );

        intent.putExtra(
                "productAddress",
                product.getAddress()
        );

        intent.putExtra(
                "productDescription",
                product.getDescription()
        );

        intent.putExtra(
                "productStatus",
                product.getStatus()
        );

        intent.putExtra(
                "productOwnerName",
                product.getOwnerName()
        );

        intent.putExtra(
                "productImageRes",
                product.getImageRes()
        );

        intent.putExtra("productDemo", true);

        intent.putExtra(
                "productDistanceKm",
                product.getDistanceKm()
        );

        startActivity(intent);
    }

    private void loadNotification(
            String notificationId) {

        FirebaseFirestore.getInstance()
                .collection("notifications")
                .document(notificationId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    if (!document.exists()) {

                        backToNotifications();

                        return;
                    }

                    tvTitle.setText(
                            document.getString("title")
                    );

                    String content =
                            document.getString("content");

                    if (content == null) {

                        content =
                                document.getString("message");
                    }

                    tvContent.setText(content);

                    String type =
                            document.getString("type");

                    layoutDetailIcon.setBackgroundResource(
                            NotificationUi.circleRes(type)
                    );

                    ivDetailIcon.setImageResource(
                            NotificationUi.iconRes(type)
                    );

                    ivDetailIcon.setColorFilter(
                            ContextCompat.getColor(
                                    requireContext(),
                                    NotificationUi.tintRes(type)
                            )
                    );

                    requestId =
                            document.getString("requestId");

                    productId =
                            document.getString("productId");

                    renderActionButton();

                    tvTime.setText(
                            TimeUi.relative(
                                    document.getTimestamp(
                                            "createdAt"
                                    )
                            )
                    );
                })
                .addOnFailureListener(e -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            e.getMessage(),
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    @Override
    public void onDestroyView() {

        tvTitle = null;
        tvContent = null;
        tvTime = null;

        btnViewRequest = null;

        layoutDetailIcon = null;
        ivDetailIcon = null;

        super.onDestroyView();
    }
}

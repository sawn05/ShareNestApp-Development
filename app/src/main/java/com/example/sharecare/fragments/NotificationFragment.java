
package com.example.sharecare.fragments;


import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharecare.R;
import com.example.sharecare.activities.HomeActivity;
import com.example.sharecare.adapters.NotificationAdapter;
import com.example.sharecare.models.Notification;
import com.example.sharecare.utils.BottomNavHelper;
import com.example.sharecare.utils.DemoStore;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class NotificationFragment extends Fragment {

    private RecyclerView rvNotifications;
    private View layoutEmpty;

    private final List<Notification> notificationList =
            new ArrayList<>();

    private NotificationAdapter adapter;
    private FirebaseFirestore db;
    private ListenerRegistration listenerRegistration;

    private String currentUserId;
    private boolean demoMode;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_notifications,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        rvNotifications =
                view.findViewById(R.id.rvNotifications);

        layoutEmpty =
                view.findViewById(R.id.layoutEmpty);

        View btnBack = view.findViewById(R.id.btnBack);

        if (btnBack != null) {

            btnBack.setOnClickListener(v -> {

                if (requireActivity() instanceof HomeActivity) {

                    ((HomeActivity) requireActivity())
                            .openTab(BottomNavHelper.TAB_HOME);

                } else {

                    requireActivity()
                            .getOnBackPressedDispatcher()
                            .onBackPressed();
                }
            });
        }

        db = FirebaseFirestore.getInstance();

        notificationList.clear();

        adapter = new NotificationAdapter(
                notificationList,
                this::openNotification
        );

        rvNotifications.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvNotifications.setAdapter(adapter);

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        demoMode = user == null;

        if (demoMode) {
            loadDemoNotifications();
            return;
        }

        currentUserId = user.getUid();

        listenNotifications();
    }

    @Override
    public void onResume() {

        super.onResume();

        if (demoMode && adapter != null) {
            loadDemoNotifications();
        }
    }

    private void loadDemoNotifications() {

        notificationList.clear();

        notificationList.addAll(
                DemoStore.get().getNotifications()
        );

        refreshList();
    }

    private void listenNotifications() {

        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }

        listenerRegistration = db.collection("notifications")
                .whereEqualTo("userId", currentUserId)
                .addSnapshotListener((snapshots, error) -> {

                    if (!isAdded()
                            || getView() == null
                            || adapter == null) {
                        return;
                    }

                    if (error != null) {

                        if (listenerRegistration != null) {
                            listenerRegistration.remove();
                            listenerRegistration = null;
                        }

                        Toast.makeText(
                                requireContext(),
                                "Không truy cập được Firestore.",
                                Toast.LENGTH_SHORT
                        ).show();

                        notificationList.clear();
                        refreshList();

                        return;
                    }

                    if (snapshots == null) {
                        return;
                    }

                    notificationList.clear();

                    for (var document : snapshots.getDocuments()) {

                        Notification notification =
                                new Notification();

                        notification.setNotificationId(
                                document.getId()
                        );

                        notification.setUserId(
                                document.getString("userId")
                        );

                        notification.setTitle(
                                document.getString("title")
                        );

                        String content =
                                document.getString("content");

                        if (content == null) {

                            content =
                                    document.getString("message");
                        }

                        notification.setContent(content);

                        notification.setType(
                                document.getString("type")
                        );

                        notification.setRequestId(
                                document.getString("requestId")
                        );

                        notification.setProductId(
                                document.getString("productId")
                        );

                        notification.setRead(
                                Boolean.TRUE.equals(
                                        document.getBoolean("isRead")
                                )
                        );

                        notification.setCreatedAt(
                                document.getTimestamp("createdAt")
                        );

                        notificationList.add(notification);
                    }

                    notificationList.sort((first, second) ->
                            Long.compare(
                                    timestampMillis(
                                            second.getCreatedAt()
                                    ),
                                    timestampMillis(
                                            first.getCreatedAt()
                                    )
                            )
                    );

                    demoMode = false;

                    refreshList();
                });
    }

    private void refreshList() {

        if (adapter == null || layoutEmpty == null) {
            return;
        }

        adapter.notifyDataSetChanged();

        layoutEmpty.setVisibility(
                notificationList.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    private long timestampMillis(Timestamp timestamp) {

        return timestamp == null
                ? 0
                : timestamp.toDate().getTime();
    }

    private void openNotification(Notification notification) {

        if (!isAdded() || getView() == null) {
            return;
        }

        if (demoMode) {

            DemoStore.get().markNotificationRead(
                    notification.getNotificationId()
            );

            notification.setRead(true);

            refreshList();

            openDetail(notification);

            return;
        }

        db.collection("notifications")
                .document(notification.getNotificationId())
                .update("isRead", true)
                .addOnSuccessListener(unused -> {

                    if (isAdded() && getView() != null) {
                        openDetail(notification);
                    }
                })
                .addOnFailureListener(e -> {

                    if (isAdded() && getView() != null) {

                        Toast.makeText(
                                requireContext(),
                                "Không thể mở thông báo",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }


    private void openDetail(Notification notification) {

        if (!isAdded() || notification == null) {
            return;
        }

        if (requireActivity() instanceof HomeActivity) {

            ((HomeActivity) requireActivity())
                    .openNotificationDetail(
                            notification.getNotificationId()
                    );
        }
    }

    @Override
    public void onDestroyView() {

        if (listenerRegistration != null) {

            listenerRegistration.remove();
            listenerRegistration = null;
        }

        if (rvNotifications != null) {
            rvNotifications.setAdapter(null);
        }

        rvNotifications = null;
        layoutEmpty = null;
        adapter = null;

        super.onDestroyView();
    }
}

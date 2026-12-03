
package com.example.sharecare.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharecare.R;
import com.example.sharecare.activities.HomeActivity;
import com.example.sharecare.utils.BottomNavHelper;
import com.example.sharecare.utils.DemoStore;
import com.example.sharecare.utils.SystemNotificationHelper;
import com.example.sharecare.adapters.RequestAdapter;
import com.example.sharecare.models.Request;
import com.example.sharecare.repositories.RequestRepository;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ReceivedRequestsFragment extends Fragment {

    private RecyclerView rvRequests;
    private TabLayout tabStatus;
    private View layoutEmpty;

    private final List<Request> allRequests =
            new ArrayList<>();

    private final List<Request> requests =
            new ArrayList<>();

    private RequestAdapter adapter;
    private RequestRepository repository;
    private ListenerRegistration registration;

    private boolean demoMode;
    private boolean processing = false;

    // Khởi tạo giao diện Fragment
    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_received_requests,
                container,
                false
        );
    }

    // Khởi tạo các thành phần giao diện
    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        rvRequests =
                view.findViewById(R.id.rvReceivedRequests);

        tabStatus =
                view.findViewById(R.id.tabStatus);

        layoutEmpty =
                view.findViewById(R.id.layoutEmpty);

        allRequests.clear();
        requests.clear();

        repository = new RequestRepository();

        demoMode = FirebaseAuth.getInstance()
                .getCurrentUser() == null;

        BottomNavHelper.attachNotifications(this);
        setupButtons(view);
        setupRecyclerView();
        setupTabs();

        loadReceivedRequests();
    }

    // Xử lý nút quay lại
    private void setupButtons(View view) {

        View btnBack =
                view.findViewById(R.id.btnBack);

        if (btnBack != null) {

            btnBack.setOnClickListener(v -> goBack());
        }
    }

    // Quay về trang yêu cầu của tôi
    private void goBack() {

        if (!isAdded()) {
            return;
        }

        if (requireActivity() instanceof HomeActivity) {

            ((HomeActivity) requireActivity())
                    .openTab(BottomNavHelper.TAB_REQUESTS);

        } else {

            requireActivity()
                    .getOnBackPressedDispatcher()
                    .onBackPressed();
        }
    }

    // Khởi tạo RecyclerView
    private void setupRecyclerView() {

        adapter = new RequestAdapter(
                requests,
                true,
                new RequestAdapter.RequestListener() {

                    @Override
                    public void onAccept(Request request) {

                        confirmAction(request, true);
                    }

                    @Override
                    public void onReject(Request request) {

                        confirmAction(request, false);
                    }

                    @Override
                    public void onDetail(Request request) {

                        openDetail(request);
                    }
                }
        );

        rvRequests.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvRequests.setAdapter(adapter);
    }

    // Xử lý chuyển tab
    private void setupTabs() {

        tabStatus.addOnTabSelectedListener(
                new TabLayout.OnTabSelectedListener() {

                    @Override
                    public void onTabSelected(TabLayout.Tab tab) {

                        filterRequests(tab.getPosition());
                    }

                    @Override
                    public void onTabUnselected(TabLayout.Tab tab) {
                    }

                    @Override
                    public void onTabReselected(TabLayout.Tab tab) {

                        filterRequests(tab.getPosition());
                    }
                }
        );
    }

    @Override
    public void onResume() {

        super.onResume();

        if (tabStatus == null || adapter == null) {
            return;
        }

        if (demoMode) {

            loadDemoRequests();

        } else {

            filterRequests(
                    tabStatus.getSelectedTabPosition()
            );
        }
    }

    // Tải danh sách yêu cầu đã nhận
    private void loadReceivedRequests() {

        if (registration != null) {

            registration.remove();
            registration = null;
        }

        if (demoMode) {

            loadDemoRequests();

            return;
        }

        FirebaseUser currentUser =
                FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {

            if (isAdded()) {

                Toast.makeText(
                        requireContext(),
                        "Vui lòng đăng nhập lại",
                        Toast.LENGTH_SHORT
                ).show();
            }

            return;
        }

        String uid = currentUser.getUid();

        registration = FirebaseFirestore.getInstance()
                .collection("requests")
                .whereEqualTo("ownerId", uid)
                .addSnapshotListener((snapshots, error) -> {

                    // Không cập nhật khi giao diện đã bị hủy
                    if (!isViewAvailable()) {
                        return;
                    }

                    if (error != null) {

                        allRequests.clear();

                        filterRequests(
                                tabStatus.getSelectedTabPosition()
                        );

                        Toast.makeText(
                                requireContext(),
                                "Không tải được yêu cầu: "
                                        + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    if (snapshots == null) {
                        return;
                    }

                    allRequests.clear();

                    for (QueryDocumentSnapshot document :
                            snapshots) {

                        Request request =
                                document.toObject(Request.class);

                        request.setRequestId(
                                document.getId()
                        );

                        allRequests.add(request);
                    }

                    filterRequests(
                            tabStatus.getSelectedTabPosition()
                    );
                });
    }

    // Tải dữ liệu mẫu
    private void loadDemoRequests() {

        allRequests.clear();

        allRequests.addAll(
                DemoStore.get().getReceivedRequests()
        );

        if (tabStatus != null) {

            filterRequests(
                    tabStatus.getSelectedTabPosition()
            );
        }
    }

    // Lọc yêu cầu theo trạng thái
    private void filterRequests(int position) {

        if (adapter == null || layoutEmpty == null) {
            return;
        }

        requests.clear();

        String statusFilter;

        switch (position) {

            case 0:
                statusFilter = "PENDING";
                break;

            case 1:
                statusFilter = "ACCEPTED";
                break;

            case 2:
                statusFilter = "REJECTED";
                break;

            case 3:
                statusFilter = "CANCELLED";
                break;

            default:
                statusFilter = null;
                break;
        }

        for (Request request : allRequests) {

            if (statusFilter != null
                    && !statusFilter.equals(
                    request.getStatus()
            )) {

                continue;
            }

            requests.add(request);
        }

        adapter.notifyDataSetChanged();

        layoutEmpty.setVisibility(
                requests.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    // Hộp thoại xác nhận chấp nhận hoặc từ chối
    private void confirmAction(
            Request request,
            boolean accept) {

        if (!isViewAvailable()
                || request == null
                || processing) {

            return;
        }

        // Không xử lý yêu cầu đã thu hồi hoặc đã duyệt
        if (!"PENDING".equals(request.getStatus())) {

            Toast.makeText(
                    requireContext(),
                    "Yêu cầu này không còn chờ duyệt",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String title = accept
                ? "Chấp nhận yêu cầu"
                : "Từ chối yêu cầu";

        String message = accept
                ? "Bạn có muốn chấp nhận yêu cầu này không?"
                : "Bạn có muốn từ chối yêu cầu này không?";

        new AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(
                        "Đồng ý",
                        (dialog, which) ->
                                handleRequestAction(
                                        request,
                                        accept
                                )
                )
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Xử lý chấp nhận hoặc từ chối yêu cầu
    private void handleRequestAction(
            Request request,
            boolean accept) {

        if (!isViewAvailable() || processing) {
            return;
        }

        // Kiểm tra lại dữ liệu mới nhất trong danh sách
        boolean stillPending = false;

        for (Request item : allRequests) {

            if (request.getRequestId().equals(
                    item.getRequestId()
            )) {

                stillPending =
                        "PENDING".equals(item.getStatus());

                break;
            }
        }

        if (!stillPending) {

            Toast.makeText(
                    requireContext(),
                    "Yêu cầu không còn ở trạng thái chờ duyệt",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (demoMode) {

            DemoStore.get().updateRequestStatus(
                    request.getRequestId(),
                    accept ? "ACCEPTED" : "REJECTED"
            );

            Toast.makeText(
                    requireContext(),
                    accept
                            ? "Đã chấp nhận yêu cầu"
                            : "Đã từ chối yêu cầu",
                    Toast.LENGTH_SHORT
            ).show();

            loadDemoRequests();

            return;
        }

        processing = true;

        if (accept) {

            repository.acceptRequest(
                    request.getRequestId()
            ).addOnSuccessListener(unused -> {

                processing = false;

                if (!isViewAvailable()) {
                    return;
                }

                Toast.makeText(
                        requireContext(),
                        "Đã chấp nhận yêu cầu",
                        Toast.LENGTH_SHORT
                ).show();

                showSystemNotification(
                        "Yêu cầu đã được chấp nhận",
                        "Người dùng đã chấp nhận yêu cầu nhận "
                                + request.getProductName()
                );

                filterRequests(
                        tabStatus.getSelectedTabPosition()
                );

            }).addOnFailureListener(e -> {

                processing = false;

                if (!isViewAvailable()) {
                    return;
                }

                Toast.makeText(
                        requireContext(),
                        "Không thể chấp nhận: "
                                + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            });

        } else {

            repository.rejectRequest(
                    request.getRequestId()
            ).addOnSuccessListener(unused -> {

                processing = false;

                if (!isViewAvailable()) {
                    return;
                }

                Toast.makeText(
                        requireContext(),
                        "Đã từ chối yêu cầu",
                        Toast.LENGTH_SHORT
                ).show();

                showSystemNotification(
                        "Yêu cầu bị từ chối",
                        "Yêu cầu nhận "
                                + request.getProductName()
                                + " đã bị từ chối"
                );

                filterRequests(
                        tabStatus.getSelectedTabPosition()
                );

            }).addOnFailureListener(e -> {

                processing = false;

                if (!isViewAvailable()) {
                    return;
                }

                Toast.makeText(
                        requireContext(),
                        "Không thể từ chối: "
                                + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            });
        }
    }

    // Hiển thị thông báo hệ thống
    private void showSystemNotification(
            String title,
            String text) {

        if (!isAdded()) {
            return;
        }

        try {

            SystemNotificationHelper.show(
                    requireActivity(),
                    2002,
                    title,
                    text
            );

        } catch (Exception e) {

            android.util.Log.e(
                    "ReceivedRequests",
                    "Lỗi hiển thị thông báo",
                    e
            );
        }
    }

    // Mở chi tiết yêu cầu bằng Fragment
    private void openDetail(Request request) {

        if (!isAdded() || request == null) {
            return;
        }

        if (requireActivity() instanceof HomeActivity) {

            HomeActivity homeActivity =
                    (HomeActivity) requireActivity();

            homeActivity.openRequestDetail(
                    request.getRequestId(),
                    "received_requests",
                    null
            );
        }
    }

    // Kiểm tra Fragment còn giao diện hay không
    private boolean isViewAvailable() {

        return isAdded()
                && getView() != null
                && tabStatus != null
                && adapter != null;
    }

    // Giải phóng tài nguyên
    @Override
    public void onDestroyView() {

        if (registration != null) {

            registration.remove();
            registration = null;
        }

        if (tabStatus != null) {

            tabStatus.clearOnTabSelectedListeners();
        }

        if (rvRequests != null) {

            rvRequests.setAdapter(null);
        }

        rvRequests = null;
        tabStatus = null;
        layoutEmpty = null;
        adapter = null;

        super.onDestroyView();
    }
}

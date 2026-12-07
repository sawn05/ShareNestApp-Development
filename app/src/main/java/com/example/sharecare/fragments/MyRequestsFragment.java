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
import com.example.sharecare.adapters.RequestAdapter;
import com.example.sharecare.models.Request;
import com.example.sharecare.utils.BottomNavHelper;
import com.example.sharecare.utils.DemoStore;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MyRequestsFragment extends Fragment {

    private static final String ARG_SELECTED_TAB = "selectedTab";

    public static MyRequestsFragment newInstance(int tabPosition) {
        MyRequestsFragment fragment = new MyRequestsFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_SELECTED_TAB, tabPosition);
        fragment.setArguments(args);
        return fragment;
    }


    private RecyclerView rvRequests;
    private TabLayout tabStatus;
    private View layoutEmpty;

    private final List<Request> requests = new ArrayList<>();
    private final List<Request> filteredRequests = new ArrayList<>();

    private RequestAdapter adapter;

    private ListenerRegistration registration;

    private boolean demoMode;

    // Khởi tạo giao diện Fragment
    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_my_requests,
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


        rvRequests = view.findViewById(R.id.rvRequests);
        tabStatus = view.findViewById(R.id.tabStatus);
        layoutEmpty = view.findViewById(R.id.layoutEmpty);

        requests.clear();
        filteredRequests.clear();

        setupButtons(view);
        setupRecyclerView();
        setupTabs();
        BottomNavHelper.attachNotifications(this);

        if (getArguments() != null) {
            int selectedTab = getArguments().getInt(ARG_SELECTED_TAB, 0);
            TabLayout.Tab tab = tabStatus.getTabAt(selectedTab);
            if (tab != null) {
                tab.select();
            }
        }


        demoMode = FirebaseAuth.getInstance()
                .getCurrentUser() == null;

        loadRequests();
    }

    // Xử lý các nút trên giao diện
    private void setupButtons(View view) {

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

        View btnInbox = view.findViewById(R.id.btnInbox);

        if (btnInbox != null) {

            btnInbox.setOnClickListener(v -> {

                if (requireActivity() instanceof HomeActivity) {

                    ((HomeActivity) requireActivity())
                            .openReceivedRequests();
                }
            });

        } else {

            Toast.makeText(
                    requireContext(),
                    "Lỗi: không tìm thấy nút Inbox",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Khởi tạo RecyclerView
    private void setupRecyclerView() {

        adapter = new RequestAdapter(
                filteredRequests,
                false,
                new RequestAdapter.RequestListener() {

                    @Override
                    public void onAccept(Request request) {
                    }

                    @Override
                    public void onReject(Request request) {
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

    // Xử lý chuyển tab trạng thái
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

        if (tabStatus != null && adapter != null) {

            if (demoMode) {
                loadDemoRequests();
            } else {
                filterRequests(
                        tabStatus.getSelectedTabPosition()
                );
            }
        }
    }

    // Lấy danh sách yêu cầu từ Firebase
    private void loadRequests() {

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
                .whereEqualTo("requesterId", uid)
                .addSnapshotListener((snapshots, error) -> {

                    // Không cập nhật khi Fragment đã bị hủy
                    if (!isAdded()
                            || getView() == null
                            || tabStatus == null) {
                        return;
                    }

                    if (error != null) {

                        demoMode = true;

                        if (registration != null) {
                            registration.remove();
                            registration = null;
                        }

                        Toast.makeText(
                                requireContext(),
                                "Không truy cập được Firestore, "
                                        + "đang dùng dữ liệu mẫu.",
                                Toast.LENGTH_SHORT
                        ).show();

                        loadDemoRequests();

                        return;
                    }

                    if (snapshots == null) {
                        return;
                    }

                    requests.clear();

                    for (QueryDocumentSnapshot document : snapshots) {

                        Request request =
                                document.toObject(Request.class);

                        request.setRequestId(document.getId());

                        requests.add(request);
                    }

                    filterRequests(
                            tabStatus.getSelectedTabPosition()
                    );
                });
    }

    // Lấy dữ liệu mẫu
    private void loadDemoRequests() {

        requests.clear();

        requests.addAll(
                DemoStore.get().getMyRequests()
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

        filteredRequests.clear();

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

        for (Request request : requests) {

            if (statusFilter != null
                    && !statusFilter.equals(request.getStatus())) {
                continue;
            }

            filteredRequests.add(request);
        }

        adapter.notifyDataSetChanged();

        layoutEmpty.setVisibility(
                filteredRequests.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    // Mở chi tiết yêu cầu
    private void openDetail(Request request) {

        if (!isAdded() || request == null) {
            return;
        }

        if (requireActivity() instanceof HomeActivity) {

            ((HomeActivity) requireActivity())
                    .openRequestDetail(
                            request.getRequestId()
                    );
        }
    }

    // Giải phóng tài nguyên khi rời Fragment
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

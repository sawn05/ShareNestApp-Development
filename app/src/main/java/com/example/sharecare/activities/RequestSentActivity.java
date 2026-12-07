
package com.example.sharecare.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.sharecare.R;
import com.example.sharecare.utils.BottomNavHelper;
import com.example.sharecare.utils.WindowInsetsUi;

public class RequestSentActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_request_sent);

        BottomNavHelper.attach(
                this,
                BottomNavHelper.TAB_REQUESTS
        );

        WindowInsetsUi.addTopPadding(
                findViewById(android.R.id.content)
        );

        TextView tvSentMessage =
                findViewById(R.id.tvSentMessage);

        String productName =
                getIntent().getStringExtra("productName");

        tvSentMessage.setText(
                getString(
                        R.string.request_sent_message,
                        productName == null
                                ? getString(R.string.product_name_sample)
                                : productName
                )
        );

        findViewById(R.id.btnBack)
                .setOnClickListener(v ->
                        getOnBackPressedDispatcher()
                                .onBackPressed()
                );

        findViewById(R.id.btnViewRequests)
                .setOnClickListener(v ->
                        openHomeTab(BottomNavHelper.TAB_REQUESTS)
                );

        findViewById(R.id.btnContinueBrowsing)
                .setOnClickListener(v ->
                        openHomeTab(BottomNavHelper.TAB_HOME)
                );
    }

    private void openHomeTab(String tab) {

        Intent intent = new Intent(
                this,
                HomeActivity.class
        );

        intent.putExtra("openTab", tab);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        startActivity(intent);

        finish();
    }
}

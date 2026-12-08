package com.example.sharecare.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class UserActivityLog {

    private String id;
    private String userId;
    private String userName;
    private String screenName;
    private long timestamp;
    private Date createdAt;

    public UserActivityLog() {
    }

    public UserActivityLog(String id, String userId, String userName, String screenName, long timestamp) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.screenName = screenName;
        this.timestamp = timestamp;
        this.createdAt = new Date(timestamp);
    }

    public static UserActivityLog from(DocumentSnapshot doc) {
        if (doc == null || !doc.exists()) {
            return null;
        }

        UserActivityLog log = new UserActivityLog();
        log.id = doc.getId();
        log.userId = doc.getString("userId");
        log.userName = doc.getString("userName");
        log.screenName = doc.getString("screenName");

        Long ts = doc.getLong("timestamp");
        if (ts != null) {
            log.timestamp = ts;
            log.createdAt = new Date(ts);
        } else {
            Timestamp timestamp = doc.getTimestamp("createdAt");
            if (timestamp != null) {
                log.createdAt = timestamp.toDate();
                log.timestamp = log.createdAt.getTime();
            } else {
                log.timestamp = System.currentTimeMillis();
                log.createdAt = new Date(log.timestamp);
            }
        }

        if (log.userName == null || log.userName.trim().isEmpty()) {
            log.userName = "Người dùng";
        }

        if (log.screenName == null || log.screenName.trim().isEmpty()) {
            log.screenName = "Màn hình chức năng";
        }

        return log;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getScreenName() {
        return screenName;
    }

    public void setScreenName(String screenName) {
        this.screenName = screenName;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public String getFormattedTime() {
        if (createdAt == null) {
            createdAt = new Date(timestamp > 0 ? timestamp : System.currentTimeMillis());
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        return sdf.format(createdAt);
    }
}

package com.yuccasoft.yuccascont.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;

public final class SecurityNotificationManager {
    public static final String CHANNEL_ID = "yuccasoft_security";
    public static final String EXTRA_ERROR_ID = "security_error_id";
    public static final String EXTRA_ERROR_CODE = "security_error_code";
    public static final String EXTRA_ERROR_CATEGORY = "security_error_category";
    public static final String EXTRA_ERROR_OCCURRED_AT = "security_error_occurred_at";
    private static final int NOTIFICATION_BASE_ID = 8400;
    private final Context context;

    public SecurityNotificationManager(Context context) {
        this.context = context.getApplicationContext();
        createChannel();
    }

    public boolean canPostNotifications() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        if (!manager.areNotificationsEnabled()) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager platformManager = context.getSystemService(NotificationManager.class);
            NotificationChannel channel = platformManager.getNotificationChannel(CHANNEL_ID);
            return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
        }
        return true;
    }

    public void show(SecurityErrorRecord record) {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (!canPostNotifications()) {
            return;
        }
        int notificationId = notificationIdFor(record.getErrorCode());
        Intent destination = new Intent(context, MainActivity.class)
                .setAction("com.yuccasoft.yuccascont.OPEN_SECURITY." + record.getId())
                .putExtra(EXTRA_ERROR_ID, record.getId())
                .putExtra(EXTRA_ERROR_CODE, record.getErrorCode().name())
                .putExtra(EXTRA_ERROR_CATEGORY, record.getCategory())
                .putExtra(EXTRA_ERROR_OCCURRED_AT, record.getOccurredAt())
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, notificationId,
                destination, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_security_notification)
                .setContentTitle(context.getString(R.string.security_notification_title))
                .setContentText(context.getString(R.string.security_notification_message))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(
                        context.getString(R.string.security_notification_message)))
                .setCategory(NotificationCompat.CATEGORY_ERROR)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification.build());
        } catch (SecurityException ignored) {
        }
    }

    public void showUnresolved() {
        for (SecurityErrorRecord record : new SecurityErrorRepository(context).getUnresolved()) {
            show(record);
        }
    }

    public void cancel(SecurityErrorRecord record) {
        NotificationManagerCompat.from(context).cancel(
            notificationIdFor(record.getErrorCode()));
    }

    public void cancelAll() {
        for (com.yuccasoft.yuccascont.security.exception.SecurityException.Code code
                : com.yuccasoft.yuccascont.security.exception.SecurityException.Code.values()) {
            NotificationManagerCompat.from(context).cancel(notificationIdFor(code));
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.security_notification_channel),
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.security_notification_channel_description));
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }

    public static int notificationIdFor(
            com.yuccasoft.yuccascont.security.exception.SecurityException.Code code) {
        switch (code) {
            case KEY_NOT_FOUND:
                return NOTIFICATION_BASE_ID + 1;
            case KEY_UNAVAILABLE:
                return NOTIFICATION_BASE_ID + 2;
            case KEY_INVALIDATED:
                return NOTIFICATION_BASE_ID + 3;
            case CERTIFICATE_INVALID:
                return NOTIFICATION_BASE_ID + 4;
            case ISSUER_UNAVAILABLE:
                return NOTIFICATION_BASE_ID + 5;
            case OPERATION_UNAVAILABLE:
                return NOTIFICATION_BASE_ID + 6;
            case INITIALIZATION_FAILED:
            default:
                return NOTIFICATION_BASE_ID + 7;
        }
    }
}
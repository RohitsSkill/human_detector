package com.example.humandetector;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.RequiresApi;
import androidx.core.app.NotificationCompat;

public class ForegroundService extends Service {

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundServiceNotification();
        // Start your detection logic here (e.g., CameraX, ML model, etc.)
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private void startForegroundServiceNotification() {
        String channelId = "detection_channel";
        NotificationChannel channel = new NotificationChannel(
                channelId,
                "Human Detection",
                NotificationManager.IMPORTANCE_LOW
        );

        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);

        Notification notification = new NotificationCompat.Builder(this, channelId)
                .setContentTitle("Human Detection Active")
                .setContentText("Detecting human presence using camera")
                .setSmallIcon(R.drawable.ic_launcher_background)
                .build();

        startForeground(1, notification); // <- This is the key line!
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Optional: do detection work here instead of onCreate
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null; // Not binding
    }
}

package com.zaquimessenger.mobile;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/** Keeps a lightweight WebSocket alive so calls ring even when the app UI is closed. */
public class RingService extends Service {
    private static final String[] SERVERS = {
        "wss://zaquimessengermobile-server.ethiodeploy.app/ws?token=",
        "wss://zaquimessengermobile-server.ethiodeploy.xyz/ws?token="
    };
    private WebSocket ws;
    private int serverIdx = 0;
    private volatile boolean running = false;
    private volatile boolean reconnectScheduled = false;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(1, buildOngoing());
        if (!running) { running = true; connect(); }
        return START_STICKY;
    }

    private Notification buildOngoing() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel("zmm_service", "ZaquiMessenger", NotificationManager.IMPORTANCE_LOW));
            NotificationChannel calls = new NotificationChannel("zmm_calls", "Incoming calls", NotificationManager.IMPORTANCE_HIGH);
            calls.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE), null);
            nm.createNotificationChannel(calls);
            nm.createNotificationChannel(new NotificationChannel("zmm_messages", "Messages", NotificationManager.IMPORTANCE_DEFAULT));
        }
        return new NotificationCompat.Builder(this, "zmm_service")
            .setContentTitle("ZaquiMessenger")
            .setContentText("Ready for messages and calls")
            .setSmallIcon(android.R.drawable.sym_call_outgoing)
            .setOngoing(true)
            .build();
    }

    private void connect() {
        SharedPreferences prefs = getSharedPreferences("zmm", MODE_PRIVATE);
        String token = prefs.getString("token", null);
        if (token == null) { running = false; stopSelf(); return; }
        OkHttpClient client = new OkHttpClient.Builder()
            .pingInterval(25, TimeUnit.SECONDS).build();
        Request req = new Request.Builder().url(SERVERS[serverIdx % SERVERS.length] + token).build();
        ws = client.newWebSocket(req, new WebSocketListener() {
            @Override public void onMessage(WebSocket webSocket, String text) {
                try {
                    JSONObject msg = new JSONObject(text);
                    String type = msg.optString("type");
                    if ("call".equals(type)) {
                        JSONObject data = msg.optJSONObject("data");
                        if (data != null && "offer".equals(data.optString("kind")) && !data.optBoolean("restart")) {
                            ring(msg.optString("fromUsername", "Someone"), data.optBoolean("video"));
                        }
                    } else if ("message".equals(type)) {
                        int myId = getSharedPreferences("zmm", MODE_PRIVATE).getInt("userId", -1);
                        // Server echoes our own sent messages to our other devices; don't notify for those.
                        if (msg.optInt("from", -2) != myId) {
                            notifyMessage(msg.optString("fromUsername", "ZaquiMessenger"), msg.optString("body", ""));
                        }
                    }
                } catch (Exception ignored) {}
            }
            @Override public void onFailure(WebSocket webSocket, Throwable t, Response r) { retry(); }
            @Override public void onClosed(WebSocket webSocket, int code, String reason) { retry(); }
        });
    }

    private void retry() {
        if (!running || reconnectScheduled) return;
        reconnectScheduled = true;
        serverIdx++;
        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            reconnectScheduled = false;
            if (running) connect();
        }, 5000);
    }

    private void ring(String who, boolean video) {
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 2, open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        Notification n = new NotificationCompat.Builder(this, "zmm_calls")
            .setContentTitle((video ? "Video call" : "Voice call") + " from " + who)
            .setContentText("Tap to answer in ZaquiMessenger")
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setSound(sound)
            .setVibrate(new long[]{0, 500, 300, 500})
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build();
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(2, n);
    }

    private void notifyMessage(String who, String body) {
        if (body.startsWith("[voice]")) body = "🎤 Voice message";
        else if (body.startsWith("[sticker]")) body = body.substring(9);
        else if (body.startsWith("[react]")) body = body.substring(7);
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 3, open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new NotificationCompat.Builder(this, "zmm_messages")
            .setContentTitle(who).setContentText(body)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentIntent(pi).setAutoCancel(true).build();
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(3, n);
    }

    @Override public void onDestroy() {
        running = false;
        if (ws != null) ws.close(1000, "bye");
        super.onDestroy();
    }
}

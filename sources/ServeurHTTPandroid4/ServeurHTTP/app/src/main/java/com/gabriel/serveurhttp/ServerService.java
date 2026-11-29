package com.gabriel.serveurhttp;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.Environment;
import android.net.Uri;
import android.content.SharedPreferences;

import java.io.File;

public class ServerService extends Service {

    private FileServer server;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        SharedPreferences prefs = getSharedPreferences("server", MODE_PRIVATE);
        prefs.edit().putBoolean("server_running", true).apply();

        String customPath = prefs.getString("custom_path", null);
        String safUri = prefs.getString("saf_uri", null);

        File root = null;
        Uri uri = null;

        // Android 11+
        if (Build.VERSION.SDK_INT >= 30) {
            if (Environment.isExternalStorageManager() && customPath != null && !customPath.isEmpty()) {
                File test = new File(customPath);
                if (test.exists() && test.isDirectory()) {
                    root = test;
                }
            } else if (safUri != null) {
                uri = Uri.parse(safUri);
            } else if (Environment.isExternalStorageManager()) {
                root = new File("/storage/emulated/0/ServeurSite");
                root.mkdirs();
            }
        }
        // Android < 11
        else {
            if (customPath != null && !customPath.isEmpty()) {
                File test = new File(customPath);
                if (test.exists() && test.isDirectory()) {
                    root = test;
                }
            } else {
                root = new File("/sdcard/ServeurSite");
                root.mkdirs();
            }
        }

        server = new FileServer(this, root, uri);

        try {
            server.start();
        } catch (Exception e) {
            e.printStackTrace();
        }

		String ip = getLocalIp();
		String url = "http://" + ip + ":8080";
		
		// Intent pour copier l'URL
		Intent copyIntent = new Intent(this, CopyUrlReceiver.class);
		copyIntent.putExtra("url", url);

		int flagsPI = PendingIntent.FLAG_UPDATE_CURRENT;
		if (Build.VERSION.SDK_INT >= 23) flagsPI |= PendingIntent.FLAG_IMMUTABLE;

		PendingIntent copyPending = PendingIntent.getBroadcast(
			this,
			1,
			copyIntent,
			flagsPI
		);

        // Intent pour ouvrir l'app
		Intent openIntent = new Intent(this, MainActivity.class);
		openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

		int flagsOpen = PendingIntent.FLAG_UPDATE_CURRENT;
		if (Build.VERSION.SDK_INT >= 23) flagsOpen |= PendingIntent.FLAG_IMMUTABLE;

		PendingIntent pendingIntent = PendingIntent.getActivity(
			this,
			0,
			openIntent,
			flagsOpen
		);

        // Builder
		Notification.Builder builder =
			Build.VERSION.SDK_INT >= 26 ?
			new Notification.Builder(this, "server") :
			new Notification.Builder(this);

        // Bouton copier
		builder.addAction(
			R.drawable.ic_http,
			"Copier URL",
			copyPending
		);

		String pathInfo = (root != null)
			? root.getAbsolutePath()
			: (safUri != null ? safUri : "Aucun dossier");

        // Notification finale
		Notification notif = builder
			.setContentTitle("Serveur HTTP actif")
			.setStyle(new Notification.BigTextStyle()
					  .bigText("URL : " + url + "\nDossier : " + pathInfo)
					  )
			.setSmallIcon(R.drawable.ic_http)
			.setContentIntent(pendingIntent)
			.setOngoing(true)
			.build();

		startForeground(1, notif);

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        SharedPreferences prefs = getSharedPreferences("server", MODE_PRIVATE);
        prefs.edit().putBoolean("server_running", false).apply();

        if (server != null) server.stop();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
	
	private String getLocalIp() {
		try {
			java.util.Enumeration<java.net.NetworkInterface> interfaces =
                java.net.NetworkInterface.getNetworkInterfaces();

			while (interfaces.hasMoreElements()) {
				java.net.NetworkInterface iface = interfaces.nextElement();
				java.util.Enumeration<java.net.InetAddress> addresses = iface.getInetAddresses();

				while (addresses.hasMoreElements()) {
					java.net.InetAddress addr = addresses.nextElement();

					if (!addr.isLoopbackAddress() && addr instanceof java.net.Inet4Address) {
						return addr.getHostAddress();
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		return "0.0.0.0";
	}
}

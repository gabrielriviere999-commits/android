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

		if (Environment.isExternalStorageManager() && customPath != null && !customPath.isEmpty()) {
			File test = new File(customPath);
			if (test.exists() && test.isDirectory()) {
				root = test;
			}
		}
		else if (safUri != null) {
			uri = Uri.parse(safUri);
		}
		else if (Environment.isExternalStorageManager()) {
			root = new File("/storage/emulated/0/ServeurSite");
			root.mkdirs();
		}

		server = new FileServer(this, root, uri);

		try {
			server.start();
		} catch (Exception e) {
			e.printStackTrace();
		}

		if (Build.VERSION.SDK_INT >= 26) {
			NotificationChannel chan = new NotificationChannel(
				"server",
				"Serveur HTTP",
				NotificationManager.IMPORTANCE_LOW
			);
			NotificationManager nm = getSystemService(NotificationManager.class);
			nm.createNotificationChannel(chan);
		}

		// Ajout de l’URL du serveur
		String ip = getLocalIp();
		String url = "http://" + ip + ":8080";

		String pathInfo = (root != null)
			? root.getAbsolutePath()
			: (safUri != null ? safUri.toString() : "Aucun dossier");

		Intent openIntent = new Intent(this, MainActivity.class);
		openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

		PendingIntent pendingIntent = PendingIntent.getActivity(
			this,
			0,
			openIntent,
			PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
		);

		// Intent pour copier l'URL
		Intent copyIntent = new Intent(this, CopyUrlReceiver.class);
		copyIntent.putExtra("url", url);

		PendingIntent copyPending = PendingIntent.getBroadcast(
			this,
			1,
			copyIntent,
			PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
		);

		Notification.Builder builder;

		if (Build.VERSION.SDK_INT >= 26) {
			builder = new Notification.Builder(this, "server");
		} else {
			builder = new Notification.Builder(this);
		}

// Ajouter le bouton Copier URL
		builder.addAction(
			R.drawable.ic_copy,
			"Copier URL",
			copyPending
		);

		Notification notif = builder
			.setContentTitle("Serveur HTTP actif")
			.setContentText("URL : " + url)
			.setSmallIcon(R.drawable.ic_http)
			.setContentIntent(pendingIntent)
			.setStyle(new Notification.BigTextStyle()
					  .bigText("URL : " + url + "\nDossier : " + pathInfo)
					  )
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
			java.util.Enumeration<java.net.NetworkInterface> interfaces = java.net.NetworkInterface.getNetworkInterfaces();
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

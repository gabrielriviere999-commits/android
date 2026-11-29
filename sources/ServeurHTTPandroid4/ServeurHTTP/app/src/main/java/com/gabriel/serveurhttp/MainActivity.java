package com.gabriel.serveurhttp;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.os.Build;
import android.os.Environment;
import android.content.SharedPreferences;

public class MainActivity extends Activity {

    private static final int REQ_SAF = 42;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        final EditText editPath = findViewById(R.id.editPath);
        final Button savePath = findViewById(R.id.btnSavePath);
        final Button choose = findViewById(R.id.btnChooseFolder);
        final Button start = findViewById(R.id.btnStart);
        final Button stop = findViewById(R.id.btnStop);

		final TextView txtIp = findViewById(R.id.txtIp);
		final Button btnCopyIp = findViewById(R.id.btnCopyIp);

        // Afficher l'IP actuelle
		String ip = getLocalIp();
		final String url = "http://" + ip + ":8080";
		txtIp.setText("URL : " + url);
		
        final SharedPreferences prefs = getSharedPreferences("server", MODE_PRIVATE);

        editPath.setText(prefs.getString("custom_path", ""));

        boolean running = prefs.getBoolean("server_running", false);
        updateButtons(start, stop, running);

        // Android 11+ : demande MANAGE_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager()) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivity(intent);
            }
        }

        savePath.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String path = editPath.getText().toString().trim();
					prefs.edit().putString("custom_path", path).apply();
				}
			});

        choose.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (Build.VERSION.SDK_INT >= 21) {
						Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
						startActivityForResult(intent, REQ_SAF);
					}
				}
			});

        start.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					startService(new Intent(MainActivity.this, ServerService.class));
					prefs.edit().putBoolean("server_running", true).apply();
					updateButtons(start, stop, true);
					
					String ip = getLocalIp();
					String url = "http://" + ip + ":8080";
					txtIp.setText("URL : " + url);
				}
			});

        stop.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					stopService(new Intent(MainActivity.this, ServerService.class));
					prefs.edit().putBoolean("server_running", false).apply();
					updateButtons(start, stop, false);
					
					String ip = getLocalIp();
					String url = "http://" + ip + ":8080";
					txtIp.setText("URL : " + url);
				}
			});
			
		btnCopyIp.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String ip = getLocalIp();
					String url = "http://" + ip + ":8080";

					android.content.ClipboardManager cm =
						(android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);

					cm.setPrimaryClip(android.content.ClipData.newPlainText("URL Serveur", url));

					android.widget.Toast.makeText(MainActivity.this, "URL copiée", android.widget.Toast.LENGTH_SHORT).show();
				}
			});
    }

    private void updateButtons(Button start, Button stop, boolean running) {
        start.setEnabled(!running);
        stop.setEnabled(running);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {

        if (Build.VERSION.SDK_INT >= 21) {
            if (requestCode == REQ_SAF && resultCode == RESULT_OK) {

                Uri uri = data.getData();

                getContentResolver().takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                );

                SharedPreferences prefs = getSharedPreferences("server", MODE_PRIVATE);
                prefs.edit().putString("saf_uri", uri.toString()).apply();
            }
        }

        super.onActivityResult(requestCode, resultCode, data);
    }
	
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

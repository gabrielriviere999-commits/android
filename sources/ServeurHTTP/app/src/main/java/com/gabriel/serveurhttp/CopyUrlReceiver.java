package com.gabriel.serveurhttp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import android.content.ClipboardManager;
import android.content.ClipData;

public class CopyUrlReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        String url = intent.getStringExtra("url");
        if (url == null) return;

        ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("URL Serveur", url));

        Toast.makeText(context, "URL copiée : " + url, Toast.LENGTH_SHORT).show();
    }
}

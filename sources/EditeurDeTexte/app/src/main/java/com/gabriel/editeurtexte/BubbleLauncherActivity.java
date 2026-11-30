package com.gabriel.editeurtexte;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
public class BubbleLauncherActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent fichierIntent = getIntent();
                Uri uri = fichierIntent.getData();
                if (uri != null) {
                    grantUriPermission(getPackageName(), uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    // Transmettre le fichier à la bulle déjà ouverte
                    Intent broadcast = new Intent("com.gabriel.editeurtexte.OPEN_BUBBLE_FILE");
                    broadcast.setPackage(getPackageName());
                    broadcast.putExtra("FICHIER_URI", uri.toString());
                    sendBroadcast(broadcast);
                }
                // Créer ou actualiser la notification de bulle
                BubbleHelper.creerBulle(this, fichierIntent);
            } catch (Exception e) {
                Toast.makeText(this, "Erreur : " + e.toString(), Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
}

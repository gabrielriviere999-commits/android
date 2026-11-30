package com.gabriel.editeurtexte;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.content.ClipData;
import android.net.Uri;
import android.widget.Toast;
public class BubbleLauncherActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent fichierIntent = getIntent();
                // Récupérer l'URI du fichier
                Uri uri = fichierIntent.getData();
                // Cas particulier du menu Partager
                if (uri == null &&
                    Intent.ACTION_SEND.equals(fichierIntent.getAction())) {
                    Object extra = fichierIntent.getParcelableExtra(Intent.EXTRA_STREAM);
                    if (extra instanceof Uri) {uri = (Uri) extra;}
                }
                // Vérifier également ClipData
                if (uri == null && fichierIntent.getClipData() != null) {
                    ClipData clip = fichierIntent.getClipData();
                    if (clip.getItemCount() > 0) {uri = clip.getItemAt(0).getUri();}
                }
                if (uri != null) {
                    // Autoriser l'accès au fichier
                    grantUriPermission(getPackageName(), uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    // Transmettre le fichier à la bulle
                    Intent broadcast = new Intent("com.gabriel.editeurtexte.OPEN_BUBBLE_FILE");
                    broadcast.setPackage(getPackageName());
                    broadcast.putExtra("FICHIER_URI", uri.toString());
                    broadcast.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    if (Build.VERSION.SDK_INT >= 16) {broadcast.setClipData(ClipData.newRawUri("Fichier", uri));}
                    sendBroadcast(broadcast);
                }
                // Créer ou actualiser la notification
                BubbleHelper.creerBulle(this, fichierIntent);
            } catch (Exception e) {Toast.makeText(this, "Erreur : " + e.toString(), Toast.LENGTH_LONG).show();}
        }
        finish();
    }
}

package com.gabriel.editeurtexte;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.content.ClipData;
import android.net.Uri;
import android.widget.Toast;
import java.util.ArrayList;
public class BubbleLauncherActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent fichierIntent = getIntent();
                ArrayList<Uri> fichiers = new ArrayList<Uri>();
                // Ouverture classique d'un fichier
                Uri uri = fichierIntent.getData();
                if (uri != null) {fichiers.add(uri);}
                // Partage d'un seul fichier
                if (Intent.ACTION_SEND.equals(fichierIntent.getAction())) {
                    Uri uriPartage = (Uri) fichierIntent.getParcelableExtra(Intent.EXTRA_STREAM);
                    if (uriPartage != null && !fichiers.contains(uriPartage)) {fichiers.add(uriPartage);}
                }
                // Partage de plusieurs fichiers
                if (Intent.ACTION_SEND_MULTIPLE.equals(fichierIntent.getAction())) {
                    ArrayList<Uri> liste = fichierIntent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                    if (liste != null) {
                        for (int i = 0; i < liste.size(); i++) {
                            Uri u = liste.get(i);
                            if (u != null && !fichiers.contains(u)) {fichiers.add(u);}
                        }
                    }
                }
                // Vérifier également ClipData
                ClipData clip = fichierIntent.getClipData();
                if (clip != null) {
                    for (int i = 0; i < clip.getItemCount(); i++) {
                        Uri u = clip.getItemAt(i).getUri();
                        if (u != null && !fichiers.contains(u)) {fichiers.add(u);}
                    }
                }
                // Préparer la liste des URI sous forme de texte
                ArrayList<String> fichiersTexte =
                    new ArrayList<String>();
                for (int i = 0; i < fichiers.size(); i++) {
                    Uri u = fichiers.get(i);
                    grantUriPermission(getPackageName(), u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    fichiersTexte.add(u.toString());
                }
                // Transmettre les fichiers à la bulle déjà ouverte
                if (fichiersTexte.size() > 0) {
                    Intent broadcast = new Intent("com.gabriel.editeurtexte.OPEN_BUBBLE_FILE");
                    broadcast.setPackage(getPackageName());
                    broadcast.putStringArrayListExtra("FICHIERS_URI", fichiersTexte);
                    broadcast.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    if (Build.VERSION.SDK_INT >= 16) {
                        ClipData clipBroadcast = null;
                        for (int i = 0; i < fichiers.size(); i++) {
                            Uri u = fichiers.get(i);
                            if (clipBroadcast == null) {clipBroadcast = ClipData.newRawUri("Fichier", u);}
                            else {clipBroadcast.addItem(new ClipData.Item(u));}
                        }
                        if (clipBroadcast != null) {broadcast.setClipData(clipBroadcast);}
                    }
                    sendBroadcast(broadcast);
                }
                // Créer ou actualiser la notification de bulle
                BubbleHelper.creerBulle(this, fichierIntent);
            } catch (Exception e) {Toast.makeText(this, "Erreur : " + e.toString(), Toast.LENGTH_LONG).show();}
        }
        finish();
    }
}

package com.gabriel.visionneuseimages;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import java.util.ArrayList;
public class BubbleReceiver {
    public interface FichierListener {void ouvrirFichier(String uri);}
    private BroadcastReceiver receiver;
    private boolean enregistre = false;
    public void enregistrer(Context context, final FichierListener listener) {
        if (enregistre) {return;}
        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null) {return;}
                ArrayList<String> fichiers = intent.getStringArrayListExtra("FICHIERS_URI");
                if (fichiers != null && listener != null) {
                    for (int i = 0; i < fichiers.size(); i++) {
                        String uri = fichiers.get(i);
                        if (uri != null) {listener.ouvrirFichier(uri);}
                    }
                    return;
                }
                String uri = intent.getStringExtra("FICHIER_URI");
                if (uri != null && listener != null) {
                    listener.ouvrirFichier(uri);
                }
            }
        };
        IntentFilter filtre = new IntentFilter(
            "com.gabriel.visionneuseimages.OPEN_BUBBLE_FILE"
        );
        if (android.os.Build.VERSION.SDK_INT >= 33) {context.registerReceiver(receiver, filtre, null, null, 4);
        } else {context.registerReceiver(receiver, filtre);}
        enregistre = true;
    }
    public void desinscrire(Context context) {
        if (receiver != null && enregistre) {
            try {context.unregisterReceiver(receiver);}
            catch (IllegalArgumentException e) {
                // Le récepteur était déjà désinscrit.
            }
            receiver = null;
            enregistre = false;
        }
    }
}

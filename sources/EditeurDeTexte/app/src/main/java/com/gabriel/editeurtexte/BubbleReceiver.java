package com.gabriel.editeurtexte;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import java.util.ArrayList;
public class BubbleReceiver {
    public interface FichierListener {
        void ouvrirFichier(String uri);
    }
    private BroadcastReceiver receiver;
    public void enregistrer(Context context, final FichierListener listener) {
        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                ArrayList<String> fichiers = intent.getStringArrayListExtra("FICHIERS_URI");
                if (fichiers != null && listener != null) {
                    for (int i = 0; i < fichiers.size(); i++) {
                        String uri = fichiers.get(i);
                        if (uri != null) {listener.ouvrirFichier(uri);}
                    }
                    return;
                }
                // Compatibilité avec l'ancien partage d'un seul fichier
                String uri = intent.getStringExtra("FICHIER_URI");
                if (uri != null && listener != null) {listener.ouvrirFichier(uri);}
            }
        };
        IntentFilter filtre = new IntentFilter("com.gabriel.editeurtexte.OPEN_BUBBLE_FILE");
        context.registerReceiver(receiver, filtre);
    }
    public void desinscrire(Context context) {
        if (receiver != null) {
            context.unregisterReceiver(receiver);
            receiver = null;
        }
    }
}

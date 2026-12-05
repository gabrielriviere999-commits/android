package com.gabriel.panneauwidget;
import android.app.Activity;
import android.os.Bundle;
import android.widget.Toast;
/* Activité intermédiaire appelée pour créer ou actualiser la bulle.
 * Elle ne reçoit plus de fichiers : la bulle affiche le panneau de widgets. */
public class BubbleLauncherActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {BubbleHelper.creerBulle(this);}
        catch (Exception e) {Toast.makeText(this, "Impossible d'ouvrir la bulle : " + e.getMessage(), Toast.LENGTH_LONG).show();}
        finish();
    }
}

package com.gabriel.clavier;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.widget.Toast;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.io.File;
public class ChoisirFichierActivity extends Activity {
    private static final int DEMANDE_FICHIER = 100;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/json");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, DEMANDE_FICHIER);
        } catch (Exception e) {
            Toast.makeText(this, "Impossible d'ouvrir les fichiers", Toast.LENGTH_LONG).show();
            finish();
        }
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == DEMANDE_FICHIER) {
            if (resultCode == RESULT_OK && data != null) {
                Uri uri = data.getData();
                if (uri != null) {copierFichier(uri);}
            } else {
                Toast.makeText(this, "Aucun fichier sélectionné", Toast.LENGTH_SHORT).show();
            }
            finish();
        }
    }
    private void copierFichier(Uri uri) {
        InputStream entree = null;
        FileOutputStream sortie = null;
        try {
            entree = getContentResolver().openInputStream(uri);
            if (entree == null) {throw new Exception("Impossible de lire le fichier");}
            File fichier = new File(getFilesDir(), "emojis.json");
            sortie = new FileOutputStream(fichier);
            byte[] tampon = new byte[4096];
            int nombre;
            while ((nombre = entree.read(tampon)) != -1) {sortie.write(tampon, 0, nombre);}
            sortie.flush();
            Toast.makeText(this, "Fichier JSON importé avec succès !", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Erreur : " + e.toString(), Toast.LENGTH_LONG).show();
        } finally {
            try {
                if (entree != null) entree.close();
            } catch (Exception e) {}
            try {
                if (sortie != null) sortie.close();
            } catch (Exception e) {}
        }
    }
}

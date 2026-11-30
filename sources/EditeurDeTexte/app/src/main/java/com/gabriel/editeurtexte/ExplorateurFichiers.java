package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
public class ExplorateurFichiers {
    public interface FichierListener {void fichierSelectionne(File fichier);}
    private Activity activity;
    private FichierListener listener;
    private AlertDialog dialogue;
    private TextView texteChemin;
    private ListView listeView;
    private Button boutonStockage;
    private ArrayList<File> fichiers;
    private ArrayAdapter<String> adapter;
    private File dossierActuel;
    private boolean afficherFichiersCaches = false;
    public ExplorateurFichiers(
        Activity activity,
        FichierListener listener) {
        this.activity = activity;
        this.listener = listener;
        fichiers = new ArrayList<File>();
    }
    // --- OUVERTURE DE L'EXPLORATEUR --- //
    private static final String PREFS_NOM = "explorateur_fichiers";
    private static final String CLE_DERNIER_DOSSIER = "dernier_dossier";
    private void memoriserDossier() {
        activity.getSharedPreferences(PREFS_NOM, Activity.MODE_PRIVATE)
            .edit()
            .putString(CLE_DERNIER_DOSSIER, dossierActuel.getAbsolutePath())
            .apply();
    }
    private File retrouverDernierDossier() {
        String chemin = activity.getSharedPreferences(PREFS_NOM, Activity.MODE_PRIVATE).getString(CLE_DERNIER_DOSSIER, null);
        if (chemin != null) {
            File dossier = new File(chemin);
            if (dossier.exists() && dossier.isDirectory()) {return dossier;}
        }
        return Environment.getExternalStorageDirectory();
    }
    public void ouvrir() {
        if (!verifierAutorisation()) {return;}
        afficherExplorateur();
    }
    // --- VERIFICATION DE L'AUTORISATION --- //
    private boolean verifierAutorisation() {
        if (Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager()) {
                Toast.makeText(activity, "Autorise l'accès à tous les fichiers.", Toast.LENGTH_LONG).show();
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + activity.getPackageName()));
                    activity.startActivity(intent);
                } catch (Exception e) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    activity.startActivity(intent);
                }
                return false;
            }
        }
        return true;
    }
    private File trouverCarteSD() {
        if (Build.VERSION.SDK_INT < 19) {return null;}
        File[] dossiers = activity.getExternalFilesDirs(null);
        if (dossiers == null) {return null;}
        for (int i = 0; i < dossiers.length; i++) {
            File dossier = dossiers[i];
            if (dossier == null) {continue;}
            String chemin = dossier.getAbsolutePath();
            int positionAndroid = chemin.indexOf("/Android/");
            if (positionAndroid > 0) {
                String racine = chemin.substring(0, positionAndroid);
                // Ne pas confondre avec le stockage interne
                if (!racine.contains("emulated")) {
                    File carteSD = new File(racine);
                    if (carteSD.exists() && carteSD.isDirectory()) {return carteSD;}
                }
            }
        }
        return null;
    }
    // --- AFFICHAGE DE L'EXPLORATEUR --- //
    private void afficherExplorateur() {
        dossierActuel = retrouverDernierDossier();
        LinearLayout principal = new LinearLayout(activity);
        principal.setOrientation(LinearLayout.VERTICAL);
        principal.setPadding(15, 15, 15, 15);
        texteChemin = new TextView(activity);
        texteChemin.setTextSize(13);
        principal.addView(texteChemin);
        LinearLayout boutons = new LinearLayout(activity);
        boutons.setOrientation(LinearLayout.HORIZONTAL);
        Button boutonParent = new Button(activity);
        boutonParent.setText("Parent");
        Button boutonActualiser = new Button(activity);
        boutonActualiser.setText("Actualiser");
        Button boutonCaches = new Button(activity);
        boutonCaches.setText("Caches");
        boutonStockage = new Button(activity);
        boutonStockage.setText("SD / Interne");
        boutons.addView(boutonParent);
        boutons.addView(boutonActualiser);
        boutons.addView(boutonCaches);
        boutons.addView(boutonStockage);
        principal.addView(boutons);
        listeView = new ListView(activity);
        principal.addView(listeView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        AlertDialog.Builder constructeur = new AlertDialog.Builder(activity);
        constructeur.setTitle("Explorateur de fichiers");
        constructeur.setView(principal);
        constructeur.setNegativeButton("Fermer",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {dialog.dismiss();}
            }
        );
        dialogue = constructeur.create();
        dialogue.show();
        boutonParent.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    File parent = dossierActuel.getParentFile();
                    if (parent != null && parent.exists()) {
                        dossierActuel = parent;
                        afficherDossier();
                    }
                }
            });
        boutonActualiser.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {afficherDossier();}
            });
        boutonCaches.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    afficherFichiersCaches = !afficherFichiersCaches;
                    afficherDossier();
                }
            });
        boutonStockage.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    File carteSD = trouverCarteSD();
                    File stockageInterne = Environment.getExternalStorageDirectory();
                    if (carteSD == null) {Toast.makeText(activity, "Carte SD introuvable.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String cheminSD = carteSD.getAbsolutePath();
                    String cheminActuel = dossierActuel.getAbsolutePath();
                    boolean surCarteSD = cheminActuel.equals(cheminSD) || cheminActuel.startsWith(cheminSD + "/");
                    if (surCarteSD) {dossierActuel = stockageInterne;}
                    else {dossierActuel = carteSD;}
                    memoriserDossier();
                    actualiserBoutonStockage();
                    afficherDossier();
                }
            });
        listeView.setOnItemClickListener(
            new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(
                    AdapterView<?> parent,
                    View view,
                    int position,
                    long id) {
                    File fichier = fichiers.get(position);
                    if (fichier.isDirectory()) {
                        dossierActuel = fichier;
                        afficherDossier();
                    } else {
                        if (listener != null) {listener.fichierSelectionne(fichier);}
                        dialogue.dismiss();
                    }
                }
            }
        );
        listeView.setOnItemLongClickListener(
            new AdapterView.OnItemLongClickListener() {
                @Override
                public boolean onItemLongClick(
                    AdapterView<?> parent,
                    View view,
                    int position,
                    long id) {
                    File fichier = fichiers.get(position);
                    afficherInformations(fichier);
                    return true;
                }
            }
        );
        afficherDossier();
    }
    // --- AFFICHAGE DES DOSSIERS ET FICHIERS --- //
    private void afficherDossier() {
        actualiserBoutonStockage();
        memoriserDossier();
        texteChemin.setText(dossierActuel.getAbsolutePath());
        fichiers.clear();
        File[] contenu = dossierActuel.listFiles();
        if (contenu == null) {
            Toast.makeText(activity, "Impossible de lire ce dossier.", Toast.LENGTH_SHORT).show();
            mettreAJourListe();
            return;
        }
        for (int i = 0; i < contenu.length; i++) {
            File fichier = contenu[i];
            if (!afficherFichiersCaches && fichier.isHidden()) {continue;}
            fichiers.add(fichier);
        }
        Collections.sort(fichiers,
            new Comparator<File>() {
                @Override
                public int compare(File f1, File f2) {
                    if (f1.isDirectory() && !f2.isDirectory()) {return -1;}
                    if (!f1.isDirectory() && f2.isDirectory()) {return 1;}
                    return f1.getName().compareToIgnoreCase(f2.getName());
                }
            }
        );
        mettreAJourListe();
    }
    // --- MISE A JOUR DE LA LISTE --- //
    private void mettreAJourListe() {
        ArrayList<String> noms = new ArrayList<String>();
        for (int i = 0; i < fichiers.size(); i++) {
            File fichier = fichiers.get(i);
            if (fichier.isDirectory()) {noms.add("[DOSSIER] " + fichier.getName());}
            else {noms.add(fichier.getName());}
        }
        adapter = new ArrayAdapter<String>(activity, android.R.layout.simple_list_item_1, noms);
        listeView.setAdapter(adapter);
    }
    private void actualiserBoutonStockage() {
        File carteSD = trouverCarteSD();
        if (carteSD == null) {
            boutonStockage.setText("Carte SD indisponible");
            boutonStockage.setEnabled(false);
            return;
        }
        boutonStockage.setEnabled(true);
        String cheminSD = carteSD.getAbsolutePath();
        String cheminActuel = dossierActuel.getAbsolutePath();
        boolean surCarteSD = cheminActuel.equals(cheminSD) || cheminActuel.startsWith(cheminSD + "/");
        if (surCarteSD) {boutonStockage.setText("Carte SD");}
        else {boutonStockage.setText("Stockage Interne");}
    }
    // --- INFORMATIONS SUR UN FICHIER --- //
    private void afficherInformations(File fichier) {
        String type;
        if (fichier.isDirectory()) {
            type = "Dossier";
        } else {
            type = "Fichier";
        }
        String message =
            "Nom : " + fichier.getName()
            + "\nType : " + type
            + "\nChemin : " + fichier.getAbsolutePath()
            + "\nTaille : " + fichier.length() + " octets"
            + "\nModifié : " + fichier.lastModified();
        new AlertDialog.Builder(activity)
            .setTitle("Informations")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show();
    }
}

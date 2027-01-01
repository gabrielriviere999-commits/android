package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.provider.DocumentsContract;
import android.database.Cursor;
import android.view.View;
import android.view.Gravity;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.Editable;
import java.text.SimpleDateFormat;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.Date;
import java.security.MessageDigest;
public class ExplorateurFichiers {
    public interface FichierListener {void fichiersSelectionnes(ArrayList<File> fichiers);}
    private Activity activity;
    private FichierListener listener;
    private AlertDialog dialogue;
    private EditText texteChemin;
    private ListView listeView;
    private Button boutonStockage;
    private ArrayList<File> fichiers;
    private ArrayList<File> fichiersFiltres = new ArrayList<File>();
    private EditText champFiltre;
    private BaseAdapter adapter;
    private ArrayList<File> fichiersSelectionnes = new ArrayList<File>();
    private File dossierActuel;
    private boolean afficherFichiersCaches = false;
    // Éléments à copier ou déplacer
    private ArrayList<File> elementsEnAttente = new ArrayList<File>();
    private boolean modeDeplacement = false;
    private Button boutonColler;
    private Button boutonToutSelectionner;
    private TextView compteurSelection;
    public ExplorateurFichiers(
        Activity activity,
        FichierListener listener) {
        this.activity = activity;
        this.listener = listener;
        fichiers = new ArrayList<File>();
    }
    // Acces SAF a la carte SD autorisee dans GestionFichiers.
    private static final String PREF_SAF = "SafPrefs";
    private static final String CLE_TREE_URI = "tree_sd_uri";
    private Uri uriDocument(File fichier) {
        if (Build.VERSION.SDK_INT < 21 || fichier == null) return null;
        Cursor cursor = null;
        try {
            String chemin = fichier.getCanonicalPath().replace('\\', '/');
            java.util.List<android.content.UriPermission> permissions = activity.getContentResolver().getPersistedUriPermissions();
            for (android.content.UriPermission permission : permissions) {
                if (!permission.isWritePermission()) continue;
                Uri arbre = permission.getUri();
                try {
                    String treeId = DocumentsContract.getTreeDocumentId(arbre);
                    int separateur = treeId.indexOf(':');
                    if (separateur < 0) continue;
                    String volume = treeId.substring(0, separateur);
                    String sousDossier = treeId.substring(separateur + 1);
                    String racine;
                    if (volume.equalsIgnoreCase("primary")) {
                        racine = Environment.getExternalStorageDirectory().getCanonicalPath();
                    } else {
                        racine = new File("/storage/" + volume).getCanonicalPath();
                        File[] externes = activity.getExternalFilesDirs(null);
                        if (externes != null) {
                            for (File externe : externes) {
                                if (externe == null) continue;
                                String cheminExterne = externe.getCanonicalPath();
                                int position = cheminExterne.indexOf("/Android/");
                                if (position < 0) continue;
                                String candidat = cheminExterne.substring(0, position);
                                if (candidat.endsWith("/" + volume)) {
                                    racine = candidat;
                                    break;
                                }
                            }
                        }
                    }
                    racine = racine.replace('\\', '/');
                    if (!chemin.equals(racine) &&
                        !chemin.startsWith(racine + "/")) {
                        continue;
                    }
                    String relatif = chemin.substring(racine.length());
                    while (relatif.startsWith("/")) {relatif = relatif.substring(1);}
                    if (sousDossier.length() > 0) {
                        if (!relatif.equals(sousDossier) &&
                            !relatif.startsWith(sousDossier + "/")) {
                            continue;
                        }
                    }
                    String documentId = treeId;
                    if (relatif.length() > 0) {
                        String[] parties = relatif.split("/");
                        boolean erreur = false;
                        for (int i = 0; i < parties.length; i++) {
                            Uri enfants =
                                DocumentsContract.buildChildDocumentsUriUsingTree(arbre, documentId);
                            cursor = activity.getContentResolver().query(
                                enfants,
                                new String[] {
                                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                                },
                                null, null, null
                            );
                            String prochainId = null;
                            if (cursor != null) {
                                while (cursor.moveToNext()) {
                                    if (parties[i].equals(cursor.getString(1))) {
                                        prochainId = cursor.getString(0);
                                        break;
                                    }
                                }
                                cursor.close();
                                cursor = null;
                            }
                            if (prochainId == null) {
                                erreur = true;
                                break;
                            }
                            documentId = prochainId;
                        }
                        if (erreur) continue;
                    }
                    return DocumentsContract.buildDocumentUriUsingTree(arbre, documentId);
                } catch (Exception e) {
                    if (cursor != null) {
                        cursor.close();
                        cursor = null;
                    }
                }
            }
        } catch (Exception e) {
            android.util.Log.e("ExplorateurSAF", "Erreur URI SAF", e);
        } finally {if (cursor != null) cursor.close();}
        return null;
    }
    private boolean existeSaf(File fichier) {
        Uri uri = uriDocument(fichier);
        if (uri == null) return false;
        Cursor c = null;
        try {
            c = activity.getContentResolver().query(uri, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID}, null, null, null);
            return c != null && c.moveToFirst();
        } catch (Exception e) {return false;}
        finally {if (c != null) c.close();}
    }
    private boolean renommerCompatible(File ancien, File nouveau) {
        if (ancien.renameTo(nouveau)) return true;
        Uri uri = uriDocument(ancien);
        if (uri == null || !ancien.getParentFile().equals(nouveau.getParentFile())) return false;
        try {return DocumentsContract.renameDocument(activity.getContentResolver(), uri, nouveau.getName()) != null;}
        catch (Exception e) {return false;}
    }
    private boolean creerCompatible(File fichier, boolean dossier) {
        try {
            if (dossier ? fichier.mkdir() : fichier.createNewFile()) return true;
        } catch (Exception ignored) {}
        File parent = fichier.getParentFile();
        Uri parentUri = uriDocument(parent);
        if (parentUri == null || !existeSaf(parent)) return false;
        try {
            String type = dossier ? DocumentsContract.Document.MIME_TYPE_DIR : "application/octet-stream";
            return DocumentsContract.createDocument(activity.getContentResolver(), parentUri, type, fichier.getName()) != null;
        } catch (Exception e) {return false;}
    }
    private boolean supprimerCompatible(File fichier) {
        if (!fichier.exists() && !existeSaf(fichier)) return true;
        if (fichier.isDirectory()) {
            File[] contenu = fichier.listFiles();
            if (contenu != null) {
                for (File enfant : contenu) if (!supprimerCompatible(enfant)) return false;
            }
        }
        if (fichier.delete()) return true;
        Uri uri = uriDocument(fichier);
        if (uri == null) return false;
        try {return DocumentsContract.deleteDocument(activity.getContentResolver(), uri);}
        catch (Exception e) {return false;}
    }
    private OutputStream sortieCompatible(File destination) throws IOException {
        try {
            return new FileOutputStream(destination);
        } catch (IOException erreur) {
            Uri uri = uriDocument(destination);
            if (uri != null && existeSaf(destination)) {
                try {
                    OutputStream sortie = activity.getContentResolver().openOutputStream(uri, "wt");
                    if (sortie != null) return sortie;
                } catch (Exception e) {
                    throw new IOException("Ouverture SAF impossible", e);
                }
            }
            File parent = destination.getParentFile();
            if (parent == null) throw erreur;
            Uri parentUri = uriDocument(parent);
            if (parentUri == null || !existeSaf(parent)) {throw new IOException("Dossier parent non autorisé par SAF", erreur);}
            try {
                Uri nouveau = DocumentsContract.createDocument(activity.getContentResolver(), parentUri, "application/octet-stream", destination.getName());
                if (nouveau == null) {throw new IOException("Création SAF impossible");}
                OutputStream sortie = activity.getContentResolver().openOutputStream(nouveau, "wt");
                if (sortie == null) {throw new IOException("Flux SAF indisponible");}
                return sortie;
            } catch (Exception e) {throw new IOException("Impossible d'écrire sur la destination SAF", e);}
        }
    }
    // --- GESTION DES FAVORIS --- //
    private ArrayList<File> favoris = new ArrayList<File>();
    private Button boutonFavoris;
    private Button boutonAjouterFavori;
    private static final String PREFS_FAVORIS = "preferences_favoris";
    private static final String CLE_FAVORIS = "liste_favoris";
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
        // Android 4.4 et versions supérieures
        if (Build.VERSION.SDK_INT >= 19) {
            File[] dossiers = activity.getExternalFilesDirs(null);
            if (dossiers != null) {
                for (int i = 0; i < dossiers.length; i++) {
                    File dossier = dossiers[i];
                    if (dossier == null) continue;
                    String chemin = dossier.getAbsolutePath();
                    int positionAndroid = chemin.indexOf("/Android/");
                    if (positionAndroid > 0) {
                        String racine = chemin.substring(0, positionAndroid);
                        if (!racine.contains("emulated")) {
                            File carteSD = new File(racine);
                            if (carteSD.exists() && carteSD.isDirectory()) {return carteSD;}
                        }
                    }
                }
            }
        }
        // Android 4.2 et 4.3 : chemins classiques
        String[] chemins = {
            "/storage/extSdCard",
            "/storage/sdcard1",
            "/storage/sdcard2",
            "/storage/external_SD",
            "/storage/ext_sd",
            "/mnt/extSdCard",
            "/mnt/sdcard/external_sd",
            "/mnt/sdcard2",
            "/mnt/external_sd",
            "/mnt/ext_sd",
            "/sdcard2"
        };
        for (int i = 0; i < chemins.length; i++) {
            File carteSD = new File(chemins[i]);
            if (carteSD.exists() && carteSD.isDirectory()) {
                if (carteSD.canRead()) {return carteSD;}
            }
        }
        // Dernière tentative : lecture des points de montage
        return rechercherCarteSDDansMontages();
    }
    private File rechercherCarteSDDansMontages() {
        java.io.BufferedReader lecteur = null;
        try {
            lecteur = new java.io.BufferedReader(new java.io.FileReader("/proc/mounts"));
            String ligne;
            while ((ligne = lecteur.readLine()) != null) {
                String[] parties = ligne.split("\\s+");
                if (parties.length < 3) continue;
                String chemin = parties[1];
                String systeme = parties[2];
                // Types de systèmes de fichiers possibles
                if (!systeme.equals("vfat") &&
                    !systeme.equals("exfat") &&
                    !systeme.equals("fuse") &&
                    !systeme.equals("sdcardfs")) {
                    continue;
                }
                // Ne pas sélectionner la mémoire interne
                if (chemin.contains("emulated") ||
                    chemin.equals("/storage/emulated") ||
                    chemin.equals("/sdcard") ||
                    chemin.equals("/mnt/sdcard") ||
                    chemin.equals("/storage/self/primary")) {
                    continue;
                }
                File dossier = new File(chemin.replace("\\040", " "));
                if (dossier.exists() && dossier.isDirectory() && dossier.canRead()) {return dossier;}
            }
        } catch (Exception e) {
            // Aucun point de montage accessible
        } finally {
            try {
                if (lecteur != null) lecteur.close();
            } catch (Exception ignored) {}
        }
        return null;
    }
    // --- AFFICHAGE DE L'EXPLORATEUR --- //
    // Dossier à atteindre via le bouton "Dossier onglet" (null = aucun)
    private File dossierOnglet = null;
    public void definirDossierOnglet(File dossier) {dossierOnglet = dossier;}
    private void afficherExplorateur() {
        dossierActuel = retrouverDernierDossier();
        LinearLayout principal = new LinearLayout(activity);
        principal.setOrientation(LinearLayout.VERTICAL);
        principal.setPadding(15, 15, 15, 15);
        // Barre de chemin modifiable
        LinearLayout barreChemin = new LinearLayout(activity);
        barreChemin.setOrientation(LinearLayout.HORIZONTAL);
        barreChemin.setGravity(Gravity.CENTER_VERTICAL);
        texteChemin = new EditText(activity);
        texteChemin.setTextSize(13);
        texteChemin.setSingleLine(true);
        texteChemin.setInputType(InputType.TYPE_CLASS_TEXT);
        texteChemin.setHint("Entrer un chemin...");
        texteChemin.setSelectAllOnFocus(true);
        barreChemin.addView(texteChemin, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        Button boutonAller = new Button(activity);
        boutonAller.setText("Aller");
        boutonAller.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String chemin = texteChemin.getText().toString().trim();
                    if (chemin.length() == 0) {
                        Toast.makeText(activity, "Entre un chemin.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    File nouveauDossier = new File(chemin);
                    if (nouveauDossier.exists() && nouveauDossier.isDirectory()) {
                        if (nouveauDossier.canRead()) {
                            dossierActuel = nouveauDossier;
                            memoriserDossier();
                            afficherDossier();
                            Toast.makeText(activity, "Dossier ouvert.", Toast.LENGTH_SHORT).show();
                        } else {Toast.makeText(activity, "Accès refusé.", Toast.LENGTH_SHORT).show();}
                    } else {Toast.makeText(activity, "Chemin invalide ou dossier inexistant.", Toast.LENGTH_LONG).show();}
                }
            });
        barreChemin.addView(boutonAller);
        principal.addView(barreChemin);
        // Barre horizontale défilante
        HorizontalScrollView defilement = new HorizontalScrollView(activity);
        defilement.setHorizontalScrollBarEnabled(false);
        defilement.setFillViewport(false);
        // Ligne contenant les six boutons
        LinearLayout boutons = new LinearLayout(activity);
        boutons.setOrientation(LinearLayout.HORIZONTAL);
        // Bouton Parent
        Button boutonParent = new Button(activity);
        boutonParent.setText("↑");
        // Bouton Favoris
        boutonFavoris = new Button(activity);
        boutonFavoris.setText("★ Favoris");
        // Bouton Ajouter aux favoris
        boutonAjouterFavori = new Button(activity);
        boutonAjouterFavori.setText("☆ Ajouter");
        // Bouton "Dossier de l'onglet"
        Button boutonDossierOnglet = new Button(activity);
        boutonDossierOnglet.setText("📁 Onglet");
        // Bouton Actualiser
        Button boutonActualiser = new Button(activity);
        boutonActualiser.setText("Actualiser");
        // Bouton Cachés
        Button boutonCaches = new Button(activity);
        boutonCaches.setText("Cachés");
        // Bouton Stockage
        boutonStockage = new Button(activity);
        boutonStockage.setText("SD / Interne");
        // Bouton Nouveau dossier
        Button boutonNouveauDossier = new Button(activity);
        boutonNouveauDossier.setText("+ Dossier");
        // Bouton Nouveau fichier
        Button boutonNouveauFichier = new Button(activity);
        boutonNouveauFichier.setText("+ Fichier");
        // Bouton Coller
        boutonColler = new Button(activity);
        boutonColler.setText("Coller");
        // Bouton Tout sélectionner
        boutonToutSelectionner = new Button(activity);
        boutonToutSelectionner.setText("Tout sélectionner");
        // Ajout des boutons sur la même ligne
        boutons.addView(boutonParent);
        boutons.addView(boutonFavoris);
        boutons.addView(boutonAjouterFavori);
        boutons.addView(boutonDossierOnglet);
        boutons.addView(boutonActualiser);
        boutons.addView(boutonCaches);
        boutons.addView(boutonStockage);
        boutons.addView(boutonNouveauDossier);
        boutons.addView(boutonNouveauFichier);
        boutons.addView(boutonColler);
        boutons.addView(boutonToutSelectionner);
        compteurSelection = new TextView(activity);
        compteurSelection.setText("Sélection : 0");
        compteurSelection.setTextSize(14);
        compteurSelection.setGravity(Gravity.CENTER_VERTICAL);
        compteurSelection.setPadding(10, 0, 10, 0);
        boutons.addView(compteurSelection);
        // Ajout de la ligne dans le défilement
        defilement.addView(boutons);
        // Ajout du défilement dans l'interface
        principal.addView(defilement);
        // Champ de filtrage
        champFiltre = new EditText(activity);
        champFiltre.setSingleLine(true);
        champFiltre.setTextSize(15);
        champFiltre.setHint("Rechercher un fichier ou dossier...");
        principal.addView(champFiltre);
        champFiltre.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {actualiserFiltre();}
                @Override
                public void afterTextChanged(Editable s) {}
            });
        // Liste des fichiers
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
        boutonFavoris.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {afficherFavoris();}
            });
        boutonAjouterFavori.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {ajouterFavori();}
            });
        boutonDossierOnglet.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (dossierOnglet == null || !dossierOnglet.exists() || !dossierOnglet.isDirectory()) {
                        Toast.makeText(activity, "Dossier du fichier de l'onglet introuvable.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    dossierActuel = dossierOnglet;
                    memoriserDossier();
                    afficherDossier();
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
        boutonNouveauDossier.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {demanderNom(true);}
            }
        );
        boutonNouveauFichier.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {demanderNom(false);}
            }
        );
        boutonColler.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {collerElements();}
            }
        );
        boutonToutSelectionner.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Vérifier si tous les éléments visibles sont déjà sélectionnés
                    boolean toutEstSelectionne = true;
                    for (int i = 0; i < fichiersFiltres.size(); i++) {
                        if (!fichiersSelectionnes.contains(fichiersFiltres.get(i))) {
                            toutEstSelectionne = false;
                            break;
                        }
                    }
                    if (toutEstSelectionne) {
                        // Tout désélectionner parmi les éléments visibles
                        fichiersSelectionnes.removeAll(fichiersFiltres);
                        boutonToutSelectionner.setText("Tout sélectionner");
                        Toast.makeText(activity, "Éléments désélectionnés.", Toast.LENGTH_SHORT).show();
                    } else {
                        // Tout sélectionner parmi les éléments visibles
                        for (int i = 0; i < fichiersFiltres.size(); i++) {
                            File fichier = fichiersFiltres.get(i);
                            if (!fichiersSelectionnes.contains(fichier)) {fichiersSelectionnes.add(fichier);}
                        }
                        boutonToutSelectionner.setText("Tout désélectionner");
                        Toast.makeText(activity, "Éléments sélectionnés.", Toast.LENGTH_SHORT).show();
                    }
                    adapter.notifyDataSetChanged();
                    compteurSelection.setText("Sélection : " + fichiersSelectionnes.size());
                }
            });
        listeView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(
                    AdapterView<?> parent,
                    View view,
                    int position,
                    long id) {
                    File fichier = fichiersFiltres.get(position);
                    if (fichier.isDirectory()) {
                        dossierActuel = fichier;
                        afficherDossier();
                    } else {
                        ArrayList<File> aOuvrir = new ArrayList<File>();
                        if (fichiersSelectionnes.contains(fichier)) {aOuvrir.addAll(fichiersSelectionnes);}
                        else {aOuvrir.add(fichier);}
                        if (listener != null) {listener.fichiersSelectionnes(aOuvrir);}
                        fichiersSelectionnes.clear();
                        dialogue.dismiss();
                    }
                }
            }
        );
        listeView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                @Override
                public boolean onItemLongClick(
                    AdapterView<?> parent,
                    View view,
                    int position,
                    long id) {
                    File fichier = fichiersFiltres.get(position);
                    afficherMenuFichier(fichier);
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
        fichiersSelectionnes.clear();
        compteurSelection.setText("Sélection : 0");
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
        actualiserFiltre();
        adapter = new BaseAdapter() {
            @Override
            public int getCount() {return fichiersFiltres.size();}
            @Override
            public Object getItem(int position) {return fichiersFiltres.get(position);}
            @Override
            public long getItemId(int position) {return position;}
            @Override
            public View getView(int position, View convertView, android.view.ViewGroup parent) {
                final File fichier = fichiersFiltres.get(position);
                LinearLayout ligne = new LinearLayout(activity);
                ligne.setOrientation(LinearLayout.HORIZONTAL);
                ligne.setGravity(Gravity.CENTER_VERTICAL);
                ligne.setPadding(5, 5, 5, 5);
                CheckBox caseSelection = new CheckBox(activity);
                caseSelection.setFocusable(false);
                caseSelection.setFocusableInTouchMode(false);
                caseSelection.setChecked(fichiersSelectionnes.contains(fichier));
                caseSelection.setOnCheckedChangeListener(
                    new android.widget.CompoundButton.OnCheckedChangeListener() {
                        @Override
                        public void onCheckedChanged(
                            android.widget.CompoundButton bouton,
                            boolean coche) {
                            if (coche) {
                                if (!fichiersSelectionnes.contains(fichier)) {fichiersSelectionnes.add(fichier);}
                            } else {fichiersSelectionnes.remove(fichier);}
                            compteurSelection.setText("Sélection : " + fichiersSelectionnes.size());
                        }
                    }
                );
                TextView nom = new TextView(activity);
                nom.setTextSize(16);
                nom.setPadding(10, 5, 5, 5);
                if (fichier.isDirectory()) {nom.setText("[DOSSIER] " + fichier.getName());
                } else {nom.setText(fichier.getName());}
                ligne.addView(caseSelection);
                ligne.addView(nom, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                return ligne;
            }
        };
        listeView.setAdapter(adapter);
        actualiserBoutonToutSelectionner();
    }
    private void demanderNom(final boolean dossier) {
        final EditText saisie = new EditText(activity);
        saisie.setSingleLine(true);
        if (dossier) {saisie.setHint("Nom du dossier");}
        else {saisie.setHint("Nom du fichier (exemple : texte.txt)");}
        new AlertDialog.Builder(activity)
            .setTitle(dossier ? "Nouveau dossier" : "Nouveau fichier")
            .setView(saisie)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Créer",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String nom = saisie.getText().toString().trim();
                    if (nom.length() == 0 || nom.contains("/") || nom.contains("\\")) {
                        Toast.makeText(activity, "Nom invalide.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    File nouveau = new File(dossierActuel, nom);
                    if (nouveau.exists()) {
                        Toast.makeText(activity, "Ce nom existe déjà.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        boolean resultat;
                        resultat = creerCompatible(nouveau, dossier);
                        if (resultat) {
                            Toast.makeText(activity, "Création réussie.", Toast.LENGTH_SHORT).show();
                            afficherDossier();
                        } else {Toast.makeText(activity, "Impossible de créer.", Toast.LENGTH_SHORT).show();}
                    } catch (Exception e) {Toast.makeText(activity, "Erreur : " + e.getMessage(), Toast.LENGTH_LONG).show();}
                }
            }
        )
            .show();
    }
    private void actualiserBoutonStockage() {
        File carteSD = trouverCarteSD();
        if (carteSD == null) {
            boutonStockage.setText("Carte SD indisponible");
            return;
        }
        boutonStockage.setEnabled(true);
        String cheminSD = carteSD.getAbsolutePath();
        String cheminActuel = dossierActuel.getAbsolutePath();
        boolean surCarteSD = cheminActuel.equals(cheminSD) || cheminActuel.startsWith(cheminSD + "/");
        if (surCarteSD) {boutonStockage.setText("Carte SD");}
        else {boutonStockage.setText("Stockage Interne");}
    }
    private void afficherMenuFichier(final File fichier) {
        final String[] options = {
            "Informations",
            "Renommer",
            "Copier",
            "Déplacer",
            "Partager",
            "Supprimer",
            "★ Ajouter aux favoris"
        };
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle(fichier.getName());
        builder.setItems(options, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == 0) {afficherInformations(fichier);}
                    else if (which == 1) {
                        if (fichiersSelectionnes.size() > 1 && fichiersSelectionnes.contains(fichier)) {
                            renommerPlusieurs(new ArrayList<File>(fichiersSelectionnes));
                        } else {renommerFichier(fichier);}
                    }
                    else if (which == 2) {preparerCopie(fichier);}
                    else if (which == 3) {preparerDeplacement(fichier);}
                    else if (which == 4) {partagerFichiers(fichier);}
                    else if (which == 5) {confirmerSuppression(fichier);}
                    else if (which == 6) {ajouterElementFavori(fichier);}
                }
            });
        builder.show();
    }
    private void partagerFichiers(File fichier) {
        ArrayList<File> aPartager = new ArrayList<File>();
        // Si le fichier cliqué fait partie d'une sélection multiple, partager toute la sélection.
        if (fichiersSelectionnes.size() > 1 && fichiersSelectionnes.contains(fichier)) {
            aPartager.addAll(fichiersSelectionnes);
        } else {
            aPartager.add(fichier);
        }
        ArrayList<Uri> uris = new ArrayList<Uri>();
        for (int i = 0; i < aPartager.size(); i++) {
            File f = aPartager.get(i);
            if (f.exists() && f.isFile() && f.canRead()) {uris.add(PartageFichiersProvider.obtenirUri(f, activity.getPackageName()));}
        }
        if (uris.size() == 0) {
            Toast.makeText(activity, "Aucun fichier à partager", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent;
        if (uris.size() == 1) {
            intent = new Intent(Intent.ACTION_SEND);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_STREAM, uris.get(0));
        } else {
            intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            intent.setType("*/*");
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        }
        // Autoriser les applications destinataires à lire les fichiers.
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        // Ajouter les URI dans ClipData pour améliorer la compatibilité.
        ClipData clip = ClipData.newUri(activity.getContentResolver(), "Fichiers partagés", uris.get(0));
        for (int i = 1; i < uris.size(); i++) {clip.addItem(new ClipData.Item(uris.get(i)));}
        intent.setClipData(clip);
        activity.startActivity(Intent.createChooser(intent, "Partager les fichiers"));
    }
    private ProgressDialog creerProgression(String message) {
        ProgressDialog progression = new ProgressDialog(activity);
        progression.setTitle("Veuillez patienter");
        progression.setMessage(message);
        progression.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        progression.setIndeterminate(true);
        progression.setCancelable(false);
        progression.setProgress(0);
        progression.show();
        return progression;
    }
    private interface OperationFichier {boolean executer();}
    private interface FinOperation {void terminer(boolean resultat);}
    private void executerAvecProgression(final String message, final OperationFichier operation, final FinOperation fin) {
        final ProgressDialog progression = creerProgression(message);
        Thread thread = new Thread(new Runnable() {
                @Override
                public void run() {
                    boolean resultat = false;
                    try {resultat = operation.executer();}
                    catch (Exception e) {resultat = false;}
                    final boolean resultatFinal = resultat;
                    activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                progression.dismiss();
                                fin.terminer(resultatFinal);
                            }
                        });
                }
            });
        thread.start();
    }
    private void renommerFichier(final File fichier) {
        final EditText saisie = new EditText(activity);
        saisie.setSingleLine(true);
        saisie.setText(fichier.getName());
        saisie.setSelection(saisie.getText().length());
        new AlertDialog.Builder(activity)
            .setTitle("Renommer")
            .setView(saisie)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Renommer",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String nom = saisie.getText().toString().trim();
                    if (nom.length() == 0 || nom.contains("/") || nom.contains("\\")) {
                        Toast.makeText(activity, "Nom invalide.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    File destination = new File(fichier.getParentFile(), nom);
                    boolean changementCasse = fichier.getName().equalsIgnoreCase(nom) && !fichier.getName().equals(nom);
                    if (destination.exists() && !changementCasse) {
                        Toast.makeText(activity, "Ce nom existe déjà.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    boolean resultat;
                    if (changementCasse) {
                        File temporaire = new File(fichier.getParentFile(), "temp_" + System.nanoTime());
                        resultat = renommerCompatible(fichier, temporaire);
                        if (resultat) {
                            resultat = renommerCompatible(temporaire, destination);
                            if (!resultat) {renommerCompatible(temporaire, fichier);}
                        }
                    } else {resultat = renommerCompatible(fichier, destination);}
                    if (resultat) {
                        fichiersSelectionnes.remove(fichier);
                        afficherDossier();
                    } else {Toast.makeText(activity, "Impossible de renommer.", Toast.LENGTH_SHORT).show();}
                }
            }
        )
            .show();
    }
    private void renommerPlusieurs(final ArrayList<File> selection) {
        final TextView apercu = new TextView(activity);
        apercu.setTextSize(14);
        apercu.setPadding(10, 15, 10, 15);
        apercu.setTextIsSelectable(true);
        final EditText champPrefixe = new EditText(activity);
        champPrefixe.setHint("Préfixe");
        final EditText champSuffixe = new EditText(activity);
        champSuffixe.setHint("Suffixe");
        final EditText champRechercher = new EditText(activity);
        champRechercher.setHint("Texte à rechercher");
        final EditText champRemplacer = new EditText(activity);
        champRemplacer.setHint("Remplacer par");
        final CheckBox caseInsensible = new CheckBox(activity);
        caseInsensible.setText("Recherche insensible à la casse");
        caseInsensible.setChecked(false);
        final android.widget.RadioGroup groupeCasse = new android.widget.RadioGroup(activity);
        groupeCasse.setOrientation(LinearLayout.VERTICAL);
        final android.widget.RadioButton casseInchangee = new android.widget.RadioButton(activity);
        casseInchangee.setText("Casse inchangée");
        casseInchangee.setId(1);
        final android.widget.RadioButton casseMinuscule = new android.widget.RadioButton(activity);
        casseMinuscule.setText("minuscule");
        casseMinuscule.setId(2);
        final android.widget.RadioButton casseMajuscule = new android.widget.RadioButton(activity);
        casseMajuscule.setText("MAJUSCULE");
        casseMajuscule.setId(3);
        groupeCasse.addView(casseInchangee);
        groupeCasse.addView(casseMinuscule);
        groupeCasse.addView(casseMajuscule);
        groupeCasse.check(1);
        LinearLayout contenu = new LinearLayout(activity);
        contenu.setOrientation(LinearLayout.VERTICAL);
        contenu.setPadding(20, 10, 20, 10);
        contenu.addView(apercu);
        contenu.addView(champPrefixe);
        contenu.addView(champSuffixe);
        contenu.addView(champRechercher);
        contenu.addView(champRemplacer);
        contenu.addView(caseInsensible);
        contenu.addView(groupeCasse);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(contenu);
        final Runnable actualiserApercu = new Runnable() {
            @Override
            public void run() {
                String prefixe = champPrefixe.getText().toString();
                String suffixe = champSuffixe.getText().toString();
                String rechercher = champRechercher.getText().toString();
                String remplacer = champRemplacer.getText().toString();
                boolean ignorerCasse = caseInsensible.isChecked();
                StringBuilder texte = new StringBuilder();
                int limite = Math.min(selection.size(), 20);
                for (int i = 0; i < limite; i++) {
                    File fichier = selection.get(i);
                    String nouveauNom = calculerNouveauNom(fichier.getName(), prefixe, suffixe, rechercher, remplacer, ignorerCasse, fichier.isDirectory());
                    nouveauNom = appliquerCasse(nouveauNom, groupeCasse.getCheckedRadioButtonId(), fichier.isDirectory());
                    texte.append(fichier.getName());
                    texte.append(" → ");
                    texte.append(nouveauNom);
                    texte.append("\n\n");
                }
                if (selection.size() > limite) {
                    texte.append("... et ");
                    texte.append(selection.size() - limite);
                    texte.append(" autre(s) élément(s).");
                }
                apercu.setText(texte.toString());
            }
        };
        TextWatcher observateur = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {actualiserApercu.run();}
            @Override
            public void afterTextChanged(Editable s) {}
        };
        champPrefixe.addTextChangedListener(observateur);
        champSuffixe.addTextChangedListener(observateur);
        champRechercher.addTextChangedListener(observateur);
        champRemplacer.addTextChangedListener(observateur);
        caseInsensible.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(android.widget.CompoundButton bouton, boolean coche) {actualiserApercu.run();}
            }
        );
        groupeCasse.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(android.widget.RadioGroup group, int checkedId) {actualiserApercu.run();}
            }
        );
        actualiserApercu.run();
        new AlertDialog.Builder(activity)
            .setTitle("Renommer " + selection.size() + " éléments")
            .setView(scroll)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Renommer", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String prefixe = champPrefixe.getText().toString();
                    String suffixe = champSuffixe.getText().toString();
                    String rechercher = champRechercher.getText().toString();
                    String remplacer = champRemplacer.getText().toString();
                    boolean ignorerCasse = caseInsensible.isChecked();
                    int reussites = 0;
                    int echecs = 0;
                    for (int i = 0; i < selection.size(); i++) {
                        File ancien = selection.get(i);
                        if (!ancien.exists()) {
                            echecs++;
                            continue;
                        }
                        String nouveauNom = calculerNouveauNom(ancien.getName(), prefixe, suffixe, rechercher, remplacer, ignorerCasse, ancien.isDirectory());
                        nouveauNom = appliquerCasse(nouveauNom, groupeCasse.getCheckedRadioButtonId(), ancien.isDirectory());
                        if (nouveauNom.length() == 0 || nouveauNom.contains("/") || nouveauNom.contains("\\")) {
                            echecs++;
                            continue;
                        }
                        if (nouveauNom.equals(ancien.getName())) {
                            continue;
                        }
                        File nouveau = new File(ancien.getParentFile(), nouveauNom);
                        boolean changementCasse = ancien.getName().equalsIgnoreCase(nouveauNom) && !ancien.getName().equals(nouveauNom);
                        boolean resultat;
                        if (changementCasse) {
                            File temporaire = new File(ancien.getParentFile(), "temp_" + System.nanoTime());
                            resultat = renommerCompatible(ancien, temporaire);
                            if (resultat) {
                                resultat = renommerCompatible(temporaire, nouveau);
                                if (!resultat) {renommerCompatible(temporaire, ancien);}
                            }
                        } else {
                            resultat = !nouveau.exists() && renommerCompatible(ancien, nouveau);
                        }
                        if (resultat) {
                            reussites++;
                            fichiersSelectionnes.remove(ancien);
                        } else {echecs++;}
                    }
                    afficherDossier();
                    String message = reussites + " fichier(s) renommé(s).";
                    if (echecs > 0) {message += " " + echecs + " échec(s).";}
                    Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                }
            })
            .show();
    }
    private String appliquerCasse(String nomComplet, int choix, boolean estDossier) {
        String nom = nomComplet;
        String extension = "";
        if (!estDossier) {
            int point = nomComplet.lastIndexOf(".");
            if (point > 0) {
                nom = nomComplet.substring(0, point);
                extension = nomComplet.substring(point);
            }
        }
        if (choix == 2) {nom = nom.toLowerCase(Locale.ROOT);}
        else if (choix == 3) {nom = nom.toUpperCase(Locale.ROOT);}
        return nom + extension;
    }
    private String calculerNouveauNom(String ancienNom, String prefixe, String suffixe, String rechercher, String remplacer, boolean ignorerCasse, boolean estDossier) {
        String nom = ancienNom;
        String extension = "";
        // Pour les fichiers, on sépare le nom de l'extension. Pour les dossiers, on conserve le nom complet.
        if (!estDossier) {
            int point = ancienNom.lastIndexOf(".");
            if (point > 0) {
                nom = ancienNom.substring(0, point);
                extension = ancienNom.substring(point);
            }
        }
        if (rechercher.length() > 0) {
            if (ignorerCasse) {
                String nomMinuscule = nom.toLowerCase(Locale.ROOT);
                String rechercheMinuscule = rechercher.toLowerCase(Locale.ROOT);
                StringBuilder resultat = new StringBuilder();
                int position = 0;
                while (true) {
                    int trouve = nomMinuscule.indexOf(rechercheMinuscule, position);
                    if (trouve < 0) {
                        resultat.append(nom.substring(position));
                        break;
                    }
                    resultat.append(nom.substring(position, trouve));
                    resultat.append(remplacer);
                    position = trouve + rechercher.length();
                }
                nom = resultat.toString();
            } else {nom = nom.replace(rechercher, remplacer);}
        }
        return prefixe + nom + suffixe + extension;
    }
    private void confirmerSuppression(final File fichier) {
        final ArrayList<File> aSupprimer = new ArrayList<File>();
        // Si plusieurs éléments sont cochés, on les prend tous.
        if (fichiersSelectionnes.size() > 1 && fichiersSelectionnes.contains(fichier)) {aSupprimer.addAll(fichiersSelectionnes);}
        else {aSupprimer.add(fichier);}
        int nombre = aSupprimer.size();
        String message;
        if (nombre == 1) {message = "Supprimer définitivement cet élément ?";}
        else {message = "Supprimer définitivement ces " + nombre + " éléments ?";}
        new AlertDialog.Builder(activity)
            .setTitle("Confirmer la suppression")
            .setMessage(message)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Supprimer",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {executerAvecProgression("Suppression en cours...", new OperationFichier() {
                            @Override
                            public boolean executer() {
                                boolean resultat = true;
                                for (int i = 0; i < aSupprimer.size(); i++) {
                                    File element = aSupprimer.get(i);
                                    if (element.exists()) {
                                        if (!supprimerRecursivement(element)) {resultat = false;}
                                    }
                                }
                                return resultat;
                            }
                        },
                        new FinOperation() {
                            @Override
                            public void terminer(boolean resultat) {
                                for (int i = 0; i < aSupprimer.size(); i++) {fichiersSelectionnes.remove(aSupprimer.get(i));}
                                if (resultat) {Toast.makeText(activity, aSupprimer.size() + " élément(s) supprimé(s).", Toast.LENGTH_SHORT).show();}
                                else {Toast.makeText(activity, "Certaines suppressions ont échoué.", Toast.LENGTH_LONG).show();}
                                afficherDossier();
                            }
                        }
                    );
                }
            }
        )
            .show();
    }
    private boolean supprimerRecursivement(File fichier) {
        return supprimerCompatible(fichier);
    }
    private void preparerCopie(File fichier) {
        elementsEnAttente.clear();
        if (fichiersSelectionnes.size() > 1 && fichiersSelectionnes.contains(fichier)) {elementsEnAttente.addAll(fichiersSelectionnes);}
        else {elementsEnAttente.add(fichier);}
        modeDeplacement = false;
        actualiserBoutonColler();
        String message = elementsEnAttente.size() + " élément(s) prêt(s) à être copié(s).";
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
    private void preparerDeplacement(File fichier) {
        elementsEnAttente.clear();
        if (fichiersSelectionnes.size() > 1 && fichiersSelectionnes.contains(fichier)) {elementsEnAttente.addAll(fichiersSelectionnes);}
        else {elementsEnAttente.add(fichier);}
        modeDeplacement = true;
        actualiserBoutonColler();
        String message = elementsEnAttente.size() + " élément(s) prêt(s) à être déplacé(s).";
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
    private void actualiserBoutonColler() {
        if (boutonColler == null) {return;}
        if (elementsEnAttente.size() == 0) {
            boutonColler.setText("Coller");
            boutonColler.setEnabled(false);
        } else {
            if (modeDeplacement) {boutonColler.setText("Coller (Déplacer)");}
            else {boutonColler.setText("Coller (Copier)");}
            boutonColler.setEnabled(true);
        }
    }
    private void collerElements() {
        if (elementsEnAttente.size() == 0) {
            Toast.makeText(activity, "Aucun élément à coller.", Toast.LENGTH_SHORT).show();
            return;
        }
        final ArrayList<File> elements = new ArrayList<File>(elementsEnAttente);
        final boolean deplacement = modeDeplacement;
        int[] compteurs = new int[2];
        // compteurs[0] = réussites
        // compteurs[1] = échecs
        traiterElementCollage(elements, 0, deplacement, compteurs);
    }
    private void traiterElementCollage(
        final ArrayList<File> elements,
        final int position,
        final boolean deplacement,
        final int[] compteurs) {
        if (position >= elements.size()) {
            elementsEnAttente.clear();
            modeDeplacement = false;
            actualiserBoutonColler();
            afficherDossier();
            String message = compteurs[0] + " élément(s) collé(s).";
            if (compteurs[1] > 0) {message += " " + compteurs[1] + " échec(s) ou élément(s) ignoré(s).";}
            Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
            return;
        }
        final File source = elements.get(position);
        final File destination = new File(dossierActuel, source.getName());
        String cheminSource = source.getAbsolutePath();
        String cheminDestination = destination.getAbsolutePath();
        // Empêcher de coller un dossier dans lui-même
        if (cheminDestination.equals(cheminSource) ||
            cheminDestination.startsWith(cheminSource + File.separator)) {
            compteurs[1]++;
            traiterElementCollage(elements, position + 1, deplacement, compteurs);
            return;
        }
        if (!source.exists()) {
            compteurs[1]++;
            traiterElementCollage(elements, position + 1, deplacement, compteurs);
            return;
        }
        // Aucun conflit : collage direct
        if (!destination.exists()) {
            executerAvecProgression(
                deplacement ? "Déplacement en cours..." : "Copie en cours...",
                new OperationFichier() {
                    @Override
                    public boolean executer() {return executerCollage(source, destination, deplacement);}
                },
                new FinOperation() {
                    @Override
                    public void terminer(boolean resultat) {
                        if (resultat) {
                            compteurs[0]++;
                            fichiersSelectionnes.remove(source);
                        }
                        else {compteurs[1]++;}
                        traiterElementCollage(elements, position + 1, deplacement, compteurs);
                    }
                }
            );
            return;
        }
        // Un élément porte déjà ce nom
        new AlertDialog.Builder(activity)
            .setTitle("Élément existe déjà")
            .setMessage("Un élément portant ce nom existe déjà dans le dossier de destination.")
            .setPositiveButton("Remplacer",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    executerAvecProgression(
                        deplacement ? "Déplacement en cours..." : "Copie en cours...",
                        new OperationFichier() {
                            @Override
                            public boolean executer() {
                                if (destination.exists()) {supprimerRecursivement(destination);}
                                return executerCollage(source, destination, deplacement);
                            }
                        },
                        new FinOperation() {
                            @Override
                            public void terminer(boolean resultat) {
                                if (resultat) {
                                    compteurs[0]++;
                                    fichiersSelectionnes.remove(source);
                                } else {compteurs[1]++;}
                                traiterElementCollage(elements, position + 1, deplacement, compteurs);
                            }
                        }
                    );
                }
            })
            .setNegativeButton("Ignorer",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    compteurs[1]++;
                    traiterElementCollage(elements, position + 1, deplacement, compteurs);
                }
            })
            .setCancelable(false)
            .show();
    }
    private boolean executerCollage(
        File source,
        File destination,
        boolean deplacement) {
        boolean resultat = copierRecursivement(source, destination);
        if (!resultat) {return false;}
        if (deplacement) {
            if (!supprimerRecursivement(source)) {return false;}
        }
        return true;
    }
    private boolean copierRecursivement(File source, File destination) {
        if (source.isDirectory()) {
            if (!creerCompatible(destination, true)) {return false;}
            File[] contenu = source.listFiles();
            if (contenu == null) {
                supprimerRecursivement(destination);
                return false;
            }
            for (int i = 0; i < contenu.length; i++) {
                File nouvelElement = new File(destination, contenu[i].getName());
                if (!copierRecursivement(contenu[i], nouvelElement)) {
                    supprimerRecursivement(destination);
                    return false;
                }
            }
            return true;
        }
        InputStream entree = null;
        OutputStream sortie = null;
        try {
            entree = new FileInputStream(source);
            sortie = sortieCompatible(destination);
            byte[] tampon = new byte[8192];
            int longueur;
            while ((longueur = entree.read(tampon)) != -1) {sortie.write(tampon, 0, longueur);}
            sortie.flush();
            return true;
        } catch (IOException e) {
            try {supprimerCompatible(destination);}
            catch (Exception ex) {}
            return false;
        } finally {
            try {
                if (entree != null) {entree.close();}
            } catch (Exception e) {}
            try {
                if (sortie != null) {sortie.close();}
            } catch (Exception e) {}
        }
    }
    private void actualiserBoutonToutSelectionner() {
        if (boutonToutSelectionner == null) return;
        boolean toutEstSelectionne = fichiersFiltres.size() > 0;
        for (int i = 0; i < fichiersFiltres.size(); i++) {
            if (!fichiersSelectionnes.contains(fichiersFiltres.get(i))) {
                toutEstSelectionne = false;
                break;
            }
        }
        if (toutEstSelectionne) {boutonToutSelectionner.setText("Tout désélectionner");}
        else {boutonToutSelectionner.setText("Tout sélectionner");}
    }
    // Charger les favoris
    private void chargerFavoris() {
        favoris.clear();
        String donnees = activity.getSharedPreferences(PREFS_FAVORIS, Activity.MODE_PRIVATE).getString(CLE_FAVORIS, "");
        if (donnees.length() == 0) return;
        String[] chemins = donnees.split("\n");
        for (String chemin : chemins) {
            if (chemin.length() > 0) {favoris.add(new File(chemin));}
        }
    }
    // Enregistrer les favoris
    private void enregistrerFavoris() {
        StringBuilder donnees = new StringBuilder();
        for (int i = 0; i < favoris.size(); i++) {
            if (i > 0) donnees.append("\n");
            donnees.append(favoris.get(i).getAbsolutePath());
        }
        activity.getSharedPreferences(PREFS_FAVORIS, Activity.MODE_PRIVATE).edit()
            .putString(CLE_FAVORIS, donnees.toString())
            .apply();
    }
    // Ajouter le dossier actuel aux favoris
    private void ajouterFavori() {
        // Charger les favoris déjà enregistrés
        chargerFavoris();
        File element = dossierActuel;
        // Vérifier si le dossier estv déjà dans les favoris
        if (favoris.contains(element)) {
            Toast.makeText(activity, "Ce dossier est déjà dans les favoris.", Toast.LENGTH_SHORT).show();
            return;
        }
        // Ajouter le nouveau favori
        favoris.add(element);
        // Enregistrer toute la liste
        enregistrerFavoris();
        Toast.makeText(activity, "Ajouté aux favoris.", Toast.LENGTH_SHORT).show();
    }
    private void ajouterElementFavori(File element) {
        chargerFavoris();
        if (favoris.contains(element)) {
            Toast.makeText(activity, "Cet élément est déjà dans les favoris.", Toast.LENGTH_SHORT).show();
            return;
        }
        favoris.add(element);
        enregistrerFavoris();
        Toast.makeText(activity, element.getName() + " ajouté aux favoris.", Toast.LENGTH_SHORT).show();
    }
    private void afficherFavoris() {
        chargerFavoris();
        final AlertDialog fenetre;
        final LinearLayout contenu = new LinearLayout(activity);
        contenu.setOrientation(LinearLayout.VERTICAL);
        contenu.setPadding(10, 10, 10, 10);
        final ScrollView scroll = new ScrollView(activity);
        scroll.addView(contenu);
        final AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle("★ Favoris");
        builder.setView(scroll);
        builder.setNegativeButton("Fermer", null);
        fenetre = builder.create();
        final Runnable[] actualiser = new Runnable[1];
        actualiser[0] = new Runnable() {
            @Override
            public void run() {
                contenu.removeAllViews();
                if (favoris.size() == 0) {
                    TextView vide = new TextView(activity);
                    vide.setText("Aucun favori enregistré.");
                    vide.setPadding(15, 20, 15, 20);
                    contenu.addView(vide);
                    return;
                }
                for (int i = 0; i < favoris.size(); i++) {
                    final int position = i;
                    final File fichier = favoris.get(i);
                    LinearLayout ligne = new LinearLayout(activity);
                    ligne.setOrientation(LinearLayout.HORIZONTAL);
                    ligne.setGravity(Gravity.CENTER_VERTICAL);
                    // Nom du favori
                    TextView nom = new TextView(activity);
                    nom.setText(
                        (fichier.isDirectory() ? "📁 DOSSIER" : "📄 FICHIER") +
                        "\nNom : " + fichier.getName() +
                        "\nChemin : " + fichier.getAbsolutePath()
                    );
                    nom.setTextSize(14);
                    nom.setPadding(5, 10, 5, 10);
                    ligne.addView(nom, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                    // Bouton monter
                    Button haut = new Button(activity);
                    haut.setText("↑");
                    haut.setEnabled(position > 0);
                    haut.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Collections.swap(favoris, position, position - 1);
                                enregistrerFavoris();
                                actualiser[0].run();
                            }
                        });
                    ligne.addView(haut);
                    // Bouton descendre
                    Button bas = new Button(activity);
                    bas.setText("↓");
                    bas.setEnabled(position < favoris.size() - 1);
                    bas.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Collections.swap(favoris, position, position + 1);
                                enregistrerFavoris();
                                actualiser[0].run();
                            }
                        });
                    ligne.addView(bas);
                    // Bouton supprimer
                    Button supprimer = new Button(activity);
                    supprimer.setText("X");
                    supprimer.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                favoris.remove(position);
                                enregistrerFavoris();
                                actualiser[0].run();
                                Toast.makeText(activity, "Favori supprimé.", Toast.LENGTH_SHORT).show();
                            }
                        });
                    ligne.addView(supprimer);
                    // Ouvrir le favori
                    ligne.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (!fichier.exists()) {
                                    Toast.makeText(activity, "Cet élément n'existe plus.", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                if (fichier.isDirectory()) {
                                    dossierActuel = fichier;
                                    memoriserDossier();
                                    afficherDossier();
                                    fenetre.dismiss();
                                } else {
                                    ArrayList<File> selection = new ArrayList<File>();
                                    selection.add(fichier);
                                    if (listener != null) {listener.fichiersSelectionnes(selection);}
                                    fenetre.dismiss();
                                    dialogue.dismiss();
                                }
                            }
                        });
                    contenu.addView(ligne);
                }
            }
        };
        actualiser[0].run();
        fenetre.show();
    }
    private void actualiserFiltre() {
        String recherche = champFiltre.getText().toString().toLowerCase(Locale.getDefault());
        fichiersFiltres.clear();
        for (int i = 0; i < fichiers.size(); i++) {
            File fichier = fichiers.get(i);
            if (fichier.getName().toLowerCase(Locale.getDefault()).contains(recherche)) {fichiersFiltres.add(fichier);}
        }
        if (adapter != null) {adapter.notifyDataSetChanged();}
        actualiserBoutonToutSelectionner();
    }
    // --- INFORMATIONS SUR UN FICHIER --- //
    private String formaterTaille(long taille) {
        if (taille < 1024) {return taille + " octets";}
        if (taille < 1024 * 1024) {return String.format(Locale.getDefault(), "%.2f Ko", taille / 1024.0);}
        if (taille < 1024L * 1024L * 1024L) {return String.format(Locale.getDefault(), "%.2f Mo", taille / (1024.0 * 1024.0));}
        return String.format(Locale.getDefault(), "%.2f Go", taille / (1024.0 * 1024.0 * 1024.0));
    }
    private void afficherInformations(File fichier) {
        String nom = fichier.getName();
        String chemin = fichier.getAbsolutePath();
        String tailleFichier = "Indisponible";
        String md5 = "Indisponible";
        String dateModification = "Indisponible";
        String type = fichier.isDirectory() ? "Dossier" : "Fichier";
        if (fichier.exists()) {
            if (fichier.isFile()) {
                long taille = fichier.length();
                tailleFichier = formaterTaille(taille);
                try {
                    md5 = calculerMD5(fichier);
                } catch (Exception e) {md5 = "Erreur de calcul";}
            }
            dateModification = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date(fichier.lastModified()));
        }
        // Créer la fenêtre d'informations
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25, 15, 25, 15);
        TextView infos = new TextView(activity);
        infos.setText(
            "Type : " + type +
            "\n\nNom : " + nom +
            "\n\nChemin : " + chemin +
            "\n\nTaille : " + tailleFichier +
            "\n\nMD5 : " + md5 +
            "\n\nDate de modification : " + dateModification
        );
        infos.setTextSize(14);
        infos.setTextIsSelectable(true);
        infos.setPadding(5, 5, 5, 5);
        layout.addView(infos);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(layout);
        new AlertDialog.Builder(activity)
            .setTitle("Informations")
            .setView(scroll)
            .setPositiveButton("Fermer", null)
            .show();
    }
    // Calculer le MD5 d'un fichier
    private String calculerMD5(File fichier) throws Exception {
        InputStream input = new FileInputStream(fichier);
        try {
            return calculerMD5(input);
        } finally {input.close();}
    }
    // Calculer le MD5 à partir d'un flux
    private String calculerMD5(InputStream input) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("MD5");
        byte[] buffer = new byte[8192];
        int longueur;
        try {
            while ((longueur = input.read(buffer)) != -1) {digest.update(buffer, 0, longueur);}
        } finally {input.close();}
        byte[] hash = digest.digest();
        StringBuilder resultat = new StringBuilder();
        for (byte b : hash) {
            resultat.append(String.format(Locale.US, "%02x", b & 0xff));
        }
        return resultat.toString();
    }
}

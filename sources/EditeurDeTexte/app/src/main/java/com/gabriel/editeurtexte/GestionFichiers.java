package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
// Ouvre, enregistre, recharge et décrit les fichiers des onglets.
public class GestionFichiers {
    public static final int REQUEST_OPEN = 100;
    public static final int REQUEST_TREE_SD = 102;
    private static final String PREF_SAF = "SafPrefs";
    private static final String CLE_TREE_URI = "tree_sd_uri";
    private final Activity activity;
    private final GestionnaireOnglets gestion;
    public GestionFichiers(Activity activity, GestionnaireOnglets gestion) {
        this.activity = activity;
        this.gestion = gestion;
    }
    // --- OUVERTURE --- //
    // Ouvrir via le sélecteur SAF
    public void ouvrirViaSaf() {
        Intent intent;
        if (android.os.Build.VERSION.SDK_INT >= 19) {
            intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        } else {
            intent = new Intent(Intent.ACTION_GET_CONTENT);
        }
        intent.setType("*/*");
        try {
            activity.startActivityForResult(Intent.createChooser(intent, "Choisir un fichier"), REQUEST_OPEN);
        } catch (Exception e) {
            Toast.makeText(activity, "Impossible d'ouvrir l'explorateur", Toast.LENGTH_SHORT).show();
        }
    }
    // À appeler depuis MainActivity.onActivityResult
    public void traiterResultat(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null) {return;}
        Uri uri = data.getData();
        if (uri == null) {return;}
        if (android.os.Build.VERSION.SDK_INT >= 19) {
            int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try {
                activity.getContentResolver().takePersistableUriPermission(uri, flags);
            } catch (Exception ignored) {
                // Certains fournisseurs tiers ne gèrent pas les permissions persistantes
            }
        }
        if (requestCode == REQUEST_OPEN) {
            lire(uri);
        } else if (requestCode == REQUEST_TREE_SD) {
            Toast.makeText(activity, "Accès au stockage enregistré, réessayez d'enregistrer", Toast.LENGTH_LONG).show();
        }
    }    
    // Dossier contenant le fichier de l'onglet actif (null sinon)
    public File dossierOngletActif() {
        Onglet onglet = gestion.actuel();
        if (onglet == null || onglet.uri == null) {return null;}
        Uri uri = onglet.uri;
        File fichier = null;
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            fichier = new File(uri.getPath());
        } else {
            String chemin = obtenirCheminPhysique(uri);
            if (chemin.startsWith("/")) {fichier = new File(chemin);}
        }
        if (fichier != null && fichier.exists()) {return fichier.getParentFile();}
        return null;
    }
    // Lire un fichier et l'ouvrir dans un nouvel onglet
    public void lire(Uri uri) {
        try {
            InputStream input;
            if ("file".equals(uri.getScheme())) {
                input = new FileInputStream(new File(uri.getPath()));
            } else {input = activity.getContentResolver().openInputStream(uri);}
            if (input == null) {throw new Exception("Fichier inaccessible");}
            BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
            StringBuilder contenu = new StringBuilder();
            String ligne;
            while ((ligne = reader.readLine()) != null) {
                contenu.append(ligne);
                contenu.append("\n");
            }
            reader.close();
            Onglet onglet = new Onglet(obtenirNomAffiche(uri));
            onglet.uri = uri;
            onglet.contenu = contenu.toString();
            onglet.modifie = false;
            gestion.onglets.add(onglet);
            gestion.afficher(gestion.onglets.size() - 1);
            gestion.actualiserLargeurs();
        } catch (Exception e) {Toast.makeText(activity, "Erreur d'ouverture : " + e.getMessage(), Toast.LENGTH_LONG).show();}
    }
    // --- ENREGISTREMENT --- //
    public void enregistrer() {
        Onglet onglet = gestion.actuel();
        if (onglet == null || onglet.vue == null) {return;}
        onglet.contenu = onglet.vue.getText().toString();
        if (onglet.uri != null) {sauvegarderUri(onglet);} else {
            final EditText nom = new EditText(activity);
            nom.setSingleLine(true);
            nom.setText(onglet.nom);
            nom.setSelection(nom.length());
            new AlertDialog.Builder(activity)
                .setTitle("Enregistrer sous")
                .setMessage("Nom du fichier :")
                .setView(nom)
                .setPositiveButton("Enregistrer",
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String nomFichier = nom.getText().toString().trim();
                        if (nomFichier.length() == 0) {return;}
                        sauvegarderNouveau(gestion.actuel(), nomFichier);
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
        }
    }
    public void demanderAccesCarteSd() {
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            try {
                activity.startActivityForResult(intent, REQUEST_TREE_SD);
            } catch (Exception e) {
                Toast.makeText(activity, "Sélecteur de dossier indisponible", Toast.LENGTH_SHORT).show();
            }
        }
    }
    private Uri trouverDocumentUriDepuisChemin(String cheminFichier) {
        if (android.os.Build.VERSION.SDK_INT < 21) {return null;}
        try {
            File fichier = new File(cheminFichier).getCanonicalFile();
            java.util.List<android.content.UriPermission> permissions = activity.getContentResolver().getPersistedUriPermissions();
            for (android.content.UriPermission permission : permissions) {
                if (!permission.isWritePermission()) {continue;}
                Uri treeUri = permission.getUri();
                String docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri);
                int separateur = docId.indexOf(':');
                if (separateur < 0) {continue;}
                String volume = docId.substring(0, separateur);
                String sousDossier = docId.substring(separateur + 1);
                File racine = new File("/storage/" + volume).getCanonicalFile();
                String chemin = fichier.getPath();
                String cheminRacine = racine.getPath();
                if (!chemin.startsWith(cheminRacine + "/")) {continue;}
                String relatif = chemin.substring(cheminRacine.length() + 1);
                if (sousDossier.length() > 0 &&
                    !relatif.equals(sousDossier) &&
                    !relatif.startsWith(sousDossier + "/")) {
                    continue;
                }
                String nouvelId = volume + ":" + relatif;
                return android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, nouvelId);
            }
        } catch (Exception e) {
            android.util.Log.e("SAF", "Erreur de recherche", e);
        }
        return null;
    }
    private OutputStream ouvrirFluxEcriture(Uri uri) throws Exception {
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            File fichier = new File(uri.getPath());
            try {
                return new FileOutputStream(fichier);
            } catch (Exception e) {
                Uri docUri = trouverDocumentUriDepuisChemin(fichier.getAbsolutePath());
                if (docUri != null) {
                    OutputStream out = activity.getContentResolver().openOutputStream(docUri, "wt");
                    if (out != null) {return out;}
                }
                throw e;
            }
        }
        OutputStream out = activity.getContentResolver().openOutputStream(uri, "wt");
        if (out == null) {throw new Exception("Écriture impossible");}
        return out;
    }
    // Enregistrer tous les onglets ouverts
    public void toutEnregistrer() {
        int enregistres = 0;
        int echecs = 0;
        int nonEnregistres = 0;
        for (int i = 0; i < gestion.onglets.size(); i++) {
            Onglet onglet = gestion.onglets.get(i);
            if (onglet.vue == null) {continue;}
            if (onglet.uri == null) {nonEnregistres++; continue;}
            try {
                onglet.contenu = onglet.vue.getText().toString();
                OutputStream output = ouvrirFluxEcriture(onglet.uri);
                OutputStreamWriter writer = new OutputStreamWriter(output, "UTF-8");
                writer.write(onglet.contenu);
                writer.close();
                onglet.modifie = false;
                enregistres++;
            } catch (Exception e) {echecs++;}
        }
        gestion.actualiserBarre();
        String message = enregistres + " fichier(s) enregistré(s)";
        if (echecs > 0) {message += ", " + echecs + " échec(s)";}
        if (nonEnregistres > 0) {message += ", " + nonEnregistres + " sans fichier ignoré(s)";}
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
    private void sauvegarderUri(Onglet onglet) {
        try {
            OutputStream output = ouvrirFluxEcriture(onglet.uri);
            OutputStreamWriter writer = new OutputStreamWriter(output, "UTF-8");
            writer.write(onglet.contenu);
            writer.close();
            onglet.modifie = false;
            gestion.actualiserBarre();
            Toast.makeText(activity, "Enregistrement terminé", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            if (android.os.Build.VERSION.SDK_INT >= 21
                && "file".equalsIgnoreCase(onglet.uri.getScheme())
                && onglet.uri.getPath() != null
                && onglet.uri.getPath().startsWith("/storage/")) {
                Toast.makeText(activity, "Sélectionnez la racine de la carte SD pour autoriser l'écriture", Toast.LENGTH_LONG).show();
                demanderAccesCarteSd();
            } else {
                Toast.makeText(activity, "Erreur d'enregistrement : " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }
    private void sauvegarderNouveau(Onglet onglet, String nomFichier) {
        try {
            if (!nomFichier.contains(".")) {nomFichier += ".txt";}
            File dossier = new File(android.os.Environment.getExternalStorageDirectory(), "EditeurTexte");
            if (!dossier.exists() && !dossier.mkdirs()) {throw new Exception("Impossible de créer le dossier");}
            File fichier = new File(dossier, nomFichier);
            OutputStream output = new FileOutputStream(fichier);
            OutputStreamWriter writer = new OutputStreamWriter(output, "UTF-8");
            writer.write(onglet.contenu);
            writer.close();
            onglet.nom = nomFichier;
            onglet.uri = Uri.fromFile(fichier);
            onglet.modifie = false;
            gestion.actualiserBarre();
            Toast.makeText(activity, "Fichier enregistré dans EditeurTexte", Toast.LENGTH_LONG).show();
        } catch (Exception e) {Toast.makeText(activity, "Erreur : " + e.getMessage(), Toast.LENGTH_LONG).show();}
    }
    // --- RECHARGEMENT --- //
    public void recharger() {
        final Onglet onglet = gestion.actuel();
        if (onglet == null || onglet.vue == null) {return;}
        if (onglet.uri == null) {
            Toast.makeText(activity, "Ce fichier n'a pas encore été enregistré ou ouvert.", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(activity)
            .setTitle("Recharger le fichier")
            .setMessage("Le contenu actuel sera remplacé par celui du fichier. Continuer ?")
            .setPositiveButton("Recharger",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        InputStream input;
                        if ("file".equals(onglet.uri.getScheme())) {input = new FileInputStream(new File(onglet.uri.getPath()));}
                        else {input = activity.getContentResolver().openInputStream(onglet.uri);}
                        if (input == null) {throw new Exception("Fichier inaccessible");}
                        BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
                        StringBuilder contenu = new StringBuilder();
                        String ligne;
                        while ((ligne = reader.readLine()) != null) {
                            contenu.append(ligne);
                            contenu.append("\n");
                        }
                        reader.close();
                        onglet.contenu = contenu.toString();
                        onglet.modifie = false;
                        onglet.vue.setText(onglet.contenu);
                        int position = Math.min(onglet.positionCurseur, onglet.vue.length());
                        onglet.vue.setSelection(position);
                        onglet.scrollVue.post(new Runnable() {
                                @Override
                                public void run() {
                                    int hauteurContenu = onglet.scrollVue.getChildAt(0).getHeight();
                                    int hauteurVue = onglet.scrollVue.getHeight();
                                    int positionMax = Math.max(0, hauteurContenu - hauteurVue);
                                    onglet.scrollVue.scrollTo(0, Math.min(onglet.positionScroll, positionMax));
                                }
                            });
                        gestion.actualiserBarre();
                        Toast.makeText(activity, "Fichier rechargé", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {Toast.makeText(activity, "Erreur de rechargement : " + e.getMessage(), Toast.LENGTH_LONG).show();}
                }
            })
            .setNegativeButton("Annuler", null)
            .show();
    }
    // --- INFORMATIONS --- //
    public void afficherInformations() {
        Onglet onglet = gestion.actuel();
        if (onglet == null || onglet.vue == null) {return;}
        String nom = onglet.nom;
        String chemin = "Fichier non enregistré";
        String texteComplet = onglet.vue.getText().toString();
        int lignesTotales = texteComplet.split("\n", -1).length;
        int caracteresTotaux = texteComplet.length();
        String texteNettoyeComplet = texteComplet.trim();
        int motsTotaux = 0;
        if (!texteNettoyeComplet.isEmpty()) {motsTotaux = texteNettoyeComplet.split("\\s+").length;}
        String tailleFichier = "Indisponible";
        String md5 = "Indisponible";
        String dateModification = "Indisponible";
        if (onglet.uri != null) {
            Uri uri = onglet.uri;
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                File fichier = new File(uri.getPath());
                chemin = fichier.getAbsolutePath();
                if (fichier.exists()) {
                    long taille = fichier.length();
                    tailleFichier = formaterTaille(taille);
                    dateModification = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date(fichier.lastModified()));
                    try {md5 = calculerMD5(fichier);}
                    catch (Exception e) {md5 = "Erreur de calcul";}
                }
            } else {
                chemin = obtenirCheminPhysique(uri);
                try {
                    android.database.Cursor cursor = activity.getContentResolver().query(uri, new String[] {android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE}, null, null, null);
                    if (cursor != null) {
                        try {
                            if (cursor.moveToFirst()) {
                                int indexNom = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                                int indexTaille = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE);
                                if (indexNom >= 0 && !cursor.isNull(indexNom)) {nom = cursor.getString(indexNom);}
                                if (indexTaille >= 0 && !cursor.isNull(indexTaille)) {
                                    long taille = cursor.getLong(indexTaille);
                                    tailleFichier = formaterTaille(taille);
                                }
                            }
                        } finally {cursor.close();}
                    }
                } catch (Exception e) {android.util.Log.e("FICHIER", "Erreur nom/taille", e);}
                try {
                    android.database.Cursor cursor = activity.getContentResolver().query(uri, new String[] {android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED}, null, null, null);
                    if (cursor != null) {
                        try {
                            if (cursor.moveToFirst()) {
                                int index = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED);
                                if (index >= 0 && !cursor.isNull(index)) {
                                    long timestamp = cursor.getLong(index);
                                    dateModification = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date(timestamp));
                                }
                            }
                        } finally {cursor.close();}
                    }
                } catch (Exception e) {android.util.Log.e("FICHIER", "Erreur date", e);}
                try {
                    InputStream input = activity.getContentResolver().openInputStream(uri);
                    if (input != null) {md5 = calculerMD5(input);}
                } catch (Exception e) {md5 = "Erreur de calcul";}
            }
        }
        // Compter les éléments de la sélection
        int debutSelection = onglet.vue.getSelectionStart();
        int finSelection = onglet.vue.getSelectionEnd();
        int lignesSelectionnees = 0;
        int motsSelectionnes = 0;
        int caracteresSelectionnes = 0;
        long tailleSelection = 0;
        String md5Selection = "Aucune sélection";
        if (debutSelection >= 0 && finSelection >= 0 && debutSelection != finSelection) {
            String selection = onglet.vue.getText().subSequence(Math.min(debutSelection, finSelection), Math.max(debutSelection, finSelection)).toString();
            caracteresSelectionnes = selection.length();
            tailleSelection = selection.getBytes(java.nio.charset.Charset.forName("UTF-8")).length;
            try {
                byte[] donnees = selection.getBytes("UTF-8");
                MessageDigest digest = MessageDigest.getInstance("MD5");
                byte[] hash = digest.digest(donnees);
                StringBuilder resultat = new StringBuilder();
                for (byte b : hash) {resultat.append(String.format(Locale.US, "%02x", b & 0xff));}
                md5Selection = resultat.toString();
            } catch (Exception e) {md5Selection = "Erreur de calcul";}
            lignesSelectionnees = selection.split("\n", -1).length;
            String texteNettoye = selection.trim();
            if (!texteNettoye.isEmpty()) {motsSelectionnes = texteNettoye.split("\\s+").length;}
        }
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25, 15, 25, 15);
        TextView infos = new TextView(activity);
        infos.setText(
            "Nom : " + nom +
            "\n\nChemin : " + chemin +
            "\n\nDate de modification : " + dateModification +
            "\n\nLignes : " + lignesTotales +
            "\nMots : " + motsTotaux +
            "\nCaractères : " + caracteresTotaux +
            "\nTaille : " + tailleFichier +
            "\nMD5 : " + md5 +
            "\n\n=== SÉLECTION ===" +
            "\nLignes : " + lignesSelectionnees +
            "\nMots : " + motsSelectionnes +
            "\nCaractères : " + caracteresSelectionnes +
            "\nTaille : " + formaterTaille(tailleSelection) +
            "\nMD5 : " + md5Selection
        );
        infos.setTextSize(14);
        infos.setTextIsSelectable(true);
        infos.setPadding(5, 5, 5, 5);
        layout.addView(infos);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(layout);
        new AlertDialog.Builder(activity)
            .setTitle("Informations du fichier")
            .setView(scroll)
            .setPositiveButton("Fermer", null)
            .show();
    }
    // --- OUTILS --- //
    private String formaterTaille(long taille) {
        if (taille < 1024) {return taille + " octets";}
        if (taille < 1024 * 1024) {
            return String.format(Locale.getDefault(), "%.2f Ko", taille / 1024.0);
        }
        if (taille < 1024L * 1024L * 1024L) {
            return String.format(Locale.getDefault(), "%.2f Mo", taille / (1024.0 * 1024.0));
        }
        return String.format(Locale.getDefault(), "%.2f Go", taille / (1024.0 * 1024.0 * 1024.0));
    }
    private String obtenirNomFichier(Uri uri) {
        String nom = uri.getLastPathSegment();
        if (nom == null || nom.length() == 0) {nom = "Fichier";}
        if (nom.contains(":")) {nom = nom.substring(nom.lastIndexOf(":") + 1);}
        return nom;
    }
    public String obtenirNomAffiche(Uri uri) {
        if (uri == null) {return "Fichier";}
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            String nom = uri.getLastPathSegment();
            if (nom == null || nom.length() == 0) {return "Fichier";}
            int separateur = nom.lastIndexOf('/');
            if (separateur >= 0) {nom = nom.substring(separateur + 1);}
            if (nom.length() == 0) {return "Fichier";}
            return nom;
        }
        android.database.Cursor cursor = null;
        try {
            cursor = activity.getContentResolver().query(uri, new String[] {android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                        if (index >= 0 && !cursor.isNull(index)) {
                            String nom = cursor.getString(index);
                            if (nom != null && nom.length() > 0) {return nom;}
                        }
                    }
                } finally {cursor.close();}
            }
        } catch (Exception e) {android.util.Log.e("FICHIER", "Erreur nom d'affichage", e);}
        return obtenirNomFichier(uri);
    }
    private String calculerMD5(File fichier) throws Exception {
        InputStream input = new FileInputStream(fichier);
        try {return calculerMD5(input);}
        finally {input.close();}
    }
    private String calculerMD5(InputStream input) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("MD5");
        byte[] buffer = new byte[8192];
        int longueur;
        try {while ((longueur = input.read(buffer)) != -1) {digest.update(buffer, 0, longueur);}}
        finally {input.close();}
        byte[] hash = digest.digest();
        StringBuilder resultat = new StringBuilder();
        for (byte b : hash) {resultat.append(String.format(Locale.US, "%02x", b & 0xff));}
        return resultat.toString();
    }
    public String obtenirCheminPhysique(Uri uri) {
        if (uri == null) {return "Chemin indisponible";}
        if ("file".equalsIgnoreCase(uri.getScheme())) {return uri.getPath();}
        android.database.Cursor cursor = null;
        try {
            cursor = activity.getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex("_data");
                if (index >= 0 && !cursor.isNull(index)) {
                    String chemin = cursor.getString(index);
                    if (chemin != null && chemin.startsWith("/")) {return chemin;}
                }
            }
        } catch (Exception e) {android.util.Log.e("CHEMIN", "Erreur : ", e);}
        finally {if (cursor != null) {cursor.close();}}
        return "Chemin physique indisponible";
    }
}

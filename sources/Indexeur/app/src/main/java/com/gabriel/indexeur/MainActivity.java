package com.gabriel.indexeur;
import android.app.Activity;
import android.os.Build;
import android.provider.DocumentsContract;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import org.json.JSONArray;
import java.io.*;
import java.util.*;
import android.util.Log;
public class MainActivity extends Activity {
    private Spinner spinnerPaths;
    private EditText editNewPath;
    private Button btnAddPath, btnDeletePath, btnIndex, btnExportJson, btnImportJson;
    private TextView txtLog;
    private EditText editJsonPaths;
    private ArrayAdapter<String> adapterPaths;
    private SharedPreferences prefs;
    private File rootFolder;
    private static final int REQUEST_CODE_SAF = 1001;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT < 30) {
            if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    new String[] {
                        android.Manifest.permission.READ_EXTERNAL_STORAGE,
                        android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                    },
                    200
                );
            }
        }
        spinnerPaths = findViewById(R.id.spinner_paths);
        editNewPath = findViewById(R.id.edit_new_path);
        btnAddPath = findViewById(R.id.btn_add_path);
        btnDeletePath = findViewById(R.id.btn_delete_path);
        btnIndex = findViewById(R.id.btn_index);
        Button btnSAF = findViewById(R.id.btn_saf);
        btnSAF.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (Build.VERSION.SDK_INT < 21) {
                        log("SAF nécessite Android 5 ou supérieur.");
                        return;
                    }
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION |
                                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION |
                                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(intent, REQUEST_CODE_SAF);
                }
            });
        txtLog = findViewById(R.id.txt_log);
        // Réception du chemin après initialisation de l'interface
        recevoirChemin(getIntent());
        editJsonPaths = findViewById(R.id.edit_json_paths);
        btnExportJson = findViewById(R.id.btn_export_json);
        btnImportJson = findViewById(R.id.btn_import_json);
        prefs = getSharedPreferences("indexeur", MODE_PRIVATE);
        // Charger les chemins
        List<String> paths = getPaths();
        adapterPaths = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, paths);
        adapterPaths.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPaths.setAdapter(adapterPaths);
        // Restaurer la sélection
        int savedIndex = prefs.getInt("selected_path_index", 0);
        if (savedIndex >= 0 && savedIndex < adapterPaths.getCount()) {
            spinnerPaths.setSelection(savedIndex);
        }
        // Sauvegarder la sélection quand elle change
        spinnerPaths.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    prefs.edit().putInt("selected_path_index", position).apply();
                }
                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });
        // Android 11+ : demander MANAGE_EXTERNAL_STORAGE
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager()) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivity(intent);
            }
        }
        btnAddPath.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String p = editNewPath.getText().toString().trim();
                    if (p.length() == 0) {
                        log("Chemin vide.");
                        return;
                    }
                    addPath(p);
                    adapterPaths.add(p);
                    adapterPaths.notifyDataSetChanged();
                    log("Chemin ajouté : " + p);
                    editNewPath.setText("");
                }
            });
        btnDeletePath.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String selected = (String) spinnerPaths.getSelectedItem();
                    if (selected == null) {
                        log("Aucun chemin sélectionné.");
                        return;
                    }
                    removePath(selected);
                    adapterPaths.remove(selected);
                    adapterPaths.notifyDataSetChanged();
                    log("Chemin supprimé : " + selected);
                    prefs.edit().putInt("selected_path_index", 0).apply();
                }
            });
        btnIndex.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    lancerIndexation();
                }
            });
        btnExportJson.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        JSONArray json = new JSONArray();
                        for (String path : getPaths()) {
                            json.put(path);
                        }
                        editJsonPaths.setText(json.toString(4).replace("\\/", "/"));
                        log("Export JSON terminé.");
                    } catch (org.json.JSONException e) {
                        log("Erreur export : " + e.getMessage());
                    }
                }
            });
        btnImportJson.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        String content = editJsonPaths.getText().toString().trim();
                        JSONArray json = new JSONArray(content);
                        // Vider les anciens chemins
                        prefs.edit().putString("paths", "").apply();
                        // Vider le Spinner
                        adapterPaths.clear();
                        int count = 0;
                        // Importer uniquement les nouveaux chemins
                        for (int i = 0; i < json.length(); i++) {
                            String path = json.getString(i).trim();
                            if (!path.isEmpty() && !getPaths().contains(path)) {
                                addPath(path);
                                adapterPaths.add(path);
                                count++;
                            }
                        }
                        adapterPaths.notifyDataSetChanged();
                        // Réinitialiser la sélection
                        prefs.edit().putInt("selected_path_index", 0).apply();
                        if (adapterPaths.getCount() > 0) {
                            spinnerPaths.setSelection(0);
                        }
                        log("Import terminé : " + count + " chemins importés.");
                    } catch (org.json.JSONException e) {
                        log("JSON invalide : " + e.getMessage());
                    } catch (Exception e) {
                        log("Erreur import : " + e.getMessage());
                    }
                }
            });
    }
    private void lancerIndexation() {
        txtLog.setText("");
        // Aucun chemin dans la liste → éviter crash
        if (adapterPaths.getCount() == 0) {
            log("Aucun chemin enregistré.");
            return;
        }
        String path = (String) spinnerPaths.getSelectedItem();
        if (path == null || path.length() == 0) {
            log("Aucun chemin sélectionné.");
            return;
        }
        rootFolder = new File(path);
        if (!rootFolder.exists() || !rootFolder.isDirectory()) {
            log("Dossier invalide : " + path);
            return;
        }
        btnIndex.setEnabled(false);
        new Thread(new Runnable() {
                public void run() {
                    try {
                        List<Document> docs = new ArrayList<Document>();
                        log("Indexation en cours...");
                        indexFolder(rootFolder, docs);
                        Collections.sort(docs, new Comparator<Document>() {
                                public int compare(Document a, Document b) {
                                    return a.title.toLowerCase().compareTo(b.title.toLowerCase());
                                }
                            });
                        writeDocsJs(rootFolder, docs);
                        log("Indexation terminée.");
                    } catch (Exception e) {
                        log("Erreur : " + e.toString());
                    }
                    runOnUiThread(new Runnable() {
                            public void run() {
                                btnIndex.setEnabled(true);
                            }
                        });
                }
            }).start();
    }
    // --- INDEXATION IDENTIQUE À PYTHON --- //
    private void indexFolder(File folder, List<Document> docs) {
        File[] files = folder.listFiles();
        if (files == null) return;
        // TRI EXACTEMENT COMME PYTHON sorted()
        Arrays.sort(files, new Comparator<File>() {
                public int compare(File a, File b) {
                    return a.getName().compareTo(b.getName());
                }
            });
        for (File f : files) {
            String name = f.getName();
            // Ignorer fichiers et dossiers cachés
            if (name.startsWith(".")) continue;
            // exclusions identiques Python
            if (name.equals("docs.js") || name.equals("search.html"))
                continue;
            if (f.isDirectory()) {
                indexFolder(f, docs);
                continue;
            }
            String content = "";
            if (name.endsWith(".html") || name.endsWith(".txt")) {
                try {
                    String raw = readFile(f);
                    if (name.endsWith(".html"))
                        raw = stripTags(raw);
                    content = (name + " " + raw)
                        .replace("\n", " ")
                        .replace("\\", "\\\\")
                        .replace("\"", "\\\"");
                } catch (Exception e) {
                    log("Erreur lecture : " + f.getAbsolutePath());
                }
            } else {
                // EXACTEMENT COMME PYTHON : fichier non texte → contenu vide
                content = (name + " ")
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"");
            }
            String rel = relativize(rootFolder, f);
            docs.add(new Document(
                         name,
                         rel,
                         content
                     ));
        }
    }
    private String readFile(File f) throws Exception {
        StringBuilder sb = new StringBuilder();
        BufferedReader br = new BufferedReader(new FileReader(f));
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line).append("\n");
        }
        br.close();
        return sb.toString();
    }
    // --- NETTOYAGE HTML IDENTIQUE PYTHON --- //
    private String stripTags(String html) {
        html = html.replaceAll("(?is)<style[^>]*>.*?</style>", "");
        html = html.replaceAll("(?is)<script[^>]*>.*?</script>", "");
        html = html.replaceAll("<[^>]*>", "");
        return html;
    }
    // --- ÉCRITURE CLASSIQUE, PUIS REPLI SAF --- //
    private void writeDocsJs(File root, List<Document> docs) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("var docs = [\n");
        for (int i = 0; i < docs.size(); i++) {
            Document d = docs.get(i);
            String comma = (i < docs.size() - 1) ? "," : "";
            sb.append("  {title:\"").append(d.title)
                .append("\", url:\"").append(d.url)
                .append("\", content:\"").append(d.content)
                .append("\"}").append(comma).append("\n");
        }
        sb.append("];\n");
        String contenu = sb.toString();
        File out = new File(root, "docs.js");
        try {
            Writer writer = new BufferedWriter(new FileWriter(out));
            try { writer.write(contenu); }
            finally { writer.close(); }
            log("docs.js écrit : " + out.getAbsolutePath());
            return;
        } catch (Exception e) {
            log("Écriture classique impossible : " + e.getMessage());
        }
        if (Build.VERSION.SDK_INT >= 21) {
            log("Tentative d'écriture avec SAF...");
            if (ecrireSAF(root.getAbsolutePath(), "docs.js", contenu)) return;
        }
        throw new IOException("Écriture de docs.js impossible (classique et SAF).");
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SAF &&
            resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null) return;
            try {
                int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                getContentResolver().takePersistableUriPermission(uri, flags);
                log("Autorisation SAF enregistrée : " + uri);
            } catch (Exception e) {log("Erreur autorisation SAF : " + e);}
        }
    }
    private boolean ecrireSAF(String cheminPhysique, String nom, String contenu) {
        if (Build.VERSION.SDK_INT < 21) return false;
        List<android.content.UriPermission> permissions = getContentResolver().getPersistedUriPermissions();
        if (permissions == null || permissions.isEmpty()) {
            log("Aucune autorisation SAF enregistrée.");
            return false;
        }
        // Essayer toutes les autorisations SAF disponibles
        for (android.content.UriPermission permission : permissions) {
            if (!permission.isWritePermission()) continue;
            Uri treeUri = permission.getUri();
            try {
                if (ecrireSAFDepuisArbre(treeUri, cheminPhysique, nom, contenu)) {return true;}
            } catch (Exception e) {Log.e("SAF", "Erreur avec l'autorisation : " + treeUri, e);}
        }
        log("Aucune autorisation SAF ne permet d'écrire dans ce dossier.");
        return false;
    }
    private boolean ecrireSAFDepuisArbre(
        Uri treeUri,
        String cheminPhysique,
        String nom,
        String contenu) throws Exception {
        Cursor cursor = null;
        try {
            String treeId = DocumentsContract.getTreeDocumentId(treeUri);
            int sep = treeId.indexOf(':');
            if (sep < 0) return false;
            String volume = treeId.substring(0, sep);
            String relatifAutorise = treeId.substring(sep + 1);
            String racine = volume.equalsIgnoreCase("primary")
                ? Environment.getExternalStorageDirectory().getAbsolutePath()
                : "/storage/" + volume;
            if (relatifAutorise.length() > 0) {racine += "/" + relatifAutorise;}
            racine = racine.replace('\\', '/');
            cheminPhysique = cheminPhysique.replace('\\', '/');
            while (racine.endsWith("/") && racine.length() > 1) {
                racine = racine.substring(0, racine.length() - 1);
            }
            // Vérifier que le dossier demandé est couvert par cette autorisation
            if (!cheminPhysique.equals(racine) &&
                !cheminPhysique.startsWith(racine + "/")) {
                return false;
            }
            String relatif = cheminPhysique.substring(racine.length());
            String documentId = treeId;
            // Parcourir les sous-dossiers
            for (String partie : relatif.split("/")) {
                if (partie.length() == 0) continue;
                Uri enfants = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId);
                cursor = getContentResolver().query(
                    enfants,
                    new String[] {
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE
                    },
                    null, null, null);
                String nouvelId = null;
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        if (partie.equals(cursor.getString(1)) &&
                            DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(2))) {
                            nouvelId = cursor.getString(0);
                            break;
                        }
                    }
                    cursor.close();
                    cursor = null;
                }
                if (nouvelId == null) return false;
                documentId = nouvelId;
            }
            // Chercher docs.js dans le dossier
            Uri enfants = DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri, documentId);
            cursor = getContentResolver().query(enfants,
                                                new String[] {
                                                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                                                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                                                },
                                                null, null, null);
            Uri fichierUri = null;
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    if (nom.equals(cursor.getString(1))) {
                        fichierUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0));
                        break;
                    }
                }
                cursor.close();
                cursor = null;
            }
            // Créer docs.js s'il n'existe pas
            if (fichierUri == null) {
                Uri parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId);
                fichierUri = DocumentsContract.createDocument(getContentResolver(), parentUri, "application/javascript", nom);
            }
            if (fichierUri == null) return false;
            // Écrire le contenu
            OutputStream os = getContentResolver().openOutputStream(fichierUri, "wt");
            if (os == null) return false;
            try {
                os.write(contenu.getBytes("UTF-8"));
                os.flush();
            } finally {os.close();}
            log("docs.js écrit avec SAF : " + cheminPhysique + "/" + nom);
            return true;
        } finally {
            if (cursor != null) {cursor.close();}
        }
    }
    // --- OUTILS --- //
    private String relativize(File root, File f) {
        String rp = root.getAbsolutePath();
        String fp = f.getAbsolutePath();
        if (fp.startsWith(rp)) {
            String rel = fp.substring(rp.length());
            if (rel.startsWith(File.separator)) rel = rel.substring(1);
            return rel;
        }
        return f.getName();
    }
    private void log(final String msg) {
        runOnUiThread(new Runnable() {
                public void run() {
                    txtLog.append(msg + "\n");
                }
            });
    }
    private void recevoirChemin(Intent intent) {
        if (intent == null) return;
        Uri uri = null;
        if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            uri = intent.getData();
        } else if (Intent.ACTION_SEND.equals(intent.getAction())) {uri = (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);}
        if (uri == null) return;
        String chemin = obtenirCheminPhysique(uri);
        if (chemin != null) {
            File fichier = new File(chemin);
            if (fichier.isFile()) {
                // C'est un fichier : récupérer son dossier parent
                chemin = fichier.getParent();
            }
            // Si c'est un dossier, conserver le chemin tel quel
        }
        if (chemin != null) {
            editNewPath.setText(chemin);
            log("Chemin physique reçu : " + chemin);
        } else {
            editNewPath.setText("");
            log("Impossible de récupérer le chemin physique : " + uri);
        }
    }
    private String obtenirCheminPhysique(Uri uri) {
        // Cas 1 : URI de type file://
        if ("file".equalsIgnoreCase(uri.getScheme())) {return uri.getPath();}
        // Cas 2 : URI de type content://
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            Cursor cursor = null;
            try {
                cursor = getContentResolver().query(uri, new String[]{"_data"}, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex("_data");
                    if (index >= 0) {
                        String chemin = cursor.getString(index);
                        if (chemin != null && !chemin.isEmpty()) {return chemin;}
                    }
                }
            } catch (Exception e) {
                Log.e("CHEMIN", "Erreur de récupération du chemin", e);
            } finally {
                if (cursor != null) {cursor.close();}
            }
        }
        return null;
    }
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        recevoirChemin(intent);
    }
    private void addPath(String path) {
        String saved = prefs.getString("paths", "");
        if (!saved.contains(path + ";")) {
            saved = saved + path + ";";
            prefs.edit().putString("paths", saved).apply();
        }
    }
    private void removePath(String path) {
        String saved = prefs.getString("paths", "");
        String updated = "";
        for (String p : saved.split(";")) {
            if (!p.trim().equals(path)) {
                updated += p.trim() + ";";
            }
        }
        prefs.edit().putString("paths", updated).apply();
    }
    private List<String> getPaths() {
        String saved = prefs.getString("paths", "");
        List<String> list = new ArrayList<String>();
        for (String p : saved.split(";")) {
            if (p.trim().length() > 0) list.add(p.trim());
        }
        return list;
    }
}

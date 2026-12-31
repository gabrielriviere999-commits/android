package com.gabriel.arbo;
import android.app.Activity;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import android.provider.DocumentsContract;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.util.*;
import android.util.Log;
public class MainActivity extends Activity {
    private Spinner spinnerPaths;
    private EditText editNewPath;
    private EditText editRootName;
    private EditText editJson;
    private Button btnAddPath, btnDeletePath, btnIndex;
    private Button btnSAF;
    private Uri safTreeUri;
    private static final int REQUEST_CODE_SAF = 1001;
    private TextView txtLog;
    private ArrayAdapter<String> adapterPaths;
    private SharedPreferences prefs;
    private File rootFolder;
    private String defaultBgColor = "black";
    private String defaultTextColor = "#0f0";
    private String defaultFolderColor = "#4af";
    private String defaultFileColor = "#0f0";
    private String defaultAsciiColor = "#0f0";
    private String bgColor = "";
    private String textColor = "";
    private String folderColor = "";
    private String fileColor = "";
    private String asciiColor = "";
    private EditText editColorBg;
    private EditText editColorText;
    private EditText editColorFolder;
    private EditText editColorFile;
    private EditText editColorAscii;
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
        // Récupérer le chemin transmis par un explorateur
        spinnerPaths = findViewById(R.id.spinner_paths);
        editNewPath = findViewById(R.id.edit_new_path);
        editRootName = findViewById(R.id.edit_root_name);
        editJson = findViewById(R.id.edit_json);
        enableEditTextScroll(editJson);
        btnAddPath = findViewById(R.id.btn_add_path);
        btnDeletePath = findViewById(R.id.btn_delete_path);
        btnIndex = findViewById(R.id.btn_index);
        txtLog = findViewById(R.id.txt_log);
        // Réception du chemin après initialisation de l'interface
        prefs = getSharedPreferences("arbo", MODE_PRIVATE);
        recevoirChemin(getIntent());
        editColorBg = findViewById(R.id.edit_color_bg);
        editColorText = findViewById(R.id.edit_color_text);
        editColorFolder = findViewById(R.id.edit_color_folder);
        editColorFile = findViewById(R.id.edit_color_file);
        editColorAscii = findViewById(R.id.edit_color_ascii);
        // Charger chemins
        final List<String> paths = getPaths();
        adapterPaths = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, paths);
        adapterPaths.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPaths.setAdapter(adapterPaths);
        // Restaurer sélection
        int savedIndex = prefs.getInt("selected_path_index", 0);
        if (savedIndex >= 0 && savedIndex < adapterPaths.getCount()) {
            spinnerPaths.setSelection(savedIndex);
        }
        // Listener du spinner
        spinnerPaths.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    prefs.edit().putInt("selected_path_index", position).apply();
                    // Chemin sélectionné
                    String key = paths.get(position);
                    // Charger couleurs
                    bgColor = prefs.getString("color_bg_" + key, "");
                    textColor = prefs.getString("color_text_" + key, "");
                    folderColor = prefs.getString("color_folder_" + key, "");
                    fileColor = prefs.getString("color_file_" + key, "");
                    asciiColor = prefs.getString("color_ascii_" + key, "");
                    // Charger nom racine
                    String rn = prefs.getString("root_name_" + key, "");
                    editRootName.setText(rn);
                    // Mettre à jour UI
                    editColorBg.setText(bgColor);
                    editColorText.setText(textColor);
                    editColorFolder.setText(folderColor);
                    editColorFile.setText(fileColor);
                    editColorAscii.setText(asciiColor);
                }
                public void onNothingSelected(AdapterView<?> parent) {}
            });
        // Android 11+
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager()) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivity(intent);
            }
        }
        // Ajouter un chemin
        btnAddPath.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String p = editNewPath.getText().toString().trim();
                    if (p.length() == 0) {
                        log("Chemin vide.");
                        return;
                    }
                    addPath(p);
                    paths.add(p);
                    adapterPaths.notifyDataSetChanged();
                    log("Chemin ajouté : " + p);
                    editNewPath.setText("");
                }
            });
        // Supprimer un chemin
        btnDeletePath.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String selected = (String) spinnerPaths.getSelectedItem();
                    if (selected == null) {
                        log("Aucun chemin sélectionné.");
                        return;
                    }
                    removePath(selected);
                    paths.remove(selected);
                    adapterPaths.notifyDataSetChanged();
                    log("Chemin supprimé : " + selected);
                    prefs.edit().putInt("selected_path_index", 0).apply();
                }
            });
        btnSAF = findViewById(R.id.btn_saf);
        btnSAF.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    intent.addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION |
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION |
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                    );
                    startActivityForResult(intent, REQUEST_CODE_SAF);
                }
            });
        btnIndex.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {lancerGeneration();}
            });
        Button btnExport = findViewById(R.id.btn_export);
        btnExport.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        JSONArray array = new JSONArray();
                        List<String> paths = getPaths();
                        for (String p : paths) {
                            JSONObject obj = new JSONObject();
                            obj.put("path", p);
                            obj.put("root_name", prefs.getString("root_name_" + p, ""));
                            obj.put("color_bg", prefs.getString("color_bg_" + p, ""));
                            obj.put("color_text", prefs.getString("color_text_" + p, ""));
                            obj.put("color_folder", prefs.getString("color_folder_" + p, ""));
                            obj.put("color_file", prefs.getString("color_file_" + p, ""));
                            obj.put("color_ascii", prefs.getString("color_ascii_" + p, ""));
                            array.put(obj);
                        }
                        JSONObject json = new JSONObject();
                        json.put("paths", array);
                        editJson.setText(json.toString(2).replace("\\/", "/"));
                        log("Export JSON terminé !");
                    } catch (Exception e) {
                        log("Erreur export : " + e.toString());
                    }
                }
            });
        Button btnImport = findViewById(R.id.btn_import);
        btnImport.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        String jsonText = editJson.getText().toString().trim();
                        if (jsonText.length() == 0) {
                            log("Zone JSON vide.");
                            return;
                        }
                        JSONObject json = new JSONObject(jsonText);
                        JSONArray array = json.getJSONArray("paths");
                        // Effacer les anciens profils
                        clearAllProfiles();
                        // Importer les nouveaux profils
                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String path = obj.optString("path", "");
                            if (path.length() == 0) continue;
                            String root = obj.optString("root_name", "");
                            String bg = obj.optString("color_bg", "");
                            String txt = obj.optString("color_text", "");
                            String fold = obj.optString("color_folder", "");
                            String fil = obj.optString("color_file", "");
                            String asc = obj.optString("color_ascii", "");
                            addPath(path);
                            prefs.edit()
                                .putString("root_name_" + path, root)
                                .putString("color_bg_" + path, bg)
                                .putString("color_text_" + path, txt)
                                .putString("color_folder_" + path, fold)
                                .putString("color_file_" + path, fil)
                                .putString("color_ascii_" + path, asc)
                                .apply();
                        }
                        // Actualiser le Spinner
                        adapterPaths.clear();
                        adapterPaths.addAll(getPaths());
                        adapterPaths.notifyDataSetChanged();
                        spinnerPaths.setSelection(0);
                        log("Profils importés avec succès !");
                    } catch (Exception e) {
                        log("Erreur import JSON : " + e.toString());
                    }
                }
            });
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SAF && resultCode == RESULT_OK) {
            if (data == null) return;
            Uri uri = data.getData();
            if (uri != null) {
                try {
                    int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    getContentResolver().takePersistableUriPermission(uri, flags);
                    safTreeUri = uri;
                    prefs.edit()
                        .putString("saf_uri", uri.toString())
                        .apply();
                    log("Autorisation SAF enregistrée !");
                    log("Dossier SD autorisé.");
                } catch (Exception e) {
                    log("Erreur SAF : " + e);
                }
            }
        }
    }
    private boolean ecrireSAF(String cheminPhysique, String nom, String contenu) {
        Cursor cursor = null;
        try {
            String uriString = prefs.getString("saf_uri", "");
            if (uriString.length() == 0) {
                log("Aucune autorisation SAF enregistrée.");
                return false;
            }
            Uri treeUri = Uri.parse(uriString);
            String treeId = DocumentsContract.getTreeDocumentId(treeUri);
            // Identifier le volume et le dossier autorisé
            int sep = treeId.indexOf(":");
            if (sep < 0) {
                log("Identifiant SAF invalide.");
                return false;
            }
            String volume = treeId.substring(0, sep);
            String dossierRelatif = treeId.substring(sep + 1);
            String racinePhysique;
            if (volume.equalsIgnoreCase("primary")) {
                racinePhysique = Environment.getExternalStorageDirectory().getAbsolutePath();
            } else {
                racinePhysique = "/storage/" + volume;
            }
            if (dossierRelatif.length() > 0) {racinePhysique += "/" + dossierRelatif;}
            racinePhysique = racinePhysique.replace("\\", "/");
            cheminPhysique = cheminPhysique.replace("\\", "/");
            if (!racinePhysique.endsWith("/")) {racinePhysique += "/";}
            // Vérifier que le chemin du Spinner est dans le dossier autorisé
            if (!cheminPhysique.startsWith(racinePhysique)) {
                log("Le dossier SAF autorisé ne contient pas le chemin sélectionné.");
                log("Dossier autorisé : " + racinePhysique);
                log("Dossier demandé : " + cheminPhysique);
                return false;
            }
            // Retrouver le dossier correspondant dans SAF
            String relatif = cheminPhysique.substring(racinePhysique.length());
            String[] parties = relatif.split("/");
            String documentId = treeId;
            for (String partie : parties) {
                if (partie.length() == 0) continue;
                Uri enfants = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId);
                cursor = getContentResolver().query(
                    enfants,
                    new String[] {
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE
                    },
                    null, null, null
                );
                String nouvelId = null;
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        String nomEnfant = cursor.getString(1);
                        String type = cursor.getString(2);
                        if (partie.equals(nomEnfant) &&
                            DocumentsContract.Document.MIME_TYPE_DIR.equals(type)) {
                            nouvelId = cursor.getString(0);
                            break;
                        }
                    }
                    cursor.close();
                    cursor = null;
                }
                if (nouvelId == null) {
                    log("Sous-dossier introuvable avec SAF : " + partie);
                    return false;
                }
                documentId = nouvelId;
            }
            // Rechercher arbo.html dans le dossier correspondant
            Uri enfants = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId);
            cursor = getContentResolver().query(
                enfants,
                new String[] {
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                },
                null, null, null
            );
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
            // Créer le fichier s'il n'existe pas
            if (fichierUri == null) {
                Uri parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId);
                fichierUri = DocumentsContract.createDocument(getContentResolver(), parentUri, "text/html", nom);
            }
            if (fichierUri == null) {
                log("Impossible de créer " + nom);
                return false;
            }
            OutputStream os = getContentResolver().openOutputStream(
                fichierUri, "wt"
            );
            if (os == null) {
                log("Impossible d'ouvrir le fichier.");
                return false;
            }
            os.write(contenu.getBytes("UTF-8"));
            os.flush();
            os.close();
            log("Fichier généré dans : " + cheminPhysique + "/" + nom);
            return true;
        } catch (Exception e) {
            log("Erreur SAF : " + e.toString());
            return false;
        } finally {
            if (cursor != null) {cursor.close();}
        }
    }
    private void enableEditTextScroll(final EditText editText) {
        editText.setMovementMethod(new android.text.method.ArrowKeyMovementMethod());
        editText.setTextIsSelectable(true);
        editText.setLongClickable(true);
        editText.setFocusable(true);
        editText.setFocusableInTouchMode(true);
        editText.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, android.view.MotionEvent event) {
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    if (event.getAction() == android.view.MotionEvent.ACTION_UP) {
                        v.getParent().requestDisallowInterceptTouchEvent(false);
                    }
                    return false;
                }
            });
    }
    private void clearAllProfiles() {
        SharedPreferences.Editor ed = prefs.edit();
        Map<String, ?> all = prefs.getAll();
        for (String key : all.keySet()) {
            if (key.startsWith("color_") || key.startsWith("root_name_")) {
                ed.remove(key);
            }
        }
        ed.putString("paths", ""); // vider la liste des chemins
        ed.apply();
    }
    // ---  LANCER GÉNÉRATION ARBO.HTML--- //
    private void lancerGeneration() {
        txtLog.setText("");
        if (adapterPaths.getCount() == 0) {
            log("Aucun chemin enregistré.");
            return;
        }
        final String path = (String) spinnerPaths.getSelectedItem();
        if (path == null || path.length() == 0) {
            log("Aucun chemin sélectionné.");
            return;
        }
        rootFolder = new File(path);
        Log.d("ARBO", "Dossier sélectionné : " + rootFolder.getAbsolutePath());
        if (Build.VERSION.SDK_INT >= 30 &&
            !Environment.isExternalStorageManager()) {
            log("Autorisation d'accès à tous les fichiers manquante.");
            return;
        }
        if (!rootFolder.exists()) {
            log("Le dossier n'existe pas : " + path);
            return;
        }
        if (!rootFolder.isDirectory()) {
            log("Le chemin n'est pas un dossier : " + path);
            return;
        }
        File[] testLecture = rootFolder.listFiles();
        if (testLecture == null) {
            log("listFiles() retourne null : accès refusé ou dossier inaccessible.");
            return;
        }
        log("Éléments trouvés : " + testLecture.length);
        log("Éléments trouvés à la racine : " + testLecture.length);
        if (!rootFolder.exists() || !rootFolder.isDirectory()) {
            log("Dossier invalide : " + path);
            return;
        }
        String rootName = editRootName.getText().toString().trim();
        if (rootName.length() == 0) rootName = ".";
        btnIndex.setEnabled(false);
        final String finalRootName = rootName;
        final String key = path;
        new Thread(new Runnable() {
                public void run() {
                    try {
                        log("Génération arborescence...");
                        int[] counts = countItems(rootFolder);
                        // Lire couleurs depuis UI
                        bgColor = editColorBg.getText().toString().trim();
                        textColor = editColorText.getText().toString().trim();
                        folderColor = editColorFolder.getText().toString().trim();
                        fileColor = editColorFile.getText().toString().trim();
                        asciiColor = editColorAscii.getText().toString().trim();
                        // Sauvegarder couleurs pour CE chemin
                        prefs.edit()
                            .putString("color_bg_" + key, bgColor)
                            .putString("color_text_" + key, textColor)
                            .putString("color_folder_" + key, folderColor)
                            .putString("color_file_" + key, fileColor)
                            .putString("color_ascii_" + key, asciiColor)
                            .putString("root_name_" + key, finalRootName)
                            .apply();
                        String html = buildHtml(
                            rootFolder,
                            counts[0],
                            counts[1],
                            finalRootName
                        );
                        // Essayer d'abord l'écriture classique
                        File out = new File(rootFolder, "arbo.html");
                        boolean ecritureOK = false;
                        try {
                            FileWriter fw = new FileWriter(out);
                            fw.write(html);
                            fw.close();
                            ecritureOK = true;
                            log("arbo.html généré : " + out.getAbsolutePath());
                        } catch (Exception e) {
                            log("Écriture classique impossible : " + e.getMessage());
                        }
                        // Si l'écriture classique échoue, essayer SAF
                        if (!ecritureOK && Build.VERSION.SDK_INT >= 21) {
                            log("Tentative d'écriture avec SAF...");
                            if (!ecrireSAF(path, "arbo.html", html)) {log("Échec de l'écriture SAF.");}
                        }
                    } catch (Exception e) {
                        log("Erreur : " + e.toString());
                    }
                    runOnUiThread(new Runnable() {
                            public void run() {btnIndex.setEnabled(true);}
                        });
                }
            }).start();
    }
    // ---  COMPTER DOSSIERS + FICHIERS--- //
    int[] countItems(File dir) {
        int folders = 0;
        int files = 0;
        File[] list = dir.listFiles();
        if (list == null) {
            Log.e("ARBO", "Impossible de lire : " + dir.getAbsolutePath());
            return new int[]{0, 0};
        }
        for (File f : list) {
            String name = f.getName();
            if (name.equals(".git") ||
                name.equals(".github") ||
                name.equals(".gitignore") ||
                name.equals(".gitattributes") ||
                name.equals("arbo.html")) {
                continue;
            }
            if (f.isDirectory()) {
                folders++;
                int[] sub = countItems(f);
                folders += sub[0];
                files += sub[1];
            } else if (f.isFile()) {
                files++;
            }
        }
        return new int[]{folders, files};
    }
    // ---  GÉNÉRATION HTML--- //
    String buildHtml(File root, int nbFolders, int nbFiles, String rootName) {
        StringBuilder sb = new StringBuilder();
        String bg = useOrDefault(bgColor, defaultBgColor);
        String txt = useOrDefault(textColor, defaultTextColor);
        String fold = useOrDefault(folderColor, defaultFolderColor);
        String fil = useOrDefault(fileColor, defaultFileColor);
        String asc = useOrDefault(asciiColor, defaultAsciiColor);
        String asciiText = buildAsciiText(root, "", true, rootName);
        sb.append("<!DOCTYPE html>\n");
        sb.append("<html lang=\"fr\">\n");
        sb.append("<head>\n");
        sb.append("<meta charset=\"utf-8\">\n");
        sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n");
        sb.append("<title>Arborescence</title>\n");
        sb.append("<link rel=\"icon\" href=\"favicon.png\" type=\"image/png\">\n");
        sb.append("<style>\n");
        sb.append("body{background:" + bg + ";color:" + txt + ";font-family:monospace;}\n");
        sb.append("pre.tree{padding:5px;}\n");
        sb.append(".folder{color:" + fold + ";}\n");
        sb.append(".file{color:" + fil + ";text-decoration:none;}\n");
        sb.append(".file:hover{text-decoration:underline;}\n");
        sb.append(".ascii{color:" + asc + ";}\n");
        sb.append("</style>\n");
        sb.append("</head>\n");
        sb.append("<body>\n");
        sb.append("<p>Dossiers : " + nbFolders + ", Fichiers : " + nbFiles + "</p>\n");
        sb.append("<pre class=\"tree\">\n");
        sb.append(buildAscii(root, "", true, rootName));
        sb.append("</pre>\n");
        sb.append("<button id=\"copyarbo\" style=\"background:#000;color:#ccc;border:none;cursor:pointer;\">[Copier]</button>\n");
        sb.append("<br><textarea wrap=\"off\" id=\"arbo\" style=\"width:100%;height:200px;box-sizing:border-box;background:#000;color:#ccc;border:2px groove #888;font-family:monospace;\">\n");
        sb.append(asciiText);
        sb.append("</textarea>\n");
        sb.append("<script>function copyFrom(id,btn){var code=document.getElementById(id);var temp=document.createElement(\"textarea\");temp.value=code.value;document.body.appendChild(temp);temp.select();try{document.execCommand(\"copy\");}catch(err){}document.body.removeChild(temp);btn.focus();}document.getElementById(\"copyarbo\").onclick=function(e){copyFrom(\"arbo\",e.target);};</script>\n");
        sb.append("</body>\n");
        sb.append("</html>\n");
        return sb.toString();
    }
    // ---  ASCII + HTML (AVEC LIENS CLIQUABLES)--- //
    String buildAscii(File dir, String prefix, boolean isRoot, String rootName) {
        StringBuilder sb = new StringBuilder();
        if (isRoot) sb.append("<span class=\"folder\">" + rootName + "</span>\n");
        File[] raw = dir.listFiles();
        if (raw == null) return "";
        // 1) FILTRAGE AVANT TRI
        List<File> list = new ArrayList<>();
        for (File f : raw) {
            if (f.getName().equals(".git")) continue;
            if (f.getName().equals(".github")) continue;
            if (f.getName().equals(".gitignore")) continue;
            if (f.getName().equals(".gitattributes")) continue;
            if (f.getName().equals("arbo.html")) continue;
            list.add(f);
        }
        // 2) TRI
        Collections.sort(list, new Comparator<File>() {
                public int compare(File a, File b) {
                    if (a.isDirectory() && !b.isDirectory()) return -1;
                    if (!a.isDirectory() && b.isDirectory()) return 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                }
            });
        // 3) COMPTE RÉEL
        int total = list.size();
        int index = 0;
        // 4) BOUCLE
        for (File f : list) {
            boolean last = (index == total - 1);
            String branch = last ? "└── " : "├── ";
            String newPrefix = prefix + (last ? "    " : "│   ");
            sb.append("<span class=\"ascii\">")
                .append(prefix).append(branch)
                .append("</span>");
            if (f.isDirectory()) {
                sb.append("<span class=\"folder\">")
                    .append(f.getName()).append("/</span>\n");
                sb.append(buildAscii(f, newPrefix, false, rootName));
            } else {
                String rel = getRelativePath(rootFolder, f);
                sb.append("<a class=\"file\" href=\"").append(rel).append("\">")
                    .append(f.getName()).append("</a>")
                    .append("<a class=\"file\" href=\"").append(rel).append("\" download> [↓] </a>\n");
            }
            index++;
        }
        return sb.toString();
    }
    private String getRelativePath(File root, File f) {
        String rp = root.getAbsolutePath().replace("\\", "/");
        String fp = f.getAbsolutePath().replace("\\", "/");
        if (fp.startsWith(rp)) {
            String rel = fp.substring(rp.length());
            if (rel.startsWith("/")) rel = rel.substring(1);
            return rel;
        }
        return f.getName();
    }
    private String buildAsciiText(File dir, String prefix, boolean isRoot, String rootName) {
        StringBuilder sb = new StringBuilder();
        if (isRoot) sb.append(rootName).append("\n");
        File[] raw = dir.listFiles();
        if (raw == null) return "";
        // Filtrage
        List<File> list = new ArrayList<>();
        for (File f : raw) {
            String n = f.getName();
            if (n.equals(".git")) continue;
            if (n.equals(".github")) continue;
            if (n.equals(".gitignore")) continue;
            if (n.equals(".gitattributes")) continue;
            if (n.equals("arbo.html")) continue;
            list.add(f);
        }
        // Tri
        Collections.sort(list, new Comparator<File>() {
                public int compare(File a, File b) {
                    if (a.isDirectory() && !b.isDirectory()) return -1;
                    if (!a.isDirectory() && b.isDirectory()) return 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                }
            });
        int total = list.size();
        int index = 0;
        for (File f : list) {
            boolean last = (index == total - 1);
            String branch = last ? "└── " : "├── ";
            String newPrefix = prefix + (last ? "    " : "│   ");
            if (f.isDirectory()) {
                sb.append(prefix).append(branch).append(f.getName()).append("/\n");
                sb.append(buildAsciiText(f, newPrefix, false, rootName));
            } else {
                sb.append(prefix).append(branch).append(f.getName()).append("\n");
            }
            index++;
        }
        return sb.toString();
    }
    // ---  OUTILS--- //
    private void log(final String msg) {
        runOnUiThread(new Runnable() {
                public void run() {txtLog.append(msg + "\n");}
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
            if (!p.trim().equals(path)) {updated += p.trim() + ";";}
        }
        // Supprimer le chemin de la liste
        prefs.edit().putString("paths", updated).apply();
        // Supprimer tous les réglages associés à ce chemin
        SharedPreferences.Editor ed = prefs.edit();
        ed.remove("root_name_" + path);
        ed.remove("color_bg_" + path);
        ed.remove("color_text_" + path);
        ed.remove("color_folder_" + path);
        ed.remove("color_file_" + path);
        ed.remove("color_ascii_" + path);
        ed.apply();
    }
    private List<String> getPaths() {
        String saved = prefs.getString("paths", "");
        List<String> list = new ArrayList<String>();
        for (String p : saved.split(";")) {
            if (p.trim().length() > 0) list.add(p.trim());
        }
        return list;
    }
    private String useOrDefault(String value, String def) {
        if (value == null) return def;
        value = value.trim();
        if (value.length() == 0) return def;
        return value;
    }
} 

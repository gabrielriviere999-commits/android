package com.gabriel.enregistrerfichier;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Build;
import android.os.Environment;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ListView;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.view.View;
import android.view.ViewGroup;
import android.net.Uri;
import android.content.Intent;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.provider.Settings;
import android.provider.DocumentsContract;
import android.content.pm.PackageManager;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
public class MainActivity extends Activity {
    EditText editName;
    EditText editPath;
    EditText editFolderName;
    Button saveButton;
    Button restoreLastNameButton;
    Button restoreNameButton;
    Button internalButton;
    Button sdButton;
    Button safButton;
    Button newFolderButton;
    Button openFavButton;
    Button addFavButton;
    Button goButton;
    TextView pathView;
    ListView list;
    // Filtrage de la liste
    EditText editFilter;
    ArrayList<File> allFiles;
    Uri receivedUri;
    File currentDir;
    File chosenFolder;
    ArrayList<String> items;
    ArrayList<File> files;
    ArrayList<String> favorites = new ArrayList<String>();
    String lastTypedName = null;
    String lastSavedName = null;
    private static final int REQUEST_STORAGE_PERMISSION = 1001;
    private static final int REQUEST_SAF = 1002;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // INTERFACE
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        // Champ nom de fichier
        editName = new EditText(this);
        editName.setHint("Nom du fichier");
        editName.setSingleLine(true);
        editName.setHorizontallyScrolling(true);
        editName.setTextSize(13);
        layout.addView(editName);
        editName.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {lastTypedName = s.toString();}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(android.text.Editable s) {}
            });
        // Champ chemin éditable
        editPath = new EditText(this);
        editPath.setHint("Chemin du dossier");
        editPath.setSingleLine(true);
        editPath.setHorizontallyScrolling(true);
        editPath.setTextSize(13);
        layout.addView(editPath);
        // Champ nom du dossier
        editFolderName = new EditText(this);
        editFolderName.setHint("Ajouter un dossier");
        editFolderName.setSingleLine(true);
        editFolderName.setHorizontallyScrolling(true);
        editFolderName.setTextSize(13);
        layout.addView(editFolderName);
        // Boutons
        LinearLayout rowButtons = new LinearLayout(this);
        rowButtons.setOrientation(LinearLayout.HORIZONTAL);
        saveButton = new Button(this);
        saveButton.setText("💾");
        restoreLastNameButton = new Button(this);
        restoreLastNameButton.setText("↻ Nom");
        restoreNameButton = new Button(this);
        restoreNameButton.setText("x Nom");
        newFolderButton = new Button(this);
        newFolderButton.setText("＋📁");
        addFavButton = new Button(this);
        addFavButton.setText("＋⭐");
        openFavButton = new Button(this);
        openFavButton.setText("⭐");
        internalButton = new Button(this);
        internalButton.setText("Int");
        sdButton = new Button(this);
        sdButton.setText("SD");
        safButton = new Button(this);
        safButton.setText("SAF");
        goButton = new Button(this);
        goButton.setText("→");
        rowButtons.addView(saveButton);
        rowButtons.addView(restoreLastNameButton);
        rowButtons.addView(restoreNameButton);
        rowButtons.addView(newFolderButton);
        rowButtons.addView(addFavButton);
        rowButtons.addView(openFavButton);
        rowButtons.addView(internalButton);
        rowButtons.addView(sdButton);
        rowButtons.addView(safButton);
        rowButtons.addView(goButton);
        // Barre scrollable
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(true);
        hsv.addView(rowButtons);
        layout.addView(hsv);
        // Texte chemin actuel
        pathView = new TextView(this);
        pathView.setTextSize(18);
        pathView.setPadding(10, 10, 10, 10);
        pathView.setSingleLine(true);
        pathView.setHorizontallyScrolling(true);
        // Champ de filtrage
        editFilter = new EditText(this);
        editFilter.setHint("🔎 Filtrer...");
        editFilter.setSingleLine(true);
        editFilter.setHorizontallyScrolling(true);
        editFilter.setTextSize(13);
        layout.addView(editFilter);
        // Liste fichiers
        list = new ListView(this);
        layout.addView(list);
        // Le filtre est installé une seule fois.
        editFilter.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {applyFilter();}
                @Override
                public void afterTextChanged(android.text.Editable s) {}
            });
        setContentView(layout);
        loadFavorites();
        // Charger dernier nom enregistré
        lastSavedName = getSharedPreferences("enregistrerfichier", MODE_PRIVATE)
            .getString("last_name", null);
        // FICHIER REÇU
        readReceivedFile();
        // BOUTONS
        saveButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {enregistrerfichier();}
            });
        restoreLastNameButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (lastSavedName != null && !lastSavedName.isEmpty()) {editName.setText(lastSavedName);}
                    else {pathView.setText("Aucun fichier enregistré précédemment.");}
                }
            });
        restoreNameButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {if (receivedUri != null) {editName.setText(getNameFromUri(receivedUri));}}
            });
        newFolderButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (currentDir == null || !currentDir.exists()) {
                        pathView.setText("Dossier actuel invalide.");
                        return;
                    }
                    String name = editFolderName.getText().toString().trim();
                    if (name.isEmpty()) {
                        pathView.setText("Entrez un nom de dossier dans le champ dédié.");
                        return;
                    }
                    File newDir = new File(currentDir, name);
                    if (newDir.exists()) {
                        pathView.setText("Ce dossier existe déjà.");
                        return;
                    }
                    if (newDir.mkdir()) {
                        pathView.setText("Dossier créé :\n" + newDir.getAbsolutePath());
                        listDir(currentDir);
                    } else {pathView.setText("Impossible de créer le dossier.");}
                }
            });
        addFavButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (currentDir == null || !currentDir.exists()) {
                        pathView.setText("Dossier invalide.");
                        return;
                    }
                    String path = currentDir.getAbsolutePath();
                    if (!favorites.contains(path)) {
                        favorites.add(path);
                        saveFavorites();
                        pathView.setText("Favori ajouté : " + path);
                    } else {pathView.setText("Déjà dans les favoris.");}
                }
            });
        openFavButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {showFavoritesDialog();}
            });
        internalButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {openInternalStorage();}
            });
        safButton.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (Build.VERSION.SDK_INT < 21) { pathView.setText("SAF nécessite Android 5 ou supérieur."); return; }
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(intent, REQUEST_SAF);
                }
            });
        sdButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {openSDCard();}
            });
        goButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String path = editPath.getText().toString().trim();
                    if (path.isEmpty()) {
                        pathView.setText("Chemin vide.");
                        return;
                    }
                    File f = new File(path);
                    if (!f.exists() || !f.isDirectory()) {
                        pathView.setText("Chemin invalide :\n" + path);
                        return;
                    }
                    currentDir = f;
                    chosenFolder = f;
                    listDir(f);
                }
            });
        // EXPLORATEUR
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View v, int pos, long id) {
                    if (files == null || pos < 0 || pos >= files.size()) return;
                    File f = files.get(pos);
                    if (f.isDirectory()) {
                        currentDir = f;
                        chosenFolder = f;
                        listDir(currentDir);
                    }
                }
            });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                @Override
                public boolean onItemLongClick(AdapterView<?> parent, View v, int pos, long id) {
                    if (files == null || pos < 0 || pos >= files.size()) return true;
                    File f = files.get(pos);
                    if (f.isDirectory()) {
                        chosenFolder = f;
                        pathView.setText("Dossier choisi :\n" + f.getAbsolutePath());
                    }
                    return true;
                }
            });
        // PERMISSION
        askStoragePermission();
    }
    // --- PERMISSION STOCKAGE --- //
    private void askStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception e) {
                    try {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                        startActivity(intent);
                    } catch (Exception e2) {pathView.setText("Impossible d'ouvrir les paramètres de stockage.");}
                }
            } else {initializeExplorer();}
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    new String[]{
                        android.Manifest.permission.READ_EXTERNAL_STORAGE,
                        android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                    },
                    REQUEST_STORAGE_PERMISSION
                );
            } else {initializeExplorer();}
        } else {initializeExplorer();}
    }
    @Override
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                // pathView.setText("Accès complet aux fichiers autorisé.");
                initializeExplorer();
            } else {pathView.setText("Autorisation de stockage requise.");}
        }
    }
    // --- INITIALISATION EXPLORATEUR --- //
    private void initializeExplorer() {
        String last = getSharedPreferences("enregistrerfichier", MODE_PRIVATE)
            .getString("last_folder", null);
        if (last != null) {
            File f = new File(last);
            if (f.exists() && f.isDirectory()) {
                currentDir = f;
                chosenFolder = f;
                listDir(f);
                return;
            }
        }
        File internal = Environment.getExternalStorageDirectory();
        currentDir = internal;
        chosenFolder = internal;
        listDir(currentDir);
    }
    // --- BOUTON INTERNE --- //
    private void openInternalStorage() {
        File internal = Environment.getExternalStorageDirectory();
        if (internal != null && internal.exists()) {
            currentDir = internal;
            chosenFolder = internal;
            listDir(currentDir);
        } else {pathView.setText("Stockage interne introuvable.");}
    }
    // --- BOUTON SD CARD --- //
    private void openSDCard() {
        File sd = detectSDCard();
        if (sd != null) {
            currentDir = sd;
            chosenFolder = sd;
            listDir(sd);
        } else {pathView.setText("Aucune carte SD détectée.");}
    }
    // --- DETECTION CARTE SD --- //
    private File detectSDCard() {
        if (Build.VERSION.SDK_INT >= 19) {
            File[] dirs = getExternalFilesDirs(null);
            if (dirs == null) return null;
            for (File f : dirs) {
                if (f == null) continue;
                String path = f.getAbsolutePath();
                int index = path.indexOf("/Android/");
                if (index > 0) {
                    String root = path.substring(0, index);
                    if (!root.contains("emulated")) {return new File(root);}
                }
            }
        }
        // Compatibilité Android 4.2 et versions antérieures
        String[] paths = {
            "/storage/extSdCard",
            "/storage/sdcard1",
            "/mnt/extSdCard",
            "/mnt/sdcard/external_sd"
        };
        for (String path : paths) {
            File f = new File(path);
            if (f.exists() && f.isDirectory()) {return f;}
        }
        return null;
    }
    // --- LECTURE DU FICHIER RECU --- //
    private void readReceivedFile() {
        Intent intent = getIntent();
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action)) {receivedUri = (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);}
        else if (Intent.ACTION_VIEW.equals(action)) {receivedUri = intent.getData();}
        if (receivedUri != null) {
            String name = getNameFromUri(receivedUri);
            editName.setText(name);
            try {
                if (Build.VERSION.SDK_INT >= 19) {
                    try {getContentResolver().takePersistableUriPermission(receivedUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);}
                    catch (Exception ignored) {}
                }
            } catch (Exception ignored) {}
        }
    }
    // --- NOM DU FICHIER --- //
    private String getNameFromUri(Uri uri) {
        String result = "fichier";
        if (uri == null) return result;
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null) {
                int nameIndex = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0 && c.moveToFirst()) {
                    String name = c.getString(nameIndex);
                    if (name != null && !name.isEmpty()) result = name;
                }
            }
        } catch (Exception e) {
            String path = uri.getLastPathSegment();
            if (path != null && !path.isEmpty()) result = path;
        } finally {if (c != null) c.close();}
        return result;
    }
    // --- EXPLORATEUR --- //
    private void listDir(File dir) {
        if (dir == null) {
            pathView.setText("Dossier invalide.");
            return;
        }
        if (!dir.exists() || !dir.isDirectory()) {
            pathView.setText("Le dossier n'existe pas :\n" + dir.getAbsolutePath());
            return;
        }
        currentDir = dir;
        chosenFolder = dir;
        editPath.setText(dir.getAbsolutePath());
        File[] fs = dir.listFiles();
        allFiles = new ArrayList<File>();
        if (fs != null) {
            // Tri : dossiers d'abord, puis fichiers, et ordre alphabétique insensible aux majuscules.
            Arrays.sort(fs, new Comparator<File>() {
                    @Override
                    public int compare(File f1, File f2) {
                        if (f1.isDirectory() && !f2.isDirectory()) {return -1;}
                        if (!f1.isDirectory() && f2.isDirectory()) {return 1;}
                        return f1.getName().compareToIgnoreCase(f2.getName());
                    }
                });
            for (File f : fs) {allFiles.add(f);}
        }
        // Lorsqu'on change de dossier, on conserve le texte du filtre.
        // Il peut donc être réutilisé immédiatement.
        applyFilter();
        getSharedPreferences("enregistrerfichier", MODE_PRIVATE)
            .edit()
            .putString("last_folder", dir.getAbsolutePath())
            .apply();
    }
    /* Applique le filtre actuel à la liste. Les dossiers et fichiers sont déjà triés dans listDir(). */
    private void applyFilter() {
        if (allFiles == null) {return;}
        String filter = "";
        if (editFilter != null) {filter = editFilter.getText().toString().trim().toLowerCase();}
        items = new ArrayList<String>();
        files = new ArrayList<File>();
        // Le dossier parent reste toujours disponible.
        if (currentDir != null && currentDir.getParentFile() != null) {
            String parentText = ".. (parent)";
            if (filter.isEmpty()
                || parentText.toLowerCase().contains(filter)) {
                items.add(parentText);
                files.add(currentDir.getParentFile());
            }
        }
        // Ajout des fichiers/dossiers correspondant au filtre.
        for (File f : allFiles) {
            String name = f.getName();
            if (filter.isEmpty()
                || name.toLowerCase().contains(filter)) {
                items.add(name);
                files.add(f);
            }
        }
        FileAdapter adapter = new FileAdapter(items);
        list.setAdapter(adapter);
    }
    private class FileAdapter extends ArrayAdapter<String> {
        FileAdapter(ArrayList<String> data) {super(MainActivity.this, android.R.layout.simple_list_item_1, data);}
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            TextView tv;
            if (convertView instanceof TextView) {tv = (TextView) convertView;}
            else {tv = new TextView(MainActivity.this);}
            File f = files.get(position);
            tv.setText(getItem(position));
            // Dossiers en vert
            if (f.isDirectory()) {tv.setTextColor(android.graphics.Color.GREEN);}
            // Réduit la hauteur de la ligne
            tv.setPadding(10, 2, 10, 2);
            // Taille du texte
            //tv.setTextSize(14);
            tv.setSingleLine(true);
            tv.setGravity(android.view.Gravity.CENTER_VERTICAL);
            return tv;
        }
    }
    private void loadFavorites() {
        favorites.clear();
        String fav = getSharedPreferences("enregistrerfichier", MODE_PRIVATE).getString("favorites", "");
        if (!fav.isEmpty()) {
            String[] parts = fav.split(";");
            for (String p : parts) {
                if (!p.trim().isEmpty()) favorites.add(p);
            }
        }
    }
    private void saveFavorites() {
        StringBuilder sb = new StringBuilder();
        for (String f : favorites) {sb.append(f).append(";");}
        getSharedPreferences("enregistrerfichier", MODE_PRIVATE)
            .edit()
            .putString("favorites", sb.toString())
            .apply();
    }
    private void showFavoritesDialog() {
        if (favorites.isEmpty()) {
            pathView.setText("Aucun favori.");
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
        builder.setTitle("Favoris");
        final ListView favList = new ListView(MainActivity.this);
        final FavoriteAdapter adapter = new FavoriteAdapter(favorites);
        favList.setAdapter(adapter);
        favList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View v, int pos, long id) {
                    String path = favorites.get(pos);
                    File f = new File(path);
                    if (f.exists() && f.isDirectory()) {
                        currentDir = f;
                        chosenFolder = f;
                        listDir(f);
                    } else {pathView.setText("Favori invalide :\n" + path);}
                }
            });

        favList.setOnKeyListener(new View.OnKeyListener() {
                @Override
                public boolean onKey(View v, int keyCode, android.view.KeyEvent event) {
                    if (event.getAction() == android.view.KeyEvent.ACTION_DOWN &&
                        (keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                        keyCode == android.view.KeyEvent.KEYCODE_SPACE)) {
                        int pos = favList.getSelectedItemPosition();
                        if (pos >= 0) {
                            favList.performItemClick(favList.getChildAt(pos - favList.getFirstVisiblePosition()), pos, favList.getItemIdAtPosition(pos));
                        }
                        return true;
                    }
                    return false;
                }
            });
        builder.setView(favList);
        builder.setNegativeButton("Fermer", null);
        AlertDialog dialog = builder.show();
        dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
    }
    private class FavoriteAdapter extends ArrayAdapter<String> {
        FavoriteAdapter(ArrayList<String> data) {super(MainActivity.this, android.R.layout.simple_list_item_1, data);}
        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            if (convertView instanceof LinearLayout) {
                row = (LinearLayout) convertView;
                row.removeAllViews();
            } else {
                row = new LinearLayout(getContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
            }
            TextView tv = new TextView(getContext());
            tv.setText(getItem(position));
            tv.setPadding(20, 20, 20, 20); // important pour le clic
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            // CLIC SUR LE FAVORI → ouvrir le dossier
            tv.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String path = favorites.get(position);
                        File f = new File(path);
                        if (f.exists() && f.isDirectory()) {
                            currentDir = f;
                            chosenFolder = f;
                            listDir(f);
                        } else {pathView.setText("Favori invalide : " + path);}
                    }
                });
            Button up = new Button(getContext());
            up.setText("↑");
            Button down = new Button(getContext());
            down.setText("↓");
            Button del = new Button(getContext());
            del.setText("x");
            up.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (position > 0) {
                            String tmp = favorites.get(position);
                            favorites.set(position, favorites.get(position - 1));
                            favorites.set(position - 1, tmp);
                            saveFavorites();
                            notifyDataSetChanged();
                        }
                    }
                });
            down.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (position < favorites.size() - 1) {
                            String tmp = favorites.get(position);
                            favorites.set(position, favorites.get(position + 1));
                            favorites.set(position + 1, tmp);
                            saveFavorites();
                            notifyDataSetChanged();
                        }
                    }
                });
            del.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        favorites.remove(position);
                        saveFavorites();
                        notifyDataSetChanged();
                    }
                });
            row.addView(tv);
            row.addView(up);
            row.addView(down);
            row.addView(del);
            return row;
        }
    }
    /* Raccourcis clavier */
    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (event.getAction() == android.view.KeyEvent.ACTION_DOWN &&
            event.isCtrlPressed()) {
            /* CTRL + N → champ de recherche */
            if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_N) {
                editName.requestFocus();
                editName.selectAll();
                return true;
            }
            /* CTRL + F → champ de recherche */
            if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_F) {
                editFilter.requestFocus();
                editFilter.selectAll();
                return true;
            }
            /* CTRL + S → sauvegarder */
            if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_S) {
                saveButton.performClick();
                return true;
            }
            /* CTRL + D → restaurer dernier nom */
            if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_D) {
                restoreLastNameButton.performClick();
                return true;
            }
            /* CTRL + E → Reset nom */
            if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_E) {
                restoreNameButton.performClick();
                return true;
            }
            /* CTRL + O → Menu favoris */
            if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_O) {
                openFavButton.performClick();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SAF && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                getContentResolver().takePersistableUriPermission(uri, flags);
                pathView.setText("Autorisation SAF enregistrée :\n" + uri);
            } catch (Exception e) {pathView.setText("Erreur autorisation SAF : " + e);}
        }
    }
    // --- ENREGISTREMENT CLASSIQUE, PUIS REPLI SAF --- //
    private void enregistrerfichier() {
        if (receivedUri == null) { pathView.setText("Erreur : aucun fichier reçu."); return; }
        if (chosenFolder == null || !chosenFolder.isDirectory()) { pathView.setText("Erreur : dossier invalide."); return; }
        String fileName = editName.getText().toString().trim();
        if (fileName.isEmpty()) fileName = getNameFromUri(receivedUri);
        if (fileName.isEmpty()) fileName = "fichier";
        fileName = sanitizeFileName(fileName);
        File outFile = new File(chosenFolder, fileName);
        try {
            try {
                copierVers(new FileOutputStream(outFile));
            } catch (Exception classique) {
                if (Build.VERSION.SDK_INT < 21 || !ecrireSAF(chosenFolder.getAbsolutePath(), fileName)) {
                    throw new IOException("Écriture classique impossible : " + classique + " ; repli SAF impossible.");
                }
            }
            lastSavedName = fileName;
            getSharedPreferences("enregistrerfichier", MODE_PRIVATE).edit().putString("last_name", lastSavedName).apply();
            finish();
        } catch (Exception e) { pathView.setText("Erreur lors de l'enregistrement :\n" + e); }
    }
    private void copierVers(OutputStream out) throws Exception {
        try {
            InputStream in = null;
            try {
                in = getContentResolver().openInputStream(receivedUri);
                if (in == null) throw new IOException("Impossible de lire le fichier reçu.");
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) != -1) out.write(buf, 0, len);
                out.flush();
            } finally { if (in != null) in.close(); }
        } finally { out.close(); }
    }
    private boolean ecrireSAF(String cheminPhysique, String nom) {
        if (Build.VERSION.SDK_INT < 21) return false;
        java.util.List<android.content.UriPermission> permissions = getContentResolver().getPersistedUriPermissions();
        if (permissions == null || permissions.isEmpty()) {
            pathView.setText("Aucune autorisation SAF enregistrée. Appuyez sur SAF.");
            return false;
        }
        // Parcourir toutes les autorisations SAF
        for (android.content.UriPermission permission : permissions) {
            if (!permission.isWritePermission()) continue;
            Uri treeUri = permission.getUri();
            try {
                if (ecrireSAFDepuisArbre(treeUri, cheminPhysique, nom)) {return true;}
            } catch (Exception e) {
                android.util.Log.e("SAF", "Erreur avec " + treeUri, e);
            }
        }
        pathView.setText("Aucune autorisation SAF ne permet d'écrire dans :\n" + cheminPhysique);
        return false;
    }
    private boolean ecrireSAFDepuisArbre(
        Uri treeUri,
        String cheminPhysique,
        String nom) throws Exception {
        Cursor cursor = null;
        try {
            String treeId = DocumentsContract.getTreeDocumentId(treeUri);
            int sep = treeId.indexOf(':');
            if (sep < 0) return false;
            String volume = treeId.substring(0, sep);
            String relativeRoot = treeId.substring(sep + 1);
            String root;
            if (volume.equalsIgnoreCase("primary")) {
                root = Environment.getExternalStorageDirectory().getAbsolutePath();
            } else {
                root = "/storage/" + volume;
            }
            if (relativeRoot.length() > 0) {root += "/" + relativeRoot;}
            root = root.replace('\\', '/');
            cheminPhysique = cheminPhysique.replace('\\', '/');
            while (root.endsWith("/") && root.length() > 1) {root = root.substring(0, root.length() - 1);}
            // Vérifier que cette autorisation couvre le dossier choisi
            if (!cheminPhysique.equals(root) &&
                !cheminPhysique.startsWith(root + "/")) {
                return false;
            }
            String relative = cheminPhysique.substring(root.length());
            String documentId = treeId;
            // Parcourir les sous-dossiers
            for (String part : relative.split("/")) {
                if (part.length() == 0) continue;
                Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId);
                cursor = getContentResolver().query(
                    children,
                    new String[] {
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE
                    },
                    null, null, null
                );
                String nextId = null;
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        if (part.equals(cursor.getString(1)) && DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(2))) {
                            nextId = cursor.getString(0);
                            break;
                        }
                    }
                    cursor.close();
                    cursor = null;
                }
                if (nextId == null) return false;
                documentId = nextId;
            }
            // Rechercher le fichier dans le dossier de destination
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId);
            cursor = getContentResolver().query(
                children,
                new String[] {
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                },
                null, null, null
            );
            Uri target = null;
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    if (nom.equals(cursor.getString(1))) {
                        target = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0));
                        break;
                    }
                }
                cursor.close();
                cursor = null;
            }
            // Créer le fichier s'il n'existe pas
            if (target == null) {
                Uri parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId);
                target = DocumentsContract.createDocument(getContentResolver(), parent, "application/octet-stream", nom);
            }
            if (target == null) return false;
            // Copier le fichier reçu vers le fichier SAF
            OutputStream out = getContentResolver().openOutputStream(target, "wt");
            if (out == null) return false;
            copierVers(out);
            pathView.setText("Enregistré avec SAF :\n" + cheminPhysique + "/" + nom);
            return true;
        } finally {
            if (cursor != null) {cursor.close();}
        }
    }
    // --- NETTOYAGE NOM FICHIER --- //
    private String sanitizeFileName(String name) {return name.replaceAll("[\\\\/:*?\"<>|]", "_");}
}


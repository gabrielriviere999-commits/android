package com.gabriel.rechercheapplis;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.AsyncTask;
import android.content.Context;
import android.content.Intent;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.GridView;
import android.widget.SeekBar;
import android.widget.EditText;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ScrollView;
import android.widget.Toast;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.CheckBox;
import android.text.TextWatcher;
import android.text.Editable;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.HashMap;
import java.security.MessageDigest;
public class MainActivity extends Activity {
    private EditText searchText;
    private GridView gridView;
    private Button settingsButton;
    private Button closeButton;
    private ArrayList<AppInfo> allApps;
    private ArrayList<AppInfo> filteredApps;
    private AppAdapter adapter;
    private SharedPreferences preferences;
    private static final String CACHE_KEY = "applications";
    private static final String SIZE_KEY = "icon_size";
    private int iconSize = 32;
    private int iconsPerRow = 4;
    private static final String COLUMNS_KEY = "icons_per_row";
    private static final String DENSITY_KEY = "icon_density";
    private int iconDensity = 90;
    private static final String CLOSE_KEYBOARD_KEY = "close_when_keyboard_hidden";
    private boolean closeWhenKeyboardHidden = false;
    private boolean optionsMenuOpen = false;
    private LinearLayout loadingLayout;
    private TextView loadingText;
    private ProgressBar loadingProgress;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        searchText = findViewById(R.id.searchText);
        gridView = findViewById(R.id.gridView);
        settingsButton = findViewById(R.id.settingsButton);
        closeButton = findViewById(R.id.closeButton);
        loadingLayout = findViewById(R.id.loadingLayout);
        loadingText = findViewById(R.id.loadingText);
        loadingProgress = findViewById(R.id.loadingProgress);
        preferences = getSharedPreferences("app_cache", MODE_PRIVATE);
        iconSize = preferences.getInt(SIZE_KEY, 32);
        iconDensity = preferences.getInt(DENSITY_KEY, 90);
        closeWhenKeyboardHidden = preferences.getBoolean(CLOSE_KEYBOARD_KEY, false);
        iconsPerRow = preferences.getInt(COLUMNS_KEY, 4);
        allApps = new ArrayList<AppInfo>();
        filteredApps = new ArrayList<AppInfo>();
        adapter = new AppAdapter(this, filteredApps);
        gridView.setAdapter(adapter);
        // Focus automatique
        searchText.requestFocus();
        // Affichage du clavier
        searchText.postDelayed(new Runnable() {
                @Override
                public void run() {
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {imm.showSoftInput(searchText, InputMethodManager.SHOW_IMPLICIT);}
                }
            }, 300);
        gridView.post(new Runnable() {
                @Override
                public void run() {updateGridColumns();}
            });
        // Clic sur une application
        gridView.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {openApplication(filteredApps.get(position));}
            }
        );
        gridView.setOnItemLongClickListener(
            new android.widget.AdapterView.OnItemLongClickListener() {
                @Override
                public boolean onItemLongClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                    AppInfo app = filteredApps.get(position);
                    showAppOptions(app);
                    return true;
                }
            }
        );
        // Bouton Fermer
        closeButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {finish();}
            });
        // Recherche instantanée
        searchText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {filterApplications(s.toString());}
                @Override
                public void afterTextChanged(Editable s) {}
            });
        // Touche Entrée
        searchText.setOnEditorActionListener(
            new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                    if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                        openFirstResult();
                        return true;
                    }
                    return false;
                }
            }
        );
        searchText.setOnKeyListener(new View.OnKeyListener() {
                @Override
                public boolean onKey(View v, int keyCode, KeyEvent event) {
                    if (keyCode == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN) {
                        openFirstResult();
                        return true;
                    }
                    return false;
                }
            });
        // Bouton des paramètres
        settingsButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {showSettingsPopup();}
            });
        checkKeyboardVisibility();
        // Chargement immédiat du cache en arrière-plan, puis actualisation automatique des applications
        new LoadApplicationsTask(false).execute();
    }
    // --- CALCUL AUTOMATIQUE DU NOMBRE DE COLONNES --- //
    private void updateGridColumns() {
        int screenWidth = gridView.getWidth();
        if (screenWidth <= 0) {screenWidth = getResources().getDisplayMetrics().widthPixels;}
        float density = getResources().getDisplayMetrics().density;
        // Largeur minimale personnalisable d'une case
        int cellWidth = (int) (iconDensity * density);
        if (cellWidth < 40) {cellWidth = 40;}
        // Calcul automatique du nombre de colonnes
        int columns = screenWidth / cellWidth;
        if (columns < 1) {columns = 1;}
        gridView.setNumColumns(columns);
        iconsPerRow = columns;
    }
    @Override
    public void onConfigurationChanged(
        android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        gridView.post(new Runnable() {
                @Override
                public void run() {updateGridColumns();}
            });
    }
    // --- FERMETURE CLAVIER --- //
    private void checkKeyboardVisibility() {
        searchText.getViewTreeObserver().addOnGlobalLayoutListener(
            new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                private boolean keyboardWasVisible = false;
                @Override
                public void onGlobalLayout() {
                    android.graphics.Rect rect = new android.graphics.Rect();
                    searchText.getRootView().getWindowVisibleDisplayFrame(rect);
                    int screenHeight = searchText.getRootView().getHeight();
                    int keyboardHeight = screenHeight - rect.bottom;
                    boolean keyboardVisible = keyboardHeight > screenHeight * 0.15;
                    if (keyboardWasVisible && !keyboardVisible) {
                        if (closeWhenKeyboardHidden && !optionsMenuOpen) {finish();}
                    }
                    keyboardWasVisible = keyboardVisible;
                }
            }
        );
    }
    // --- FERMETURE SI L'APPLICATION PERD LE FOCUS --- //
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus && closeWhenKeyboardHidden && !optionsMenuOpen) {finish();}
    }
    // --- FENETRE DES PARAMETRES --- //
    private void showSettingsPopup() {
        optionsMenuOpen = true;
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);
        scrollView.addView(layout);
        TextView title = new TextView(this);
        title.setText("Résolution des icônes");
        title.setTextSize(16);
        layout.addView(title);
        final Spinner resolutionSpinner = new Spinner(this);
        final int[] sizes = {16, 32, 48, 64, 96, 128, 192, 256};
        String[] resolutions = {
            "16 x 16 pixels",
            "32 x 32 pixels",
            "48 x 48 pixels",
            "64 x 64 pixels",
            "96 x 96 pixels",
            "128 x 128 pixels",
            "192 x 192 pixels",
            "256 x 256 pixels"
        };
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, resolutions);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        resolutionSpinner.setAdapter(spinnerAdapter);
        int selectedPosition = 5;
        for (int i = 0; i < sizes.length; i++) {
            if (sizes[i] == iconSize) {
                selectedPosition = i;
                break;
            }
        }
        resolutionSpinner.setSelection(selectedPosition);
        layout.addView(resolutionSpinner);
        // Densité des icônes
        TextView densityTitle = new TextView(this);
        densityTitle.setText("Densité des icônes");
        densityTitle.setTextSize(16);
        densityTitle.setPadding(0, 25, 0, 5);
        layout.addView(densityTitle);
        final TextView densityValue = new TextView(this);
        layout.addView(densityValue);
        final SeekBar densitySeekBar = new SeekBar(this);
        densitySeekBar.setMax(160);
        // Conversion de 40-200 en progression de 0-160
        densitySeekBar.setProgress(iconDensity - 40);
        densityValue.setText(iconDensity + " dp");
        densitySeekBar.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    int value = progress + 40;
                    densityValue.setText(value + " dp");
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            }
        );
        layout.addView(densitySeekBar);
        // Option : fermer l'application quand le clavier est masqué
        final CheckBox closeKeyboardCheckBox = new CheckBox(this);
        closeKeyboardCheckBox.setText("Fermer l'application quand le clavier est masqué");
        closeKeyboardCheckBox.setChecked(closeWhenKeyboardHidden);
        layout.addView(closeKeyboardCheckBox);
        final AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Paramètres des applications")
            .setView(scrollView)
            .setNegativeButton("Annuler", null)
            .setNeutralButton("Appliquer", null)
            .setPositiveButton("Actualiser", null)
            .create();
        dialog.setOnShowListener(
            new DialogInterface.OnShowListener() {
                @Override
                public void onShow(DialogInterface dialogInterface) {
                    // Bouton APPLIQUER
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                // Récupérer uniquement la densité
                                iconDensity = densitySeekBar.getProgress() + 40;
                                // Enregistrer la densité
                                preferences.edit().putInt(DENSITY_KEY, iconDensity).apply();
                                // Appliquer immédiatement
                                updateGridColumns();
                                // Clavier masqué
                                closeWhenKeyboardHidden = closeKeyboardCheckBox.isChecked();
                                preferences.edit().putBoolean(CLOSE_KEYBOARD_KEY, closeWhenKeyboardHidden).apply();
                                // Fermer la fenêtre
                                dialog.dismiss();
                            }
                        });
                    // Bouton ACTUALISER
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                int position = resolutionSpinner.getSelectedItemPosition();
                                iconSize = sizes[position];
                                iconDensity = densitySeekBar.getProgress() + 40;
                                // Enregistrer les deux paramètres
                                preferences.edit().putInt(SIZE_KEY, iconSize).putInt(DENSITY_KEY, iconDensity).apply();
                                updateGridColumns();
                                // Clavier masqué
                                closeWhenKeyboardHidden = closeKeyboardCheckBox.isChecked();
                                preferences.edit().putBoolean(CLOSE_KEYBOARD_KEY, closeWhenKeyboardHidden).apply();
                                dialog.dismiss();
                                // Recharger les icônes
                                new LoadApplicationsTask(true).execute();
                            }
                        });
                }
            }
        );
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {optionsMenuOpen = false;}
            });
        dialog.show();
    }
    // --- MENU DES ACTIONS --- //
    private void showAppOptions(final AppInfo app) {
        optionsMenuOpen = true;
        final String[] options = {
            "Informations",
            "Ouvrir dans Play Store"
        };
        final AlertDialog dialog = new AlertDialog.Builder(this).setTitle(app.name).setItems(options, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == 0) {openAppInformation(app);}
                    else if (which == 1) {openAppInPlayStore(app);}
                }
            })
            .setNegativeButton("Annuler", null).create();
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {optionsMenuOpen = false;}
            });
        dialog.show();
    }
    private void openAppInformation(AppInfo app) {
        try {
            Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(android.net.Uri.parse("package:" + app.packageName));
            startActivity(intent);
        } catch (Exception e) {Toast.makeText(this, "Impossible d'ouvrir les informations de cette application", Toast.LENGTH_SHORT).show();}
    }
    private void openAppInPlayStore(AppInfo app) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=" + app.packageName));
            intent.setPackage("com.android.vending");
            startActivity(intent);
        } catch (Exception e) {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=" + app.packageName));
                startActivity(intent);
            } catch (Exception ex) {Toast.makeText(this, "Impossible d'ouvrir le Play Store", Toast.LENGTH_SHORT).show();}
        }
    }
    // --- CHARGEMENT DES APPLICATIONS --- //
    private class LoadApplicationsTask
    extends AsyncTask<Void, Integer, ArrayList<AppInfo>> {
        private ArrayList<AppInfo> cachedApps;
        private boolean forceReloadIcons;
        public LoadApplicationsTask(boolean forceReloadIcons) {this.forceReloadIcons = forceReloadIcons;}
        public void updateProgress(int current, int total) {publishProgress(current, total);}
        @Override
        protected void onPreExecute() {
            // Ne pas afficher de fenêtre de chargement tant que le cache n'a pas été vérifié.
            loadingLayout.setVisibility(View.GONE);
            loadingProgress.setProgress(0);
        }
        @Override
        protected ArrayList<AppInfo> doInBackground(Void... params) {
            // Lire le cache en arrière-plan
            cachedApps = loadCache();
            if (!cachedApps.isEmpty()) {
                // Afficher immédiatement les applications en cache
                publishProgress(-1);
            } else {
                // Aucun cache : afficher le chargement initial
                publishProgress(-2);
            }
            // Actualiser les applications en arrière-plan
            ArrayList<AppInfo> apps = scanApplications(this, cachedApps, forceReloadIcons);
            // Enregistrer le cache actualisé
            saveCache(apps);
            return apps;
        }
        @Override
        protected void onProgressUpdate(Integer... values) {

            // Cache disponible
            if (values.length == 1 && values[0] == -1) {
                allApps.clear();
                allApps.addAll(cachedApps);
                filterApplications(searchText.getText().toString());
                // Les applications sont déjà disponibles : ne pas afficher de fenêtre de chargement.
                loadingLayout.setVisibility(View.GONE);
                return;
            }
            // Aucun cache disponible
            if (values.length == 1 && values[0] == -2) {
                loadingLayout.setVisibility(View.VISIBLE);
                loadingProgress.setProgress(0);
                loadingText.setText("Premier chargement des applications...");
                return;
            }
            if (values.length == 2) {
                int current = values[0];
                int total = values[1];
                int percent = 0;
                if (total > 0) {percent = (current * 100) / total;}
                loadingProgress.setProgress(percent);
                loadingText.setText("Actualisation : " + percent + "%");
            }
        }
        @Override
        protected void onPostExecute(ArrayList<AppInfo> result) {
            allApps.clear();
            allApps.addAll(result);
            filterApplications(searchText.getText().toString());
            loadingProgress.setProgress(100);
            loadingText.setText("Terminé !");
            loadingLayout.postDelayed(new Runnable() {
                    @Override
                    public void run() {loadingLayout.setVisibility(View.GONE);}
                }, 400);
        }
    }
    // --- SCAN DES APPLICATIONS --- //
    private ArrayList<AppInfo> scanApplications(LoadApplicationsTask task, ArrayList<AppInfo> cachedApps, boolean forceReloadIcons) {
        ArrayList<AppInfo> apps = new ArrayList<AppInfo>();
        HashMap<String, AppInfo> cacheMap = new HashMap<String, AppInfo>();
        // Préparer le cache
        for (int i = 0; i < cachedApps.size(); i++) {
            AppInfo cached = cachedApps.get(i);
            String key = cached.packageName + "/" + cached.activityName;
            cacheMap.put(key, cached);
        }
        PackageManager pm = getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        ArrayList<ResolveInfo> activities = new ArrayList<ResolveInfo>(pm.queryIntentActivities(intent, 0));
        int total = activities.size();
        for (int i = 0; i < total; i++) {
            try {
                ResolveInfo info = activities.get(i);
                String packageName = info.activityInfo.packageName;
                String activityName = info.activityInfo.name;
                if (!packageName.equals(getPackageName())) {
                    String key = packageName + "/" + activityName;
                    AppInfo app = new AppInfo();
                    app.name = info.loadLabel(pm).toString();
                    app.packageName = packageName;
                    app.activityName = activityName;
                    app.iconFile = getIconFileName(packageName, activityName);
                    AppInfo cached = cacheMap.get(key);
                    if (!forceReloadIcons && cached != null && cached.icon != null && cached.icon.getWidth() == iconSize && cached.iconFile.equals(app.iconFile)) {
                        // Réutiliser l'icône existante
                        app.icon = cached.icon;
                        app.iconNeedsSaving = false;
                    } else {
                        // Nouvelle icône ou nouvelle résolution
                        Drawable drawable = info.loadIcon(pm);
                        app.icon = resizeIcon(drawable);
                        app.iconNeedsSaving = true;
                    }
                    apps.add(app);
                }
            } catch (Exception e) {
                // Ignorer les applications inaccessibles
            }
            task.updateProgress(i + 1, total);
        }
        // Tri alphabétique
        Collections.sort(apps, new Comparator<AppInfo>() {
                @Override
                public int compare(AppInfo a, AppInfo b) {return a.name.compareToIgnoreCase(b.name);}
            }
        );
        return apps;
    }
    // --- REDIMENSIONNEMENT DES ICONES --- //
    private Bitmap resizeIcon(Drawable drawable) {
        Bitmap bitmap = Bitmap.createBitmap(iconSize, iconSize, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, iconSize, iconSize);
        drawable.draw(canvas);
        return bitmap;
    }
    // --- NOM DU FICHIER DE CACHE --- //
    private String getIconFileName(
        String packageName,
        String activityName) {
        try {
            String value = packageName + "/" + activityName + "/" + iconSize;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes("UTF-8"));
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < hash.length; i++) {result.append(String.format(Locale.US, "%02x", hash[i] & 0xff));}
            return result.toString() + ".png";
        } catch (Exception e) {return String.valueOf((packageName + activityName + iconSize).hashCode()) + ".png";}
    }
    // --- ENREGISTREMENT DU CACHE --- //
    private void saveCache(ArrayList<AppInfo> apps) {
        JSONArray jsonArray = new JSONArray();
        for (int i = 0; i < apps.size(); i++) {
            AppInfo app = apps.get(i);
            try {
                // Enregistrer uniquement les nouvelles icônes
                if (app.icon != null && app.iconNeedsSaving) {
                    File file = new File(getFilesDir(), app.iconFile);
                    FileOutputStream output = new FileOutputStream(file);
                    app.icon.compress(Bitmap.CompressFormat.PNG, 100, output);
                    output.close();
                    app.iconNeedsSaving = false;
                }
                JSONObject object = new JSONObject();
                object.put("name", app.name);
                object.put("package", app.packageName);
                object.put("activity", app.activityName);
                object.put("icon", app.iconFile);
                jsonArray.put(object);
            } catch (Exception e) {
                // Continuer avec l'application suivante
            }
        }
        preferences.edit().putString(CACHE_KEY, jsonArray.toString()).apply();
    }
    // --- LECTURE DU CACHE --- //
    private ArrayList<AppInfo> loadCache() {
        ArrayList<AppInfo> apps = new ArrayList<AppInfo>();
        try {
            String json = preferences.getString(CACHE_KEY, "");
            if (json.length() == 0) {return apps;}
            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject object = jsonArray.getJSONObject(i);
                AppInfo app = new AppInfo();
                app.name = object.getString("name");
                app.packageName = object.getString("package");
                app.activityName = object.getString("activity");
                app.iconFile = object.getString("icon");
                File file = new File(getFilesDir(), app.iconFile);
                if (file.exists()) {app.icon = BitmapFactory.decodeFile(file.getAbsolutePath());}
                apps.add(app);
            }
        } catch (Exception e) {apps.clear();}
        return apps;
    }
    // --- SUPPRIMER LES ACCENTS ---
    private String removeAccents(String text) {
        String normalized = Normalizer.normalize(text.toLowerCase(Locale.getDefault()), Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
    // --- RECHERCHE SANS ACCENTS ---
    private void filterApplications(String query) {
        filteredApps.clear();
        String search = removeAccents(query.trim());
        for (int i = 0; i < allApps.size(); i++) {
            AppInfo app = allApps.get(i);
            String appName = removeAccents(app.name);
            if (appName.contains(search)) {filteredApps.add(app);}
        }
        adapter.notifyDataSetChanged();
    }
    // --- OUVERTURE D'UNE APPLICATION --- //
    private void openApplication(AppInfo app) {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(new ComponentName(app.packageName, app.activityName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(intent);
            finish();
            overridePendingTransition(0, 0);
        } catch (Exception e) {
            Toast.makeText(this, "Impossible d'ouvrir cette application", Toast.LENGTH_SHORT).show();
        }
    }
    // --- OUVRIR LE PREMIER RESULTAT --- //
    private void openFirstResult() {
        if (filteredApps.size() > 0) {openApplication(filteredApps.get(0));}
        else {Toast.makeText(this, "Aucune application trouvée", Toast.LENGTH_SHORT).show();}
    }
    // --- STRUCTURE D'UNE APPLICATION --- //
    public static class AppInfo {
        String name;
        String packageName;
        String activityName;
        String iconFile;
        Bitmap icon;
        boolean iconNeedsSaving;
    }
    // --- ADAPTATEUR DE LA GRILLE --- //
    public class AppAdapter extends BaseAdapter {
        private Context context;
        private ArrayList<AppInfo> apps;
        public AppAdapter(
            Context context,
            ArrayList<AppInfo> apps) {
            this.context = context;
            this.apps = apps;
        }
        @Override
        public int getCount() {return apps.size();}
        @Override
        public Object getItem(int position) {return apps.get(position);}
        @Override
        public long getItemId(int position) {return position;}
        @Override
        public View getView(int position, View convertView, android.view.ViewGroup parent) {
            View view = convertView;
            if (view == null) {view = getLayoutInflater().inflate(R.layout.item_application, parent, false);}
            ImageView icon = (ImageView) view.findViewById(R.id.appIcon);
            TextView name = (TextView) view.findViewById(R.id.appName);
            AppInfo app = apps.get(position);
            if (app.icon != null) {icon.setImageBitmap(app.icon);}
            else {icon.setImageDrawable(null);}
            name.setText(app.name);
            return view;
        }
    }
}

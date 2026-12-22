package com.gabriel.panneauwidget;
import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.ComponentName;
import android.os.Bundle;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.text.InputType;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.HorizontalScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
public class MainActivity extends Activity {
    private static final int HOST_ID = 0x50414E;
    private static final int REQUEST_CONFIGURE_WIDGET = 4101;
    private static final String PREFS_NAME = "panneau_widgets";
    private static final String PREF_WIDGET_IDS = "widget_ids";
    private AppWidgetManager appWidgetManager;
    private AppWidgetHost appWidgetHost;
    private FrameLayout listeWidgets;
    private TextView messageVide;
    private Button boutonAjouter;
    private Button boutonEdition;
    private Button boutonExporter;
    private Button boutonImporter;
    private Button boutonOrdrePages;
    private boolean modeEdition = false;
    private static final int REQUEST_BIND_WIDGET = 4102;
    private final ArrayList<JSONObject> widgetsAImporter = new ArrayList<JSONObject>();
    private int indexImport = 0;
    private boolean importEnCours = false;
    private final ArrayList<Integer> widgetIds = new ArrayList<Integer>();
    private final Set<Integer> vuesAjoutees = new HashSet<Integer>();
    private int widgetEnAttente = AppWidgetManager.INVALID_APPWIDGET_ID;
    private android.app.Dialog dialogueActif;
    private int largeurEcran;
    private LinearLayout racine;
    private Button boutonFond;
    private LinearLayout panneauOpacite;
    private SeekBar curseurFond;
    private TextView texteFond;
    private int opaciteFond = 100;
    private Button boutonPagePrecedente;
    private Button boutonPageSuivante;
    private TextView textePage;
    private int pageCourante = 0;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        appWidgetManager = AppWidgetManager.getInstance(this);
        appWidgetHost = new AppWidgetHost(this, HOST_ID);
        largeurEcran = getResources().getDisplayMetrics().widthPixels;
        pageCourante = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getInt("page_courante", 0);
        construireInterface();
        // Restaurer la dernière opacité enregistrée
        opaciteFond = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getInt("opacite_fond", 100);
        curseurFond.setProgress(opaciteFond);
        appliquerOpaciteFond(opaciteFond);
        // Écouteur du curseur
        curseurFond.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(
                    SeekBar seekBar, int progress, boolean fromUser) {
                    opaciteFond = progress;
                    appliquerOpaciteFond(progress);
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putInt("opacite_fond", opaciteFond).apply();}
            }
        );
        restaurerWidgets();
    }
    // --- INTERFACE --- //
    private void construireInterface() {
        racine = new LinearLayout(this);
        racine.setOrientation(LinearLayout.VERTICAL);
        // Barre supérieure avec défilement horizontal
        HorizontalScrollView scrollBarre = new HorizontalScrollView(this);
        scrollBarre.setHorizontalScrollBarEnabled(false);
        scrollBarre.setFillViewport(false);
        LinearLayout barre = new LinearLayout(this);
        barre.setOrientation(LinearLayout.HORIZONTAL);
        barre.setGravity(Gravity.CENTER_VERTICAL);
        barre.setLayoutParams(new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        Button boutonFermer = new Button(this);
        boutonFermer.setText("Fermer");
        boutonFermer.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {finish();}
            }
        );
        barre.addView(boutonFermer);
        boutonEdition = new Button(this);
        boutonEdition.setText("Modifier");
        boutonEdition.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {changerModeEdition();}
            }
        );
        barre.addView(boutonEdition);
        // Page précédente
        boutonPagePrecedente = new Button(this);
        boutonPagePrecedente.setText("◀");
        boutonPagePrecedente.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (pageCourante > 0) {changerPage(pageCourante - 1);}
                }
            }
        );
        barre.addView(boutonPagePrecedente);
        // Numéro de page
        textePage = new TextView(this);
        textePage.setTextColor(Color.WHITE);
        textePage.setTextSize(15);
        textePage.setGravity(Gravity.CENTER);
        textePage.setPadding(dp(8), 0, dp(8), 0);
        textePage.setText("Page " + (pageCourante + 1));
        barre.addView(textePage);
        // Page suivante
        boutonPageSuivante = new Button(this);
        boutonPageSuivante.setText("▶");
        boutonPageSuivante.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {changerPage(pageCourante + 1);}
            }
        );
        barre.addView(boutonPageSuivante);
        boutonFond = new Button(this);
        boutonFond.setText("Fond");
        boutonFond.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (panneauOpacite.getVisibility() == View.VISIBLE) {panneauOpacite.setVisibility(View.GONE);}
                    else {panneauOpacite.setVisibility(View.VISIBLE);}
                }
            }
        );
        barre.addView(boutonFond);
        boutonAjouter = new Button(this);
        boutonAjouter.setText("+ Ajouter");
        boutonAjouter.setVisibility(View.GONE);
        boutonAjouter.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    try {
                        ouvrirSelecteurWidgets();
                    } catch (Throwable e) {
                        afficherDiagnostic("Ouverture de la liste des widgets", e);
                    }
                }
            }
        );
        barre.addView(boutonAjouter);
        boutonExporter = new Button(this);
        boutonExporter.setText("Exporter");
        boutonExporter.setVisibility(View.GONE);
        boutonExporter.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {afficherExportJSON();}
            }
        );
        barre.addView(boutonExporter);
        boutonImporter = new Button(this);
        boutonImporter.setText("Importer");
        boutonImporter.setVisibility(View.GONE);
        boutonImporter.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {afficherImportJSON();}
            }
        );
        barre.addView(boutonImporter);
        boutonOrdrePages = new Button(this);
        boutonOrdrePages.setText("Ordre pages");
        boutonOrdrePages.setVisibility(View.GONE);
        boutonOrdrePages.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {afficherOrdrePages();}
            }
        );
        barre.addView(boutonOrdrePages);
        scrollBarre.addView(barre);
        racine.addView(scrollBarre, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // Panneau de réglage de l'opacité du fond
        panneauOpacite = new LinearLayout(this);
        panneauOpacite.setOrientation(LinearLayout.VERTICAL);
        panneauOpacite.setVisibility(View.GONE);
        texteFond = new TextView(this);
        texteFond.setTextColor(Color.WHITE);
        texteFond.setGravity(Gravity.CENTER);
        texteFond.setTextSize(14);
        panneauOpacite.addView(texteFond, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(30)));
        curseurFond = new SeekBar(this);
        curseurFond.setMax(100);
        panneauOpacite.addView(curseurFond, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(45)));
        racine.addView(panneauOpacite, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // Zone des widgets sans défilement
        listeWidgets = new FrameLayout(this);
        listeWidgets = new FrameLayout(this);
        messageVide = new TextView(this);
        messageVide.setText("Aucun widget ajouté.\nAppuie sur Modifier puis + Ajouter.");
        messageVide.setTextSize(16);
        messageVide.setTextColor(Color.GRAY);
        messageVide.setGravity(Gravity.CENTER);
        messageVide.setPadding(dp(20), dp(20), dp(20), dp(20));
        listeWidgets.addView(messageVide, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(300), Gravity.TOP));
        racine.addView(listeWidgets, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(racine);
    }
    private void appliquerOpaciteFond(int opacite) {
        int alpha = (int)(255 * opacite / 100.0f);
        int couleur = Color.argb(alpha, Color.red(Color.BLACK), Color.green(Color.BLACK), Color.blue(Color.BLACK));
        racine.setBackgroundColor(couleur);
        texteFond.setText("Opacité du fond : " + opacite + " %");
    }
    private void changerPage(int nouvellePage) {
        if (nouvellePage < 0) {return;}
        pageCourante = nouvellePage;
        // Mémoriser la page actuelle
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putInt("page_courante", pageCourante)
            .apply();
        // Actualiser le numéro affiché
        textePage.setText("Page " + (pageCourante + 1));
        // Afficher les widgets de cette page
        reconstruireListeWidgets();
    }
    // --- GESTION DE L'ORDRE DES PAGES --- //
    private int nombreDePages() {
        int maximum = pageCourante;
        for (int i = 0; i < widgetIds.size(); i++) {
            int page = getPageWidget(widgetIds.get(i));
            if (page > maximum) {
                maximum = page;
            }
        }
        return maximum + 1;
    }
    // Afficher la fenêtre de gestion des pages
    private void afficherOrdrePages() {
        final LinearLayout conteneur = new LinearLayout(this);
        conteneur.setOrientation(LinearLayout.VERTICAL);
        conteneur.setPadding(dp(8), dp(8), dp(8), dp(8));
        final android.widget.ScrollView defilement =
            new android.widget.ScrollView(this);
        defilement.addView(conteneur);
        final AlertDialog dialogue = new AlertDialog.Builder(this)
            .setTitle("Ordre des pages")
            .setView(defilement)
            .setPositiveButton("Fermer", null)
            .create();
        final Runnable[] actualiser = new Runnable[1];
        actualiser[0] = new Runnable() {
            @Override
            public void run() {
                conteneur.removeAllViews();
                int nombre = nombreDePages();
                for (int i = 0; i < nombre; i++) {
                    final int position = i;
                    LinearLayout ligne = new LinearLayout(MainActivity.this);
                    ligne.setOrientation(LinearLayout.HORIZONTAL);
                    ligne.setGravity(Gravity.CENTER_VERTICAL);
                    ligne.setPadding(0, dp(4), 0, dp(4));
                    // Nom de la page
                    TextView nomPage = new TextView(MainActivity.this);
                    nomPage.setText("Page " + (i + 1));
                    nomPage.setTextColor(Color.WHITE);
                    nomPage.setTextSize(17);
                    nomPage.setGravity(Gravity.CENTER_VERTICAL);
                    ligne.addView(nomPage, new LinearLayout.LayoutParams(0, dp(48), 1));
                    // Bouton monter
                    Button monter = new Button(MainActivity.this);
                    monter.setText("▲");
                    monter.setTextSize(14);
                    monter.setEnabled(position > 0);
                    monter.setOnClickListener(
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View view) {
                                deplacerPage(position, position - 1);
                                actualiser[0].run();
                            }
                        }
                    );
                    ligne.addView(monter, new LinearLayout.LayoutParams(dp(55), dp(48)));
                    // Bouton descendre
                    Button descendre = new Button(MainActivity.this);
                    descendre.setText("▼");
                    descendre.setTextSize(14);
                    descendre.setEnabled(position < nombre - 1);
                    descendre.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View view) {
                                deplacerPage(position, position + 1);
                                actualiser[0].run();
                            }
                        }
                    );
                    ligne.addView(descendre, new LinearLayout.LayoutParams(dp(55), dp(48)));
                    // Bouton supprimer
                    Button supprimer = new Button(MainActivity.this);
                    supprimer.setText("X");
                    supprimer.setTextSize(14);
                    supprimer.setEnabled(nombre > 1);
                    supprimer.setOnClickListener(
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View view) {
                                new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("Supprimer la page")
                                    .setMessage(
                                    "Supprimer la page " +
                                    (position + 1) +
                                    " et tous ses widgets ?"
                                )
                                    .setNegativeButton("Annuler", null)
                                    .setPositiveButton(
                                    "Supprimer",
                                    new android.content.DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(android.content.DialogInterface dialog, int which) {
                                            supprimerPage(position);
                                            actualiser[0].run();
                                        }
                                    }
                                )
                                    .show();
                            }
                        }
                    );
                    ligne.addView(supprimer, new LinearLayout.LayoutParams(dp(55), dp(48)));
                    conteneur.addView(ligne, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                    // Séparateur
                    View separateur = new View(MainActivity.this);
                    separateur.setBackgroundColor(0xFF666666);
                    conteneur.addView(separateur, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
                }
            }
        };
        actualiser[0].run();
        dialogue.show();
    }
    // Déplacer une page en échangeant ses numéros
    private void deplacerPage(int anciennePage, int nouvellePage) {
        if (anciennePage < 0 ||
            nouvellePage < 0 ||
            anciennePage >= nombreDePages() ||
            nouvellePage >= nombreDePages()) {
            return;
        }
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        android.content.SharedPreferences.Editor editeur = prefs.edit();
        // Déplacer tous les widgets concernés
        for (int i = 0; i < widgetIds.size(); i++) {
            int id = widgetIds.get(i);
            int page = getPageWidget(id);
            if (page == anciennePage) {editeur.putInt("page_" + id, nouvellePage);}
            else if (page == nouvellePage) {editeur.putInt("page_" + id, anciennePage);}
        }
        // Conserver la page actuellement affichée
        if (pageCourante == anciennePage) {pageCourante = nouvellePage;}
        else if (pageCourante == nouvellePage) {pageCourante = anciennePage;}
        editeur.putInt("page_courante", pageCourante);
        editeur.apply();
        textePage.setText("Page " + (pageCourante + 1));
        reconstruireListeWidgets();
    }
    // Supprimer une page et ses widgets
    private void supprimerPage(int pageASupprimer) {
        if (nombreDePages() <= 1) {
            Toast.makeText(this, "Impossible de supprimer la dernière page.", Toast.LENGTH_SHORT).show();
            return;
        }
        android.content.SharedPreferences.Editor editeur = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        ArrayList<Integer> copie = new ArrayList<Integer>(widgetIds);
        // Supprimer les widgets de cette page
        for (int i = 0; i < copie.size(); i++) {
            int id = copie.get(i);
            int page = getPageWidget(id);
            if (page == pageASupprimer) {
                appWidgetHost.deleteAppWidgetId(id);
                widgetIds.remove(Integer.valueOf(id));
                vuesAjoutees.remove(id);
                editeur.remove("x_" + id);
                editeur.remove("y_" + id);
                editeur.remove("largeur_" + id);
                editeur.remove("hauteur_" + id);
                editeur.remove("opacite_" + id);
                editeur.remove("page_" + id);
            }
            else if (page > pageASupprimer) {
                // Décaler les pages suivantes vers le bas
                editeur.putInt("page_" + id, page - 1);
            }
        }
        // Adapter la page actuellement affichée
        if (pageCourante > pageASupprimer) {pageCourante--;}
        else if (pageCourante == pageASupprimer) {pageCourante = Math.min(pageASupprimer, nombreDePages() - 2);}
        editeur.putInt("page_courante", pageCourante);
        editeur.apply();
        enregistrerWidgets();
        textePage.setText("Page " + (pageCourante + 1));
        reconstruireListeWidgets();
        Toast.makeText(this, "Page supprimée.", Toast.LENGTH_SHORT).show();
    }
    private int getPageWidget(int id) {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getInt("page_" + id, 0);
    }
    private String genererJSON() {
        JSONObject resultat = new JSONObject();
        JSONArray widgets = new JSONArray();
        try {
            resultat.put("version", 1);
            for (int i = 0; i < widgetIds.size(); i++) {
                int id = widgetIds.get(i);
                // Ignorer les widgets des autres pages
                if (getPageWidget(id) != pageCourante) {continue;}
                AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(id);
                if (info == null) {continue;}
                JSONObject widget = new JSONObject();
                widget.put("provider", info.provider.flattenToString());
                widget.put("x", getDimension(id, "x", 0));
                widget.put("y", getDimension(id, "y", 0));
                widget.put("largeur", getDimension(id, "largeur", dp(info.minWidth)));
                widget.put("hauteur", getDimension(id, "hauteur", dp(info.minHeight)));
                widget.put("opacite", getDimension(id, "opacite", 100));
                widgets.put(widget);
            }
            resultat.put("widgets", widgets);
            // resultat.put("page", pageCourante + 1);
            return resultat.toString(2).replace("\\/", "/");
        } catch (JSONException e) {return "";}
    }
    private void afficherExportJSON() {
        final android.widget.EditText champ = new android.widget.EditText(this);
        champ.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        champ.setGravity(Gravity.TOP | Gravity.LEFT);
        champ.setMinLines(10);
        champ.setMaxLines(18);
        champ.setText(genererJSON());
        champ.setTextIsSelectable(true);
        champ.setPadding(dp(12), dp(12), dp(12), dp(12));
        new AlertDialog.Builder(this)
            .setTitle("Exporter les widgets JSON")
            .setView(champ)
            .setPositiveButton("Fermer", null)
            .setNeutralButton("Copier",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface dialog, int which) {
                    android.content.ClipboardManager pressePapier = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    android.content.ClipData copie = android.content.ClipData.newPlainText("Widgets JSON", champ.getText().toString());
                    pressePapier.setPrimaryClip(copie);
                    Toast.makeText(MainActivity.this, "JSON copié dans le presse-papiers !", Toast.LENGTH_LONG).show();
                }
            }
        )
            .show();
    }
    private void afficherImportJSON() {
        final android.widget.EditText champ = new android.widget.EditText(this);
        champ.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        champ.setGravity(Gravity.TOP | Gravity.LEFT);
        champ.setMinLines(10);
        champ.setMaxLines(18);
        champ.setHint("Colle ici le JSON des widgets...");
        champ.setPadding(dp(12), dp(12), dp(12), dp(12));
        new AlertDialog.Builder(this)
            .setTitle("Importer les widgets JSON")
            .setView(champ)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Importer",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(
                    android.content.DialogInterface dialog,
                    int which) {
                    importerJSON(champ.getText().toString());
                }
            }
        )
            .show();
    }
    private void importerJSON(String texte) {
        try {
            JSONObject resultat = new JSONObject(texte);
            if (resultat.getInt("version") != 1) {
                Toast.makeText(this, "Version JSON non compatible.", Toast.LENGTH_LONG).show();
                return;
            }
            JSONArray widgets = resultat.getJSONArray("widgets");
            widgetsAImporter.clear();
            for (int i = 0; i < widgets.length(); i++) {
                JSONObject widget = widgets.getJSONObject(i);
                if (!widget.has("provider") ||
                    !widget.has("largeur") ||
                    !widget.has("hauteur") ||
                    !widget.has("x") ||
                    !widget.has("y")) {
                    continue;
                }
                widgetsAImporter.add(widget);
            }
            if (widgetsAImporter.size() == 0) {
                Toast.makeText(this, "Aucun widget valide trouvé.", Toast.LENGTH_SHORT).show();
                return;
            }
            supprimerTousLesWidgets();
            indexImport = 0;
            importEnCours = true;
            importerWidgetSuivant();
        } catch (Exception e) {Toast.makeText(this, "JSON invalide : " + e.getMessage(), Toast.LENGTH_LONG).show();}
    }
    private void importerWidgetSuivant() {
        if (!importEnCours) {return;}
        if (indexImport >= widgetsAImporter.size()) {
            importEnCours = false;
            Toast.makeText(this, "Importation terminée.", Toast.LENGTH_LONG).show();
            reconstruireListeWidgets();
            return;
        }
        JSONObject widget = widgetsAImporter.get(indexImport);
        indexImport++;
        try {
            String nomProvider = widget.getString("provider");
            ComponentName provider = ComponentName.unflattenFromString(nomProvider);
            if (provider == null) {
                importerWidgetSuivant();
                return;
            }
            // Vérifier que le fournisseur existe
            AppWidgetProviderInfo infoTrouve = null;
            ArrayList<AppWidgetProviderInfo> fournisseurs = new ArrayList<AppWidgetProviderInfo>(appWidgetManager.getInstalledProviders());
            for (int i = 0; i < fournisseurs.size(); i++) {
                AppWidgetProviderInfo info = fournisseurs.get(i);
                if (provider.equals(info.provider)) {
                    infoTrouve = info;
                    break;
                }
            }
            if (infoTrouve == null) {
                Toast.makeText(this, "Widget indisponible : " + provider.getClassName(), Toast.LENGTH_SHORT).show();
                importerWidgetSuivant();
                return;
            }
            // Créer un nouvel identifiant Android
            widgetEnAttente = appWidgetHost.allocateAppWidgetId();
            final int id = widgetEnAttente;
            // Restaurer les dimensions et positions
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt("x_" + id, widget.getInt("x"))
                .putInt("y_" + id, widget.getInt("y"))
                .putInt("largeur_" + id, widget.getInt("largeur"))
                .putInt("hauteur_" + id, widget.getInt("hauteur"))
                .putInt("opacite_" + id, widget.optInt("opacite", 100))
                .putInt("page_" + id, pageCourante)
                .apply();
            // Autoriser l'association du widget
            boolean associe = false;
            if (Build.VERSION.SDK_INT >= 21) {associe = appWidgetManager.bindAppWidgetIdIfAllowed(id, provider);}
            if (associe) {afficherWidgetEnAttente();}
            else {
                // Demander l'autorisation Android
                Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND);
                intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
                intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider);
                try {
                    startActivityForResult(intent, REQUEST_BIND_WIDGET);
                } catch (Exception e) {
                    supprimerWidgetEnAttente();
                    importerWidgetSuivant();
                }
            }
        } catch (Exception e) {
            supprimerWidgetEnAttente();
            importerWidgetSuivant();
        }
    }
    private void supprimerTousLesWidgets() {
        ArrayList<Integer> copie = new ArrayList<Integer>(widgetIds);
        for (int i = 0; i < copie.size(); i++) {
            int id = copie.get(i);
            if (getPageWidget(id) == pageCourante) {
                appWidgetHost.deleteAppWidgetId(id);
                widgetIds.remove(Integer.valueOf(id));
                vuesAjoutees.remove(id);
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .remove("x_" + id)
                    .remove("y_" + id)
                    .remove("largeur_" + id)
                    .remove("hauteur_" + id)
                    .remove("opacite_" + id)
                    .remove("page_" + id)
                    .apply();
            }
        }
        enregistrerWidgets();
        reconstruireListeWidgets();
    }
    // --- MODE EDITION --- //
    private void changerModeEdition() {
        modeEdition = !modeEdition;
        if (modeEdition) {
            boutonEdition.setText("Terminer");
            boutonAjouter.setVisibility(View.VISIBLE);
            boutonExporter.setVisibility(View.VISIBLE);
            boutonImporter.setVisibility(View.VISIBLE);
            boutonOrdrePages.setVisibility(View.VISIBLE);
        } else {
            boutonEdition.setText("Modifier");
            boutonAjouter.setVisibility(View.GONE);
            boutonExporter.setVisibility(View.GONE);
            boutonImporter.setVisibility(View.GONE);
            boutonOrdrePages.setVisibility(View.GONE);
        }
        reconstruireListeWidgets();
    }
    // --- SELECTION DES WIDGETS --- //
    private void ouvrirSelecteurWidgets() {
        final ArrayList<AppWidgetProviderInfo> fournisseurs = new ArrayList<AppWidgetProviderInfo>(appWidgetManager.getInstalledProviders());
        if (fournisseurs.size() == 0) {
            Toast.makeText(this, "Aucun widget disponible.", Toast.LENGTH_LONG).show();
            return;
        }
        final ArrayList<AppWidgetProviderInfo> listeFiltree = new ArrayList<AppWidgetProviderInfo>(fournisseurs);
        final LinearLayout conteneur = new LinearLayout(this);
        conteneur.setOrientation(LinearLayout.VERTICAL);
        final android.widget.EditText champFiltre = new android.widget.EditText(this);
        champFiltre.setHint("Rechercher...");
        champFiltre.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        champFiltre.setSingleLine(true);
        champFiltre.setPadding(dp(12), dp(10), dp(12), dp(10));
        conteneur.addView(champFiltre);
        final android.widget.ListView liste = new android.widget.ListView(this);
        final android.widget.ArrayAdapter<String> adaptateur = new android.widget.ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, new ArrayList<String>());
        liste.setAdapter(adaptateur);
        conteneur.addView(liste, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(400)));
        // Remplit la liste affichée à partir du texte de recherche
        final Runnable[] rafraichir = new Runnable[1];
        rafraichir[0] = new Runnable() {
            @Override
            public void run() {
                String filtre = champFiltre.getText().toString().toLowerCase();
                listeFiltree.clear();
                adaptateur.clear();
                for (int i = 0; i < fournisseurs.size(); i++) {
                    AppWidgetProviderInfo info = fournisseurs.get(i);
                    CharSequence label = info.label;
                    if (label == null || label.length() == 0) {label = info.provider.getClassName();}
                    String nom = label != null ? label.toString() : "Widget";
                    String paquet = info.provider.getPackageName();
                    String texte = nom + "  (" + paquet + ")";
                    if (filtre.length() == 0 ||
                        nom.toLowerCase().contains(filtre) ||
                        paquet.toLowerCase().contains(filtre)) {
                        listeFiltree.add(info);
                        adaptateur.add(texte);
                    }
                }
                adaptateur.notifyDataSetChanged();
            }
        };
        rafraichir[0].run();
        champFiltre.addTextChangedListener(
            new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    rafraichir[0].run();
                }
                @Override
                public void afterTextChanged(android.text.Editable s) {}
            }
        );
        liste.setOnItemClickListener(
            new android.widget.AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long idListe) {
                    try {
                        dialogueActif.dismiss();
                        choisirFournisseur(listeFiltree.get(position));
                    } catch (Throwable e) {afficherDiagnostic("Sélection du widget", e);}
                }
            }
        );
        dialogueActif = new AlertDialog.Builder(this)
            .setTitle("Choisir un widget")
            .setView(conteneur)
            .setNegativeButton("Annuler", null)
            .show();
    }
    private void choisirFournisseur(AppWidgetProviderInfo info) {
        widgetEnAttente = appWidgetHost.allocateAppWidgetId();
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putInt("page_" + widgetEnAttente, pageCourante)
            .apply();
        boolean associe = false;
        if (Build.VERSION.SDK_INT >= 21) {
            associe = appWidgetManager.bindAppWidgetIdIfAllowed(widgetEnAttente, info.provider);
        }
        if (associe) {
            afficherWidgetEnAttente();
        } else {
            // Demande d'autorisation Android (sans passer par le PICK de MIUI)
            Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND);
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetEnAttente);
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider);
            try {
                startActivityForResult(intent, REQUEST_BIND_WIDGET);
            } catch (Exception e) {
                supprimerWidgetEnAttente();
                Toast.makeText(this, "Impossible d'associer le widget.", Toast.LENGTH_LONG).show();
            }
        }
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_BIND_WIDGET) {
            if (resultCode == RESULT_OK) {afficherWidgetEnAttente();}
            else {
                supprimerWidgetEnAttente();
                if (importEnCours) {importerWidgetSuivant();}
            }
            return;
        }
        if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            if (resultCode == RESULT_OK) {
                ajouterWidgetDansInterface(widgetEnAttente);
                enregistrerWidgets();
            }
            else {supprimerWidgetEnAttente();}
            widgetEnAttente = AppWidgetManager.INVALID_APPWIDGET_ID;
            if (importEnCours) {importerWidgetSuivant();}
            return;
        }
    }
    private void afficherWidgetEnAttente() {
        AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(widgetEnAttente);
        if (info == null) {
            supprimerWidgetEnAttente();
            return;
        }
        if (info.configure != null) {
            Intent configuration = new Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE);
            configuration.setComponent(info.configure);
            configuration.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetEnAttente);
            try {
                startActivityForResult(configuration, REQUEST_CONFIGURE_WIDGET);
                return;
            } catch (Exception e) {
                // Continuer sans configuration.
            }
        }
        ajouterWidgetDansInterface(widgetEnAttente);
        enregistrerWidgets();
        widgetEnAttente = AppWidgetManager.INVALID_APPWIDGET_ID;
        if (importEnCours) {importerWidgetSuivant();}
    }
    // --- CREATION DES WIDGETS --- //
    private void ajouterWidgetDansInterface(final int id) {
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || vuesAjoutees.contains(id)) {return;}
        AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(id);
        if (info == null) {return;}
        final AppWidgetHostView widgetView = appWidgetHost.createView(this, id, info);
        widgetView.setAppWidget(id, info);
        // Supprimer les espaces intérieurs du conteneur Android
        widgetView.setPadding(0, 0, 0, 0);
        widgetView.setBackgroundColor(Color.TRANSPARENT);
        // Dimensions sauvegardées
        int largeurDefaut = Math.max(dp(180), dp(info.minWidth));
        largeurDefaut = Math.min(largeurDefaut, Math.max(dp(120), largeurEcran - dp(32)));
        int hauteurDefaut = Math.max(dp(120), dp(info.minHeight));
        int largeur = getDimension(id, "largeur", largeurDefaut);
        int hauteur = getDimension(id, "hauteur", hauteurDefaut);
        int x = getDimension(id, "x", 0);
        int y = getDimension(id, "y", 0);
        // Carte principale
        final FrameLayout carte = new FrameLayout(this);
        LinearLayout contenu = new LinearLayout(this);
        contenu.setOrientation(LinearLayout.VERTICAL);
        // En-tête d'édition
        final LinearLayout entete = new LinearLayout(this);
        entete.setOrientation(LinearLayout.HORIZONTAL);
        entete.setGravity(Gravity.CENTER_VERTICAL);
        entete.setBackgroundColor(0xFF555555);
        TextView nom = new TextView(this);
        CharSequence label = info.label;
        if (label == null || label.length() == 0) {label = "Widget Android";}
        nom.setText(label);
        nom.setTextColor(Color.WHITE);
        nom.setTextSize(13);
        nom.setPadding(dp(6), 0, dp(4), 0);
        entete.addView(nom, new LinearLayout.LayoutParams(0, dp(42), 1));
        // Curseur d'opacité
        final SeekBar curseurOpacite = new SeekBar(this);
        curseurOpacite.setMax(100);
        final TextView texteOpacite = new TextView(this);
        texteOpacite.setTextColor(Color.WHITE);
        texteOpacite.setGravity(Gravity.CENTER);
        // Restaurer l'opacité sauvegardée
        int opacite = getDimension(id, "opacite", 100);
        curseurOpacite.setProgress(opacite);
        texteOpacite.setText(opacite + "%");
        // Appliquer directement la transparence au widget
        widgetView.setAlpha(opacite / 100.0f);
        // Ajouter les éléments à l'en-tête
        entete.addView(curseurOpacite, new LinearLayout.LayoutParams(dp(85), dp(42)));
        entete.addView(texteOpacite, new LinearLayout.LayoutParams(dp(38), dp(42)));
        // Modifier l'opacité pendant le déplacement du curseur
        curseurOpacite.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(
                    SeekBar seekBar, int progress, boolean fromUser) {
                    widgetView.setAlpha(progress / 100.0f);
                    texteOpacite.setText(progress + "%");
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putInt("opacite_" + id, seekBar.getProgress()).apply();}
            }
        );
        Button retirer = new Button(this);
        retirer.setText("X");
        retirer.setTextSize(11);
        retirer.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {retirerWidget(id);}
            }
        );
        entete.addView(retirer, new LinearLayout.LayoutParams(dp(48), dp(42)));
        // Zone du widget
        final FrameLayout zoneWidget = new FrameLayout(this);
        zoneWidget.setPadding(0, 0, 0, 0);
        zoneWidget.setClipToPadding(false);
        zoneWidget.addView(widgetView, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        contenu.addView(entete);
        contenu.addView(zoneWidget, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, hauteur));
        carte.addView(contenu, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        // Poignée de redimensionnement
        final TextView poignee = new TextView(this);
        poignee.setText("◢");
        poignee.setTextSize(23);
        poignee.setTextColor(Color.WHITE);
        poignee.setGravity(Gravity.CENTER);
        poignee.setBackgroundColor(0xAA333333);
        carte.addView(poignee, new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.BOTTOM | Gravity.RIGHT));
        // Apparence et mode édition
        appliquerApparenceCarte(carte, entete, poignee);
        // Position initiale
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(largeur, hauteur + (modeEdition ? dp(42) : 0), Gravity.TOP | Gravity.LEFT);
        params.leftMargin = x;
        params.topMargin = y;
        listeWidgets.addView(carte, params);
        // Déplacement
        installerDeplacement(carte, entete, id);
        // Redimensionnement
        installerRedimensionnement(carte, zoneWidget, poignee, id);
        if (!widgetIds.contains(id)) {widgetIds.add(id);}
        vuesAjoutees.add(id);
        messageVide.setVisibility(View.GONE);
    }
    // --- APPARENCE --- //
    private void appliquerApparenceCarte(FrameLayout carte, LinearLayout entete, TextView poignee) {
        if (modeEdition) {
            entete.setVisibility(View.VISIBLE);
            poignee.setVisibility(View.VISIBLE);
            GradientDrawable fond = new GradientDrawable();
            fond.setColor(0x00000000);
            fond.setStroke(dp(2), 0xFF00AA66);
            carte.setBackgroundDrawable(fond);
        } else {
            entete.setVisibility(View.GONE);
            poignee.setVisibility(View.GONE);
            carte.setBackgroundColor(Color.TRANSPARENT);
        }
    }
    // --- DEPLACEMENT --- //
    private void installerDeplacement(final FrameLayout carte, final LinearLayout entete, final int id) {
        entete.setOnTouchListener(
            new View.OnTouchListener() {
                private float departX;
                private float departY;
                private int positionX;
                private int positionY;
                @Override
                public boolean onTouch(View view, MotionEvent event) {
                    if (!modeEdition) {return false;}
                    FrameLayout.LayoutParams params = (FrameLayout.LayoutParams)
                        carte.getLayoutParams();
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            departX = event.getRawX();
                            departY = event.getRawY();
                            positionX = params.leftMargin;
                            positionY = params.topMargin;
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            int nouveauX = positionX + (int)(event.getRawX() - departX);
                            int nouveauY = positionY + (int)(event.getRawY() - departY);
                            int maxX = Math.max(0, listeWidgets.getWidth() - carte.getWidth());
                            nouveauX = Math.max(0, Math.min(nouveauX, maxX));
                            int maxY = Math.max(0, listeWidgets.getHeight() - carte.getHeight());
                            nouveauY = Math.max(0, Math.min(nouveauY, maxY));
                            params.leftMargin = nouveauX;
                            params.topMargin = nouveauY;
                            carte.setLayoutParams(params);
                            return true;
                        case MotionEvent.ACTION_UP:
                            enregistrerPosition(id, params);
                            return true;
                    }
                    return true;
                }
            }
        );
    }
    // --- REDIMENSIONNEMENT --- //
    private void installerRedimensionnement(final FrameLayout carte, final FrameLayout zoneWidget, final TextView poignee, final int id) {
        poignee.setOnTouchListener(new View.OnTouchListener() {
                private float departX;
                private float departY;
                private int largeurInitiale;
                private int hauteurInitiale;
                @Override
                public boolean onTouch(
                    View view,
                    MotionEvent event) {
                    if (!modeEdition) {return false;}
                    FrameLayout.LayoutParams params = (FrameLayout.LayoutParams)
                        carte.getLayoutParams();
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            departX = event.getRawX();
                            departY = event.getRawY();
                            largeurInitiale = carte.getWidth();
                            hauteurInitiale = zoneWidget.getHeight();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            int deltaX = (int)(event.getRawX() - departX);
                            int deltaY = (int)(event.getRawY() - departY);
                            int nouvelleLargeur = Math.max(dp(120), largeurInitiale + deltaX);
                            int maxLargeur = Math.max(dp(120), listeWidgets.getWidth() - params.leftMargin);
                            nouvelleLargeur = Math.min(nouvelleLargeur, maxLargeur);
                            int nouvelleHauteur = Math.max(dp(80), hauteurInitiale + deltaY);
                            params.width = nouvelleLargeur;
                            params.height = nouvelleHauteur + (modeEdition ? dp(42) : 0);
                            carte.setLayoutParams(params);
                            LinearLayout.LayoutParams zoneParams = (LinearLayout.LayoutParams)
                                zoneWidget.getLayoutParams();
                            zoneParams.height = nouvelleHauteur;
                            zoneWidget.setLayoutParams(zoneParams);
                            return true;
                        case MotionEvent.ACTION_UP:
                            enregistrerDimensions(id, params.width, zoneWidget.getHeight());
                            return true;
                    }
                    return true;
                }
            }
        );
    }
    // --- SAUVEGARDE POSITION ET DIMENSIONS --- //
    private void enregistrerPosition(
        int id,
        FrameLayout.LayoutParams params) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putInt("x_" + id, params.leftMargin)
            .putInt("y_" + id, params.topMargin)
            .apply();
    }
    private void enregistrerDimensions(int id, int largeur, int hauteur) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putInt("largeur_" + id, largeur).putInt("hauteur_" + id, hauteur).apply();
    }
    private int getDimension(int id, String nom, int valeurDefaut) {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getInt(nom + "_" + id, valeurDefaut);
    }
    // --- SUPPRESSION --- //
    private void retirerWidget(int id) {
        appWidgetHost.deleteAppWidgetId(id);
        widgetIds.remove(Integer.valueOf(id));
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .remove("x_" + id)
            .remove("y_" + id)
            .remove("largeur_" + id)
            .remove("hauteur_" + id)
            .remove("opacite_" + id)
            .remove("page_" + id)
            .apply();
        enregistrerWidgets();
        reconstruireListeWidgets();
    }
    private void supprimerWidgetEnAttente() {
        if (widgetEnAttente != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(widgetEnAttente);
            widgetEnAttente = AppWidgetManager.INVALID_APPWIDGET_ID;
        }
    }
    // --- RESTAURATION --- //
    private void restaurerWidgets() {
        Set<String> idsEnregistres = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getStringSet(PREF_WIDGET_IDS, null);
        widgetIds.clear();
        if (idsEnregistres != null) {
            for (String valeur : idsEnregistres) {
                try {
                    int id = Integer.parseInt(valeur);
                    if (appWidgetManager.getAppWidgetInfo(id) != null) {widgetIds.add(id);}
                    else {appWidgetHost.deleteAppWidgetId(id);}
                } catch (NumberFormatException e) {
                    // Ignore.
                }
            }
        }
        reconstruireListeWidgets();
        enregistrerWidgets();
    }
    private void reconstruireListeWidgets() {
        listeWidgets.removeAllViews();
        vuesAjoutees.clear();
        listeWidgets.addView(messageVide, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(300), Gravity.TOP));
        ArrayList<Integer> copie = new ArrayList<Integer>(widgetIds);
        for (int i = 0; i < copie.size(); i++) {
            int id = copie.get(i);
            // Afficher uniquement les widgets de la page actuelle
            if (getPageWidget(id) == pageCourante) {ajouterWidgetDansInterface(id);}
        }
        if (vuesAjoutees.size() == 0) {messageVide.setVisibility(View.VISIBLE);}
        else {messageVide.setVisibility(View.GONE);}
    }
    private void enregistrerWidgets() {
        Set<String> ids = new HashSet<String>();
        for (int i = 0; i < widgetIds.size(); i++) {ids.add(String.valueOf(widgetIds.get(i)));}
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putStringSet(PREF_WIDGET_IDS, ids).apply();
    }
    // --- CYCLE DE VIE --- //
    @Override
    protected void onStart() {
        super.onStart();
        try {
            appWidgetHost.startListening();
        } catch (Exception e) {
            // Ignore.
        }
    }
    @Override
    protected void onStop() {
        try {
            appWidgetHost.stopListening();
        } catch (Exception e) {
            // Ignore.
        }
        super.onStop();
    }
    @Override
    protected void onDestroy() {
        enregistrerWidgets();
        super.onDestroy();
    }
    // --- DIAGNOSTIC DES ERREURS ---
    private void afficherDiagnostic(String etape, Throwable erreur) {
        try {
            java.io.StringWriter sw = new java.io.StringWriter();
            java.io.PrintWriter pw = new java.io.PrintWriter(sw);
            erreur.printStackTrace(pw);
            pw.flush();
            String rapport = "Étape : " + etape
                + "\n\nType : " + erreur.getClass().getName()
                + "\nMessage : " + erreur.getMessage()
                + "\n\nDétail complet :\n" + sw.toString();
            android.widget.TextView texte = new android.widget.TextView(this);
            texte.setText(rapport);
            texte.setTextIsSelectable(true);
            texte.setTextSize(12);
            texte.setPadding(dp(12), dp(12), dp(12), dp(12));
            android.widget.ScrollView defilement = new android.widget.ScrollView(this);
            defilement.addView(texte);
            new AlertDialog.Builder(this)
                .setTitle("Erreur détectée")
                .setView(defilement)
                .setPositiveButton("Fermer", null)
                .show();
        } catch (Throwable erreurAffichage) {
            Toast.makeText(this, "Erreur : " + erreur.getClass().getSimpleName() + " - " + erreur.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    // --- OUTILS --- //
    private int dp(float valeur) {return (int)(valeur * getResources().getDisplayMetrics().density + 0.5f);}
}

package com.gabriel.clavierbluetooth;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
/* Construit toute l'interface : titre, statut, sélecteur de mode et de
 * disposition, sections Bluetooth/WiFi (via les contrôleurs), pavé
 * tactile, boutons de souris et zone des touches. Seule la zone des
 * touches (zoneTouches) est vidée et reconstruite quand on change de
 * disposition : pas de recreate(), donc pas de flash ni de retour en
 * haut de la page. */
public class KeyboardUi {
    private static final String PREF_DISPOSITION = "disposition_clavier";
    private static final String PREF_MODE_WIFI = "mode_wifi";
    private final MainActivity activity;
    private final InputRouter router;
    private final BluetoothController bluetooth;
    private final WifiController wifi;
    private final GamingActions actions;
    private final KeyboardLayouts layouts;
    private LinearLayout clavier;
    /* Conteneur dédié aux rangées de touches : c'est LUI SEUL qui est
     * vidé et reconstruit quand on change de disposition. */
    private LinearLayout zoneTouches;
    private LinearLayout sectionBluetooth;
    private LinearLayout sectionWifi;
    private TextView statut;
    private Spinner selecteurMode;
    private Spinner selecteurDisposition;
    private String dispositionClavier = "AZERTY";
    private boolean defilementBloque = false;
    public KeyboardUi(MainActivity activity, InputRouter router,
                      BluetoothController bluetooth, WifiController wifi,
                      GamingActions actions) {
        this.activity = activity;
        this.router = router;
        this.bluetooth = bluetooth;
        this.wifi = wifi;
        this.actions = actions;
        this.layouts = new KeyboardLayouts(this);
        wifi.setUi(this);
        dispositionClavier = activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE)
            .getString(PREF_DISPOSITION, "AZERTY");
    }
    public Context getContext() {return activity;}
    public InputRouter getRouter() {return router;}
    public LinearLayout getZoneTouches() {return zoneTouches;}
    public String getDisposition() {return dispositionClavier;}
    public boolean isModeModificationActions() {return actions.isModeModification();}
    public int dp(int valeur) {return UiHelper.dp(activity, valeur);}
    public void afficher(String texte) {
        if (statut != null) {statut.setText(texte);}
    }
    public void basculerModeModification() {
        actions.basculerModification();
        router.relacherTout();
        reconstruireTouches();
    }
    /* Sélection programmatique du mode Wi-Fi (utilisé par le contrôleur Wi-Fi). */
    public void selectionnerModeWifi() {
        if (selecteurMode != null) {selecteurMode.setSelection(1);}
    }
    public void creerInterface() {
        final FrameLayout root = new FrameLayout(activity);
        root.setPadding(8, 8, 8, 8);
        ScrollView scroll = new ScrollView(activity) {
            @Override
            public boolean onInterceptTouchEvent(MotionEvent ev) {
                if (defilementBloque) {return false;}
                return super.onInterceptTouchEvent(ev);
            }
            @Override
            public boolean onTouchEvent(MotionEvent ev) {
                if (defilementBloque) {return false;}
                return super.onTouchEvent(ev);
            }
        };
        clavier = new LinearLayout(activity);
        clavier.setOrientation(LinearLayout.VERTICAL);
        clavier.setMotionEventSplittingEnabled(true);
        TextView titre = new TextView(activity);
        titre.setText("Clavier Bluetooth");
        titre.setTextSize(22);
        titre.setTextColor(Color.WHITE);
        titre.setPadding(4, 8, 4, 8);
        clavier.addView(titre);
        statut = new TextView(activity);
        statut.setTextColor(Color.rgb(100, 220, 120));
        statut.setTextSize(12);
        statut.setMinHeight(200);
        statut.setText("Initialisation...");
        clavier.addView(statut);
        /* Mode de connexion : Bluetooth HID (Android 9+) ou WiFi via le
         * serveur Python server_wifi.py sur le PC. Le sélecteur est tout
         * en haut ; seule la section du mode choisi est affichée. */
        UiHelper.ajouterTitreDans(activity, clavier, "MODE DE CONNEXION");
        selecteurMode = new Spinner(activity);
        String[] modes = {"Bluetooth HID", "Wi-Fi (serveur Python)"};
        ArrayAdapter<String> adapterMode = new ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item, modes);
        adapterMode.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selecteurMode.setAdapter(adapterMode);
        selecteurMode.setSelection(router.isModeWifi() ? 1 : 0);
        clavier.addView(selecteurMode);
        selecteurMode.setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    boolean nouveauMode = (position == 1);
                    if (nouveauMode != router.isModeWifi()) {
                        router.setModeWifi(nouveauMode);
                        router.relacherTout();
                        /* Quitter le WiFi proprement si connecté. */
                        if (!nouveauMode) {wifi.deconnecterSiConnecte();}
                        activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).edit()
                            .putBoolean(PREF_MODE_WIFI, nouveauMode)
                            .apply();
                        if (nouveauMode) {afficher("Mode Wi-Fi : lance server_wifi.py sur le PC " + "puis Connecter.");}
                        else {afficher("Mode Bluetooth HID sélectionné.");}
                    }
                    majSectionsVisibilite();
                }
                public void onNothingSelected(AdapterView<?> parent) {}
            }
        );
        /* --- Sections BLUETOOTH et WIFI (déléguées aux contrôleurs) --- */
        sectionBluetooth = new LinearLayout(activity);
        sectionBluetooth.setOrientation(LinearLayout.VERTICAL);
        clavier.addView(sectionBluetooth);
        bluetooth.creerSection(sectionBluetooth);
        sectionWifi = new LinearLayout(activity);
        sectionWifi.setOrientation(LinearLayout.VERTICAL);
        clavier.addView(sectionWifi);
        wifi.creerSection(sectionWifi);
        majSectionsVisibilite();
        /* --- Sélecteur de disposition --- */
        selecteurDisposition = new Spinner(activity);
        String[] dispositions = {"AZERTY", "QWERTY", "GAMING"};
        ArrayAdapter<String> adapterDisposition = new ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item, dispositions);
        adapterDisposition.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selecteurDisposition.setAdapter(adapterDisposition);
        if ("QWERTY".equals(dispositionClavier)) {selecteurDisposition.setSelection(1);}
        else if ("GAMING".equals(dispositionClavier)) {selecteurDisposition.setSelection(2);}
        else {selecteurDisposition.setSelection(0);}
        clavier.addView(selecteurDisposition);
        selecteurDisposition.setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    String nouvelleDisposition = position == 1 ? "QWERTY"
                        : position == 2 ? "GAMING"
                        : "AZERTY";
                    if (!nouvelleDisposition.equals(dispositionClavier)) {
                        dispositionClavier = nouvelleDisposition;
                        activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).edit()
                            .putString(PREF_DISPOSITION, dispositionClavier)
                            .apply();
                        /* Relâche toutes les touches : les boutons de l'ancienne disposition vont être détruits, leurs listeners ne doivent plus rien envoyer. */
                        router.relacherTout();
                        /* Reconstruit UNIQUEMENT la zone des touches : pas de recreate(), l'interface ne clignote pas et le ScrollView garde sa position de défilement. */
                        reconstruireTouches();
                    }
                }
                public void onNothingSelected(AdapterView<?> parent) {}
            }
        );
        /* --- Pavé tactile + boutons de souris --- */
        UiHelper.ajouterTitreDans(activity, clavier, "PAVÉ TACTILE");
        PavetactileView pavetactile = new PavetactileView(activity, router);
        LinearLayout.LayoutParams pavParams = new LinearLayout.LayoutParams(-1, dp(175));
        pavParams.setMargins(dp(2), dp(3), dp(2), dp(3));
        clavier.addView(pavetactile, pavParams);
        LinearLayout boutonsSouris = new LinearLayout(activity);
        boutonsSouris.setOrientation(LinearLayout.HORIZONTAL);
        ajouterBoutonSourisMaintenu(boutonsSouris, "Clic molette", 4);
        ajouterBoutonSourisMaintenu(boutonsSouris, "Clic gauche", 1);
        ajouterBoutonSourisMaintenu(boutonsSouris, "Clic droit", 2);
        clavier.addView(boutonsSouris);
        /* Zone des touches de clavier : tout ce qui suit le sélecteur de
         * disposition est construit ici, et sera reconstruit en cas de
         * changement de disposition. */
        zoneTouches = new LinearLayout(activity);
        zoneTouches.setOrientation(LinearLayout.VERTICAL);
        zoneTouches.setMotionEventSplittingEnabled(true);
        clavier.addView(zoneTouches);
        reconstruireTouches();
        scroll.addView(clavier);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        /* Case flottante pour bloquer le défilement. */
        CheckBox caseBloquerScroll = new CheckBox(activity);
        caseBloquerScroll.setText("🔒↕");
        caseBloquerScroll.setTextColor(Color.WHITE);
        caseBloquerScroll.setTextSize(12);
        caseBloquerScroll.setBackgroundColor(Color.argb(210, 35, 35, 35));
        caseBloquerScroll.setOnCheckedChangeListener(
            new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    defilementBloque = isChecked;
                }
            }
        );
        FrameLayout.LayoutParams paramsCase =
            new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.RIGHT);
        paramsCase.setMargins(0, dp(2), dp(2), 0);
        root.addView(caseBloquerScroll, paramsCase);
        activity.setContentView(root);
    }
    /* Vide et reconstruit la zone des touches pour la disposition courante.
     * Appelée au démarrage puis à chaque changement de disposition. */
    public void reconstruireTouches() {
        zoneTouches.removeAllViews();
        router.touchesActives.clear();
        if ("GAMING".equals(dispositionClavier)) {
            layouts.creerClavierGaming();
        } else {
            layouts.construireClavierComplet();
        }
    }
    /* Appelé par la disposition GAMING. */
    public void construireSectionActions() {
        actions.construireSection(zoneTouches);
    }
    /* N'affiche que la section du mode de connexion choisi : tout ce qui
     * concerne le Bluetooth en mode HID, tout ce qui concerne le WiFi en
     * mode WiFi. */
    public void majSectionsVisibilite() {
        if (sectionBluetooth != null) {sectionBluetooth.setVisibility(router.isModeWifi() ? View.GONE : View.VISIBLE);}
        if (sectionWifi != null) {sectionWifi.setVisibility(router.isModeWifi() ? View.VISIBLE : View.GONE);}
    }
    /* --- Construction des rangées et des touches --- */
    /* Toutes les rangées de touches vont dans zoneTouches (pas
     * directement dans clavier) pour que la reconstruction ne touche
     * qu'à cette zone. */
    public LinearLayout nouvelleRangee() {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setMotionEventSplittingEnabled(true);
        zoneTouches.addView(row, new LinearLayout.LayoutParams(-1, dp(60)));
        return row;
    }
    public void ajouterFinRangee(LinearLayout row) {}
    public void ajouterTitre(String texte) {UiHelper.ajouterTitreDans(activity, zoneTouches, texte);}
    public void ajouterRangee(String[] labels, int[] usages) {
        LinearLayout row = nouvelleRangee();
        for (int i = 0; i < labels.length; i++) {
            if (labels[i].length() == 0 || usages[i] == 0) {
                ajouterTouche(row, "", 0, 0, 1);
            } else {ajouterTouche(row, labels[i], usages[i], 0, 1);}
        }
    }
    public void ajouterRangeeDans(LinearLayout row, String[] labels, int[] usages) {
        for (int i = 0; i < labels.length; i++) {ajouterTouche(row, labels[i], usages[i], 0, 1);}
    }
    /* Création d'une touche tactile. */
    public void ajouterTouche(LinearLayout row, String label, final int usage, final int modifier, float poids) {
        final KeySpec spec = new KeySpec(usage, modifier);
        Button bouton = new Button(activity);
        bouton.setText(label);
        bouton.setTextColor(UiHelper.COULEUR_TEXTE);
        bouton.setTextSize(12);
        bouton.setAllCaps(false);
        bouton.setPadding(0, 0, 0, 0);
        bouton.setMinWidth(0);
        bouton.setMinimumWidth(0);
        bouton.setMinHeight(0);
        int couleur;
        if (modifier != 0) {
            couleur = UiHelper.COULEUR_MODIFICATEUR;
        } else if (usage == 0x28 ||
                   usage == 0x2A ||
                   usage == 0x2B ||
                   usage == 0x29 ||
                   usage == 0x4C) {
            couleur = UiHelper.COULEUR_SPECIALE;
        } else {couleur = UiHelper.COULEUR_TOUCHE;}
        int[][] etats = new int[][] {
            new int[] { android.R.attr.state_pressed },
            new int[] { android.R.attr.state_focused },
            new int[] {}
        };
        int[] couleurs = new int[] {
            Color.argb(220, 130, 170, 210),
            Color.argb(200, 110, 145, 185),
            couleur
        };
        ColorStateList listeCouleurs = new ColorStateList(etats, couleurs);
        GradientDrawable fond = new GradientDrawable();
        fond.setColor(listeCouleurs.getDefaultColor());
        fond.setCornerRadius(dp(20));
        /* Compatible Android ancien : pas de RippleDrawable du tout. Un
         * simple fond qui change de couleur selon l'état. */
        StateListDrawable fondEtats = new StateListDrawable();
        GradientDrawable enfonce = new GradientDrawable();
        enfonce.setColor(couleurs[0]);
        enfonce.setCornerRadius(dp(20));
        fondEtats.addState(new int[] { android.R.attr.state_pressed }, enfonce);
        fondEtats.addState(new int[] {}, fond);
        /* setBackground() n'existe qu'à partir d'API 16, setBackgroundDrawable() fonctionne partout. */
        bouton.setBackgroundDrawable(fondEtats);
        bouton.setOnTouchListener(new View.OnTouchListener() {
            private int doigtActif = -1;
            public boolean onTouch(View v, MotionEvent event) {
                int action = event.getActionMasked();
                int index = event.getActionIndex();
                if (action == MotionEvent.ACTION_DOWN) {
                    doigtActif = event.getPointerId(index);
                    if (usage != 0 || modifier != 0) {
                        router.enregistrerTouche(v, spec);
                        v.setPressed(true);
                        router.envoyerRapportClavier();
                    }
                    return true;
                }
                if (action == MotionEvent.ACTION_POINTER_DOWN) {
                    return true;
                }
                if (action == MotionEvent.ACTION_POINTER_UP) {
                    if (event.getPointerId(index) == doigtActif) {
                        doigtActif = -1;
                        router.relacherTouche(v);
                        v.setPressed(false);
                        router.envoyerRapportClavier();
                    }
                    return true;
                }
                if (action == MotionEvent.ACTION_UP ||
                    action == MotionEvent.ACTION_CANCEL) {
                    doigtActif = -1;
                    router.relacherTouche(v);
                    v.setPressed(false);
                    router.envoyerRapportClavier();
                    return true;
                }
                return true;
            }
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, poids);
        row.addView(bouton, p);
    }
    /* Boutons de souris maintenus pendant que l'on glisse sur le pavé. */
    private void ajouterBoutonSourisMaintenu(LinearLayout parent, String texte, final int masque) {
        Button bouton = new Button(activity);
        bouton.setText(texte);
        bouton.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent event) {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    if (masque == 1) {
                        router.setBoutonGauche(true);
                    } else if (masque == 2) {
                        router.setBoutonDroit(true);
                    } else {
                        router.setBoutonMolette(true);
                    }
                    router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, 0);
                    v.setPressed(true);
                    return true;
                }
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    if (masque == 1) {
                        router.setBoutonGauche(false);
                    } else if (masque == 2) {
                        router.setBoutonDroit(false);
                    } else {
                        router.setBoutonMolette(false);
                    }
                    router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, 0);
                    v.setPressed(false);
                    return true;
                }
                return true;
            }
        });
        parent.addView(bouton, new LinearLayout.LayoutParams(0, dp(60), 1));
    }
}
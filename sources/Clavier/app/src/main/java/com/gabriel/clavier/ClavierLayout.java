package com.gabriel.clavier;
import android.view.View;
import android.view.MotionEvent;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
import android.widget.Button;
import android.widget.TextView;
import android.widget.PopupWindow;
import android.widget.SeekBar;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.text.TextUtils;
import java.util.ArrayList;
import java.util.HashMap;
public class ClavierLayout extends LinearLayout {
    public interface ClavierListener {
        void onKeyDown(String touche);
        void onKeyUp(String touche);
        void onModifierDown(String touche);
        void onModifierUp(String touche);
        void onLongPress(String toucheOriginale, String caractere);
        boolean estModifierActif(String touche);
    }
    // --- LISTENER DE LA BARRE D'OUTILS --- //
    public interface OutilListener {void onOutilClick(String identifiant);}
    private OutilListener outilListener;
    private LinearLayout barreOutils;
    private HorizontalScrollView defilementOutils;
    private ClavierListener listener;
    private Context contexte;
    private int pageActuelle = 0;
    private int pagePrecedenteOutil = 0;
    private ArrayList<Button> boutonsShift = new ArrayList<Button>();
    private ArrayList<Button> boutonsCtrl = new ArrayList<Button>();
    private ArrayList<Button> boutonsFn = new ArrayList<Button>();
    private ArrayList<Button> boutonsLettres = new ArrayList<Button>();
    private ArrayList<String> textesLettres = new ArrayList<String>();
    private Handler handler = new Handler();
    private static final int SEUIL_DEMARRAGE_GLISSEMENT = 12;
    private static final int DISTANCE_PAR_CARACTERE = 8;
    private static final int PAGE_PARAMETRES = 5;
    // Liste des outils, fournie par ClavierService.
    private ArrayList<Outil> outils = new ArrayList<Outil>();
    private PopupWindow popup;
    private LinearLayout contenuPopup;
    private String[] caracteresPopup;
    private String touchePopup;
    private float dernierDoigtX;
    private float dernierDoigtY;
    private boolean popupVisible = false;
    private boolean ouverturePopupEnCours = false;
    private boolean multitouchEnCours = false;
    private int caractereSelectionne = -1;
    private SeekBar barreMargePortrait;
    private SeekBar barreMargePaysage;
    private TextView texteMargePortrait;
    private TextView texteMargePaysage;
    private SeekBar barreOpacite;
    private TextView texteOpacite;
    private HashMap<View, EtatTouche> etatsTouches = new HashMap<View, EtatTouche>();
    private long delaiRepetition = Parametres.REPETITION_DEFAUT;
    private long intervalleRepetition = Parametres.VITESSE_DEFAUT;
    private View touchePopupVue;
    private int dispositionChoisie = 0;
    private class EtatTouche {
        String action;
        String[] caracteres;
        boolean normaleEnvoyee = false;
        boolean popupOuvert = false;
        boolean glissement = false;
        float dernierX;
        float accumulationX;
        float deplacementTotal;
        Runnable attenteLongue;
        Runnable repetitionEspace;
        Runnable repetitionNormale;
    }
    private void annulerTouchesEnCours() {
        for (EtatTouche etat : etatsTouches.values()) {
            if (etat.attenteLongue != null) {handler.removeCallbacks(etat.attenteLongue);}
            if (etat.repetitionEspace != null) {handler.removeCallbacks(etat.repetitionEspace);}
            if (etat.repetitionNormale != null) {handler.removeCallbacks(etat.repetitionNormale);}
            if (listener != null && estModificateur(etat.action)) {listener.onModifierUp(etat.action);}
        }
        etatsTouches.clear();
        if (touchePopupVue != null) {
            fermerPopup();
            touchePopupVue = null;
        }
    }
    // --- CONSTRUCTEUR --- //
    public ClavierLayout(Context context, ClavierListener listener) {
        super(new ContextThemeWrapper(context, android.R.style.Theme_DeviceDefault));
        setMotionEventSplittingEnabled(true);
        this.contexte = getContext();
        this.listener = listener;
        setOrientation(LinearLayout.VERTICAL);
        setBackgroundColor(Color.rgb(0, 0, 0));
        setPadding(3, 5, 3, 5);
        afficherPage(0);
    }
    // --- CONNECTER LES OUTILS ET LES ACTIONS --- //
    public void setOutilListener(OutilListener listener) {this.outilListener = listener;}
    public void setOutils(ArrayList<Outil> liste) {
        outils = liste == null ? new ArrayList<Outil>() : liste;
    }
    private Outil outilIdentifiant(String identifiant) {
        for (int i = 0; i < outils.size(); i++) {
            if (outils.get(i).getIdentifiant().equals(identifiant)) {return outils.get(i);}
        }
        return null;
    }
    private Outil outilDePage(int numeroPage) {
        for (int i = 0; i < outils.size(); i++) {
            if (outils.get(i).getNumeroPage() == numeroPage) {return outils.get(i);}
        }
        return null;
    }
    private boolean estPageOutil(int numeroPage) {
        return numeroPage == PAGE_PARAMETRES || outilDePage(numeroPage) != null;
    }
    // --- AFFICHER UNE PAGE --- //
    public void afficherPage(int numero) {
        if (numero < 0 || numero >= ClavierConfig.NOMBRE_PAGES) {numero = 0;}
        pageActuelle = numero;
        annulerTouchesEnCours();
        handler.removeCallbacksAndMessages(null);
        fermerPopup();
        touchePopupVue = null;
        removeAllViews();
        boutonsShift.clear();
        boutonsCtrl.clear();
        boutonsFn.clear();
        boutonsLettres.clear();
        textesLettres.clear();
        ajouterBarreOutils();
        // PAGE OUTIL : paramètres ou page d'un outil déclaré.
        Outil outil = outilDePage(pageActuelle);
        if (pageActuelle == PAGE_PARAMETRES) {
            ajouterPageOutil("⚙ Paramètres");
            return;
        }
        if (outil != null) {
            ajouterPageOutil(outil.getTitre());
            outil.afficherPage(contenuOutil);
            return;
        }
        ClavierConfig.Touche[][] page = ClavierConfig.getPage(pageActuelle);
        for (int i = 0; i < page.length; i++) {ajouterLigne(page[i]);}
        actualiserModificateurs();
    }
    // --- AFFICHER UNE PAGE OUTIL --- //
    private ScrollView scrollOutil;
    private LinearLayout contenuOutil;
    private void ajouterPageOutil(String titre) {
        LinearLayout page = new LinearLayout(contexte);
        page.setOrientation(LinearLayout.VERTICAL);
        scrollOutil = new ScrollView(contexte);
        scrollOutil.setFillViewport(false);
        scrollOutil.setVerticalScrollBarEnabled(true);
        contenuOutil = new LinearLayout(contexte);
        contenuOutil.setOrientation(LinearLayout.VERTICAL);
        contenuOutil.setPadding(dp(8), dp(4), dp(8), dp(4));
        scrollOutil.addView(contenuOutil, new ScrollView.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        // Le contenu utilise toute la place disponible.
        page.addView(scrollOutil, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        // La page outil occupe toute la zone sous la barre d'outils.
        addView(page, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
    }
    private SeekBar barreRepetition;
    private SeekBar barreVitesse;
    private SeekBar barrePortrait;
    private SeekBar barrePaysage;
    private TextView texteRepetition;
    private TextView texteVitesse;
    private TextView textePortrait;
    private TextView textePaysage;
    public void afficherParametres(int repetition, int vitesse, int portrait, int paysage, int margePortrait, int margePaysage, int opacite, int disposition) {
        dispositionChoisie = disposition;
        if (pageActuelle != PAGE_PARAMETRES || contenuOutil == null) {return;}
        contenuOutil.removeAllViews();
        Button enregistrer = new Button(contexte);
        enregistrer.setText("Enregistrer");
        enregistrer.setTextSize(13);
        enregistrer.setAllCaps(false);
        contenuOutil.addView(enregistrer, new LinearLayout.LayoutParams(-1, dp(42)));
        enregistrer.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int r = barreRepetition.getProgress() + 150;
                    int s = barreVitesse.getProgress() + 20;
                    int p = barrePortrait.getProgress() + 180;
                    int y = barrePaysage.getProgress() + 180;
                    int mp = barreMargePortrait.getProgress();
                    int my = barreMargePaysage.getProgress();
                    int o = barreOpacite.getProgress();
                    if (outilListener != null) {
                        outilListener.onOutilClick("PARAMETRES_ENREGISTRER:" + r + ":" + s + ":" + p + ":" + y
                                                   + ":" + mp + ":" + my + ":" + o + ":" + dispositionChoisie);
                    }
                }
            }
        );
        // --- DISPOSITION DES LETTRES (SPINNER) --- //
        TextView titreDisposition = new TextView(contexte);
        titreDisposition.setText("Disposition des lettres");
        titreDisposition.setTextColor(Color.rgb(80, 170, 255));
        titreDisposition.setTextSize(14);
        titreDisposition.setTypeface(null, Typeface.BOLD);
        contenuOutil.addView(titreDisposition);
        final android.widget.Spinner spinnerDisposition = new android.widget.Spinner(contexte);
        android.widget.ArrayAdapter<String> adaptateur = new android.widget.ArrayAdapter<String>(contexte, android.R.layout.simple_spinner_item, ClavierConfig.getNomsDispositions());
        adaptateur.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDisposition.setAdapter(adaptateur);
        spinnerDisposition.setSelection(Math.max(0, Math.min(ClavierConfig.DISPOSITIONS.length - 1, disposition)));
        contenuOutil.addView(spinnerDisposition);
        spinnerDisposition.setOnItemSelectedListener(
            new android.widget.AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {dispositionChoisie = position;}
                @Override
                public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            }
        );
        // TEXTES
        texteRepetition = creerTexteParametre();
        texteVitesse = creerTexteParametre();
        textePortrait = creerTexteParametre();
        textePaysage = creerTexteParametre();
        texteMargePortrait = creerTexteParametre();
        texteMargePaysage = creerTexteParametre();
        texteOpacite = creerTexteParametre();
        // BARRES
        barreRepetition = creerBarreParametre(850);
        barreVitesse = creerBarreParametre(280);
        barrePortrait = creerBarreParametre(820);
        barrePaysage = creerBarreParametre(820);
        barreMargePortrait = creerBarreParametre(200);
        barreMargePaysage = creerBarreParametre(200);
        barreOpacite = creerBarreParametre(100);
        // VALEURS INITIALES
        barreRepetition.setProgress(Math.max(0, Math.min(850, repetition - 150)));
        barreVitesse.setProgress(Math.max(0, Math.min(280, vitesse - 20)));
        barrePortrait.setProgress(Math.max(0, Math.min(820, portrait - 180)));
        barrePaysage.setProgress(Math.max(0, Math.min(820, paysage - 180)));
        barreMargePortrait.setProgress(Math.max(0, Math.min(200, margePortrait)));
        barreMargePaysage.setProgress(Math.max(0, Math.min(200, margePaysage)));
        barreOpacite.setProgress(Math.max(0, Math.min(100, opacite)));
        actualiserTextesParametres();
        // ECOUTEURS
        barreRepetition.setOnSeekBarChangeListener(creerEcouteurParametre(texteRepetition, 150, " ms"));
        barreVitesse.setOnSeekBarChangeListener(creerEcouteurParametre(texteVitesse, 20, " ms"));
        barrePortrait.setOnSeekBarChangeListener(creerEcouteurParametre(textePortrait, 180, " dp"));
        barrePaysage.setOnSeekBarChangeListener(creerEcouteurParametre(textePaysage, 180, " dp"));
        barreMargePortrait.setOnSeekBarChangeListener(creerEcouteurParametre(texteMargePortrait, 0, " dp"));
        barreMargePaysage.setOnSeekBarChangeListener(creerEcouteurParametre(texteMargePaysage, 0, " dp"));
        barreOpacite.setOnSeekBarChangeListener(creerEcouteurParametre(texteOpacite, 0, " %"));
        // SECTIONS
        ajouterSectionParametre("Délai de répétition", texteRepetition, barreRepetition);
        ajouterSectionParametre("Vitesse de répétition", texteVitesse, barreVitesse);
        ajouterSectionParametre("Hauteur portrait", textePortrait, barrePortrait);
        ajouterSectionParametre("Hauteur paysage", textePaysage, barrePaysage);
        ajouterSectionParametre("Marge gauche / droite portrait", texteMargePortrait, barreMargePortrait);
        ajouterSectionParametre("Marge gauche / droite paysage", texteMargePaysage, barreMargePaysage);
        ajouterSectionParametre("Opacité du fond du clavier", texteOpacite, barreOpacite);
    }
    private TextView creerTexteParametre() {
        TextView texte = new TextView(contexte);
        texte.setTextColor(Color.WHITE);
        texte.setTextSize(13);
        texte.setPadding(0, dp(3), 0, dp(3));
        return texte;
    }
    private SeekBar creerBarreParametre(int maximum) {
        SeekBar barre = new SeekBar(contexte);
        barre.setMax(maximum);
        return barre;
    }
    private SeekBar.OnSeekBarChangeListener creerEcouteurParametre(final TextView texte, final int minimum, final String unite) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {texte.setText((progress + minimum) + unite);}
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        };
    }
    private void ajouterSectionParametre(String titre, TextView texte, SeekBar barre) {
        TextView titreVue = new TextView(contexte);
        titreVue.setText(titre);
        titreVue.setTextColor(Color.rgb(80, 170, 255));
        titreVue.setTextSize(14);
        titreVue.setTypeface(null, Typeface.BOLD);
        contenuOutil.addView(titreVue);
        contenuOutil.addView(texte);
        contenuOutil.addView(barre);
    }
    private void actualiserTextesParametres() {
        texteRepetition.setText((barreRepetition.getProgress() + 150) + " ms");
        texteVitesse.setText((barreVitesse.getProgress() + 20) + " ms");
        textePortrait.setText((barrePortrait.getProgress() + 180) + " dp");
        textePaysage.setText((barrePaysage.getProgress() + 180) + " dp");
        texteMargePortrait.setText(barreMargePortrait.getProgress() + " dp");
        texteMargePaysage.setText(barreMargePaysage.getProgress() + " dp");
        texteOpacite.setText(barreOpacite.getProgress() + " %");
    }
    public void appliquerMargeHorizontale(int marge) {
        int valeur = Math.max(0, Math.min(200, marge));
        setPadding(dp(valeur), dp(5), dp(valeur), dp(5));
    }
    public void appliquerOpaciteFond(int opacite) {
        int valeur = Math.max(0, Math.min(100, opacite));
        int alpha = (int) (255 * valeur / 100.0f);
        setBackgroundColor(Color.argb(alpha, 0, 0, 0));
    }
    // --- CREER LA BARRE D'OUTILS --- //
    private void ajouterBarreOutils() {
        defilementOutils = new HorizontalScrollView(contexte);
        defilementOutils.setHorizontalScrollBarEnabled(false);
        defilementOutils.setFillViewport(false);
        barreOutils = new LinearLayout(contexte);
        barreOutils.setOrientation(LinearLayout.HORIZONTAL);
        barreOutils.setGravity(Gravity.CENTER_VERTICAL);
        barreOutils.setPadding(dp(3), dp(2), dp(3), dp(5));
        ajouterBoutonOutil("⌨", "CLAVIER");
        for (int i = 0; i < outils.size(); i++) {
            Outil outil = outils.get(i);
            ajouterBoutonOutil(outil.getTitre(), outil.getIdentifiant());
        }
        ajouterBoutonOutil("⌨⋯", "CHOISIR_CLAVIER");
        ajouterBoutonOutil("🎙", "DICTEE_VOCALE");
        ajouterBoutonOutil("⚙", "PARAMETRES");
        defilementOutils.addView(barreOutils, new HorizontalScrollView.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        addView(defilementOutils, new LinearLayout.LayoutParams(-1, dp(43)));
    }
    // --- AJOUTER UN BOUTON DANS LA BARRE --- //
    private void ajouterBoutonOutil(final String texte, final String identifiant) {
        final Button bouton = new Button(contexte);
        bouton.setText(texte);
        bouton.setTextSize(12);
        bouton.setTextColor(Color.WHITE);
        bouton.setAllCaps(false);
        // Couleur du bouton selon la page active
        boolean actif;
        if (identifiant.equals("CLAVIER")) {
            actif = !estPageOutil(pageActuelle);
        } else if (identifiant.equals("PARAMETRES")) {
            actif = pageActuelle == PAGE_PARAMETRES;
        } else {
            Outil outil = outilIdentifiant(identifiant);
            actif = outil != null && pageActuelle == outil.getNumeroPage();
        }
        if (actif) {
            GradientDrawable fond = new GradientDrawable();
            fond.setColor(Color.argb(128, 220, 120, 30));
            fond.setCornerRadius(dp(10));
            bouton.setBackground(fond);
        }
        else {
            GradientDrawable fond = new GradientDrawable();
            fond.setColor(Color.argb(128, 128, 128, 128));
            fond.setCornerRadius(dp(10));
            bouton.setBackground(fond);
        }
        int largeur = 90;
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(largeur), dp(36));
        params.setMargins(dp(1), 0, dp(1), 0);
        barreOutils.addView(bouton, params);
        if (actif) {
            final Button boutonActif = bouton;
            defilementOutils.post(new Runnable() {
                    @Override
                    public void run() {
                        int gauche = boutonActif.getLeft();
                        int position = gauche - (defilementOutils.getWidth() - boutonActif.getWidth()) / 2;
                        defilementOutils.scrollTo(Math.max(0, position), 0);
                    }
                });
        }
        bouton.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (identifiant.equals("CLAVIER")) {
                        afficherPage(pagePrecedenteOutil);
                        return;
                    }
                    if (identifiant.equals("CHOISIR_CLAVIER") || identifiant.equals("DICTEE_VOCALE")) {
                        if (outilListener != null) {outilListener.onOutilClick(identifiant);}
                        return;
                    }
                    int destination;
                    if (identifiant.equals("PARAMETRES")) {destination = PAGE_PARAMETRES;}
                    else {
                        Outil outil = outilIdentifiant(identifiant);
                        if (outil == null) {return;}
                        destination = outil.getNumeroPage();
                    }
                    if (pageActuelle == destination) {
                        // Déjà affiché : signaler l'action au service
                        // (permet à un outil de rafraîchir sa page).
                        if (outilListener != null) {outilListener.onOutilClick(identifiant);}
                        return;
                    }
                    if (!estPageOutil(pageActuelle)) {pagePrecedenteOutil = pageActuelle;}
                    afficherPage(destination);
                    if (outilListener != null) {outilListener.onOutilClick(identifiant);}
                }
            });
    }
    // --- AJOUTER UNE LIGNE --- //
    private void ajouterLigne(ClavierConfig.Touche[] touches) {
        LinearLayout ligne = new LinearLayout(contexte);
        ligne.setMotionEventSplittingEnabled(true);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setGravity(Gravity.CENTER);
        for (int i = 0; i < touches.length; i++) {
            final ClavierConfig.Touche touche = touches[i];
            // ESPACE VIDE
            if (touche == null) {
                View espace = new View(contexte);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
                params.setMargins(2, 2, 2, 2);
                ligne.addView(espace, params);
                continue;
            }
            final String label = touche.label;
            final String action = touche.action;
            final String type = touche.type;
            final Button bouton = new Button(contexte);
            bouton.setText(label);
            bouton.setTextColor(Color.WHITE);
            bouton.setTextSize(16);
            bouton.setTypeface(null, Typeface.BOLD);
            bouton.setAllCaps(false);
            bouton.setPadding(0, 0, 0, 0);
            GradientDrawable fond = new GradientDrawable();
            fond.setColor(Color.argb(128, 128, 128, 128));
            fond.setCornerRadius(dp(20));
            bouton.setBackground(fond);
            // La touche prend toute la hauteur de sa rangée.
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
            params.setMargins(0, 0, 0, 0);
            ligne.addView(bouton, params);
            // MODIFICATEURS
            if (action.equals("SHIFT")) {boutonsShift.add(bouton);}
            if (action.equals("CTRL")) {boutonsCtrl.add(bouton);}
            if (action.equals("FN")) {boutonsFn.add(bouton);}
            // LETTRES
            if (type.equals(ClavierConfig.TYPE_TEXTE) &&
                action.length() == 1 &&
                Character.isLetter(action.charAt(0))) {
                boutonsLettres.add(bouton);
                textesLettres.add(label);
            }
            if (type.equals(ClavierConfig.TYPE_PAGE)) {
                bouton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            try {
                                int destination = Integer.parseInt(action);
                                afficherPage(destination);
                            } catch (Exception e) {
                                // Destination invalide
                            }
                        }
                    });
            } else {installerEvenements(bouton, label, action, type);}
        }
        // Chaque rangée partage équitablement la hauteur disponible.
        LinearLayout.LayoutParams paramsLigne = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1);
        addView(ligne, paramsLigne);
    }
    // --- COULEUR DES TOUCHES --- //
    private void changerCouleurTouche(View bouton, boolean active) {
        if (active) {
            GradientDrawable fond = new GradientDrawable();
            fond.setColor(Color.argb(128, 30, 130, 220));
            fond.setCornerRadius(dp(20));
            bouton.setBackground(fond);
        }
        else {
            GradientDrawable fond = new GradientDrawable();
            fond.setColor(Color.argb(128, 128, 128, 128));
            fond.setCornerRadius(dp(20));
            bouton.setBackground(fond);
        }
    }
    // --- ACTUALISER LES MODIFICATEURS --- //
    public void actualiserModificateurs() {
        boolean shift = listener.estModifierActif("SHIFT");
        boolean ctrl = listener.estModifierActif("CTRL");
        boolean fn = listener.estModifierActif("FN");
        for (int i = 0; i < boutonsShift.size(); i++) {changerCouleurTouche(boutonsShift.get(i), shift);}
        for (int i = 0; i < boutonsCtrl.size(); i++) {changerCouleurTouche(boutonsCtrl.get(i), ctrl);}
        for (int i = 0; i < boutonsFn.size(); i++) {changerCouleurTouche(boutonsFn.get(i), fn);}
        // MINUSCULE / MAJUSCULE
        for (int i = 0; i < boutonsLettres.size(); i++) {
            Button bouton = boutonsLettres.get(i);
            String lettre = textesLettres.get(i);
            if (shift) {bouton.setText(lettre.toUpperCase());}
            else {bouton.setText(lettre.toLowerCase());}
        }
        if (popupVisible && contenuPopup != null && caracteresPopup != null) {
            int index = 0;
            for (int l = 0; l < contenuPopup.getChildCount(); l++) {
                LinearLayout rangee = (LinearLayout) contenuPopup.getChildAt(l);
                for (int i = 0; i < rangee.getChildCount(); i++) {
                    TextView caractere = (TextView) rangee.getChildAt(i);
                    String texte = caracteresPopup[index + 1];
                    if (shift) {texte = texte.toUpperCase();}
                    else {texte = texte.toLowerCase();}
                    caractere.setText(texte);
                    index++;
                }
            }
        }
    }
    // --- EVENEMENTS DES TOUCHES --- //
    public void reglerRepetition(long delai, long vitesse) {
        delaiRepetition = delai;
        intervalleRepetition = vitesse;
    }
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_POINTER_DOWN) {
            multitouchEnCours = true;
            // Annuler les ouvertures de popup en attente
            for (EtatTouche etat : etatsTouches.values()) {
                if (etat.attenteLongue != null) {
                    handler.removeCallbacks(etat.attenteLongue);
                    etat.attenteLongue = null;
                }
                etat.popupOuvert = false;
            }
            // Fermer le popup déjà ouvert
            if (popupVisible) {fermerPopup();}
        }
        boolean resultat = super.dispatchTouchEvent(event);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {multitouchEnCours = false;}
        return resultat;
    }
    private void installerEvenements(final Button bouton, final String label, final String action, final String type) {
        bouton.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    int actionEvent = event.getActionMasked();
                    EtatTouche etat = etatsTouches.get(bouton);
                    // NOUVEL APPUI
                    if (actionEvent == MotionEvent.ACTION_DOWN) {
                        dernierDoigtX = event.getRawX();
                        dernierDoigtY = event.getRawY();
                        etat = new EtatTouche();
                        etat.action = action;
                        etat.caracteres = ClavierConfig.getTouchesLongues(action);
                        etatsTouches.put(bouton, etat);
                        changerCouleurTouche(bouton, true);
                        // MODIFICATEURS
                        if (estModificateur(action)) {
                            listener.onModifierDown(action);
                            actualiserModificateurs();
                            return true;
                        }
                        // ESPACE
                        if (action.equals("ESPACE")) {
                            etat.dernierX = event.getX();
                            etat.accumulationX = 0;
                            etat.deplacementTotal = 0;
                            final EtatTouche etatFinal = etat;
                            etat.repetitionEspace = new Runnable() {
                                @Override
                                public void run() {
                                    if (etatsTouches.get(bouton) == etatFinal && !etatFinal.glissement) {
                                        listener.onKeyDown("ESPACE");
                                        listener.onKeyUp("ESPACE");
                                        handler.postDelayed(this, intervalleRepetition);
                                    }
                                }
                            };
                            handler.postDelayed(etat.repetitionEspace, delaiRepetition);
                            return true;
                        }
                        // TOUCHES AVEC CARACTERES ALTERNATIFS
                        if (!multitouchEnCours && etat.caracteres != null && etat.caracteres.length > 1) {
                            final EtatTouche etatFinal = etat;
                            etat.attenteLongue = new Runnable() {
                                @Override
                                public void run() {
                                    // Vérifier qu'aucun autre popup n'est ouvert
                                    if (ouverturePopupEnCours || popupVisible) {return;}
                                    // Vérifier que cette touche est toujours appuyée
                                    if (etatsTouches.get(bouton) != etatFinal) {return;}
                                    ouverturePopupEnCours = true;
                                    touchePopupVue = bouton;
                                    touchePopup = action;
                                    caracteresPopup = etatFinal.caracteres;
                                    afficherPopup(bouton);
                                    etatFinal.popupOuvert = popupVisible;
                                    if (!popupVisible) {
                                        ouverturePopupEnCours = false;
                                        touchePopupVue = null;
                                    }
                                }
                            };
                            handler.postDelayed(etat.attenteLongue, delaiRepetition);
                            return true;
                        }
                        // REPETITION DES TOUCHES NORMALES
                        final EtatTouche etatFinal = etat;
                        etat.repetitionNormale = new Runnable() {
                            @Override
                            public void run() {
                                if (etatsTouches.get(bouton) == etatFinal) {
                                    listener.onKeyDown(action);
                                    listener.onKeyUp(action);
                                    etatFinal.normaleEnvoyee = true;
                                    handler.postDelayed(this, intervalleRepetition);
                                }
                            }
                        };
                        handler.postDelayed(etat.repetitionNormale, delaiRepetition);
                        return true;
                    }
                    if (etat == null) {return true;}
                    // DEUXIEME DOIGT : ANNULER LE POPUP
                    if (actionEvent == MotionEvent.ACTION_POINTER_DOWN) {
                        if (etat.attenteLongue != null) {
                            handler.removeCallbacks(etat.attenteLongue);
                            etat.attenteLongue = null;
                        }
                        if (popupVisible) {fermerPopup();}
                        etat.popupOuvert = false;
                        return true;
                    }
                    // MOUVEMENT DU DOIGT
                    if (actionEvent == MotionEvent.ACTION_MOVE) {
                        if (action.equals("ESPACE")) {
                            float xActuel = event.getX();
                            float deplacementX = xActuel - etat.dernierX;
                            etat.dernierX = xActuel;
                            etat.deplacementTotal += deplacementX;
                            if (!etat.glissement) {
                                if (Math.abs(etat.deplacementTotal) >= dp(SEUIL_DEMARRAGE_GLISSEMENT)) {
                                    etat.glissement = true;
                                    etat.accumulationX = etat.deplacementTotal;
                                    if (etat.repetitionEspace != null) {handler.removeCallbacks(etat.repetitionEspace);}
                                }
                            } else {etat.accumulationX += deplacementX;}
                            if (etat.glissement) {
                                int distance = dp(DISTANCE_PAR_CARACTERE);
                                if (distance < 1) {distance = 1;}
                                while (etat.accumulationX <= -distance) {
                                    listener.onKeyDown("CURSEUR_GAUCHE");
                                    listener.onKeyUp("CURSEUR_GAUCHE");
                                    etat.accumulationX += distance;
                                }
                                while (etat.accumulationX >= distance) {
                                    listener.onKeyDown("CURSEUR_DROITE");
                                    listener.onKeyUp("CURSEUR_DROITE");
                                    etat.accumulationX -= distance;
                                }
                            }
                            return true;
                        }
                        if (etat.popupOuvert && touchePopupVue == bouton && popupVisible) {actualiserSelection(event);}
                        return true;
                    }
                    // RELACHEMENT
                    if (actionEvent == MotionEvent.ACTION_UP) {
                        if (etat.attenteLongue != null) {handler.removeCallbacks(etat.attenteLongue);}
                        if (etat.repetitionEspace != null) {handler.removeCallbacks(etat.repetitionEspace);}
                        if (etat.repetitionNormale != null) {handler.removeCallbacks(etat.repetitionNormale);}
                        // MODIFICATEURS
                        if (estModificateur(action)) {
                            listener.onModifierUp(action);
                            actualiserModificateurs();
                        }
                        // ESPACE
                        else if (action.equals("ESPACE")) {
                            if (!etat.glissement && !etat.normaleEnvoyee) {
                                listener.onKeyDown("ESPACE");
                                listener.onKeyUp("ESPACE");
                            }
                            etat.accumulationX = 0;
                            etat.deplacementTotal = 0;
                        }
                        // MENU DES CARACTERES ALTERNATIFS
                        else if (etat.popupOuvert && touchePopupVue == bouton && popupVisible) {
                            if (caractereSelectionne >= 0 && caractereSelectionne < caracteresPopup.length - 1) {
                                String caractere = caracteresPopup[caractereSelectionne + 1];
                                listener.onLongPress(action, caractere);
                            }
                            fermerPopup();
                            touchePopupVue = null;
                        }
                        // TOUCHE NORMALE
                        else {
                            // Un clic bref : insertion au relâchement
                            if (!etat.normaleEnvoyee) {
                                listener.onKeyDown(action);
                                listener.onKeyUp(action);
                            }
                        }
                        etatsTouches.remove(bouton);
                        changerCouleurTouche(bouton, false);
                        actualiserModificateurs();
                        return true;
                    }
                    // ANNULATION
                    if (actionEvent == MotionEvent.ACTION_CANCEL) {
                        if (etat.attenteLongue != null) {handler.removeCallbacks(etat.attenteLongue);}
                        if (etat.repetitionEspace != null) {handler.removeCallbacks(etat.repetitionEspace);}
                        if (etat.repetitionNormale != null) {handler.removeCallbacks(etat.repetitionNormale);}
                        if (estModificateur(action)) {listener.onModifierUp(action);}
                        if (touchePopupVue == bouton) {
                            fermerPopup();
                            touchePopupVue = null;
                        }
                        etatsTouches.remove(bouton);
                        changerCouleurTouche(bouton, false);
                        actualiserModificateurs();
                        return true;
                    }
                    return true;
                }
            });
    }
    // --- RECONNAITRE LES MODIFICATEURS --- //
    private boolean estModificateur(String action) {return action.equals("SHIFT") || action.equals("CTRL") || action.equals("FN");}
    // --- AFFICHER LE MENU FLOTTANT --- //
    private static final int COLONNES_POPUP = 6;
    private void afficherPopup(View bouton) {
        if (caracteresPopup == null) {return;}
        int nombreCaracteres = caracteresPopup.length - 1;
        int nombreLignes = (nombreCaracteres + COLONNES_POPUP - 1) / COLONNES_POPUP;
        LinearLayout grille = new LinearLayout(contexte);
        grille.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable fond = new GradientDrawable();
        fond.setColor(Color.rgb(45, 45, 45));
        fond.setStroke(dp(1), Color.GRAY);
        grille.setBackground(fond);
        for (int ligne = 0; ligne < nombreLignes; ligne++) {
            LinearLayout rangee = new LinearLayout(contexte);
            rangee.setOrientation(LinearLayout.HORIZONTAL);
            int debut = ligne * COLONNES_POPUP;
            int fin = Math.min(debut + COLONNES_POPUP, nombreCaracteres);
            for (int i = debut; i < fin; i++) {
                TextView caractere = new TextView(contexte);
                String texte = caracteresPopup[i + 1];
                if (listener.estModifierActif("SHIFT")) {texte = texte.toUpperCase();}
                else {texte = texte.toLowerCase();}
                caractere.setText(texte);
                caractere.setTextColor(Color.WHITE);
                caractere.setTextSize(19);
                caractere.setGravity(Gravity.CENTER);
                caractere.setTypeface(null, Typeface.BOLD);
                caractere.setTag(Integer.valueOf(i));
                caractere.setBackgroundColor(Color.TRANSPARENT);
                rangee.addView(caractere, new LinearLayout.LayoutParams(dp(42), dp(48)));
            }
            grille.addView(rangee);
        }
        contenuPopup = grille;
        popup = new PopupWindow(contenuPopup, -2, -2, false);
        popup.setTouchable(false);
        popup.setFocusable(false);
        int largeurPopup = dp(42) * Math.min(nombreCaracteres, COLONNES_POPUP);
        int hauteurPopup = dp(48) * nombreLignes;
        // Centré sur le doigt.
        int x = (int) dernierDoigtX - largeurPopup / 2;
        // Juste au-dessus du doigt : bas du popup = doigt - petite marge.
        int[] racine = new int[2];
        this.getLocationOnScreen(racine);
        int offsetY = racine[1]; // coordonnée écran du haut de la fenêtre du clavier
        int y = (int) dernierDoigtY - offsetY - hauteurPopup - dp(4);
        // Rester dans l'écran        
        if (x < 0) {x = 0;}
        if (y < 0) {y = 0;}
        if (y + hauteurPopup > getHeight()) {y = getHeight() - hauteurPopup;}
        popup.showAtLocation(this, Gravity.NO_GRAVITY, x, y);
        popupVisible = true;
        caractereSelectionne = -1; // rien de sélectionné tant que le doigt n'est pas sur un caractère
        actualiserCouleursPopup();
    }
    // --- SUIVRE LE DOIGT --- //
    private void actualiserSelection(MotionEvent event) {
        if (popup == null || !popupVisible || contenuPopup == null) {return;}
        int[] position = new int[2];
        contenuPopup.getLocationOnScreen(position);
        float dx = event.getRawX() - position[0];
        float dy = event.getRawY() - position[1];
        int largeur = dp(42);
        int hauteur = dp(48);
        int colonne = (int) (dx / largeur);
        int ligne = (int) (dy / hauteur);
        int nombreCaracteres = caracteresPopup.length - 1;
        int nombreLignes = (nombreCaracteres + COLONNES_POPUP - 1) / COLONNES_POPUP;
        if (ligne < 0 || ligne >= nombreLignes || colonne < 0 || colonne >= COLONNES_POPUP) {
            caractereSelectionne = -1;
        } else {
            int index = ligne * COLONNES_POPUP + colonne;
            // Dernière ligne incomplète : hors grille
            if (index >= nombreCaracteres) {caractereSelectionne = -1;}
            else {caractereSelectionne = index;}
        }
        actualiserCouleursPopup();
    }
    // --- COULEURS DU MENU --- //
    private void actualiserCouleursPopup() {
        if (contenuPopup == null) {return;}
        for (int l = 0; l < contenuPopup.getChildCount(); l++) {
            LinearLayout rangee = (LinearLayout) contenuPopup.getChildAt(l);
            for (int i = 0; i < rangee.getChildCount(); i++) {
                View v = rangee.getChildAt(i);
                int index = ((Integer) v.getTag()).intValue();
                if (index == caractereSelectionne) {v.setBackgroundColor(Color.rgb(30, 130, 220));}
                else {v.setBackgroundColor(Color.TRANSPARENT);}
            }
        }
    }
    // --- FERMER LE MENU --- //
    private void fermerPopup() {
        if (popup != null) {
            if (popup.isShowing()) {popup.dismiss();}
            popup = null;
        }
        popupVisible = false;
        ouverturePopupEnCours = false;
        touchePopupVue = null;
        contenuPopup = null;
        caracteresPopup = null;
        caractereSelectionne = -1;
    }
    // --- CONVERSION DP --- //
    private int dp(int valeur) {return (int) (valeur * getResources().getDisplayMetrics().density);}
    // --- NETTOYAGE --- //
    public void nettoyer() {
        annulerTouchesEnCours();
        handler.removeCallbacksAndMessages(null);
        fermerPopup();
        touchePopupVue = null;
        outilListener = null;
        listener = null;
        barreOutils = null;
    }
}

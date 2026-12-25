package com.gabriel.visionneuseimages;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
/* Affiche le contenu d'un fichier texte dans une vue défilable.
 * - Texte sélectionnable et copiable (appui long).
 * - Zoom par pincement à deux doigts.
 * - Barre de recherche : surlignage de toutes les occurrences,
 *   navigation occurrence précédente / suivante, compteur.
 * - Fichiers très volumineux tronqués (2 Mo de texte). */
public class AfficheurTexte extends FrameLayout {
    private static final int TAILLE_MAX_OCTETS = 2 * 1024 * 1024;
    private static final int COULEUR_SURLIGNAGE = 0xFFFFFF00; // jaune
    private static final int COULEUR_SURLIGNAGE_ACTIF = 0xFFFF8800; // orange
    private final Activity activity;
    private final ScrollView defilement;
    private final TextView texte;
    private final LinearLayout barreRecherche;
    private final EditText champRecherche;
    private final TextView compteur;
    private final ToggleButton btnRespecterCasse;
    private final ToggleButton btnIgnorerAccents;
    private final Button btnPrecedent;
    private final Button btnSuivant;
    private final ExecutorService executant = Executors.newSingleThreadExecutor();
    private final ScaleGestureDetector detecteurZoom;
    private float tailleTexte;
    private Uri uriChargee = null;
    // État de la recherche.
    private String requete = "";
    private final List<Integer> positions = new ArrayList<Integer>();
    private int occurrenceActive = -1;
    private String contenuCharge = "";
    public AfficheurTexte(Activity activity) {
        super(activity);
        this.activity = activity;
        texte = new TextView(activity);
        texte.setTextColor(Color.WHITE);
        texte.setTextSize(14f);
        texte.setTypeface(Typeface.MONOSPACE);
        texte.setTextIsSelectable(true);
        texte.setLongClickable(true);
        texte.setHighlightColor(0x6633B5E5);
        int marge = (int) (12 * activity.getResources().getDisplayMetrics().density);
        texte.setPadding(marge, marge, marge, marge);
        defilement = new ScrollView(activity);
        defilement.addView(texte, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        defilement.setScrollbarFadingEnabled(false);
        // --- BARRE DE RECHERCHE --- //
        barreRecherche = new LinearLayout(activity);
        barreRecherche.setOrientation(LinearLayout.HORIZONTAL);
        barreRecherche.setGravity(Gravity.CENTER_VERTICAL);
        barreRecherche.setBackgroundColor(0xEE202020);
        int margeBarre = (int) (6 * activity.getResources().getDisplayMetrics().density);
        barreRecherche.setPadding(margeBarre, margeBarre, margeBarre, margeBarre);
        champRecherche = new EditText(activity);
        champRecherche.setHint("Rechercher…");
        champRecherche.setSingleLine(false);
        champRecherche.setMaxLines(3);
        champRecherche.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        champRecherche.setImeOptions(EditorInfo.IME_ACTION_NONE);
        LinearLayout.LayoutParams paramsChamp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        barreRecherche.addView(champRecherche, paramsChamp);
        compteur = new TextView(activity);
        compteur.setTextColor(Color.WHITE);
        compteur.setPadding(margeBarre, 0, margeBarre, 0);
        barreRecherche.addView(compteur, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // Option : respecter la casse
        btnRespecterCasse = new ToggleButton(activity);
        btnRespecterCasse.setTextOn("Aa");
        btnRespecterCasse.setTextOff("Aa");
        btnRespecterCasse.setChecked(false);
        btnRespecterCasse.setTextSize(12);
        barreRecherche.addView(btnRespecterCasse, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // Option : ignorer les accents
        btnIgnorerAccents = new ToggleButton(activity);
        btnIgnorerAccents.setTextOn("É");
        btnIgnorerAccents.setTextOff("É");
        btnIgnorerAccents.setChecked(false);
        btnIgnorerAccents.setTextSize(12);
        barreRecherche.addView(btnIgnorerAccents, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        btnRespecterCasse.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton bouton, boolean coche) {lancerRecherche();}
            });
        btnIgnorerAccents.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton bouton, boolean coche) {lancerRecherche();}
            });
        btnPrecedent = new Button(activity);
        btnPrecedent.setText("▲");
        barreRecherche.addView(btnPrecedent, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        btnSuivant = new Button(activity);
        btnSuivant.setText("▼");
        barreRecherche.addView(btnSuivant, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT) {{ setMargins(0, 0, 20, 0); }});
        // Barre de recherche en haut
        LayoutParams paramsBarre = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        paramsBarre.gravity = Gravity.TOP;
        addView(barreRecherche, paramsBarre);
        // Zone de texte juste sous la barre
        LayoutParams paramsTexte = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        paramsTexte.topMargin = (int) (55 * activity.getResources().getDisplayMetrics().density);
        addView(defilement, paramsTexte);
        btnPrecedent.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!champRecherche.getText().toString().equals(requete)) {lancerRecherche();}
                    else {occurrenceSuivante(-1);}
                }
            });
        btnSuivant.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!champRecherche.getText().toString().equals(requete)) {lancerRecherche();}
                    else {occurrenceSuivante(1);}
                }
            });
        tailleTexte = texte.getTextSize();
        detecteurZoom = new ScaleGestureDetector(activity,
            new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScale(ScaleGestureDetector detecteur) {
                    definirTailleTexte(tailleTexte * detecteur.getScaleFactor());
                    return true;
                }
            });
    }
    // --- RECHERCHE --- //
    private String normaliserTexte(String valeur) {
        String resultat = Normalizer.normalize(valeur, Normalizer.Form.NFD);
        return resultat.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
    private void lancerRecherche() {
        requete = champRecherche.getText().toString();
        positions.clear();
        occurrenceActive = -1;
        if (requete.length() > 0 && contenuCharge.length() > 0) {
            boolean respecterCasse = btnRespecterCasse.isChecked();
            boolean ignorerAccents = btnIgnorerAccents.isChecked();
            String contenuRecherche = contenuCharge;
            String requeteRecherche = requete;
            // Ignorer les accents si demandé
            if (ignorerAccents) {
                contenuRecherche = normaliserTexte(contenuRecherche);
                requeteRecherche = normaliserTexte(requeteRecherche);
            }
            // Ignorer la casse si demandé
            if (!respecterCasse) {
                contenuRecherche = contenuRecherche.toLowerCase(java.util.Locale.getDefault());
                requeteRecherche = requeteRecherche.toLowerCase(java.util.Locale.getDefault());
            }
            int index = contenuRecherche.indexOf(requeteRecherche);
            while (index >= 0 && positions.size() < 1000) {
                positions.add(index);
                index = contenuRecherche.indexOf(requeteRecherche, index + requeteRecherche.length());
            }
        }
        appliquerSurlignage();
        if (positions.size() > 0) {
            occurrenceActive = 0;
            appliquerSurlignage();
            faireDefilerVers(positions.get(0));
        }
        mettreAJourCompteur();
    }
    private void occurrenceSuivante(int direction) {
        if (positions.size() == 0) {return;}
        occurrenceActive += direction;
        if (occurrenceActive >= positions.size()) {occurrenceActive = 0;}
        if (occurrenceActive < 0) {occurrenceActive = positions.size() - 1;}
        appliquerSurlignage();
        faireDefilerVers(positions.get(occurrenceActive));
        mettreAJourCompteur();
    }
    private void mettreAJourCompteur() {
        if (requete.length() == 0) {compteur.setText("");}
        else if (positions.size() == 0) {compteur.setText("0/0");}
        else {compteur.setText((occurrenceActive + 1) + "/" + positions.size());}
    }
    /** Applique le surlignage de toutes les occurrences, l'active en orange. */
    private void appliquerSurlignage() {
        if (contenuCharge.length() == 0 || requete.length() == 0) {return;}
        SpannableString surligne = new SpannableString(contenuCharge);
        for (int i = 0; i < positions.size(); i++) {
            int debut = positions.get(i);
            int fin = debut + requete.length();
            if (fin > surligne.length()) {fin = surligne.length();}
            int couleur = (i == occurrenceActive) ? COULEUR_SURLIGNAGE_ACTIF : COULEUR_SURLIGNAGE;
            surligne.setSpan(new BackgroundColorSpan(couleur), debut, fin, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            surligne.setSpan(new ForegroundColorSpan(Color.BLACK), debut, fin, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        int positionCurseur = -1;
        if (texte.getText() instanceof android.text.Spannable) {positionCurseur = texte.getSelectionStart();}
        texte.setText(surligne, TextView.BufferType.SPANNABLE);
        if (positionCurseur >= 0 &&
            positionCurseur <= texte.length() &&
            texte.getText() instanceof android.text.Spannable) {
            android.text.Selection.setSelection((android.text.Spannable) texte.getText(), positionCurseur);
        }
    }
    /** Fait défiler jusqu'à l'occurrence indiquée (offset dans le texte). */
    private void faireDefilerVers(final int offset) {
        texte.post(new Runnable() {
                @Override
                public void run() {
                    Layout disposition = texte.getLayout();
                    if (disposition == null) {return;}
                    int ligne = disposition.getLineForOffset(offset);
                    int y = disposition.getLineTop(ligne);
                    defilement.smoothScrollTo(0, Math.max(0, y - defilement.getHeight() / 3));
                }
            });
    }
    // --- ZOOM --- //
    private void definirTailleTexte(float nouvelleTaille) {
        tailleTexte = Math.max(8f, Math.min(80f, nouvelleTaille));
        texte.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, tailleTexte);
        // Après un changement de taille, recentrer sur l'occurrence active.
        if (occurrenceActive >= 0 && occurrenceActive < positions.size()) {faireDefilerVers(positions.get(occurrenceActive));}
    }
    // --- CHARGEMENT --- //
    public void charger(Uri uri) {
        if (uri == null) {return;}
        uriChargee = uri;
        contenuCharge = "";
        positions.clear();
        occurrenceActive = -1;
        texte.setText("Chargement…");
        executant.execute(new Runnable() {
                @Override
                public void run() {lireFichier(AfficheurTexte.this.uriChargee);}
            });
    }
    private void lireFichier(Uri uri) {
        StringBuilder contenu = new StringBuilder();
        boolean tronque = false;
        BufferedReader lecteur = null;
        try {
            InputStream entree = activity.getContentResolver().openInputStream(uri);
            if (entree == null) {throw new Exception("Fichier inaccessible");}
            lecteur = new BufferedReader(new InputStreamReader(entree, Charset.forName("UTF-8")));
            String ligne;
            while ((ligne = lecteur.readLine()) != null) {
                contenu.append(ligne).append('\n');
                if (contenu.length() > TAILLE_MAX_OCTETS) {
                    tronque = true;
                    break;
                }
            }
            lecteur.close();
        } catch (final Exception e) {
            activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        texte.setText("Impossible de lire ce fichier : " + e.getMessage());
                        Toast.makeText(activity, "Erreur texte : " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            return;
        } finally {
            if (lecteur != null) {
                try {lecteur.close();}
                catch (Exception e) {}
            }
        }
        if (tronque) {contenu.append("\n\n[Fichier tronqué : trop volumineux]");}
        contenuCharge = contenu.toString();
        activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    // Affiche le texte une seule fois.
                    texte.setText(contenuCharge, TextView.BufferType.SPANNABLE);
                    // Actualise le compteur sans recréer inutilement le texte.
                    mettreAJourCompteur();
                }
            });
    }
    // --- TACTILE --- //
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        detecteurZoom.onTouchEvent(event);
        return super.dispatchTouchEvent(event);
    }
    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        // Laisse le zoom à deux doigts passer, même au-dessus du texte sélectionnable.
        if (event.getPointerCount() >= 2) {return true;}
        return super.onInterceptTouchEvent(event);
    }
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        detecteurZoom.onTouchEvent(event);
        return super.onTouchEvent(event);
    }
}

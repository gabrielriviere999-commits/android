package com.gabriel.visionneuseimages;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.Locale;
/** Gestion centralisée de la lecture des PDF et des fichiers texte.
 * - Bouton "Format" : ouvre un popup avec deux cases à cocher (PDF, texte)
 *   et un champ pour les extensions de fichiers texte (séparées par des virgules).
 * - Tout est enregistré dans les SharedPreferences "preferences_formats".
 * - Détecte si un URI est un PDF ou un fichier texte à lire, puis affiche
 *   la vue adaptée dans le conteneur principal de l'activité. */
public class GestionnaireFormats {
    public static final String PREFS_NOM = "preferences_formats";
    public static final String PREF_LIRE_PDF = "lire_pdf";
    public static final String PREF_LIRE_TEXTE = "lire_texte";
    public static final String PREF_EXTENSIONS_TEXTE = "extensions_texte";
    // Extensions de fichiers texte proposées par défaut.
    public static final String EXTENSIONS_PAR_DEFAUT =
    "txt,log,csv,md,json,xml,html,htm,ini,cfg,conf,properties,java,c,cpp,h,py,js,css";
    private final Activity activity;
    private final FrameLayout conteneur;
    private AfficheurPdf afficheurPdf;
    private AfficheurTexte afficheurTexte;
    public GestionnaireFormats(Activity activity, FrameLayout conteneur) {
        this.activity = activity;
        this.conteneur = conteneur;
    }
    // --- PREFERENCES --- //
    private SharedPreferences preferences() {return activity.getSharedPreferences(PREFS_NOM, Activity.MODE_PRIVATE);}
    public boolean lirePdf() {return preferences().getBoolean(PREF_LIRE_PDF, true);}
    public boolean lireTexte() {return preferences().getBoolean(PREF_LIRE_TEXTE, true);}
    public String extensionsTexte() {return preferences().getString(PREF_EXTENSIONS_TEXTE, EXTENSIONS_PAR_DEFAUT);}
    // --- POPUP "FORMAT" --- //
    /** Ouvre le popup de choix des formats à lire. */
    public void afficherDialogue() {
        LinearLayout panneau = new LinearLayout(activity);
        panneau.setOrientation(LinearLayout.VERTICAL);
        int marge = (int) (20 * activity.getResources().getDisplayMetrics().density);
        panneau.setPadding(marge, marge / 2, marge, 0);
        final CheckBox casePdf = new CheckBox(activity);
        casePdf.setText("Lire les fichiers PDF");
        casePdf.setChecked(lirePdf());
        panneau.addView(casePdf);
        final CheckBox caseTexte = new CheckBox(activity);
        caseTexte.setText("Lire les fichiers texte");
        caseTexte.setChecked(lireTexte());
        panneau.addView(caseTexte);
        final EditText champExtensions = new EditText(activity);
        champExtensions.setHint("Extensions texte, séparées par des virgules (ex : txt,csv,log)");
        champExtensions.setText(extensionsTexte());
        champExtensions.setSingleLine(false);
        champExtensions.setMaxLines(3);
        panneau.addView(champExtensions);
        // Le champ n'est actif que si la case "fichiers texte" est cochée.
        champExtensions.setEnabled(caseTexte.isChecked());
        caseTexte.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(android.widget.CompoundButton bouton, boolean coche) {champExtensions.setEnabled(coche);}
            });
        new AlertDialog.Builder(activity)
            .setTitle("Formats à lire")
            .setView(panneau)
            .setPositiveButton("Enregistrer", new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface dialogue, int lequel) {
                    SharedPreferences.Editor editeur = preferences().edit();
                    editeur.putBoolean(PREF_LIRE_PDF, casePdf.isChecked());
                    editeur.putBoolean(PREF_LIRE_TEXTE, caseTexte.isChecked());
                    editeur.putString(PREF_EXTENSIONS_TEXTE, normaliserExtensions(champExtensions.getText().toString()));
                    editeur.apply();
                    Toast.makeText(activity, "Formats enregistrés", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Annuler", null)
            .show();
    }
    /** Nettoie la saisie : minuscules, sans espaces ni points superflus. */
    private static String normaliserExtensions(String saisie) {
        if (saisie == null) {return EXTENSIONS_PAR_DEFAUT;}
        String[] morceaux = saisie.toLowerCase(Locale.getDefault()).split(",");
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < morceaux.length; i++) {
            String ext = morceaux[i].trim();
            while (ext.startsWith(".")) {ext = ext.substring(1);}
            if (ext.length() == 0) {continue;}
            if (resultat.length() > 0) {resultat.append(',');}
            resultat.append(ext);
        }
        return resultat.length() > 0 ? resultat.toString() : EXTENSIONS_PAR_DEFAUT;
    }
    // --- DETECTION DES FORMATS --- //
    /** Indique si ce fichier doit être lu comme un PDF. */
    public boolean estUnPdf(Uri uri) {
        if (android.os.Build.VERSION.SDK_INT < 21) {return false;}
        if (uri == null || !lirePdf()) {return false;}
        String nom = nomDuFichier(uri).toLowerCase(Locale.getDefault());
        if (nom.endsWith(".pdf")) {return true;}
        try {
            String type = activity.getContentResolver().getType(uri);
            return "application/pdf".equals(type);
        } catch (Exception e) {return false;}
    }
    /** Indique si ce fichier doit être lu comme un fichier texte. */
    public boolean estUnFichierTexte(Uri uri) {
        if (uri == null || !lireTexte()) {return false;}
        String nom = nomDuFichier(uri).toLowerCase(Locale.getDefault());
        String[] extensions = extensionsTexte().split(",");
        for (int i = 0; i < extensions.length; i++) {
            String ext = extensions[i].trim();
            if (ext.length() > 0 && nom.endsWith("." + ext)) {return true;}
        }
        try {
            String type = activity.getContentResolver().getType(uri);
            if (type != null && type.startsWith("text/")) {return true;}
        } catch (Exception e) {}
        return false;
    }
    /** Indique si l'activité doit confier ce fichier au gestionnaire de formats. */
    public boolean estUnFichierPrisEnCharge(Uri uri) {return estUnPdf(uri) || estUnFichierTexte(uri);}
    private String nomDuFichier(Uri uri) {
        String nom = uri.getLastPathSegment();
        if (nom == null || nom.length() == 0) {return "";}
        if (nom.contains(":")) {nom = nom.substring(nom.lastIndexOf(':') + 1);}
        return nom;
    }
    // --- AFFICHAGE --- //
    /** Affiche le fichier (PDF ou texte) dans le conteneur principal.
     * Les autres vues (image, vidéo, 360°) doivent être masquées avant l'appel. */
    public void afficher(Uri uri) {
        masquer();
        if (estUnPdf(uri)) {
            if (afficheurPdf == null) {
                afficheurPdf = new AfficheurPdf(activity);
                conteneur.addView(afficheurPdf, 0, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            }
            afficheurPdf.setVisibility(View.VISIBLE);
            afficheurPdf.charger(uri);
        } else if (estUnFichierTexte(uri)) {
            if (afficheurTexte == null) {
                afficheurTexte = new AfficheurTexte(activity);
                conteneur.addView(afficheurTexte, 0, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            }
            afficheurTexte.setVisibility(View.VISIBLE);
            afficheurTexte.charger(uri);
        }
    }
    /** Masque les vues PDF et texte (sans les détruire). */
    public void masquer() {
        if (afficheurPdf != null) {afficheurPdf.setVisibility(View.GONE);}
        if (afficheurTexte != null) {afficheurTexte.setVisibility(View.GONE);}
    }
    /** Indique si une vue est l'afficheur PDF ou texte. */
    public boolean estUneVueAffichage(View vue) {return vue == afficheurPdf || vue == afficheurTexte;}
    /** Donne accès à l'afficheur PDF pour le résultat du sélecteur d'images. */
    public AfficheurPdf obtenirAfficheurPdf() {return afficheurPdf;}
}

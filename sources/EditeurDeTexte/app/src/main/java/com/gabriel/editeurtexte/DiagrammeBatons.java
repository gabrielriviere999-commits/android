package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/* Conversion d'une sélection de données libellé;valeur en diagramme ASCII,
 * et conversion inverse du diagramme en données séparées par un point-virgule */
public final class DiagrammeBatons {
    private static final String PREFS = "OptionsDiagrammeBatons";
    private DiagrammeBatons() {}
    public static void ouvrir(final Activity activity, final EditText zoneTexte) {
        if (activity == null || zoneTexte == null) {return;}
        final int debutSelection = zoneTexte.getSelectionStart();
        final int finSelection = zoneTexte.getSelectionEnd();
        if (debutSelection < 0 || finSelection < 0 || debutSelection == finSelection) {
            Toast.makeText(activity, "Sélectionne d'abord le texte à convertir.", Toast.LENGTH_SHORT).show();
            return;
        }
        final int debut = Math.min(debutSelection, finSelection);
        final int fin = Math.max(debutSelection, finSelection);
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        LinearLayout contenu = new LinearLayout(activity);
        contenu.setOrientation(LinearLayout.VERTICAL);
        int marge = dp(activity, 16);
        contenu.setPadding(marge, dp(activity, 8), marge, dp(activity, 8));
        final EditText largeur = ajouterChamp(activity, contenu, "Largeur max des barres :", "25", InputType.TYPE_CLASS_NUMBER);
        largeur.setText(prefs.getString("maxWidth", "25"));
        largeur.setHint("Exemple : 25");
        final EditText remplissage = ajouterChamp(activity, contenu, "Caractère de remplissage :", ".", InputType.TYPE_CLASS_TEXT);
        remplissage.setFilters(new InputFilter[] { new InputFilter.LengthFilter(1) });
        remplissage.setText(prefs.getString("barChar", "."));
        remplissage.setHint("Exemple : .");
        final EditText fond = ajouterChamp(activity, contenu, "Caractère de fond :", " ", InputType.TYPE_CLASS_TEXT);
        fond.setFilters(new InputFilter[] { new InputFilter.LengthFilter(1) });
        fond.setText(prefs.getString("bgChar", " "));
        fond.setHint("Exemple : espace");
        final EditText separateur = ajouterChamp(activity, contenu, "Séparateur libellé :", " ", InputType.TYPE_CLASS_TEXT);
        separateur.setText(prefs.getString("sep", " "));
        separateur.setHint("Exemple : espace");
        final CheckBox normaliser = new CheckBox(activity);
        normaliser.setText("Normaliser");
        normaliser.setChecked(prefs.getBoolean("normalize", true));
        contenu.addView(normaliser);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(contenu);
        final AlertDialog dialogue = new AlertDialog.Builder(activity)
            .setTitle("Diagramme en bâtons")
            .setView(scroll)
            .setNegativeButton("Fermer", null)
            .setNeutralButton("En données", null)
            .setPositiveButton("En diagramme", null)
            .create();
        final EditText champLargeur = largeur;
        final EditText champRemplissage = remplissage;
        final EditText champFond = fond;
        final EditText champSeparateur = separateur;
        final CheckBox caseNormaliser = normaliser;
        dialogue.setOnDismissListener(
            new android.content.DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(android.content.DialogInterface dialog) {
                    int maxWidth = lireLargeur(champLargeur);

                    String barChar = champRemplissage.getText().toString();
                    if (barChar.length() == 0) {
                        barChar = ".";
                    }

                    String bgChar = champFond.getText().toString();
                    if (bgChar.length() == 0) {
                        bgChar = " ";
                    }

                    String sep = champSeparateur.getText().toString();
                    if (sep.length() == 0) {
                        sep = " ";
                    }

                    boolean normalize = caseNormaliser.isChecked();

                    sauvegarderOptions(
                        prefs,
                        maxWidth,
                        barChar,
                        bgChar,
                        sep,
                        normalize
                    );
                }
            }
        );
        dialogue.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
                @Override
                public void onShow(android.content.DialogInterface dialog) {
                    // Bouton : convertir en diagramme
                    dialogue.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                int maxWidth = lireLargeur(champLargeur);
                                String barChar = champRemplissage.getText().toString();
                                if (barChar.length() == 0) {barChar = ".";}
                                String bgChar = champFond.getText().toString();
                                if (bgChar.length() == 0) {bgChar = " ";}
                                String sep = champSeparateur.getText().toString();
                                if (sep.length() == 0) {sep = " ";}
                                boolean normalize = caseNormaliser.isChecked();
                                String selection = zoneTexte.getText().subSequence(debut, fin).toString();
                                String resultat = creerDiagramme(selection, maxWidth, barChar.charAt(0), bgChar.charAt(0), sep, normalize);
                                if (resultat == null || resultat.length() == 0) {
                                    Toast.makeText(activity, "Aucune donnée exploitable dans la sélection.", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                zoneTexte.getText().replace(debut, fin, resultat);
                                zoneTexte.requestFocus();
                                dialogue.dismiss();
                            }
                        });
                    // Bouton : convertir en données
                    dialogue.getButton(AlertDialog.BUTTON_NEUTRAL)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String selection = zoneTexte.getText().subSequence(debut, fin).toString();
                                String sep = champSeparateur.getText().toString();
                                String resultat = convertirEnDonnees(selection, sep);
                                if (resultat.length() == 0) {
                                    Toast.makeText(activity, "Aucune donnée exploitable dans le diagramme.", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                zoneTexte.getText().replace(debut, fin, resultat);
                                zoneTexte.requestFocus();
                                dialogue.dismiss();
                            }
                        });
                }
            });
        dialogue.show();
    }
    private static EditText ajouterChamp(Activity activity, LinearLayout layout, String titre, String valeurDefaut, int type) {
        TextView label = new TextView(activity);
        label.setText(titre);
        label.setPadding(0, dp(activity, 8), 0, 0);
        layout.addView(label);
        EditText champ = new EditText(activity);
        champ.setSingleLine(true);
        champ.setInputType(type);
        champ.setText(valeurDefaut);
        layout.addView(champ);
        return champ;
    }
    private static int dp(Activity activity, int valeur) {return (int) (valeur * activity.getResources().getDisplayMetrics().density + 0.5f);}
    private static String creerDiagramme(String texte, int maxWidth, char barChar, char bgChar, String sep, boolean normalize) {
        if (texte == null) {return null;}
        String[] lignes = texte.split("\\r?\\n");
        ArrayList<String> labels = new ArrayList<String>();
        ArrayList<Double> valeurs = new ArrayList<Double>();
        double maxVal = 0;
        for (String ligne : lignes) {
            ligne = ligne.trim();
            if (ligne.length() == 0) {continue;}
            int index = ligne.indexOf(';');
            String label = index >= 0 ? ligne.substring(0, index).trim() : ligne.trim();
            String valeurTexte = index >= 0 ? ligne.substring(index + 1).trim() : "0";
            double valeur;
            try {valeur = Double.parseDouble(valeurTexte);}
            catch (Exception e) {valeur = 0;}
            labels.add(label);
            valeurs.add(valeur);
            if (valeur > maxVal) {maxVal = valeur;}
        }
        if (labels.size() == 0) {return "";}
        int largeurLabel = 0;
        for (String label : labels) {largeurLabel = Math.max(largeurLabel, label.length());}
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < labels.size(); i++) {
            double valeur = valeurs.get(i);
            int largeur;
            if (normalize) {largeur = maxVal > 0 ? (int) Math.round((valeur / maxVal) * maxWidth) : 0;}
            else {
                largeur = (int) Math.round(valeur);
                largeur = Math.min(largeur, maxWidth);
            }
            largeur = Math.max(0, Math.min(largeur, maxWidth));
            String label = labels.get(i);
            StringBuilder ligne = new StringBuilder(label);
            while (ligne.length() < largeurLabel) {ligne.append(' ');}
            if (largeurLabel > 0) {ligne.append(sep);}
            for (int j = 0; j < largeur; j++) {ligne.append(barChar);}
            for (int j = largeur; j < maxWidth; j++) {ligne.append(bgChar);}
            ligne.append(' ').append(formaterValeur(valeur));
            if (resultat.length() > 0) {resultat.append('\n');}
            resultat.append(ligne);
        }
        return resultat.toString();
    }
    private static String convertirEnDonnees(String texte, String sep) {
        String[] lignes = texte.split("\\r?\\n");
        StringBuilder resultat = new StringBuilder();
        Pattern valeurFin = Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*$");
        for (String ligneBrute : lignes) {
            String ligne = ligneBrute.trim();
            if (ligne.length() == 0) {continue;}
            Matcher matcher = valeurFin.matcher(ligne);
            if (!matcher.find()) {continue;}
            String valeur = matcher.group(1);
            String avantValeur = ligne.substring(0, matcher.start()).trim();
            String label = "";
            int index = (sep == null || sep.length() == 0) ? -1 : avantValeur.indexOf(sep);
            if (index >= 0) {label = avantValeur.substring(0, index).trim();}
            else {
                // Même méthode de secours que dans la version JavaScript.
                int finLabel = avantValeur.length();
                for (int i = 0; i < avantValeur.length(); i++) {
                    char c = avantValeur.charAt(i);
                    if (c == '#' || c == '-' || c == '+' || c == '=' || c == '*') {
                        finLabel = i;
                        break;
                    }
                }
                label = avantValeur.substring(0, finLabel).trim();
            }
            if (label.endsWith(":") || label.endsWith("|")) {label = label.substring(0, label.length() - 1).trim();}
            if (resultat.length() > 0) {resultat.append('\n');}
            resultat.append(label).append(';').append(valeur);
        }
        return resultat.toString();
    }
    private static String formaterValeur(double valeur) {
        if (valeur == Math.rint(valeur)) {return String.format(Locale.US, "%.0f", valeur);}
        return Double.toString(valeur);
    }
    private static int lireLargeur(EditText champ) {
        try {return Math.max(1, Integer.parseInt(champ.getText().toString().trim()));}
        catch (Exception e) {return 25;}
    }
    private static void sauvegarderOptions(SharedPreferences prefs, int largeur, String remplissage, String fond, String sep, boolean normaliser) {
        prefs.edit()
            .putString("maxWidth", String.valueOf(Math.max(1, largeur)))
            .putString("barChar", remplissage)
            .putString("bgChar", fond)
            .putString("sep", sep)
            .putBoolean("normalize", normaliser)
            .apply();
    }
}

package com.gabriel.clavier;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import android.graphics.*;
public class DiagrammeBatons implements Outil {
    public static final String IDENTIFIANT = "DIAGRAMME_BATONS";
    private static final String PREFS = "OptionsDiagrammeBatons";
    // OPTIONS DES SPINNERS
    private static final int[] LARGEURS = {
        10, 15, 20, 25, 30, 40, 50, 50
    };
    private static final String[] OPTIONS_LARGEURS = {
        "10 caractères",
        "15 caractères",
        "20 caractères",
        "25 caractères",
        "30 caractères",
        "40 caractères",
        "50 caractères",
        "100 caractères"
    };
    private static final String[] REMPLISSAGES = {
        ".", "#", "█", "=", "*"
    };
    private static final String[] OPTIONS_REMPLISSAGES = {
        "Point .",
        "Dièse #",
        "Bloc █",
        "Égal =",
        "Étoile *"
    };
    private static final String[] FONDS = {
        " ", "·", ".", "-"
    };
    private static final String[] OPTIONS_FONDS = {
        "Espace",
        "Point médian ·",
        "Point .",
        "Tiret -"
    };
    private static final String[] SEPARATEURS = {
        " ", " | ", " : ", " - "
    };
    private static final String[] OPTIONS_SEPARATEURS = {
        "Espace",
        "Barre verticale |",
        "Deux-points :",
        "Tiret -"
    };
    // PARAMÈTRES
    private final Context contexte;
    private final OutilHost host;
    private final SharedPreferences preferences;
    private int largeurMax = 25;
    private String remplissage = ".";
    private String fond = " ";
    private String separateur = " ";
    private boolean normaliser = true;
    // INTERFACE
    private LinearLayout contenuOutil;
    private Spinner choixLargeur;
    private Spinner choixRemplissage;
    private Spinner choixFond;
    private Spinner choixSeparateur;
    private CheckBox caseNormaliser;
    public DiagrammeBatons(Context contexte, OutilHost host) {
        this.contexte = contexte;
        this.host = host;
        preferences = contexte.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        actualiserParametres();
    }
    // --- IDENTITÉ DE L'OUTIL --- //
    @Override
    public String getIdentifiant() {return IDENTIFIANT;}
    @Override
    public String getTitre() {return "📊 bâtons";}
    @Override
    public int getNumeroPage() {return 10;}
    // --- AFFICHAGE --- //
    @Override
    public void afficherPage(LinearLayout conteneur) {
        contenuOutil = conteneur;
        contenuOutil.removeAllViews();
        actualiserParametres();
        // PREMIÈRE LIGNE DE SPINNERS
        LinearLayout ligne1 = creerLigne();
        choixLargeur = creerSpinner(OPTIONS_LARGEURS, trouverLargeur());
        choixRemplissage = creerSpinner(OPTIONS_REMPLISSAGES, trouverPosition(REMPLISSAGES, remplissage));
        ajouterChoix(ligne1, "Largeur", choixLargeur);
        ajouterChoix(ligne1, "Remplissage", choixRemplissage);
        contenuOutil.addView(ligne1, new LinearLayout.LayoutParams(-1, dp(65)));
        // DEUXIÈME LIGNE DE SPINNERS
        LinearLayout ligne2 = creerLigne();
        choixFond = creerSpinner(OPTIONS_FONDS, trouverPosition(FONDS, fond));
        choixSeparateur = creerSpinner(OPTIONS_SEPARATEURS, trouverPosition(SEPARATEURS, separateur));
        ajouterChoix(ligne2, "Fond", choixFond);
        ajouterChoix(ligne2, "Séparateur", choixSeparateur);
        contenuOutil.addView(ligne2, new LinearLayout.LayoutParams(-1, dp(65)));
        // CASE NORMALISER
        caseNormaliser = new CheckBox(contexte);
        caseNormaliser.setText("Normaliser");
        caseNormaliser.setTextSize(13);
        caseNormaliser.setChecked(normaliser);
        contenuOutil.addView(caseNormaliser, new LinearLayout.LayoutParams(-1, dp(42)));
        // SAUVEGARDE AUTOMATIQUE DES SPINNERS
        AdapterView.OnItemSelectedListener ecouteur = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {enregistrerParametres();}
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        choixLargeur.setOnItemSelectedListener(ecouteur);
        choixRemplissage.setOnItemSelectedListener(ecouteur);
        choixFond.setOnItemSelectedListener(ecouteur);
        choixSeparateur.setOnItemSelectedListener(ecouteur);
        // SAUVEGARDE AUTOMATIQUE DE LA CASE À COCHER
        caseNormaliser.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {enregistrerParametres();}
            });
        // BOUTONS
        LinearLayout ligneBoutons = creerLigne();
        Button convertirDiagramme = creerBouton("En diagramme");
        Button convertirDonnees = creerBouton("En données");
        Button reinitialiser = creerBouton("Valeurs par défaut");
        ligneBoutons.addView(convertirDiagramme, new LinearLayout.LayoutParams(0, -1, 1));
        ligneBoutons.addView(convertirDonnees, new LinearLayout.LayoutParams(0, -1, 1));
        ligneBoutons.addView(reinitialiser, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams paramsBoutons = new LinearLayout.LayoutParams(-1, dp(50));
        paramsBoutons.setMargins(0, dp(5), 0, 0);
        contenuOutil.addView(ligneBoutons, paramsBoutons);
        // ACTION : DIAGRAMME
        convertirDiagramme.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    gererAction("DIAGRAMME_CONVERTIR");
                }
            }
        );
        // ACTION : DONNÉES
        convertirDonnees.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    gererAction("DIAGRAMME_DONNEES");
                }
            }
        );
        // VALEURS PAR DEFAUT
        reinitialiser.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    reinitialiser();
                    afficherPage(contenuOutil);
                }
            }
        );
    }
    // --- CRÉATION DE L'INTERFACE --- //
    private LinearLayout creerLigne() {
        LinearLayout ligne = new LinearLayout(contexte);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setGravity(Gravity.CENTER_VERTICAL);
        return ligne;
    }
    private void ajouterChoix(LinearLayout ligne, String titre, Spinner spinner) {
        LinearLayout bloc = new LinearLayout(contexte);
        bloc.setOrientation(LinearLayout.VERTICAL);
        bloc.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(contexte);
        label.setText(titre);
        label.setTextColor(Color.rgb(80, 170, 255));
        label.setTextSize(14);
        label.setTypeface(null, Typeface.BOLD);
        bloc.addView(label, new LinearLayout.LayoutParams(-1, dp(20)));
        bloc.addView(spinner, new LinearLayout.LayoutParams(-1, dp(40)));
        ligne.addView(bloc, new LinearLayout.LayoutParams(0, -1, 1));
    }
    private Spinner creerSpinner(String[] options, int position) {
        Spinner spinner = new Spinner(contexte);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(contexte, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        if (position < 0 || position >= options.length) {position = 0;}
        spinner.setSelection(position);
        return spinner;
    }
    private Button creerBouton(String texte) {
        Button bouton = new Button(contexte);
        bouton.setText(texte);
        bouton.setTextSize(13);
        bouton.setAllCaps(false);
        bouton.setPadding(2, 0, 2, 0);
        bouton.setMinWidth(0);
        bouton.setMaxLines(2);
        bouton.setGravity(Gravity.CENTER);
        return bouton;
    }
    private int dp(int valeur) {return (int) (valeur * contexte.getResources().getDisplayMetrics().density);}
    // --- GESTION DES ACTIONS --- //
    @Override
    public boolean gererAction(String action) {
        if (action == null) {return false;}
        String selection = host.getSelection();
        if (selection == null || selection.trim().length() == 0) {return true;}
        String resultat = "";
        if ("DIAGRAMME_CONVERTIR".equals(action)) {
            resultat = creerDiagramme(selection, largeurMax, remplissage.charAt(0), fond.charAt(0), separateur, normaliser);
            if (resultat.length() == 0) {return true;}
        } else if ("DIAGRAMME_DONNEES".equals(action)) {
            resultat = convertirEnDonnees(selection, separateur);
            if (resultat.length() == 0) {return true;}
        } else {
            return false;
        }
        host.remplacerSelection(resultat);
        return true;
    }
    // --- PARAMÈTRES --- //
    private void actualiserParametres() {
        largeurMax = lireLargeur(preferences.getString("maxWidth", "25"));
        remplissage = preferences.getString("barChar", ".");
        fond = preferences.getString("bgChar", " ");
        separateur = preferences.getString("sep", " ");
        normaliser = preferences.getBoolean("normalize", true);
        if (remplissage.length() == 0) {remplissage = ".";}
        if (fond.length() == 0) {fond = " ";}
        if (separateur == null || separateur.length() == 0) {separateur = " ";}
    }
    private void enregistrerParametres() {
        int position = choixLargeur.getSelectedItemPosition();
        if (position < 0 || position >= LARGEURS.length) {position = 3;}
        largeurMax = LARGEURS[position];
        position = choixRemplissage.getSelectedItemPosition();
        if (position < 0 || position >= REMPLISSAGES.length) {position = 0;}
        remplissage = REMPLISSAGES[position];
        position = choixFond.getSelectedItemPosition();
        if (position < 0 || position >= FONDS.length) {position = 0;}
        fond = FONDS[position];
        position = choixSeparateur.getSelectedItemPosition();
        if (position < 0 || position >= SEPARATEURS.length) {position = 0;}
        separateur = SEPARATEURS[position];
        normaliser = caseNormaliser.isChecked();
        preferences.edit()
            .putString("maxWidth", String.valueOf(largeurMax))
            .putString("barChar", remplissage)
            .putString("bgChar", fond)
            .putString("sep", separateur)
            .putBoolean("normalize", normaliser)
            .apply();
    }
    public void reinitialiser() {
        largeurMax = 25;
        remplissage = ".";
        fond = " ";
        separateur = " ";
        normaliser = true;
        preferences.edit()
            .putString("maxWidth", "25")
            .putString("barChar", ".")
            .putString("bgChar", " ")
            .putString("sep", " ")
            .putBoolean("normalize", true)
            .apply();
    }
    private int trouverLargeur() {
        for (int i = 0; i < LARGEURS.length; i++) {
            if (LARGEURS[i] == largeurMax) {return i;}
        }
        return 3;
    }
    private int trouverPosition(String[] tableau, String valeur) {
        for (int i = 0; i < tableau.length; i++) {
            if (tableau[i].equals(valeur)) {return i;}
        }
        return 0;
    }
    private int lireLargeur(String texte) {
        try {
            return Math.max(1, Integer.parseInt(texte.trim()));
        } catch (Exception e) {return 25;}
    }
    // --- CONVERSION EN DIAGRAMME --- //
    private String creerDiagramme(String texte, int maxWidth, char barChar, char bgChar, String sep, boolean normalize) {
        if (texte == null) {return "";}
        String[] lignes = texte.split("\\r?\\n");
        ArrayList<String> labels = new ArrayList<String>();
        ArrayList<Double> valeurs = new ArrayList<Double>();
        double maxVal = 0;
        for (int i = 0; i < lignes.length; i++) {
            String ligne = lignes[i].trim();
            if (ligne.length() == 0) {continue;}
            int index = ligne.indexOf(';');
            String label;
            String valeurTexte;
            if (index >= 0) {
                label = ligne.substring(0, index).trim();
                valeurTexte = ligne.substring(index + 1).trim();
            } else {
                label = ligne.trim();
                valeurTexte = "0";
            }
            double valeur;
            try {
                valeur = Double.parseDouble(valeurTexte);
            } catch (Exception e) {valeur = 0;}
            labels.add(label);
            valeurs.add(Double.valueOf(valeur));
            if (valeur > maxVal) {maxVal = valeur;}
        }
        if (labels.size() == 0) {return "";}
        int largeurLabel = 0;
        for (int i = 0; i < labels.size(); i++) {largeurLabel = Math.max(largeurLabel, labels.get(i).length());}
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < labels.size(); i++) {
            double valeur = valeurs.get(i).doubleValue();
            int largeur;
            if (normalize) {
                largeur = maxVal > 0 ? (int) Math.round((valeur / maxVal) * maxWidth) : 0;
            } else {
                largeur = (int) Math.round(valeur);
                largeur = Math.min(largeur, maxWidth);
            }
            largeur = Math.max(0, Math.min(largeur, maxWidth));
            StringBuilder ligne = new StringBuilder(labels.get(i));
            while (ligne.length() < largeurLabel) {ligne.append(' ');}
            if (largeurLabel > 0) {ligne.append(sep);}
            for (int j = 0; j < largeur; j++) {ligne.append(barChar);}
            for (int j = largeur; j < maxWidth; j++) {ligne.append(bgChar);}
            ligne.append(' ');
            ligne.append(formaterValeur(valeur));
            if (resultat.length() > 0) {resultat.append('\n');}
            resultat.append(ligne);
        }
        return resultat.toString();
    }
    // --- CONVERSION EN DONNÉES --- //
    private String convertirEnDonnees(String texte, String sep) {
        String[] lignes = texte.split("\\r?\\n");
        StringBuilder resultat = new StringBuilder();
        Pattern valeurFin = Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*$");
        for (int i = 0; i < lignes.length; i++) {
            String ligne = lignes[i].trim();
            if (ligne.length() == 0) {continue;}
            Matcher matcher = valeurFin.matcher(ligne);
            if (!matcher.find()) {continue;}
            String valeur = matcher.group(1);
            String avantValeur = ligne
                .substring(0, matcher.start())
                .trim();
            String label = "";
            int index = avantValeur.indexOf(sep);
            if (index >= 0) {
                label = avantValeur
                    .substring(0, index)
                    .trim();
            } else {
                int finLabel = avantValeur.length();
                for (int j = 0; j < avantValeur.length(); j++) {
                    char c = avantValeur.charAt(j);
                    if (
                        c == '#' ||
                        c == '-' ||
                        c == '+' ||
                        c == '=' ||
                        c == '*'
                        ) {
                        finLabel = j;
                        break;
                    }
                }
                label = avantValeur
                    .substring(0, finLabel)
                    .trim();
            }
            if (label.endsWith(":") || label.endsWith("|")) {
                label = label
                    .substring(0, label.length() - 1)
                    .trim();
            }
            if (resultat.length() > 0) {resultat.append('\n');}
            resultat.append(label);
            resultat.append(';');
            resultat.append(valeur);
        }
        return resultat.toString();
    }
    // --- FORMATAGE DES VALEURS --- //
    private String formaterValeur(double valeur) {
        if (valeur == Math.rint(valeur)) {
            return String.format(Locale.US, "%.0f", valeur);
        }
        return Double.toString(valeur);
    }
    // --- NETTOYAGE --- //
    @Override
    public void nettoyer() {contenuOutil = null;}
}

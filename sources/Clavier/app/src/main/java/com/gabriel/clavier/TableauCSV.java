package com.gabriel.clavier;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;
public class TableauCSV implements Outil {
    public static final String IDENTIFIANT = "TABLEAU_CSV";
    // PARAMÈTRES ET STYLES
    public static final String[] STYLES = {
        "Classique +-|",
        "Classique (en-tête)",
        "Pointillé .:",
        "Arrondi .-|:+'",
        "Ondulé ¤~¦",
        "CSV"
    };
    private static final String NOM_PREFERENCES = "tableau_csv";
    private final SharedPreferences preferences;
    private String separateur;
    private int largeurMax;
    private int style;
    // INTERFACE DE LA PAGE
    private final Context contexte;
    private final OutilHost host;
    private LinearLayout contenuOutil;
    private Spinner choixSeparateur;
    private Spinner choixLargeur;
    private Spinner choixStyle;
    public TableauCSV(Context contexte, OutilHost host) {
        this.contexte = contexte;
        this.host = host;
        preferences = contexte.getSharedPreferences(NOM_PREFERENCES, Context.MODE_PRIVATE);
        separateur = preferences.getString("separateur", ";");
        largeurMax = preferences.getInt("largeur", 120);
        style = preferences.getInt("style", 0);
        verifierParametres();
    }
    // --- OUTIL : IDENTITÉ --- //
    @Override public String getIdentifiant() {return IDENTIFIANT;}
    @Override public String getTitre() {return "⊞ CSV";}
    @Override public int getNumeroPage() {return 9;}
    // --- OUTIL : AFFICHAGE DE LA PAGE --- //
    @Override
    public void afficherPage(LinearLayout conteneur) {
        contenuOutil = conteneur;
        contenuOutil.removeAllViews();
        actualiserParametres();
        // LIGNE 1 : LES TROIS SPINNERS
        LinearLayout ligneSpinners = new LinearLayout(contexte);
        ligneSpinners.setOrientation(LinearLayout.HORIZONTAL);
        ligneSpinners.setGravity(Gravity.CENTER_VERTICAL);
        contenuOutil.addView(ligneSpinners, new LinearLayout.LayoutParams(-1, dp(48)));
        // SÉPARATEUR
        String[] separateurs = {
            "Point-virgule ;",
            "Virgule ,",
            "Barre verticale |",
            "Tabulation"
        };
        choixSeparateur = new Spinner(contexte);
        ArrayAdapter<String> adapterSeparateurs = new ArrayAdapter<String>(contexte, android.R.layout.simple_spinner_item, separateurs);
        adapterSeparateurs.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        choixSeparateur.setAdapter(adapterSeparateurs);
        int positionSeparateur = 0;
        if (",".equals(separateur)) {positionSeparateur = 1;}
        else if ("|".equals(separateur)) {positionSeparateur = 2;}
        else if ("\t".equals(separateur)) {positionSeparateur = 3;}
        choixSeparateur.setSelection(positionSeparateur);
        ligneSpinners.addView(choixSeparateur, new LinearLayout.LayoutParams(0, dp(45), 1));
        // LARGEUR MAXIMALE
        final int[] largeurs = {0, 40, 60, 80, 100, 120, 150, 200};
        String[] textesLargeurs = {
            "Illimitée",
            "40 caractères",
            "60 caractères",
            "80 caractères",
            "100 caractères",
            "120 caractères",
            "150 caractères",
            "200 caractères"
        };
        choixLargeur = new Spinner(contexte);
        ArrayAdapter<String> adapterLargeurs = new ArrayAdapter<String>(contexte, android.R.layout.simple_spinner_item, textesLargeurs);
        adapterLargeurs.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        choixLargeur.setAdapter(adapterLargeurs);
        int positionLargeur = 0;
        for (int i = 0; i < largeurs.length; i++) {
            if (largeurs[i] == largeurMax) {positionLargeur = i; break;}
        }
        choixLargeur.setSelection(positionLargeur);
        ligneSpinners.addView(choixLargeur, new LinearLayout.LayoutParams(0, dp(45), 1));
        // STYLE
        choixStyle = new Spinner(contexte);
        ArrayAdapter<String> adapterStyle = new ArrayAdapter<String>(contexte, android.R.layout.simple_spinner_item, STYLES);
        adapterStyle.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        choixStyle.setAdapter(adapterStyle);
        choixStyle.setSelection(style);
        ligneSpinners.addView(choixStyle, new LinearLayout.LayoutParams(0, dp(45), 1));
        // SAUVEGARDE AUTOMATIQUE DES SPINNERS
        AdapterView.OnItemSelectedListener ecouteur =
            new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                enregistrerParametres();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        choixSeparateur.setOnItemSelectedListener(ecouteur);
        choixLargeur.setOnItemSelectedListener(ecouteur);
        choixStyle.setOnItemSelectedListener(ecouteur);
        // LIGNE 2 : LES QUATRE BOUTONS
        LinearLayout ligneBoutons = new LinearLayout(contexte);
        ligneBoutons.setOrientation(LinearLayout.HORIZONTAL);
        ligneBoutons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams paramsLigneBoutons = new LinearLayout.LayoutParams(-1, dp(50));
        paramsLigneBoutons.setMargins(0, dp(5), 0, 0);
        contenuOutil.addView(ligneBoutons, paramsLigneBoutons);
        Button convertir = creerBouton("Convertir en tableau");
        Button convertirCSV = creerBouton("Convertir en CSV");
        Button transposer = creerBouton("Échanger lignes / colonnes");
        Button reinitialiser = creerBouton("Valeurs par défaut");
        ligneBoutons.addView(convertir, new LinearLayout.LayoutParams(0, -1, 1));
        ligneBoutons.addView(convertirCSV, new LinearLayout.LayoutParams(0, -1, 1));
        ligneBoutons.addView(transposer, new LinearLayout.LayoutParams(0, -1, 1));
        ligneBoutons.addView(reinitialiser, new LinearLayout.LayoutParams(0, -1, 1));
        convertir.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    gererAction("TABLEAU_CSV_CONVERTIR");
                }
            });
        convertirCSV.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    gererAction("TABLEAU_CSV_DIRECT");
                }
            });
        transposer.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    gererAction("TABLEAU_CSV_TRANSPOSER");
                }
            });
        reinitialiser.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    reinitialiser();
                    if (contenuOutil != null) {afficherPage(contenuOutil);}
                }
            });
    }
    // --- OUTIL : GESTION DES ACTIONS --- //
    @Override
    public boolean gererAction(String action) {
        if (action == null) {return false;}
        actualiserParametres();
        if ("TABLEAU_CSV_CONVERTIR".equals(action)) {
            appliquerResultat(convertir(host.getSelection()));
            return true;
        }
        if ("TABLEAU_CSV_DIRECT".equals(action)) {
            appliquerResultat(convertirEnCSVDirect(host.getSelection()));
            return true;
        }
        if ("TABLEAU_CSV_TRANSPOSER".equals(action)) {
            appliquerResultat(transposer(host.getSelection()));
            return true;
        }
        return false;
    }
    private void appliquerResultat(String resultat) {
        if (resultat == null || resultat.length() == 0) {return;}
        host.remplacerSelection(resultat);
    }
    // --- SAUVEGARDER LES RÉGLAGES CHOISIS DANS LES SPINNERS --- //
    private void enregistrerParametres() {
        int positionSeparateur = choixSeparateur.getSelectedItemPosition();
        if (positionSeparateur == 1) {separateur = ",";}
        else if (positionSeparateur == 2) {separateur = "|";}
        else if (positionSeparateur == 3) {separateur = "\t";}
        else {separateur = ";";}
        int[] largeurs = {0, 40, 60, 80, 100, 120, 150, 200};
        int positionLargeur = choixLargeur.getSelectedItemPosition();
        if (positionLargeur < 0 || positionLargeur >= largeurs.length) {positionLargeur = 0;}
        largeurMax = largeurs[positionLargeur];
        int positionStyle = choixStyle.getSelectedItemPosition();
        if (positionStyle < 0 || positionStyle >= STYLES.length) {positionStyle = 0;}
        style = positionStyle;
        sauvegarder();
    }
    private Button creerBouton(String texte) {
        Button bouton = new Button(contexte);
        bouton.setText(texte);
        bouton.setTextSize(13);
        bouton.setAllCaps(false);
        bouton.setPadding(0, 0, 0, 0);
        bouton.setMinWidth(0);
        bouton.setMaxLines(2);
        bouton.setGravity(Gravity.CENTER);
        return bouton;
    }
    private int dp(int valeur) {
        return (int) (valeur * contexte.getResources().getDisplayMetrics().density);
    }
    // --- OUTIL : NETTOYAGE --- //
    @Override public void nettoyer() {contenuOutil = null;}
    // ================================================================= //
    // ===== LOGIQUE MÉTIER (identique à votre version actuelle) ======= //
    // ================================================================= //
    public void actualiserParametres() {
        separateur = preferences.getString("separateur", ";");
        largeurMax = preferences.getInt("largeur", 120);
        style = preferences.getInt("style", 0);
        verifierParametres();
    }
    private void verifierParametres() {
        if (separateur == null || separateur.length() == 0) {separateur = ";";}
        if (largeurMax < 0) {largeurMax = 120;}
        if (style < 0 || style >= STYLES.length) {style = 0;}
    }
    public String getSeparateur() {return separateur;}
    public int getLargeurMax() {return largeurMax;}
    public int getStyle() {return style;}
    public void setSeparateur(String valeur) {
        if (valeur == null || valeur.length() == 0) {return;}
        separateur = valeur;
        sauvegarder();
    }
    public void setLargeurMax(int valeur) {
        if (valeur < 0) {valeur = 0;}
        largeurMax = valeur;
        sauvegarder();
    }
    public void setStyle(int valeur) {
        if (valeur < 0 || valeur >= STYLES.length) {return;}
        style = valeur;
        sauvegarder();
    }
    public void reinitialiser() {
        separateur = ";";
        largeurMax = 120;
        style = 0;
        sauvegarder();
    }
    private void sauvegarder() {
        preferences.edit()
            .putString("separateur", separateur)
            .putInt("largeur", largeurMax)
            .putInt("style", style)
            .apply();
    }
    // CONVERSION PRINCIPALE
    public String convertir(String texte) {
        if (texte == null || texte.trim().length() == 0) {return "";}
        verifierParametres();
        if (style == 5) {
            String[][] lignes = parserTableauAscii(texte);
            if (lignes.length == 0) {return "";}
            return convertirEnCsv(lignes);
        }
        String[][] lignes = parserCsv(texte, separateur);
        return creerTableauAscii(lignes, largeurMax, style);
    }
    public String convertirEnCSVDirect(String texte) {
        if (texte == null || texte.trim().length() == 0) {return "";}
        verifierParametres();
        String[][] lignes;
        if (estTableauAscii(texte)) {lignes = parserTableauAscii(texte);}
        else {lignes = parserCsv(texte, separateur);}
        if (lignes.length == 0) {return "";}
        return convertirEnCsv(lignes);
    }
    // TRANSPOSITION
    // TRANSPOSITION
    public String transposer(String texte) {
        if (texte == null || texte.trim().length() == 0) {return "";}
        verifierParametres();
        boolean tableauAscii = estTableauAscii(texte);
        boolean formatCSV = !tableauAscii;
        int styleTranspose = style;
        // Détection du style du tableau sélectionné
        if (tableauAscii) {
            if (texte.contains("¤") || texte.contains("¦")) {styleTranspose = 4;}
            else if (texte.contains("'")) {styleTranspose = 3;}
            else if (texte.contains("=")) {styleTranspose = 1;}
            else if (texte.contains(".") && texte.contains(":")) {styleTranspose = 2;}
            else {styleTranspose = 0;}
        }
        // Lecture du tableau
        String[][] lignes;
        if (tableauAscii) {lignes = parserTableauAscii(texte);}
        else {lignes = parserCsv(texte, separateur);}
        if (lignes.length == 0) {return "";}
        // Déterminer le nombre de colonnes
        int nombreColonnes = 0;
        for (int r = 0; r < lignes.length; r++) {
            if (lignes[r] != null &&
                lignes[r].length > nombreColonnes) {
                nombreColonnes = lignes[r].length;
            }
        }
        if (nombreColonnes == 0) {return "";}
        // Créer le tableau transposé
        String[][] transpose =
            new String[nombreColonnes][lignes.length];
        for (int c = 0; c < nombreColonnes; c++) {
            for (int r = 0; r < lignes.length; r++) {
                if (lignes[r] != null &&
                    c < lignes[r].length) {
                    transpose[c][r] = lignes[r][c];
                } else {
                    transpose[c][r] = "";
                }
            }
        }
        // Conserver le format CSV
        if (formatCSV) {return convertirEnCsv(transpose);}
        // Conserver le style du tableau ASCII
        return creerTableauAscii(transpose, largeurMax, styleTranspose);
    }
    // DÉTECTION TABLEAU ASCII
    private boolean estTableauAscii(String texte) {
        String[] lignes = texte.split("\\r?\\n");
        for (int i = 0; i < lignes.length; i++) {
            String ligne = lignes[i].trim();
            if (ligne.startsWith("|") || ligne.startsWith(":") || ligne.startsWith("¦") || ligne.startsWith("¤")) {return true;}
        }
        return false;
    }
    // PARSING CSV
    private String[][] parserCsv(String texte, String separateur) {
        ArrayList<String[]> resultat = new ArrayList<String[]>();
        String[] lignes = texte.split("\\r?\\n", -1);
        for (int r = 0; r < lignes.length; r++) {
            ArrayList<String> cellules = new ArrayList<String>();
            StringBuilder cellule = new StringBuilder();
            boolean entreGuillemets = false;
            int i = 0;
            while (i < lignes[r].length()) {
                char caractere = lignes[r].charAt(i);
                if (caractere == '"') {
                    if (entreGuillemets && i + 1 < lignes[r].length() && lignes[r].charAt(i + 1) == '"') {
                        cellule.append('"');
                        i += 2;
                        continue;
                    }
                    entreGuillemets = !entreGuillemets;
                    i++;
                    continue;
                }
                if (!entreGuillemets && lignes[r].startsWith(separateur, i)) {
                    cellules.add(cellule.toString());
                    cellule.setLength(0);
                    i += separateur.length();
                    continue;
                }
                cellule.append(caractere);
                i++;
            }
            cellules.add(cellule.toString());
            resultat.add(cellules.toArray(new String[cellules.size()]));
        }
        return resultat.toArray(new String[resultat.size()][]);
    }
    // CRÉATION TABLEAU ASCII
    private String creerTableauAscii(String[][] lignes, int maxLargeur, int style) {
        if (lignes == null || lignes.length == 0) {return "";}
        String TL = "+";
        String TM = "+";
        String TR = "+";
        String ML = "+";
        String MM = "+";
        String MR = "+";
        String BL = "+";
        String BM = "+";
        String BR = "+";
        String V = "|";
        String H = "-";
        String H2 = null;
        switch (style) {
            case 1:
                H2 = "=";
                break;
            case 2:
                TL = ".";
                TM = ".";
                TR = ".";
                ML = ":";
                MM = ":";
                MR = ":";
                BL = ":";
                BM = ":";
                BR = ":";
                V = ":";
                H = ".";
                break;
            case 3:
                TL = ".";
                TM = ".";
                TR = ".";
                ML = ":";
                MM = "+";
                MR = ":";
                BL = "'";
                BM = "'";
                BR = "'";
                V = "|";
                H = "-";
                break;
            case 4:
                TL = "¤";
                TM = "¤";
                TR = "¤";
                ML = "¤";
                MM = "¤";
                MR = "¤";
                BL = "¤";
                BM = "¤";
                BR = "¤";
                V = "¦";
                H = "~";
                break;
        }
        int colonnes = 0;
        for (int r = 0; r < lignes.length; r++) {
            if (lignes[r] != null && lignes[r].length > colonnes) {colonnes = lignes[r].length;}
        }
        if (colonnes == 0) {return "";}
        int[] largeurs = new int[colonnes];
        for (int r = 0; r < lignes.length; r++) {
            for (int c = 0; c < colonnes; c++) {
                String cellule = "";
                if (lignes[r] != null && c < lignes[r].length && lignes[r][c] != null) {cellule = lignes[r][c];}
                if (cellule.length() > largeurs[c]) {largeurs[c] = cellule.length();}
            }
        }
        // Réduction de la largeur
        int largeurTotale = 1;
        for (int c = 0; c < colonnes; c++) {largeurTotale += largeurs[c] + 2;}
        if (maxLargeur > 0 && largeurTotale > maxLargeur) {
            int espace = maxLargeur - (2 * colonnes + 1);
            if (espace < colonnes) {espace = colonnes;}
            int somme = 0;
            for (int c = 0; c < colonnes; c++) {somme += largeurs[c];}
            for (int c = 0; c < colonnes; c++) {
                if (somme == 0) {largeurs[c] = 1;}
                else {
                    largeurs[c] = (largeurs[c] * espace) / somme;
                    if (largeurs[c] < 1) {largeurs[c] = 1;}
                }
            }
        }
        StringBuilder sortie = new StringBuilder();
        // Bordure supérieure
        sortie.append(TL);
        for (int c = 0; c < colonnes; c++) {
            String caractere = H2 != null ? H2 : H;
            sortie.append(repeat(caractere, largeurs[c] + 2));
            sortie.append(c < colonnes - 1 ? TM : TR);
        }
        sortie.append("\n");
        // Contenu
        for (int r = 0; r < lignes.length; r++) {
            String[][] cellules = new String[colonnes][];
            int hauteur = 1;
            for (int c = 0; c < colonnes; c++) {
                String valeur = "";
                if (lignes[r] != null && c < lignes[r].length && lignes[r][c] != null) {valeur = lignes[r][c];}
                cellules[c] = wrapText(valeur, largeurs[c]);
                if (cellules[c].length > hauteur) {hauteur = cellules[c].length;}
            }
            for (int h = 0; h < hauteur; h++) {
                sortie.append(V);
                for (int c = 0; c < colonnes; c++) {
                    String valeur = "";
                    if (h < cellules[c].length) {valeur = cellules[c][h];}
                    sortie.append(" ");
                    sortie.append(padRight(valeur, largeurs[c]));
                    sortie.append(" ");
                    sortie.append(V);
                }
                sortie.append("\n");
            }
            // Bordure intermédiaire
            if (r < lignes.length - 1) {
                sortie.append(ML);
                for (int c = 0; c < colonnes; c++) {
                    String caractere = (r == 0 && H2 != null) ? H2 : H;
                    sortie.append(repeat(caractere, largeurs[c] + 2));
                    sortie.append(c < colonnes - 1 ? MM : MR);
                }
                sortie.append("\n");
            }
        }
        // Bordure inférieure
        sortie.append(BL);
        for (int c = 0; c < colonnes; c++) {
            String caractere = (lignes.length == 1 && H2 != null) ? H2 : H;
            sortie.append(repeat(caractere, largeurs[c] + 2));
            sortie.append(c < colonnes - 1 ? BM : BR);
        }
        sortie.append("\n");
        return sortie.toString();
    }
    // PARSER TABLEAU ASCII
    private String[][] parserTableauAscii(String texte) {
        String[] lignes = texte.split("\\r?\\n");
        ArrayList<String[]> rows = new ArrayList<String[]>();
        String[] currentRow = null;
        for (int i = 0; i < lignes.length; i++) {
            String line = lignes[i];
            if (line.length() == 0) {continue;}
            char first = line.charAt(0);
            if (Character.isLetterOrDigit(first)) {continue;}
            // Ligne de bordure
            if (!line.matches(".*[A-Za-z0-9].*")) {
                if (currentRow != null) {
                    rows.add(currentRow);
                    currentRow = null;
                }
                continue;
            }
            // Ligne contenant les cellules
            String[] parts = line.split(Pattern.quote(String.valueOf(first)), -1);
            ArrayList<String> cells = new ArrayList<String>();
            for (int p = 1; p < parts.length - 1; p++) {cells.add(parts[p].trim());}
            if (currentRow == null) {
                currentRow = cells.toArray(new String[cells.size()]);
            } else {
                // Concaténation des lignes coupées
                for (int c = 0; c < cells.size(); c++) {
                    if (!cells.get(c).isEmpty() && c < currentRow.length) {
                        currentRow[c] += " " + cells.get(c);
                    }
                }
            }
        }
        if (currentRow != null) {rows.add(currentRow);}
        return rows.toArray(new String[rows.size()][]);
    }
    // CONVERSION EN CSV
    private String convertirEnCsv(String[][] lignes) {
        ArrayList<String[]> resultat = new ArrayList<String[]>();
        for (String[] row : lignes) {
            if (row == null) {continue;}
            int longueur = row.length;
            // Supprimer les colonnes vides à droite
            while (longueur > 0 && (row[longueur - 1] == null || row[longueur - 1].trim().isEmpty())) {
                longueur--;
            }
            String[] nouvelleLigne = Arrays.copyOf(row, longueur);
            // Supprimer les lignes entièrement vides
            boolean garder = false;
            for (String cellule : nouvelleLigne) {
                if (cellule != null && !cellule.trim().isEmpty()) {
                    garder = true;
                    break;
                }
            }
            if (garder) {resultat.add(nouvelleLigne);}
        }
        StringBuilder csv = new StringBuilder();
        for (int r = 0; r < resultat.size(); r++) {
            if (r > 0) {csv.append("\n");}
            String[] row = resultat.get(r);
            for (int c = 0; c < row.length; c++) {
                if (c > 0) {csv.append(separateur);}
                if (row[c] != null) {csv.append(row[c]);}
            }
        }
        return csv.toString();
    }
    // OUTILS DE FORMATAGE
    private String repeat(String texte, int nombre) {
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < nombre; i++) {resultat.append(texte);}
        return resultat.toString();
    }
    private String padRight(String texte, int largeur) {
        StringBuilder resultat = new StringBuilder(texte);
        while (resultat.length() < largeur) {resultat.append(" ");}
        return resultat.toString();
    }
    private String[] wrapText(String texte, int largeur) {
        if (texte == null || texte.length() == 0) {return new String[]{""};}
        if (largeur < 1) {largeur = 1;}
        String[] mots = texte.split(" ", -1);
        ArrayList<String> lignes = new ArrayList<String>();
        StringBuilder courant = new StringBuilder();
        for (int i = 0; i < mots.length; i++) {
            String mot = mots[i];
            if (mot.length() > largeur) {
                if (courant.length() > 0) {
                    lignes.add(courant.toString());
                    courant.setLength(0);
                }
                int debut = 0;
                while (debut < mot.length()) {
                    int fin = debut + largeur;
                    if (fin > mot.length()) {fin = mot.length();}
                    String morceau = mot.substring(debut, fin);
                    debut = fin;
                    if (debut < mot.length()) {lignes.add(morceau);}
                    else {courant.append(morceau);}
                }
                continue;
            }
            if (courant.length() == 0) {
                courant.append(mot);
            } else if (courant.length() + 1 + mot.length() <= largeur) {
                courant.append(" ");
                courant.append(mot);
            } else {
                lignes.add(courant.toString());
                courant.setLength(0);
                courant.append(mot);
            }
        }
        if (courant.length() > 0 || lignes.size() == 0) {lignes.add(courant.toString());}
        return lignes.toArray(new String[lignes.size()]);
    }
}

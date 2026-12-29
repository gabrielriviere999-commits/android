package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Spinner;
import android.widget.ScrollView;
import android.widget.ArrayAdapter;
public class TableauCsv {
    public static void ouvrir(final Activity activite, final EditText zoneTexte) {
        if (zoneTexte == null) return;
        final SharedPreferences preferences = activite.getSharedPreferences("preferences_tableau_csv", Activity.MODE_PRIVATE);
        String separateurDefaut = preferences.getString("separateur", ";");
        final int largeurDefaut = preferences.getInt("largeur", 120);
        int styleDefaut = preferences.getInt("style", 0);
        if (styleDefaut < 0 || styleDefaut > 5) {
            styleDefaut = 0;
        }
        final int debut = Math.min(zoneTexte.getSelectionStart(), zoneTexte.getSelectionEnd());
        final int fin = Math.max(zoneTexte.getSelectionStart(), zoneTexte.getSelectionEnd());
        if (debut < 0 || fin <= debut) {
            Toast.makeText(activite, "Sélectionne d'abord le texte à convertir", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout layout = new LinearLayout(activite);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25, 15, 25, 10);
        final ScrollView scroll = new ScrollView(activite);
        scroll.setFillViewport(true);
        scroll.addView(layout);
        TextView titreSep = new TextView(activite);
        titreSep.setText("Séparateur :");
        final EditText champSep = new EditText(activite);
        champSep.setSingleLine(true);
        champSep.setText(separateurDefaut);
        champSep.setHint("Exemple : ;");
        TextView titreLargeur = new TextView(activite);
        titreLargeur.setText("Largeur maximale :");
        final EditText champLargeur = new EditText(activite);
        champLargeur.setSingleLine(true);
        champLargeur.setInputType(InputType.TYPE_CLASS_NUMBER);
        champLargeur.setText(String.valueOf(largeurDefaut));
        champLargeur.setHint("Exemple : 120");
        TextView titreStyle = new TextView(activite);
        titreStyle.setText("Style du tableau :");
        final Spinner spinnerStyle = new Spinner(activite);
        final android.widget.Button boutonTransposer = new android.widget.Button(activite);
        boutonTransposer.setText("Échanger lignes / colonnes");
        String[] styles = {
            "Classique +-|",
            "Classique (en-tête)",
            "Pointillé .:",
            "Arrondi .-|:+'",
            "Ondulé ¤~¦",
            "CSV"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(activite, android.R.layout.simple_spinner_item, styles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStyle.setAdapter(adapter);
        spinnerStyle.setSelection(styleDefaut);
        layout.addView(titreSep);
        layout.addView(champSep);
        layout.addView(titreLargeur);
        layout.addView(champLargeur);
        layout.addView(titreStyle);
        layout.addView(spinnerStyle);
        layout.addView(boutonTransposer);
        final AlertDialog dialogue = new AlertDialog.Builder(activite)
            .setTitle("Tableau CSV")
            .setView(scroll)
            .setNegativeButton("Fermer", null)
            .setNeutralButton("En CSV", null)
            .setPositiveButton("En tableau", null)
            .create();
        // Enregistrer préférences
        dialogue.setOnDismissListener(
            new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    String separateur = champSep.getText().toString();
                    if (separateur.isEmpty()) {return;}
                    String valeurLargeur = champLargeur.getText().toString().trim();
                    int largeur = largeurDefaut;
                    if (!valeurLargeur.isEmpty()) {
                        try {
                            largeur = Integer.parseInt(valeurLargeur);
                        } catch (Exception e) {largeur = 120;}
                    }
                    int style = spinnerStyle.getSelectedItemPosition();
                    enregistrerPreferences(preferences, separateur, largeur, style);
                }
            }
        );
        boutonTransposer.setOnClickListener(
            new android.view.View.OnClickListener() {
                @Override
                public void onClick(android.view.View v) {
                    String selection = zoneTexte.getText().subSequence(debut, fin).toString();
                    String separateur = champSep.getText().toString();
                    if (separateur.isEmpty()) {
                        Toast.makeText(activite, "Le séparateur est vide", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String resultat = transposerTableau(
                        selection,
                        separateur,
                        largeurDefaut,
                        spinnerStyle.getSelectedItemPosition()
                    );
                    if (resultat.isEmpty()) {
                        Toast.makeText(activite, "Impossible de transposer le tableau", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    zoneTexte.getText().replace(debut, fin, resultat);
                    zoneTexte.setSelection(debut + resultat.length());
                    zoneTexte.requestFocus();
                    dialogue.dismiss();
                }
            }
        );
        dialogue.setOnShowListener(new DialogInterface.OnShowListener() {
                @Override
                public void onShow(DialogInterface dialog) {
                    // Bouton EN TABLEAU
                    dialogue.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(new android.view.View.OnClickListener() {
                            @Override
                            public void onClick(android.view.View v) {
                                String separateur = champSep.getText().toString();
                                if (separateur.isEmpty()) {
                                    Toast.makeText(activite, "Le séparateur est vide", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                String valeurLargeur = champLargeur.getText().toString().trim();
                                int largeur = 0;
                                if (!valeurLargeur.isEmpty()) {
                                    try {largeur = Integer.parseInt(valeurLargeur);}
                                    catch (Exception e) {largeur = 120;}
                                }
                                int style = spinnerStyle.getSelectedItemPosition();
                                String selection = zoneTexte.getText().subSequence(debut, fin).toString();
                                String resultat = convertir(selection, separateur, largeur, style);
                                if (style == 5 && resultat.length() == 0) {
                                    Toast.makeText(activite, "Aucune donnée exploitable dans le tableau.", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                zoneTexte.getText().replace(debut, fin, resultat);
                                zoneTexte.setSelection(debut + resultat.length());
                                zoneTexte.requestFocus();
                                dialogue.dismiss();
                            }
                        });
                    // Bouton EN CSV
                    dialogue.getButton(AlertDialog.BUTTON_NEUTRAL)
                        .setOnClickListener(new android.view.View.OnClickListener() {
                            @Override
                            public void onClick(android.view.View v) {
                                String separateur = champSep.getText().toString();
                                if (separateur.isEmpty()) {
                                    Toast.makeText(activite, "Le séparateur est vide", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                String selection = zoneTexte.getText().subSequence(debut, fin).toString();
                                String[][] rows = parserTableauAscii(selection);
                                String resultat = convertirEnCsv(rows, separateur);
                                if (resultat.length() == 0) {
                                    Toast.makeText(activite, "Aucune donnée exploitable dans le tableau.", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                zoneTexte.getText().replace(debut, fin, resultat);
                                zoneTexte.setSelection(debut + resultat.length());
                                zoneTexte.requestFocus();
                                dialogue.dismiss();
                            }
                        });
                }
            });
        dialogue.show();
    }
    private static void enregistrerPreferences(SharedPreferences preferences, String separateur, int largeur, int style) {
        preferences.edit()
            .putString("separateur", separateur)
            .putInt("largeur", largeur)
            .putInt("style", style)
            .apply();
    }
    // Conversion directe en tableau avec le style enregistré
    public static void convertirDirectementEnTableau(Activity activite, EditText zoneTexte) {
        convertirDirectement(activite, zoneTexte, -1, "Tableau créé !");
    }
    // Conversion directe en CSV
    public static void convertirDirectementEnCsv(Activity activite, EditText zoneTexte) {
        convertirDirectement(activite, zoneTexte, 5, "CSV créé !");
    }
    // Méthode commune pour la conversion directe
    private static void convertirDirectement(Activity activite, EditText zoneTexte, int styleForce, String message) {
        if (zoneTexte == null) return;
        int debut = Math.min(zoneTexte.getSelectionStart(), zoneTexte.getSelectionEnd());
        int fin = Math.max(zoneTexte.getSelectionStart(), zoneTexte.getSelectionEnd());
        if (debut < 0 || fin <= debut) {
            Toast.makeText(activite, "Sélectionne d'abord le texte à convertir", Toast.LENGTH_SHORT).show();
            return;
        }
        SharedPreferences preferences = activite.getSharedPreferences("preferences_tableau_csv", Activity.MODE_PRIVATE);
        String separateur = preferences.getString("separateur", ";");
        int largeur = preferences.getInt("largeur", 120);
        int style = (styleForce == -1) ? preferences.getInt("style", 0) : styleForce;
        String selection = zoneTexte.getText().subSequence(debut, fin).toString();
        String resultat = convertir(selection, separateur, largeur, style);
        if (style == 5 && resultat.length() == 0) {
            Toast.makeText(activite, "Aucune donnée exploitable dans le tableau.", Toast.LENGTH_SHORT).show();
            return;
        }
        zoneTexte.getText().replace(debut, fin, resultat);
        zoneTexte.setSelection(debut + resultat.length());
        zoneTexte.requestFocus();
        Toast.makeText(activite, message, Toast.LENGTH_SHORT).show();
    }
    private static String convertir(String texte, String separateur, int largeur, int style) {
        if (style == 5) {
            String[][] rows = parserTableauAscii(texte);
            return convertirEnCsv(rows, separateur);
        }
        String[] lignes = texte.split("\\r?\\n", -1);
        String[][] rows = new String[lignes.length][];
        for (int i = 0; i < lignes.length; i++) {
            rows[i] = lignes[i].split(java.util.regex.Pattern.quote(separateur), -1);
        }
        return asciiTable(rows, largeur, style);
    }
    private static String transposerTableau(String texte, String separateur, int largeur, int style) {
        String[] lignes = texte.split("\\r?\\n");
        boolean ascii = false;
        int styleOriginal = 0;
        for (int i = 0; i < lignes.length; i++) {
            String s = lignes[i].trim();
            if (s.startsWith("|") || s.startsWith(":") || s.startsWith("¦") || s.startsWith("¤")) {
                ascii = true;
                break;
            }
        }
        if (ascii) {
            if (texte.contains("¤") || texte.contains("¦")) {styleOriginal = 4;}
            else if (texte.contains("'")) {styleOriginal = 3;}
            else if (texte.contains("=")) {styleOriginal = 1;}
            else if (texte.contains(".") && texte.contains(":")) {styleOriginal = 2;}
        }
        String[][] rows;
        if (ascii) {
            rows = parserTableauAscii(texte);
        } else {
            rows = new String[lignes.length][];
            for (int i = 0; i < lignes.length; i++) {
                rows[i] = lignes[i].split(java.util.regex.Pattern.quote(separateur), -1);
            }
        }
        int colonnes = 0;
        for (int i = 0; i < rows.length; i++) {
            if (rows[i] != null && rows[i].length > colonnes) {colonnes = rows[i].length;}
        }
        String[][] transpose = new String[colonnes][rows.length];
        for (int c = 0; c < colonnes; c++) {
            for (int r = 0; r < rows.length; r++) {
                transpose[c][r] = (rows[r] != null && c < rows[r].length) ? rows[r][c] : "";
            }
        }
        if (ascii) {return asciiTable(transpose, largeur, styleOriginal);}
        return convertirEnCsv(transpose, separateur);
    }
    private static String asciiTable(String[][] rows, int MAX_TABLE_WIDTH, int style) {
        if (rows == null || rows.length == 0) return "";
        // Caractères du style
        String TL = "+", TM = "+", TR = "+";
        String ML = "+", MM = "+", MR = "+";
        String BL = "+", BM = "+", BR = "+";
        String V = "|", H = "-", H2 = null;
        switch (style) {
                // Classic
            case 0:
                break;
                // Classic avec en-tête
            case 1:
                H2 = "=";
                break;
                // Pointillé
            case 2:
                TL = "."; TM = "."; TR = ".";
                ML = ":"; MM = ":"; MR = ":";
                BL = ":"; BM = ":"; BR = ":";
                V = ":";
                H = ".";
                break;
                // Arrondi
            case 3:
                TL = "."; TM = "."; TR = ".";
                ML = ":"; MM = "+"; MR = ":";
                BL = "'"; BM = "'"; BR = "'";
                V = "|";
                H = "-";
                break;
                // Ondulé
            case 4:
                TL = "¤"; TM = "¤"; TR = "¤";
                ML = "¤"; MM = "¤"; MR = "¤";
                BL = "¤"; BM = "¤"; BR = "¤";
                V = "¦";
                H = "~";
                break;
        }
        // Nombre de colonnes
        int colCount = 0;
        for (int i = 0; i < rows.length; i++) {
            if (rows[i] != null && rows[i].length > colCount) {
                colCount = rows[i].length;
            }
        }
        if (colCount == 0) return "";
        // Largeurs naturelles
        int[] widths = new int[colCount];
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < colCount; c++) {
                String cell = "";
                if (rows[r] != null &&
                    c < rows[r].length &&
                    rows[r][c] != null) {
                    cell = rows[r][c];
                }
                if (cell.length() > widths[c]) {
                    widths[c] = cell.length();
                }
            }
        }
        // Largeur totale
        int totalWidth = 1;
        for (int c = 0; c < colCount; c++) {
            totalWidth += widths[c] + 2;
        }
        // Réduction proportionnelle
        if (MAX_TABLE_WIDTH > 0 && totalWidth > MAX_TABLE_WIDTH) {
            int espace = MAX_TABLE_WIDTH - (2 * colCount + 1);
            if (espace < colCount) espace = colCount;
            int sum = 0;
            for (int i = 0; i < widths.length; i++) {
                sum += widths[i];
            }
            for (int i = 0; i < widths.length; i++) {
                if (sum == 0) {
                    widths[i] = 1;
                } else {
                    widths[i] = (widths[i] * espace) / sum;
                    if (widths[i] < 1) widths[i] = 1;
                }
            }
        }
        // Bordure supérieure
        String out = TL;
        for (int c = 0; c < colCount; c++) {
            String borderChar = (H2 != null) ? H2 : H;
            out += repeat(borderChar, widths[c] + 2);
            out += (c < colCount - 1) ? TM : TR;
        }
        out += "\n";
        // Lignes du tableau
        for (int r = 0; r < rows.length; r++) {
            String[][] wrapped = new String[colCount][];
            int maxHeight = 1;
            for (int c = 0; c < colCount; c++) {
                String cell = "";
                if (rows[r] != null &&
                    c < rows[r].length &&
                    rows[r][c] != null) {
                    cell = rows[r][c];
                }
                wrapped[c] = wrapText(cell, widths[c]);
                if (wrapped[c].length > maxHeight) {
                    maxHeight = wrapped[c].length;
                }
            }
            for (int h = 0; h < maxHeight; h++) {
                String line = V;
                for (int c = 0; c < colCount; c++) {
                    String txt = "";
                    if (h < wrapped[c].length) {
                        txt = wrapped[c][h];
                    }
                    line += " " + padRight(txt, widths[c]) + " " + V;
                }
                out += line + "\n";
            }
            // Bordure intermédiaire
            if (r < rows.length - 1) {
                String mid = ML;
                for (int c = 0; c < colCount; c++) {
                    String borderChar =
                        (r == 0 && H2 != null) ? H2 : H;
                    mid += repeat(borderChar, widths[c] + 2);
                    mid += (c < colCount - 1) ? MM : MR;
                }
                out += mid + "\n";
            }
        }
        // Bordure inférieure
        String bot = BL;
        for (int c = 0; c < colCount; c++) {
            String borderChar =
                (rows.length == 1 && H2 != null) ? H2 : H;
            bot += repeat(borderChar, widths[c] + 2);
            bot += (c < colCount - 1) ? BM : BR;
        }
        out += bot + "\n";
        return out;
    }
    private static String repeat(String s, int n) {
        String out = "";
        for (int i = 0; i < n; i++) out += s;
        return out;
    }
    private static String padRight(String s, int n) {
        while (s.length() < n) s += " ";
        return s;
    }
    private static String[] wrapText(String s, int max) {
        if (s == null || s.length() == 0) {
            return new String[]{""};
        }
        String[] words = s.split(" ");
        java.util.ArrayList<String> lines = new java.util.ArrayList<String>();
        String current = "";
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            // --- Mot trop long : découpe par caractères ---
            if (w.length() > max) {
                // Si la ligne actuelle contient quelque chose → on la pousse
                if (current.length() > 0) {
                    lines.add(current);
                    current = "";
                }
                int start = 0;
                while (start < w.length()) {
                    int end = start + max;
                    if (end > w.length()) end = w.length();
                    String chunk = w.substring(start, end);
                    start += max;
                    // La dernière tranche devient la ligne courante
                    if (start >= w.length()) {
                        current = chunk;
                    } else {
                        lines.add(chunk);
                    }
                }
                continue;
            }
            // --- Mot normal ---
            if (current.length() == 0) {
                current = w;
            } else if (current.length() + 1 + w.length() <= max) {
                current = current + " " + w;
            } else {
                lines.add(current);
                current = w;
            }
        }
        if (current.length() > 0) {
            lines.add(current);
        }
        return lines.toArray(new String[lines.size()]);
    }
    private static String[][] parserTableauAscii(String texte) {
        String[] lignes = texte.split("\\r?\\n");
        java.util.ArrayList<String[]> rows = new java.util.ArrayList<String[]>();
        String[] currentRow = null;
        for (int i = 0; i < lignes.length; i++) {
            String line = lignes[i];
            if (line.length() == 0) continue;
            char first = line.charAt(0);
            if (Character.isLetterOrDigit(first)) continue;
            // Ligne de bordure
            if (!line.matches(".*[A-Za-z0-9].*")) {
                if (currentRow != null) {
                    rows.add(currentRow);
                    currentRow = null;
                }
                continue;
            }
            // Ligne contenant les cellules
            String[] parts = line.split(java.util.regex.Pattern.quote(String.valueOf(first)), -1);
            java.util.ArrayList<String> cells = new java.util.ArrayList<String>();
            for (int p = 1; p < parts.length - 1; p++) {
                cells.add(parts[p].trim());
            }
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
        if (currentRow != null) {
            rows.add(currentRow);
        }
        return rows.toArray(new String[rows.size()][]);
    }
    private static String convertirEnCsv(String[][] rows, String separateur) {
        java.util.ArrayList<String[]> resultat = new java.util.ArrayList<String[]>();
        for (String[] row : rows) {
            int longueur = row.length;
            // Supprimer les colonnes vides à droite
            while (longueur > 0 && row[longueur - 1].trim().isEmpty()) {
                longueur--;
            }
            String[] nouvelleLigne = java.util.Arrays.copyOf(row, longueur);
            // Supprimer les lignes entièrement vides
            boolean garder = false;
            for (String cellule : nouvelleLigne) {
                if (!cellule.trim().isEmpty()) {
                    garder = true;
                    break;
                }
            }
            if (garder) {
                resultat.add(nouvelleLigne);
            }
        }
        StringBuilder csv = new StringBuilder();
        for (int r = 0; r < resultat.size(); r++) {
            if (r > 0) csv.append("\n");
            String[] row = resultat.get(r);
            for (int c = 0; c < row.length; c++) {
                if (c > 0) csv.append(separateur);
                csv.append(row[c]);
            }
        }
        return csv.toString();
    }
}

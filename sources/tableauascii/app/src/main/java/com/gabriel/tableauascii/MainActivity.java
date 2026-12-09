package com.gabriel.tableauascii;
import android.app.Activity;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import android.content.SharedPreferences;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;
public class MainActivity extends Activity {
    private EditText input, sep, maxwidth;
    private TextView output;
    private Button convert, convertClipboard;
    private Button copy, clear, reset, paste;
    private Button transpose;
    private Spinner spinnerStyle;
    private SharedPreferences prefs;
    private final String[] styles = {
        "Classique +-|",
        "Classique (en-tête)",
        "Pointillé .:",
        "Arrondi .-|:+'",
        "Ondulé ¤~¦",
        "CSV"
    };
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        // Fond semi-transparent
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.parseColor("#AA000000")));
        // Dimensions de la fenêtre
        DisplayMetrics dm = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(dm);
        getWindow().setLayout((int) (dm.widthPixels * 0.90), (int) (dm.heightPixels * 0.80));
        // Récupération des éléments
        input = (EditText) findViewById(R.id.input);
        sep = (EditText) findViewById(R.id.sep);
        maxwidth = (EditText) findViewById(R.id.maxwidth);
        output = (TextView) findViewById(R.id.output);
        convert = (Button) findViewById(R.id.convert);
        convertClipboard = (Button) findViewById(R.id.convertClipboard);
        copy = (Button) findViewById(R.id.copy);
        clear = (Button) findViewById(R.id.clear);
        reset = (Button) findViewById(R.id.reset);
        paste = (Button) findViewById(R.id.paste);
        transpose = (Button) findViewById(R.id.transpose);
        spinnerStyle = (Spinner) findViewById(R.id.spinnerStyle);
        // Défilement
        input.setHorizontallyScrolling(true);
        input.setHorizontalScrollBarEnabled(true);
        input.setVerticalScrollBarEnabled(true);
        output.setHorizontallyScrolling(true);
        output.setHorizontalScrollBarEnabled(true);
        output.setVerticalScrollBarEnabled(true);
        // Préférences
        prefs = getSharedPreferences("ascii_table", MODE_PRIVATE);
        input.setText(prefs.getString("input", ""));
        sep.setText(prefs.getString("sep", ";"));
        maxwidth.setText(prefs.getString("maxwidth", "120"));
        output.setText(prefs.getString("output", ""));
        // Spinner
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, styles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStyle.setAdapter(adapter);
        int styleSaved = prefs.getInt("style", 0);
        if (styleSaved < 0 || styleSaved >= styles.length) {styleSaved = 0;}
        spinnerStyle.setSelection(styleSaved);
        // Convertir
        convert.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {convertirTexte();}
			});
        // Convertir presse-papiers
        convertClipboard.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {convertirPressePapiers();}
			});
        // Copier
        copy.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
					if (cm != null) {
						cm.setPrimaryClip(ClipData.newPlainText("Tableau ASCII", output.getText().toString()));
						Toast.makeText(MainActivity.this, "Résultat copié", Toast.LENGTH_SHORT).show();
					}
				}
			});
        // Effacer tout
        clear.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					input.setText("");
					output.setText("");
				}
			});
        // Valeurs par défaut
        reset.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					sep.setText(";");
					maxwidth.setText("120");
					spinnerStyle.setSelection(0);
					Toast.makeText(MainActivity.this, "Valeurs par défaut restaurées", Toast.LENGTH_SHORT).show();
				}
			});
        // Coller
        paste.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {collerDansInput();}
			});
        // Échanger lignes / colonnes
        transpose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {transposerTexte();}
            });
    }
    // --- PARAMÈTRES --- //
    private int obtenirLargeur() {
		String valeurLargeur = maxwidth.getText().toString().trim();
		if (valeurLargeur.isEmpty()) {return 0;}
		int largeur;
		try {largeur = Integer.parseInt(valeurLargeur);
		} catch (Exception e) {largeur = 120;}
		return largeur;
	}
    private String obtenirSeparateur() {return sep.getText().toString();}
    private int obtenirStyle() {return spinnerStyle.getSelectedItemPosition();}
    // --- CONVERSION NORMALE --- //
    private void transposerTexte() {
        String texte = input.getText().toString();
        if (texte.trim().isEmpty()) {
            Toast.makeText(this, "Aucune donnée à transposer", Toast.LENGTH_SHORT).show();
            return;
        }
        String separateur = obtenirSeparateur();
        if (separateur.isEmpty()) {
            Toast.makeText(this, "Le séparateur est vide", Toast.LENGTH_SHORT).show();
            return;
        }
        int style = obtenirStyle();
        int largeur = obtenirLargeur();
        String resultat = transposerTableau(texte, separateur, largeur, style);
        if (resultat.isEmpty()) {
            Toast.makeText(this, "Impossible de transposer le tableau", Toast.LENGTH_SHORT).show();
            return;
        }
        output.setText(resultat);
        Toast.makeText(this, "Lignes et colonnes échangées", Toast.LENGTH_SHORT).show();
    }
    private String transposerTableau(String texte, String separateur, int largeur, int style) {
        String[] lignes = texte.split("\\r?\\n");
        boolean ascii = false;
        int styleOriginal = 0;
        // Détecter le tableau ASCII
        for (int i = 0; i < lignes.length; i++) {
            String s = lignes[i].trim();
            if (s.startsWith("|") || s.startsWith(":") || s.startsWith("¦") || s.startsWith("¤")) {
                ascii = true;
                break;
            }
        }
        // Retrouver le style d'origine
        if (ascii) {
            if (texte.contains("¤") || texte.contains("¦")) {styleOriginal = 4;}
            else if (texte.contains("'")) {styleOriginal = 3;}
            else if (texte.contains("=")) {styleOriginal = 1;}
            else if (texte.contains(".") && texte.contains(":")) {styleOriginal = 2;}
        }
        // Lire les cellules
        String[][] rows;
        if (ascii) {
            rows = parserTableauAscii(texte);
        } else {
            rows = new String[lignes.length][];
            for (int i = 0; i < lignes.length; i++) {
                rows[i] = lignes[i].split(Pattern.quote(separateur), -1);
            }
        }
        if (rows.length == 0) return "";
        // Nombre de colonnes
        int colonnes = 0;
        for (int i = 0; i < rows.length; i++) {
            if (rows[i] != null && rows[i].length > colonnes) {colonnes = rows[i].length;}
        }
        if (colonnes == 0) return "";
        // Transposer
        String[][] transpose = new String[colonnes][rows.length];
        for (int c = 0; c < colonnes; c++) {
            for (int r = 0; r < rows.length; r++) {
                transpose[c][r] = (rows[r] != null && c < rows[r].length) ? rows[r][c] : "";
            }
        }
        // Conserver le format d'origine
        if (ascii) {return asciiTable(transpose, largeur, styleOriginal);}
        return convertirEnCsv(transpose, separateur);
    }
    private void convertirTexte() {
        String texte = input.getText().toString();
        if (texte.trim().isEmpty()) {
            Toast.makeText(this, "Aucune donnée à convertir", Toast.LENGTH_SHORT).show();
            return;
        }
        String separateur = obtenirSeparateur();
        if (separateur.isEmpty()) {
            Toast.makeText(this, "Le séparateur est vide", Toast.LENGTH_SHORT).show();
            return;
        }
        String resultat = convertir(texte, separateur, obtenirLargeur(), obtenirStyle());
        output.setText(resultat);
    }
    // --- CONVERSION DU PRESSE-PAPIERS
    // Ne modifie pas les champs input et output --- //
    private void convertirPressePapiers() {
        ClipboardManager cm =
            (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) {
            Toast.makeText(this, "Presse-papiers vide", Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence contenu = cm.getPrimaryClip()
            .getItemAt(0)
            .coerceToText(this);
        if (contenu == null || contenu.toString().trim().isEmpty()) {
            Toast.makeText(this, "Presse-papiers vide", Toast.LENGTH_SHORT).show();
            return;
        }
        String separateur = obtenirSeparateur();
        if (separateur.isEmpty()) {
            Toast.makeText(this, "Le séparateur est vide", Toast.LENGTH_SHORT).show();
            return;
        }
        String resultat = convertir(contenu.toString(), separateur, obtenirLargeur(), obtenirStyle());
        // On remplace uniquement le presse-papiers
        cm.setPrimaryClip(ClipData.newPlainText("Tableau ASCII", resultat));
        Toast.makeText(this, "Presse-papiers converti", Toast.LENGTH_SHORT).show();
    }
    // --- MÉTHODE PRINCIPALE DE CONVERSION --- //
    private String convertir(String texte, String separateur, int largeur, int style) {
        // STYLE CSV : tableau ASCII vers CSV
        if (style == 5) {
            String[][] rows = parserTableauAscii(texte);
            if (rows.length == 0) {
                return "Aucune donnée à convertir en CSV.";
            }
            return convertirEnCsv(rows, separateur);
        }
        // STYLES 0 À 4 : texte séparé vers tableau ASCII
        String[] lignes = texte.split("\\r?\\n", -1);
        String[][] rows = new String[lignes.length][];
        for (int i = 0; i < lignes.length; i++) {
            rows[i] = lignes[i].split(Pattern.quote(separateur), -1);
        }
        return asciiTable(rows, largeur, style);
    }
    // --- CRÉATION DU TABLEAU ASCII --- //
    private String asciiTable(
        String[][] rows,
        int MAX_TABLE_WIDTH,
        int style
    ) {
        if (rows == null || rows.length == 0) {
            return "";
        }
        // Caractères du style
        String TL = "+", TM = "+", TR = "+";
        String ML = "+", MM = "+", MR = "+";
        String BL = "+", BM = "+", BR = "+";
        String V = "|", H = "-", H2 = null;
        switch (style) {
            case 0:
                // Classique
                break;
            case 1:
                // Classique avec en-tête
                H2 = "=";
                break;
            case 2:
                // Pointillé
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
                // Arrondi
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
                // Ondulé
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
        // Nombre de colonnes
        int colCount = 0;
        for (int i = 0; i < rows.length; i++) {
            if (rows[i] != null && rows[i].length > colCount) {
                colCount = rows[i].length;
            }
        }
        if (colCount == 0) {
            return "";
        }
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
            if (espace < colCount) {
                espace = colCount;
            }
            int sum = 0;
            for (int i = 0; i < widths.length; i++) {
                sum += widths[i];
            }
            for (int i = 0; i < widths.length; i++) {
                if (sum == 0) {
                    widths[i] = 1;
                } else {
                    widths[i] = (widths[i] * espace) / sum;
                    if (widths[i] < 1) {
                        widths[i] = 1;
                    }
                }
            }
        }
        StringBuilder out = new StringBuilder();
        // Bordure supérieure
        out.append(TL);
        for (int c = 0; c < colCount; c++) {
            String borderChar = (H2 != null) ? H2 : H;
            out.append(repeat(borderChar, widths[c] + 2));
            out.append(c < colCount - 1 ? TM : TR);
        }
        out.append("\n");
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
                StringBuilder line = new StringBuilder();
                line.append(V);
                for (int c = 0; c < colCount; c++) {
                    String txt = "";
                    if (h < wrapped[c].length) {
                        txt = wrapped[c][h];
                    }
                    line.append(" ");
                    line.append(padRight(txt, widths[c]));
                    line.append(" ");
                    line.append(V);
                }
                out.append(line).append("\n");
            }
            // Bordure intermédiaire
            if (r < rows.length - 1) {
                StringBuilder mid = new StringBuilder();
                mid.append(ML);
                for (int c = 0; c < colCount; c++) {
                    String borderChar = (r == 0 && H2 != null) ? H2 : H;
                    mid.append(repeat(borderChar, widths[c] + 2));
                    mid.append(c < colCount - 1 ? MM : MR);
                }
                out.append(mid).append("\n");
            }
        }
        // Bordure inférieure
        StringBuilder bot = new StringBuilder();
        bot.append(BL);
        for (int c = 0; c < colCount; c++) {
            String borderChar = (rows.length == 1 && H2 != null) ? H2 : H;
            bot.append(repeat(borderChar, widths[c] + 2));
            bot.append(c < colCount - 1 ? BM : BR);
        }
        out.append(bot).append("\n");
        return out.toString();
    }
    // --- PARSER TABLEAU ASCII
    // Tableau ASCII vers cellules --- //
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
			java.util.ArrayList<String> cells =	new java.util.ArrayList<String>();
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
    // --- CONVERSION DES CELLULES EN CSV --- //
    private String convertirEnCsv(
        String[][] rows,
        String separateur
    ) {
        ArrayList<String[]> resultat =
            new ArrayList<String[]>();
        for (String[] row : rows) {
            int longueur = row.length;
            // Supprimer les colonnes vides à droite
            while (longueur > 0 &&
                   row[longueur - 1].trim().isEmpty()) {
                longueur--;
            }
            String[] nouvelleLigne =
                Arrays.copyOf(row, longueur);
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
    // --- RÉPÉTITION --- //
    private String repeat(String s, int n) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n; i++) {
            out.append(s);
        }
        return out.toString();
    }
    // --- ALIGNEMENT --- //
    private String padRight(String s, int n) {
        StringBuilder out = new StringBuilder(s);
        while (out.length() < n) {
            out.append(" ");
        }
        return out.toString();
    }
    // --- RETOUR À LA LIGNE --- //
    private String[] wrapText(String s, int max) {
        if (s == null || s.length() == 0) {
            return new String[]{""};
        }
        String[] words = s.split(" ");
        ArrayList<String> lines =
            new ArrayList<String>();
        String current = "";
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            // Mot trop long
            if (w.length() > max) {
                if (current.length() > 0) {
                    lines.add(current);
                    current = "";
                }
                int start = 0;
                while (start < w.length()) {
                    int end = start + max;
                    if (end > w.length()) {
                        end = w.length();
                    }
                    String chunk = w.substring(start, end);
                    start += max;
                    if (start >= w.length()) {
                        current = chunk;
                    } else {
                        lines.add(chunk);
                    }
                }
                continue;
            }
            // Mot normal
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
    // --- COLLER DANS LE CHAMP DU HAUT --- //
    private void collerDansInput() {
        ClipboardManager cm =
            (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) {
            Toast.makeText(this, "Presse-papiers vide", Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence contenu = cm.getPrimaryClip()
            .getItemAt(0)
            .coerceToText(this);
        if (contenu == null) {
            return;
        }
        int debut = input.getSelectionStart();
        int fin = input.getSelectionEnd();
        if (debut < 0) {
            debut = input.length();
        }
        if (fin < 0) {
            fin = debut;
        }
        if (debut > fin) {
            int temp = debut;
            debut = fin;
            fin = temp;
        }
        input.getText().replace(debut, fin, contenu);
        input.requestFocus();
    }
    // --- SAUVEGARDE --- //
    @Override
    protected void onPause() {
        super.onPause();
        if (prefs != null) {
            prefs.edit()
                .putString("input", input.getText().toString())
                .putString("sep", sep.getText().toString())
                .putString("maxwidth", maxwidth.getText().toString())
                .putString("output", output.getText().toString())
                .putInt("style", spinnerStyle.getSelectedItemPosition())
                .apply();
        }
    }
}

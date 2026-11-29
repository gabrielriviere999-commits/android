package com.gabriel.tableauascii;
import android.app.Activity;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.content.SharedPreferences;
import android.content.ClipboardManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
public class MainActivity extends Activity {
    EditText input, sep, maxwidth;
    TextView output;
    Button convert, copy, clear, reset, paste;
    SharedPreferences prefs;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        // Fond global semi-transparent (50%)
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.parseColor("#80000000")));
        // Popup resize
        DisplayMetrics dm = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(dm);
        getWindow().setLayout((int)(dm.widthPixels * 0.90), (int)(dm.heightPixels * 0.80));
        // Views
        input = (EditText)findViewById(R.id.input);
        sep = (EditText)findViewById(R.id.sep);
        maxwidth = (EditText)findViewById(R.id.maxwidth);
        output = (TextView)findViewById(R.id.output);
        convert = (Button)findViewById(R.id.convert);
        copy = (Button)findViewById(R.id.copy);
        clear = (Button)findViewById(R.id.clear);
        reset = (Button)findViewById(R.id.reset);
        paste = (Button)findViewById(R.id.paste);
        // Scroll horizontal + vertical + anti-wrap
        input.setHorizontallyScrolling(true);
        input.setHorizontalScrollBarEnabled(true);
        input.setVerticalScrollBarEnabled(true);
        output.setHorizontallyScrolling(true);
        output.setHorizontalScrollBarEnabled(true);
        output.setVerticalScrollBarEnabled(true);
        // Preferences
        prefs = getSharedPreferences("ascii_table", MODE_PRIVATE);
        input.setText(prefs.getString("input", ""));
        sep.setText(prefs.getString("sep", ";"));
        maxwidth.setText(prefs.getString("maxwidth", "120"));
        output.setText(prefs.getString("output", ""));
        // Convertir
        convert.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					try {
						String txt = input.getText().toString();
						String s = sep.getText().toString();
						String maxStr = maxwidth.getText().toString().trim();
						if (txt.trim().equals("")) {
							output.setText("Aucune donnée.");
							return;
						}
						if (s == null || s.length() == 0) {
							output.setText("Erreur : séparateur vide.");
							return;
						}
						int maxW;
						try {
							maxW = Integer.parseInt(maxStr);
						} catch (Exception e) {
							maxW = 120;
						}
						if (maxW < 10) maxW = 10;
						String[] lignes = txt.split("\n");
						if (lignes.length == 0) {
							output.setText("Aucune ligne.");
							return;
						}
						String[][] rows = new String[lignes.length][];
						for (int i = 0; i < lignes.length; i++) {
							String line = lignes[i];
							if (line == null) line = "";
							// Ligne totalement vide → une seule colonne vide
							if (line.length() == 0) {
								rows[i] = new String[]{""};
							} else {
								rows[i] = line.split(s, -1);
								if (rows[i] == null || rows[i].length == 0) {
									rows[i] = new String[]{""};
								}
							}
						}
						String table = asciiTable(rows, maxW);
						if (table == null || table.length() == 0) {
							output.setText("Tableau vide.");
						} else {
							output.setText(table);
						}
					} catch (Exception e) {
						output.setText("Erreur interne : " + e.getClass().getSimpleName() + "\n" + e.getMessage());
					}
				}
			});
        // Copier
        copy.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
					cm.setText(output.getText().toString());
				}
			});
        // Effacer
        clear.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					input.setText("");
					output.setText("");
				}
			});
        // Reset
        reset.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					sep.setText(";");
					maxwidth.setText("120");
				}
			});
		// Coller
        paste.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					try {
						ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
						if (cm != null && cm.hasPrimaryClip()) {
							CharSequence clip = cm.getPrimaryClip().getItemAt(0).getText();
							if (clip != null) {
								int start = input.getSelectionStart();
								int end = input.getSelectionEnd();
								if (start < 0 || end < 0) {
									start = end = input.length();
								}
								// insertion propre, ne casse pas l’historique
								input.getText().replace(start, end, clip);
								// replacer le curseur après le texte collé
								input.setSelection(start + clip.length());
							}
						}
					} catch (Exception e) {
						output.setText("Erreur collage : " + e.getMessage());
					}
				}
			});
    }
    @Override
    protected void onPause() {
        super.onPause();
        SharedPreferences.Editor e = prefs.edit();
        e.putString("input", input.getText().toString());
        e.putString("sep", sep.getText().toString());
        e.putString("maxwidth", maxwidth.getText().toString());
        e.putString("output", output.getText().toString());
        e.apply();
    }
    // ASCII utils
    private String repeat(String s, int n) {
        String out = "";
        for (int i = 0; i < n; i++) out += s;
        return out;
    }
    private String padRight(String s, int n) {
        while (s.length() < n) s += " ";
        return s;
    }
    private String[] wrapText(String s, int max) {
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
    private String asciiTable(String[][] rows, int MAX_TABLE_WIDTH) {
        if (rows == null || rows.length == 0) return "";
        int colCount = 0;
        for (int i = 0; i < rows.length; i++) {
            if (rows[i] != null && rows[i].length > colCount) colCount = rows[i].length;
        }
        if (colCount == 0) return "";
        int[] widths = new int[colCount];
        for (int c = 0; c < colCount; c++) widths[c] = 0;
        for (int r = 0; r < rows.length; r++) {
            if (rows[r] == null) continue;
            for (int c = 0; c < colCount; c++) {
                String cell = (c < rows[r].length && rows[r][c] != null) ? rows[r][c] : "";
                if (cell.length() > widths[c]) widths[c] = cell.length();
            }
        }
        int totalWidth = 1;
        for (int c = 0; c < colCount; c++) {
            totalWidth += widths[c] + 3;
        }
        if (MAX_TABLE_WIDTH < (3 * colCount + 1)) {
            MAX_TABLE_WIDTH = 3 * colCount + 1;
        }
        if (totalWidth > MAX_TABLE_WIDTH) {
            int espace = MAX_TABLE_WIDTH - (3 * colCount + 1);
            int sum = 0;
            for (int i = 0; i < widths.length; i++) sum += widths[i];
            if (espace < colCount) espace = colCount;
            if (sum == 0) {
                for (int i = 0; i < widths.length; i++) widths[i] = 1;
            } else {
                for (int i = 0; i < widths.length; i++) {
                    widths[i] = (widths[i] * espace) / sum;
                    if (widths[i] < 1) widths[i] = 1;
                }
            }
        }
        String sepLine = "+";
        for (int c = 0; c < colCount; c++) {
            sepLine += repeat("-", widths[c] + 2) + "+";
        }
        String out = sepLine + "\n";
        for (int r = 0; r < rows.length; r++) {
            String[][] wrapped = new String[colCount][];
            int maxH = 1;
            for (int c = 0; c < colCount; c++) {
                String cell = (rows[r] != null && c < rows[r].length && rows[r][c] != null) ? rows[r][c] : "";
                wrapped[c] = wrapText(cell, widths[c]);
                if (wrapped[c].length > maxH) maxH = wrapped[c].length;
            }
            for (int h = 0; h < maxH; h++) {
                String line = "| ";
                for (int c = 0; c < colCount; c++) {
                    String txt = (h < wrapped[c].length && wrapped[c][h] != null) ? wrapped[c][h] : "";
                    line += padRight(txt, widths[c]) + " | ";
                }
                line = line.substring(0, line.length() - 1);
                out += line + "\n";
            }
            out += sepLine + "\n";
        }
        return out;
    }
}
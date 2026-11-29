package com.gabriel.selecteurdecouleur;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
import android.text.*;
import android.content.*;
import java.util.regex.*;
public class MainActivity extends Activity {
    private ColorPickerView picker;
    private View apercu;
    private EditText champ;
    private Spinner formats;
    private CheckBox alpha;
    private int couleur = Color.rgb(255, 0, 0);
    private boolean modification = false;
	private android.content.SharedPreferences sauvegarde;
    private String[] noms = {"HEX", "RGB", "HSL", "HSV"};
    public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
		sauvegarde = getSharedPreferences("couleur", MODE_PRIVATE);
        picker = new ColorPickerView(this);
        root.addView(picker, new LinearLayout.LayoutParams(-1, dp(230)));
        picker.setOnColorChangeListener(new ColorPickerView.OnColorChangeListener() {
				public void onColorChanged(int c) {
					couleur = c;
					actualiser();
				}
			});
        TextView titreApercu = new TextView(this);
        titreApercu.setText("Aperçu");
        titreApercu.setTextSize(15);
        titreApercu.setPadding(0, dp(12), 0, dp(5));
        root.addView(titreApercu);
        apercu = new View(this);
        apercu.setBackgroundColor(couleur);
        root.addView(apercu, new LinearLayout.LayoutParams(-1, dp(48)));
        LinearLayout ligne = new LinearLayout(this);
        ligne.setGravity(Gravity.CENTER_VERTICAL);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setPadding(0, dp(12), 0, dp(5));
        root.addView(ligne);
        TextView labelFormat = new TextView(this);
        labelFormat.setText("Format : ");
        labelFormat.setTextSize(15);
        ligne.addView(labelFormat);
        formats = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            noms
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        formats.setAdapter(adapter);
        ligne.addView(formats, new LinearLayout.LayoutParams(0, dp(45), 1));
        alpha = new CheckBox(this);
        alpha.setText("Alpha");
        root.addView(alpha);
        champ = new EditText(this);
        champ.setSingleLine(true);
        champ.setTextSize(16);
        champ.setHint("Valeur de la couleur");
        champ.setSelectAllOnFocus(true);
        root.addView(champ, new LinearLayout.LayoutParams(
						 -1, dp(52)
					 ));
        LinearLayout boutons = new LinearLayout(this);
		boutons.setOrientation(LinearLayout.HORIZONTAL);
		root.addView(boutons);
		Button coller = new Button(this);
		coller.setText("Coller");
		boutons.addView(coller, new LinearLayout.LayoutParams(0, dp(48), 1));
		Button copier = new Button(this);
		copier.setText("Copier");
		boutons.addView(copier, new LinearLayout.LayoutParams(0, dp(48), 1));
        formats.setOnItemSelectedListener(
            new android.widget.AdapterView.OnItemSelectedListener() {
                public void onItemSelected(
                    android.widget.AdapterView<?> parent,
                    View view,
                    int position,
                    long id
                ) {
                    actualiser();
                }
                public void onNothingSelected(
                    android.widget.AdapterView<?> parent
                ) {
                }
            }
        );
		alpha.setOnCheckedChangeListener(
			new CompoundButton.OnCheckedChangeListener() {
				public void onCheckedChanged(
					CompoundButton button,
					boolean checked
				) {
					picker.setAlphaEnabled(checked);
					actualiser();
				}
			}
		);
        champ.addTextChangedListener(new TextWatcher() {
				public void beforeTextChanged(
					CharSequence s, int start, int count, int after
				) {
				}
				public void onTextChanged(
					CharSequence s, int start, int before, int count
				) {
				}
				public void afterTextChanged(Editable e) {
					if (modification) return;
					int c = lireCouleur(e.toString());
					if (c != -1) {
						couleur = c;
						if (!alpha.isChecked()) {
							couleur = Color.rgb(
								Color.red(couleur),
								Color.green(couleur),
								Color.blue(couleur)
							);
						}
						picker.setColor(couleur);
						apercu.setBackgroundColor(couleur);
					}
				}
			});
        copier.setOnClickListener(new View.OnClickListener() {
				public void onClick(View v) {
					String valeur = champ.getText().toString();
					android.content.ClipboardManager cm =
						(android.content.ClipboardManager)
						getSystemService(CLIPBOARD_SERVICE);
					cm.setText(valeur);
					Toast.makeText(
						MainActivity.this,
						"Couleur copiée",
						Toast.LENGTH_SHORT
					).show();
				}
		});
		coller.setOnClickListener(new View.OnClickListener() {
				public void onClick(View v) {
					android.content.ClipboardManager cm =
						(android.content.ClipboardManager)
						getSystemService(CLIPBOARD_SERVICE);

					if (cm.hasPrimaryClip()) {
						CharSequence texte = cm.getPrimaryClip()
							.getItemAt(0).coerceToText(MainActivity.this);

						champ.setText(texte);
						champ.setSelection(champ.length());
					}
				}
		});
		couleur = sauvegarde.getInt("valeur", Color.RED);
		boolean alphaActif = sauvegarde.getBoolean("alpha", false);
		alpha.setChecked(alphaActif);
		formats.setSelection(
			sauvegarde.getInt("format", 0)
		);
		picker.setAlphaEnabled(alphaActif);
		picker.setColor(couleur);
		actualiser();
    }
	protected void onPause() {
		super.onPause();
		if (sauvegarde != null) {
			sauvegarde.edit()
				.putInt("valeur", couleur)
				.putBoolean("alpha", alpha.isChecked())
				.putInt("format", formats.getSelectedItemPosition())
				.commit();
		}
	}
    private void actualiser() {
        if (champ == null) return;
		int c = couleur;
		if (!alpha.isChecked()) {
			c = Color.rgb(
				Color.red(couleur),
				Color.green(couleur),
				Color.blue(couleur)
			);
		}
		apercu.setBackgroundColor(c);
        modification = true;
        int format = formats.getSelectedItemPosition();
        String valeur = "";
        if (format == 0) {
            valeur = hex();
        } else if (format == 1) {
            valeur = rgb();
        } else if (format == 2) {
            valeur = hsl();
        } else {
            valeur = hsv();
        }
        champ.setText(valeur);
        modification = false;
    }
    private String hex() {
        String s = String.format(
            java.util.Locale.US,
            "%02X%02X%02X",
            Color.red(couleur),
            Color.green(couleur),
            Color.blue(couleur)
        );
        if (alpha.isChecked()) {
            s += String.format(
                java.util.Locale.US,
                "%02X",
                Color.alpha(couleur)
            );
        }
        return "#" + s.toLowerCase(java.util.Locale.US);
    }
    private String rgb() {
        if (alpha.isChecked()) {
            return String.format(
                java.util.Locale.US,
                "rgba(%d, %d, %d, %s)",
                Color.red(couleur),
                Color.green(couleur),
                Color.blue(couleur),
                String.format(java.util.Locale.US, "%.2f", Color.alpha(couleur) / 255.0).replaceAll("0+$", "").replaceAll("\\.$", "")
            );
        }
        return String.format(
            java.util.Locale.US,
            "rgb(%d, %d, %d)",
            Color.red(couleur),
            Color.green(couleur),
            Color.blue(couleur)
        );
    }
    private float[] obtenirHSV() {
        float[] hsv = new float[3];
        Color.colorToHSV(couleur, hsv);
        return hsv;
    }
    private String hsv() {
        float[] h = obtenirHSV();
        if (alpha.isChecked()) {
            return String.format(
                java.util.Locale.US,
                "hsva(%.1f, %.1f%%, %.1f%%, %s)",
                h[0], h[1] * 100, h[2] * 100,
                String.format(java.util.Locale.US, "%.2f", Color.alpha(couleur) / 255.0).replaceAll("0+$", "").replaceAll("\\.$", "")
            );
        }
        return String.format(
            java.util.Locale.US,
            "hsv(%.1f, %.1f%%, %.1f%%)",
            h[0], h[1] * 100, h[2] * 100
        );
    }
    private String hsl() {
        float r = Color.red(couleur) / 255f;
        float g = Color.green(couleur) / 255f;
        float b = Color.blue(couleur) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float h = 0;
        float s = 0;
        float l = (max + min) / 2f;
        if (max != min) {
            float d = max - min;
            s = l > 0.5f ?
                d / (2f - max - min) :
                d / (max + min);
            if (max == r) {
                h = (g - b) / d + (g < b ? 6 : 0);
            } else if (max == g) {
                h = (b - r) / d + 2;
            } else {
                h = (r - g) / d + 4;
            }
            h *= 60;
        }
        if (alpha.isChecked()) {
            return String.format(
                java.util.Locale.US,
                "hsla(%.1f, %.1f%%, %.1f%%, %s)",
                h, s * 100, l * 100,
                String.format(java.util.Locale.US, "%.2f", Color.alpha(couleur) / 255.0).replaceAll("0+$", "").replaceAll("\\.$", "")
            );
        }
        return String.format(
            java.util.Locale.US,
            "hsl(%.1f, %.1f%%, %.1f%%)",
            h, s * 100, l * 100
        );
    }
    private int lireCouleur(String texte) {
        try {
            String s = texte.trim();
            if (s.startsWith("#")) {
                s = s.substring(1);
                if (s.length() == 6) {
                    return Color.parseColor("#" + s);
                }
                if (s.length() == 8) {
                    long n = Long.parseLong(s, 16);
                    int r = (int)(n >> 24) & 255;
                    int g = (int)(n >> 16) & 255;
                    int b = (int)(n >> 8) & 255;
                    int a = (int)n & 255;
                    return Color.argb(a, r, g, b);
                }
                return -1;
            }
            Matcher m = Pattern.compile(
                "[-+]?[0-9]*\\.?[0-9]+"
            ).matcher(s);
            java.util.ArrayList<Float> valeurs =
                new java.util.ArrayList<Float>();
            while (m.find()) {
                valeurs.add(Float.valueOf(m.group()));
            }
            if (valeurs.size() < 3) return -1;
            float a = 1;
            if (valeurs.size() >= 4) {
                a = valeurs.get(3).floatValue();
            }
            int alphaValue = Math.round(
                Math.max(0, Math.min(1, a)) * 255
            );
            if (s.toLowerCase().indexOf("rgb") >= 0) {
                return Color.argb(
                    alphaValue,
                    limite(valeurs.get(0).floatValue()),
                    limite(valeurs.get(1).floatValue()),
                    limite(valeurs.get(2).floatValue())
                );
            }
            float h = valeurs.get(0).floatValue();
            float sat = valeurs.get(1).floatValue() / 100f;
            float v = valeurs.get(2).floatValue() / 100f;
            h = ((h % 360) + 360) % 360;
            if (s.toLowerCase().indexOf("hsl") >= 0) {
                float l = v;
                float c = (1 - Math.abs(2 * l - 1)) * sat;
                float x = c * (1 - Math.abs((h / 60) % 2 - 1));
                float z = l - c / 2;
                float r = 0, g = 0, b = 0;
                if (h < 60) { r=c; g=x; }
                else if (h < 120) { r=x; g=c; }
                else if (h < 180) { g=c; b=x; }
                else if (h < 240) { g=x; b=c; }
                else if (h < 300) { r=x; b=c; }
                else { r=c; b=x; }
                return Color.argb(
                    alphaValue,
                    limite((r+z)*255),
                    limite((g+z)*255),
                    limite((b+z)*255)
                );
            }
            float[] hsv = new float[] { h, sat, v };
            return Color.HSVToColor(alphaValue, hsv);
        } catch (Exception e) {
            return -1;
        }
    }
    private int limite(float n) {
        return Math.max(0, Math.min(255, Math.round(n)));
    }
    private int dp(float n) {
        return (int)(n * getResources().getDisplayMetrics().density + 0.5f);
    }
}

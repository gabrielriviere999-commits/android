package com.gabriel.clavier;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;
import java.math.BigDecimal;
public class Calculatrice implements Outil {
    public static final String IDENTIFIANT = "CALCULATRICE";
    private Context contexte;
    private LinearLayout contenuOutil;
    private EditText affichageExpression;
    private TextView affichageResultat;
    private SharedPreferences preferences;
    private boolean chargementEnCours = false;
    public Calculatrice(Context contexte) {this.contexte = contexte;}
    @Override
    public String getIdentifiant() {return IDENTIFIANT;}
    @Override
    public String getTitre() {return "🧮 Calcul";}
    @Override
    public int getNumeroPage() {return 11;}
    @Override
    public void afficherPage(LinearLayout conteneur) {
        contenuOutil = conteneur;
        contenuOutil.removeAllViews();
        preferences = contexte.getSharedPreferences("calculatrice_preferences", Context.MODE_PRIVATE);
        // Forcer la ScrollView de ClavierLayout à remplir toute la hauteur disponible
        if (contenuOutil.getParent() instanceof android.widget.ScrollView) {
            android.widget.ScrollView sv = (android.widget.ScrollView) contenuOutil.getParent();
            sv.setFillViewport(true);
            contenuOutil.setLayoutParams(new android.widget.FrameLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        }
        // Conteneur horizontal pour les deux affichages
        LinearLayout ligneAffichage = new LinearLayout(contexte);
        ligneAffichage.setOrientation(LinearLayout.HORIZONTAL);
        ligneAffichage.setGravity(Gravity.CENTER_VERTICAL);
        contenuOutil.addView(ligneAffichage, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        // Affichage de l'expression
        affichageExpression = new android.widget.EditText(contexte);
        affichageExpression.setTextSize(16);
        affichageExpression.setTextColor(Color.LTGRAY);
        affichageExpression.setSingleLine(true);
        affichageExpression.setSelectAllOnFocus(false);
        affichageExpression.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        affichageExpression.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        affichageExpression.setPadding(dp(5), 0, dp(5), 0);
        affichageExpression.setBackgroundColor(Color.TRANSPARENT);
        affichageExpression.addTextChangedListener(
            new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {sauvegarder();}
                @Override
                public void afterTextChanged(android.text.Editable s) {}
            }
        );
        ligneAffichage.addView(affichageExpression, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        // Affichage du résultat
        affichageResultat = new TextView(contexte);
        affichageResultat.setText("0");
        affichageResultat.setTextSize(16);
        affichageResultat.setTextIsSelectable(true);
        affichageResultat.setTextColor(Color.WHITE);
        affichageResultat.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        affichageResultat.setSingleLine(true);
        affichageResultat.setPadding(dp(5), 0, dp(5), 0);
        affichageResultat.setBackgroundColor(Color.argb(128, 64, 64, 64));
        ligneAffichage.addView(affichageResultat, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        ajouterLigne(new String[]{"C", "⌫", "(", ")"});
        ajouterLigne(new String[]{"←", "→", "Coller"});
        ajouterLigne(new String[]{"7", "8", "9", "/"});
        ajouterLigne(new String[]{"4", "5", "6", "*"});
        ajouterLigne(new String[]{"1", "2", "3", "-"});
        ajouterLigne(new String[]{"0", ".", "+", "="});
        chargementEnCours = true;
        String expression = preferences.getString("expression", "");
        String resultat = preferences.getString("resultat", "0");
        affichageExpression.setText(expression);
        affichageExpression.setSelection(expression.length());
        affichageResultat.setText(resultat);
        chargementEnCours = false;
    }
    private void ajouterLigne(String[] touches) {
        LinearLayout ligne = new LinearLayout(contexte);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setGravity(Gravity.CENTER);
        // Hauteur 0 + weight 1f pour répartir équitablement
        LinearLayout.LayoutParams paramsLigne = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        paramsLigne.setMargins(0, dp(2), 0, dp(2));
        contenuOutil.addView(ligne, paramsLigne);
        for (int i = 0; i < touches.length; i++) {
            final String touche = touches[i];
            final Button bouton = new Button(contexte);
            bouton.setText(touche);
            bouton.setTextSize(16);
            bouton.setTextColor(Color.WHITE);
            bouton.setAllCaps(false);
            bouton.setPadding(0, 0, 0, 0);
            // Empêche Android d'imposer une hauteur minimum de 48dp
            bouton.setMinHeight(0);
            bouton.setMinimumHeight(0);
            final int couleurNormale;
            if ("=".equals(touche)) {
                couleurNormale = Color.argb(128, 70, 100, 150);
            } else if ("C".equals(touche)) {
                couleurNormale = Color.argb(128, 150, 50, 50);
            } else {
                couleurNormale = Color.argb(128, 128, 128, 128);
            }
            final int couleurAppui = Color.argb(128, 200, 200, 200);
            bouton.setBackgroundColor(couleurNormale);
            bouton.setOnTouchListener(new View.OnTouchListener() {
                    @Override
                    public boolean onTouch(View v, android.view.MotionEvent event) {
                        switch (event.getAction()) {
                            case android.view.MotionEvent.ACTION_DOWN:
                                bouton.setBackgroundColor(couleurAppui);
                                break;
                            case android.view.MotionEvent.ACTION_UP:
                            case android.view.MotionEvent.ACTION_CANCEL:
                                bouton.setBackgroundColor(couleurNormale);
                                break;
                        }
                        return false;
                    }
                });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
            params.setMargins(dp(2), 0, dp(2), 0);
            ligne.addView(bouton, params);
            bouton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {traiterTouche(touche);}
                });
        }
    }
    private void traiterTouche(String touche) {
        int position = affichageExpression.getSelectionStart();
        if (position < 0) {position = affichageExpression.length();}
        String texte = affichageExpression.getText().toString();
        if ("C".equals(touche)) {
            texte = "";
            position = 0;
            affichageResultat.setText("0");
        } else if ("⌫".equals(touche)) {
            if (position > 0) {
                texte = texte.substring(0, position - 1) + texte.substring(position);
                position--;
            }
        } else if ("←".equals(touche)) {
            if (position > 0) {position--;}
        } else if ("→".equals(touche)) {
            if (position < texte.length()) {position++;}
        } else if ("Coller".equals(touche)) {
            collerCalcul();
            return;
        } else if ("=".equals(touche)) {
            calculer();
            return;
        } else {
            if (texte.length() < 200) {
                texte = texte.substring(0, position) + touche + texte.substring(position);
                position += touche.length();
            }
        }
        affichageExpression.setText(texte);
        affichageExpression.setSelection(position);
        actualiserAffichage();
        sauvegarder();
    }
    private void actualiserAffichage() {
        if (affichageExpression.length() == 0) {affichageResultat.setText("0");}
    }
    private void collerCalcul() {
        ClipboardManager pressePapiers = (ClipboardManager) contexte.getSystemService(Context.CLIPBOARD_SERVICE);
        if (pressePapiers == null || !pressePapiers.hasPrimaryClip()) {return;}
        ClipData clip = pressePapiers.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {return;}
        CharSequence contenu = clip.getItemAt(0).coerceToText(contexte);
        if (contenu == null) {return;}
        int position = affichageExpression.getSelectionStart();
        if (position < 0) {position = affichageExpression.length();}
        String expression = affichageExpression.getText().toString();
        String ajout = contenu.toString();
        expression = expression.substring(0, position) + ajout + expression.substring(position);
        affichageExpression.setText(expression);
        int nouvellePosition = position + ajout.length();
        affichageExpression.setSelection(Math.min(nouvellePosition, affichageExpression.length()));
        actualiserAffichage();
        sauvegarder();
    }
    private void calculer() {
        String expression = affichageExpression.getText().toString();
        expression = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", ".");
        if (expression.length() == 0) {return;}
        try {
            double resultat = new Evaluateur(expression).calculer();
            if (Double.isNaN(resultat) || Double.isInfinite(resultat)) {throw new Exception();}
            String valeur = BigDecimal.valueOf(resultat).stripTrailingZeros().toPlainString();
            affichageResultat.setText(valeur);
            affichageExpression.setText(valeur);
            affichageExpression.setSelection(valeur.length());
        } catch (Exception e) {affichageResultat.setText("Erreur");}
    }
    // --- SAUVEGARDE DE L'EXPRESSION ET DU RÉSULTAT --- //
    private void sauvegarder() {
        if (preferences == null || chargementEnCours || affichageExpression == null || affichageResultat == null) {return;}
        preferences.edit()
            .putString("expression", affichageExpression.getText().toString())
            .putString("resultat", affichageResultat.getText().toString())
            .apply();
    }
    // --- ÉVALUATEUR DES OPÉRATIONS --- //
    private static class Evaluateur {
        private String texte;
        private int position = 0;
        Evaluateur(String texte) {this.texte = texte;}
        double calculer() {
            double resultat = expression();
            espaces();
            if (position != texte.length()) {throw new IllegalArgumentException();}
            return resultat;
        }
        private double expression() {
            double resultat = terme();
            while (true) {
                espaces();
                if (accepter('+')) {
                    resultat += terme();
                } else if (accepter('-')) {
                    resultat -= terme();
                } else {
                    return resultat;
                }
            }
        }
        private double terme() {
            double resultat = facteur();
            while (true) {
                espaces();
                if (accepter('*')) {
                    resultat *= facteur();
                } else if (accepter('/')) {
                    double diviseur = facteur();
                    if (diviseur == 0) {throw new ArithmeticException();}
                    resultat /= diviseur;
                } else {return resultat;}
            }
        }
        private double facteur() {
            espaces();
            if (accepter('+')) {return facteur();}
            if (accepter('-')) {return -facteur();}
            if (accepter('(')) {
                double resultat = expression();
                espaces();
                if (!accepter(')')) {throw new IllegalArgumentException();}
                return resultat;
            }
            return nombre();
        }
        private double nombre() {
            espaces();
            int debut = position;
            boolean point = false;
            boolean chiffre = false;
            while (position < texte.length()) {
                char c = texte.charAt(position);
                if (c >= '0' && c <= '9') {
                    chiffre = true;
                    position++;
                } else if (c == '.' && !point) {
                    point = true;
                    position++;
                } else {
                    break;
                }
            }
            if (!chiffre) {throw new IllegalArgumentException();}
            return Double.parseDouble(texte.substring(debut, position));
        }
        private boolean accepter(char c) {
            espaces();
            if (position < texte.length() && texte.charAt(position) == c) {
                position++;
                return true;
            }
            return false;
        }
        private void espaces() {
            while (position < texte.length() && Character.isWhitespace(texte.charAt(position))) {position++;}
        }
    }
    private int dp(int valeur) {return (int) (valeur * contexte.getResources().getDisplayMetrics().density + 0.5f);}
    @Override
    public boolean gererAction(String action) {return false;}
    @Override
    public void nettoyer() {
        contenuOutil = null;
        affichageExpression = null;
        affichageResultat = null;
    }
}

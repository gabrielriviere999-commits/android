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
    private TextView affichageResultatDirect;
    private TextView affichageResultat;
    private SharedPreferences preferences;
    private boolean chargementEnCours = false;
    private boolean radians = false;
    private Button boutonAngle;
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
        radians = preferences.getBoolean("radians", false);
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
                public void afterTextChanged(android.text.Editable s) {
                    actualiserResultatDirect();
                }
            }
        );
        ligneAffichage.addView(affichageExpression, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        // Résultat calculé en temps réel
        affichageResultatDirect = new TextView(contexte);
        affichageResultatDirect.setText("—");
        affichageResultatDirect.setTextSize(16);
        affichageResultatDirect.setTextIsSelectable(true);
        affichageResultatDirect.setTextColor(Color.GREEN);
        affichageResultatDirect.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        affichageResultatDirect.setSingleLine(true);
        affichageResultatDirect.setPadding(dp(5), 0, dp(5), 0);
        affichageResultatDirect.setBackgroundColor(Color.argb(128, 40, 80, 40));
        ligneAffichage.addView(affichageResultatDirect, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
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
        ajouterLigne(new String[]{"DEG", "^", "←", "→", "Coller"});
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
        actualiserResultatDirect();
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
            if ("DEG".equals(touche)) {
                boutonAngle = bouton;
                bouton.setText(radians ? "RAD" : "DEG");
            }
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
        if ("DEG".equals(touche) || "RAD".equals(touche)) {
        radians = !radians;
            if (boutonAngle != null) {boutonAngle.setText(radians ? "RAD" : "DEG");}
            preferences.edit().putBoolean("radians", radians).apply();
            actualiserResultatDirect();
            return;
        }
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
    private String convertirExpression(String expression) {
        expression = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", ".")
            .replace("√", "sqrt")
            .replace("π", "pi");
        StringBuilder resultatExpression = new StringBuilder();
        boolean dansExposant = false;
        boolean dansParenthesesExposant = false;
        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            char chiffre = '\0';
            switch (c) {
                case '⁰': chiffre = '0'; break;
                case '¹': chiffre = '1'; break;
                case '²': chiffre = '2'; break;
                case '³': chiffre = '3'; break;
                case '⁴': chiffre = '4'; break;
                case '⁵': chiffre = '5'; break;
                case '⁶': chiffre = '6'; break;
                case '⁷': chiffre = '7'; break;
                case '⁸': chiffre = '8'; break;
                case '⁹': chiffre = '9'; break;
            }
            if (c == '⁽') {
                resultatExpression.append("^(");
                dansExposant = true;
                dansParenthesesExposant = true;
            } else if (c == '⁾') {
                resultatExpression.append(")");
                dansExposant = false;
                dansParenthesesExposant = false;
            } else if (chiffre != '\0') {
                if (!dansExposant && !dansParenthesesExposant) {
                    resultatExpression.append("^");
                    dansExposant = true;
                }
                resultatExpression.append(chiffre);
            } else if (c == '⁺' || c == '⁻') {
                if (!dansExposant && !dansParenthesesExposant) {
                    resultatExpression.append("^");
                    dansExposant = true;
                }
                if (c == '⁺') resultatExpression.append("+");
                if (c == '⁻') resultatExpression.append("-");
            } else {
                resultatExpression.append(c);
                if (!dansParenthesesExposant) {dansExposant = false;}
            }
        }
        return resultatExpression.toString();
    }
    private void actualiserResultatDirect() {
        if (affichageResultatDirect == null || affichageExpression == null) {return;}
        if (chargementEnCours) {return;}
        String expression = affichageExpression.getText().toString();
        if (expression.trim().length() == 0) {
            affichageResultatDirect.setText("—");
            return;
        }
        try {
            expression = convertirExpression(expression);
            double resultat = new Evaluateur(expression, radians).calculer();
            if (Double.isNaN(resultat) || Double.isInfinite(resultat)) {throw new Exception();}
            affichageResultatDirect.setText(formater(resultat));
        } catch (Exception e) {affichageResultatDirect.setText("…");}
    }
    private void calculer() {
        String expression = convertirExpression(affichageExpression.getText().toString());
        if (expression.length() == 0) {return;}
        try {
            double resultat = new Evaluateur(expression, radians).calculer();
            if (Double.isNaN(resultat) || Double.isInfinite(resultat)) {throw new Exception();}
            String valeur = formater(resultat);
            affichageResultat.setText(valeur);
            affichageExpression.setText(valeur);
            affichageExpression.setSelection(valeur.length());
        } catch (Exception e) {affichageResultat.setText("Erreur");}
        sauvegarder();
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
        private boolean radians;
        Evaluateur(String texte, boolean radians) {
            this.texte = texte;
            this.radians = radians;
        }
        double calculer() {
            double resultat = expression();
            espaces();
            if (position != texte.length()) {throw new IllegalArgumentException();}
            return resultat;
        }
        // + et -
        private double expression() {
            double resultat = terme();
            while (true) {
                espaces();
                if (accepter('+')) {resultat += terme();}
                else if (accepter('-')) {resultat -= terme();}
                else {return resultat;}
            }
        }
        // * / %
        private double terme() {
            double resultat = unaire();
            while (true) {
                espaces();
                if (accepter('*')) {resultat *= unaire();}
                else if (accepter('/')) {
                    double diviseur = unaire();
                    if (diviseur == 0) {throw new ArithmeticException();}
                    resultat /= diviseur;
                } else if (accepter('%')) {resultat %= unaire();}
                else {return resultat;}
            }
        }
        // ^ (puissance, droite-associative : 2^3^2 = 512)
        private double unaire() {
            espaces();
            if (accepter('+')) {return unaire();}
            if (accepter('-')) {return -unaire();}
            double base = puissance();
            espaces();
            if (accepter('^')) {return Math.pow(base, unaire());}
            return base;
        }
        private double puissance() {
            double resultat = facteur();
            // Multiplication implicite : 2(3+4), (1+2)(3), 2pi
            espaces();
            if (position < texte.length() && (texte.charAt(position) == '(' || estLettre(texte.charAt(position)))) {
                return resultat * facteur();
            }
            return resultat;
        }
        // fonctions, constantes, nombres, parenthèses, factorielle, pourcentage
        private double facteur() {
            espaces();
            if (accepter('(')) {
                double resultat = expression();
                espaces();
                if (!accepter(')')) {throw new IllegalArgumentException();}
                return appliquerSuffixes(resultat);
            }
            if (estLettre(texteActuel())) {return appliquerSuffixes(mot());}
            return appliquerSuffixes(nombre());
        }
        // gère "sin", "cos", "sqrt", "pi", "e", "log"...
        private double mot() {
            int debut = position;
            while (estLettre(texteActuel())) {position++;}
            String mot = texte.substring(debut, position).toLowerCase();
            espaces();
            if (mot.equals("pi")) {return Math.PI;}
            if (mot.equals("e")) {return Math.E;}
            if (mot.equals("racine") || mot.equals("sqrt")) {return Math.sqrt(arg());}
            double arg = arg();
            switch (mot) {
                case "sin": return Math.sin(radians ? arg : Math.toRadians(arg));
                case "cos": return Math.cos(radians ? arg : Math.toRadians(arg));
                case "tan": return Math.tan(radians ? arg : Math.toRadians(arg));
                case "asin": return radians ? Math.asin(arg) : Math.toDegrees(Math.asin(arg));
                case "acos": return radians ? Math.acos(arg) : Math.toDegrees(Math.acos(arg));
                case "atan": return radians ? Math.atan(arg) : Math.toDegrees(Math.atan(arg));
                case "ln": return Math.log(arg);
                case "log": return Math.log10(arg);
                case "abs": return Math.abs(arg);
                case "exp": return Math.exp(arg);
                case "round": return Math.round(arg);
                case "floor": return Math.floor(arg);
                case "ceil": return Math.ceil(arg);
                case "min": return Math.min(arg, argSuite());
                case "max": return Math.max(arg, argSuite());
                default: throw new IllegalArgumentException();
            }
        }
        private double arg() {
            espaces();
            if (accepter('(')) {
                double v = expression();
                espaces();
                if (!accepter(')')) {throw new IllegalArgumentException();}
                return v;
            }
            return unaire();
        }
        private double argSuite() {
            espaces();
            if (accepter(',')) {return arg();}
            throw new IllegalArgumentException();
        }
        // ! (factorielle) et % (pourcentage : 50% = 0.5)
        private double appliquerSuffixes(double valeur) {
            while (true) {
                espaces();
                if (accepter('!')) {
                    if (valeur < 0 || valeur != Math.floor(valeur) || valeur > 170) {throw new IllegalArgumentException();}
                    double f = 1;
                    for (int i = 2; i <= (int) valeur; i++) {f *= i;}
                    valeur = f;
                } else if (accepter('%')) {valeur /= 100;}
                else {return valeur;}
            }
        }
        private double nombre() {
            espaces();
            int debut = position;
            boolean point = false;
            boolean chiffre = false;
            while (position < texte.length()) {
                char c = texte.charAt(position);
                if (c >= '0' && c <= '9') {chiffre = true; position++;}
                else if (c == '.' && !point) {point = true; position++;}
                else {break;}
            }
            if (!chiffre) {throw new IllegalArgumentException();}
            return Double.parseDouble(texte.substring(debut, position));
        }
        private boolean estLettre(char c) {return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');}
        private char texteActuel() {return position < texte.length() ? texte.charAt(position) : '\0';}
        private boolean accepter(char c) {
            espaces();
            if (texteActuel() == c) {position++; return true;}
            return false;
        }
        private void espaces() {
            while (position < texte.length() && Character.isWhitespace(texte.charAt(position))) {position++;}
        }
    }
    private int dp(int valeur) {return (int) (valeur * contexte.getResources().getDisplayMetrics().density + 0.5f);}
    private String formater(double valeur) {
        BigDecimal bd = new BigDecimal(valeur)
            .round(new java.math.MathContext(12, java.math.RoundingMode.HALF_EVEN))
            .stripTrailingZeros();
        return bd.toPlainString();
    }
    @Override
    public boolean gererAction(String action) {return false;}
    @Override
    public void nettoyer() {
        contenuOutil = null;
        affichageExpression = null;
        affichageResultatDirect = null;
        boutonAngle = null;
        affichageResultat = null;
    }
}

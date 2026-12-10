package com.gabriel.clavier;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.math.BigDecimal;
public class Calculatrice implements Outil {
    public static final String IDENTIFIANT = "CALCULATRICE";
    private Context contexte;
    private LinearLayout contenuOutil;
    private TextView affichageExpression;
    private TextView affichageResultat;
    private String expression = "";
    private int positionCurseur = 0;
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
        // 1. Forcer la ScrollView de ClavierLayout à remplir toute la hauteur disponible
        if (contenuOutil.getParent() instanceof android.widget.ScrollView) {
            android.widget.ScrollView sv = (android.widget.ScrollView) contenuOutil.getParent();
            sv.setFillViewport(true);
            contenuOutil.setLayoutParams(new android.widget.FrameLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        }
        // 2. Utiliser weight = 1f pour les deux zones d'affichage
        LinearLayout.LayoutParams paramsAffichage = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        // Conteneur horizontal pour les deux affichages
        LinearLayout ligneAffichage = new LinearLayout(contexte);
        ligneAffichage.setOrientation(LinearLayout.HORIZONTAL);
        ligneAffichage.setGravity(Gravity.CENTER_VERTICAL);
        contenuOutil.addView(ligneAffichage, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        // Affichage de l'expression
        affichageExpression = new TextView(contexte);
        affichageExpression.setTextSize(16);
        affichageExpression.setTextIsSelectable(true);
        affichageExpression.setTextColor(Color.LTGRAY);
        affichageExpression.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        affichageExpression.setSingleLine(true);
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
        affichageResultat.setBackgroundColor(Color.rgb(35, 35, 35));
        ligneAffichage.addView(affichageResultat, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        ajouterLigne(new String[]{"C", "⌫", "(", ")"});
        ajouterLigne(new String[]{"←", "→", "Coller"});
        ajouterLigne(new String[]{"7", "8", "9", "/"});
        ajouterLigne(new String[]{"4", "5", "6", "*"});
        ajouterLigne(new String[]{"1", "2", "3", "-"});
        ajouterLigne(new String[]{"0", ".", "+", "="});
        actualiserAffichage();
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
                couleurNormale = Color.rgb(30, 120, 220);
            } else if ("C".equals(touche)) {
                couleurNormale = Color.rgb(150, 50, 50);
            } else {
                couleurNormale = Color.rgb(65, 65, 65);
            }
            final int couleurAppui = Color.rgb(110, 110, 110);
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
        if ("C".equals(touche)) {
            expression = "";
            positionCurseur = 0;
            affichageResultat.setText("0");
        } else if ("⌫".equals(touche)) {
            if (positionCurseur > 0) {
                expression = expression.substring(0, positionCurseur - 1) + expression.substring(positionCurseur);
                positionCurseur--;
            }
        } else if ("←".equals(touche)) {
            if (positionCurseur > 0) {positionCurseur--;}
        } else if ("→".equals(touche)) {
            if (positionCurseur < expression.length()) {positionCurseur++;}
        } else if ("Coller".equals(touche)) {
            collerCalcul();
        } else if ("=".equals(touche)) {
            calculer();
            return;
        } else {
            String caractere = touche;
            if (expression.length() < 200) {
                expression = expression.substring(0, positionCurseur)
                    + caractere
                    + expression.substring(positionCurseur);
                positionCurseur += caractere.length();
            }
        }
        actualiserAffichage();
    }
    private void actualiserAffichage() {
        String avant = expression.substring(0, positionCurseur);
        String apres = expression.substring(positionCurseur);
        affichageExpression.setText(avant + "|" + apres);
        if (expression.length() == 0) {affichageResultat.setText("0");}
    }
    private void collerCalcul() {
        ClipboardManager pressePapiers = (ClipboardManager) contexte.getSystemService(Context.CLIPBOARD_SERVICE);
        if (pressePapiers == null || !pressePapiers.hasPrimaryClip()) {return;}
        ClipData clip = pressePapiers.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {return;}
        CharSequence contenu = clip.getItemAt(0).coerceToText(contexte);
        if (contenu == null) {return;}
        String texte = contenu.toString();
        // Adapter les symboles de la calculatrice.
        texte = texte.replace("×", "*");
        texte = texte.replace("÷", "/");
        texte = texte.replace("−", "-");
        texte = texte.replace(",", ".");
        // Ne conserver que les caractères utilisables.
        StringBuilder valide = new StringBuilder();
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            if ((c >= '0' && c <= '9')
                || c == '.'
                || c == '+'
                || c == '-'
                || c == '*'
                || c == '/'
                || c == '('
                || c == ')'
                || Character.isWhitespace(c)) {
                valide.append(c);
            }
        }
        String ajout = valide.toString();
        if (ajout.length() == 0) {return;}
        if (expression.length() + ajout.length() > 200) {return;}
        expression = expression.substring(0, positionCurseur)
            + ajout
            + expression.substring(positionCurseur);
        positionCurseur += ajout.length();
        actualiserAffichage();
    }
    private void calculer() {
        if (expression.length() == 0) {return;}
        try {
            double resultat = new Evaluateur(expression).calculer();
            if (Double.isNaN(resultat) || Double.isInfinite(resultat)) {throw new Exception();}
            String valeur = BigDecimal.valueOf(resultat)
                .stripTrailingZeros()
                .toPlainString();
            affichageResultat.setText(valeur);
            expression = valeur;
            positionCurseur = expression.length();
            actualiserAffichage();
        } catch (Exception e) {affichageResultat.setText("Erreur");}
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

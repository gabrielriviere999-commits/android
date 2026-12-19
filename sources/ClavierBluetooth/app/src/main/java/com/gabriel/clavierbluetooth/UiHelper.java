package com.gabriel.clavierbluetooth;
import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
/* Outils d'interface réutilisables : conversion dp, couleurs des
 * touches, blocage du défilement, création de boutons et de titres. */
public final class UiHelper {
    public static final int COULEUR_FOND = Color.rgb(35, 35, 35);
    public static final int COULEUR_TOUCHE = Color.rgb(75, 75, 75);
    public static final int COULEUR_MODIFICATEUR = Color.rgb(45, 80, 115);
    public static final int COULEUR_SPECIALE = Color.rgb(95, 65, 45);
    public static final int COULEUR_TEXTE = Color.WHITE;
    private UiHelper() {}
    public static int dp(Context c, int valeur) {
        return (int) (valeur * c.getResources().getDisplayMetrics().density + 0.5f);
    }
    public static void bloquerDefilementParent(View vue, boolean bloquer) {
        android.view.ViewParent parent = vue.getParent();
        while (parent != null) {
            parent.requestDisallowInterceptTouchEvent(bloquer);
            parent = parent.getParent();
        }
    }
    public static void ajouterTitreDans(Context c, LinearLayout parent, String texte) {
        TextView titre = new TextView(c);
        titre.setText(texte);
        titre.setTextColor(Color.rgb(120, 200, 255));
        titre.setTextSize(15);
        titre.setPadding(3, 12, 3, 5);
        parent.addView(titre);
    }
    public static void ajouterBouton(LinearLayout parent, String texte, View.OnClickListener listener) {
        Button bouton = new Button(parent.getContext());
        bouton.setText(texte);
        bouton.setOnClickListener(listener);
        parent.addView(bouton);
    }
    public static void ajouterPetitBouton(LinearLayout ligne, String texte, View.OnClickListener listener) {
        Context c = ligne.getContext();
        Button bouton = new Button(c);
        bouton.setText(texte);
        bouton.setTextSize(12);
        bouton.setAllCaps(false);
        ligne.addView(bouton, new LinearLayout.LayoutParams(dp(c, 42), dp(c, 42)));
        bouton.setOnClickListener(listener);
    }
    public static LinearLayout nouvelleRangeeDans(Context c, LinearLayout parent) {
        LinearLayout ligne = new LinearLayout(c);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setMotionEventSplittingEnabled(true);
        parent.addView(ligne, new LinearLayout.LayoutParams(-1, dp(c, 60)));
        return ligne;
    }
}
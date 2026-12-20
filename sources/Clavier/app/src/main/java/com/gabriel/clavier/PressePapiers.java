package com.gabriel.clavier;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import java.util.ArrayList;
public class PressePapiers implements Outil {
    public static final String IDENTIFIANT = "PRESSE_PAPIERS";
    private static final String NOM_PREFERENCES = "historique_presse_papiers";
    private static final String CLE_HISTORIQUE = "historique";
    private static final int MAX_HISTORIQUE = 30;
    private static final int MAX_TAILLE_TEXTE = 10000;
    private final Context contexte;
    private final OutilHost host;
    private ClipboardManager gestionnaire;
    private SharedPreferences preferences;
    private ArrayList<String> historique;
    private ClipboardManager.OnPrimaryClipChangedListener ecouteur;
    private LinearLayout contenuOutil;
    public PressePapiers(Context contexte, OutilHost host) {
        this.contexte = contexte;
        this.host = host;
        gestionnaire = (ClipboardManager) contexte.getSystemService(Context.CLIPBOARD_SERVICE);
        preferences = contexte.getSharedPreferences(NOM_PREFERENCES, Context.MODE_PRIVATE);
        historique = new ArrayList<String>();
        chargerHistorique();
        ecouteur = new ClipboardManager.OnPrimaryClipChangedListener() {
            @Override public void onPrimaryClipChanged() {recupererPressePapiers();}
        };
        if (gestionnaire != null) {gestionnaire.addPrimaryClipChangedListener(ecouteur);}
        recupererPressePapiers();
    }
    // --- OUTIL : IDENTITÉ --- //
    @Override public String getIdentifiant() {return IDENTIFIANT;}
    @Override public String getTitre() {return "📋";}
    @Override public int getNumeroPage() {return 6;}
    // --- OUTIL : AFFICHAGE DE LA PAGE --- //
    @Override
    public void afficherPage(LinearLayout conteneur) {
        contenuOutil = conteneur;
        contenuOutil.removeAllViews();
        // BOUTON EFFACER L'HISTORIQUE
        Button effacer = new Button(contexte);
        effacer.setText("Effacer l'historique");
        effacer.setTextColor(Color.WHITE);
        effacer.setTextSize(13);
        effacer.setAllCaps(false);
        effacer.setBackgroundColor(Color.argb(128, 150, 50, 50));
        contenuOutil.addView(effacer, new LinearLayout.LayoutParams(-1, dp(42)));
        effacer.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {gererAction("PRESSE_PAPIERS_EFFACER");}
            });
        // HISTORIQUE VIDE
        ArrayList<String> copie = getHistorique();
        if (copie.size() == 0) {
            TextView vide = new TextView(contexte);
            vide.setText("Aucun texte enregistré.");
            vide.setTextColor(Color.LTGRAY);
            vide.setTextSize(14);
            vide.setGravity(Gravity.CENTER);
            vide.setPadding(dp(5), dp(10), dp(5), dp(10));
            contenuOutil.addView(vide, new LinearLayout.LayoutParams(-1, dp(55)));
            return;
        }
        // LISTE DES ÉLÉMENTS
        for (int i = 0; i < copie.size(); i++) {contenuOutil.addView(creerLigneElement(copie.get(i), i));}
    }
    private LinearLayout creerLigneElement(final String texte, final int position) {
        final LinearLayout ligne = new LinearLayout(contexte);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams paramsLigne = new LinearLayout.LayoutParams(-1, -2);
        paramsLigne.setMargins(0, dp(2), 0, dp(2));
        // BOUTON TEXTE
        final Button boutonTexte = new Button(contexte);
        boutonTexte.setText(texte);
        boutonTexte.setTextColor(Color.WHITE);
        boutonTexte.setTextSize(12);
        boutonTexte.setAllCaps(false);
        boutonTexte.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        boutonTexte.setPadding(dp(8), dp(4), dp(4), dp(4));
        boutonTexte.setBackgroundColor(Color.argb(128, 128, 128, 128));
        boutonTexte.setSingleLine(true);
        boutonTexte.setEllipsize(TextUtils.TruncateAt.END);
        ligne.addView(boutonTexte, new LinearLayout.LayoutParams(0, -2, 1));
        boutonTexte.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {host.remplacerSelection(texte);}
            });
        // BOUTON INFORMATIONS : i
        final Button boutonInfo = new Button(contexte);
        boutonInfo.setText("i");
        boutonInfo.setTextColor(Color.WHITE);
        boutonInfo.setTextSize(16);
        boutonInfo.setAllCaps(false);
        boutonInfo.setPadding(0, 0, 0, 0);
        boutonInfo.setBackgroundColor(Color.argb(128, 70, 100, 150));
        LinearLayout.LayoutParams paramsInfo = new LinearLayout.LayoutParams(dp(38), dp(44));
        paramsInfo.setMargins(dp(3), 0, 0, 0);
        ligne.addView(boutonInfo, paramsInfo);
        boutonInfo.setOnClickListener(new View.OnClickListener() {
                boolean complet = false;
                @Override public void onClick(View v) {
                    complet = !complet;
                    if (complet) {
                        boutonTexte.setSingleLine(false);
                        boutonTexte.setMaxLines(Integer.MAX_VALUE);
                        boutonTexte.setEllipsize(null);
                        boutonTexte.setText(texte);
                    } else {
                        boutonTexte.setMaxLines(1);
                        boutonTexte.setSingleLine(true);
                        boutonTexte.setEllipsize(TextUtils.TruncateAt.END);
                    }
                }
            });
        // BOUTON COPIER : c
        Button boutonCopier = new Button(contexte);
        boutonCopier.setText("c");
        boutonCopier.setTextColor(Color.WHITE);
        boutonCopier.setTextSize(16);
        boutonCopier.setAllCaps(false);
        boutonCopier.setPadding(0, 0, 0, 0);
        boutonCopier.setBackgroundColor(Color.argb(128, 50, 120, 80));
        LinearLayout.LayoutParams paramsCopier = new LinearLayout.LayoutParams(dp(38), dp(44));
        paramsCopier.setMargins(dp(3), 0, 0, 0);
        ligne.addView(boutonCopier, paramsCopier);
        boutonCopier.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try {
                        ClipboardManager pp = (ClipboardManager) contexte.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (pp != null) {pp.setPrimaryClip(ClipData.newPlainText("Texte", texte));}
                    } catch (Exception e) {
                        // Erreur de copie.
                    }
                }
            });
        // BOUTON SUPPRIMER : x
        Button boutonSupprimer = new Button(contexte);
        boutonSupprimer.setText("x");
        boutonSupprimer.setTextColor(Color.WHITE);
        boutonSupprimer.setTextSize(16);
        boutonSupprimer.setAllCaps(false);
        boutonSupprimer.setPadding(0, 0, 0, 0);
        boutonSupprimer.setBackgroundColor(Color.argb(128, 150, 50, 50));
        LinearLayout.LayoutParams paramsSupprimer = new LinearLayout.LayoutParams(dp(38), dp(44));
        paramsSupprimer.setMargins(dp(3), 0, 0, 0);
        ligne.addView(boutonSupprimer, paramsSupprimer);
        boutonSupprimer.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {gererAction("PRESSE_PAPIERS_SUPPRIMER:" + position);}
            });
        return ligne;
    }
    // --- OUTIL : GESTION DES ACTIONS --- //
    @Override
    public boolean gererAction(String action) {
        if (action == null) {return false;}
        if ("PRESSE_PAPIERS_EFFACER".equals(action)) {
            effacerHistorique();
            rafraichir();
            return true;
        }
        if (action.startsWith("PRESSE_PAPIERS_SUPPRIMER:")) {
            try {
                supprimerElement(Integer.parseInt(action.substring("PRESSE_PAPIERS_SUPPRIMER:".length())));
                rafraichir();
            } catch (Exception e) {}
            return true;
        }
        return false;
    }
    private void rafraichir() {
        if (contenuOutil != null) {afficherPage(contenuOutil);}
    }
    private int dp(int valeur) {
        return (int) (valeur * contexte.getResources().getDisplayMetrics().density);
    }
    // --- OUTIL : NETTOYAGE --- //
    @Override
    public void nettoyer() {
        if (gestionnaire != null && ecouteur != null) {gestionnaire.removePrimaryClipChangedListener(ecouteur);}
        ecouteur = null;
        contenuOutil = null;
    }
    // --- LOGIQUE MÉTIER (identique à votre version actuelle) --- //
    private void recupererPressePapiers() {
        if (gestionnaire == null) {return;}
        try {
            if (!gestionnaire.hasPrimaryClip()) {return;}
            ClipData clip = gestionnaire.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {return;}
            CharSequence texte = clip.getItemAt(0).coerceToText(contexte);
            if (texte != null) {ajouterTexte(texte.toString());}
        } catch (Exception e) {
            // Accès au presse-papiers indisponible.
        }
    }
    private void ajouterTexte(String texte) {
        if (texte == null) {return;}
        if (texte.trim().length() == 0) {return;}
        // Ignorer les textes trop volumineux.
        if (texte.length() > MAX_TAILLE_TEXTE) {return;}
        historique.remove(texte);
        historique.add(0, texte);
        while (historique.size() > MAX_HISTORIQUE) {historique.remove(historique.size() - 1);}
        sauvegarderHistorique();
    }
    public ArrayList<String> getHistorique() {return new ArrayList<String>(historique);}
    public void effacerHistorique() {historique.clear(); sauvegarderHistorique();}
    public void supprimerElement(int position) {
        if (position < 0 || position >= historique.size()) {return;}
        historique.remove(position);
        sauvegarderHistorique();
    }
    public int getNombreElements() {return historique.size();}
    private void sauvegarderHistorique() {
        try {
            JSONArray tableau = new JSONArray();
            for (int i = 0; i < historique.size(); i++) {tableau.put(historique.get(i));}
            preferences.edit().putString(CLE_HISTORIQUE, tableau.toString()).apply();
        } catch (Exception e) {
            // Erreur de sauvegarde.
        }
    }
    private void chargerHistorique() {
        historique.clear();
        String contenu = preferences.getString(CLE_HISTORIQUE, "[]");
        try {
            JSONArray tableau = new JSONArray(contenu);
            for (int i = 0; i < tableau.length(); i++) {
                String texte = tableau.optString(i, "");
                if (texte.length() > 0) {historique.add(texte);}
            }
        } catch (Exception e) {historique.clear();}
    }
}

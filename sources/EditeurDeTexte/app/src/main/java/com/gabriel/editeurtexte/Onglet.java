package com.gabriel.editeurtexte;
import android.content.Context;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
public class Onglet {
    public String nom;
    public String contenu;
    public Uri uri;
    public boolean modifie;
    public EditText vue;
    public ScrollView scrollVue;
    public HorizontalScrollView scrollHorizontal;
    public int positionScroll = 0;
    public int positionCurseur = 0;
    public Onglet(String nom) {
        this.nom = nom;
        this.contenu = "";
        this.uri = null;
        this.modifie = false;
        this.vue = null;
    }
    public String getNomAffiche() {return nom;}
    // Synchroniser le contenu depuis l'éditeur (avant fermeture ou enregistrement)
    public void synchroniserContenu() {
        if (vue != null) {contenu = vue.getText().toString();}
    }
    // Créer l'éditeur + les scrollviews au premier affichage.
    // largeur : largeur disponible du conteneur (<= 0 : largeur inconnue, on utilise MATCH_PARENT)
    public void creerVues(Context ctx, FrameLayout conteneur, float tailleTexte, int couleurTexte, boolean retourLigne, int largeur) {
        if (vue != null) {return;}
        vue = new EditText(ctx);
        vue.setGravity(Gravity.TOP | Gravity.LEFT);
        vue.setTextSize(tailleTexte);
        vue.setTextColor(couleurTexte);
        vue.setPadding(10, 10, 10, 10);
        vue.setMinimumWidth(0);
        vue.setTypeface(Typeface.MONOSPACE);
        vue.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        vue.setSingleLine(false);
        vue.setHorizontallyScrolling(!retourLigne);
        vue.setMinWidth(0);
        vue.setMaxWidth(Integer.MAX_VALUE);
        vue.setHint("Saisissez votre texte ici...");
        vue.setBackgroundResource(android.R.color.transparent);
        vue.setText(contenu);
        modifie = false;
        // Marquer l'onglet comme modifié (le texte vit dans l'EditText)
        vue.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {modifie = true;}
                @Override
                public void afterTextChanged(Editable s) {}
            });
        // ScrollView horizontal (extérieur)
        scrollHorizontal = new HorizontalScrollView(ctx);
        scrollHorizontal.setFillViewport(true);
        scrollHorizontal.setHorizontalScrollBarEnabled(true);
        scrollHorizontal.setScrollbarFadingEnabled(false);
        scrollHorizontal.setOverScrollMode(View.OVER_SCROLL_NEVER);
        // ScrollView vertical (intérieur)
        scrollVue = new ScrollView(ctx);
        scrollVue.setFillViewport(true);
        scrollVue.setVerticalScrollBarEnabled(true);
        scrollVue.setScrollbarFadingEnabled(false);
        // Largeur de l'éditeur
        int l = largeur > 0 ? largeur : (retourLigne ? ScrollView.LayoutParams.MATCH_PARENT : ScrollView.LayoutParams.WRAP_CONTENT);
        vue.setLayoutParams(new ScrollView.LayoutParams(l, ScrollView.LayoutParams.WRAP_CONTENT));
        scrollVue.addView(vue);
        scrollHorizontal.addView(scrollVue, new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.MATCH_PARENT));
        conteneur.addView(scrollHorizontal, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }
    // Recalculer la largeur de l'éditeur (appelé quand le conteneur change de taille)
    public void appliquerLargeur(boolean retourLigne, int largeur) {
        if (vue == null) {return;}
        if (retourLigne) {
            vue.setMinWidth(0);
            vue.setMaxWidth(Integer.MAX_VALUE);
            vue.setLayoutParams(new ScrollView.LayoutParams(largeur, ScrollView.LayoutParams.WRAP_CONTENT));
        } else {
            vue.setMinWidth(largeur);
            vue.setMaxWidth(Integer.MAX_VALUE);
            vue.setLayoutParams(new ScrollView.LayoutParams(ScrollView.LayoutParams.WRAP_CONTENT, ScrollView.LayoutParams.WRAP_CONTENT));
        }
        vue.requestLayout();
        if (scrollVue != null) {scrollVue.requestLayout();}
        if (scrollHorizontal != null) {scrollHorizontal.requestLayout();}
    }
    // Détruire les vues (à la fermeture de l'onglet)
    public void detruireVues(FrameLayout conteneur) {
        if (vue != null) {
            conteneur.removeView(scrollHorizontal);
            vue = null;
            scrollVue = null;
            scrollHorizontal = null;
        }
    }
}

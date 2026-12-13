package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ToggleButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.ScrollView;
import java.util.ArrayList;
// Détient l'état du style (taille, couleurs, opacité, retour à la ligne) et le panneau de réglages.
public class OptionsStyle {
    public float tailleTexte = 16;
    public int opaciteFond = 100;
    public boolean themeSombre = true;
    public int couleurFond = Color.BLACK;
    public int couleurTexte = Color.WHITE;
    public boolean retourLigne = true;
    private final Activity activity;
    private final LinearLayout layoutPrincipal;
    private GestionnaireOnglets gestion;
    public OptionsStyle(Activity activity, LinearLayout layoutPrincipal) {
        this.activity = activity;
        this.layoutPrincipal = layoutPrincipal;
    }
    // À appeler après la création du GestionnaireOnglets
    public void setGestion(GestionnaireOnglets gestion) {this.gestion = gestion;}
    public void charger() {
        SharedPreferences prefs = activity.getSharedPreferences("StyleEditeur", Activity.MODE_PRIVATE);
        tailleTexte = prefs.getFloat("tailleTexte", 16);
        opaciteFond = prefs.getInt("opaciteFond", 100);
        themeSombre = prefs.getBoolean("themeSombre", true);
        couleurFond = prefs.getInt("couleurFond", Color.BLACK);
        couleurTexte = prefs.getInt("couleurTexte", Color.WHITE);
        retourLigne = prefs.getBoolean("retourLigne", true);
        appliquer();
    }
    public void sauvegarder() {
        SharedPreferences prefs = activity.getSharedPreferences("StyleEditeur", Activity.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putFloat("tailleTexte", tailleTexte);
        editor.putInt("opaciteFond", opaciteFond);
        editor.putBoolean("themeSombre", themeSombre);
        editor.putInt("couleurFond", couleurFond);
        editor.putInt("couleurTexte", couleurTexte);
        editor.putBoolean("retourLigne", retourLigne);
        editor.commit();
    }
    // Appliquer les couleurs au layout principal et aux éditeurs existants
    public void appliquer() {
        int alpha = (int) (opaciteFond * 255 / 100);
        int fond = Color.argb(alpha, Color.red(couleurFond), Color.green(couleurFond), Color.blue(couleurFond));
        layoutPrincipal.setBackgroundColor(fond);
        // Les onglets ne sont pas encore créés au premier chargement
        if (gestion == null) {return;}
        ArrayList<Onglet> onglets = gestion.onglets;
        for (int i = 0; i < onglets.size(); i++) {
            Onglet o = onglets.get(i);
            if (o.vue != null) {
                o.vue.setBackgroundColor(Color.TRANSPARENT);
                o.vue.setTextColor(couleurTexte);
                if (android.os.Build.VERSION.SDK_INT >= 29) {o.vue.setTextCursorDrawable(null);}
            }
        }
    }
    // Popup de réglages du style
    public void ouvrir() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 10, 20, 10);
        final ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(layout);
        // Taille du texte
        final TextView titreTailleView = new TextView(activity);
        titreTailleView.setText("Taille du texte : " + (int) tailleTexte + " sp");
        titreTailleView.setTextSize(15);
        final SeekBar sliderTaille = new SeekBar(activity);
        sliderTaille.setMax(40);
        sliderTaille.setProgress((int) tailleTexte - 8);
        sliderTaille.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    tailleTexte = progress + 8;
                    for (int i = 0; i < gestion.onglets.size(); i++) {
                        Onglet o = gestion.onglets.get(i);
                        if (o.vue != null) {o.vue.setTextSize(tailleTexte);}
                    }
                    sauvegarder();
                    titreTailleView.setText("Taille du texte : " + (int) tailleTexte + " sp");
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        layout.addView(titreTailleView);
        layout.addView(sliderTaille);
        // Désactiver le retour à la ligne
        final ToggleButton caseRetourLigne = new ToggleButton(activity);
        caseRetourLigne.setTextOn("Défilement horizontal");
        caseRetourLigne.setTextOff("Retour auto à la ligne");
        caseRetourLigne.setChecked(!retourLigne);
        caseRetourLigne.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    retourLigne = !isChecked;
                    for (int i = 0; i < gestion.onglets.size(); i++) {
                        Onglet o = gestion.onglets.get(i);
                        if (o.vue != null) {
                            o.vue.setHorizontallyScrolling(!retourLigne);
                            if (retourLigne) {o.scrollHorizontal.scrollTo(0, 0);}
                        }
                    }
                    gestion.actualiserLargeurs();
                    sauvegarder();
                }
            });
        layout.addView(caseRetourLigne);
        // Opacité du fond
        final TextView titreOpacite = new TextView(activity);
        titreOpacite.setText("Opacité du fond : " + opaciteFond + " %");
        titreOpacite.setTextSize(15);
        titreOpacite.setPadding(0, 20, 0, 0);
        SeekBar sliderOpacite = new SeekBar(activity);
        sliderOpacite.setMax(100);
        sliderOpacite.setProgress(opaciteFond);
        sliderOpacite.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    opaciteFond = progress;
                    appliquer();
                    sauvegarder();
                    titreOpacite.setText("Opacité du fond : " + progress + " %");
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        layout.addView(titreOpacite);
        layout.addView(sliderOpacite);
        // ToggleButton clair / sombre
        final ToggleButton btnTheme = new ToggleButton(activity);
        btnTheme.setTextOn("Mode sombre");
        btnTheme.setTextOff("Mode clair");
        btnTheme.setChecked(themeSombre);
        btnTheme.setOnCheckedChangeListener(
            new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    themeSombre = isChecked;
                    if (themeSombre) {
                        couleurFond = Color.BLACK;
                        couleurTexte = Color.WHITE;
                    } else {
                        couleurFond = Color.WHITE;
                        couleurTexte = Color.BLACK;
                    }
                    appliquer();
                    sauvegarder();
                }
            }
        );
        layout.addView(btnTheme);
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle("Style de l'éditeur")
            .setView(scroll)
            .setPositiveButton("Fermer", null)
            .create();
        dialog.show();
    }
}

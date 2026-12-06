package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;
// Gère la liste des onglets : création, affichage, barre d'onglets, liste filtrable, fermeture et déplacement (boutons flèche).
public class GestionnaireOnglets {
    public interface Ecouteur {
        // Appelé à chaque changement d'onglet actif (pour mettre à jour zoneTexte, gestionLignes, Dessin...)
        void onOngletChange(Onglet onglet);
        // Appelé quand l'utilisateur demande d'enregistrer tous les onglets
        void surToutEnregistrer();
    }
    public final ArrayList<Onglet> onglets = new ArrayList<Onglet>();
    public int actif = -1;
    private final Activity activity;
    private final FrameLayout conteneurEditeur;
    private final LinearLayout listeOnglets;
    private final HorizontalScrollView scrollOnglets;
    private final OptionsStyle style;
    private final Ecouteur ecouteur;
    public GestionnaireOnglets(Activity activity, FrameLayout conteneurEditeur, LinearLayout listeOnglets, HorizontalScrollView scrollOnglets, OptionsStyle style, Ecouteur ecouteur) {
        this.activity = activity;
        this.conteneurEditeur = conteneurEditeur;
        this.listeOnglets = listeOnglets;
        this.scrollOnglets = scrollOnglets;
        this.style = style;
        this.ecouteur = ecouteur;
    }
    public Onglet actuel() {
        if (actif >= 0 && actif < onglets.size()) {return onglets.get(actif);}
        return null;
    }
    public int compter() {return onglets.size();}
    public EditText zoneTexte() {
        Onglet o = actuel();
        return o == null ? null : o.vue;
    }
    // Créer un onglet vide
    public void creer() {
        onglets.add(new Onglet("Sans titre " + (onglets.size() + 1)));
        afficher(onglets.size() - 1);
        actualiserBarre();
        actualiserLargeurs();
    }
    // Créer un onglet contenant déjà un texte (partage de texte)
    public void creerAvecTexte(String texte) {
        creer();
        Onglet onglet = actuel();
        onglet.contenu = texte;
        onglet.vue.setText(texte);
        onglet.modifie = false;
    }
    // Afficher l'onglet d'index donné
    public void afficher(int index) {
        if (index < 0 || index >= onglets.size()) {return;}
        // Effacer la sélection de dessin
        if (Dessin.instance != null) {Dessin.instance.effacerSelection();}
        // Sauvegarder la position de l'ancien onglet
        Onglet ancien = actuel();
        if (ancien != null) {
            if (ancien.vue != null) {ancien.positionCurseur = ancien.vue.getSelectionStart();}
            if (ancien.scrollVue != null) {ancien.positionScroll = ancien.scrollVue.getScrollY();}
        }
        actif = index;
        final Onglet onglet = onglets.get(index);
        // Créer les vues au premier affichage
        int largeur = conteneurEditeur.getWidth() - conteneurEditeur.getPaddingLeft() - conteneurEditeur.getPaddingRight();
        onglet.creerVues(activity, conteneurEditeur, style.tailleTexte, style.couleurTexte, style.retourLigne, largeur);
        // Afficher uniquement le conteneur de l'onglet actif
        for (int i = 0; i < onglets.size(); i++) {
            Onglet o = onglets.get(i);
            if (o.scrollHorizontal != null) {o.scrollHorizontal.setVisibility(i == index ? View.VISIBLE : View.GONE);}
        }
        // Restaurer le curseur et le focus
        final EditText editeur = onglet.vue;
        editeur.post(new Runnable() {
                @Override
                public void run() {
                    editeur.requestFocus();
                    editeur.setSelection(Math.min(onglet.positionCurseur, editeur.length()));
                }
            });
        // Restaurer la position du défilement après affichage
        final ScrollView scroll = onglet.scrollVue;
        scroll.post(new Runnable() {
                @Override
                public void run() {scroll.scrollTo(0, onglet.positionScroll);}
            });
        actualiserBarre();
        // Prévenir l'activity (zoneTexte, gestionLignes, Dessin...)
        if (ecouteur != null) {ecouteur.onOngletChange(onglet);}
    }
    // Recalculer les largeurs de tous les éditeurs
    public void actualiserLargeurs() {
        conteneurEditeur.post(new Runnable() {
                @Override
                public void run() {
                    int largeur = conteneurEditeur.getWidth() - conteneurEditeur.getPaddingLeft() - conteneurEditeur.getPaddingRight();
                    if (largeur <= 0) {return;}
                    for (int i = 0; i < onglets.size(); i++) {onglets.get(i).appliquerLargeur(style.retourLigne, largeur);}
                }
            });
    }
    // Fermer un onglet (avec confirmation si modifié)
    public void fermer(final int index) {
        if (index < 0 || index >= onglets.size()) {return;}
        final Onglet onglet = onglets.get(index);
        onglet.synchroniserContenu();
        if (onglet.modifie) {
            new AlertDialog.Builder(activity)
                .setTitle("Fermer l'onglet")
                .setMessage("Les modifications de " + onglet.nom + " ne sont pas enregistrées.")
                .setPositiveButton("Fermer",
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {supprimer(index);}
                })
                .setNegativeButton("Annuler", null)
                .show();
        } else {supprimer(index);}
    }
    public void supprimer(int index) {
        Onglet supprime = onglets.get(index);
        supprime.detruireVues(conteneurEditeur);
        onglets.remove(index);
        if (onglets.size() == 0) {
            actif = -1;
            creer();
        } else if (index == actif) {
            actif = -1;
            afficher(Math.min(index, onglets.size() - 1));
        } else if (index < actif) {
            actif--;
            afficher(actif);
        } else {actualiserBarre();}
    }
    // Déplacer un onglet de "de" vers "vers" (boutons flèche)
    public void deplacer(int de, int vers) {
        if (de < 0 || de >= onglets.size()) {return;}
        vers = Math.max(0, Math.min(vers, onglets.size() - 1));
        if (de == vers) {return;}
        Onglet o = onglets.remove(de);
        onglets.add(vers, o);
        // Mettre à jour l'index de l'onglet actif
        if (de == actif) {actif = vers;}
        else if (de < actif && vers >= actif) {actif--;}
        else if (de > actif && vers <= actif) {actif++;}
        actualiserBarre();
    }
    // Barre d'onglets au-dessus de l'éditeur
    public void actualiserBarre() {
        listeOnglets.removeAllViews();
        for (int i = 0; i < onglets.size(); i++) {
            final int index = i;
            final Onglet onglet = onglets.get(i);
            LinearLayout conteneur = new LinearLayout(activity);
            conteneur.setOrientation(LinearLayout.HORIZONTAL);
            conteneur.setGravity(Gravity.CENTER_VERTICAL);
            if (i == actif) {conteneur.setBackgroundColor(0xff444444);}
            else {conteneur.setBackgroundColor(0xff000000);}
            TextView titre = new TextView(activity);
            titre.setText(onglet.getNomAffiche());
            int largeurMax = (int) (180 * activity.getResources().getDisplayMetrics().density);
            titre.setMaxWidth(largeurMax);
            titre.setSingleLine(true);
            titre.setEllipsize(TextUtils.TruncateAt.END);
            titre.setTextColor(Color.WHITE);
            titre.setTextSize(13);
            titre.setGravity(Gravity.CENTER);
            titre.setPadding(12, 0, 8, 0);
            titre.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {afficher(index);}
                });
            Button fermer = new Button(activity);
            fermer.setText("x");
            fermer.setTextSize(11);
            fermer.setMinWidth(0);
            fermer.setMinimumWidth(0);
            fermer.setPadding(5, 0, 5, 0);
            fermer.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {fermer(index);}
                });
            conteneur.addView(titre, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT));
            conteneur.addView(fermer, new LinearLayout.LayoutParams(38, LinearLayout.LayoutParams.MATCH_PARENT));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT);
            params.setMargins(2, 2, 2, 2);
            listeOnglets.addView(conteneur, params);
        }
        // scrollOnglets.post(new Runnable() {@Override public void run() {scrollOnglets.fullScroll(View.FOCUS_RIGHT);}});
    }
    // Popup : liste des onglets filtrable, avec déplacement (↑ / ↓) et fermeture
    public void ouvrirListe() {
        final LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        final EditText champFiltre = new EditText(activity);
        champFiltre.setHint("Filtrer les onglets...");
        champFiltre.setSingleLine(true);
        layout.addView(champFiltre);
        final LinearLayout liste = new LinearLayout(activity);
        liste.setOrientation(LinearLayout.VERTICAL);
        final ScrollView scroll = new ScrollView(activity);
        scroll.addView(liste);
        layout.addView(scroll);
        final AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle("Onglets")
            .setView(layout)
            .setPositiveButton("Tout enregistrer",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    if (ecouteur != null) {ecouteur.surToutEnregistrer();}
                }
            })
            .setNegativeButton("Fermer", null)
            .create();
        // Reconstruire la liste à chaque frappe
        champFiltre.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override
                public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override
                public void afterTextChanged(Editable s) {
                    liste.removeAllViews();
                    String filtreTexte = s.toString().toLowerCase(Locale.getDefault());
                    int affiches = 0;
                    for (int i = 0; i < onglets.size(); i++) {
                        if (onglets.get(i).nom.toLowerCase(Locale.getDefault()).contains(filtreTexte)) {
                            final int index = i;
                            LinearLayout ligne = new LinearLayout(activity);
                            ligne.setOrientation(LinearLayout.HORIZONTAL);
                            ligne.setGravity(Gravity.CENTER_VERTICAL);
                            TextView titre = new TextView(activity);
                            titre.setText((i == actif ? "● " : "") + onglets.get(i).nom);
                            titre.setTextSize(15);
                            titre.setPadding(10, 10, 0, 10);
                            ligne.addView(titre, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                            Button monter = new Button(activity);
                            monter.setText("↑");
                            monter.setTextSize(11);
                            monter.setEnabled(index > 0);
                            monter.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        deplacer(index, index - 1);
                                        champFiltre.setText(champFiltre.getText());
                                    }
                                });
                            Button descendre = new Button(activity);
                            descendre.setText("↓");
                            descendre.setTextSize(11);
                            descendre.setEnabled(index < onglets.size() - 1);
                            descendre.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        deplacer(index, index + 1);
                                        champFiltre.setText(champFiltre.getText());
                                    }
                                });
                            Button fermer = new Button(activity);
                            fermer.setText("X");
                            fermer.setTextSize(11);
                            fermer.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        fermer(index);
                                        champFiltre.setText(champFiltre.getText());
                                    }
                                });
                            titre.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        afficher(index);
                                        dialog.dismiss();
                                    }
                                });
                            ligne.addView(monter);
                            ligne.addView(descendre);
                            ligne.addView(fermer);
                            liste.addView(ligne);
                            affiches++;
                        }
                    }
                    if (affiches == 0) {
                        TextView vide = new TextView(activity);
                        vide.setText("Aucun onglet");
                        vide.setPadding(10, 10, 10, 10);
                        liste.addView(vide);
                    }
                }
            });
        champFiltre.setText(" ");
        champFiltre.setText("");
        dialog.show();
    }
}

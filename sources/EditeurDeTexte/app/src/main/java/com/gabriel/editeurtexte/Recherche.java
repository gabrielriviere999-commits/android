package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
// Recherche et remplacement : dans l'onglet actif et dans tous les onglets.
public class Recherche {
    private final Activity activity;
    private final GestionnaireOnglets gestion;
    private String derniereRecherche = "";
    private String dernierRemplacement = "";
    private boolean derniereCasse = false;
    public Recherche(Activity activity, GestionnaireOnglets gestion) {
        this.activity = activity;
        this.gestion = gestion;
    }
    public void ouvrir() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(15, 5, 15, 5);
        final ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(layout);
        final EditText champRecherche = new EditText(activity);
        champRecherche.setHint("Rechercher le texte...");
        champRecherche.setTextSize(15);
        champRecherche.setSingleLine(false);
        champRecherche.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        champRecherche.setGravity(Gravity.TOP | Gravity.LEFT);
        champRecherche.setMaxLines(5);
        final EditText champRemplacement = new EditText(activity);
        champRemplacement.setHint("Remplacer par...");
        champRemplacement.setTextSize(15);
        champRemplacement.setSingleLine(false);
        champRemplacement.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        champRemplacement.setGravity(Gravity.TOP | Gravity.LEFT);
        champRemplacement.setMaxLines(5);
        final CheckBox casse = new CheckBox(activity);
        casse.setText("Respecter la casse");
        layout.addView(champRecherche);
        layout.addView(champRemplacement);
        layout.addView(casse);
        champRecherche.setText(derniereRecherche);
        champRemplacement.setText(dernierRemplacement);
        casse.setChecked(derniereCasse);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        // --- Ligne 1 ---
        LinearLayout ligne1 = new LinearLayout(activity);
        ligne1.setOrientation(LinearLayout.HORIZONTAL);
        Button btnChercherPrecedent = new Button(activity);
        btnChercherPrecedent.setText("Précédent");
        ligne1.addView(btnChercherPrecedent, params);
        Button btnChercherSuivant = new Button(activity);
        btnChercherSuivant.setText("Suivant");
        ligne1.addView(btnChercherSuivant, params);
        // --- Ligne 2 ---
        LinearLayout ligne2 = new LinearLayout(activity);
        ligne2.setOrientation(LinearLayout.HORIZONTAL);
        Button btnRemplacer = new Button(activity);
        btnRemplacer.setText("Remplacer");
        ligne2.addView(btnRemplacer, params);
        Button btnTout = new Button(activity);
        btnTout.setText("Remplacer tout");
        ligne2.addView(btnTout, params);
        // --- Ligne 3 ---
        LinearLayout ligne3 = new LinearLayout(activity);
        ligne3.setOrientation(LinearLayout.HORIZONTAL);
        Button btnRechercherToutOnglets = new Button(activity);
        btnRechercherToutOnglets.setText("Rechercher tout onglets");
        ligne3.addView(btnRechercherToutOnglets, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // --- Ligne 4 ---
        LinearLayout ligne4 = new LinearLayout(activity);
        ligne4.setOrientation(LinearLayout.HORIZONTAL);
        Button btnToutOnglets = new Button(activity);
        btnToutOnglets.setText("Remplacer tout onglets");
        ligne4.addView(btnToutOnglets, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        layout.addView(ligne1);
        layout.addView(ligne2);
        layout.addView(ligne3);
        layout.addView(ligne4);
        final AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle("Rechercher et remplacer")
            .setView(scroll)
            .setNegativeButton("Fermer", null)
            .create();
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface d) {
                    derniereRecherche = champRecherche.getText().toString();
                    dernierRemplacement = champRemplacement.getText().toString();
                    derniereCasse = casse.isChecked();
                }
            });
        btnChercherPrecedent.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String recherche = champRecherche.getText().toString();
                    if (recherche.length() == 0) {return;}
                    rechercherTextePrecedent(recherche, casse.isChecked());
                }
            });
        btnChercherSuivant.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String recherche = champRecherche.getText().toString();
                    if (recherche.length() == 0) {return;}
                    rechercherTexteSuivant(recherche, casse.isChecked());
                }
            });
        btnRemplacer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String recherche = champRecherche.getText().toString();
                    String remplacement = champRemplacement.getText().toString();
                    if (recherche.length() == 0) {return;}
                    remplacerTexte(recherche, remplacement, casse.isChecked());
                }
            });
        btnTout.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String recherche = champRecherche.getText().toString();
                    String remplacement = champRemplacement.getText().toString();
                    if (recherche.length() == 0) {return;}
                    remplacerTout(recherche, remplacement, casse.isChecked());
                }
            });
        btnRechercherToutOnglets.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String recherche = champRecherche.getText().toString();
                    if (recherche.length() == 0) {
                        Toast.makeText(activity, "Saisissez un texte à rechercher", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    rechercherToutOnglets(recherche, casse.isChecked());
                }
            });
        btnToutOnglets.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String recherche = champRecherche.getText().toString();
                    String remplacement = champRemplacement.getText().toString();
                    if (recherche.length() == 0) {return;}
                    remplacerToutOnglets(recherche, remplacement, casse.isChecked());
                }
            });
        dialog.show();
    }
    private int trouverTexte(String texte, String recherche, int depart, boolean respecterCasse) {
        if (recherche.length() == 0) {return -1;}
        int longueur = texte.length();
        int taille = recherche.length();
        for (int i = depart; i <= longueur - taille; i++) {
            if (texte.regionMatches(!respecterCasse, i, recherche, 0, taille)) {return i;}
        }
        return -1;
    }
    private void rechercherTextePrecedent(String recherche, boolean respecterCasse) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        String texte = zoneTexte.getText().toString();
        int depart = zoneTexte.getSelectionStart() - 1;
        int position = -1;
        for (int i = Math.min(depart, texte.length() - recherche.length());
             i >= 0; i--) {
            if (texte.regionMatches(!respecterCasse, i, recherche, 0, recherche.length())) {
                position = i;
                break;
            }
        }
        if (position == -1) {
            for (int i = texte.length() - recherche.length();
                 i > depart; i--) {
                if (texte.regionMatches(!respecterCasse, i, recherche, 0, recherche.length())) {
                    position = i;
                    break;
                }
            }
        }
        if (position != -1) {
            zoneTexte.requestFocus();
            zoneTexte.setSelection(position, position + recherche.length());
        }
        else {Toast.makeText(activity, "Texte introuvable", Toast.LENGTH_SHORT).show();}
    }
    private void rechercherTexteSuivant(String recherche, boolean respecterCasse) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        String texte = zoneTexte.getText().toString();
        int depart = zoneTexte.getSelectionEnd();
        int position = trouverTexte(texte, recherche, depart, respecterCasse);
        if (position == -1 && depart > 0) {position = trouverTexte(texte, recherche, 0, respecterCasse);}
        if (position != -1) {
            zoneTexte.requestFocus();
            zoneTexte.setSelection(position, position + recherche.length());
        }
        else {Toast.makeText(activity, "Texte introuvable", Toast.LENGTH_SHORT).show();}
    }
    private void remplacerTexte(String recherche, String remplacement, boolean respecterCasse) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        String texte = zoneTexte.getText().toString();
        int debut = zoneTexte.getSelectionStart();
        int fin = zoneTexte.getSelectionEnd();
        boolean selectionValide = false;
        if (debut >= 0 && fin >= debut && fin - debut == recherche.length()) {selectionValide = texte.regionMatches(!respecterCasse, debut, recherche, 0, recherche.length());}
        if (!selectionValide) {
            int position = trouverTexte(texte, recherche, Math.max(0, zoneTexte.getSelectionEnd()), respecterCasse);
            if (position == -1) {position = trouverTexte(texte, recherche, 0, respecterCasse);}
            if (position == -1) {
                Toast.makeText(activity, "Texte introuvable", Toast.LENGTH_SHORT).show();
                return;
            }
            debut = position;
            fin = position + recherche.length();
        }
        zoneTexte.getText().replace(debut, fin, remplacement);
        int nouvellePosition = debut + remplacement.length();
        if (nouvellePosition <= zoneTexte.length()) {zoneTexte.setSelection(nouvellePosition);}
        Toast.makeText(activity, "Remplacement effectué", Toast.LENGTH_SHORT).show();
    }
    private void remplacerTout(String recherche, String remplacement, boolean respecterCasse) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        String texte = zoneTexte.getText().toString();
        StringBuilder resultat = new StringBuilder();
        int position = 0;
        int nombre = 0;
        while (position < texte.length()) {
            int trouve = trouverTexte(texte, recherche, position, respecterCasse);
            if (trouve == -1) {
                resultat.append(texte.substring(position));
                break;
            }
            resultat.append(texte.substring(position, trouve));
            resultat.append(remplacement);
            position = trouve + recherche.length();
            nombre++;
        }
        if (nombre > 0) {
            zoneTexte.getText().replace(0, zoneTexte.length(), resultat.toString());
            Toast.makeText(activity, nombre + " remplacement(s) effectué(s)", Toast.LENGTH_LONG).show();
        } else {Toast.makeText(activity, "Aucune occurrence trouvée", Toast.LENGTH_SHORT).show();}
    }
    // Rechercher toutes les occurrences dans tous les onglets ouverts
    private void rechercherToutOnglets(String recherche, boolean respecterCasse) {
        if (recherche.length() == 0) {return;}
        StringBuilder resultat = new StringBuilder();
        int total = 0;
        for (int i = 0; i < gestion.onglets.size(); i++) {
            Onglet onglet = gestion.onglets.get(i);
            String texte;
            if (onglet.vue != null) {texte = onglet.vue.getText().toString();}
            else {texte = onglet.contenu;}
            int position = 0;
            int nombre = 0;
            while (position <= texte.length() - recherche.length()) {
                int trouve = trouverTexte(texte, recherche, position, respecterCasse);
                if (trouve == -1) {break;}
                int numeroLigne = 1;
                for (int j = 0; j < trouve; j++) {
                    if (texte.charAt(j) == '\n') {numeroLigne++;}
                }
                String contenuOccurrence = texte.substring(trouve, trouve + recherche.length());
                if (nombre == 0) {
                    resultat.append("\n");
                    resultat.append("=== ");
                    resultat.append(onglet.nom);
                    resultat.append(" ===\n");
                }
                resultat.append("Ligne ");
                resultat.append(numeroLigne);
                resultat.append(" :\n");
                resultat.append(contenuOccurrence);
                resultat.append("\n\n");
                nombre++;
                total++;
                position = trouve + recherche.length();
            }
        }
        if (total == 0) {
            Toast.makeText(activity, "Aucune occurrence trouvée dans les onglets", Toast.LENGTH_SHORT).show();
            return;
        }
        TextView affichage = new TextView(activity);
        affichage.setText(total + " occurrence(s) trouvée(s)\n" + resultat.toString());
        affichage.setTextSize(14);
        affichage.setPadding(15, 15, 15, 15);
        affichage.setTextIsSelectable(true);
        affichage.setTypeface(Typeface.MONOSPACE);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(affichage);
        new AlertDialog.Builder(activity)
            .setTitle("Résultats de recherche")
            .setView(scroll)
            .setPositiveButton("Fermer", null)
            .show();
    }
    // Remplacer toutes les occurrences dans tous les onglets ouverts
    private void remplacerToutOnglets(String recherche, String remplacement, boolean respecterCasse) {
        if (recherche.length() == 0) {return;}
        int totalRemplacements = 0;
        for (int i = 0; i < gestion.onglets.size(); i++) {
            Onglet onglet = gestion.onglets.get(i);
            String texte;
            if (onglet.vue != null) {texte = onglet.vue.getText().toString();}
            else {texte = onglet.contenu;}
            StringBuilder resultat = new StringBuilder();
            int position = 0;
            int nombre = 0;
            while (position < texte.length()) {
                int trouve = trouverTexte(texte, recherche, position, respecterCasse);
                if (trouve == -1) {
                    resultat.append(texte.substring(position));
                    break;
                }
                resultat.append(texte.substring(position, trouve));
                resultat.append(remplacement);
                position = trouve + recherche.length();
                nombre++;
            }
            if (nombre > 0) {
                String nouveauTexte = resultat.toString();
                onglet.contenu = nouveauTexte;
                if (onglet.vue != null) {onglet.vue.getText().replace(0, onglet.vue.length(), nouveauTexte);}
                totalRemplacements += nombre;
            }
        }
        if (totalRemplacements > 0) {
            gestion.actualiserBarre();
            Toast.makeText(activity, totalRemplacements + " remplacement(s) effectué(s) dans tous les onglets", Toast.LENGTH_LONG).show();
        } else {Toast.makeText(activity, "Aucune occurrence trouvée dans les onglets", Toast.LENGTH_SHORT).show();}
    }
}

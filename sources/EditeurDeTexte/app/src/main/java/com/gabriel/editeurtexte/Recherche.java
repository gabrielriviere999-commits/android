package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import java.text.Normalizer;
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
    private boolean dernierIgnorerAccents = false;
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
        final CheckBox ignorerAccents = new CheckBox(activity);
        ignorerAccents.setText("Ignorer les accents");
        layout.addView(champRecherche);
        layout.addView(champRemplacement);
        layout.addView(casse);
        layout.addView(ignorerAccents);
        champRecherche.setText(derniereRecherche);
        champRemplacement.setText(dernierRemplacement);
        casse.setChecked(derniereCasse);
        ignorerAccents.setChecked(dernierIgnorerAccents);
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
        Button btnSelection = new Button(activity);
        btnSelection.setText("Remplacer sélection");
        ligne3.addView(btnSelection, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // --- Ligne 4 ---
        LinearLayout ligne4 = new LinearLayout(activity);
        ligne4.setOrientation(LinearLayout.HORIZONTAL);
        Button btnRechercherToutOnglets = new Button(activity);
        btnRechercherToutOnglets.setText("Rechercher tout onglets");
        ligne4.addView(btnRechercherToutOnglets, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // --- Ligne 5 ---
        LinearLayout ligne5 = new LinearLayout(activity);
        ligne5.setOrientation(LinearLayout.HORIZONTAL);
        Button btnToutOnglets = new Button(activity);
        btnToutOnglets.setText("Remplacer tout onglets");
        ligne5.addView(btnToutOnglets, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        layout.addView(ligne1);
        layout.addView(ligne2);
        layout.addView(ligne3);
        layout.addView(ligne4);
        layout.addView(ligne5);
        final AlertDialog dialog = new AlertDialog.Builder(activity, R.style.AndroidAlertDialogTransparent)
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
                    dernierIgnorerAccents = ignorerAccents.isChecked();
                }
            });
        btnChercherPrecedent.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    OptionsRecherche options = creerOptions(champRecherche, champRemplacement, casse, ignorerAccents);
                    if (options.recherche.length() == 0) {return;}
                    rechercherTextePrecedent(options);
                }
            });
        btnChercherSuivant.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    OptionsRecherche options = creerOptions(champRecherche, champRemplacement, casse, ignorerAccents);
                    if (options.recherche.length() == 0) {return;}
                    rechercherTexteSuivant(options);
                }
            });
        btnRemplacer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    OptionsRecherche options = creerOptions(champRecherche, champRemplacement, casse, ignorerAccents);
                    if (options.recherche.length() == 0) {return;}
                    remplacerTexte(options);
                }
            });
        btnTout.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    OptionsRecherche options = creerOptions(champRecherche, champRemplacement, casse, ignorerAccents);
                    if (options.recherche.length() == 0) {return;}
                    remplacerTout(options);
                }
            });
        btnSelection.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    OptionsRecherche options = creerOptions(champRecherche, champRemplacement, casse, ignorerAccents);
                    if (options.recherche.length() == 0) {
                        Toast.makeText(activity, "Saisissez un texte à rechercher", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    remplacerToutSelection(options);
                }
            });
        btnRechercherToutOnglets.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    OptionsRecherche options = creerOptions(champRecherche, champRemplacement, casse, ignorerAccents);
                    if (options.recherche.length() == 0) {
                        Toast.makeText(activity, "Saisissez un texte à rechercher", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    rechercherToutOnglets(options);
                }
            });
        btnToutOnglets.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    OptionsRecherche options = creerOptions(champRecherche, champRemplacement, casse, ignorerAccents);
                    if (options.recherche.length() == 0) {return;}
                    remplacerToutOnglets(options);
                }
            });
        dialog.show();
    }
    private OptionsRecherche creerOptions(EditText champRecherche, EditText champRemplacement, CheckBox casse, CheckBox ignorerAccents) {
        return new OptionsRecherche(
            champRecherche.getText().toString(),
            champRemplacement.getText().toString(),
            casse.isChecked(),
            ignorerAccents.isChecked()
        );
    }    
    private String normaliserAccents(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
    private boolean correspond(String morceau, OptionsRecherche options) {
        String texteCompare = morceau;
        String rechercheCompare = options.recherche;
        if (options.ignorerAccents) {
            texteCompare = normaliserAccents(morceau);
            rechercheCompare = normaliserAccents(options.recherche);
        }
        if (options.respecterCasse) {return texteCompare.equals(rechercheCompare);}
        return texteCompare.equalsIgnoreCase(rechercheCompare);
    }
    private int trouverTexte(String texte, int depart, OptionsRecherche options) {
        if (options.recherche.length() == 0) {return -1;}
        if (!options.ignorerAccents) {
            for (int i = Math.max(0, depart);
                 i <= texte.length() - options.recherche.length(); i++) {
                if (texte.regionMatches(!options.respecterCasse, i, options.recherche, 0, options.recherche.length())) {
                    return i;
                }
            }
            return -1;
        }
        String rechercheNormalisee = normaliserAccents(options.recherche);
        for (int debut = Math.max(0, depart); debut < texte.length(); debut++) {
            for (int fin = debut + 1; fin <= texte.length(); fin++) {
                String morceau = normaliserAccents(texte.substring(debut, fin));
                if (morceau.length() == rechercheNormalisee.length()) {
                    if (correspond(texte.substring(debut, fin), options)) {return debut;}
                    break;
                }
                if (morceau.length() > rechercheNormalisee.length()) {break;}
            }
        }
        return -1;
    }
    private int longueurCorrespondance(String texte, int position, OptionsRecherche options) {
        if (!options.ignorerAccents) {return options.recherche.length();}
        String rechercheNormalisee = normaliserAccents(options.recherche);
        for (int fin = position + 1; fin <= texte.length(); fin++) {
            String morceau = texte.substring(position, fin);
            String morceauNormalise = normaliserAccents(morceau);
            if (morceauNormalise.length() == rechercheNormalisee.length() && correspond(morceau, options)) {
                return fin - position;
            }
            if (morceauNormalise.length() > rechercheNormalisee.length()) {break;}
        }
        return options.recherche.length();
    }
    private void rechercherTextePrecedent(OptionsRecherche options) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        String texte = zoneTexte.getText().toString();
        int depart = zoneTexte.getSelectionStart() - 1;
        int position = -1;
        int depuis = 0;
        // Chercher la dernière occurrence avant le curseur.
        while (depuis <= depart) {
            int trouve = trouverTexte(texte, depuis, options);
            if (trouve == -1 || trouve > depart) {break;}
            position = trouve;
            depuis = trouve + 1;
        }
        // Recommencer à la fin si aucune occurrence n'a été trouvée.
        if (position == -1) {
            depuis = Math.max(0, depart + 1);
            while (depuis < texte.length()) {
                int trouve = trouverTexte(texte, depuis, options);
                if (trouve == -1) {break;}
                position = trouve;
                depuis = trouve + 1;
            }
        }
        if (position != -1) {
            int longueur = longueurCorrespondance(texte, position, options);
            zoneTexte.requestFocus();
            zoneTexte.setSelection(position, position + longueur);
        } else {
            Toast.makeText(activity, "Texte introuvable", Toast.LENGTH_SHORT).show();
        }
    }
    private void rechercherTexteSuivant(OptionsRecherche options) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        String texte = zoneTexte.getText().toString();
        int depart = zoneTexte.getSelectionEnd();
        int position = trouverTexte(texte, depart, options);
        if (position == -1 && depart > 0) {position = trouverTexte(texte, 0, options);}
        if (position != -1) {
            int longueur = longueurCorrespondance(texte, position, options);
            zoneTexte.requestFocus();
            zoneTexte.setSelection(position, position + longueur);
        } else {
            Toast.makeText(activity, "Texte introuvable", Toast.LENGTH_SHORT).show();
        }
    }
    private void remplacerTexte(OptionsRecherche options) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        String texte = zoneTexte.getText().toString();
        int debut = zoneTexte.getSelectionStart();
        int fin = zoneTexte.getSelectionEnd();
        boolean selectionValide = false;
        if (debut >= 0 && fin > debut && fin <= texte.length()) {
            selectionValide = correspond(texte.substring(debut, fin), options);
        }
        if (!selectionValide) {
            int position = trouverTexte(texte, Math.max(0, zoneTexte.getSelectionEnd()), options);
            if (position == -1) {position = trouverTexte(texte, 0, options);}
            if (position == -1) {
                Toast.makeText(activity, "Texte introuvable", Toast.LENGTH_SHORT).show();
                return;
            }
            debut = position;
            fin = position + longueurCorrespondance(texte, position, options);
        }
        zoneTexte.getText().replace(debut, fin, options.remplacement);
        int nouvellePosition = debut + options.remplacement.length();
        if (nouvellePosition <= zoneTexte.length()) {zoneTexte.setSelection(nouvellePosition);}
        Toast.makeText(activity, "Remplacement effectué", Toast.LENGTH_SHORT).show();
    }
    private void remplacerTout(OptionsRecherche options) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        String texte = zoneTexte.getText().toString();
        StringBuilder resultat = new StringBuilder();
        int position = 0;
        int nombre = 0;
        while (position < texte.length()) {
            int trouve = trouverTexte(texte, position, options);
            if (trouve == -1) {
                resultat.append(texte.substring(position));
                break;
            }
            int longueur = longueurCorrespondance(texte, trouve, options);
            resultat.append(texte.substring(position, trouve));
            resultat.append(options.remplacement);
            position = trouve + longueur;
            nombre++;
        }
        if (nombre > 0) {
            zoneTexte.getText().replace(0, zoneTexte.length(), resultat.toString());
            Toast.makeText(activity, nombre + " remplacement(s) effectué(s)", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(activity, "Aucune occurrence trouvée", Toast.LENGTH_SHORT).show();
        }
    }
    // Remplacer toutes les occurrences uniquement dans la sélection
    private void remplacerToutSelection(OptionsRecherche options) {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        int debut = Math.min(zoneTexte.getSelectionStart(), zoneTexte.getSelectionEnd());
        int fin = Math.max(zoneTexte.getSelectionStart(), zoneTexte.getSelectionEnd());
        if (debut < 0 || fin <= debut) {
            Toast.makeText(activity, "Sélectionnez d'abord un texte", Toast.LENGTH_SHORT).show();
            return;
        }
        String selection = zoneTexte.getText().subSequence(debut, fin).toString();
        StringBuilder resultat = new StringBuilder();
        int position = 0;
        int nombre = 0;
        while (position < selection.length()) {
            int trouve = trouverTexte(selection, position, options);
            if (trouve == -1) {
                resultat.append(selection.substring(position));
                break;
            }
            int longueur = longueurCorrespondance(selection, trouve, options);
            resultat.append(selection.substring(position, trouve));
            resultat.append(options.remplacement);
            position = trouve + longueur;
            nombre++;
        }
        if (nombre > 0) {
            String nouveauTexte = resultat.toString();
            zoneTexte.getText().replace(debut, fin, nouveauTexte);
            zoneTexte.setSelection(debut, debut + nouveauTexte.length());
            Toast.makeText(activity, nombre + " remplacement(s) effectué(s) dans la sélection", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(activity, "Aucune occurrence trouvée dans la sélection", Toast.LENGTH_SHORT).show();
        }
    }
    // Rechercher toutes les occurrences dans tous les onglets ouverts
    private void rechercherToutOnglets(OptionsRecherche options) {
        StringBuilder resultat = new StringBuilder();
        int total = 0;
        for (int i = 0; i < gestion.onglets.size(); i++) {
            Onglet onglet = gestion.onglets.get(i);
            String texte = onglet.vue != null ? onglet.vue.getText().toString() : onglet.contenu;
            int position = 0;
            int nombre = 0;
            while (position < texte.length()) {
                int trouve = trouverTexte(texte, position, options);
                if (trouve == -1) {break;}
                int longueur = longueurCorrespondance(texte, trouve, options);
                int numeroLigne = 1;
                for (int j = 0; j < trouve; j++) {
                    if (texte.charAt(j) == '\n') {numeroLigne++;}
                }
                if (nombre == 0) {
                    resultat.append("\n=== ");
                    resultat.append(onglet.nom);
                    resultat.append(" ===\n");
                }
                resultat.append("Ligne ");
                resultat.append(numeroLigne);
                resultat.append(" :\n");
                resultat.append(texte.substring(trouve, trouve + longueur));
                resultat.append("\n\n");
                nombre++;
                total++;
                position = trouve + longueur;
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
    private void remplacerToutOnglets(OptionsRecherche options) {
        int totalRemplacements = 0;
        for (int i = 0; i < gestion.onglets.size(); i++) {
            Onglet onglet = gestion.onglets.get(i);
            String texte = onglet.vue != null ? onglet.vue.getText().toString() : onglet.contenu;
            StringBuilder resultat = new StringBuilder();
            int position = 0;
            int nombre = 0;
            while (position < texte.length()) {
                int trouve = trouverTexte(texte, position, options);
                if (trouve == -1) {
                    resultat.append(texte.substring(position));
                    break;
                }
                int longueur = longueurCorrespondance(texte, trouve, options);
                resultat.append(texte.substring(position, trouve));
                resultat.append(options.remplacement);
                position = trouve + longueur;
                nombre++;
            }
            if (nombre > 0) {
                String nouveauTexte = resultat.toString();
                onglet.contenu = nouveauTexte;
                if (onglet.vue != null) {
                    onglet.vue.getText().replace(0, onglet.vue.length(), nouveauTexte);
                }
                totalRemplacements += nombre;
            }
        }
        if (totalRemplacements > 0) {
            gestion.actualiserBarre();
            Toast.makeText(activity, totalRemplacements + " remplacement(s) effectué(s) dans tous les onglets", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(activity, "Aucune occurrence trouvée dans les onglets", Toast.LENGTH_SHORT).show();
        }
    }
    private static class OptionsRecherche {
        String recherche;
        String remplacement;
        boolean respecterCasse;
        boolean ignorerAccents;
        OptionsRecherche(String recherche, String remplacement, boolean respecterCasse, boolean ignorerAccents) {
            this.recherche = recherche;
            this.remplacement = remplacement;
            this.respecterCasse = respecterCasse;
            this.ignorerAccents = ignorerAccents;
        }
    }
}

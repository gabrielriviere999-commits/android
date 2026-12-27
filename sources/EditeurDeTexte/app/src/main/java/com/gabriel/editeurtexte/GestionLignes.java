package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import java.nio.charset.Charset;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.util.Base64;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Toast;
public class GestionLignes {
    private Activity activity;
    private EditText zoneTexte;
    public GestionLignes(Activity activity, EditText zoneTexte) {
        this.activity = activity;
        this.zoneTexte = zoneTexte;
    }
    public void actualiserEditeur(EditText zoneTexte) {this.zoneTexte = zoneTexte;}
    // Menu des actions sur les lignes
    public void ouvrirMenuLigne(View ancre) {
        PopupMenu menu = new PopupMenu(activity, ancre);
        menu.getMenu().add("Copier la ligne (presse-papiers)");
        menu.getMenu().add("Dupliquer la ligne");
        menu.getMenu().add("Supprimer la ligne");
        menu.getMenu().add("Pivoter les lignes");
        menu.getMenu().add("Ajouter / supprimer du texte sur les lignes");
        menu.getMenu().add("minuscules");
        menu.getMenu().add("MAJUSCULES");
        menu.getMenu().add("iNVERSER CASSE");
        menu.getMenu().add("Sans accents");
        menu.getMenu().add("Encoder en Base64");
        menu.getMenu().add("Décoder en Base64");
        menu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    String action = item.getTitle().toString();
                    if (action.equals("Copier la ligne (presse-papiers)")) {copierLigne();}
                    else if (action.equals("Dupliquer la ligne")) {dupliquerLigne();}
                    else if (action.equals("Supprimer la ligne")) {supprimerLigne();}
                    else if (action.equals("Pivoter les lignes")) {pivoterLignes();}
                    else if (action.equals("Ajouter / supprimer du texte sur les lignes")) {ouvrirModificationLignes();}
                    else if (action.equals("minuscules")) {changerCasse(0);}
                    else if (action.equals("MAJUSCULES")) {changerCasse(1);}
                    else if (action.equals("iNVERSER CASSE")) {changerCasse(2);}
                    else if (action.equals("Sans accents")) {supprimerAccentsSelection();}
                    else if (action.equals("Encoder en Base64")) {encoderBase64();}
                    else if (action.equals("Décoder en Base64")) {decoderBase64();}
                    return true;
                }
            });
        menu.show();
    }
    // Copier la ligne
    public void copierLigne() {
        int curseur = zoneTexte.getSelectionStart();
        if (curseur < 0) return;
        String texte = zoneTexte.getText().toString();
        int debut = texte.lastIndexOf("\n", curseur - 1) + 1;
        int fin = texte.indexOf("\n", curseur);
        if (fin == -1) fin = texte.length();
        String ligne = texte.substring(debut, fin);
        android.content.ClipboardManager pressePapier = (android.content.ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        android.content.ClipData clip = android.content.ClipData.newPlainText("Ligne", ligne);
        pressePapier.setPrimaryClip(clip);
        Toast.makeText(activity, "Ligne copiée !", Toast.LENGTH_SHORT).show();
    }
    // Dupliquer la ligne
    public void dupliquerLigne() {
        int curseur = zoneTexte.getSelectionStart();
        if (curseur < 0) return;
        String texte = zoneTexte.getText().toString();
        int debut = texte.lastIndexOf("\n", curseur - 1) + 1;
        int fin = texte.indexOf("\n", curseur);
        if (fin == -1) fin = texte.length();
        int positionHorizontale = curseur - debut;
        String ligne = texte.substring(debut, fin);
        zoneTexte.getText().insert(fin, "\n" + ligne);
        zoneTexte.setSelection(debut + positionHorizontale);
    }
    // Supprimer la ligne
    public void supprimerLigne() {
        int curseur = zoneTexte.getSelectionStart();
        if (curseur < 0) return;
        String texte = zoneTexte.getText().toString();
        int debut = texte.lastIndexOf("\n", curseur - 1) + 1;
        int fin = texte.indexOf("\n", curseur);
        if (fin == -1) {
            fin = texte.length();
            if (debut > 0) debut--;
        } else {fin++;}
        zoneTexte.getText().delete(debut, fin);
        zoneTexte.setSelection(Math.min(debut, zoneTexte.length()));
    }
    // Échanger la ligne actuelle avec celle du dessus
    public void pivoterLignes() {
        int curseur = zoneTexte.getSelectionStart();
        if (curseur < 0) return;
        String texte = zoneTexte.getText().toString();
        int debut = texte.lastIndexOf("\n", curseur - 1) + 1;
        if (debut == 0) {
            Toast.makeText(activity, "Aucune ligne au-dessus", Toast.LENGTH_SHORT).show();
            return;
        }
        int debutPrecedent = texte.lastIndexOf("\n", debut - 2) + 1;
        int fin = texte.indexOf("\n", curseur);
        if (fin == -1) fin = texte.length();
        String lignePrecedente = texte.substring(debutPrecedent, debut - 1);
        String ligneActuelle = texte.substring(debut, fin);
        int positionHorizontale = curseur - debut;
        String remplacement = ligneActuelle + "\n" + lignePrecedente;
        zoneTexte.getText().replace(debutPrecedent, fin, remplacement);
        int nouvellePosition = debutPrecedent + ligneActuelle.length() + 1 + Math.min(positionHorizontale, lignePrecedente.length());
        zoneTexte.setSelection(Math.min(nouvellePosition, zoneTexte.length()));
    }
    // Fenêtre de modification des lignes
    public void ouvrirModificationLignes() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 10, 20, 10);
        final EditText ajouterDebut = new EditText(activity);
        ajouterDebut.setHint("Ajouter en début de lignes");
        ajouterDebut.setSingleLine(true);
        final EditText ajouterFin = new EditText(activity);
        ajouterFin.setHint("Ajouter en fin de lignes");
        ajouterFin.setSingleLine(true);
        final EditText supprimerDebut = new EditText(activity);
        supprimerDebut.setHint("Supprimer en début de lignes");
        supprimerDebut.setSingleLine(true);
        final EditText supprimerFin = new EditText(activity);
        supprimerFin.setHint("Supprimer en fin de lignes");
        supprimerFin.setSingleLine(true);
        SharedPreferences prefs = activity.getSharedPreferences("OptionsLignes", Context.MODE_PRIVATE);
        ajouterDebut.setText(prefs.getString("ajouterDebut", ""));
        ajouterFin.setText(prefs.getString("ajouterFin", ""));
        supprimerDebut.setText(prefs.getString("supprimerDebut", ""));
        supprimerFin.setText(prefs.getString("supprimerFin", ""));
        layout.addView(ajouterDebut);
        layout.addView(ajouterFin);
        layout.addView(supprimerDebut);
        layout.addView(supprimerFin);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(layout);
        final AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle("Modifier les lignes sélectionnées")
            .setView(scroll)
            .setPositiveButton("Appliquer", null)
            .setNegativeButton("Annuler", null)
            .create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
                @Override
                public void onShow(DialogInterface d) {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String debutAjout = ajouterDebut.getText().toString();
                                String finAjout = ajouterFin.getText().toString();
                                String debutSuppression = supprimerDebut.getText().toString();
                                String finSuppression = supprimerFin.getText().toString();
                                sauvegarderOptionsLignes(debutAjout, finAjout, debutSuppression, finSuppression);
                                appliquerModificationLignes(debutAjout, finAjout, debutSuppression, finSuppression);
                                dialog.dismiss();
                            }
                        });
                }
            });
        dialog.show();
    }
    // Appliquer les modifications aux lignes sélectionnées
    public void appliquerModificationLignes(
        String ajoutDebut,
        String ajoutFin,
        String retraitDebut,
        String retraitFin) {
        if (zoneTexte == null) return;
        String texte = zoneTexte.getText().toString();
        int debutSelection = zoneTexte.getSelectionStart();
        int finSelection = zoneTexte.getSelectionEnd();
        if (debutSelection < 0 || finSelection < 0) return;
        int debut = Math.min(debutSelection, finSelection);
        int fin = Math.max(debutSelection, finSelection);
        int premiereLigne = 0;
        for (int i = 0; i < debut; i++) {if (texte.charAt(i) == '\n') premiereLigne = i + 1;}
        int dernierePosition = debut == fin ? debut : fin - 1;
        int finDerniereLigne = texte.indexOf('\n', dernierePosition);
        if (finDerniereLigne == -1) finDerniereLigne = texte.length();
        StringBuilder resultat = new StringBuilder(texte);
        int position = finDerniereLigne;
        while (position >= premiereLigne) {
            int debutLigne = texte.lastIndexOf('\n', position - 1) + 1;
            int finLigne = texte.indexOf('\n', debutLigne);
            if (finLigne == -1) finLigne = texte.length();
            int finContenu = finLigne;
            if (finContenu > debutLigne &&
                texte.charAt(finContenu - 1) == '\r') {
                finContenu--;
            }
            String ligne = texte.substring(debutLigne, finContenu);
            if (!retraitDebut.isEmpty() && ligne.startsWith(retraitDebut)) {ligne = ligne.substring(retraitDebut.length());}
            if (!retraitFin.isEmpty() && ligne.endsWith(retraitFin)) {ligne = ligne.substring(0, ligne.length() - retraitFin.length());}
            ligne = ajoutDebut + ligne + ajoutFin;
            resultat.replace(debutLigne, finContenu, ligne);
            if (debutLigne == premiereLigne) break;
            position = debutLigne - 1;
        }
        zoneTexte.getText().replace(0, zoneTexte.length(), resultat.toString());
        Toast.makeText(activity, "Modification des lignes terminée", Toast.LENGTH_SHORT).show();
    }
    // Sauvegarder les options
    private void sauvegarderOptionsLignes(
        String ajouterDebut,
        String ajouterFin,
        String supprimerDebut,
        String supprimerFin) {
        SharedPreferences prefs = activity.getSharedPreferences("OptionsLignes", Context.MODE_PRIVATE);
        prefs.edit()
            .putString("ajouterDebut", ajouterDebut)
            .putString("ajouterFin", ajouterFin)
            .putString("supprimerDebut", supprimerDebut)
            .putString("supprimerFin", supprimerFin)
            .apply();
    }
    // Conversion de casse
    public void changerCasse(int mode) {
        if (zoneTexte == null) return;
        int debut = zoneTexte.getSelectionStart();
        int fin = zoneTexte.getSelectionEnd();
        if (debut < 0 || fin < 0 || debut == fin) {
            Toast.makeText(activity, "Sélectionnez d'abord du texte", Toast.LENGTH_SHORT).show();
            return;
        }
        int debutSelection = Math.min(debut, fin);
        int finSelection = Math.max(debut, fin);
        String texte = zoneTexte.getText().subSequence(debutSelection, finSelection).toString();
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < texte.length(); i++) {
            char caractere = texte.charAt(i);
            switch (mode) {
                case 0:
                    resultat.append(Character.toLowerCase(caractere));
                    break;
                case 1:
                    resultat.append(Character.toUpperCase(caractere));
                    break;
                case 2:
                    if (Character.isUpperCase(caractere)) {resultat.append(Character.toLowerCase(caractere));}
                    else if (Character.isLowerCase(caractere)) {resultat.append(Character.toUpperCase(caractere));}
                    else {resultat.append(caractere);}
                    break;
            }
        }
        zoneTexte.getText().replace(debutSelection, finSelection, resultat.toString());
        zoneTexte.setSelection(debutSelection, debutSelection + resultat.length());
    }
    // Supprimer les accents du texte sélectionné
    public void supprimerAccentsSelection() {
        if (zoneTexte == null) return;
        int debut = zoneTexte.getSelectionStart();
        int fin = zoneTexte.getSelectionEnd();
        if (debut < 0 || fin < 0 || debut == fin) {
            Toast.makeText(activity, "Sélectionnez d'abord du texte", Toast.LENGTH_SHORT).show();
            return;
        }
        int debutSelection = Math.min(debut, fin);
        int finSelection = Math.max(debut, fin);
        String texte = zoneTexte.getText().subSequence(debutSelection, finSelection).toString();
        String resultat = supprimerAccents(texte);
        zoneTexte.getText().replace(debutSelection, finSelection, resultat);
        zoneTexte.setSelection(debutSelection, debutSelection + resultat.length());
    }
    // Conversion des caractères accentués
    private String supprimerAccents(String texte) {
        String normalise = java.text.Normalizer.normalize(texte, java.text.Normalizer.Form.NFD);
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < normalise.length(); i++) {
            char c = normalise.charAt(i);
            int type = Character.getType(c);
            if (type != Character.NON_SPACING_MARK && type != Character.COMBINING_SPACING_MARK && type != Character.ENCLOSING_MARK) {resultat.append(c);}
        }
        return resultat.toString();
    }
    // Encoder la sélection en Base64
    public void encoderBase64() {
        if (zoneTexte == null) return;
        int debut = zoneTexte.getSelectionStart();
        int fin = zoneTexte.getSelectionEnd();
        if (debut < 0 || fin < 0 || debut == fin) {
            Toast.makeText(activity, "Sélectionnez d'abord du texte", Toast.LENGTH_SHORT).show();
            return;
        }
        int debutSelection = Math.min(debut, fin);
        int finSelection = Math.max(debut, fin);
        String texte = zoneTexte.getText().subSequence(debutSelection, finSelection).toString();
        String resultat = Base64.encodeToString(texte.getBytes(Charset.forName("UTF-8")), Base64.NO_WRAP);
        zoneTexte.getText().replace(debutSelection, finSelection, resultat);
        zoneTexte.setSelection(debutSelection, debutSelection + resultat.length());
        Toast.makeText(activity, "Encodage Base64 terminé", Toast.LENGTH_SHORT).show();
    }
    // Décoder la sélection depuis Base64
    public void decoderBase64() {
        if (zoneTexte == null) return;
        int debut = zoneTexte.getSelectionStart();
        int fin = zoneTexte.getSelectionEnd();
        if (debut < 0 || fin < 0 || debut == fin) {
            Toast.makeText(activity, "Sélectionnez d'abord du texte", Toast.LENGTH_SHORT).show();
            return;
        }
        int debutSelection = Math.min(debut, fin);
        int finSelection = Math.max(debut, fin);
        String texte = zoneTexte.getText().subSequence(debutSelection, finSelection).toString();
        try {
            byte[] donnees = Base64.decode(texte, Base64.DEFAULT);
            String resultat = new String(donnees, Charset.forName("UTF-8"));
            zoneTexte.getText().replace(debutSelection, finSelection, resultat);
            zoneTexte.setSelection(debutSelection, debutSelection + resultat.length());
            Toast.makeText(activity, "Décodage Base64 terminé", Toast.LENGTH_SHORT).show();
        } catch (IllegalArgumentException e) {Toast.makeText(activity, "Texte Base64 invalide", Toast.LENGTH_SHORT).show();}
    }
}

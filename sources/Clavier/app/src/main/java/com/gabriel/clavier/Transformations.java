package com.gabriel.clavier;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
public class Transformations implements Outil {
    public static final String IDENTIFIANT = "TRANSFORMATIONS";
    private Context contexte;
    private OutilHost host;
    private LinearLayout contenuOutil;
    private SharedPreferences preferences;
    public Transformations(Context contexte, OutilHost host) {
        this.contexte = contexte;
        this.host = host;
        preferences = contexte.getSharedPreferences("transformations_preferences", Context.MODE_PRIVATE);
    }
    @Override
    public String getIdentifiant() {return IDENTIFIANT;}
    @Override
    public String getTitre() {return "Aa";}
    @Override
    public int getNumeroPage() {return 8;}
    @Override
    public void afficherPage(final LinearLayout contenuOutil) {
        this.contenuOutil = contenuOutil;
        contenuOutil.removeAllViews();
        afficherStatistiques(host.getSelection());
        Button actualiser = new Button(contexte);
        actualiser.setText("🔄 Actualiser");
        actualiser.setAllCaps(false);
        actualiser.setTextSize(12);
        contenuOutil.addView(actualiser);
        actualiser.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {afficherPage(contenuOutil);}
            });
        LinearLayout ligneBoutons = new LinearLayout(contexte);
        ligneBoutons.setOrientation(LinearLayout.HORIZONTAL);
        ligneBoutons.setGravity(Gravity.CENTER);
        contenuOutil.addView(ligneBoutons);
        ajouterBouton(ligneBoutons, "minuscules", "MINUSCULES");
        ajouterBouton(ligneBoutons, "MAJUSCULES", "MAJUSCULES");
        ajouterBouton(ligneBoutons, "iNVERSER CASSE", "INVERSER_CASSE");
        ajouterBouton(ligneBoutons, "Sans accents", "SANS_ACCENTS");
        ajouterRemplacementEspaces(contenuOutil);
        LinearLayout ligneBase64 = new LinearLayout(contexte);
        ligneBase64.setOrientation(LinearLayout.HORIZONTAL);
        ligneBase64.setGravity(Gravity.CENTER);
        contenuOutil.addView(ligneBase64);
        ajouterBouton(ligneBase64, "Encoder Base64", "ENCODER_BASE64");
        ajouterBouton(ligneBase64, "Décoder Base64", "DECODER_BASE64");
        ajouterLigneDiacritiques(contenuOutil);
    }
    private void afficherStatistiques(String texte) {
        if (texte == null) {texte = "";}
        // Nombre de caractères
        int caracteres = texte.length();
        // Nombre de lignes
        int lignes = 0;
        if (texte.length() > 0) {lignes = texte.split("\r\n|\r|\n", -1).length;}
        // Nombre de mots
        String texteNettoye = texte.trim();
        int mots = 0;
        if (texteNettoye.length() > 0) {mots = texteNettoye.split("\\s+").length;}
        // Poids texte
        long taille = 0;
        try {
            taille = texte.getBytes("UTF-8").length;
        } catch (Exception e) {}
        String poids = formaterTaille(taille);
        // MD5
        String md5 = texte.length() > 0
            ? calculerMD5(texte)
            : "Aucune sélection";
        // Affichage
        TextView statistiques = new TextView(contexte);
        statistiques.setText(
            "Lignes : " + lignes +
            "     Mots : " + mots +
            "     Caractères : " + caracteres +
            "\nTaille : " + poids +
            "\nMD5 : " + md5
        );
        statistiques.setTextColor(Color.WHITE);
        statistiques.setTextSize(13);
        statistiques.setTextIsSelectable(true);
        statistiques.setGravity(Gravity.CENTER);
        statistiques.setPadding(2, 15, 2, 15);
        contenuOutil.addView(statistiques);
    }
    private String formaterTaille(long taille) {
        if (taille < 1024) {return taille + " octets";}
        if (taille < 1024 * 1024) {
            return String.format(Locale.getDefault(), "%.2f Ko", taille / 1024.0);
        }
        if (taille < 1024L * 1024L * 1024L) {
            return String.format(Locale.getDefault(), "%.2f Mo", taille / (1024.0 * 1024.0));
        }
        return String.format(Locale.getDefault(), "%.2f Go", taille / (1024.0 * 1024.0 * 1024.0));
    }
    private String calculerMD5(String texte) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] resultat = md.digest(texte.getBytes("UTF-8"));
            StringBuilder hexadecimal = new StringBuilder();
            for (byte b : resultat) {hexadecimal.append(String.format(Locale.US, "%02x", b & 0xff));}
            return hexadecimal.toString();
        } catch (Exception e) {return "Erreur MD5";}
    }
    private void ajouterBouton(LinearLayout ligne, String texte, final String action) {
        Button bouton = new Button(contexte);
        bouton.setText(texte);
        bouton.setTextSize(12);
        bouton.setAllCaps(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        params.setMargins(2, 5, 2, 5);
        ligne.addView(bouton, params);
        bouton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {transformerTexte(action);}
            });
    }
    private void transformerTexte(String action) {
        String texte = host.getSelection();
        if (texte == null || texte.length() == 0) {return;}
        String resultat;
        switch (action) {
            case "MINUSCULES":
                resultat = texte.toLowerCase(Locale.getDefault());
                break;
            case "MAJUSCULES":
                resultat = texte.toUpperCase(Locale.getDefault());
                break;
            case "INVERSER_CASSE":
                resultat = inverserCasse(texte);
                break;
            case "SANS_ACCENTS":
                resultat = supprimerAccents(texte);
                break;
            case "ENCODER_BASE64":
                resultat = Base64.encodeToString(texte.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
                break;
            case "DECODER_BASE64":
                try {
                    byte[] decode = Base64.decode(texte, Base64.DEFAULT);
                    resultat = new String(decode, StandardCharsets.UTF_8);
                } catch (IllegalArgumentException e) {return;}
                break;
            default:
                return;
        }
        host.remplacerSelection(resultat);
    }
    private String inverserCasse(String texte) {
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < texte.length(); i++) {
            char caractere = texte.charAt(i);
            if (Character.isUpperCase(caractere)) {resultat.append(Character.toLowerCase(caractere));}
            else if (Character.isLowerCase(caractere)) {resultat.append(Character.toUpperCase(caractere));}
            else {resultat.append(caractere);}
        }
        return resultat.toString();
    }
    private void ajouterRemplacementEspaces(LinearLayout parent) {
        LinearLayout ligne = new LinearLayout(contexte);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setGravity(Gravity.CENTER_VERTICAL);
        final android.widget.Spinner spinner = new android.widget.Spinner(contexte);
        String[] caracteres = {"-", "_"};
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>(contexte, android.R.layout.simple_spinner_item, caracteres);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(preferences.getInt("separateur", 0));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {preferences.edit().putInt("separateur", position).apply();}
                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });
        ligne.addView(spinner, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        Button bouton = new Button(contexte);
        bouton.setText("Remplacer les espaces");
        bouton.setTextSize(12);
        bouton.setAllCaps(false);
        ligne.addView(bouton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        bouton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String caractere = spinner.getSelectedItem().toString();
                    String texte = host.getSelection();
                    if (texte == null || texte.length() == 0) {return;}
                    String resultat = texte.replace(" ", caractere);
                    host.remplacerSelection(resultat);
                }
            });
        parent.addView(ligne);
    }
    private void ajouterLigneDiacritiques(LinearLayout parent) {
        LinearLayout ligne = new LinearLayout(contexte);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setGravity(Gravity.CENTER_VERTICAL);
        final android.widget.Spinner spinner = new android.widget.Spinner(contexte);
        String[] diacritiques = {
            "Chapeau ◌̂",
            "Tilde ◌̃",
            "Trait haut ◌̅",
            "Point au-dessus ◌̇",
            "Tréma ◌̈",
            "Rond au-dessus ◌̊",
            "Point en-dessous ◌̣",
            "Trait bas ◌̲",
            "Double trait bas ◌̳",
            "Barre ◌̶",
            "Barre oblique ◌̷"
        };
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>(contexte, android.R.layout.simple_spinner_item, diacritiques);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(preferences.getInt("diacritique", 0));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    preferences.edit().putInt("diacritique", position).apply();
                }
                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });
        ligne.addView(spinner, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        Button bouton = new Button(contexte);
        bouton.setText("Ajouter diacritique");
        bouton.setTextSize(12);
        bouton.setAllCaps(false);
        ligne.addView(bouton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        bouton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int position = spinner.getSelectedItemPosition();
                    String[] codes = {
                        "\u0302", // Chapeau
                        "\u0303", // Tilde
                        "\u0305", // Trait haut
                        "\u0307", // Point au-dessus
                        "\u0308", // Tréma
                        "\u030A", // Rond au-dessus
                        "\u0323", // Point en-dessous
                        "\u0332", // Trait bas
                        "\u0333", // Double trait bas
                        "\u0336", // Barre
                        "\u0337" // Barre oblique
                    };
                    String diacritique = codes[position];
                    String texte = host.getSelection();
                    if (texte == null || texte.length() == 0) {return;}
                    StringBuilder resultat = new StringBuilder();
                    for (int i = 0; i < texte.length(); i++) {
                        char c = texte.charAt(i);
                        if (c != '\n' && c != '\r' && c != '\t') {
                            resultat.append(c);
                            resultat.append(diacritique);
                        } else {resultat.append(c);}
                    }
                    host.remplacerSelection(resultat.toString());
                }
            });
        parent.addView(ligne);
    }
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
    @Override
    public boolean gererAction(String action) {return IDENTIFIANT.equals(action);}
    @Override
    public void nettoyer() {contenuOutil = null;}
}

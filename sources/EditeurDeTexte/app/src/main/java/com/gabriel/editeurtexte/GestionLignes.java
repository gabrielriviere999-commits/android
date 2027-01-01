package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.AsyncTask;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Toast;
import java.nio.charset.Charset;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.spec.IvParameterSpec;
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
        menu.getMenu().add("Chiffrer / déchiffrer (AES-256)");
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
                    else if (action.equals("Chiffrer / déchiffrer (AES-256)")) {ouvrirChiffrement();}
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
            .setNegativeButton("Fermer", null)
            .create();
        dialog.setOnDismissListener(
            new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface d) {
                    String debutAjout = ajouterDebut.getText().toString();
                    String finAjout = ajouterFin.getText().toString();
                    String debutSuppression = supprimerDebut.getText().toString();
                    String finSuppression = supprimerFin.getText().toString();
                    sauvegarderOptionsLignes(debutAjout, finAjout, debutSuppression, finSuppression);
                }
            }
        );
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
                                appliquerModificationLignes(debutAjout, finAjout, debutSuppression, finSuppression);
                                dialog.dismiss();
                            }
                        });
                }
            });
        dialog.show();
    }
    // Appliquer les modifications aux lignes sélectionnées
    public void appliquerModificationLignes(String ajoutDebut, String ajoutFin, String retraitDebut, String retraitFin) {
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
    // Fenêtre de chiffrement AES-256 avec authentification HMAC-SHA256
    public void ouvrirChiffrement() {
        if (zoneTexte == null) return;
        final int debut = zoneTexte.getSelectionStart();
        final int fin = zoneTexte.getSelectionEnd();
        if (debut < 0 || fin < 0 || debut == fin) {
            Toast.makeText(activity, "Sélectionnez d'abord du texte", Toast.LENGTH_SHORT).show();
            return;
        }
        final int debutSelection = Math.min(debut, fin);
        final int finSelection = Math.max(debut, fin);
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25, 15, 25, 15);
        final EditText motDePasse = new EditText(activity);
        motDePasse.setHint("Mot de passe");
        motDePasse.setSingleLine(true);
        motDePasse.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(motDePasse);
        final AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle("Chiffrer / déchiffrer (AES-256)")
            .setView(layout)
            .setNegativeButton("Fermer", null)
            .setNeutralButton("Chiffrer", null)
            .setPositiveButton("Déchiffrer", null)
            .create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
                @Override
                public void onShow(DialogInterface d) {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                final String mot = motDePasse.getText().toString();
                                if (mot.length() == 0) {
                                    Toast.makeText(activity, "Entrez un mot de passe", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                final String texte = zoneTexte.getText().subSequence(debutSelection, finSelection).toString();
                                executerChiffrement(texte, mot, debutSelection, finSelection, dialog);
                            }
                        }
                    );
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                final String mot = motDePasse.getText().toString();
                                if (mot.length() == 0) {
                                    Toast.makeText(activity, "Entrez un mot de passe", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                final String texte = zoneTexte.getText().subSequence(debutSelection, finSelection).toString();
                                executerDechiffrement(texte, mot, debutSelection, finSelection, dialog);
                            }
                        }
                    );
                }
            });
        dialog.show();
    }
    // Dériver les clés à partir du mot de passe
    private byte[] obtenirCle(String motDePasse, byte[] sel) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), sel, 10000, 512);
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
        return factory.generateSecret(spec).getEncoded();
    }
    // Concaténer plusieurs tableaux d'octets
    private byte[] concatener(byte[] a, byte[] b) {
        byte[] resultat = new byte[a.length + b.length];
        System.arraycopy(a, 0, resultat, 0, a.length);
        System.arraycopy(b, 0, resultat, a.length, b.length);
        return resultat;
    }
    // Calculer le HMAC
    private byte[] calculerHmac(byte[] cle, byte[] donnees) throws Exception {
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        SecretKeySpec cleMac = new SecretKeySpec(cle, "HmacSHA256");
        mac.init(cleMac);
        return mac.doFinal(donnees);
    }
    // Chiffrer un texte
    private String chiffrerTexte(String texte, String motDePasse) throws Exception {
        SecureRandom aleatoire = new SecureRandom();
        byte[] sel = new byte[16];
        byte[] iv = new byte[16];
        aleatoire.nextBytes(sel);
        aleatoire.nextBytes(iv);
        byte[] cles = obtenirCle(motDePasse, sel);
        byte[] cleAES = new byte[32];
        byte[] cleHmac = new byte[32];
        System.arraycopy(cles, 0, cleAES, 0, 32);
        System.arraycopy(cles, 32, cleHmac, 0, 32);
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        SecretKeySpec cle = new SecretKeySpec(cleAES, "AES");
        cipher.init(Cipher.ENCRYPT_MODE, cle, new IvParameterSpec(iv));
        byte[] chiffre = cipher.doFinal(texte.getBytes(Charset.forName("UTF-8")));
        byte[] donnees = concatener(sel, concatener(iv, chiffre));
        byte[] signature = calculerHmac(cleHmac, donnees);
        byte[] resultat = concatener(donnees, signature);
        return "AES1:" + Base64.encodeToString(resultat, Base64.NO_WRAP);
    }
    private void executerChiffrement(final String texte, final String mot, final int debut, final int fin, final AlertDialog dialog) {
        final ProgressDialog progression = new ProgressDialog(activity);
        progression.setTitle("Chiffrement");
        progression.setMessage("Chiffrement en cours...");
        progression.setCancelable(false);
        progression.setIndeterminate(true);
        progression.show();
        new AsyncTask<Void, Void, String>() {
            private Exception erreur;
            @Override
            protected String doInBackground(Void... params) {
                try {
                    return chiffrerTexte(texte, mot);
                } catch (Exception e) {
                    erreur = e;
                    return null;
                }
            }
            @Override
            protected void onPostExecute(String resultat) {
                progression.dismiss();
                if (erreur == null && resultat != null) {
                    if (zoneTexte != null && fin <= zoneTexte.length()) {
                        zoneTexte.getText().replace(debut, fin, resultat);
                        zoneTexte.setSelection(debut, debut + resultat.length());
                    }
                    dialog.dismiss();
                    Toast.makeText(activity, "Chiffrement terminé", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(activity, "Erreur de chiffrement", Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }
    // Déchiffrer un texte
    private String dechiffrerTexte(String texte, String motDePasse) throws Exception {
        if (!texte.startsWith("AES1:")) {throw new Exception("Format invalide");}
        byte[] donnees = Base64.decode(texte.substring(5), Base64.DEFAULT);
        // 16 octets de sel + 16 d'IV + au moins 16 chiffrés + 32 de signature
        if (donnees.length < 80) {throw new Exception("Données invalides");}
        int longueurChiffre = donnees.length - 16 - 16 - 32;
        byte[] sel = new byte[16];
        byte[] iv = new byte[16];
        byte[] chiffre = new byte[longueurChiffre];
        byte[] signature = new byte[32];
        System.arraycopy(donnees, 0, sel, 0, 16);
        System.arraycopy(donnees, 16, iv, 0, 16);
        System.arraycopy(donnees, 32, chiffre, 0, longueurChiffre);
        System.arraycopy(donnees, donnees.length - 32, signature, 0, 32);
        byte[] cles = obtenirCle(motDePasse, sel);
        byte[] cleAES = new byte[32];
        byte[] cleHmac = new byte[32];
        System.arraycopy(cles, 0, cleAES, 0, 32);
        System.arraycopy(cles, 32, cleHmac, 0, 32);
        byte[] contenu = new byte[donnees.length - 32];
        System.arraycopy(donnees, 0, contenu, 0, contenu.length);
        byte[] signatureAttendue = calculerHmac(cleHmac, contenu);
        // Vérification de la signature avant le déchiffrement
        int difference = 0;
        for (int i = 0; i < 32; i++) {difference |= signature[i] ^ signatureAttendue[i];}
        if (difference != 0) {throw new Exception("Mot de passe incorrect");}
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        SecretKeySpec cle = new SecretKeySpec(cleAES, "AES");
        cipher.init(Cipher.DECRYPT_MODE, cle, new IvParameterSpec(iv));
        byte[] resultat = cipher.doFinal(chiffre);
        return new String(resultat, Charset.forName("UTF-8"));
    }
    private void executerDechiffrement(final String texte, final String mot, final int debut, final int fin,final AlertDialog dialog) {
        final ProgressDialog progression = new ProgressDialog(activity);
        progression.setTitle("Déchiffrement");
        progression.setMessage("Déchiffrement en cours...");
        progression.setCancelable(false);
        progression.setIndeterminate(true);
        progression.show();
        new AsyncTask<Void, Void, String>() {
            private Exception erreur;
            @Override
            protected String doInBackground(Void... params) {
                try {
                    return dechiffrerTexte(texte, mot);
                } catch (Exception e) {
                    erreur = e;
                    return null;
                }
            }
            @Override
            protected void onPostExecute(String resultat) {
                progression.dismiss();
                if (erreur == null && resultat != null) {
                    if (zoneTexte != null && fin <= zoneTexte.length()) {
                        zoneTexte.getText().replace(debut, fin, resultat);
                        zoneTexte.setSelection(debut, debut + resultat.length());
                    }
                    dialog.dismiss();
                    Toast.makeText(activity, "Déchiffrement terminé", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(activity, "Mot de passe incorrect ou texte invalide", Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }
}

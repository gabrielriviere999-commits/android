package com.gabriel.clavier;
import android.content.Context;
import android.content.SharedPreferences;
public class Parametres {
    private static final String NOM_PREFERENCES = "parametres_clavier";
    private static final String CLE_REPETITION = "delai_repetition";
    private static final String CLE_VITESSE = "vitesse_repetition";
    private static final String CLE_PORTRAIT = "hauteur_portrait";
    private static final String CLE_PAYSAGE = "hauteur_paysage";
    private static final String CLE_MARGE_PORTRAIT = "marge_portrait";
    private static final String CLE_MARGE_PAYSAGE = "marge_paysage";
    private static final String CLE_OPACITE = "opacite_fond";
    public static final int REPETITION_DEFAUT = 450;
    public static final int VITESSE_DEFAUT = 25;
    public static final int PORTRAIT_DEFAUT = 320;
    public static final int PAYSAGE_DEFAUT = 320;
    public static final int MARGE_PORTRAIT_DEFAUT = 0;
    public static final int MARGE_PAYSAGE_DEFAUT = 0;
    public static final int OPACITE_DEFAUT = 100;
    public static final int REPETITION_MIN = 150;
    public static final int REPETITION_MAX = 1000;
    public static final int VITESSE_MIN = 20;
    public static final int VITESSE_MAX = 300;
    public static final int PORTRAIT_MIN = 180;
    public static final int PORTRAIT_MAX = 1000;
    public static final int PAYSAGE_MIN = 180;
    public static final int PAYSAGE_MAX = 1000;
    public static final int MARGE_MIN = 0;
    public static final int MARGE_MAX = 200;
    public static final int OPACITE_MIN = 0;
    public static final int OPACITE_MAX = 100;
    private SharedPreferences preferences;
    // CONSTRUCTEUR
    public Parametres(Context context) {preferences = context.getSharedPreferences(NOM_PREFERENCES, Context.MODE_PRIVATE);}
    // RECUPERER LES PARAMETRES
    public int getDelaiRepetition() {return preferences.getInt(CLE_REPETITION, REPETITION_DEFAUT);}
    public int getVitesseRepetition() {return preferences.getInt(CLE_VITESSE, VITESSE_DEFAUT);}
    public int getHauteurPortrait() {return preferences.getInt( CLE_PORTRAIT, PORTRAIT_DEFAUT);}
    public int getHauteurPaysage() {return preferences.getInt(CLE_PAYSAGE, PAYSAGE_DEFAUT);}
    public int getMargePortrait() {return preferences.getInt(CLE_MARGE_PORTRAIT, MARGE_PORTRAIT_DEFAUT);}
    public int getMargePaysage() {return preferences.getInt(CLE_MARGE_PAYSAGE, MARGE_PAYSAGE_DEFAUT);}
    public int getOpaciteFond() {return preferences.getInt(CLE_OPACITE, OPACITE_DEFAUT);}
    // ENREGISTRER LES 6 PARAMETRES
    public boolean enregistrer(
        int repetition, int vitesse, int portrait, int paysage, int margePortrait, int margePaysage, int opacite) {
        repetition = limiter(repetition, REPETITION_MIN, REPETITION_MAX);
        vitesse = limiter(vitesse, VITESSE_MIN, VITESSE_MAX);
        portrait = limiter(portrait, PORTRAIT_MIN, PORTRAIT_MAX);
        paysage = limiter(paysage, PAYSAGE_MIN, PAYSAGE_MAX);
        margePortrait = limiter(margePortrait, MARGE_MIN, MARGE_MAX);
        margePaysage = limiter(margePaysage, MARGE_MIN, MARGE_MAX);
        opacite = limiter(opacite, OPACITE_MIN, OPACITE_MAX);
        return preferences.edit()
            .putInt(CLE_REPETITION, repetition)
            .putInt(CLE_VITESSE, vitesse)
            .putInt(CLE_PORTRAIT, portrait)
            .putInt(CLE_PAYSAGE, paysage)
            .putInt(CLE_MARGE_PORTRAIT, margePortrait)
            .putInt(CLE_MARGE_PAYSAGE, margePaysage)
            .putInt(CLE_OPACITE, opacite)
            .commit();
    }
    // MODIFIER UNE VALEUR
    public void setDelaiRepetition(int valeur) {
        preferences.edit()
            .putInt(CLE_REPETITION, limiter(valeur, REPETITION_MIN, REPETITION_MAX))
            .apply();
    }
    public void setVitesseRepetition(int valeur) {
        preferences.edit()
            .putInt(CLE_VITESSE, limiter(valeur, VITESSE_MIN, VITESSE_MAX))
            .apply();
    }
    public void setHauteurPortrait(int valeur) {
        preferences.edit()
            .putInt(CLE_PORTRAIT, limiter(valeur, PORTRAIT_MIN, PORTRAIT_MAX)
        )
            .apply();
    }
    public void setHauteurPaysage(int valeur) {
        preferences.edit()
            .putInt(CLE_PAYSAGE, limiter(valeur, PAYSAGE_MIN, PAYSAGE_MAX)
        )
            .apply();
    }
    public void setMargePortrait(int valeur) {
        preferences.edit()
            .putInt(CLE_MARGE_PORTRAIT, limiter(valeur, MARGE_MIN, MARGE_MAX)
        )
            .apply();
    }
    public void setMargePaysage(int valeur) {
        preferences.edit()
            .putInt(CLE_MARGE_PAYSAGE, limiter(valeur, MARGE_MIN, MARGE_MAX)
        )
            .apply();
    }
    // LIMITER UNE VALEUR
    private int limiter(int valeur, int minimum, int maximum) {
        if (valeur < minimum) {return minimum;}
        if (valeur > maximum) {return maximum;}
        return valeur;
    }
    private static final String CLE_DISPOSITION = "disposition_lettres";
    public static final int DISPOSITION_DEFAUT = 0;
    public int getDisposition() {return preferences.getInt(CLE_DISPOSITION, DISPOSITION_DEFAUT);}
    public void setDisposition(int valeur) {preferences.edit().putInt(CLE_DISPOSITION, valeur).apply();}
}

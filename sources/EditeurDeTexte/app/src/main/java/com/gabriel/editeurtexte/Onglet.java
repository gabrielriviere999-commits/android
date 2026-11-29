package com.gabriel.editeurtexte;
import android.net.Uri;
import android.widget.EditText;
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
    public String getNomAffiche() {
        return nom;
    }
}

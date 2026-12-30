package com.gabriel.editeurtexte;
import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
// Activity allégée : elle câble les boutons, le joystick et les intents.
// Les onglets, les fichiers, le style et la recherche vivent dans leurs classes.
public class MainActivity extends Activity {
    private GestionnaireOnglets gestion;
    private GestionFichiers gestionFichiers;
    private OptionsStyle optionsStyle;
    private Recherche recherche;
    private GestionLignes gestionLignes;
    private LinearLayout layoutPrincipal;
    private static final int REQUEST_STORAGE = 101;
    private JoystickView joystick;
    private Handler joystickHandler = new Handler(Looper.getMainLooper());
    private float joystickX = 0;
    private float joystickY = 0;
    private final Runnable joystickRunnable = new Runnable() {
        @Override
        public void run() {
            Onglet onglet = gestion.actuel();
            if (onglet != null) {
                // Vitesse du défilement
                int vitesseMax = 25;
                int deplacementX = (int) (joystickX * vitesseMax);
                int deplacementY = (int) (joystickY * vitesseMax);
                if (onglet.scrollVue != null) {onglet.scrollVue.scrollBy(0, deplacementY);}
                if (onglet.scrollHorizontal != null) {onglet.scrollHorizontal.scrollBy(deplacementX, 0);}
            }
            if (joystickX != 0 || joystickY != 0) {joystickHandler.postDelayed(this, 16);}
        }
    };
    private BubbleReceiver bubbleReceiver;
    @Override
    protected void onDestroy() {
        joystickHandler.removeCallbacks(joystickRunnable);
        if (bubbleReceiver != null) {
            bubbleReceiver.desinscrire(this);
            bubbleReceiver = null;
        }
        super.onDestroy();
    }
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        layoutPrincipal = (LinearLayout) findViewById(R.id.layoutPrincipal);
        FrameLayout conteneurEditeur = (FrameLayout) findViewById(R.id.conteneurEditeur);
        LinearLayout listeOnglets = (LinearLayout) findViewById(R.id.listeOnglets);
        HorizontalScrollView scrollOnglets = (HorizontalScrollView) findViewById(R.id.scrollOnglets);
        gestionLignes = new GestionLignes(this, null);
        // Style : détient l'état, chargé avant les onglets
        optionsStyle = new OptionsStyle(this, layoutPrincipal);
        optionsStyle.charger();
        // Onglets : la liste, la barre, l'affichage, la fermeture, le déplacement
        gestion = new GestionnaireOnglets(this, conteneurEditeur, listeOnglets, scrollOnglets, optionsStyle,
            new GestionnaireOnglets.Ecouteur() {
                @Override
                public void onOngletChange(Onglet onglet) {
                    gestionLignes.actualiserEditeur(onglet.vue);
                    Dessin.installer(onglet.vue);
                }
                @Override
                public void surToutEnregistrer() {gestionFichiers.toutEnregistrer();}
            });
        optionsStyle.setGestion(gestion);
        // Fichiers et recherche
        gestionFichiers = new GestionFichiers(this, gestion);
        recherche = new Recherche(this, gestion);
        if (this instanceof BubbleActivity) {
            bubbleReceiver = new BubbleReceiver();
            bubbleReceiver.enregistrer(this, new BubbleReceiver.FichierListener() {
                    @Override
                    public void ouvrirFichier(String uri) {
                        Intent nouvelIntent = new Intent();
                        nouvelIntent.setAction("OPEN_BUBBLE");
                        nouvelIntent.putExtra("FICHIER_URI", uri);
                        traiterIntent(nouvelIntent);
                    }
                }
            );
        }
        joystick = findViewById(R.id.joystick);
        joystick.setJoystickListener(new JoystickView.JoystickListener() {
                @Override
                public void onMove(float x, float y) {
                    joystickX = x;
                    joystickY = y;
                    if (x != 0 || y != 0) {
                        joystickHandler.removeCallbacks(joystickRunnable);
                        joystickHandler.post(joystickRunnable);
                    } else {joystickHandler.removeCallbacks(joystickRunnable);}
                }
            });
        conteneurEditeur.addOnLayoutChangeListener(
            new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    if (right - left != oldRight - oldLeft) {gestion.actualiserLargeurs();}
                }
            }
        );
        Button btnHaut = (Button) findViewById(R.id.btnHaut);
        Button btnBas = (Button) findViewById(R.id.btnBas);
        Button btnNouveau = (Button) findViewById(R.id.btnNouveau);
        Button btnOuvrir = findViewById(R.id.btnOuvrir);
        Button btnSaf = (Button) findViewById(R.id.btnSaf);
        Button btnInfos = (Button) findViewById(R.id.btnInfos);
        Button btnEnregistrer = (Button) findViewById(R.id.btnEnregistrer);
        Button btnRecharger = (Button) findViewById(R.id.btnRecharger);
        Button btnStyle = (Button) findViewById(R.id.btnStyle);
        Button btnRechercher = (Button) findViewById(R.id.btnRechercher);
        Button btnColler = (Button) findViewById(R.id.btnColler);
        Button btnLigne = (Button) findViewById(R.id.btnLigne);
        Button btnTableauCsv = (Button) findViewById(R.id.btnTableauCsv);
        Button btnDiagramme = findViewById(R.id.btnDiagramme);
        final Button btnDessin = (Button) findViewById(R.id.btnDessin);
        Button btnListeOnglets = (Button) findViewById(R.id.btnListeOnglets);
        btnHaut.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Onglet onglet = gestion.actuel();
                    if (onglet != null) {onglet.scrollVue.smoothScrollTo(0, 0);}
                }
            });
        btnBas.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    final Onglet onglet = gestion.actuel();
                    if (onglet != null) {
                        final ScrollView scroll = onglet.scrollVue;
                        scroll.post(new Runnable() {
                                @Override
                                public void run() {scroll.fullScroll(View.FOCUS_DOWN);}
                            });
                    }
                }
            });
        btnNouveau.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {gestion.creer();}
            });
        btnOuvrir.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ExplorateurFichiers explorateur = new ExplorateurFichiers(
                        MainActivity.this,
                        new ExplorateurFichiers.FichierListener() {
                            @Override
                            public void fichiersSelectionnes(ArrayList<File> fichiers) {
                                for (int i = 0; i < fichiers.size(); i++) {
                                    gestionFichiers.lire(Uri.fromFile(fichiers.get(i)));
                                }
                            }
                        }
                    );
                    explorateur.definirDossierOnglet(gestionFichiers.dossierOngletActif());
                    explorateur.ouvrir();
                }
            });
        btnSaf.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {gestionFichiers.demanderAccesCarteSd();}
            });
        btnInfos.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {gestionFichiers.afficherInformations();}
            });
        btnEnregistrer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {gestionFichiers.enregistrer();}
            });
        btnRecharger.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {gestionFichiers.recharger();}
            });
        btnStyle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {optionsStyle.ouvrir();}
            });
        btnRechercher.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {recherche.ouvrir();}
            });
        btnColler.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {collerTexte();}
            });
        btnLigne.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {gestionLignes.ouvrirMenuLigne(v);}
            });
        btnTableauCsv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {TableauCsv.ouvrir(MainActivity.this, gestion.zoneTexte());}
            });
        btnDiagramme.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {DiagrammeBatons.ouvrir(MainActivity.this, gestion.zoneTexte());}
            });
        btnDessin.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {Dessin.afficherMenu(MainActivity.this, gestion.zoneTexte(), btnDessin);}
            });
        btnListeOnglets.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {gestion.ouvrirListe();}
            });
        // Autorisations Android 6 et supérieur
        demanderPermissions();
        // Fichier reçu depuis un explorateur
        traiterIntent(getIntent());
        // Créer un onglet uniquement si aucun fichier n'a été ouvert
        if (gestion.compter() == 0) {gestion.creer();}
    }
    @Override
    public boolean onKeyShortcut(int keyCode, android.view.KeyEvent event) {
        if (event.isCtrlPressed()) {
            switch (keyCode) {
                case android.view.KeyEvent.KEYCODE_S:
                    if (event.isShiftPressed()) {
                        // Ctrl + Maj + S : Tout enregistrer
                        gestionFichiers.toutEnregistrer();
                    } else {
                        // Ctrl + S : Enregistrer
                        gestionFichiers.enregistrer();
                    }
                    return true;
                case android.view.KeyEvent.KEYCODE_R:
                    // Ctrl + R : Recharger
                    gestionFichiers.recharger();
                    return true;
                case android.view.KeyEvent.KEYCODE_F:
                    // Ctrl + F : Rechercher
                    recherche.ouvrir();
                    return true;
                case android.view.KeyEvent.KEYCODE_J:
                    // Ctrl + J : Copier la ligne dans le presse-papiers
                    gestionLignes.copierLigne();
                    return true;
                case android.view.KeyEvent.KEYCODE_D:
                    if (event.isShiftPressed()) {
                        // Ctrl + Shift + D : Supprimer la ligne
                        gestionLignes.supprimerLigne();
                    } else {
                        // Ctrl + D : Dupliquer la ligne
                        gestionLignes.dupliquerLigne();
                    }
                    return true;
                case android.view.KeyEvent.KEYCODE_K:
                    // Ctrl + K : Supprimer la ligne
                    gestionLignes.supprimerLigne();
                    return true;
                case android.view.KeyEvent.KEYCODE_M:
                    // Ctrl + M : Échanger la ligne actuelle avec celle du dessus
                    gestionLignes.pivoterLignes();
                    return true;
                case android.view.KeyEvent.KEYCODE_L:
                    if (event.isShiftPressed()) {
                        // Ctrl + Maj + L : Appliquer les modifications aux lignes
                        android.content.SharedPreferences prefs = getSharedPreferences("OptionsLignes", MODE_PRIVATE);
                        String ajoutDebut = prefs.getString("ajouterDebut", "");
                        String ajoutFin = prefs.getString("ajouterFin", "");
                        String retraitDebut = prefs.getString("supprimerDebut", "");
                        String retraitFin = prefs.getString("supprimerFin", "");
                        gestionLignes.appliquerModificationLignes(ajoutDebut, ajoutFin, retraitDebut, retraitFin);
                        return true;
                    }
                    break;
                case android.view.KeyEvent.KEYCODE_C:
                    if (event.isShiftPressed()) {
                        // Ctrl + Maj + C : Conversion directe en CSV
                        TableauCsv.convertirDirectementEnCsv(MainActivity.this, gestion.zoneTexte());
                        return true;
                    }
                    break;
                case android.view.KeyEvent.KEYCODE_TAB:
                    // Ctrl + Tab : Onglet suivant, Ctrl + Shift + Tab : Onglet précédent
                    if (gestion.compter() > 1) {
                        if (event.isShiftPressed()) {gestion.afficher((gestion.actif - 1 + gestion.compter()) % gestion.compter());}
                        else {gestion.afficher((gestion.actif + 1) % gestion.compter());}
                    }
                    return true;
                case android.view.KeyEvent.KEYCODE_T:
                    if (event.isShiftPressed()) {
                        // Ctrl + Maj + T : Conversion directe en tableau
                        TableauCsv.convertirDirectementEnTableau(MainActivity.this, gestion.zoneTexte());
                    } else {
                        // Ctrl + T : Nouvel onglet
                        gestion.creer();
                    }
                    return true;
                case android.view.KeyEvent.KEYCODE_W:
                    // Ctrl + W : Fermer l'onglet actif
                    if (gestion.actif >= 0) {gestion.fermer(gestion.actif);}
                    return true;
            }
        }
        return super.onKeyShortcut(keyCode, event);
    }
    // --- AUTORISATIONS --- //
    private void demanderPermissions() {
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {requestPermissions(new String[] {Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_STORAGE);
            }
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {Toast.makeText(this, "Autorisation de lecture accordée", Toast.LENGTH_SHORT).show();}
        }
    }
    // Coller le contenu du presse-papiers
    private void collerTexte() {
        EditText zoneTexte = gestion.zoneTexte();
        if (zoneTexte == null) {return;}
        android.content.ClipboardManager pressePapier = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (pressePapier != null && pressePapier.hasPrimaryClip()) {
            android.content.ClipData clip = pressePapier.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                CharSequence texte = clip.getItemAt(0).coerceToText(this);
                if (texte != null) {
                    int debut = zoneTexte.getSelectionStart();
                    int fin = zoneTexte.getSelectionEnd();
                    if (debut < 0 || fin < 0) {
                        debut = zoneTexte.length();
                        fin = debut;
                    }
                    zoneTexte.getText().replace(Math.min(debut, fin), Math.max(debut, fin), texte);
                    zoneTexte.requestFocus();
                }
            }
        } else {Toast.makeText(this, "Le presse-papiers est vide", Toast.LENGTH_SHORT).show();}
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        gestionFichiers.traiterResultat(requestCode, resultCode, data);
    }
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        traiterIntent(intent);
    }
    private void traiterIntent(Intent intent) {
        if (intent == null) {return;}
        String action = intent.getAction();
        ArrayList<Uri> fichiers = new ArrayList<Uri>();
        // Ouverture normale depuis un explorateur
        if (Intent.ACTION_VIEW.equals(action) || Intent.ACTION_EDIT.equals(action)) {
            Uri uri = intent.getData();
            if (uri != null) {fichiers.add(uri);}
        }
        // Partage d'un seul fichier
        else if (Intent.ACTION_SEND.equals(action)) {
            Uri uri = (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) {fichiers.add(uri);}
        }
        // Partage de plusieurs fichiers
        else if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            ArrayList<Uri> liste = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (liste != null) {
                for (int i = 0; i < liste.size(); i++) {
                    Uri uri = liste.get(i);
                    if (uri != null && !fichiers.contains(uri)) {fichiers.add(uri);}
                }
            }
        }
        // Ouverture depuis le raccourci de la bulle
        else if ("OPEN_BUBBLE".equals(action)) {
            String[] tableauFichiers = intent.getStringArrayExtra("FICHIERS_URI");
            if (tableauFichiers != null) {
                for (int i = 0; i < tableauFichiers.length; i++) {
                    String texte = tableauFichiers[i];
                    if (texte != null && texte.length() > 0) {
                        Uri uri = Uri.parse(texte);
                        if (!fichiers.contains(uri)) {fichiers.add(uri);}
                    }
                }
            }
            ArrayList<String> listeTexte = intent.getStringArrayListExtra("FICHIERS_URI");
            if (listeTexte != null) {
                for (int i = 0; i < listeTexte.size(); i++) {
                    String texte = listeTexte.get(i);
                    if (texte != null && texte.length() > 0) {
                        Uri uri = Uri.parse(texte);
                        if (!fichiers.contains(uri)) {fichiers.add(uri);}
                    }
                }
            }
            String uriTexte = intent.getStringExtra("FICHIER_URI");
            if (uriTexte != null && uriTexte.length() > 0) {
                Uri uri = Uri.parse(uriTexte);
                if (!fichiers.contains(uri)) {fichiers.add(uri);}
            }
        }
        // Récupérer également les URI de ClipData
        if (intent.getClipData() != null) {
            android.content.ClipData clip = intent.getClipData();
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri uri = clip.getItemAt(i).getUri();
                if (uri != null && !fichiers.contains(uri)) {fichiers.add(uri);}
            }
        }
        // Ouvrir tous les fichiers dans des onglets séparés
        if (fichiers.size() > 0) {
            for (int i = 0; i < fichiers.size(); i++) {gestionFichiers.lire(fichiers.get(i));}
            return;
        }
        // Si c'est un partage de texte
        if (Intent.ACTION_SEND.equals(action) || Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            CharSequence texte = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (texte != null) {gestion.creerAvecTexte(texte.toString());}
        }
    }
}

package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.Manifest;
import android.content.Intent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.net.Uri;
import android.view.View;
import android.view.Gravity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.CheckBox;
import android.widget.ScrollView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.HorizontalScrollView;
import android.widget.Toast;
import android.text.TextWatcher;
import android.text.Editable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.BufferedReader;
import java.security.MessageDigest;
public class MainActivity extends Activity {
    private EditText zoneTexte;
    private FrameLayout conteneurEditeur;
    private LinearLayout listeOnglets;
    private LinearLayout layoutPrincipal;
    private HorizontalScrollView scrollOnglets;
    private float tailleTexte = 16;
    private int opaciteFond = 100;
    private boolean themeSombre = true;
    private int couleurFond = Color.BLACK;
    private int couleurTexte = Color.WHITE;
    private ArrayList<Onglet> onglets = new ArrayList<Onglet>();
    private int ongletActif = -1;
    private String derniereRecherche = "";
    private String dernierRemplacement = "";
    private boolean derniereCasse = false;
    private GestionLignes gestionLignes;
    private boolean retourLigne = true;
    private static final int REQUEST_OPEN = 100;
    private static final int REQUEST_STORAGE = 101;
    private JoystickView joystick;
    private Handler joystickHandler = new Handler(Looper.getMainLooper());
    private float joystickX = 0;
    private float joystickY = 0;
    private final Runnable joystickRunnable = new Runnable() {
        @Override
        public void run() {
            if (onglets != null && ongletActif >= 0
                && ongletActif < onglets.size()) {
                // Vitesse du défilement
                int vitesseMax = 25;
                int deplacementX = (int) (joystickX * vitesseMax);
                int deplacementY = (int) (joystickY * vitesseMax);
                // Récupération des vues de l'onglet actif
                if (onglets.get(ongletActif).scrollVue != null) {onglets.get(ongletActif).scrollVue.scrollBy(0, deplacementY);}
                if (onglets.get(ongletActif).scrollHorizontal != null) {onglets.get(ongletActif).scrollHorizontal.scrollBy(deplacementX, 0);}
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
        gestionLignes = new GestionLignes(this, null);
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
        conteneurEditeur = (FrameLayout) findViewById(R.id.conteneurEditeur);
        layoutPrincipal = (LinearLayout) findViewById(R.id.layoutPrincipal);
        listeOnglets = (LinearLayout) findViewById(R.id.listeOnglets);
        scrollOnglets = (HorizontalScrollView) findViewById(R.id.scrollOnglets);
        conteneurEditeur.addOnLayoutChangeListener(
            new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    if (right - left != oldRight - oldLeft) {actualiserLargeurs();}
                }
            }
        );
        chargerStyle();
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
                public void onClick(View v) {if (ongletActif >= 0) {onglets.get(ongletActif).scrollVue.smoothScrollTo(0, 0);}}
            });
        btnBas.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (ongletActif >= 0) {
                        final ScrollView scroll = onglets.get(ongletActif).scrollVue;
                        scroll.post(new Runnable() {
                                @Override
                                public void run() {scroll.fullScroll(View.FOCUS_DOWN);}
                            });
                    }
                }
            });
        btnNouveau.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {nouveauOnglet();}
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
                                    File fichier = fichiers.get(i);
                                    lireFichier(Uri.fromFile(fichier));
                                }
                            }
                        }
                    );
                    explorateur.definirDossierOnglet(dossierOngletActif());
                    explorateur.ouvrir();
                }
            });
        btnSaf.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {ouvrirFichier();}
            });
        btnInfos.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {afficherInformationsFichier();}
            });
        btnEnregistrer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {enregistrerFichier();}
            });
        btnRecharger.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {rechargerFichier();}
            });
        btnStyle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {ouvrirStyle();}
            });
        btnRechercher.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {ouvrirRecherche();}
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
                public void onClick(View v) {TableauCsv.ouvrir(MainActivity.this, zoneTexte);}
            });
        btnDiagramme.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {DiagrammeBatons.ouvrir(MainActivity.this, zoneTexte);}
            });
        btnDessin.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {Dessin.afficherMenu(MainActivity.this, zoneTexte, btnDessin);}
            });
        btnListeOnglets.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {ouvrirListeOnglets();}
            });
        // Autorisations Android 6 et supérieur
        demanderPermissions();
        // Fichier reçu depuis un explorateur
        traiterIntent(getIntent());
        // Créer un onglet uniquement si aucun fichier n'a été ouvert
        if (onglets.size() == 0) {nouveauOnglet();}
    }
    // Créer un éditeur (un EditText par onglet, pour conserver l'historique d'annulation natif de chacun)
    private EditText creerEditeur(final Onglet onglet) {
        EditText ed = new EditText(this);
        ed.setGravity(Gravity.TOP | Gravity.LEFT);
        ed.setTextSize(tailleTexte);
        ed.setTextColor(couleurTexte);
        ed.setPadding(10, 10, 10, 10);
        ed.setMinimumWidth(0);
        ed.setTypeface(Typeface.MONOSPACE);
        ed.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        ed.setSingleLine(false);
        ed.setHorizontallyScrolling(!retourLigne);
        ed.setMinWidth(0);
        ed.setMaxWidth(Integer.MAX_VALUE);
        ed.setHint("Saisissez votre texte ici...");
        ed.setBackgroundResource(android.R.color.transparent);
        // Marquer l'onglet comme modifié (le texte vit dans l'EditText)
        ed.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {onglet.modifie = true;}
                @Override
                public void afterTextChanged(Editable s) {}
            });
        return ed;
    }
    @Override
    public boolean onKeyShortcut(int keyCode, android.view.KeyEvent event) {
        if (event.isCtrlPressed()) {
            switch (keyCode) {
                case android.view.KeyEvent.KEYCODE_S:
                    // Ctrl + S : Enregistrer
                    enregistrerFichier();
                    return true;
                case android.view.KeyEvent.KEYCODE_R:
                    // Ctrl + R : Recharger
                    rechargerFichier();
                    return true;
                case android.view.KeyEvent.KEYCODE_F:
                    // Ctrl + F : Rechercher
                    ouvrirRecherche();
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
                        TableauCsv.convertirDirectementEnCsv(MainActivity.this, zoneTexte);
                        return true;
                    }
                    break;
                case android.view.KeyEvent.KEYCODE_TAB:
                    // Ctrl + Tab : Onglet suivant, Ctrl + Shift + Tab : Onglet précédent
                    if (onglets.size() > 1) {
                        if (event.isShiftPressed()) {afficherOnglet((ongletActif - 1 + onglets.size()) % onglets.size());}
                        else {afficherOnglet((ongletActif + 1) % onglets.size());}
                    }
                    return true;
                case android.view.KeyEvent.KEYCODE_T:
                    if (event.isShiftPressed()) {
                        // Ctrl + Maj + T : Conversion directe en tableau
                        TableauCsv.convertirDirectementEnTableau(MainActivity.this, zoneTexte);
                    } else {
                        // Ctrl + T : Nouvel onglet
                        nouveauOnglet();
                    }
                    return true;
                case android.view.KeyEvent.KEYCODE_W:
                    // Ctrl + W : Fermer l'onglet actif
                    if (ongletActif >= 0) {fermerOnglet(ongletActif);}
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
    // --- GESTION DES ONGLETS --- //
    private void nouveauOnglet() {
        Onglet onglet = new Onglet("Sans titre " + (onglets.size() + 1));
        onglets.add(onglet);
        afficherOnglet(onglets.size() - 1);
        actualiserOnglets();
        actualiserLargeurs();
    }
    private void actualiserLargeurs() {
        conteneurEditeur.post(new Runnable() {
                @Override
                public void run() {
                    int largeur = conteneurEditeur.getWidth() - conteneurEditeur.getPaddingLeft() - conteneurEditeur.getPaddingRight();
                    if (largeur <= 0) {return;}
                    for (int i = 0; i < onglets.size(); i++) {
                        Onglet o = onglets.get(i);
                        if (o.vue == null) {continue;}
                        if (retourLigne) {
                            o.vue.setMinWidth(0);
                            o.vue.setMaxWidth(Integer.MAX_VALUE);
                            o.vue.setLayoutParams(new ScrollView.LayoutParams(largeur, ScrollView.LayoutParams.WRAP_CONTENT));
                        } else {
                            o.vue.setMinWidth(largeur);
                            o.vue.setMaxWidth(Integer.MAX_VALUE);
                            o.vue.setLayoutParams(new ScrollView.LayoutParams(ScrollView.LayoutParams.WRAP_CONTENT, ScrollView.LayoutParams.WRAP_CONTENT));
                        }
                        o.vue.requestLayout();
                        o.scrollVue.requestLayout();
                        o.scrollHorizontal.requestLayout();
                    }
                }
            });
    }
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {actualiserLargeurs();}
    }
    private void afficherOnglet(int index) {
        if (index < 0 || index >= onglets.size()) {return;}
        // Effacer la sélection de dessin
        if (Dessin.instance != null) {Dessin.instance.effacerSelection();}
        // Sauvegarder la position de l'ancien onglet
        if (ongletActif >= 0) {
            Onglet ancien = onglets.get(ongletActif);
            if (zoneTexte != null) {ancien.positionCurseur = zoneTexte.getSelectionStart();}
            if (ancien.scrollVue != null) {ancien.positionScroll = ancien.scrollVue.getScrollY();}
        }
        ongletActif = index;
        final Onglet onglet = onglets.get(index);
        // Créer l'éditeur de l'onglet au premier affichage
        if (onglet.vue == null) {
            onglet.vue = creerEditeur(onglet);
            onglet.vue.setText(onglet.contenu);
            onglet.modifie = false;
            // Créer le ScrollView horizontal (extérieur)
            onglet.scrollHorizontal = new HorizontalScrollView(this);
            onglet.scrollHorizontal.setFillViewport(true);
            onglet.scrollHorizontal.setHorizontalScrollBarEnabled(true);
            onglet.scrollHorizontal.setScrollbarFadingEnabled(false);
            onglet.scrollHorizontal.setOverScrollMode(View.OVER_SCROLL_NEVER);
            // Créer le ScrollView vertical (intérieur)
            onglet.scrollVue = new ScrollView(this);
            onglet.scrollVue.setFillViewport(true);
            onglet.scrollVue.setVerticalScrollBarEnabled(true);
            onglet.scrollVue.setScrollbarFadingEnabled(false);
            // Définir la largeur de l'éditeur
            onglet.vue.setLayoutParams(new ScrollView.LayoutParams(retourLigne  ? ScrollView.LayoutParams.MATCH_PARENT : ScrollView.LayoutParams.WRAP_CONTENT, ScrollView.LayoutParams.WRAP_CONTENT));
            // Ajouter l'EditText dans le ScrollView vertical
            onglet.scrollVue.addView(onglet.vue);
            // Ajouter le ScrollView vertical dans le ScrollView horizontal
            onglet.scrollHorizontal.addView(onglet.scrollVue, new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.MATCH_PARENT));
            // Ajouter le ScrollView horizontal dans le FrameLayout
            conteneurEditeur.addView(onglet.scrollHorizontal, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
        // Afficher uniquement le conteneur de l'onglet actif
        for (int i = 0; i < onglets.size(); i++) {
            Onglet o = onglets.get(i);
            if (o.vue != null) {o.scrollHorizontal.setVisibility(o == onglet ? View.VISIBLE : View.GONE);}
        }
        zoneTexte = onglet.vue;
        gestionLignes.actualiserEditeur(zoneTexte);
        Dessin.installer(zoneTexte);
        // Restaurer le curseur et le focus
        final EditText editeur = onglet.vue;
        editeur.post(new Runnable() {
                @Override
                public void run() {
                    editeur.requestFocus();
                    int position = Math.min(onglet.positionCurseur, editeur.length());
                    editeur.setSelection(position);
                }
            });
        // Restaurer la position du curseur
        int position = Math.min(onglet.positionCurseur, zoneTexte.length());
        zoneTexte.setSelection(position);
        actualiserOnglets();
        // Restaurer la position du scroll après affichage
        final ScrollView scroll = onglet.scrollVue;
        scroll.post(new Runnable() {
                @Override
                public void run() {scroll.scrollTo(0, onglet.positionScroll);}
            });
    }
    // Retourner le dossier contenant le fichier de l'onglet actif (null sinon)
    private File dossierOngletActif() {
        if (ongletActif < 0 || onglets.get(ongletActif).uri == null) {return null;}
        Uri uri = onglets.get(ongletActif).uri;
        File fichier = null;
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            fichier = new File(uri.getPath());
        } else {
            // URI SAF : tenter de récupérer le chemin physique
            String chemin = obtenirCheminPhysique(uri);
            if (chemin.startsWith("/")) {fichier = new File(chemin);}
        }
        if (fichier != null && fichier.exists()) {return fichier.getParentFile();}
        return null;
    }
    private void actualiserOnglets() {
        listeOnglets.removeAllViews();
        for (int i = 0; i < onglets.size(); i++) {
            final int index = i;
            final Onglet onglet = onglets.get(i);
            LinearLayout conteneur = new LinearLayout(this);
            conteneur.setOrientation(LinearLayout.HORIZONTAL);
            conteneur.setGravity(Gravity.CENTER_VERTICAL);
            if (i == ongletActif) {conteneur.setBackgroundColor(0xff444444);}
            else {conteneur.setBackgroundColor(0xff000000);}
            TextView titre = new TextView(this);
            titre.setText(onglet.getNomAffiche());
            int largeurMax = (int) (180 * getResources().getDisplayMetrics().density);
            titre.setMaxWidth(largeurMax);
            titre.setSingleLine(true);
            titre.setEllipsize(android.text.TextUtils.TruncateAt.END);
            titre.setTextColor(Color.WHITE);
            titre.setTextSize(13);
            titre.setGravity(Gravity.CENTER);
            titre.setPadding(12, 0, 8, 0);
            titre.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {afficherOnglet(index);}
                });
            Button fermer = new Button(this);
            fermer.setText("x");
            fermer.setTextSize(11);
            fermer.setMinWidth(0);
            fermer.setMinimumWidth(0);
            fermer.setPadding(5, 0, 5, 0);
            fermer.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {fermerOnglet(index);}
                });
            conteneur.addView(titre, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT));
            conteneur.addView(fermer, new LinearLayout.LayoutParams(38, LinearLayout.LayoutParams.MATCH_PARENT));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT);
            params.setMargins(2, 2, 2, 2);
            listeOnglets.addView(conteneur, params);
        }
        // scrollOnglets.post(new Runnable() {@Override public void run() {scrollOnglets.fullScroll(View.FOCUS_RIGHT);}});
    }
    // Déplacer un onglet de "de" vers "vers"
    private void deplacerOnglet(int de, int vers) {
        if (de < 0 || de >= onglets.size()) {return;}
        vers = Math.max(0, Math.min(vers, onglets.size() - 1));
        if (de == vers) {return;}
        Onglet o = onglets.remove(de);
        onglets.add(vers, o);
        // Mettre à jour l'index de l'onglet actif
        if (de == ongletActif) {ongletActif = vers;}
        else if (de < ongletActif && vers >= ongletActif) {ongletActif--;}
        else if (de > ongletActif && vers <= ongletActif) {ongletActif++;}
        actualiserOnglets();
    }
    // Popup : liste des onglets filtrable, avec X pour fermer chacun
    private void ouvrirListeOnglets() {
        final LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        final EditText champFiltre = new EditText(this);
        champFiltre.setHint("Filtrer les onglets...");
        champFiltre.setSingleLine(true);
        layout.addView(champFiltre);
        Button btnToutEnregistrer = new Button(this);
        btnToutEnregistrer.setText("Tout enregistrer");
        layout.addView(btnToutEnregistrer);
        btnToutEnregistrer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int enregistres = 0;
                    for (int i = 0; i < onglets.size(); i++) {
                        Onglet o = onglets.get(i);
                        if (enregistrerOnglet(o)) {enregistres++;}
                    }
                    int sansEmplacement = onglets.size() - enregistres;
                    String message = enregistres + " fichier(s) enregistré(s)";
                    if (sansEmplacement > 0) {message += " (" + sansEmplacement + " sans emplacement, utilisez Enregistrer)";}
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                    actualiserOnglets();
                }
            });
        final LinearLayout liste = new LinearLayout(this);
        liste.setOrientation(LinearLayout.VERTICAL);
        final ScrollView scroll = new ScrollView(this);
        scroll.addView(liste);
        layout.addView(scroll);
        final AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Onglets")
            .setView(layout)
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
                            LinearLayout ligne = new LinearLayout(MainActivity.this);
                            ligne.setOrientation(LinearLayout.HORIZONTAL);
                            ligne.setGravity(Gravity.CENTER_VERTICAL);
                            TextView titre = new TextView(MainActivity.this);
                            titre.setText((i == ongletActif ? "● " : "") + onglets.get(i).nom);
                            titre.setTextSize(15);
                            titre.setPadding(10, 10, 0, 10);
                            ligne.addView(titre, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                            Button monter = new Button(MainActivity.this);
                            monter.setText("↑");
                            monter.setTextSize(11);
                            monter.setEnabled(i > 0);
                            monter.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        int dest = index - 1;
                                        deplacerOnglet(index, dest);
                                        // Relancer le filtre pour rafraîchir la liste
                                        champFiltre.setText(champFiltre.getText());
                                    }
                                });
                            Button descendre = new Button(MainActivity.this);
                            descendre.setText("↓");
                            descendre.setTextSize(11);
                            descendre.setEnabled(i < onglets.size() - 1);
                            descendre.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        int dest = index + 1;
                                        deplacerOnglet(index, dest);
                                        champFiltre.setText(champFiltre.getText());
                                    }
                                });
                            Button fermer = new Button(MainActivity.this);
                            fermer.setText("X");
                            fermer.setTextSize(11);
                            fermer.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        fermerOnglet(index);
                                        // Relancer le filtre pour rafraîchir la liste
                                        champFiltre.setText(champFiltre.getText());
                                    }
                                });
                            titre.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        afficherOnglet(index);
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
                        TextView vide = new TextView(MainActivity.this);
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
    private void fermerOnglet(final int index) {
        if (index < 0 || index >= onglets.size()) {return;}
        final Onglet onglet = onglets.get(index);
        // Synchroniser le contenu depuis l'éditeur avant de vérifier
        if (onglet.vue != null) {onglet.contenu = onglet.vue.getText().toString();}
        if (onglet.modifie) {
            new AlertDialog.Builder(this)
                .setTitle("Fermer l'onglet")
                .setMessage("Les modifications de " + onglet.nom + " ne sont pas enregistrées.")
                .setPositiveButton("Fermer",
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {supprimerOnglet(index);}
                })
                .setNegativeButton("Annuler", null)
                .show();
        } else {supprimerOnglet(index);}
    }
    private void supprimerOnglet(int index) {
        Onglet supprime = onglets.get(index);
        // Détruire l'éditeur de l'onglet supprimé
        if (supprime.vue != null) {
            conteneurEditeur.removeView(supprime.scrollHorizontal);
            supprime.vue = null;
            supprime.scrollVue = null;
            supprime.scrollHorizontal = null;
        }
        onglets.remove(index);
        if (onglets.size() == 0) {
            ongletActif = -1;
            zoneTexte = null;
            nouveauOnglet();
        } else {
            if (index == ongletActif) {
                ongletActif = -1;
                zoneTexte = null;
                afficherOnglet(Math.min(index, onglets.size() - 1));
            } else if (index < ongletActif) {
                ongletActif--;
                afficherOnglet(ongletActif);
            } else {actualiserOnglets();}
        }
    }
    // --- OUVERTURE DE FICHIERS --- //
    private void ouvrirFichier() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        try {startActivityForResult(Intent.createChooser(intent, "Choisir un fichier"), REQUEST_OPEN);}
        catch (Exception e) {Toast.makeText(this, "Impossible d'ouvrir l'explorateur", Toast.LENGTH_SHORT).show();}
    }
    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OPEN
            && resultCode == RESULT_OK
            && data != null) {
            Uri uri = data.getData();
            if (uri != null) {lireFichier(uri);}
        }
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
            // Récupérer les URI du raccourci de la bulle (tableau)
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
            // Compatibilité avec les anciens envois sous forme de liste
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
            // Compatibilité avec l'ancien système à fichier unique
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
            for (int i = 0; i < fichiers.size(); i++) {lireFichier(fichiers.get(i));}
            return;
        }
        // Si c'est un partage de texte
        if (Intent.ACTION_SEND.equals(action)
            || Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            CharSequence texte = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (texte != null) {
                nouveauOnglet();
                Onglet onglet = onglets.get(onglets.size() - 1);
                onglet.contenu = texte.toString();
                onglet.vue.setText(texte.toString());
                onglet.modifie = false;
            }
        }
    }
    private void lireFichier(Uri uri) {
        try {
            InputStream input;
            if ("file".equals(uri.getScheme())) {
                input = new FileInputStream(new File(uri.getPath()));
            } else {input = getContentResolver().openInputStream(uri);}
            if (input == null) {throw new Exception("Fichier inaccessible");}
            BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
            StringBuilder contenu = new StringBuilder();
            String ligne;
            while ((ligne = reader.readLine()) != null) {
                contenu.append(ligne);
                contenu.append("\n");
            }
            reader.close();
            Onglet onglet = new Onglet(obtenirNomAffiche(uri));
            onglet.uri = uri;
            onglet.contenu = contenu.toString();
            onglet.modifie = false;
            onglets.add(onglet);
            afficherOnglet(onglets.size() - 1);
        } catch (Exception e) {Toast.makeText(this, "Erreur d'ouverture : " + e.getMessage(), Toast.LENGTH_LONG).show();}
    }
    private String obtenirNomFichier(Uri uri) {
        String nom = uri.getLastPathSegment();
        if (nom == null || nom.length() == 0) {nom = "Fichier";}
        if (nom.contains(":")) {nom = nom.substring(nom.lastIndexOf(":") + 1);}
        return nom;
    }
    // Obtenir le nom d'affichage via le ContentResolver (comme le panneau d'informations)
    private String obtenirNomAffiche(Uri uri) {
        if (uri == null) {return "Fichier";}
        // Fichier classique : garder uniquement le dernier segment du chemin
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            String nom = uri.getLastPathSegment();
            if (nom == null || nom.length() == 0) {return "Fichier";}
            int separateur = nom.lastIndexOf('/');
            if (separateur >= 0) {nom = nom.substring(separateur + 1);}
            if (nom.length() == 0) {return "Fichier";}
            return nom;
        }
        // URI Android : interroger le fournisseur pour le nom d'affichage
        android.database.Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri, new String[] {android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                        if (index >= 0 && !cursor.isNull(index)) {
                            String nom = cursor.getString(index);
                            if (nom != null && nom.length() > 0) {return nom;}
                        }
                    }
                } finally {cursor.close();}
            }
        } catch (Exception e) {android.util.Log.e("FICHIER", "Erreur nom d'affichage", e);}
        // Repli sur l'ancienne méthode
        return obtenirNomFichier(uri);
    }
    // Afficher les informations du fichier actif
    private void afficherInformationsFichier() {
        if (ongletActif < 0 || onglets.size() == 0) {return;}
        Onglet onglet = onglets.get(ongletActif);
        String nom = onglet.nom;
        String chemin = "Fichier non enregistré";
        String tailleFichier = "Indisponible";
        String md5 = "Indisponible";
        String dateModification = "Indisponible";
        if (onglet.uri != null) {
            Uri uri = onglet.uri;
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                // Fichier classique
                File fichier = new File(uri.getPath());
                chemin = fichier.getAbsolutePath();
                if (fichier.exists()) {
                    long taille = fichier.length();
                    tailleFichier = String.format(Locale.getDefault(), "%.2f Ko", taille / 1024.0);
                    dateModification = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date(fichier.lastModified()));
                    try {md5 = calculerMD5(fichier);}
                    catch (Exception e) {md5 = "Erreur de calcul";}
                }
            } else {
                // URI Android (MiXplorer, SAF, DocumentsProvider...)
                chemin = obtenirCheminPhysique(uri);
                // Récupérer le nom et la taille
                try {android.database.Cursor cursor = getContentResolver().query(uri, new String[] {android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE}, null, null, null);
                    if (cursor != null) {
                        try {
                            if (cursor.moveToFirst()) {
                                int indexNom = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                                int indexTaille = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE);
                                if (indexNom >= 0 && !cursor.isNull(indexNom)) {nom = cursor.getString(indexNom);}
                                if (indexTaille >= 0 && !cursor.isNull(indexTaille)) {
                                    long taille = cursor.getLong(indexTaille);
                                    tailleFichier = String.format(Locale.getDefault(), "%.2f Ko", taille / 1024.0);
                                }
                            }
                        } finally {cursor.close();}
                    }
                } catch (Exception e) {android.util.Log.e("FICHIER", "Erreur nom/taille", e);}
                // Récupérer la date de modification
                try {
                    android.database.Cursor cursor = getContentResolver().query(uri, new String[] {android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED}, null, null, null);
                    if (cursor != null) {
                        try {
                            if (cursor.moveToFirst()) {
                                int index = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED);
                                if (index >= 0 && !cursor.isNull(index)) {
                                    long timestamp = cursor.getLong(index);
                                    dateModification = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date(timestamp));
                                }
                            }
                        } finally {cursor.close();}
                    }
                } catch (Exception e) {android.util.Log.e("FICHIER", "Erreur date", e);}
                // Calculer le MD5
                try {
                    InputStream input = getContentResolver().openInputStream(uri);
                    if (input != null) {md5 = calculerMD5(input);}
                } catch (Exception e) {md5 = "Erreur de calcul";}
            }
        }
        // Compter les éléments de la sélection
        int debutSelection = zoneTexte.getSelectionStart();
        int finSelection = zoneTexte.getSelectionEnd();
        int lignesSelectionnees = 0;
        int motsSelectionnes = 0;
        int caracteresSelectionnes = 0;
        if (debutSelection >= 0 && finSelection >= 0 && debutSelection != finSelection) {
            String selection = zoneTexte.getText().subSequence(Math.min(debutSelection, finSelection), Math.max(debutSelection, finSelection)).toString();
            caracteresSelectionnes = selection.length();
            // Compter les lignes sélectionnées
            lignesSelectionnees = selection.split("\n", -1).length;
            // Compter les mots sélectionnés
            String texteNettoye = selection.trim();
            if (!texteNettoye.isEmpty()) {motsSelectionnes = texteNettoye.split("\\s+").length;}
        }
        // Créer la fenêtre d'informations
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25, 15, 25, 15);
        TextView infos = new TextView(this);
        infos.setText(
            "Nom : " + nom +
            "\n\nChemin : " + chemin +
            "\n\nTaille : " + tailleFichier +
            "\n\nMD5 : " + md5 +
            "\n\nDate de modification : " + dateModification +
            "\n\n=== SÉLECTION ===" +
            "\nLignes : " + lignesSelectionnees +
            "\nMots : " + motsSelectionnes +
            "\nCaractères : " + caracteresSelectionnes
        );
        infos.setTextSize(14);
        infos.setTextIsSelectable(true);
        infos.setPadding(5, 5, 5, 5);
        layout.addView(infos);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        new AlertDialog.Builder(this)
            .setTitle("Informations du fichier")
            .setView(scroll)
            .setPositiveButton("Fermer", null)
            .show();
    }
    // Calculer le MD5 d'un fichier classique
    private String calculerMD5(File fichier) throws Exception {
        InputStream input = new FileInputStream(fichier);
        try {return calculerMD5(input);}
        finally {input.close();}
    }
    // Calculer le MD5 à partir d'un flux
    private String calculerMD5(InputStream input) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("MD5");
        byte[] buffer = new byte[8192];
        int longueur;
        try {while ((longueur = input.read(buffer)) != -1) {digest.update(buffer, 0, longueur);}}
        finally {input.close();}
        byte[] hash = digest.digest();
        StringBuilder resultat = new StringBuilder();
        for (byte b : hash) {resultat.append(String.format(Locale.US, "%02x", b & 0xff));}
        return resultat.toString();
    }
    private String obtenirCheminPhysique(Uri uri) {
        if (uri == null) {return "Chemin indisponible";}
        if ("file".equalsIgnoreCase(uri.getScheme())) {return uri.getPath();}
        android.database.Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex("_data");
                if (index >= 0 && !cursor.isNull(index)) {
                    String chemin = cursor.getString(index);
                    if (chemin != null && chemin.startsWith("/")) {return chemin;}
                }
            }
        } catch (Exception e) {android.util.Log.e("CHEMIN", "Erreur : ", e);}
        finally {if (cursor != null) {cursor.close();}}
        return "Chemin physique indisponible";
    }
    // --- ENREGISTREMENT --- //
// Enregistre un onglet donné (retourne true si enregistré)
    private boolean enregistrerOnglet(final Onglet onglet) {
        if (onglet.vue != null) {onglet.contenu = onglet.vue.getText().toString();}
        if (onglet.uri != null) {sauvegarderUri(onglet); return true;}
        return false; // pas d'emplacement : nécessite "Enregistrer sous"
    }

    private void enregistrerFichier() {
        if (ongletActif < 0 || zoneTexte == null) {return;}
        final Onglet onglet = onglets.get(ongletActif);
        // Sauvegarde directe si le fichier a déjà un emplacement
        if (enregistrerOnglet(onglet)) {return;}
        // Sinon : demander un nom ("Enregistrer sous")
        final EditText nom = new EditText(this);
        nom.setSingleLine(true);
        nom.setText(onglet.nom);
        nom.setSelection(nom.length());
        new AlertDialog.Builder(this)
            .setTitle("Enregistrer sous")
            .setMessage("Nom du fichier :")
            .setView(nom)
            .setPositiveButton("Enregistrer",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String nomFichier = nom.getText().toString().trim();
                    if (nomFichier.length() == 0) {return;}
                    sauvegarderNouveau(onglet, nomFichier);
                }
            })
            .setNegativeButton("Annuler", null)
            .show();
    }
    private void sauvegarderUri(Onglet onglet) {
        try {
            OutputStream output;
            if ("file".equals(onglet.uri.getScheme())) {output = new FileOutputStream(new File(onglet.uri.getPath()));}
            else {output = getContentResolver().openOutputStream(onglet.uri, "wt");}
            if (output == null) {throw new Exception("Écriture impossible");}
            OutputStreamWriter writer = new OutputStreamWriter(output, "UTF-8");
            writer.write(onglet.contenu);
            writer.close();
            onglet.modifie = false;
            actualiserOnglets();
            Toast.makeText(this, "Enregistrement terminé", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {Toast.makeText(this, "Erreur d'enregistrement : " + e.getMessage(), Toast.LENGTH_LONG).show();}
    }
    private void sauvegarderNouveau(Onglet onglet, String nomFichier) {
        try {
            if (!nomFichier.contains(".")) {nomFichier += ".txt";}
            File dossier = new File(android.os.Environment.getExternalStorageDirectory(), "EditeurTexte");
            if (!dossier.exists() && !dossier.mkdirs()) {throw new Exception("Impossible de créer le dossier");}
            File fichier = new File(dossier, nomFichier);
            OutputStream output = new FileOutputStream(fichier);
            OutputStreamWriter writer = new OutputStreamWriter(output, "UTF-8");
            writer.write(onglet.contenu);
            writer.close();
            onglet.nom = nomFichier;
            onglet.uri = Uri.fromFile(fichier);
            onglet.modifie = false;
            actualiserOnglets();
            Toast.makeText(this, "Fichier enregistré dans EditeurTexte", Toast.LENGTH_LONG).show();
        } catch (Exception e) {Toast.makeText(this, "Erreur : " + e.getMessage(), Toast.LENGTH_LONG).show();}
    }
    // Recharger le fichier de l'onglet actif
    private void rechargerFichier() {
        if (ongletActif < 0 || zoneTexte == null) {return;}
        final Onglet onglet = onglets.get(ongletActif);
        // Vérifier que le fichier possède un emplacement d'origine
        if (onglet.uri == null) {
            Toast.makeText(this, "Ce fichier n'a pas encore été enregistré ou ouvert.", Toast.LENGTH_SHORT).show();
            return;
        }
        // Demander confirmation avant d'écraser le contenu actuel
        new AlertDialog.Builder(this)
            .setTitle("Recharger le fichier")
            .setMessage("Le contenu actuel sera remplacé par celui du fichier. Continuer ?")
            .setPositiveButton("Recharger",
            new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        InputStream input;
                        if ("file".equals(onglet.uri.getScheme())) {input = new FileInputStream(new File(onglet.uri.getPath()));}
                        else {input = getContentResolver().openInputStream(onglet.uri);}
                        if (input == null) {throw new Exception("Fichier inaccessible");}
                        BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
                        StringBuilder contenu = new StringBuilder();
                        String ligne;
                        while ((ligne = reader.readLine()) != null) {
                            contenu.append(ligne);
                            contenu.append("\n");
                        }
                        reader.close();
                        // Remplacer le contenu de l'onglet
                        onglet.contenu = contenu.toString();
                        onglet.modifie = false;
                        // Remplacer le texte de l'éditeur
                        // (réinitialise l'historique natif : normal pour un rechargement)
                        onglet.vue.setText(onglet.contenu);
                        // Restaurer la position du curseur
                        int position = Math.min(onglet.positionCurseur, onglet.vue.length());
                        onglet.vue.setSelection(position);
                        // Restaurer la position du défilement après recalcul de la hauteur
                        onglet.scrollVue.post(new Runnable() {
                                @Override
                                public void run() {
                                    int hauteurContenu = onglet.scrollVue.getChildAt(0).getHeight();
                                    int hauteurVue = onglet.scrollVue.getHeight();
                                    int positionMax = Math.max(0, hauteurContenu - hauteurVue);
                                    onglet.scrollVue.scrollTo(0, Math.min(onglet.positionScroll, positionMax));
                                }
                            });
                        actualiserOnglets();
                        Toast.makeText(MainActivity.this, "Fichier rechargé", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {Toast.makeText(MainActivity.this, "Erreur de rechargement : " + e.getMessage(), Toast.LENGTH_LONG).show();}
                }
            })
            .setNegativeButton("Annuler", null)
            .show();
    }
    private void ouvrirStyle() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 10, 20, 10);
        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(layout);
        // Taille du texte
        final TextView titreTaille = new TextView(this);
        titreTaille.setText("Taille du texte : " + (int) tailleTexte + " sp");
        titreTaille.setTextSize(15);
        final SeekBar sliderTaille = new SeekBar(this);
        sliderTaille.setMax(40);
        sliderTaille.setProgress((int) tailleTexte - 8);
        sliderTaille.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    tailleTexte = progress + 8;
                    // Appliquer à tous les éditeurs existants
                    for (int i = 0; i < onglets.size(); i++) {
                        Onglet o = onglets.get(i);
                        if (o.vue != null) {o.vue.setTextSize(tailleTexte);}
                    }
                    sauvegarderStyle();
                    titreTaille.setText("Taille du texte : " + (int) tailleTexte + " sp");
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        layout.addView(titreTaille);
        layout.addView(sliderTaille);
        // Désactiver le retour à la ligne
        final CheckBox caseRetourLigne = new CheckBox(this);
        caseRetourLigne.setText("Désactiver le retour à la ligne");
        caseRetourLigne.setChecked(!retourLigne);
        caseRetourLigne.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(
                    android.widget.CompoundButton buttonView,
                    boolean isChecked) {
                    retourLigne = !isChecked;
                    for (int i = 0; i < onglets.size(); i++) {
                        Onglet o = onglets.get(i);
                        if (o.vue != null) {
                            o.vue.setHorizontallyScrolling(!retourLigne);
                            if (retourLigne) {o.scrollHorizontal.scrollTo(0, 0);}
                        }
                    }
                    // Recalculer les largeurs de tous les éditeurs
                    actualiserLargeurs();
                    sauvegarderStyle();
                }
            });
        layout.addView(caseRetourLigne);
        // Opacité du fond
        final TextView titreOpacite = new TextView(this);
        titreOpacite.setText("Opacité du fond : " + opaciteFond + " %");
        titreOpacite.setTextSize(15);
        titreOpacite.setPadding(0, 20, 0, 0);
        SeekBar sliderOpacite = new SeekBar(this);
        sliderOpacite.setMax(100);
        sliderOpacite.setProgress(opaciteFond);
        sliderOpacite.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(
                    SeekBar seekBar, int progress, boolean fromUser) {
                    opaciteFond = progress;
                    appliquerStyle();
                    sauvegarderStyle();
                    titreOpacite.setText("Opacité du fond : " + progress + " %");
                }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        layout.addView(titreOpacite);
        layout.addView(sliderOpacite);
        // Bouton clair / sombre
        final Button btnTheme = new Button(this);
        btnTheme.setText(themeSombre ? "Passer en mode clair" : "Passer en mode sombre");
        btnTheme.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    themeSombre = !themeSombre;
                    if (themeSombre) {
                        couleurFond = Color.BLACK;
                        couleurTexte = Color.WHITE;
                        btnTheme.setText("Passer en mode clair");
                    } else {
                        couleurFond = Color.WHITE;
                        couleurTexte = Color.BLACK;
                        btnTheme.setText("Passer en mode sombre");
                    }
                    appliquerStyle();
                    sauvegarderStyle();
                }
            });
        layout.addView(btnTheme);
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Style de l'éditeur")
            .setView(scroll)
            .setPositiveButton("Fermer", null)
            .create();
        dialog.show();
    }
    private void appliquerStyle() {
        int alpha = (int) (opaciteFond * 255 / 100);
        int fond = Color.argb(alpha, Color.red(couleurFond), Color.green(couleurFond), Color.blue(couleurFond));
        // Arrière-plan de toute l'application
        layoutPrincipal.setBackgroundColor(fond);
        // Appliquer les couleurs aux éditeurs
        for (int i = 0; i < onglets.size(); i++) {
            Onglet o = onglets.get(i);
            if (o.vue != null) {
                o.vue.setBackgroundColor(Color.TRANSPARENT);
                // Appliquer la couleur du texte
                o.vue.setTextColor(couleurTexte);
                // Appliquer la couleur du curseur
                if (Build.VERSION.SDK_INT >= 29) {o.vue.setTextCursorDrawable(null);}
            }
        }
    }
    private void sauvegarderStyle() {
        android.content.SharedPreferences prefs = getSharedPreferences("StyleEditeur", MODE_PRIVATE);
        android.content.SharedPreferences.Editor editor = prefs.edit();
        editor.putFloat("tailleTexte", tailleTexte);
        editor.putInt("opaciteFond", opaciteFond);
        editor.putBoolean("themeSombre", themeSombre);
        editor.putInt("couleurFond", couleurFond);
        editor.putInt("couleurTexte", couleurTexte);
        editor.putBoolean("retourLigne", retourLigne);
        editor.commit();
    }
    private void chargerStyle() {
        android.content.SharedPreferences prefs = getSharedPreferences("StyleEditeur", MODE_PRIVATE);
        tailleTexte = prefs.getFloat("tailleTexte", 16);
        opaciteFond = prefs.getInt("opaciteFond", 100);
        themeSombre = prefs.getBoolean("themeSombre", true);
        couleurFond = prefs.getInt("couleurFond", Color.BLACK);
        couleurTexte = prefs.getInt("couleurTexte", Color.WHITE);
        retourLigne = prefs.getBoolean("retourLigne", true);
        appliquerStyle();
    }
    private void ouvrirRecherche() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(15, 5, 15, 5);
        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(layout);
        final EditText champRecherche = new EditText(this);
        champRecherche.setHint("Rechercher le texte...");
        champRecherche.setTextSize(15);
        champRecherche.setSingleLine(false);
        champRecherche.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        champRecherche.setGravity(Gravity.TOP | Gravity.LEFT);
        champRecherche.setMaxLines(5);
        final EditText champRemplacement = new EditText(this);
        champRemplacement.setHint("Remplacer par...");
        champRemplacement.setTextSize(15);
        champRemplacement.setSingleLine(false);
        champRemplacement.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        champRemplacement.setGravity(Gravity.TOP | Gravity.LEFT);
        champRemplacement.setMaxLines(5);
        final CheckBox casse = new CheckBox(this);
        casse.setText("Respecter la casse");
        layout.addView(champRecherche);
        layout.addView(champRemplacement);
        layout.addView(casse);
        // Restaurer les dernières valeurs
        champRecherche.setText(derniereRecherche);
        champRemplacement.setText(dernierRemplacement);
        casse.setChecked(derniereCasse);
        // Paramètres pour que chaque bouton prenne exactement 50% de la largeur
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        // --- Ligne 1 ---
        LinearLayout ligne1 = new LinearLayout(this);
        ligne1.setOrientation(LinearLayout.HORIZONTAL);
        Button btnChercherPrecedent = new Button(this);
        btnChercherPrecedent.setText("Précédent");
        ligne1.addView(btnChercherPrecedent, params);
        Button btnChercherSuivant = new Button(this);
        btnChercherSuivant.setText("Suivant");
        ligne1.addView(btnChercherSuivant, params);
        // --- Ligne 2 ---
        LinearLayout ligne2 = new LinearLayout(this);
        ligne2.setOrientation(LinearLayout.HORIZONTAL);
        Button btnRemplacer = new Button(this);
        btnRemplacer.setText("Remplacer");
        ligne2.addView(btnRemplacer, params);
        Button btnTout = new Button(this);
        btnTout.setText("Remplacer tout");
        ligne2.addView(btnTout, params);     
        // --- Ligne 3 ---
        LinearLayout ligne3 = new LinearLayout(this);
        ligne3.setOrientation(LinearLayout.HORIZONTAL);
        Button btnRechercherToutOnglets = new Button(this);
        btnRechercherToutOnglets.setText("Rechercher tout onglets");
        ligne3.addView(btnRechercherToutOnglets, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // --- Ligne 4 ---
        LinearLayout ligne4 = new LinearLayout(this);
        ligne4.setOrientation(LinearLayout.HORIZONTAL);
        Button btnToutOnglets = new Button(this);
        btnToutOnglets.setText("Remplacer tout onglets");
        ligne4.addView(btnToutOnglets, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        // Ajout des lignes au layout principal
        layout.addView(ligne1);
        layout.addView(ligne2);
        layout.addView(ligne3);
        layout.addView(ligne4);
        final AlertDialog dialog = new AlertDialog.Builder(this)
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
                        Toast.makeText(MainActivity.this, "Saisissez un texte à rechercher", Toast.LENGTH_SHORT).show();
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
        String texte = zoneTexte.getText().toString();
        int depart = zoneTexte.getSelectionStart() - 1;
        int position = -1;
        // Chercher vers le début du texte
        for (int i = Math.min(depart, texte.length() - recherche.length());
             i >= 0; i--) {
            if (texte.regionMatches(!respecterCasse, i, recherche, 0, recherche.length())) {
                position = i;
                break;
            }
        }
        // Recommencer depuis la fin si aucun résultat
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
        else {Toast.makeText(this, "Texte introuvable", Toast.LENGTH_SHORT).show();}
    }
    private void rechercherTexteSuivant(String recherche, boolean respecterCasse) {
        String texte = zoneTexte.getText().toString();
        int depart = zoneTexte.getSelectionEnd();
        int position = trouverTexte(texte, recherche, depart, respecterCasse);
        if (position == -1 && depart > 0) {position = trouverTexte(texte, recherche, 0, respecterCasse);}
        if (position != -1) {
            zoneTexte.requestFocus();
            zoneTexte.setSelection(position, position + recherche.length());
        }
        else {Toast.makeText(this, "Texte introuvable", Toast.LENGTH_SHORT).show();}
    }
    private void remplacerTexte(String recherche, String remplacement, boolean respecterCasse) {
        String texte = zoneTexte.getText().toString();
        int debut = zoneTexte.getSelectionStart();
        int fin = zoneTexte.getSelectionEnd();
        boolean selectionValide = false;
        if (debut >= 0 && fin >= debut
            && fin - debut == recherche.length()) {
            selectionValide = texte.regionMatches(!respecterCasse, debut, recherche, 0, recherche.length());
        }
        if (!selectionValide) {
            int position = trouverTexte(texte, recherche, Math.max(0, zoneTexte.getSelectionEnd()), respecterCasse);
            if (position == -1) {position = trouverTexte(texte, recherche, 0, respecterCasse);}
            if (position == -1) {
                Toast.makeText(this, "Texte introuvable", Toast.LENGTH_SHORT).show();
                return;
            }
            debut = position;
            fin = position + recherche.length();
        }
        zoneTexte.getText().replace(debut, fin, remplacement);
        int nouvellePosition = debut + remplacement.length();
        if (nouvellePosition <= zoneTexte.length()) {zoneTexte.setSelection(nouvellePosition);}
        Toast.makeText(this, "Remplacement effectué", Toast.LENGTH_SHORT).show();
    }
    private void remplacerTout(String recherche, String remplacement, boolean respecterCasse) {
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
            Toast.makeText(this, nombre + " remplacement(s) effectué(s)", Toast.LENGTH_LONG).show();
        } else {Toast.makeText(this, "Aucune occurrence trouvée", Toast.LENGTH_SHORT).show();}
    }
    // Rechercher toutes les occurrences dans tous les onglets ouverts
    private void rechercherToutOnglets(String recherche, boolean respecterCasse) {
        if (recherche.length() == 0) {return;}
        StringBuilder resultat = new StringBuilder();
        int total = 0;
        for (int i = 0; i < onglets.size(); i++) {
            Onglet onglet = onglets.get(i);
            String texte;
            if (onglet.vue != null) {texte = onglet.vue.getText().toString();}
            else {texte = onglet.contenu;}
            int position = 0;
            int nombre = 0;
            while (position <= texte.length() - recherche.length()) {
                int trouve = trouverTexte(texte, recherche, position, respecterCasse);
                if (trouve == -1) {break;}
                // Calculer le numéro de ligne
                int numeroLigne = 1;
                for (int j = 0; j < trouve; j++) {
                    if (texte.charAt(j) == '\n') {numeroLigne++;}
                }
                // Récupérer toute l'occurrence, même si elle contient plusieurs lignes
                String contenuOccurrence = texte.substring(trouve, trouve + recherche.length());
                // Ajouter le résultat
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
                // Continuer après l'occurrence trouvée
                position = trouve + recherche.length();
            }
        }
        if (total == 0) {
            Toast.makeText(this, "Aucune occurrence trouvée dans les onglets", Toast.LENGTH_SHORT).show();
            return;
        }
        // Afficher les résultats dans une fenêtre
        TextView affichage = new TextView(this);
        affichage.setText(total + " occurrence(s) trouvée(s)\n" + resultat.toString());
        affichage.setTextSize(14);
        affichage.setPadding(15, 15, 15, 15);
        affichage.setTextIsSelectable(true);
        affichage.setTypeface(Typeface.MONOSPACE);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(affichage);
        new AlertDialog.Builder(this)
            .setTitle("Résultats de recherche")
            .setView(scroll)
            .setPositiveButton("Fermer", null)
            .show();
    }
    // Remplacer toutes les occurrences dans tous les onglets ouverts
    private void remplacerToutOnglets(String recherche, String remplacement, boolean respecterCasse) {
        if (recherche.length() == 0) {return;}
        int totalRemplacements = 0;
        for (int i = 0; i < onglets.size(); i++) {
            Onglet onglet = onglets.get(i);
            // Récupérer le texte de l'onglet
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
            // Appliquer les modifications uniquement si nécessaire
            if (nombre > 0) {
                String nouveauTexte = resultat.toString();
                onglet.contenu = nouveauTexte;
                if (onglet.vue != null) {onglet.vue.getText().replace(0, onglet.vue.length(), nouveauTexte);}
                totalRemplacements += nombre;
            }
        }
        // Afficher le résultat
        if (totalRemplacements > 0) {
            actualiserOnglets();
            Toast.makeText(this, totalRemplacements + " remplacement(s) effectué(s) dans tous les onglets", Toast.LENGTH_LONG).show();
        } else {Toast.makeText(this, "Aucune occurrence trouvée dans les onglets", Toast.LENGTH_SHORT).show();}
    }
}

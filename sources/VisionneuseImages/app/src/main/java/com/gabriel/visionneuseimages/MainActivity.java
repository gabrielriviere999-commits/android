package com.gabriel.visionneuseimages;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.os.Environment;
import android.content.Intent;
import android.net.Uri;
import android.content.ClipData;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ToggleButton;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.FrameLayout;
import android.database.Cursor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.media.ExifInterface;
import java.text.SimpleDateFormat;
import java.io.InputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.Date;
import android.content.res.Configuration;
public class MainActivity extends Activity {
    private View layoutPrincipal;
    private android.widget.Button boutonInterface;
    private boolean interfaceVisible = true;
    private View conteneurImage;
    private View panneauOpacite;
    private android.widget.SeekBar curseurOpacite;
    private TextView texteOpacite;
    private static final int REQUEST_IMAGE = 100;
    private static final int REQUEST_DOSSIER_SAF = 101;
    private ArrayList<Uri> images = new ArrayList<Uri>();
    private int imageActive = -1;
    private ImageViewZoom imageView;
    private TextView zoneClavier;
    private TextView titreImage;
    private BubbleReceiver bubbleReceiver;
    private Spinner spinnerTri;
    private int critereTri = 0;
    private BarreVignettes barreVignettes;
    private FrameLayout conteneurVignettesHorizontales;
    private FrameLayout conteneurVignettesVerticales;
    private int visibiliteVignettesHorizontales = View.GONE;
    private int visibiliteVignettesVerticales = View.GONE;
    private GestionnaireFormats gestionnaireFormats;
    private ToggleButton casePixelArt;
    private View apercuCouleur;
    private TextView texteCouleur;
    private Button btnCopierCouleur;
    private int couleurActuelle = android.graphics.Color.WHITE;
    private android.widget.VideoView videoView;
    private android.widget.MediaController controleurVideo;
    private AffichageImage360 affichage360;
    private Spinner spinnerResolution360;
    private SharedPreferences preferences;
    private int maxLargeur360 = 4096;
    private int maxHauteur360 = 2048;
    private static final String PREF_RESOLUTION_360 = "resolution_360";
    private int modeAffichage = 0;
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        preferences = getSharedPreferences("parametres_visionneuse", MODE_PRIVATE);
        spinnerResolution360 = (Spinner) findViewById(R.id.spinnerResolution360);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this, R.array.resolutions_360, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerResolution360.setAdapter(adapter);
        // Restaurer le dernier choix enregistré
        int choix = preferences.getInt(PREF_RESOLUTION_360, 1);
        spinnerResolution360.setSelection(choix);
        // Appliquer la résolution choisie
        appliquerResolution360(choix);
        spinnerResolution360.setOnItemSelectedListener(
            new android.widget.AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    appliquerResolution360(position);
                    preferences.edit().putInt(PREF_RESOLUTION_360, position).apply();
                    if (modeAffichage == 1 && imageActive >= 0 && imageActive < images.size()) {afficherImage(imageActive);}
                }
                @Override
                public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            }
        );
        layoutPrincipal = findViewById(R.id.layoutPrincipal);
        conteneurImage = findViewById(R.id.conteneurImage);
        conteneurVignettesHorizontales = (FrameLayout) findViewById(R.id.conteneurVignettesHorizontales);
        conteneurVignettesVerticales = (FrameLayout) findViewById(R.id.conteneurVignettesVerticales);
        panneauOpacite = findViewById(R.id.panneauOpacite);
        curseurOpacite = (android.widget.SeekBar) findViewById(R.id.curseurOpacite);
        texteOpacite = (TextView) findViewById(R.id.texteOpacite);
        // Restaurer la dernière opacité enregistrée.
        final android.content.SharedPreferences preferences = getSharedPreferences("preferences_opacite", MODE_PRIVATE);
        int opacite = preferences.getInt("opacite_fond", 100);
        curseurOpacite.setProgress(opacite);
        appliquerOpacite(opacite);
        curseurOpacite.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                    appliquerOpacite(progress);
                    texteOpacite.setText("Opacité du fond : " + progress + " %");
                }
                @Override
                public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}
                @Override
                public void onStopTrackingTouch(android.widget.SeekBar seekBar) {preferences.edit().putInt("opacite_fond", seekBar.getProgress()).apply();}
            }
        );
        demanderAccesTousFichiers();
        imageView = (ImageViewZoom) findViewById(R.id.imageView);
        imageView.definirGlissementListener(new ImageViewZoom.GlissementListener() {
                @Override
                public void imageSuivante() {MainActivity.this.imageSuivante();}
                @Override
                public void imagePrecedente() {MainActivity.this.imagePrecedente();}
            });
        apercuCouleur = findViewById(R.id.apercuCouleur);
        texteCouleur = (TextView) findViewById(R.id.texteCouleur);
        btnCopierCouleur = (Button) findViewById(R.id.btnCopierCouleur);
        imageView.definirCouleurSelectionneeListener(new ImageViewZoom.CouleurSelectionneeListener() {
                @Override
                public void couleurSelectionnee(int couleur) {
                    couleurActuelle = couleur;
                    String hex = String.format(Locale.US, "#%06x", (0xFFFFFF & couleur));
                    apercuCouleur.setBackgroundColor(couleur);
                    texteCouleur.setText(hex);
                }
            }
        );
        btnCopierCouleur.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String hex = String.format(Locale.US, "#%06x", (0xFFFFFF & couleurActuelle));
                    android.content.ClipboardManager pressePapier = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    ClipData contenu = ClipData.newPlainText("Couleur", hex);
                    pressePapier.setPrimaryClip(contenu);
                    Toast.makeText(MainActivity.this, hex + " copié", Toast.LENGTH_SHORT).show();
                }
            });
        casePixelArt = findViewById(R.id.casePixelArt);
        final android.content.SharedPreferences preferencesPixel = getSharedPreferences("preferences_pixel_art", MODE_PRIVATE);
        boolean pixelArt = preferencesPixel.getBoolean("pixel_art", false);
        casePixelArt.setChecked(pixelArt);
        imageView.setFiltrageBilineaire(!pixelArt);
        casePixelArt.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(
                    android.widget.CompoundButton bouton, boolean coche) {
                    if (affichage360 != null) {affichage360.definirPixelArt(casePixelArt.isChecked());}
                    imageView.setFiltrageBilineaire(!coche);
                    preferencesPixel.edit().putBoolean("pixel_art", coche).apply();
                }
            }
        );
        Spinner spinnerAffichage = (Spinner) findViewById(R.id.spinnerAffichage);
        ArrayAdapter<String> adaptateurAffichage = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, getResources().getStringArray(R.array.modes_affichage));
        adaptateurAffichage.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAffichage.setAdapter(adaptateurAffichage);
        final android.content.SharedPreferences preferencesAffichage = getSharedPreferences("preferences_affichage", MODE_PRIVATE);
        modeAffichage = preferencesAffichage.getInt("mode_affichage", 0);
        spinnerAffichage.setSelection(modeAffichage);
        spinnerResolution360.setVisibility(modeAffichage == 1 ? View.VISIBLE : View.GONE);
        spinnerAffichage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    modeAffichage = position;
                    // Afficher la résolution uniquement en mode panorama 360°.
                    if (modeAffichage == 1) {spinnerResolution360.setVisibility(View.VISIBLE);}
                    else {spinnerResolution360.setVisibility(View.GONE);}
                    preferencesAffichage.edit().putInt("mode_affichage", position).apply();
                    if (imageActive >= 0 && imageActive < images.size()) {afficherImage(imageActive);}
                }
                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            }
        );
        videoView = (android.widget.VideoView) findViewById(R.id.videoView);
        controleurVideo = new android.widget.MediaController(this);
        controleurVideo.setAnchorView(videoView);
        videoView.setMediaController(controleurVideo);
        videoView.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(android.media.MediaPlayer mp) {
                    controleurVideo.setAnchorView(videoView);
                    videoView.start();
                }
            });
        titreImage = (TextView) findViewById(R.id.titreImage);
        final FrameLayout conteneurImage = (FrameLayout) findViewById(R.id.conteneurImage);
        // Petite zone de focus clavier
        zoneClavier = new TextView(this);
        // zoneClavier.setText("✥");
        zoneClavier.setTextSize(20);
        zoneClavier.setGravity(android.view.Gravity.CENTER);
        zoneClavier.setTextColor(android.graphics.Color.WHITE);
        zoneClavier.setBackgroundColor(0x00000000);
        zoneClavier.setFocusable(true);
        zoneClavier.setFocusableInTouchMode(true);
        zoneClavier.setClickable(true);
        zoneClavier.setContentDescription("Commandes clavier pour déplacer l'image");
        int tailleZone = (int) (44 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams paramsZone = new FrameLayout.LayoutParams(tailleZone, tailleZone, android.view.Gravity.BOTTOM | android.view.Gravity.RIGHT);
        paramsZone.setMargins(0, 0, 12, 12);
        conteneurImage.addView(zoneClavier, paramsZone);
        barreVignettes = new BarreVignettes(
            this,
            conteneurVignettesHorizontales,
            conteneurVignettesVerticales,
            new BarreVignettes.ImageListener() {
                @Override
                public void imageSelectionnee(int position) {afficherImage(position);}
            }
        );
        barreVignettes.definirSelectionListener(
            new BarreVignettes.SelectionListener() {
                @Override
                public void selectionModifiee(ArrayList<Uri> selection) {
                    if (selection.size() > 0) {titreImage.setText(selection.size() + " fichier(s) sélectionné(s)");}
                    else if (imageActive >= 0 && imageActive < images.size()) {titreImage.setText(obtenirNomFichier(images.get(imageActive)) + " (" + (imageActive + 1) + "/" + images.size() + ")");}
                }
            }
        );
        Spinner spinnerVignettes = (Spinner) findViewById(R.id.spinnerVignettes);
        ArrayAdapter<String> adaptateur = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, getResources().getStringArray(R.array.modes_vignettes));
        adaptateur.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerVignettes.setAdapter(adaptateur);
        // Restaurer le choix enregistré.
        spinnerVignettes.setSelection(barreVignettes.obtenirMode());
        // Installer l'écouteur après la restauration.
        spinnerVignettes.setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {barreVignettes.definirMode(position);}
                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            }
        );
        spinnerTri = (Spinner) findViewById(R.id.spinnerTri);
        final android.content.SharedPreferences preferencesTri = getSharedPreferences("preferences_tri", MODE_PRIVATE);
        // Restaurer le dernier choix.
        critereTri = preferencesTri.getInt("critere_tri", 0);
        spinnerTri.setSelection(critereTri);
        spinnerTri.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    critereTri = position;
                    // Enregistrer le choix.
                    preferencesTri.edit().putInt("critere_tri", position).apply();
                    trierImages(position);
                }
                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });
        gestionnaireFormats = new GestionnaireFormats(this, (FrameLayout) findViewById(R.id.conteneurImage));
        Button btnFormats = (Button) findViewById(R.id.btnFormats);
        btnFormats.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {gestionnaireFormats.afficherDialogue();}
            });
        Button btnOuvrir = findViewById(R.id.btnOuvrir);
        Button btnSAF = findViewById(R.id.btnSAF);
        Button btnPrecedent = (Button) findViewById(R.id.btnPrecedent);
        Button btnSuivant = (Button) findViewById(R.id.btnSuivant);
        Button btnZoomReset = (Button) findViewById(R.id.btnZoomReset);
        Button btnActions = (Button) findViewById(R.id.btnActions);
        Button btnOpacite = (Button) findViewById(R.id.btnOpacite);
        btnOuvrir.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {ouvrirExplorateur();}
            });
        btnSAF.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {choisirDossierSaf();}
            });
        btnPrecedent.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {imagePrecedente();}
            });
        btnSuivant.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {imageSuivante();}
            });
        btnZoomReset.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (modeAffichage == 1 && affichage360 != null) {affichage360.reinitialiserVue();}
                    else {imageView.reinitialiserZoom();}
                }
            });
        btnActions.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ArrayList<Uri> selection = barreVignettes.obtenirSelection();
                    // Plusieurs fichiers sélectionnés
                    if (selection.size() > 0) {
                        ActionsImage actions = creerGestionnaireActions();
                        actions.afficherMenuMultiple(v, selection);
                        return;
                    }
                    // Fonctionnement habituel : une seule image
                    if (imageActive < 0 || imageActive >= images.size()) {
                        Toast.makeText(MainActivity.this, "Aucune image affichée", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ActionsImage actions = creerGestionnaireActions();
                    actions.afficherMenu(v, images.get(imageActive));
                }
            });
        btnOpacite.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (panneauOpacite.getVisibility() == View.VISIBLE) {panneauOpacite.setVisibility(View.GONE);}
                    else {panneauOpacite.setVisibility(View.VISIBLE);}
                }
            });
        installerBoutonInterface();
        traiterIntent(getIntent());
        zoneClavier.requestFocus();
    }
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (barreVignettes != null) {
            barreVignettes.reconstruire();
            if (!interfaceVisible) {
                if (conteneurVignettesHorizontales != null) {
                    visibiliteVignettesHorizontales = conteneurVignettesHorizontales.getVisibility();
                    conteneurVignettesHorizontales.setVisibility(View.GONE);
                }
                if (conteneurVignettesVerticales != null) {
                    visibiliteVignettesVerticales = conteneurVignettesVerticales.getVisibility();
                    conteneurVignettesVerticales.setVisibility(View.GONE);
                }
            }
        }
    }
    private void appliquerOpacite(int opacite) {
        int alpha = (int) (255 * opacite / 100.0f);
        int couleur = android.graphics.Color.BLACK;
        couleur = android.graphics.Color.argb(alpha, android.graphics.Color.red(couleur), android.graphics.Color.green(couleur), android.graphics.Color.blue(couleur));
        layoutPrincipal.setBackgroundColor(couleur);
        texteOpacite.setText("Opacité du fond : " + opacite + " %");
    }
    private void modifierZoomActif(float facteur) {
        if (modeAffichage == 1 && affichage360 != null) {affichage360.modifierZoom(facteur);}
        else if (imageView != null) {imageView.modifierZoom(facteur);}
    }
    // --- BOUTON FLOTTANT AFFICHER/MASQUER L'INTERFACE --- //
    private void installerBoutonInterface() {
        FrameLayout conteneur = (FrameLayout) findViewById(R.id.conteneurImage);
        if (boutonInterface != null) {return;}
        boutonInterface = new android.widget.Button(this);
        boutonInterface.setText("≡");
        boutonInterface.setTextSize(18);
        boutonInterface.setContentDescription("Afficher ou masquer l'interface");
        // Rendu flottant : fond sombre semi-transparent, pas d'ombre par défaut.
        boutonInterface.setBackgroundColor(0x66000000);
        boutonInterface.setTextColor(android.graphics.Color.parseColor("#66FFFFFF"));
        // Certaines versions d'ImageButton n'ont pas setText : au cas où, on ignore l'erreur.
        try {boutonInterface.setText("≡");} catch (Exception e) {}
        boutonInterface.setContentDescription("Afficher ou masquer l'interface");
        int taille = (int) (48 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(taille, taille, android.view.Gravity.BOTTOM | android.view.Gravity.LEFT);
        params.setMargins(0, 0, 0, 0);
        boutonInterface.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {basculerInterface();}
            });
        conteneur.addView(boutonInterface, params);
    }
    private void basculerInterface() {appliquerEtatInterface(!interfaceVisible);}
    private final Object tagMasqueeParNous = new Object();
    private void appliquerEtatInterface(boolean visible) {
        interfaceVisible = visible;
        if (!visible) {
            // Mémoriser l'état actuel des vignettes.
            if (conteneurVignettesHorizontales != null) {
                visibiliteVignettesHorizontales = conteneurVignettesHorizontales.getVisibility();
                conteneurVignettesHorizontales.setVisibility(View.GONE);
            }
            if (conteneurVignettesVerticales != null) {
                visibiliteVignettesVerticales = conteneurVignettesVerticales.getVisibility();
                conteneurVignettesVerticales.setVisibility(View.GONE);
            }
        } else {
            if (conteneurVignettesHorizontales != null) {
                conteneurVignettesHorizontales.setVisibility(visibiliteVignettesHorizontales);
            }
            if (conteneurVignettesVerticales != null) {
                conteneurVignettesVerticales.setVisibility(visibiliteVignettesVerticales);
            }
            // Relance le chargement des miniatures après réaffichage.
            if (barreVignettes != null) {
                barreVignettes.actualiserVignettesVisibles();
            }
        }
        // Barre d'outils, titre, panneau d'opacité.
        View barre = findViewById(R.id.barreOutils);
        if (barre != null) {barre.setVisibility(visible ? View.VISIBLE : View.GONE);}
        View titre = findViewById(R.id.titreImage);
        if (titre != null) {titre.setVisibility(visible ? View.VISIBLE : View.GONE);}
        View panneau = findViewById(R.id.panneauOpacite);
        if (panneau != null) {panneau.setVisibility(visible ? View.GONE : View.GONE);}
        if (panneau != null) {panneau.setVisibility(View.GONE);}
        // Vignettes et autres enfants du conteneur.
        FrameLayout conteneur = (FrameLayout) findViewById(R.id.conteneurImage);
        if (conteneur != null) {
            for (int i = 0; i < conteneur.getChildCount(); i++) {
                View enfant = conteneur.getChildAt(i);
                boolean aConserver = enfant == imageView
                    || enfant == videoView || enfant == affichage360 || enfant == zoneClavier || enfant == boutonInterface
                    || (gestionnaireFormats != null && gestionnaireFormats.estUneVueAffichage(enfant));
                if (aConserver) {continue;}
                if (visible) {
                    // On ne réaffiche que ce que NOUS avions masqué.
                    if (enfant.getTag() == tagMasqueeParNous) {
                        enfant.setVisibility(View.VISIBLE);
                        enfant.setTag(null);
                    }
                } else {
                    // On ne masque que ce qui est actuellement visible.
                    if (enfant.getVisibility() == View.VISIBLE) {
                        enfant.setTag(tagMasqueeParNous);
                        enfant.setVisibility(View.GONE);
                    }
                }
            }
        }
    }
    private void appliquerResolution360(int choix) {
        switch (choix) {
            case 0:
                maxLargeur360 = 2048;
                maxHauteur360 = 1024;
                break;
            case 1:
                maxLargeur360 = 4096;
                maxHauteur360 = 2048;
                break;
            case 2:
                maxLargeur360 = 8192;
                maxHauteur360 = 4096;
                break;
            default:
                maxLargeur360 = 4096;
                maxHauteur360 = 2048;
                break;
        }
    }
    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
            int touche = event.getKeyCode();
            // Zoom avec Ctrl
            if (event.isCtrlPressed()) {
                if (touche == android.view.KeyEvent.KEYCODE_PLUS || touche == android.view.KeyEvent.KEYCODE_EQUALS || touche == android.view.KeyEvent.KEYCODE_NUMPAD_ADD) {
                    modifierZoomActif(1.15f);
                    return true;
                }
                if (touche == android.view.KeyEvent.KEYCODE_MINUS || touche == android.view.KeyEvent.KEYCODE_NUMPAD_SUBTRACT) {
                    modifierZoomActif(0.87f);
                    return true;
                }
            }
            // Déplacement avec les flèches
            boolean fleche = touche == android.view.KeyEvent.KEYCODE_DPAD_LEFT || touche == android.view.KeyEvent.KEYCODE_DPAD_RIGHT || touche == android.view.KeyEvent.KEYCODE_DPAD_UP || touche == android.view.KeyEvent.KEYCODE_DPAD_DOWN;
            if (fleche && zoneClavier != null && zoneClavier.hasFocus()) {
                if (modeAffichage == 1 && affichage360 != null && affichage360.getVisibility() == View.VISIBLE) {
                    float dx = 0;
                    float dy = 0;
                    switch (touche) {
                        case android.view.KeyEvent.KEYCODE_DPAD_LEFT:
                            dx = 30;
                            break;
                        case android.view.KeyEvent.KEYCODE_DPAD_RIGHT:
                            dx = -30;
                            break;
                        case android.view.KeyEvent.KEYCODE_DPAD_UP:
                            dy = 30;
                            break;
                        case android.view.KeyEvent.KEYCODE_DPAD_DOWN:
                            dy = -30;
                            break;
                    }
                    affichage360.deplacerVue(dx, dy);
                    return true;
                }
                if (imageView != null && imageView.getVisibility() == View.VISIBLE) {
                    imageView.deplacerImage(touche);
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }
    @Override
    public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
        if ((event.getSource() & android.view.InputDevice.SOURCE_CLASS_POINTER)
            == android.view.InputDevice.SOURCE_CLASS_POINTER && event.getAction() == android.view.MotionEvent.ACTION_SCROLL) {
            float mouvement = event.getAxisValue(android.view.MotionEvent.AXIS_VSCROLL);
            if (mouvement > 0) {
                modifierZoomActif(1.12f);
                return true;
            }
            if (mouvement < 0) {
                modifierZoomActif(0.89f);
                return true;
            }
        }
        return super.dispatchGenericMotionEvent(event);
    }
    private ActionsImage creerGestionnaireActions() {
        return new ActionsImage(this, new ActionsImage.ActionsListener() {
                @Override
                public void imageRenommee(Uri ancienneUri, Uri nouvelleUri) {
                    int position = images.indexOf(ancienneUri);
                    if (position >= 0) {
                        images.set(position, nouvelleUri);
                        imageActive = position;
                        if (barreVignettes != null) {barreVignettes.viderSelection();}
                        afficherImage(position);
                    }
                }
                @Override
                public void imageSupprimee(Uri uri) {
                    int position = images.indexOf(uri);
                    if (position < 0) {return;}
                    images.remove(position);
                    if (images.size() == 0) {
                        imageActive = -1;
                        imageView.setImageDrawable(null);
                        titreImage.setText("Aucune image");
                        if (barreVignettes != null) {barreVignettes.mettreAJour(images, -1);}
                        return;
                    }
                    if (position < imageActive) {imageActive--;}
                    else if (position == imageActive) {imageActive = Math.min(position, images.size() - 1);}
                    if (barreVignettes != null) {barreVignettes.viderSelection();}
                    afficherImage(imageActive);
                }
            });
    }
    // --- SYSTEME DE BULLE --- //
    private void enregistrerBubbleReceiver() {
        if (!(this instanceof BubbleActivity)) {return;}
        if (bubbleReceiver != null) {return;}
        bubbleReceiver = new BubbleReceiver();
        bubbleReceiver.enregistrer(this, new BubbleReceiver.FichierListener() {
                @Override
                public void ouvrirFichier(String uriString) {
                    try {
                        Uri uri = Uri.parse(uriString);
                        ajouterImage(uri);
                    } catch (Exception e) {Toast.makeText(MainActivity.this, "Erreur d'ouverture de l'image", Toast.LENGTH_SHORT).show();}
                }
            }
        );
    }
    @Override
    protected void onStart() {
        super.onStart();
        enregistrerBubbleReceiver();
    }
    @Override
    protected void onStop() {
        super.onStop();
        if (bubbleReceiver != null) {
            bubbleReceiver.desinscrire(this);
            bubbleReceiver = null;
        }
    }
    @Override
    protected void onPause() {
        super.onPause();
        if (videoView != null && videoView.getVisibility() == View.VISIBLE) {videoView.pause();}
        if (affichage360 != null) {affichage360.onPause();}
    }
    @Override
    protected void onResume() {
        super.onResume();
        if (affichage360 != null) {affichage360.onResume();}
    }
    // --- OUVERTURE DES IMAGES --- //
    private void demanderAccesTousFichiers() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception e) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    startActivity(intent);
                }
            }
        }
    }
    private void ouvrirExplorateur() {
        File dossierInitial = Environment.getExternalStorageDirectory();
        if (imageActive >= 0 && imageActive < images.size()) {
            Uri uriActive = images.get(imageActive);
            if ("file".equals(uriActive.getScheme())) {
                File fichierActuel = new File(uriActive.getPath());
                File parent = fichierActuel.getParentFile();
                if (parent != null && parent.exists()) {dossierInitial = parent;}
            }
        }
        ExplorateurFichiers explorateur = new ExplorateurFichiers(this, new ExplorateurFichiers.FichierListener() {
                @Override
                public void fichiersSelectionnes(ArrayList<File> fichiers) {
                    if (fichiers == null || fichiers.size() == 0) {return;}
                    File fichier = fichiers.get(0);
                    if (fichier != null && fichier.isFile()) {
                        Uri uri = Uri.fromFile(fichier);
                        if (!chargerImagesDuDossier(uri)) {
                            images.clear();
                            imageActive = -1;
                            ajouterImageSansAfficher(uri);
                            afficherImage(0);
                        }
                    }
                }
            },
            dossierInitial
        );
        explorateur.ouvrir();
    }
    private void choisirDossierSaf() {
        if (Build.VERSION.SDK_INT >= 21) {
            try {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION |
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION |
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                );
                startActivityForResult(intent, REQUEST_DOSSIER_SAF);
            } catch (Exception e) {
                Toast.makeText(this, "Impossible d'ouvrir le sélecteur de dossiers", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "La sélection SAF de dossiers nécessite Android 5.0 minimum", Toast.LENGTH_LONG).show();
        }
    }
    // --- AJOUT D'UNE IMAGE --- //
    private void ajouterImage(Uri uri) {
        if (uri == null) {return;}
        // Essayer de charger toutes les images du dossier.
        if (chargerImagesDuDossier(uri)) {return;}
        // Si le dossier n'est pas accessible, afficher au moins l'image reçue.
        images.clear();
        images.add(uri);
        afficherImage(0);
    }
    private void ajouterImageSansAfficher(Uri uri) {
        if (uri == null) {return;}
        if (!images.contains(uri)) {images.add(uri);}
    }
    // --- AFFICHAGE D'UNE IMAGE --- //
    private void afficherImage(final int position) {
        if (position < 0 || position >= images.size()) {return;}
        if (imageView == null || videoView == null) {return;}
        imageActive = position;
        final Uri uri = images.get(position);
        // Mise à jour du titre et des vignettes.
        if (titreImage != null) {titreImage.setText(obtenirNomFichier(uri) + " (" + (position + 1) + "/" + images.size() + ")");}
        if (barreVignettes != null) {barreVignettes.mettreAJour(images, position);}
        // PDF ou fichier texte
        if (gestionnaireFormats != null && gestionnaireFormats.estUnFichierPrisEnCharge(uri)) {
            imageView.setVisibility(View.GONE);
            videoView.setVisibility(View.GONE);
            videoView.stopPlayback();
            if (affichage360 != null) {affichage360.setVisibility(View.GONE);}
            gestionnaireFormats.afficher(uri);
            return;
        }
        if (gestionnaireFormats != null) {gestionnaireFormats.masquer();}
        // CAS D'UNE VIDEO OU D'UN AUDIO
        if (estUneVideo(uri) || estUnAudio(uri)) {
            imageView.setVisibility(View.GONE);
            videoView.setVisibility(View.VISIBLE);
            if (affichage360 != null) {affichage360.setVisibility(View.GONE);}
            imageView.setImageDrawable(null);
            try {
                videoView.stopPlayback();
                videoView.setVideoURI(uri);
                controleurVideo.setAnchorView(videoView);
            } catch (Exception e) {Toast.makeText(this, "Impossible de lire ce média", Toast.LENGTH_LONG).show();}
            return;
        }
        // MODE PANORAMA 360°
        if (modeAffichage == 1) {
            imageView.setVisibility(View.GONE);
            videoView.setVisibility(View.GONE);
            videoView.stopPlayback();
            AffichageImage360 vue360 = obtenirAffichage360();
            vue360.setVisibility(View.VISIBLE);
            vue360.charger(uri, maxLargeur360, maxHauteur360);
            return;
        }
        // CAS D'UNE IMAGE
        if (affichage360 != null) {affichage360.setVisibility(View.GONE);}
        videoView.stopPlayback();
        videoView.setVisibility(View.GONE);
        imageView.setVisibility(View.VISIBLE);
        try {
            imageView.chargerImage(uri);
        } catch (Exception e) {
            Toast.makeText(
                this,
                "Erreur d'ouverture : " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }
    // --- VIDEO --- //
    private boolean estUneVideo(Uri uri) {
        if (uri == null) {return false;}
        // Vérification du type MIME.
        try {
            String type = getContentResolver().getType(uri);
            if (type != null && type.startsWith("video/")) {return true;}
        } catch (Exception e) {}
        // Vérification de l'extension.
        String nom = uri.getLastPathSegment();
        if (nom == null) {return false;}
        nom = nom.toLowerCase(Locale.getDefault());
        return nom.endsWith(".mp4")
            || nom.endsWith(".3gp")
            || nom.endsWith(".mkv")
            || nom.endsWith(".webm")
            || nom.endsWith(".avi")
            || nom.endsWith(".mov")
            || nom.endsWith(".m4v")
            || nom.endsWith(".mpeg")
            || nom.endsWith(".mpg")
            || nom.endsWith(".ts");
    }
    // --- AUDIO --- //
    private boolean estUnAudio(Uri uri) {
        if (uri == null) return false;
        try {
            String type = getContentResolver().getType(uri);
            if (type != null && type.startsWith("audio/")) return true;
        } catch (Exception e) {}
        String nom = uri.getLastPathSegment();
        if (nom == null) return false;
        nom = nom.toLowerCase(Locale.getDefault());
        return nom.endsWith(".mp3")
            || nom.endsWith(".wav")
            || nom.endsWith(".ogg")
            || nom.endsWith(".oga")
            || nom.endsWith(".opus")
            || nom.endsWith(".m4a")
            || nom.endsWith(".aac")
            || nom.endsWith(".flac")
            || nom.endsWith(".wma")
            || nom.endsWith(".mid")
            || nom.endsWith(".midi");
    }
    // --- PHOTO 360 --- //
    private AffichageImage360 obtenirAffichage360() {
        if (affichage360 == null) {
            affichage360 = new AffichageImage360(this);
            affichage360.definirCouleurSelectionneeListener(
                new AffichageImage360.CouleurSelectionneeListener() {
                    @Override
                    public void couleurSelectionnee(int couleur) {
                        couleurActuelle = couleur;

                        String hex = String.format(
                            Locale.US,
                            "#%06x",
                            (0xFFFFFF & couleur));
                        apercuCouleur.setBackgroundColor(couleur);
                        texteCouleur.setText(hex);
                    }
                }
            );
            affichage360.definirPixelArt(casePixelArt.isChecked());
            FrameLayout conteneur = (FrameLayout) findViewById(R.id.conteneurImage);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
            // On le place derrière les autres éléments du conteneur.
            conteneur.addView(affichage360, 0, params);
        }
        return affichage360;
    }
    // --- IMAGE SUIVANTE ET PRECEDENTE --- //
    private void imageSuivante() {
        if (images.size() == 0) {return;}
        imageActive++;
        if (imageActive >= images.size()) {imageActive = 0;}
        afficherImage(imageActive);
    }
    private void imagePrecedente() {
        if (images.size() == 0) {return;}
        imageActive--;
        if (imageActive < 0) {imageActive = images.size() - 1;}
        afficherImage(imageActive);
    }
    // --- RESULTAT DU SELECTEUR D'IMAGES --- //
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_DOSSIER_SAF) {
            if (resultCode == RESULT_OK && data != null) {
                Uri treeUri = data.getData();
                if (treeUri != null) {
                    int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    try {
                        getContentResolver().takePersistableUriPermission(treeUri, flags);
                        SharedPreferences preferences = getSharedPreferences("SafPrefs", MODE_PRIVATE);
                        preferences.edit().putString("tree_sd_uri", treeUri.toString()).apply();
                        Toast.makeText(this, "Autorisation du dossier enregistrée", Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(this, "Erreur lors de l'enregistrement de l'autorisation", Toast.LENGTH_LONG).show();
                    }
                }
            }
            return;
        }
        if (requestCode != REQUEST_IMAGE || resultCode != RESULT_OK || data == null) {return;}
        images.clear();
        imageActive = -1;
        int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri uri = clip.getItemAt(i).getUri();
                ajouterImageSansAfficher(uri);
                conserverAutorisation(uri, flags);
            }
        } else {
            Uri uri = data.getData();
            if (uri != null) {
                ajouterImageSansAfficher(uri);
                conserverAutorisation(uri, flags);
            }
        }
        if (images.size() > 0) {
            trierImages(critereTri);
            afficherImage(0);
        }
    }
    private void conserverAutorisation(Uri uri, int flags) {
        if (uri == null) {return;}
        if (Build.VERSION.SDK_INT >= 19 &&
            (flags & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
            try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception e) {
                // L'autorisation persistante n'est pas disponible.
            }
        }
    }
    // --- RECEPTION DES IMAGES EXTERNES ET DE LA BULLE --- //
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
        if (Intent.ACTION_VIEW.equals(action) || Intent.ACTION_EDIT.equals(action)) {
            Uri uri = intent.getData();
            if (uri != null) {fichiers.add(uri);}
        } else if (Intent.ACTION_SEND.equals(action)) {
            Uri uri = (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) {fichiers.add(uri);}
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            ArrayList<Uri> liste = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (liste != null) {
                for (int i = 0; i < liste.size(); i++) {
                    Uri uri = liste.get(i);
                    if (uri != null && !fichiers.contains(uri)) {fichiers.add(uri);}
                }
            }
        } else if ("OPEN_BUBBLE".equals(action)) {
            String[] tableau = intent.getStringArrayExtra("FICHIERS_URI");
            if (tableau != null) {
                for (int i = 0; i < tableau.length; i++) {
                    if (tableau[i] != null) {
                        Uri uri = Uri.parse(tableau[i]);
                        if (!fichiers.contains(uri)) {fichiers.add(uri);}
                    }
                }
            }
            ArrayList<String> listeTexte = intent.getStringArrayListExtra("FICHIERS_URI");
            if (listeTexte != null) {
                for (int i = 0; i < listeTexte.size(); i++) {
                    if (listeTexte.get(i) != null) {
                        Uri uri = Uri.parse(listeTexte.get(i));
                        if (!fichiers.contains(uri)) {fichiers.add(uri);}
                    }
                }
            }
            String uriUnique = intent.getStringExtra("FICHIER_URI");
            if (uriUnique != null) {
                Uri uri = Uri.parse(uriUnique);
                if (!fichiers.contains(uri)) {fichiers.add(uri);}
            }
        }
        // Récupération complémentaire des URI de ClipData.
        ClipData clip = intent.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri uri = clip.getItemAt(i).getUri();
                if (uri != null && !fichiers.contains(uri)) {fichiers.add(uri);}
            }
        }
        // Affichage commun pour le mode normal et le mode bulle.
        if (fichiers.size() > 0) {
            // Une seule image : essayer de charger tout son dossier.
            if (fichiers.size() == 1) {
                if (chargerImagesDuDossier(fichiers.get(0))) {return;}
            }
            // Plusieurs images ou dossier inaccessible.
            images.clear();
            imageActive = -1;
            for (int i = 0; i < fichiers.size(); i++) {ajouterImageSansAfficher(fichiers.get(i));}
            trierImages(critereTri);
            afficherImage(0);
        }
    }
    // --- NAVIGATION DANS LE DOSSIER DE L'IMAGE --- //
    private boolean estUneImage(File fichier) {
        String nom = fichier.getName().toLowerCase(Locale.getDefault());
        return nom.endsWith(".jpg")
            || nom.endsWith(".jpeg")
            || nom.endsWith(".png")
            || nom.endsWith(".gif")
            || nom.endsWith(".svg")
            || nom.endsWith(".webp")
            || nom.endsWith(".bmp")
            || nom.endsWith(".heic")
            || nom.endsWith(".heif");
    }
    private boolean estUneVideo(File fichier) {
        String nom = fichier.getName().toLowerCase(Locale.getDefault());
        return nom.endsWith(".mp4")
            || nom.endsWith(".3gp")
            || nom.endsWith(".mkv")
            || nom.endsWith(".webm")
            || nom.endsWith(".avi")
            || nom.endsWith(".mov")
            || nom.endsWith(".m4v")
            || nom.endsWith(".mpeg")
            || nom.endsWith(".mpg")
            || nom.endsWith(".ts");
    }
    private boolean estUnAudio(File fichier) {
        String nom = fichier.getName().toLowerCase(Locale.getDefault());
        return nom.endsWith(".mp3")
            || nom.endsWith(".wav")
            || nom.endsWith(".ogg")
            || nom.endsWith(".oga")
            || nom.endsWith(".opus")
            || nom.endsWith(".m4a")
            || nom.endsWith(".aac")
            || nom.endsWith(".flac")
            || nom.endsWith(".wma")
            || nom.endsWith(".mid")
            || nom.endsWith(".midi");
    }
    private boolean estUnMedia(File fichier) {return estUneImage(fichier) || estUneVideo(fichier) || estUnAudio(fichier);}
    private File obtenirFichierDepuisUri(Uri uri) {
        if (uri == null) {return null;}
        // Cas d'une URI file://
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            String chemin = uri.getPath();
            if (chemin != null) {
                File fichier = new File(chemin);
                if (fichier.exists() && fichier.isFile()) {return fichier;}
            }
        }
        // Cas d'une URI content://
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            Cursor curseur = null;
            try {
                String[] colonnes = {MediaStore.MediaColumns.DATA};
                curseur = getContentResolver().query(uri, colonnes, null, null, null);
                if (curseur != null && curseur.moveToFirst()) {
                    int index = curseur.getColumnIndex(MediaStore.MediaColumns.DATA);
                    if (index >= 0) {
                        String chemin = curseur.getString(index);
                        if (chemin != null) {
                            File fichier = new File(chemin);
                            if (fichier.exists() && fichier.isFile()) {return fichier;}
                        }
                    }
                }
            } catch (Exception e) {
                // Le fournisseur ne communique pas le chemin réel.
            } finally {
                if (curseur != null) {curseur.close();}
            }
        }
        return null;
    }
    private boolean chargerImagesDuDossier(Uri uriOuverte) {
        File fichierActuel = obtenirFichierDepuisUri(uriOuverte);
        if (fichierActuel == null) {return false;}
        File dossier = fichierActuel.getParentFile();
        if (dossier == null || !dossier.isDirectory()) {return false;}
        File[] contenu = dossier.listFiles();
        if (contenu == null) {return false;}
        ArrayList<File> liste = new ArrayList<File>();
        for (int i = 0; i < contenu.length; i++) {
            File fichier = contenu[i];
            if (!fichier.isFile()) {continue;}
            boolean media = estUnMedia(fichier);
            boolean formats = gestionnaireFormats != null
                && gestionnaireFormats.estUnFichierPrisEnCharge(Uri.fromFile(fichier));
            if (media || formats) {liste.add(fichier);}
        }
        if (liste.size() == 0) {return false;}
        images.clear();
        imageActive = -1;
        String cheminActuel;
        try {cheminActuel = fichierActuel.getCanonicalPath();}
        catch (Exception e) {cheminActuel = fichierActuel.getAbsolutePath();}
        for (int i = 0; i < liste.size(); i++) {
            File fichier = liste.get(i);
            String chemin;
            try {chemin = fichier.getCanonicalPath();}
            catch (Exception e) {chemin = fichier.getAbsolutePath();}
            images.add(Uri.fromFile(fichier));
            if (chemin.equals(cheminActuel)) {imageActive = i;}
        }
        if (imageActive < 0) {return false;}
        trierImages(critereTri);
        // S'il n'y a qu'une seule image, le tri ne déclenche pas l'affichage.
        if (images.size() == 1) {afficherImage(imageActive);}
        return true;
    }
    private long obtenirDatePriseDeVue(Uri uri) {
        if (uri == null) {return 0;}
        // 1. Lire la date EXIF pour les fichiers accessibles directement.
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            try {
                ExifInterface exif = new ExifInterface(uri.getPath());
                String date = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL);
                if (date == null) {date = exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED);}
                if (date == null) {date = exif.getAttribute(ExifInterface.TAG_DATETIME);}
                if (date != null) {
                    SimpleDateFormat format = new SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US);
                    Date resultat = format.parse(date);
                    if (resultat != null) {return resultat.getTime();}
                }
            } catch (Exception e) {}
        }
        // 2. Pour les URI content://, chercher DATE_TAKEN.
        Cursor curseur = null;
        try {
            curseur = getContentResolver().query(uri, new String[] {MediaStore.Images.ImageColumns.DATE_TAKEN}, null, null, null);
            if (curseur != null && curseur.moveToFirst()) {
                int index = curseur.getColumnIndex(MediaStore.Images.ImageColumns.DATE_TAKEN);
                if (index >= 0 && !curseur.isNull(index)) {return curseur.getLong(index);}
            }
        } catch (Exception e) {
        } finally {
            if (curseur != null) {curseur.close();}
        }
        return 0;
    }
    private long obtenirDateTri(Uri uri) {
        long datePriseDeVue = obtenirDatePriseDeVue(uri);
        if (datePriseDeVue > 0) {return datePriseDeVue;}
        // Pas de date de prise de vue : utiliser la date de modification.
        return obtenirDateModification(uri);
    }
    private void trierImages(final int critere) {
        if (images == null || images.size() < 2) {return;}
        // Mémoriser l'image actuellement affichée.
        Uri uriActive = null;
        if (imageActive >= 0 && imageActive < images.size()) {uriActive = images.get(imageActive);}
        Collections.sort(images, new Comparator<Uri>() {
                @Override
                public int compare(Uri uri1, Uri uri2) {
                    // Nom A - Z
                    if (critere == 0) {return obtenirNomPourTri(uri1).compareToIgnoreCase(obtenirNomPourTri(uri2));}
                    // Nom Z - A
                    if (critere == 1) {return obtenirNomPourTri(uri2).compareToIgnoreCase(obtenirNomPourTri(uri1));}
                    // Choisir la date selon le critère demandé.
                    long date1;
                    long date2;
                    // Critères 2 et 3 : date de modification uniquement.
                    if (critere == 2 || critere == 3) {
                        date1 = obtenirDateModification(uri1);
                        date2 = obtenirDateModification(uri2);
                    }
                    // Critères 4 et 5 : date EXIF, puis date de modification si absente.
                    else {
                        date1 = obtenirDateTri(uri1);
                        date2 = obtenirDateTri(uri2);
                    }
                    // Plus ancien en premier.
                    if (critere == 2 || critere == 4) {return Long.compare(date1, date2);}
                    // Plus récent en premier.
                    if (critere == 3 || critere == 5) {return Long.compare(date2, date1);}
                    return 0;
                }
            });
        // Retrouver la position de l'image précédemment affichée.
        if (uriActive != null) {imageActive = images.indexOf(uriActive);}
        if (imageActive >= 0 && imageActive < images.size()) {afficherImage(imageActive);}
        else {
            if (barreVignettes != null) {barreVignettes.mettreAJour(images, -1);}
        }
    }
    private String obtenirNomPourTri(Uri uri) {
        if (uri == null) {return "";}
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            Cursor curseur = null;
            try {
                curseur = getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null);
                if (curseur != null && curseur.moveToFirst()) {
                    int index = curseur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) {
                        String nom = curseur.getString(index);
                        if (nom != null) {return nom;}
                    }
                }
            } catch (Exception e) {
            } finally {
                if (curseur != null) {curseur.close();}
            }
        }
        return obtenirNomFichier(uri);
    }
    private long obtenirDateModification(Uri uri) {
        if (uri == null) {return 0;}
        // Fichier classique
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            File fichier = new File(uri.getPath());
            return fichier.lastModified();
        }
        // URI content://
        Cursor curseur = null;
        try {
            curseur = getContentResolver().query(uri, new String[] {MediaStore.MediaColumns.DATE_MODIFIED}, null, null, null);
            if (curseur != null && curseur.moveToFirst()) {
                int index = curseur.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED);
                if (index >= 0 && !curseur.isNull(index)) {
                    // DATE_MODIFIED est généralement exprimée en secondes.
                    return curseur.getLong(index) * 1000L;
                }
            }
        } catch (Exception e) {
        } finally {
            if (curseur != null) {curseur.close();}
        }
        return 0;
    }
    // --- NOM DU FICHIER --- //
    private String obtenirNomFichier(Uri uri) {
        String nom = uri.getLastPathSegment();
        if (nom == null || nom.length() == 0) {nom = "Image";}
        if (nom.contains(":")) {nom = nom.substring(nom.lastIndexOf(":") + 1);}
        return nom;
    }
}

package com.gabriel.visionneuseimages;
import android.app.Activity;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.io.InputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.caverock.androidsvg.SVG;
import android.graphics.Canvas;
public class BarreVignettes {
    public static final int MODE_AUCUN = 0;
    public static final int MODE_HORIZONTAL = 1;
    public static final int MODE_VERTICAL = 2;
    public static final int MODE_AUTO = 3;
    public interface ImageListener {void imageSelectionnee(int position);}
    public interface SelectionListener {void selectionModifiee(ArrayList<Uri> selection);}
    private Activity activity;
    private FrameLayout conteneurHorizontal;
    private FrameLayout conteneurVertical;
    private ImageListener listener;
    private SelectionListener selectionListener;
    private int mode = MODE_AUCUN;
    private int positionActive = -1;
    private ArrayList<Uri> images = new ArrayList<Uri>();
    private ArrayList<Uri> imagesSelectionnees = new ArrayList<Uri>();
    private ArrayList<ImageView> vignettes = new ArrayList<ImageView>();
    private boolean modeSelection = false;
    private HorizontalScrollView defilementHorizontal;
    private ScrollView defilementVertical;
    private LinearLayout listeVignettes;
    private int tailleVignette;
    private int couleurSelection = Color.YELLOW;
    private static final String PREFS_NOM = "preferences_vignettes";
    private static final String PREF_MODE = "mode_vignettes";
    private SharedPreferences preferences;
    // Chargement des miniatures en arrière-plan.
    private ExecutorService executant;
    private Handler gestionnairePrincipal;
    // Cache des miniatures déjà chargées.
    private LruCache<String, Bitmap> cacheMiniatures;
    // Évite de lancer plusieurs chargements pour la même vignette.
    private Set<String> chargementsEnCours = new HashSet<String>();
    // Identifie la reconstruction actuelle de la barre.
    private int generation = 0;
    public BarreVignettes(Activity activity, FrameLayout conteneurHorizontal, FrameLayout conteneurVertical, ImageListener listener) {
        this.activity = activity;
        this.conteneurHorizontal = conteneurHorizontal;
        this.conteneurVertical = conteneurVertical;
        this.listener = listener;
        tailleVignette = (int) (64 * activity.getResources().getDisplayMetrics().density);
        preferences = activity.getSharedPreferences(PREFS_NOM, Activity.MODE_PRIVATE);
        mode = preferences.getInt(PREF_MODE, MODE_AUCUN);
        executant = Executors.newSingleThreadExecutor();
        gestionnairePrincipal = new Handler(Looper.getMainLooper());
        int tailleCache = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
        cacheMiniatures = new LruCache<String, Bitmap>(tailleCache) {
            @Override
            protected int sizeOf(String cle, Bitmap bitmap) {return bitmap.getByteCount() / 1024;}
        };
    }
    public void definirSelectionListener(SelectionListener listener) {
        this.selectionListener = listener;
        notifierSelection();
    }
    public boolean estEnModeSelection() {return modeSelection;}
    public ArrayList<Uri> obtenirSelection() {return new ArrayList<Uri>(imagesSelectionnees);}
    public void viderSelection() {
        imagesSelectionnees.clear();
        modeSelection = false;
        actualiserSelection();
        notifierSelection();
    }
    private void notifierSelection() {
        if (selectionListener != null) {selectionListener.selectionModifiee(obtenirSelection());}
    }
    private void basculerSelection(Uri uri) {
        if (uri == null) {return;}
        if (imagesSelectionnees.contains(uri)) {imagesSelectionnees.remove(uri);}
        else {imagesSelectionnees.add(uri);}
        modeSelection = imagesSelectionnees.size() > 0;
        actualiserSelection();
        notifierSelection();
    }
    private void actualiserSelection() {
        for (int i = 0; i < vignettes.size(); i++) {
            Uri uri = images.get(i);
            boolean active = (i == positionActive);
            boolean selectionnee = imagesSelectionnees.contains(uri);
            vignettes.get(i).setBackground(creerFond(active, selectionnee));
            if (selectionnee) {vignettes.get(i).setColorFilter(0x66FFFF00, android.graphics.PorterDuff.Mode.SRC_ATOP);}
            else {vignettes.get(i).clearColorFilter();}
        }
    }
    // --- DETECTION DES PDF ET FICHIERS TEXTE --- //
    private boolean estUnPdf(Uri uri) {
        if (uri == null) {return false;}
        String nom = uri.getLastPathSegment();
        if (nom == null) {return false;}
        return nom.toLowerCase(java.util.Locale.getDefault()).endsWith(".pdf");
    }
    private boolean estUnFichierTexte(Uri uri) {
        if (uri == null) {return false;}
        String nom = uri.getLastPathSegment();
        if (nom == null) {return false;}
        nom = nom.toLowerCase(java.util.Locale.getDefault());
        // Extensions enregistrées dans les préférences du gestionnaire de formats.
        String extensions = activity.getSharedPreferences(GestionnaireFormats.PREFS_NOM, Activity.MODE_PRIVATE).getString(GestionnaireFormats.PREF_EXTENSIONS_TEXTE, GestionnaireFormats.EXTENSIONS_PAR_DEFAUT);
        String[] liste = extensions.split(",");
        for (int i = 0; i < liste.length; i++) {
            String ext = liste[i].trim();
            if (ext.length() > 0 && nom.endsWith("." + ext)) {return true;}
        }
        try {
            String type = activity.getContentResolver().getType(uri);
            if (type != null && type.startsWith("text/")) {return true;}
        } catch (Exception e) {}
        return false;
    }
    // Un PDF ou un fichier texte n'a pas de miniature décodable : on affiche une icône.
    private boolean estUnDocument(Uri uri) {return estUnPdf(uri) || estUnFichierTexte(uri);}
    // --- CHANGEMENT DU MODE --- //
    public void definirMode(int nouveauMode) {
        if (nouveauMode < MODE_AUCUN || nouveauMode > MODE_AUTO) {return;}
        if (mode == nouveauMode) {return;}
        mode = nouveauMode;
        preferences.edit().putInt(PREF_MODE, mode).apply();
        reconstruire();
    }
    public int obtenirMode() {return mode;}
    // --- MISE A JOUR DES IMAGES --- //
    public void mettreAJour(ArrayList<Uri> nouvelleListe, int position) {
        if (nouvelleListe == null) {nouvelleListe = new ArrayList<Uri>();}
        if (!images.equals(nouvelleListe)) {
            images = new ArrayList<Uri>(nouvelleListe);
            imagesSelectionnees.retainAll(images);
            if (imagesSelectionnees.size() == 0) {modeSelection = false;}
            reconstruire();
            notifierSelection();
        }
        selectionner(position);
    }
    public int obtenirModeEffectif() {
        if (mode != MODE_AUTO) {return mode;}
        android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        if (metrics.widthPixels > metrics.heightPixels) {return MODE_VERTICAL;}
        else {return MODE_HORIZONTAL;}
    }
    // --- CONSTRUCTION DE LA BARRE --- //
    public void reconstruire() {
        generation++;
        // Supprime les anciennes barres.
        if (defilementHorizontal != null) {
            if (conteneurHorizontal != null) {conteneurHorizontal.removeView(defilementHorizontal);}
            defilementHorizontal = null;
        }
        if (defilementVertical != null) {
            if (conteneurVertical != null) {conteneurVertical.removeView(defilementVertical);}
            defilementVertical = null;
        }
        // Masque les deux emplacements.
        if (conteneurHorizontal != null) {conteneurHorizontal.setVisibility(View.GONE);}
        if (conteneurVertical != null) {conteneurVertical.setVisibility(View.GONE);}
        vignettes.clear();
        listeVignettes = null;
        // Aucun emplacement réservé si la barre est désactivée.
        if (mode == MODE_AUCUN || images.size() == 0) {return;}
        listeVignettes = new LinearLayout(activity);
        int modeEffectif = obtenirModeEffectif();
        if (modeEffectif == MODE_HORIZONTAL) {
            conteneurHorizontal.setVisibility(View.VISIBLE);
            construireHorizontal();
        } else if (modeEffectif == MODE_VERTICAL) {
            conteneurVertical.setVisibility(View.VISIBLE);
            construireVertical();
        }
        ajouterVignettes();
        actualiserSelection();
        listeVignettes.post(new Runnable() {
                @Override
                public void run() {
                    chargerVignettesVisibles();
                }
            });
    }
    private void construireHorizontal() {
        listeVignettes.setOrientation(LinearLayout.HORIZONTAL);
        listeVignettes.setGravity(Gravity.CENTER_VERTICAL);
        listeVignettes.setPadding(4, 3, 4, 3);
        listeVignettes.setClipToPadding(false);
        defilementHorizontal = new HorizontalScrollView(activity);
        defilementHorizontal.setHorizontalScrollBarEnabled(true);
        defilementHorizontal.setVerticalScrollBarEnabled(false);
        defilementHorizontal.setScrollbarFadingEnabled(false);
        defilementHorizontal.setScrollBarStyle(View.SCROLLBARS_INSIDE_INSET);
        defilementHorizontal.setFillViewport(false);
        defilementHorizontal.setBackgroundColor(0xCC202020);
        defilementHorizontal.addView(listeVignettes, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        conteneurHorizontal.addView(defilementHorizontal, params);
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            defilementHorizontal.setOnScrollChangeListener(
                new View.OnScrollChangeListener() {
                    @Override
                    public void onScrollChange(View v, int scrollX, int scrollY, int oldScrollX, int oldScrollY) {chargerVignettesVisibles();}
                }
           );
        }
    }
    private void construireVertical() {
        listeVignettes.setOrientation(LinearLayout.VERTICAL);
        listeVignettes.setGravity(Gravity.CENTER_HORIZONTAL);
        listeVignettes.setPadding(3, 4, 3, 4);
        listeVignettes.setClipToPadding(false);
        defilementVertical = new ScrollView(activity);
        defilementVertical.setVerticalScrollBarEnabled(true);
        defilementVertical.setHorizontalScrollBarEnabled(false);
        defilementVertical.setScrollbarFadingEnabled(false);
        defilementVertical.setScrollBarStyle(View.SCROLLBARS_INSIDE_INSET);
        defilementVertical.setFillViewport(false);
        defilementVertical.setBackgroundColor(0xCC202020);
        defilementVertical.addView(listeVignettes, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        conteneurVertical.addView(defilementVertical, params);
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            defilementVertical.setOnScrollChangeListener(new View.OnScrollChangeListener() {
                    @Override
                    public void onScrollChange(View v, int scrollX, int scrollY, int oldScrollX, int oldScrollY) {chargerVignettesVisibles();}
                }
            );
        }
    }
    // --- AJOUT DES VUES DES MINIATURES --- //
    private boolean estUneVideo(Uri uri) {
        if (uri == null) {return false;}
        try {
            String type = activity.getContentResolver().getType(uri);
            if (type != null && type.startsWith("video/")) {return true;}
        } catch (Exception e) {}
        String nom = uri.getLastPathSegment();
        if (nom == null) {return false;}
        nom = nom.toLowerCase(java.util.Locale.getDefault());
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
    private boolean estUnAudio(Uri uri) {
        if (uri == null) return false;
        try {
            String type = activity.getContentResolver().getType(uri);
            if (type != null && type.startsWith("audio/")) return true;
        } catch (Exception e) {}
        String nom = uri.getLastPathSegment();
        if (nom == null) return false;
        nom = nom.toLowerCase(java.util.Locale.getDefault());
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
    private void ajouterVignettes() {
        for (int i = 0; i < images.size(); i++) {
            final int position = i;
            final Uri uri = images.get(i);
            ImageView vignette = new ImageView(activity);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(tailleVignette, tailleVignette);
            params.setMargins(3, 3, 3, 3);
            vignette.setLayoutParams(params);
            vignette.setScaleType(ImageView.ScaleType.FIT_CENTER);
            vignette.setPadding(4, 4, 4, 4);
            if (estUneVideo(uri)) {
                vignette.setImageResource(android.R.drawable.ic_media_play);
                vignette.setBackgroundColor(0xFF303030);
                vignette.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            } else if (estUnAudio(uri)) {
                vignette.setImageResource(R.drawable.ic_audio);
                vignette.setBackgroundColor(0xFF303030);
                vignette.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            } else if (estUnPdf(uri)) {
                vignette.setImageResource(android.R.drawable.ic_menu_report_image);
                vignette.setBackgroundColor(0xFF8B0000);
                vignette.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            } else if (estUnFichierTexte(uri)) {
                vignette.setImageResource(android.R.drawable.ic_menu_edit);
                vignette.setBackgroundColor(0xFF1F4E79);
                vignette.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            } else {
                // Les images chargent leur miniature.
                vignette.setTag(uri.toString());
            }
            vignette.setBackground(creerFond(position == positionActive, imagesSelectionnees.contains(uri)));
            if (imagesSelectionnees.contains(uri) && position != positionActive) {vignette.setColorFilter(0x66FFFF00, android.graphics.PorterDuff.Mode.SRC_ATOP);}
            vignette.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        modeSelection = true;
                        basculerSelection(uri);
                        return true;
                    }
                });
            vignette.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (modeSelection) {basculerSelection(uri);}
                        else if (listener != null) {listener.imageSelectionnee(position);}
                    }
                });
            listeVignettes.addView(vignette);
            vignettes.add(vignette);
        }
    }
    // --- CHARGEMENT DES VIGNETTES VISIBLES --- //
    // Relance le chargement des miniatures lorsque la barre redevient visible.
    public void actualiserVignettesVisibles() {
        if (listeVignettes == null) {return;}
        listeVignettes.post(new Runnable() {
                @Override
                public void run() {
                    chargerVignettesVisibles();
                }
            });
    }
    private void chargerVignettesVisibles() {
        if (listeVignettes == null || vignettes.size() == 0) {return;}
        int premiereVisible = -1;
        int derniereVisible = -1;
        for (int i = 0; i < vignettes.size(); i++) {
            View vignette = vignettes.get(i);
            android.graphics.Rect rectangle = new android.graphics.Rect();
            if (vignette.getLocalVisibleRect(rectangle)) {
                if (premiereVisible == -1) {premiereVisible = i;}
                derniereVisible = i;
            }
        }
        if (premiereVisible == -1) {return;}
        // Quelques miniatures supplémentaires sont préparées à l'avance.
        int debut = Math.max(0, premiereVisible - 4);
        int fin = Math.min(vignettes.size() - 1, derniereVisible + 4);
        for (int i = debut; i <= fin; i++) {
            if (!estUneVideo(images.get(i)) && !estUnDocument(images.get(i))) {chargerVignette(i);}
        }
    }
    // Retourne un nom de fichier unique pour chaque URI.
    private String obtenirCleCache(Uri uri) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] resultat = digest.digest(uri.toString().getBytes("UTF-8"));
            StringBuilder texte = new StringBuilder();
            for (int i = 0; i < resultat.length; i++) {texte.append(String.format("%02x", resultat[i] & 0xff));}
            return texte.toString();
        } catch (Exception e) {return String.valueOf(uri.toString().hashCode());}
    }
    // Recherche une miniature dans le cache disque.
    private Bitmap lireCacheDisque(Uri uri) {File fichier = new File(activity.getCacheDir(), obtenirCleCache(uri) + ".jpg");
        if (!fichier.exists()) {return null;}
        try {
            return BitmapFactory.decodeFile(fichier.getAbsolutePath());
        } catch (Exception e) {return null;}
    }
    // Enregistre une miniature dans le cache disque.
    private void enregistrerCacheDisque(Uri uri, Bitmap bitmap) {
        if (bitmap == null) {return;}
        File fichier = new File(activity.getCacheDir(), obtenirCleCache(uri) + ".jpg");
        try {
            FileOutputStream sortie = new FileOutputStream(fichier);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, sortie);
            sortie.flush();
            sortie.close();
        } catch (Exception e) {
            // Le cache disque reste facultatif.
        }
    }
    private void chargerVignette(final int position) {
        if (position < 0 || position >= images.size()) {return;}
        final Uri uri = images.get(position);
        final String cle = uri.toString();
        final ImageView vignette = vignettes.get(position);
        Bitmap bitmapEnCache;
        synchronized (cacheMiniatures) {bitmapEnCache = cacheMiniatures.get(cle);}
        // Si absent du cache mémoire, recherche sur le disque.
        if (bitmapEnCache == null) {
            bitmapEnCache = lireCacheDisque(uri);
            if (bitmapEnCache != null) {
                synchronized (cacheMiniatures) {cacheMiniatures.put(cle, bitmapEnCache);}
            }
        }
        if (bitmapEnCache != null) {
            vignette.setImageBitmap(bitmapEnCache);
            return;
        }
        final int generationActuelle = generation;
        final String cleChargement = generationActuelle + "|" + cle;
        synchronized (chargementsEnCours) {
            if (chargementsEnCours.contains(cleChargement)) {return;}
            chargementsEnCours.add(cleChargement);
        }
        executant.execute(new Runnable() {
                @Override
                public void run() {
                    final Bitmap bitmap = chargerMiniature(uri);
                    if (bitmap != null) {
                        synchronized (cacheMiniatures) {cacheMiniatures.put(cle, bitmap);}
                        enregistrerCacheDisque(uri, bitmap);
                    }
                    synchronized (chargementsEnCours) {chargementsEnCours.remove(cleChargement);}
                    if (bitmap != null) {
                        gestionnairePrincipal.post(new Runnable() {
                                @Override
                                public void run() {
                                    // Vérifie que la barre n'a pas été reconstruite et que la vignette correspond toujours à cette URI.
                                    if (generationActuelle != generation) {return;}
                                    if (position >= vignettes.size()) {return;}
                                    ImageView vue = vignettes.get(position);
                                    if (cle.equals(vue.getTag())) {vue.setImageBitmap(bitmap);}
                                }
                            });
                    }
                }
            });
    }
    // --- DECODE D'UNE MINIATURE --- //
    private Bitmap chargerMiniature(Uri uri) {
        if (uri == null) {return null;}
        if (estUnSvg(uri)) {return chargerMiniatureSvg(uri);}
        InputStream input = null;
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            input = activity.getContentResolver().openInputStream(uri);
            if (input == null) {return null;}
            BitmapFactory.decodeStream(input, null, options);
            input.close();
            input = null;
            options.inSampleSize = 1;
            while (options.outWidth / options.inSampleSize > 128 || options.outHeight / options.inSampleSize > 128) {options.inSampleSize *= 2;}
            options.inJustDecodeBounds = false;
            input = activity.getContentResolver().openInputStream(uri);
            if (input == null) {return null;}
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
            input.close();
            input = null;
            return bitmap;
        } catch (Exception e) {
            return null;
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (Exception e) {}
            }
        }
    }
    private boolean estUnSvg(Uri uri) {
        if (uri == null) {return false;}
        String nom = uri.getLastPathSegment();
        if (nom == null) {return false;}
        return nom.toLowerCase(java.util.Locale.getDefault()).endsWith(".svg");
    }
    private Bitmap chargerMiniatureSvg(Uri uri) {
        InputStream input = null;
        try {
            input = activity.getContentResolver().openInputStream(uri);
            if (input == null) {return null;}
            SVG svg = SVG.getFromInputStream(input);
            input.close();
            input = null;
            if (svg == null) {return null;}
            if (svg.getDocumentWidth() <= 0 || svg.getDocumentHeight() <= 0) {
                svg.setDocumentWidth(512f);
                svg.setDocumentHeight(512f);
            }
            float largeur = svg.getDocumentWidth();
            float hauteur = svg.getDocumentHeight();
            // Mise à l'échelle vers une vignette carrée de 128 px maximum
            float echelle = Math.min(128f / largeur, 128f / hauteur);
            int largeurPx = Math.max(1, Math.round(largeur * echelle));
            int hauteurPx = Math.max(1, Math.round(hauteur * echelle));
            Bitmap bitmap = Bitmap.createBitmap(largeurPx, hauteurPx, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.scale(echelle, echelle);
            svg.renderToCanvas(canvas);
            return bitmap;
        } catch (Exception e) {
            return null;
        } finally {
            if (input != null) {
                try { input.close(); } catch (Exception e) {}
            }
        }
    }
    // --- SELECTION DE LA VIGNETTE ACTIVE --- //
    public void selectionner(int position) {
        positionActive = position;
        actualiserSelection();
        if (position < 0 || position >= vignettes.size()) {return;}
        final View vignette = vignettes.get(position);
        if (obtenirModeEffectif() == MODE_HORIZONTAL && defilementHorizontal != null) {
            defilementHorizontal.post(new Runnable() {
                    @Override
                    public void run() {
                        int gauche = vignette.getLeft();
                        int droite = vignette.getRight();
                        int visibleGauche = defilementHorizontal.getScrollX();
                        int visibleDroite = visibleGauche + defilementHorizontal.getWidth();
                        if (gauche < visibleGauche) {defilementHorizontal.smoothScrollTo(gauche, 0);}
                        else if (droite > visibleDroite) {defilementHorizontal.smoothScrollTo(droite - defilementHorizontal.getWidth(), 0);}
                        chargerVignettesVisibles();
                    }
                });
        }
        if (obtenirModeEffectif() == MODE_VERTICAL && defilementVertical != null) {
            defilementVertical.post(new Runnable() {
                    @Override
                    public void run() {
                        int haut = vignette.getTop();
                        int bas = vignette.getBottom();
                        int visibleHaut = defilementVertical.getScrollY();
                        int visibleBas = visibleHaut + defilementVertical.getHeight();
                        if (haut < visibleHaut) {defilementVertical.smoothScrollTo(0, haut);}
                        else if (bas > visibleBas) {defilementVertical.smoothScrollTo(0, bas - defilementVertical.getHeight());}
                        chargerVignettesVisibles();
                    }
                });
        }
    }
    private GradientDrawable creerFond(boolean active, boolean selectionnee) {
        GradientDrawable fond = new GradientDrawable();
        fond.setColor(Color.TRANSPARENT);
        if (active) {fond.setStroke(4, Color.parseColor("#33B5E5"));}
        else {fond.setStroke(3, Color.parseColor("#CCCCCC"));}
        fond.setCornerRadius(4);
        return fond;
    }
}

package com.gabriel.visionneuseimages;
import android.content.Context;
import android.net.Uri;
import android.opengl.GLSurfaceView;
import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.GLUtils;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapRegionDecoder;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.util.Log;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.Toast;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
public class AffichageImage360 extends GLSurfaceView {
    public static final int TAILLE_TUILE = 512;
    private static final int MAX_EMPLACEMENTS = 12;
    private static final String ETIQUETTE = "AffichageImage360";
    private Moteur360 moteur;
    private ChargeurTuiles chargeurTuiles;
    public interface CouleurSelectionneeListener {void couleurSelectionnee(int couleur);}
    private CouleurSelectionneeListener couleurListener;
    public void definirCouleurSelectionneeListener(CouleurSelectionneeListener listener) {couleurListener = listener;}
    private ScaleGestureDetector detecteurZoom;
    private float ancienX;
    private float ancienY;
    private boolean zoomEnCours = false;
    private boolean pincementTermine = false;
    private float debutX;
    private float debutY;
    // Détection du support d'OpenGL ES 3.0.
    private static boolean es3Disponible(Context context) {
        try {
            android.app.ActivityManager gestionnaire = (android.app.ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (gestionnaire == null) {return false;}
            android.content.pm.ConfigurationInfo infos = gestionnaire.getDeviceConfigurationInfo();
            if (infos == null) {return false;}
            // getGlEsVersion() renvoie par exemple "3.2" ou "2.0".
            String version = infos.getGlEsVersion();
            if (version == null) {return false;}
            try {
                int point = version.indexOf('.');
                int majeure = Integer.parseInt(point < 0 ? version : version.substring(0, point));
                return majeure >= 3;
            } catch (Exception e) {return false;}
        } catch (Exception e) {return false;}
    }
    public AffichageImage360(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        if (android.os.Build.VERSION.SDK_INT >= 26) {setDefaultFocusHighlightEnabled(false);}
        final boolean es3 = es3Disponible(context);
        if (!es3) {Log.w(ETIQUETTE, "OpenGL ES 3.0 indisponible : mode tuiles désactivé, repli ES 2.0");}
        // OpenGL ES 3.0 : nécessaire pour les tableaux de textures (sampler2DArray).
        setEGLContextClientVersion(es3 ? 3 : 2);
        moteur = new Moteur360(new Moteur360.DemandeTuiles() {
                @Override
                public void demander(ArrayList<Integer> indices) {chargeurTuiles.demander(indices);}
            }, es3);
        moteur.definirDemandeRendu(new Moteur360.DemandeRendu() {
                @Override
                public void demander() {
                    AffichageImage360.this.requestRender();
                }
            });
        setRenderer(moteur);
        setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        chargeurTuiles = new ChargeurTuiles(new ChargeurTuiles.EcouteurTuile() {
                @Override
                public void tuilePrete(final ByteBuffer pixelsRGBA, final int index) {
                    queueEvent(new Runnable() {
                            @Override
                            public void run() {
                                moteur.mettreEnAttente(pixelsRGBA, index);
                                requestRender();
                            }
                        });
                }
            });
        detecteurZoom = new ScaleGestureDetector(context,
            new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScale(ScaleGestureDetector detector) {
                    moteur.modifierZoom(detector.getScaleFactor());
                    requestRender();
                    return true;
                }
                @Override
                public boolean onScaleBegin(ScaleGestureDetector detector) {
                    zoomEnCours = true;
                    return true;
                }
                @Override
                public void onScaleEnd(ScaleGestureDetector detector) {zoomEnCours = false;}
            });
    }
    public void charger(Uri uri) {
        final Uri uriF = uri;
        new Thread(new Runnable() {
                @Override
                public void run() {chargerEnArrierePlan(uriF);}
            }).start();
    }
    private void chargerEnArrierePlan(Uri uri) {
        InputStream input = null;
        BitmapRegionDecoder decodeur = null;
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            input = getContext().getContentResolver().openInputStream(uri);
            if (input == null) {throw new Exception("Image inaccessible");}
            BitmapFactory.decodeStream(input, null, options);
            input.close();
            input = null;
            final int largeurTotale = options.outWidth;
            final int hauteurTotale = options.outHeight;
            if (largeurTotale <= 0 || hauteurTotale <= 0) {throw new Exception("Format d'image non reconnu");}
            // Décodeur par région pour charger les tuiles une par une.
            try {
                input = getContext().getContentResolver().openInputStream(uri);
                decodeur = BitmapRegionDecoder.newInstance(input, false);
                input.close();
                input = null;
            } catch (Exception e) {decodeur = null;}
            // Le système de tuiles n'est utile que pour les très grandes images
            // et nécessite OpenGL ES 3.0.
            final boolean utiliserTuiles = moteur.es3() && decodeur != null && (largeurTotale > 2 * TAILLE_TUILE || hauteurTotale > 2 * TAILLE_TUILE);
            if (!utiliserTuiles && decodeur != null) {
                decodeur.recycle();
                decodeur = null;
            }
            // Texture de base sous-échantillonnée : affichée immédiatement, avec mipmaps.
            options.inJustDecodeBounds = false;
            options.inSampleSize = 1;
            while (largeurTotale / options.inSampleSize > 2048 || hauteurTotale / options.inSampleSize > 1024) {options.inSampleSize *= 2;}
            input = getContext().getContentResolver().openInputStream(uri);
            if (input == null) {throw new Exception("Impossible de lire l'image");}
            final Bitmap base = BitmapFactory.decodeStream(input, null, options);
            input.close();
            input = null;
            if (base == null) {throw new Exception("Format d'image non reconnu");}
            final int nbTuilesX = utiliserTuiles ? (largeurTotale + TAILLE_TUILE - 1) / TAILLE_TUILE : 0;
            final int nbTuilesY = utiliserTuiles ? (hauteurTotale + TAILLE_TUILE - 1) / TAILLE_TUILE : 0;
            final BitmapRegionDecoder decodeurFinal = decodeur;
            final Bitmap baseF = base;
            queueEvent(new Runnable() {
                    @Override
                    public void run() {
                        moteur.definirSource(baseF, nbTuilesX, nbTuilesY, largeurTotale, hauteurTotale);
                        requestRender();
                    }
                });
            chargeurTuiles.definirSource(decodeurFinal, nbTuilesX, nbTuilesY);
        } catch (Exception e) {
            final String message = e.getMessage();
            Log.e(ETIQUETTE, "Chargement du panorama impossible", e);
            post(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(getContext(), "Erreur panorama 360° : " + message, Toast.LENGTH_LONG).show();
                    }
                });
            if (decodeur != null) {decodeur.recycle();}
        } finally {
            if (input != null) {
                try {input.close();}
                catch (Exception e) {}
            }
        }
    }
    public void reinitialiserVue() {
        moteur.reinitialiser();
        requestRender();
    }
    public void modifierZoom(float facteur) {
        moteur.modifierZoom(facteur);
        requestRender();
    }
    public void deplacerVue(final float dx, final float dy) {
        queueEvent(new Runnable() {
                @Override
                public void run() {
                    moteur.deplacer(dx, dy, getWidth(), getHeight());
                    requestRender();
                }
            });
    }
    private void selectionnerCouleur(float x, float y) {
        if (couleurListener == null) return;
        int couleur = moteur.obtenirCouleur(x, y, getWidth(), getHeight());
        if (couleur != -1) {couleurListener.couleurSelectionnee(couleur);}
    }
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        detecteurZoom.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                ancienX = event.getX();
                ancienY = event.getY();
                debutX = event.getX();
                debutY = event.getY();
                pincementTermine = false;
                zoomEnCours = false;
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                zoomEnCours = true;
                pincementTermine = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() == 1
                    && !zoomEnCours
                    && !pincementTermine) {
                    float dx = event.getX() - ancienX;
                    float dy = event.getY() - ancienY;
                    moteur.deplacer(dx, dy, getWidth(), getHeight());
                    requestRender();
                }
                ancienX = event.getX();
                ancienY = event.getY();
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                // Ne pas déplacer la vue après le relâchement d'un doigt.
                pincementTermine = true;
                zoomEnCours = true;
                return true;
            case MotionEvent.ACTION_UP:
                if (!zoomEnCours && !pincementTermine) {
                    float distanceX = event.getX() - debutX;
                    float distanceY = event.getY() - debutY;
                    if (Math.abs(distanceX) < 10f && Math.abs(distanceY) < 10f) {selectionnerCouleur(event.getX(), event.getY());}
                }
                zoomEnCours = false;
                pincementTermine = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                zoomEnCours = false;
                pincementTermine = false;
                return true;
        }
        return true;
    }
    public void definirPixelArt(final boolean actif) {
        queueEvent(new Runnable() {
                @Override
                public void run() {
                    moteur.definirPixelArt(actif);
                    requestRender();
                }
            });
    }
    @Override
    protected void onDetachedFromWindow() {
        chargeurTuiles.arreter();
        super.onDetachedFromWindow();
    }
    // --- THREAD DE CHARGEMENT DES TUILES --- //
    private static class ChargeurTuiles extends Thread {
        public interface EcouteurTuile {void tuilePrete(ByteBuffer pixelsRGBA, int index);}
        private final EcouteurTuile ecouteur;
        private final Object verrou = new Object();
        private BitmapRegionDecoder decodeur;
        private int nbTuilesX = 0;
        private int nbTuilesY = 0;
        private final ArrayList<Integer> file = new ArrayList<Integer>();
        private boolean actif = true;
        ChargeurTuiles(EcouteurTuile ecouteur) {
            this.ecouteur = ecouteur;
            setDaemon(true);
            setPriority(Thread.NORM_PRIORITY - 1);
            start();
        }
        public void definirSource(BitmapRegionDecoder nouveauDecodeur, int nbX, int nbY) {
            BitmapRegionDecoder ancien = null;
            synchronized (verrou) {
                ancien = decodeur;
                decodeur = nouveauDecodeur;
                nbTuilesX = nbX;
                nbTuilesY = nbY;
                file.clear();
                verrou.notifyAll();
            }
            if (ancien != null) {ancien.recycle();}
        }
        public void arreter() {
            synchronized (verrou) {
                actif = false;
                file.clear();
                verrou.notifyAll();
            }
        }
        // Demande des tuiles triées de la plus prioritaire à la moins prioritaire.
        public void demander(ArrayList<Integer> indices) {
            synchronized (verrou) {
                file.clear();
                file.addAll(indices);
                verrou.notifyAll();
            }
        }
        @Override
        public void run() {
            while (true) {
                BitmapRegionDecoder decodeurLocal;
                int nbX;
                int index;
                synchronized (verrou) {
                    while (actif && (decodeur == null || nbTuilesX == 0 || file.isEmpty())) {
                        try {verrou.wait();}
                        catch (InterruptedException e) {}
                    }
                    if (!actif || decodeur == null || file.isEmpty()) {return;}
                    decodeurLocal = decodeur;
                    nbX = nbTuilesX;
                    index = file.remove(0);
                }
                try {
                    int tx = index % nbX;
                    int ty = index / nbX;
                    int gauche = tx * TAILLE_TUILE;
                    int haut = ty * TAILLE_TUILE;
                    Rect region = new Rect(gauche, haut, Math.min(gauche + TAILLE_TUILE, decodeurLocal.getWidth()), Math.min(haut + TAILLE_TUILE, decodeurLocal.getHeight()));
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inPreferredConfig = Bitmap.Config.ARGB_8888;
                    Bitmap morceau = decodeurLocal.decodeRegion(region, options);
                    if (morceau == null) {continue;}
                    Bitmap tuile;
                    if (morceau.getWidth() == TAILLE_TUILE && morceau.getHeight() == TAILLE_TUILE) {
                        tuile = morceau;
                    } else {
                        // Tuile de bord : conserver les pixels à leur échelle native.
                        // On prolonge seulement les derniers pixels pour éviter
                        // une bordure transparente lors du filtrage bilinéaire.
                        tuile = Bitmap.createBitmap(TAILLE_TUILE, TAILLE_TUILE, Bitmap.Config.ARGB_8888);
                        Canvas canevas = new Canvas(tuile);
                        android.graphics.Paint pinceau = new android.graphics.Paint();
                        pinceau.setFilterBitmap(false);
                        canevas.drawBitmap(morceau, 0f, 0f, pinceau);
                        int w = morceau.getWidth();
                        int h = morceau.getHeight();
                        Bitmap bordDroit = Bitmap.createBitmap(morceau, w - 1, 0, 1, h);
                        Bitmap bordBas = Bitmap.createBitmap(morceau, 0, h - 1, w, 1);
                        Bitmap coin = Bitmap.createBitmap(morceau, w - 1, h - 1, 1, 1);
                        if (w < TAILLE_TUILE) {canevas.drawBitmap(bordDroit, null, new Rect(w, 0, TAILLE_TUILE, h), pinceau);}
                        if (h < TAILLE_TUILE) {canevas.drawBitmap(bordBas, null, new Rect(0, h, w, TAILLE_TUILE), pinceau);}
                        if (w < TAILLE_TUILE && h < TAILLE_TUILE) {canevas.drawBitmap(coin, null, new Rect(w, h, TAILLE_TUILE, TAILLE_TUILE), pinceau);}
                        bordDroit.recycle();
                        bordBas.recycle();
                        coin.recycle();
                        morceau.recycle();
                    }
                    // Conversion RGBA effectuée sur le thread de chargement, et non plus sur le thread OpenGL.
                    int[] pixels = new int[TAILLE_TUILE * TAILLE_TUILE];
                    tuile.getPixels(pixels, 0, TAILLE_TUILE, 0, 0, TAILLE_TUILE, TAILLE_TUILE);
                    ByteBuffer pixelsRGBA = ByteBuffer.allocateDirect(TAILLE_TUILE * TAILLE_TUILE * 4);
                    pixelsRGBA.order(ByteOrder.nativeOrder());
                    for (int i = 0; i < pixels.length; i++) {
                        int p = pixels[i];
                        pixelsRGBA.put((byte) ((p >> 16) & 0xFF));
                        pixelsRGBA.put((byte) ((p >> 8) & 0xFF));
                        pixelsRGBA.put((byte) (p & 0xFF));
                        pixelsRGBA.put((byte) ((p >> 24) & 0xFF));
                    }
                    pixelsRGBA.position(0);
                    tuile.recycle();
                    ecouteur.tuilePrete(pixelsRGBA, index);
                } catch (Exception e) {
                    // Tuile illisible ou décodeur recyclé entre-temps : on passe à la suivante.
                }
            }
        }
    }
    // --- MOTEUR DE RENDU --- //
    private static class Moteur360 implements GLSurfaceView.Renderer {
        public interface DemandeTuiles {void demander(ArrayList<Integer> indices);}
        public interface DemandeRendu {void demander();}
        private DemandeRendu demandeRendu;
        public void definirDemandeRendu(DemandeRendu demande) {demandeRendu = demande;}
        // Tuile décodée en attente de téléversement.
        private static class TuileEnAttente {
            final ByteBuffer pixelsRGBA;
            final int index;
            TuileEnAttente(ByteBuffer pixelsRGBA, int index) {
                this.pixelsRGBA = pixelsRGBA;
                this.index = index;
            }
        }
        private final DemandeTuiles demandeurTuiles;
        private final boolean es3;
        // Au plus un téléversement par frame pour garder le rendu fluide.
        private final ConcurrentLinkedQueue<TuileEnAttente> fileTeleversement =
        new ConcurrentLinkedQueue<TuileEnAttente>();
        private static final int MAX_TUILES_EN_ATTENTE = 6;
        private int programme;
        private int textureBase = 0;
        private int textureTuiles = 0;
        private int textureCarte = 0;
        private boolean pixelArt = false;
        private Bitmap bitmapBase;
        private int nbTuilesX = 0;
        private int nbTuilesY = 0;
        private int largeurOriginale = 1;
        private int hauteurOriginale = 1;
        // Dimensions pour lesquelles le tableau de textures a été alloué.
        private int tableauAlloueX = -1;
        private int tableauAlloueY = -1;
        // Correspondance emplacement GPU -> index de tuile (-1 = libre).
        private final int[] emplacements = new int[MAX_EMPLACEMENTS];
        // Ordre d'utilisation des tuiles pour le remplacement (moindre usage récent).
        private final LinkedHashMap<Integer, Integer> tuileVersEmplacement =
        new LinkedHashMap<Integer, Integer>(MAX_EMPLACEMENTS, 0.75f, true);
        private final HashSet<Integer> dernieresDemandees = new HashSet<Integer>();
        private final ByteBuffer tamponCarte;
        private int positionAttribut;
        private int resolutionUniform;
        private int textureUniform;
        private int angleHorizontalUniform;
        private int angleVerticalUniform;
        private int zoomUniform;
        private int nbTuilesUniform;
        private int dimensionsImageUniform;
        private int tuilesActivesUniform;
        private int textureTuilesUniform;
        private int textureCarteUniform;
        private float angleHorizontal = 0f;
        private float angleVertical = 0f;
        private float champVision = 70f;
        private float largeurEcran = 1f;
        private float hauteurEcran = 1f;
        private FloatBuffer sommets;
        private final float[] coordonnees = {
            -1f, -1f,
            1f, -1f,
            -1f,  1f,
            1f,  1f
        };
        private final String vertexShader =
        "attribute vec2 aPosition;" +
        "varying vec2 vPosition;" +
        "void main() {" +
        " vPosition = aPosition;" +
        " gl_Position = vec4(aPosition, 0.0, 1.0);" +
        "}";
        // Version ES 2.0 : texture de base uniquement (avec mipmaps si possible).
        private final String fragmentShaderES2 =
        "precision mediump float;" +
        "varying vec2 vPosition;" +
        "uniform vec2 uResolution;" +
        "uniform sampler2D uTexture;" +
        "uniform float uYaw;" +
        "uniform float uPitch;" +
        "uniform float uZoom;" +
        "const float PI = 3.14159265359;" +
        "void main() {" +
        " float aspect = uResolution.x / uResolution.y;" +
        " float facteur = tan(radians(uZoom) * 0.5);" +
        " vec3 direction = normalize(vec3(" +
        "  vPosition.x * aspect * facteur," +
        "  vPosition.y * facteur, 1.0));" +
        " float cp = cos(uPitch);" +
        " float sp = sin(uPitch);" +
        " float y = direction.y * cp - direction.z * sp;" +
        " float z = direction.y * sp + direction.z * cp;" +
        " float cy = cos(uYaw);" +
        " float sy = sin(uYaw);" +
        " float x = direction.x * cy + z * sy;" +
        " z = -direction.x * sy + z * cy;" +
        " float longitude = atan(x, z);" +
        " float latitude = asin(clamp(y, -1.0, 1.0));" +
        " float u = longitude / (2.0 * PI) + 0.5;" +
        " float v = 0.5 - latitude / PI;" +
        " gl_FragColor = texture2D(uTexture, vec2(u, v));" +
        "}";
        // Version ES 3.0 : base mipmappée + tuiles pleine résolution.
        private final String vertexShaderES3 =
        "#version 300 es\n" +
        "in vec2 aPosition;" +
        "out vec2 vPosition;" +
        "void main() {" +
        " vPosition = aPosition;" +
        " gl_Position = vec4(aPosition, 0.0, 1.0);" +
        "}";
        private final String fragmentShaderES3 =
        "#version 300 es\n" +
        "precision highp float;" +
        "in vec2 vPosition;" +
        "uniform vec2 uResolution;" +
        "uniform sampler2D uTexture;" +
        "uniform highp sampler2DArray uTuiles;" +
        "uniform sampler2D uCarte;" +
        "uniform vec2 uNbTuiles;" +
        "uniform vec2 uDimensionsImage;" +
        "uniform float uTuilesActives;" +
        "uniform float uYaw;" +
        "uniform float uPitch;" +
        "uniform float uZoom;" +
        "out vec4 fragCouleur;" +
        "const float PI = 3.14159265359;" +
        "void main() {" +
        " float aspect = uResolution.x / uResolution.y;" +
        " float facteur = tan(radians(uZoom) * 0.5);" +
        " vec3 direction = normalize(vec3(" +
        "  vPosition.x * aspect * facteur," +
        "  vPosition.y * facteur, 1.0));" +
        " float cp = cos(uPitch);" +
        " float sp = sin(uPitch);" +
        " float y = direction.y * cp - direction.z * sp;" +
        " float z = direction.y * sp + direction.z * cp;" +
        " float cy = cos(uYaw);" +
        " float sy = sin(uYaw);" +
        " float x = direction.x * cy + z * sy;" +
        " z = -direction.x * sy + z * cy;" +
        " float longitude = atan(x, z);" +
        " float latitude = asin(clamp(y, -1.0, 1.0));" +
        " float u = longitude / (2.0 * PI) + 0.5;" +
        " float v = 0.5 - latitude / PI;" +
        " vec4 couleur = texture(uTexture, vec2(u, v));" +
        " if (uTuilesActives > 0.5) {" +
        "  float uu = fract(u);" +
        "  float vv = clamp(v, 0.0, 1.0);" +
        "  vec2 positionPixel = vec2(uu * uDimensionsImage.x, vv * uDimensionsImage.y);" +
        "  vec2 indexTuile = floor(positionPixel / " + TAILLE_TUILE + ".0);" +
        "  vec2 pixelLocal = positionPixel - indexTuile * " + TAILLE_TUILE + ".0;" +
        "  vec2 uvTuile = pixelLocal / " + TAILLE_TUILE + ".0;" +
        "  vec2 uvCarte = vec2((indexTuile.x + 0.5) / uNbTuiles.x," +
        "                      (indexTuile.y + 0.5) / uNbTuiles.y);" +
        "  float emplacement = floor(texture(uCarte, uvCarte).r * 255.0 + 0.5);" +
        "  if (emplacement > 0.5) {" +
        "   couleur = texture(uTuiles, vec3(uvTuile, emplacement - 1.0));" +
        "  }" +
        " }" +
        " fragCouleur = couleur;" +
        "}";
        Moteur360(DemandeTuiles demandeur, boolean modeES3) {
            demandeurTuiles = demandeur;
            es3 = modeES3;
            ByteBuffer buffer = ByteBuffer.allocateDirect(coordonnees.length * 4);
            buffer.order(ByteOrder.nativeOrder());
            sommets = buffer.asFloatBuffer();
            sommets.put(coordonnees);
            sommets.position(0);
            tamponCarte = ByteBuffer.allocateDirect(1);
            tamponCarte.order(ByteOrder.nativeOrder());
            for (int i = 0; i < MAX_EMPLACEMENTS; i++) {emplacements[i] = -1;}
        }
        public boolean es3() {return es3;}
        public void definirBitmap(Bitmap nouvelleBitmap) {definirSource(nouvelleBitmap, 0, 0, nouvelleBitmap.getWidth(), nouvelleBitmap.getHeight());}
        public void definirSource(Bitmap base, int nbX, int nbY, int largeurSource, int hauteurSource) {
            if (bitmapBase != null && bitmapBase != base) {bitmapBase.recycle();}
            bitmapBase = base;
            nbTuilesX = es3 ? nbX : 0;
            nbTuilesY = es3 ? nbY : 0;
            largeurOriginale = Math.max(1, largeurSource);
            hauteurOriginale = Math.max(1, hauteurSource);
            tuileVersEmplacement.clear();
            dernieresDemandees.clear();
            for (int i = 0; i < MAX_EMPLACEMENTS; i++) {emplacements[i] = -1;}
            // Jeter les tuiles en attente de l'ancienne image.
            TuileEnAttente enAttente;
            while ((enAttente = fileTeleversement.poll()) != null) {
                // Les ByteBuffer seront libérés automatiquement.
            }
            if (textureBase != 0) {envoyerTextureBase();}
            if (es3 && textureTuiles != 0 && textureCarte != 0) {preparerTableauTuiles();}
        }
        // Appelé depuis le thread GL : simple mise en file, aucun travail lourd.
        public void mettreEnAttente(ByteBuffer pixelsRGBA, int index) {
            if (!es3 || nbTuilesX == 0 || textureTuiles == 0) {return;}
            if (fileTeleversement.size() >= MAX_TUILES_EN_ATTENTE) {
                dernieresDemandees.remove(Integer.valueOf(index));
                return;
            }
            fileTeleversement.add(new TuileEnAttente(pixelsRGBA, index));
        }
        public void definirPixelArt(boolean actif) {
            pixelArt = actif;
            appliquerFiltrage();
        }
        private void appliquerFiltrage() {
            if (textureBase != 0) {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureBase);
                int magnification = pixelArt ? GLES20.GL_NEAREST : GLES20.GL_LINEAR;
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, magnification);
                if (mipmapPossible()) {
                    int minification = pixelArt ? GLES20.GL_NEAREST_MIPMAP_NEAREST : GLES20.GL_LINEAR_MIPMAP_LINEAR;
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, minification);
                } else {
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, magnification);
                }
            }
            if (es3 && textureTuiles != 0) {
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D_ARRAY, textureTuiles);
                int filtrage = pixelArt ? GLES20.GL_NEAREST : GLES20.GL_LINEAR;
                GLES20.glTexParameteri(GLES30.GL_TEXTURE_2D_ARRAY, GLES20.GL_TEXTURE_MAG_FILTER, filtrage);
                GLES20.glTexParameteri(GLES30.GL_TEXTURE_2D_ARRAY, GLES20.GL_TEXTURE_MIN_FILTER, filtrage);
            }
        }
        // En ES 2.0, les mipmaps ne sont possibles que sur des textures de dimensions puissances de 2.
        private boolean mipmapPossible() {
            if (bitmapBase == null) {return false;}
            if (es3) {return true;}
            int l = bitmapBase.getWidth();
            int h = bitmapBase.getHeight();
            return (l & (l - 1)) == 0 && (h & (h - 1)) == 0;
        }
        @Override
        public void onSurfaceCreated(javax.microedition.khronos.opengles.GL10 gl, javax.microedition.khronos.egl.EGLConfig config) {
            GLES20.glClearColor(0f, 0f, 0f, 1f);
            String codeVertex = es3 ? vertexShaderES3 : vertexShader;
            String codeFragment = es3 ? fragmentShaderES3 : fragmentShaderES2;
            int vertex = compilerShader(GLES20.GL_VERTEX_SHADER, codeVertex);
            int fragment = compilerShader(GLES20.GL_FRAGMENT_SHADER, codeFragment);
            programme = GLES20.glCreateProgram();
            GLES20.glAttachShader(programme, vertex);
            GLES20.glAttachShader(programme, fragment);
            GLES20.glLinkProgram(programme);
            int[] statutLiaison = new int[1];
            GLES20.glGetProgramiv(programme, GLES20.GL_LINK_STATUS, statutLiaison, 0);
            if (statutLiaison[0] == 0) {Log.e(ETIQUETTE, "Échec de liaison du programme : " + GLES20.glGetProgramInfoLog(programme));}
            positionAttribut = GLES20.glGetAttribLocation(programme, "aPosition");
            resolutionUniform = GLES20.glGetUniformLocation(programme, "uResolution");
            textureUniform = GLES20.glGetUniformLocation(programme, "uTexture");
            angleHorizontalUniform = GLES20.glGetUniformLocation(programme, "uYaw");
            angleVerticalUniform = GLES20.glGetUniformLocation(programme, "uPitch");
            zoomUniform = GLES20.glGetUniformLocation(programme, "uZoom");
            nbTuilesUniform = GLES20.glGetUniformLocation(programme, "uNbTuiles");
            dimensionsImageUniform = GLES20.glGetUniformLocation(programme, "uDimensionsImage");
            tuilesActivesUniform = GLES20.glGetUniformLocation(programme, "uTuilesActives");
            textureTuilesUniform = GLES20.glGetUniformLocation(programme, "uTuiles");
            textureCarteUniform = GLES20.glGetUniformLocation(programme, "uCarte");
            int[] textures = new int[3];
            GLES20.glGenTextures(3, textures, 0);
            textureBase = textures[0];
            textureTuiles = textures[1];
            textureCarte = textures[2];
            tableauAlloueX = -1;
            tableauAlloueY = -1;
            tuileVersEmplacement.clear();
            dernieresDemandees.clear();
            for (int i = 0; i < MAX_EMPLACEMENTS; i++) {emplacements[i] = -1;}
            if (bitmapBase != null && !bitmapBase.isRecycled()) {envoyerTextureBase();}
            if (es3) {preparerTableauTuiles();}
        }
        private int compilerShader(int type, String code) {
            int shader = GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader, code);
            GLES20.glCompileShader(shader);
            int[] statut = new int[1];
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, statut, 0);
            if (statut[0] == 0) {Log.e(ETIQUETTE, "Échec de compilation du shader : " + GLES20.glGetShaderInfoLog(shader));}
            return shader;
        }
        private void envoyerTextureBase() {
            if (bitmapBase == null || bitmapBase.isRecycled() || textureBase == 0) {return;}
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureBase);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmapBase, 0);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            if (mipmapPossible()) {GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);}
            appliquerFiltrage();
        }
        // Alloue le tableau de tuiles et la carte des emplacements pour l'image courante.
        private void preparerTableauTuiles() {
            if (textureTuiles == 0 || textureCarte == 0) {return;}
            tuileVersEmplacement.clear();
            dernieresDemandees.clear();
            for (int i = 0; i < MAX_EMPLACEMENTS; i++) {emplacements[i] = -1;}
            // Réallouer le stockage uniquement si les dimensions changent
            // (texStorage3D ne peut pas être réappliqué sur une texture immuable).
            if (nbTuilesX != tableauAlloueX || nbTuilesY != tableauAlloueY) {
                GLES20.glDeleteTextures(1, new int[] {textureTuiles}, 0);
                GLES20.glDeleteTextures(1, new int[] {textureCarte}, 0);
                int[] nouvelles = new int[2];
                GLES20.glGenTextures(2, nouvelles, 0);
                textureTuiles = nouvelles[0];
                textureCarte = nouvelles[1];
                tableauAlloueX = nbTuilesX;
                tableauAlloueY = nbTuilesY;
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D_ARRAY, textureTuiles);
                if (nbTuilesX > 0 && nbTuilesY > 0) {
                    GLES30.glTexStorage3D(GLES30.GL_TEXTURE_2D_ARRAY, 1, GLES30.GL_RGBA8, TAILLE_TUILE, TAILLE_TUILE, MAX_EMPLACEMENTS);
                } else {GLES30.glTexStorage3D(GLES30.GL_TEXTURE_2D_ARRAY, 1, GLES30.GL_RGBA8, 1, 1, 1);}
                GLES20.glTexParameteri(GLES30.GL_TEXTURE_2D_ARRAY, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
                GLES20.glTexParameteri(GLES30.GL_TEXTURE_2D_ARRAY, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            }
            appliquerFiltrage();
            // Carte : un pixel par tuile, valeur = emplacement + 1 (0 = pas chargée).
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureCarte);
            int tailleCarte = Math.max(1, nbTuilesX * nbTuilesY);
            ByteBuffer zeros = ByteBuffer.allocateDirect(tailleCarte);
            zeros.order(ByteOrder.nativeOrder());
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_R8, Math.max(1, nbTuilesX), Math.max(1, nbTuilesY), 0, GLES30.GL_RED, GLES20.GL_UNSIGNED_BYTE, zeros);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        }
        // Téléversement effectif d'une tuile (thread GL, au plus 1 par frame).
        private void televerserTuile(ByteBuffer pixelsRGBA, int index) {
            if (!es3 || nbTuilesX == 0 || textureTuiles == 0) {return;}
            Integer emplacementExistant = tuileVersEmplacement.get(index);
            int emplacement;
            if (emplacementExistant != null) {
                emplacement = emplacementExistant.intValue();
            } else {
                if (tuileVersEmplacement.size() >= MAX_EMPLACEMENTS) {
                    Integer plusAncienne = null;
                    for (java.util.Map.Entry<Integer, Integer> entree : tuileVersEmplacement.entrySet()) {
                        plusAncienne = entree.getKey();
                        break;
                    }
                    if (plusAncienne != null) {
                        int ancienEmplacement = tuileVersEmplacement.remove(plusAncienne).intValue();
                        emplacements[ancienEmplacement] = -1;
                        ecrireCarte(plusAncienne.intValue(), 0);
                    }
                }
                emplacement = -1;
                for (int i = 0; i < MAX_EMPLACEMENTS; i++) {
                    if (emplacements[i] == -1) {
                        emplacement = i;
                        break;
                    }
                }
                if (emplacement < 0) {return;}
                emplacements[emplacement] = index;
                tuileVersEmplacement.put(index, emplacement);
            }
            // Les pixels sont déjà convertis en RGBA. Il ne reste que le transfert vers le GPU.
            pixelsRGBA.position(0);
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D_ARRAY, textureTuiles);
            GLES30.glTexSubImage3D(GLES30.GL_TEXTURE_2D_ARRAY, 0, 0, 0, emplacement, TAILLE_TUILE, TAILLE_TUILE, 1, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixelsRGBA);
            ecrireCarte(index, emplacement + 1);
        }
        // Met à jour le pixel de la carte correspondant à cette tuile.
        private void ecrireCarte(int index, int valeur) {
            if (nbTuilesX == 0 || textureCarte == 0) {return;}
            int tx = index % nbTuilesX;
            int ty = index / nbTuilesX;
            tamponCarte.clear();
            tamponCarte.put((byte) valeur);
            tamponCarte.position(0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureCarte);
            GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, tx, ty, 1, 1,
                                   GLES30.GL_RED, GLES20.GL_UNSIGNED_BYTE, tamponCarte);
        }
        @Override
        public void onSurfaceChanged(
            javax.microedition.khronos.opengles.GL10 gl,
            int largeur, int hauteur) {
            GLES20.glViewport(0, 0, largeur, hauteur);
            largeurEcran = (float) largeur;
            hauteurEcran = (float) hauteur;
        }
        @Override
        public void onDrawFrame(javax.microedition.khronos.opengles.GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
            if (textureBase == 0 || bitmapBase == null || bitmapBase.isRecycled()) {return;}
            GLES20.glUseProgram(programme);
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureBase);
            GLES20.glUniform1i(textureUniform, 0);
            if (es3) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D_ARRAY, textureTuiles);
                GLES20.glUniform1i(textureTuilesUniform, 1);
                GLES20.glActiveTexture(GLES20.GL_TEXTURE2);
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureCarte);
                GLES20.glUniform1i(textureCarteUniform, 2);
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            }
            GLES20.glUniform2f(resolutionUniform, largeurEcran, hauteurEcran);
            GLES20.glUniform1f(angleHorizontalUniform, angleHorizontal);
            GLES20.glUniform1f(angleVerticalUniform, angleVertical);
            GLES20.glUniform1f(zoomUniform, champVision);
            GLES20.glUniform2f(nbTuilesUniform, (float) nbTuilesX, (float) nbTuilesY);
            if (es3) {GLES20.glUniform2f(dimensionsImageUniform, (float) largeurOriginale, (float) hauteurOriginale);}
            GLES20.glUniform1f(tuilesActivesUniform, (es3 && nbTuilesX > 0) ? 1f : 0f);
            sommets.position(0);
            GLES20.glEnableVertexAttribArray(positionAttribut);
            GLES20.glVertexAttribPointer(positionAttribut, 2, GLES20.GL_FLOAT, false, 0, sommets);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
            GLES20.glDisableVertexAttribArray(positionAttribut);
            // Un seul téléversement par frame : le geste reste à 60 fps.
            TuileEnAttente enAttente = fileTeleversement.poll();
            if (enAttente != null) {
                televerserTuile(enAttente.pixelsRGBA, enAttente.index);
                if (!fileTeleversement.isEmpty() && demandeRendu != null) {demandeRendu.demander();}
            }
            demanderTuilesVisibles();
        }
        // Calcule les tuiles couvertes par le champ de vision et les demande au chargeur.
        private void demanderTuilesVisibles() {
            if (!es3 || nbTuilesX <= 0 || nbTuilesY <= 0) {return;}
            float aspect = largeurEcran / hauteurEcran;
            double demiVertical = Math.toRadians(champVision) * 0.5;
            double demiHorizontal = Math.atan(Math.tan(demiVertical) * aspect);
            // Seuil de résolution : tant qu'un pixel source occupe moins d'un
            // pixel écran, la texture de base mipmappée suffit et les tuiles
            // pleine résolution n'apportent rien. C'est en vue dézoomée que le
            // nombre de tuiles nécessaires explose : on ne les demande pas.
            double pixelsSourceVisibles = (2.0 * demiHorizontal / (2.0 * Math.PI)) * largeurOriginale;
            double pixelsEcranParPixelSource = largeurEcran / Math.max(1.0, pixelsSourceVisibles);
            if (pixelsEcranParPixelSource < 1.0) {return;}
            // Latitudes visibles (le centre correspond à -uPitch).
            double latitudeCentre = -angleVertical;
            double latitudeHaute = Math.min(Math.PI / 2.0, latitudeCentre + demiVertical);
            double latitudeBasse = Math.max(-Math.PI / 2.0, latitudeCentre - demiVertical);
            double vHaute = 0.5 - latitudeHaute / Math.PI;
            double vBasse = 0.5 - latitudeBasse / Math.PI;
            int tyDebut = (int) Math.floor(vHaute * nbTuilesY);
            int tyFin = (int) Math.floor(vBasse * nbTuilesY);
            if (tyDebut < 0) {tyDebut = 0;}
            if (tyFin >= nbTuilesY) {tyFin = nbTuilesY - 1;}
            // Longitudes visibles.
            double longitudeCentre = angleHorizontal;
            double longitudeGauche = longitudeCentre - demiHorizontal;
            double longitudeDroite = longitudeCentre + demiHorizontal;
            double uGauche = longitudeGauche / (2.0 * Math.PI) + 0.5;
            double uDroite = longitudeDroite / (2.0 * Math.PI) + 0.5;
            int colonnes = (int) Math.ceil((uDroite - uGauche) * nbTuilesX);
            int txDebut = (int) Math.floor(uGauche * nbTuilesX);
            HashSet<Integer> necessaires = new HashSet<Integer>();
            double uCentre = (longitudeCentre / (2.0 * Math.PI) + 0.5) % 1.0;
            if (uCentre < 0) {uCentre += 1.0;}
            double vCentre = 0.5 - latitudeCentre / Math.PI;
            if (colonnes >= nbTuilesX) {
                // Vue très dézoomée : toutes les colonnes de la bande visible.
                for (int ty = tyDebut; ty <= tyFin; ty++) {
                    for (int tx = 0; tx < nbTuilesX; tx++) {necessaires.add(ty * nbTuilesX + tx);}
                }
            } else {
                for (int ty = tyDebut; ty <= tyFin; ty++) {
                    for (int c = 0; c <= colonnes; c++) {
                        int tx = ((txDebut + c) % nbTuilesX + nbTuilesX) % nbTuilesX;
                        necessaires.add(ty * nbTuilesX + tx);
                    }
                }
            }
            if (necessaires.equals(dernieresDemandees)) {return;}
            dernieresDemandees.clear();
            dernieresDemandees.addAll(necessaires);
            // Priorité : distance de la tuile au centre de la vue.
            final double uC = uCentre;
            final double vC = vCentre;
            final int nbX = nbTuilesX;
            final int nbY = nbTuilesY;
            ArrayList<Integer> liste = new ArrayList<Integer>(necessaires);
            Collections.sort(liste, new Comparator<Integer>() {
                    @Override
                    public int compare(Integer a, Integer b) {
                        double da = distanceAuCentre(a, uC, vC, nbX, nbY);
                        double db = distanceAuCentre(b, uC, vC, nbX, nbY);
                        return Double.compare(da, db);
                    }
                });
            // Ne pas demander plus de tuiles que d'emplacements GPU disponibles :
            // la liste est déjà triée par priorité, on garde les plus proches du centre.
            if (liste.size() > MAX_EMPLACEMENTS) {liste.subList(MAX_EMPLACEMENTS, liste.size()).clear();}
            if (demandeurTuiles != null) {demandeurTuiles.demander(liste);}
        }
        private static double distanceAuCentre(int index, double uC, double vC, int nbX, int nbY) {
            int tx = index % nbX;
            int ty = index / nbX;
            double uTuile = (tx + 0.5) / nbX;
            double du = Math.abs(uTuile - uC);
            if (du > 0.5) {du = 1.0 - du;}
            double dv = ((ty + 0.5) / nbY) - vC;
            return du * du + dv * dv;
        }
        public void deplacer(float dx, float dy, int largeur, int hauteur) {
            float sensibilite = 0.002f;
            // Réduction de la sensibilité lorsque l'on zoome
            float facteurZoom = champVision / 70f;
            float sensibiliteActuelle = sensibilite * facteurZoom;
            angleHorizontal -= dx * sensibiliteActuelle;
            angleVertical -= dy * sensibiliteActuelle;
            float limite = (float) (Math.PI / 2.0);
            if (angleVertical > limite) {angleVertical = limite;}
            if (angleVertical < -limite) {angleVertical = -limite;}
        }
        public void modifierZoom(float facteur) {
            champVision /= facteur;
            if (champVision < 5f) champVision = 5f;
            if (champVision > 100f) champVision = 100f;
        }
        public int obtenirCouleur(float x, float y, int largeur, int hauteur) {
            if (bitmapBase == null || bitmapBase.isRecycled()) return -1;
            if (largeur <= 0 || hauteur <= 0) return -1;
            // Coordonnées tactiles converties en coordonnées OpenGL.
            float positionX = (x / largeur) * 2f - 1f;
            float positionY = 1f - (y / hauteur) * 2f;
            float aspect = (float) largeur / (float) hauteur;
            float facteur = (float) Math.tan(Math.toRadians(champVision) * 0.5);
            // Direction initiale identique à celle du shader.
            float dx = positionX * aspect * facteur;
            float dy = positionY * facteur;
            float dz = 1f;
            float longueur = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= longueur;
            dy /= longueur;
            dz /= longueur;
            // Rotation verticale : pitch.
            float cp = (float) Math.cos(angleVertical);
            float sp = (float) Math.sin(angleVertical);
            float nouveauY = dy * cp - dz * sp;
            float nouveauZ = dy * sp + dz * cp;
            // Rotation horizontale : yaw.
            float cy = (float) Math.cos(angleHorizontal);
            float sy = (float) Math.sin(angleHorizontal);
            float nouveauX = dx * cy + nouveauZ * sy;
            nouveauZ = -dx * sy + nouveauZ * cy;
            // Conversion en longitude et latitude.
            double longitude = Math.atan2(nouveauX, nouveauZ);
            double latitude = Math.asin(Math.max(-1.0, Math.min(1.0, nouveauY)));
            // Conversion en coordonnées de texture.
            double u = longitude / (2.0 * Math.PI) + 0.5;
            double v = 0.5 - latitude / Math.PI;
            // Conversion en coordonnées bitmap.
            int pixelX = (int) (u * bitmapBase.getWidth());
            int pixelY = (int) (v * bitmapBase.getHeight());
            // La texture est répétée horizontalement.
            pixelX = pixelX % bitmapBase.getWidth();
            if (pixelX < 0) pixelX += bitmapBase.getWidth();
            // Pas de répétition verticale.
            if (pixelY < 0) pixelY = 0;
            if (pixelY >= bitmapBase.getHeight()) {pixelY = bitmapBase.getHeight() - 1;}
            return bitmapBase.getPixel(pixelX, pixelY);
        }
        public void reinitialiser() {
            angleHorizontal = 0f;
            angleVertical = 0f;
            champVision = 70f;
        }
    }
}

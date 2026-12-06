package com.gabriel.visionneuseimages;
import android.content.Context;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.LruCache;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;
import android.graphics.Matrix;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapRegionDecoder;
import android.graphics.Canvas;
import android.graphics.Movie;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.caverock.androidsvg.SVG;
import android.graphics.Picture;
public class ImageViewZoom extends ImageView {
    public interface GlissementListener {
        void imageSuivante();
        void imagePrecedente();
    }
    public interface CouleurSelectionneeListener {void couleurSelectionnee(int couleur);}
    private static final int TAILLE_TUILE = 512;
    private static final int CACHE_MAXIMUM = 48 * 1024 * 1024;
    private static final float DISTANCE_GLISSEMENT = 100f;
    private Matrix matrice = new Matrix();
    private Matrix matriceInverse = new Matrix();
    private Paint peinture = new Paint();
    private float echelle = 1f;
    private float echelleInitiale = 1f;
    private float ancienX;
    private float ancienY;
    private float debutX;
    private float debutY;
    private boolean glissementHorizontal = false;
    private boolean pincementTermine = false;
    private boolean filtrageBilineaire = true;
    private GlissementListener glissementListener;
    private CouleurSelectionneeListener couleurListener;
    private ScaleGestureDetector detecteurZoom;
    private BitmapRegionDecoder decodeur;
    private int largeurImage;
    private int hauteurImage;
    private int generation = 0;
    private ExecutorService executant = Executors.newSingleThreadExecutor();
    private Handler gestionnaire = new Handler(Looper.getMainLooper());
    private Bitmap apercuImage;
    private Movie filmGif;
    private Picture imageSvg;
    private long debutFilm;
    private Set<String> tuilesEnCours = new HashSet<String>();
    private LruCache<String, Bitmap> cacheTuiles = new LruCache<String, Bitmap>(CACHE_MAXIMUM) {
        @Override
        protected int sizeOf(String cle, Bitmap bitmap) {return bitmap.getByteCount();}
    };
    public ImageViewZoom(Context context) {
        super(context);
        initialiser();
    }
    public ImageViewZoom(Context context, AttributeSet attrs) {
        super(context, attrs);
        initialiser();
    }
    private void initialiser() {
        setScaleType(ScaleType.MATRIX);
        peinture.setFilterBitmap(true);
        peinture.setAntiAlias(true);
        detecteurZoom = new ScaleGestureDetector(getContext(), new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScale(ScaleGestureDetector detector) {
                    float facteur = detector.getScaleFactor();
                    float nouvelleEchelle = echelle * facteur;
                    if (nouvelleEchelle >= echelleInitiale * 0.5f
                        && nouvelleEchelle <= echelleInitiale * 32f) {
                        matrice.postScale(facteur, facteur, detector.getFocusX(), detector.getFocusY());
                        echelle = nouvelleEchelle;
                        invalidate();
                    }
                    return true;
                }
            }
        );
    }
    // --- CHARGEMENT DE L'IMAGE --- //
    private boolean estGif(Uri uri) {
        InputStream flux = null;
        try {
            flux = getContext().getContentResolver().openInputStream(uri);
            byte[] entete = new byte[3];
            if (flux == null || flux.read(entete) != 3) return false;
            return entete[0] == 'G' && entete[1] == 'I' && entete[2] == 'F';
        } catch (Exception e) {
            return false;
        } finally {
            if (flux != null) { try { flux.close(); } catch (Exception e) {} }
        }
    }
    private boolean estSvg(Uri uri) {
        InputStream flux = null;
        try {
            flux = getContext().getContentResolver().openInputStream(uri);
            if (flux == null) return false;
            byte[] entete = new byte[512];
            int lus = flux.read(entete);
            if (lus <= 0) return false;
            String debut = new String(entete, 0, lus, "UTF-8").toLowerCase();
            return debut.contains("<svg");
        } catch (Exception e) {
            return false;
        } finally {
            if (flux != null) { try { flux.close(); } catch (Exception e) {} }
        }
    }
    public void chargerImage(final Uri uri) {
        final int nouvelleGeneration = ++generation;
        filmGif = null;
        imageSvg = null;
        debutFilm = 0;
        if (estGif(uri)) {
            // Nettoyage de l'image précédente
            cacheTuiles.evictAll();
            if (apercuImage != null) {
                apercuImage.recycle();
                apercuImage = null;
            }
            synchronized (tuilesEnCours) {tuilesEnCours.clear();}
            // Recycler l'ancien décodeur sur le thread de travail (jamais sur le thread UI)
            final BitmapRegionDecoder ancienDecodeur = decodeur;
            decodeur = null;
            if (ancienDecodeur != null) {
                executant.execute(new Runnable() {
                        @Override
                        public void run() {ancienDecodeur.recycle();}
                    });
            }
            matrice.reset();
            echelle = 1f;
            echelleInitiale = 1f;
            largeurImage = 0;
            hauteurImage = 0;
            invalidate();
            executant.execute(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            InputStream flux = getContext().getContentResolver().openInputStream(uri);
                            if (flux == null) throw new Exception("Image inaccessible");
                            final Movie film = Movie.decodeStream(new java.io.BufferedInputStream(flux));
                            flux.close();
                            if (film == null) throw new Exception("GIF illisible");
                            final int largeur = film.width();
                            final int hauteur = film.height();
                            gestionnaire.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (nouvelleGeneration != generation) return;
                                        filmGif = film;
                                        debutFilm = android.os.SystemClock.uptimeMillis();
                                        largeurImage = largeur;
                                        hauteurImage = hauteur;
                                        reinitialiserZoom();
                                        invalidate();
                                    }
                                });
                        } catch (final Exception e) {
                            gestionnaire.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (nouvelleGeneration == generation)
                                            android.widget.Toast.makeText(getContext(), "Erreur GIF : " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
                                    }
                                });
                        }
                    }
                });
            return; // on saute le chargement par tuiles
        }
        if (estSvg(uri)) {
            // Nettoyage de l'image précédente
            cacheTuiles.evictAll();
            if (apercuImage != null) {
                apercuImage.recycle();
                apercuImage = null;
            }
            synchronized (tuilesEnCours) {tuilesEnCours.clear();}
            // Recycler l'ancien décodeur sur le thread de travail (jamais sur le thread UI)
            final BitmapRegionDecoder ancienDecodeur = decodeur;
            decodeur = null;
            if (ancienDecodeur != null) {
                executant.execute(new Runnable() {
                        @Override
                        public void run() {ancienDecodeur.recycle();}
                    });
            }
            matrice.reset();
            echelle = 1f;
            echelleInitiale = 1f;
            largeurImage = 0;
            hauteurImage = 0;
            invalidate();
            executant.execute(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            InputStream flux = getContext().getContentResolver().openInputStream(uri);
                            if (flux == null) throw new Exception("Image inaccessible");
                            SVG svg = SVG.getFromInputStream(flux);
                            flux.close();
                            if (svg == null) throw new Exception("SVG illisible");
                            // Document par défaut si le SVG n'a pas de largeur/hauteur explicites
                            if (svg.getDocumentWidth() <= 0 || svg.getDocumentHeight() <= 0) {
                                svg.setDocumentWidth(512f);
                                svg.setDocumentHeight(512f);
                            }
                            final Picture picture = svg.renderToPicture();
                            final int largeur = Math.round(svg.getDocumentWidth());
                            final int hauteur = Math.round(svg.getDocumentHeight());
                            gestionnaire.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (nouvelleGeneration != generation) return;
                                        imageSvg = picture;
                                        largeurImage = largeur;
                                        hauteurImage = hauteur;
                                        reinitialiserZoom();
                                        invalidate();
                                    }
                                });
                        } catch (final Exception e) {
                            gestionnaire.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (nouvelleGeneration == generation)
                                            android.widget.Toast.makeText(getContext(), "Erreur SVG : " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
                                    }
                                });
                        }
                    }
                });
            return;
        }
        cacheTuiles.evictAll();
        if (apercuImage != null) {
            apercuImage.recycle();
            apercuImage = null;
        }
        synchronized (tuilesEnCours) {tuilesEnCours.clear();}
        largeurImage = 0;
        hauteurImage = 0;
        matrice.reset();
        echelle = 1f;
        echelleInitiale = 1f;
        invalidate();
        executant.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (decodeur != null) {
                            decodeur.recycle();
                            decodeur = null;
                        }
                        InputStream flux = getContext().getContentResolver().openInputStream(uri);
                        if (flux == null) {throw new Exception("Image inaccessible");}
                        BitmapRegionDecoder nouveauDecodeur = BitmapRegionDecoder.newInstance(flux, false);
                        flux.close();
                        if (nouvelleGeneration != generation) {
                            nouveauDecodeur.recycle();
                            return;
                        }
                        decodeur = nouveauDecodeur;
                        final int largeur = decodeur.getWidth();
                        final int hauteur = decodeur.getHeight();
                        // Création d'un aperçu basse résolution.
                        Bitmap apercu = null;
                        InputStream fluxApercu = null;
                        try {
                            fluxApercu = getContext().getContentResolver().openInputStream(uri);
                            BitmapFactory.Options optionsApercu = new BitmapFactory.Options();
                            optionsApercu.inJustDecodeBounds = true;
                            BitmapFactory.decodeStream(fluxApercu, null, optionsApercu);
                            fluxApercu.close();
                            fluxApercu = null;
                            optionsApercu.inJustDecodeBounds = false;
                            optionsApercu.inSampleSize = 1;
                            while (largeur / optionsApercu.inSampleSize > 2048 || hauteur / optionsApercu.inSampleSize > 2048) {optionsApercu.inSampleSize *= 2;}
                            fluxApercu = getContext().getContentResolver().openInputStream(uri);
                            apercu = BitmapFactory.decodeStream(fluxApercu, null, optionsApercu);
                            if (fluxApercu != null) {
                                fluxApercu.close();
                                fluxApercu = null;
                            }
                        } catch (Exception e) {
                            // L'aperçu est facultatif : les tuiles restent utilisables.
                        } finally {
                            if (fluxApercu != null) {
                                try {
                                    fluxApercu.close();
                                } catch (Exception e) {}
                            }
                        }
                        final Bitmap apercuFinal = apercu;
                        gestionnaire.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (nouvelleGeneration != generation) {
                                        if (apercuFinal != null) {apercuFinal.recycle();}
                                        return;
                                    }
                                    largeurImage = largeur;
                                    hauteurImage = hauteur;
                                    apercuImage = apercuFinal;
                                    reinitialiserZoom();
                                    invalidate();
                                }
                            });
                    } catch (final Exception e) {
                        gestionnaire.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (nouvelleGeneration == generation) {android.widget.Toast.makeText(getContext(), "Erreur de chargement : " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();}
                                }
                            });
                    }
                }
            });
    }
    // --- ZOOM --- //
    public void modifierZoom(float facteur) {
        float nouvelleEchelle = echelle * facteur;
        if (nouvelleEchelle < echelleInitiale * 0.5f) {
            facteur = (echelleInitiale * 0.5f) / echelle;
            nouvelleEchelle = echelleInitiale * 0.5f;
        }
        if (nouvelleEchelle > echelleInitiale * 32f) {
            facteur = (echelleInitiale * 32f) / echelle;
            nouvelleEchelle = echelleInitiale * 32f;
        }
        matrice.postScale(facteur, facteur, getWidth() / 2f, getHeight() / 2f);
        echelle = nouvelleEchelle;
        invalidate();
    }
    public void deplacerImage(int touche) {
        float deplacement = 40f;
        if (touche == android.view.KeyEvent.KEYCODE_DPAD_LEFT) {matrice.postTranslate(deplacement, 0);}
        else if (touche == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) {matrice.postTranslate(-deplacement, 0);}
        else if (touche == android.view.KeyEvent.KEYCODE_DPAD_UP) {matrice.postTranslate(0, deplacement);}
        else if (touche == android.view.KeyEvent.KEYCODE_DPAD_DOWN) {matrice.postTranslate(0, -deplacement);}
        invalidate();
    }
    public void definirGlissementListener(GlissementListener listener) {glissementListener = listener;}
    public void definirCouleurSelectionneeListener(CouleurSelectionneeListener listener) {couleurListener = listener;}
    public void setFiltrageBilineaire(boolean actif) {
        filtrageBilineaire = actif;
        peinture.setFilterBitmap(actif);
        peinture.setAntiAlias(actif);
        invalidate();
    }
    // --- DESSIN DES TUILES --- //
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (filmGif != null) {
            long temps = android.os.SystemClock.uptimeMillis() - debutFilm;
            int duree = filmGif.duration();
            if (duree == 0) duree = 1000;
            filmGif.setTime((int) (temps % duree));
            canvas.save();
            canvas.concat(matrice);
            // Movie se dessine à ses dimensions natives ; on met à l'échelle comme les tuiles
            canvas.scale(largeurImage / (float) filmGif.width(), hauteurImage / (float) filmGif.height());
            filmGif.draw(canvas, 0, 0, peinture);
            canvas.restore();
            postInvalidateOnAnimation(); // re-dessiner pour la frame suivante
            return; // pas de tuiles
        }
        if (imageSvg != null) {
            canvas.save();
            canvas.concat(matrice);
            // Picture enregistrée aux dimensions du document ; la matrice gère le zoom
            canvas.scale(largeurImage / (float) imageSvg.getWidth(),
                         hauteurImage / (float) imageSvg.getHeight());
            canvas.drawPicture(imageSvg);
            canvas.restore();
            return; // image statique : pas de postInvalidateOnAnimation
        }
        if (decodeur == null || largeurImage <= 0 || hauteurImage <= 0) {return;}
        if (!matrice.invert(matriceInverse)) {return;}
        float[] coins = new float[] {0, 0, getWidth(), getHeight()};
        matriceInverse.mapPoints(coins);
        int gauche = Math.max(0, (int) Math.floor(coins[0]));
        int haut = Math.max(0, (int) Math.floor(coins[1]));
        int droite = Math.min(largeurImage, (int) Math.ceil(coins[2]));
        int bas = Math.min(hauteurImage, (int) Math.ceil(coins[3]));
        if (droite <= gauche || bas <= haut) {return;}
        int echantillonnage = 1;
        while (echelle * echantillonnage < 0.75f && echantillonnage < 64) {echantillonnage *= 2;}
        int tailleTuile = TAILLE_TUILE * echantillonnage;
        canvas.save();
        canvas.concat(matrice);
        // Dessiner d'abord l'aperçu de toute l'image. Les tuiles détaillées seront dessinées par-dessus.
        if (apercuImage != null && !apercuImage.isRecycled()) {
            RectF destinationApercu = new RectF(0, 0, largeurImage, hauteurImage);
            canvas.drawBitmap(apercuImage, null, destinationApercu, peinture);
        }
        int debutX = (gauche / tailleTuile) * tailleTuile;
        int debutY = (haut / tailleTuile) * tailleTuile;
        for (int y = debutY; y < bas; y += tailleTuile) {
            for (int x = debutX; x < droite; x += tailleTuile) {
                int finX = Math.min(x + tailleTuile, largeurImage);
                int finY = Math.min(y + tailleTuile, hauteurImage);
                String cle = generation + "_" + echantillonnage + "_" + x + "_" + y;
                Bitmap tuile = cacheTuiles.get(cle);
                if (tuile != null && !tuile.isRecycled()) {
                    RectF destination = new RectF(x, y, finX, finY);
                    canvas.drawBitmap(tuile, null, destination, peinture);
                } else {demanderTuile(x, y, finX, finY, echantillonnage, cle, generation);}
            }
        }
        canvas.restore();
    }
    private void demanderTuile(final int x, final int y, final int finX, final int finY, final int echantillonnage, final String cle, final int generationTuile) {
        synchronized (tuilesEnCours) {
            if (tuilesEnCours.contains(cle)) {return;}
            tuilesEnCours.add(cle);
        }
        executant.execute(new Runnable() {
                @Override
                public void run() {
                    Bitmap bitmap = null;
                    try {
                        if (decodeur != null
                            && generationTuile == generation) {
                            Rect zone = new Rect(x, y, finX, finY);
                            BitmapFactory.Options options = new BitmapFactory.Options();
                            options.inSampleSize = echantillonnage;
                            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
                            bitmap = decodeur.decodeRegion(zone, options);
                        }
                        if (bitmap != null && generationTuile == generation) {cacheTuiles.put(cle, bitmap);}
                    } catch (Exception e) {
                        // La tuile sera redemandée lors du prochain dessin.
                    }
                    synchronized (tuilesEnCours) {tuilesEnCours.remove(cle);}
                    if (generationTuile == generation) {
                        gestionnaire.post(new Runnable() {
                                @Override
                                public void run() {invalidate();}
                            });
                    }
                }
            });
    }
    // --- PIPETTE --- //
    private void selectionnerCouleur(final float x, final float y) {
        if (couleurListener == null || decodeur == null) {return;}
        if (!matrice.invert(matriceInverse)) {return;}
        float[] coordonnees = new float[] {x, y};
        matriceInverse.mapPoints(coordonnees);
        final int pixelX = (int) coordonnees[0];
        final int pixelY = (int) coordonnees[1];
        if (pixelX < 0 || pixelY < 0 || pixelX >= largeurImage || pixelY >= hauteurImage) {return;}
        final int generationCouleur = generation;
        executant.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (decodeur == null || generationCouleur != generation) {return;}
                        Bitmap pixel = decodeur.decodeRegion(new Rect(pixelX, pixelY, pixelX + 1, pixelY + 1), new BitmapFactory.Options());
                        if (pixel == null) {return;}
                        final int couleur = pixel.getPixel(0, 0);
                        pixel.recycle();
                        gestionnaire.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (generationCouleur == generation && couleurListener != null) {couleurListener.couleurSelectionnee(couleur);}
                                }
                            });
                    } catch (Exception e) {
                        // Échec ponctuel de lecture du pixel.
                    }
                }
            });
    }
    // --- REINITIALISATION DU ZOOM --- //
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        reinitialiserZoom();
    }
    public void reinitialiserZoom() {
        if (largeurImage <= 0 || hauteurImage <= 0 || getWidth() <= 0 || getHeight() <= 0) {return;}
        float rapportX = (float) getWidth() / largeurImage;
        float rapportY = (float) getHeight() / hauteurImage;
        echelleInitiale = Math.min(rapportX, rapportY);
        matrice.reset();
        matrice.setScale(echelleInitiale, echelleInitiale);
        float decalageX = (getWidth() - largeurImage * echelleInitiale) / 2f;
        float decalageY = (getHeight() - hauteurImage * echelleInitiale) / 2f;
        matrice.postTranslate(decalageX, decalageY);
        echelle = echelleInitiale;
        invalidate();
    }
    // --- GESTION DU TOUCHER --- //
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        detecteurZoom.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                ancienX = event.getX();
                ancienY = event.getY();
                debutX = event.getX();
                debutY = event.getY();
                glissementHorizontal = false;
                pincementTermine = false;
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                pincementTermine = false;
                glissementHorizontal = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() == 1 && !detecteurZoom.isInProgress() && !pincementTermine) {
                    float dx = event.getX() - ancienX;
                    float dy = event.getY() - ancienY;
                    if (echelle > echelleInitiale) {
                        matrice.postTranslate(dx, dy);
                        invalidate();
                    } else {
                        float distanceX = event.getX() - debutX;
                        float distanceY = event.getY() - debutY;
                        if (Math.abs(distanceX) > 20f && Math.abs(distanceX) > Math.abs(distanceY)) {glissementHorizontal = true;}
                    }
                }
                ancienX = event.getX();
                ancienY = event.getY();
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                pincementTermine = true;
                glissementHorizontal = false;
                return true;
            case MotionEvent.ACTION_UP:
                float distanceX = event.getX() - debutX;
                float distanceY = event.getY() - debutY;
                if (!pincementTermine && !detecteurZoom.isInProgress() && Math.abs(distanceX) < 15f && Math.abs(distanceY) < 15f) {selectionnerCouleur(event.getX(), event.getY());}
                if (!pincementTermine && glissementHorizontal && echelle <= echelleInitiale && glissementListener != null) {
                    if (distanceX < -DISTANCE_GLISSEMENT) {glissementListener.imageSuivante();}
                    else if (distanceX > DISTANCE_GLISSEMENT) {glissementListener.imagePrecedente();}
                }
                pincementTermine = false;
                glissementHorizontal = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                pincementTermine = false;
                glissementHorizontal = false;
                return true;
        }
        return true;
    }
    // --- LIBERATION DES RESSOURCES --- //
    public void libererTuiles() {
        // Libérer l'image d'aperçu
        if (apercuImage != null) {
            apercuImage.recycle();
            apercuImage = null;
        }
        // Invalider les anciennes tâches de chargement
        generation++;
        // Vider le cache et les demandes en cours
        cacheTuiles.evictAll();
        tuilesEnCours.clear();
        // Fermer le décodeur sur le thread de travail
        executant.execute(new Runnable() {
                @Override
                public void run() {
                    if (decodeur != null) {
                        decodeur.recycle();
                        decodeur = null;
                    }
                }
            });
        // Réinitialiser les dimensions
        largeurImage = 0;
        hauteurImage = 0;
        filmGif = null;
        imageSvg = null;
        debutFilm = 0;
        invalidate();
    }
}

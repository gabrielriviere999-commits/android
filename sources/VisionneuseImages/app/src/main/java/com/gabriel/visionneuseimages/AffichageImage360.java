package com.gabriel.visionneuseimages;
import android.content.Context;
import android.net.Uri;
import android.app.ActivityManager;
import android.opengl.GLSurfaceView;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.Toast;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
/* Moteur 360 simplifie :
 * - un seul shader de projection inverse ;
 * - une seule texture source ;
 * - aucune tuile, aucune texture-array, aucune carte de tuiles ;
 * - compatible OpenGL ES 2.0 / Android ancien. */
public class AffichageImage360 extends GLSurfaceView {
    private static final String TAG = "AffichageImage360";
    private Moteur360 moteur;
    private ScaleGestureDetector detecteurZoom;
    private float ancienX, ancienY, debutX, debutY;
    private boolean zoomEnCours = false;
    private boolean pincementTermine = false;
    public interface CouleurSelectionneeListener {void couleurSelectionnee(int couleur);}
    private CouleurSelectionneeListener couleurListener;
    public void definirCouleurSelectionneeListener(CouleurSelectionneeListener listener) {couleurListener = listener;}
    public AffichageImage360(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        // ES 2.0 suffit : le nouveau moteur n'utilise plus les tableaux de textures ES 3.
        setEGLContextClientVersion(2);
        moteur = new Moteur360();
        setRenderer(moteur);
        setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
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
    /* Décode la photo hors du thread graphique.
     * La taille est limitée pour éviter de charger plusieurs centaines de Mo
     * Le GPU reçoit directement cette image, sans image
     * de base floue puis remplacement progressif par des tuiles. */
    public void charger(final Uri uri) {
        if (uri == null) return;
        new Thread(new Runnable() {
                @Override
                public void run() {
                    InputStream input = null;
                    try {
                        BitmapFactory.Options bornes = new BitmapFactory.Options();
                        bornes.inJustDecodeBounds = true;
                        input = getContext().getContentResolver().openInputStream(uri);
                        if (input == null) throw new Exception("Image inaccessible");
                        BitmapFactory.decodeStream(input, null, bornes);
                        input.close();
                        input = null;
                        int largeur = bornes.outWidth;
                        int hauteur = bornes.outHeight;
                        if (largeur <= 0 || hauteur <= 0) {throw new Exception("Format d'image non reconnu");}
                        int maxLargeur = 8192;
                        int maxHauteur = 4096;
                        int sample = 1;
                        while (largeur / (sample * 2) >= maxLargeur && hauteur / (sample * 2) >= maxHauteur) {sample *= 2;}
                        while (largeur / sample > maxLargeur || hauteur / sample > maxHauteur) {sample *= 2;}
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inSampleSize = sample;
                        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
                        options.inDither = false;
                        input = getContext().getContentResolver().openInputStream(uri);
                        if (input == null) throw new Exception("Impossible de lire l'image");
                        final Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
                        input.close();
                        input = null;
                        if (bitmap == null) throw new Exception("Décodage de l'image impossible");
                        queueEvent(new Runnable() {
                                @Override
                                public void run() {
                                    moteur.definirSource(bitmap);
                                    requestRender();
                                }
                            });
                    } catch (final Exception e) {
                        Log.e(TAG, "Chargement du panorama impossible", e);
                        post(new Runnable() {
                                @Override
                                public void run() {Toast.makeText(getContext(), "Erreur panorama 360° : " + e.getMessage(), Toast.LENGTH_LONG).show();}
                            });
                    } finally {
                        if (input != null) {
                            try { input.close(); } catch (Exception e) {}
                        }
                    }
                }
            }, "ChargementPhoto360").start();
    }
    public void reinitialiserVue() {
        queueEvent(new Runnable() {
                @Override
                public void run() {
                    moteur.reinitialiser();
                    requestRender();
                }
            });
    }
    public void modifierZoom(final float facteur) {
        queueEvent(new Runnable() {
                @Override
                public void run() {
                    moteur.modifierZoom(facteur);
                    requestRender();
                }
            });
    }
    public void deplacerVue(final float dx, final float dy) {
        queueEvent(new Runnable() {
                @Override
                public void run() {
                    moteur.deplacer(dx, dy);
                    requestRender();
                }
            });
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
    private void selectionnerCouleur(float x, float y) {
        if (couleurListener == null) return;
        int couleur = moteur.obtenirCouleur(x, y, getWidth(), getHeight());
        if (couleur != -1) couleurListener.couleurSelectionnee(couleur);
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
                zoomEnCours = false;
                pincementTermine = false;
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                zoomEnCours = true;
                pincementTermine = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() == 1 && !zoomEnCours && !pincementTermine) {
                    float dx = event.getX() - ancienX;
                    float dy = event.getY() - ancienY;
                    moteur.deplacer(dx, dy);
                    requestRender();
                }
                ancienX = event.getX();
                ancienY = event.getY();
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                pincementTermine = true;
                zoomEnCours = true;
                return true;
            case MotionEvent.ACTION_UP:
                if (!zoomEnCours && !pincementTermine) {
                    float dx = event.getX() - debutX;
                    float dy = event.getY() - debutY;
                    if (Math.abs(dx) < 10f && Math.abs(dy) < 10f) {selectionnerCouleur(event.getX(), event.getY());}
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
    private static class Moteur360 implements GLSurfaceView.Renderer {
        private static final float PI = 3.14159265358979323846f;
        private static final float LIMITE_PITCH = 1.55f;
        private final String VERTEX =
        "attribute vec2 aPosition;" +
        "varying vec2 vPosition;" +
        "void main() {" +
        "  vPosition = aPosition;" +
        "  gl_Position = vec4(aPosition, 0.0, 1.0);" +
        "}";
        /*
         * Même principe que le shader WebGL de la visionneuse JS :
         * reconstruction du rayon caméra, rotation yaw/pitch, puis
         * conversion longitude/latitude vers la photo équirectangulaire.
         */
        private final String FRAGMENT =
        "precision highp float;" +
        "varying vec2 vPosition;" +
        "uniform vec2 uResolution;" +
        "uniform sampler2D uTexture;" +
        "uniform float uYaw;" +
        "uniform float uPitch;" +
        "uniform float uFov;" +
        "const float PI = 3.14159265358979323846;" +
        "void main() {" +
        "  float aspect = uResolution.x / max(1.0, uResolution.y);" +
        "  float tf = tan(radians(uFov) * 0.5);" +
        "  vec3 ray = normalize(vec3(vPosition.x * aspect * tf," +
        "                            vPosition.y * tf, 1.0));" +
        "  float cp = cos(uPitch);" +
        "  float sp = sin(uPitch);" +
        "  float py = ray.y * cp - ray.z * sp;" +
        "  float pz = ray.y * sp + ray.z * cp;" +
        "  float cy = cos(uYaw);" +
        "  float sy = sin(uYaw);" +
        "  float wx = ray.x * cy + pz * sy;" +
        "  float wz = -ray.x * sy + pz * cy;" +
        "  float longitude = atan(wx, wz);" +
        "  float latitude = asin(clamp(py, -1.0, 1.0));" +
        "  float u = fract(longitude / (2.0 * PI) + 0.5);" +
        "  float v = clamp(0.5 - latitude / PI, 0.0, 1.0);" +
        "  gl_FragColor = texture2D(uTexture, vec2(u, v));" +
        "}";
        private int programme = 0;
        private int texture = 0;
        private int positionAttribut = -1;
        private int resolutionUniform = -1;
        private int textureUniform = -1;
        private int yawUniform = -1;
        private int pitchUniform = -1;
        private int fovUniform = -1;
        private FloatBuffer sommets;
        private final float[] coordonnees = {
            -1f, -1f,
            1f, -1f,
            -1f,  1f,
            1f,  1f
        };
        private Bitmap bitmapSource;
        private float angleHorizontal = 0f;
        private float angleVertical = 0f;
        private float champVision = 70f;
        private float largeurEcran = 1f;
        private float hauteurEcran = 1f;
        private boolean pixelArt = false;
        private boolean textureAEnvoyer = false;
        Moteur360() {
            ByteBuffer b = ByteBuffer.allocateDirect(coordonnees.length * 4);
            b.order(ByteOrder.nativeOrder());
            sommets = b.asFloatBuffer();
            sommets.put(coordonnees);
            sommets.position(0);
        }
        public void definirSource(Bitmap bitmap) {
            if (bitmap == null || bitmap.isRecycled()) return;
            if (bitmapSource != null && bitmapSource != bitmap && !bitmapSource.isRecycled()) {bitmapSource.recycle();}
            bitmapSource = bitmap;
            textureAEnvoyer = true;
            if (texture != 0) envoyerTexture();
        }
        public void definirPixelArt(boolean actif) {
            pixelArt = actif;
            appliquerFiltrage();
        }
        @Override
        public void onSurfaceCreated(
            javax.microedition.khronos.opengles.GL10 gl,
            javax.microedition.khronos.egl.EGLConfig config) {
            GLES20.glClearColor(0f, 0f, 0f, 1f);
            int vs = compilerShader(GLES20.GL_VERTEX_SHADER, VERTEX);
            int fs = compilerShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT);
            programme = GLES20.glCreateProgram();
            GLES20.glAttachShader(programme, vs);
            GLES20.glAttachShader(programme, fs);
            GLES20.glLinkProgram(programme);
            int[] status = new int[1];
            GLES20.glGetProgramiv(programme, GLES20.GL_LINK_STATUS, status, 0);
            if (status[0] == 0) {Log.e(TAG, "Liaison shader impossible : " + GLES20.glGetProgramInfoLog(programme));}
            positionAttribut = GLES20.glGetAttribLocation(programme, "aPosition");
            resolutionUniform = GLES20.glGetUniformLocation(programme, "uResolution");
            textureUniform = GLES20.glGetUniformLocation(programme, "uTexture");
            yawUniform = GLES20.glGetUniformLocation(programme, "uYaw");
            pitchUniform = GLES20.glGetUniformLocation(programme, "uPitch");
            fovUniform = GLES20.glGetUniformLocation(programme, "uFov");
            int[] ids = new int[1];
            GLES20.glGenTextures(1, ids, 0);
            texture = ids[0];
            GLES20.glUseProgram(programme);
            GLES20.glUniform1i(textureUniform, 0);
            if (bitmapSource != null && !bitmapSource.isRecycled()) {envoyerTexture();}
        }
        private int compilerShader(int type, String code) {
            int shader = GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader, code);
            GLES20.glCompileShader(shader);
            int[] status = new int[1];
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
            if (status[0] == 0) {Log.e(TAG, "Compilation shader impossible : " + GLES20.glGetShaderInfoLog(shader));}
            return shader;
        }
        private void envoyerTexture() {
            if (texture == 0 || bitmapSource == null || bitmapSource.isRecycled()) return;
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture);
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmapSource, 0);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            int filtre = pixelArt ? GLES20.GL_NEAREST : GLES20.GL_LINEAR;
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filtre);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filtre);
            // Mipmaps uniquement si la texture est de dimensions puissance de deux.
            int w = bitmapSource.getWidth();
            int h = bitmapSource.getHeight();
            boolean pot = (w & (w - 1)) == 0 && (h & (h - 1)) == 0;
            if (!pixelArt && pot) {
                GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR);
            }
            textureAEnvoyer = false;
            Log.i(TAG, "Texture 360 envoyée : " + w + "x" + h);
        }
        private void appliquerFiltrage() {
            if (texture == 0) return;
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture);
            int filtre = pixelArt ? GLES20.GL_NEAREST : GLES20.GL_LINEAR;
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filtre);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filtre);
        }
        @Override
        public void onSurfaceChanged(
            javax.microedition.khronos.opengles.GL10 gl,
            int largeur, int hauteur) {
            GLES20.glViewport(0, 0, largeur, hauteur);
            largeurEcran = Math.max(1, largeur);
            hauteurEcran = Math.max(1, hauteur);
        }
        @Override
        public void onDrawFrame(javax.microedition.khronos.opengles.GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
            if (textureAEnvoyer) envoyerTexture();
            if (texture == 0 || bitmapSource == null || bitmapSource.isRecycled()) return;
            GLES20.glUseProgram(programme);
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture);
            GLES20.glUniform1i(textureUniform, 0);
            GLES20.glUniform2f(resolutionUniform, largeurEcran, hauteurEcran);
            GLES20.glUniform1f(yawUniform, angleHorizontal);
            GLES20.glUniform1f(pitchUniform, angleVertical);
            GLES20.glUniform1f(fovUniform, champVision);
            sommets.position(0);
            GLES20.glEnableVertexAttribArray(positionAttribut);
            GLES20.glVertexAttribPointer(positionAttribut, 2, GLES20.GL_FLOAT, false, 0, sommets);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
            GLES20.glDisableVertexAttribArray(positionAttribut);
        }
        public void deplacer(float dx, float dy) {
            float sensibilite = 0.002f * (champVision / 70f);
            angleHorizontal -= dx * sensibilite;
            angleVertical -= dy * sensibilite;
            if (angleVertical > LIMITE_PITCH) angleVertical = LIMITE_PITCH;
            if (angleVertical < -LIMITE_PITCH) angleVertical = -LIMITE_PITCH;
        }
        public void modifierZoom(float facteur) {
            if (facteur <= 0f) return;
            champVision /= facteur;
            if (champVision < 5f) champVision = 5f;
            if (champVision > 100f) champVision = 100f;
        }
        public void reinitialiser() {
            angleHorizontal = 0f;
            angleVertical = 0f;
            champVision = 70f;
        }
        public int obtenirCouleur(float x, float y, int largeur, int hauteur) {
            if (bitmapSource == null || bitmapSource.isRecycled()
                || largeur <= 0 || hauteur <= 0) return -1;
            float nx = (x / largeur) * 2f - 1f;
            float ny = 1f - (y / hauteur) * 2f;
            float aspect = (float) largeur / (float) hauteur;
            float facteur = (float) Math.tan(Math.toRadians(champVision) * 0.5);
            float dx = nx * aspect * facteur;
            float dy = ny * facteur;
            float dz = 1f;
            float longueur = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= longueur;
            dy /= longueur;
            dz /= longueur;
            float cp = (float) Math.cos(angleVertical);
            float sp = (float) Math.sin(angleVertical);
            float py = dy * cp - dz * sp;
            float pz = dy * sp + dz * cp;
            float cy = (float) Math.cos(angleHorizontal);
            float sy = (float) Math.sin(angleHorizontal);
            float wx = dx * cy + pz * sy;
            float wz = -dx * sy + pz * cy;
            double longitude = Math.atan2(wx, wz);
            double latitude = Math.asin(Math.max(-1.0, Math.min(1.0, py)));
            double u = longitude / (2.0 * Math.PI) + 0.5;
            double v = 0.5 - latitude / Math.PI;
            int px = (int) (u * bitmapSource.getWidth());
            int pyx = (int) (v * bitmapSource.getHeight());
            px = px % bitmapSource.getWidth();
            if (px < 0) px += bitmapSource.getWidth();
            if (pyx < 0) pyx = 0;
            if (pyx >= bitmapSource.getHeight()) pyx = bitmapSource.getHeight() - 1;
            return bitmapSource.getPixel(px, pyx);
        }
    }
}

package com.gabriel.extracteurcouleurs;
import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.view.Display;
import android.view.WindowManager;
import android.util.DisplayMetrics;
import java.nio.ByteBuffer;
public class CaptureService extends Service {
    public interface CaptureListener {
        void onCapture(Bitmap bitmap);
    }
    private static CaptureListener listener;
    public static void setListener(CaptureListener l) {
        listener = l;
    }
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private Handler handler;
    private int largeur;
    private int hauteur;
    private int densite;
    private int essaisRestants = 0;
    private boolean captureFaite = false;
    private static final String CHANNEL_ID = "capture_couleurs";
    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        creerNotification();
    }
    private void creerNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Capture d'écran",
                NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager nm =
                (NotificationManager) getSystemService(
				Context.NOTIFICATION_SERVICE
			);
            nm.createNotificationChannel(channel);
        }
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }
        Notification notification = builder
            .setContentTitle("Extracteur de couleurs")
            .setContentText("Capture de l'écran...")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build();
        startForeground(1, notification);
    }
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        int resultat = intent.getIntExtra("resultat", 0);
        Intent donnees = intent.getParcelableExtra("donnees");
        if (donnees == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        final int codeResultat = resultat;
        final Intent donneesFinales = donnees;
        handler.postDelayed(new Runnable() {
				@Override
				public void run() {
					demarrerCapture(codeResultat, donneesFinales);
				}
			}, 700);
        return START_NOT_STICKY;
    }
    private void demarrerCapture(int resultat, Intent donnees) {
        MediaProjectionManager manager =
            (MediaProjectionManager) getSystemService(
			Context.MEDIA_PROJECTION_SERVICE
		);
        projection = manager.getMediaProjection(resultat, donnees);
        if (projection == null) {
            stopSelf();
            return;
        }
        projection.registerCallback(new MediaProjection.Callback() {
				@Override
				public void onStop() {
					arreterCapture();
				}
			}, handler);

        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm =
            (WindowManager) getSystemService(WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        display.getRealMetrics(metrics);
        largeur = metrics.widthPixels;
        hauteur = metrics.heightPixels;
        densite = metrics.densityDpi;

        imageReader = ImageReader.newInstance(
            largeur,
            hauteur,
            PixelFormat.RGBA_8888,
            5
        );

        virtualDisplay = projection.createVirtualDisplay(
            "CaptureCouleurs",
            largeur,
            hauteur,
            densite,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader.getSurface(),
            null,
            handler
        );

        // Après 1 seconde, on lit la DERNIÈRE image disponible,
        // puis on réessaie toutes les 500 ms jusqu'à 4 secondes.
        essaisRestants = 7;
        handler.postDelayed(lecturePeriodique, 1000);
    }

    private final Runnable lecturePeriodique = new Runnable() {
        @Override
        public void run() {
            if (captureFaite || imageReader == null) return;
            Image image = imageReader.acquireLatestImage();
            if (image == null) {
                essaisRestants--;
                if (essaisRestants > 0) {
                    handler.postDelayed(this, 500);
                } else {
                    // Rien reçu en 4 secondes : abandon propre
                    arreterCapture();
                }
                return;
            }
            captureFaite = true;
            try {
                Image.Plane plane = image.getPlanes()[0];
                ByteBuffer buffer = plane.getBuffer();
                int pixelStride = plane.getPixelStride();
                int rowStride = plane.getRowStride();
                int largeurImage = rowStride / pixelStride;
                Bitmap bitmap = Bitmap.createBitmap(
                    largeurImage,
                    hauteur,
                    Bitmap.Config.ARGB_8888
                );
                bitmap.copyPixelsFromBuffer(buffer);
                final Bitmap resultat = Bitmap.createBitmap(
                    bitmap,
                    0,
                    0,
                    largeur,
                    hauteur
                );
                bitmap.recycle();
                image.close();
                handler.post(new Runnable() {
						@Override
						public void run() {
							if (listener != null) {
								listener.onCapture(resultat);
							}
							Intent retour = new Intent(
								CaptureService.this,
								MainActivity.class
							);
							retour.addFlags(
								Intent.FLAG_ACTIVITY_NEW_TASK |
								Intent.FLAG_ACTIVITY_CLEAR_TOP |
								Intent.FLAG_ACTIVITY_SINGLE_TOP
							);
							startActivity(retour);
							arreterCapture();
						}
					});
            } catch (Exception e) {
                image.close();
                arreterCapture();
            }
        }
    };

    private void arreterCapture() {
        if (virtualDisplay != null) {
            virtualDisplay.release();
            virtualDisplay = null;
        }
        if (imageReader != null) {
            imageReader.close();
            imageReader = null;
        }
        if (projection != null) {
            projection.stop();
            projection = null;
        }
        captureFaite = false;
        essaisRestants = 0;
        handler.removeCallbacks(lecturePeriodique);
        stopForeground(true);
        stopSelf();
    }
    @Override
    public void onDestroy() {
        if (virtualDisplay != null) {
            virtualDisplay.release();
        }
        if (imageReader != null) {
            imageReader.close();
        }
        if (projection != null) {
            projection.stop();
        }
        super.onDestroy();
    }
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

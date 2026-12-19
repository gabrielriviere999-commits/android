package com.gabriel.clavierbluetooth;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
/* Pavé tactile : déplacement, défilement à deux doigts, clics et
 * double-tap-glisser (clic maintenu). Toute la gestion des boutons et
 * de l'envoi est déléguée à l'InputRouter. */
public class PavetactileView extends View {
    private final InputRouter router;
    private final Paint paint;
    private float pavX;
    private float pavY;
    private float pavDeuxY;
    private float pavDeuxX;
    private boolean pavDeplacement;
    private boolean pavDeuxDoigts;
    private long pavDernierTap = 0;
    private float pavDernierTapX;
    private float pavDernierTapY;
    private long pavDernierTapDeuxDoigts = 0;
    private float pavDernierTapDeuxX;
    private float pavDernierTapDeuxY;
    public PavetactileView(Context context, InputRouter router) {
        super(context);
        this.router = router;
        paint = new Paint();
        paint.setAntiAlias(true);
        setBackgroundColor(Color.rgb(55, 65, 75));
        setFocusable(true);
    }
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setColor(Color.WHITE);
        paint.setTextSize(UiHelper.dp(getContext(), 16));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("PAVÉ TACTILE", getWidth() / 2, getHeight() / 2 - UiHelper.dp(getContext(), 8), paint);
        paint.setTextSize(UiHelper.dp(getContext(), 12));
        canvas.drawText("Glisser : déplacer  |  2 doigts : défiler  |  Double-taper 1 ou 2 doigts puis glisser pour clic maintenu", getWidth() / 2,
                getHeight() / 2 + UiHelper.dp(getContext(), 18), paint);
        canvas.drawRect(1, 1, getWidth() - 1, getHeight() - 1, borderPaint());
    }
    private Paint borderPaint() {
        Paint p = new Paint();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(UiHelper.dp(getContext(), 2));
        p.setColor(Color.rgb(150, 170, 190));
        return p;
    }
    /* Le pavé tactile et les joysticks partagent le verrouillage du ScrollView. */
    private void bloquerDefilementParent(boolean bloquer) {
        router.setPaveActif(bloquer);
        boolean verrouiller = router.interactionTactileActive();
        UiHelper.bloquerDefilementParent(this, verrouiller);
    }
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int count = event.getPointerCount();
        /* Empêche le ScrollView de récupérer les gestes du pavé tactile. */
        if (action == MotionEvent.ACTION_DOWN ||
            action == MotionEvent.ACTION_POINTER_DOWN ||
            action == MotionEvent.ACTION_MOVE) {
            bloquerDefilementParent(true);
        }
        if (action == MotionEvent.ACTION_DOWN) {
            pavX = event.getX(0);
            pavY = event.getY(0);
            pavDeuxY = pavY;
            pavDeuxX = pavX;
            pavDeplacement = false;
            pavDeuxDoigts = false;
            long maintenant = event.getEventTime();
            long delaiDoubleTap = ViewConfiguration.getDoubleTapTimeout();
            float seuil = UiHelper.dp(getContext(), 40);
            float ddx = pavX - pavDernierTapX;
            float ddy = pavY - pavDernierTapY;
            if (pavDernierTap > 0 &&
                maintenant - pavDernierTap <= delaiDoubleTap &&
                ddx * ddx + ddy * ddy <= seuil * seuil) {
                /* Deuxième appui : maintenir le clic gauche pour le glisser. */
                router.setDoubleClicGlisse(true);
                pavDernierTap = 0;
                router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, 0);
            } else {router.setDoubleClicGlisse(false);}
            return true;
        }
        if (action == MotionEvent.ACTION_POINTER_DOWN) {
            if (count >= 2) {
                pavDeuxDoigts = true;
                pavDeuxX = (event.getX(0) + event.getX(1)) / 2;
                pavDeuxY = (event.getY(0) + event.getY(1)) / 2;
                // L'arrivée du deuxième doigt annule un éventuel geste gauche.
                if (router.getDoubleClicGlisse()) {
                    router.setDoubleClicGlisse(false);
                    router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, 0);
                }
                long maintenant = event.getEventTime();
                long delaiDoubleTap = ViewConfiguration.getDoubleTapTimeout();
                float seuil = UiHelper.dp(getContext(), 40);
                float ddx = pavDeuxX - pavDernierTapDeuxX;
                float ddy = pavDeuxY - pavDernierTapDeuxY;
                if (pavDernierTapDeuxDoigts > 0 &&
                    maintenant - pavDernierTapDeuxDoigts <= delaiDoubleTap &&
                    ddx * ddx + ddy * ddy <= seuil * seuil) {
                    router.setDoubleClicDroitGlisse(true);
                    pavDernierTapDeuxDoigts = 0;
                    router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, 0);
                }
            }
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (count >= 2) {
                float x = (event.getX(0) + event.getX(1)) / 2;
                float y = (event.getY(0) + event.getY(1)) / 2;
                float diffX = pavDeuxX - x;
                float diffY = pavDeuxY - y;
                if (router.getDoubleClicDroitGlisse()) {
                    int dx = Math.round(-diffX * 2.2f);
                    int dy = Math.round(-diffY * 2.2f);
                    if (dx != 0 || dy != 0) {
                        pavDeplacement = true;
                        router.envoyerSouris(router.pavBoutonsActifs(), dx, dy, 0);
                    }
                    pavDeuxX = x;
                    pavDeuxY = y;
                    return true;
                }
                float angle = (float) Math.toDegrees(
                    Math.atan2(Math.abs(diffY), Math.abs(diffX))
                );
                // Angle maximal pour reconnaître un mouvement horizontal
                float angleMax = 30f;
                int scrollX = 0;
                int scrollY = 0;
                if (angle < angleMax) {
                    // Défilement horizontal uniquement
                    scrollX = Math.round(diffX / UiHelper.dp(getContext(), 24));
                }
                else if (angle > (90f - angleMax)) {
                    // Défilement vertical uniquement
                    scrollY = Math.round(diffY / UiHelper.dp(getContext(), 24));
                }
                if (scrollX != 0 || scrollY != 0) {
                    pavDeplacement = true;
                    router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, scrollY, scrollX);
                }
                pavDeuxX = x;
                pavDeuxY = y;
                pavDeuxDoigts = true;
            } else if (!pavDeuxDoigts) {
                float x = event.getX(0);
                float y = event.getY(0);
                int dx = Math.round((x - pavX) * 2.2f);
                int dy = Math.round((y - pavY) * 2.2f);
                if (dx != 0 || dy != 0) {
                    pavDeplacement = true;
                    router.envoyerSouris(router.pavBoutonsActifs(), dx, dy, 0);
                }
                pavX = x;
                pavY = y;
            }
            return true;
        }
        if (action == MotionEvent.ACTION_POINTER_UP) {return true;}
        if (action == MotionEvent.ACTION_UP ||
            action == MotionEvent.ACTION_CANCEL) {
            if (action == MotionEvent.ACTION_UP &&
                !pavDeplacement && !router.getDoubleClicGlisse()) {
                if (pavDeuxDoigts) {
                    /* Deux doigts immobiles : clic droit et mémorisation. */
                    router.envoyerSouris(router.pavBoutonsActifs() | 2, 0, 0, 0);
                    router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, 0);
                    pavDernierTap = 0;
                    if (!router.getDoubleClicDroitGlisse()) {
                        pavDernierTapDeuxDoigts = event.getEventTime();
                        pavDernierTapDeuxX = pavDeuxX;
                        pavDernierTapDeuxY = pavDeuxY;
                    }
                } else {
                    /* Un doigt : clic gauche et mémorisation pour le double-tap. */
                    router.envoyerSouris(router.pavBoutonsActifs() | 1, 0, 0, 0);
                    router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, 0);
                    pavDernierTap = event.getEventTime();
                    pavDernierTapX = event.getX(0);
                    pavDernierTapY = event.getY(0);
                }
            } else if (action == MotionEvent.ACTION_UP &&
                       router.getDoubleClicGlisse()) {
                /* Fin du glisser après le deuxième appui. */
                pavDernierTap = 0;
            }
            router.setDoubleClicGlisse(false);
            if (router.getDoubleClicDroitGlisse()) {
                router.setDoubleClicDroitGlisse(false);
                pavDernierTapDeuxDoigts = 0;
            }
            pavDeuxDoigts = false;
            pavDeplacement = false;
            router.envoyerSouris(router.pavBoutonsActifs(), 0, 0, 0);
            bloquerDefilementParent(false);
            return true;
        }
        return true;
    }
}
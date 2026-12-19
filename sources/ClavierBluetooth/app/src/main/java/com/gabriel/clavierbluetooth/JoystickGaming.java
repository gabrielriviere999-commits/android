package com.gabriel.clavierbluetooth;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
/* Joystick de déplacement pour le mode GAMING. Les quatre touches
 * virtuelles sont séparées afin de permettre les diagonales (deux
 * touches HID simultanément). */
public class JoystickGaming extends View {
    private final InputRouter router;
    private final Paint peinture = new Paint(3);
    private float axeX;
    private float axeY;
    private float rayon;
    private float centreX;
    private float centreY;
    private final View toucheAvant;
    private final View toucheArriere;
    private final View toucheGauche;
    private final View toucheDroite;
    private final boolean utiliserFleches;
    /* Identifiant du doigt qui contrôle réellement ce joystick. */
    private int doigtActif = -1;
    /* Évite de compter deux fois les événements de relâchement. */
    private boolean joystickEnregistre = false;
    public JoystickGaming(Context context, InputRouter router, boolean fleches) {
        super(context);
        this.router = router;
        this.utiliserFleches = fleches;
        toucheAvant = new View(context);
        toucheArriere = new View(context);
        toucheGauche = new View(context);
        toucheDroite = new View(context);
        setFocusable(true);
    }
    /* Empêche le ScrollView parent de récupérer les mouvements tactiles du joystick. */
    private void bloquerDefilementParent(boolean bloquer) {
        boolean verrouiller = router.interactionTactileActive();
        UiHelper.bloquerDefilementParent(this, verrouiller);
    }
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int dp2 = UiHelper.dp(getContext(), 2);
        int dp19 = UiHelper.dp(getContext(), 19);
        int dp7 = UiHelper.dp(getContext(), 7);
        centreX = getWidth() / 2.0f;
        centreY = getHeight() / 2.0f;
        rayon = Math.min(getWidth(), getHeight()) * 0.43f;
        peinture.setStyle(Paint.Style.FILL);
        peinture.setColor(Color.rgb(48, 55, 65));
        canvas.drawCircle(centreX, centreY, rayon, peinture);
        peinture.setStyle(Paint.Style.STROKE);
        peinture.setStrokeWidth(dp2);
        peinture.setColor(Color.rgb(115, 145, 175));
        canvas.drawCircle(centreX, centreY, rayon, peinture);
        /* Repères directionnels. */
        peinture.setStyle(Paint.Style.FILL);
        peinture.setTextAlign(Paint.Align.CENTER);
        peinture.setTextSize(dp19);
        peinture.setColor(Color.rgb(175, 195, 215));
        String texteHaut = utiliserFleches ? "▲" : "Z/W";
        String texteBas = utiliserFleches ? "▼" : "S";
        String texteGauche = utiliserFleches ? "◀" : "Q/A";
        String texteDroite = utiliserFleches ? "▶" : "D";
        canvas.drawText(texteHaut, centreX, centreY - rayon * 0.55f, peinture);
        canvas.drawText(texteBas, centreX, centreY + rayon * 0.78f, peinture);
        canvas.drawText(texteGauche, centreX - rayon * 0.62f, centreY + dp7, peinture);
        canvas.drawText(texteDroite, centreX + rayon * 0.62f, centreY + dp7, peinture);
        float limite = rayon * 0.58f;
        float px = centreX + axeX * limite;
        float py = centreY + axeY * limite;
        peinture.setColor(Color.rgb(75, 135, 190));
        canvas.drawCircle(px, py, rayon * 0.34f, peinture);
        peinture.setStyle(Paint.Style.STROKE);
        peinture.setStrokeWidth(dp2);
        peinture.setColor(Color.rgb(180, 215, 245));
        canvas.drawCircle(px, py, rayon * 0.34f, peinture);
        peinture.setStyle(Paint.Style.FILL);
    }
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int index = event.getActionIndex();
        if (action == MotionEvent.ACTION_DOWN) {
            doigtActif = event.getPointerId(index);
            if (!joystickEnregistre) {
                joystickEnregistre = true;
                /* Le défilement reste bloqué tant qu'au moins un des deux joysticks est encore utilisé. */
                if (router.joystickAjoute()) {bloquerDefilementParent(true);}
            }
            actualiserPositionJoystick(event, index);
            return true;
        }
        /* Un autre doigt peut toucher ailleurs : il ne prend jamais le contrôle du joystick et ne doit pas le relâcher. */
        if (action == MotionEvent.ACTION_POINTER_DOWN) {
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (doigtActif != -1) {
                int indexActif = event.findPointerIndex(doigtActif);
                if (indexActif != -1) {actualiserPositionJoystick(event, indexActif);}
            }
            return true;
        }
        if (action == MotionEvent.ACTION_POINTER_UP) {
            if (event.getPointerId(index) == doigtActif) {relacherJoystick();}
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            relacherJoystick();
            return true;
        }
        return true;
    }
    private void actualiserPositionJoystick(MotionEvent event, int index) {
        float dx = event.getX(index) - centreX;
        float dy = event.getY(index) - centreY;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        float limite = rayon * 0.58f;
        if (limite <= 0) return;
        if (distance > limite && distance > 0) {
            dx = dx * limite / distance;
            dy = dy * limite / distance;
        }
        axeX = dx / limite;
        axeY = dy / limite;
        actualiserTouches();
        invalidate();
    }
    private void relacherJoystick() {
        doigtActif = -1;
        axeX = 0;
        axeY = 0;
        actualiserTouches();
        invalidate();
        if (joystickEnregistre) {
            joystickEnregistre = false;
            /* On ne réautorise le défilement qu'après le relâchement du dernier joystick actif. */
            if (router.joystickRetire()) {bloquerDefilementParent(false);}
        }
    }
    private void actualiserTouches() {
        router.relacherTouche(toucheAvant);
        router.relacherTouche(toucheArriere);
        router.relacherTouche(toucheGauche);
        router.relacherTouche(toucheDroite);
        // Touches vers le haut
        if (axeY < -0.30f) {router.enregistrerTouche(toucheAvant, new KeySpec(utiliserFleches ? 0x52 : 0x1A, 0));}
        // Touches vers le bas
        else if (axeY > 0.30f) {router.enregistrerTouche(toucheArriere, new KeySpec(utiliserFleches ? 0x51 : 0x16, 0));}
        // Touches vers la gauche
        if (axeX < -0.30f) {router.enregistrerTouche(toucheGauche, new KeySpec(utiliserFleches ? 0x50 : 0x04, 0));}
        // Touches vers la droite
        else if (axeX > 0.30f) {router.enregistrerTouche(toucheDroite, new KeySpec(utiliserFleches ? 0x4F : 0x07, 0));}
        router.envoyerRapportClavier();
    }
}
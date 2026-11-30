package com.gabriel.editeurtexte;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
public class JoystickView extends View {
    private Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float centreX, centreY;
    private float boutonX, boutonY;
    private float rayon;
    private float rayonBouton;
    private float directionX = 0;
    private float directionY = 0;
    public interface JoystickListener {void onMove(float x, float y);}
    private JoystickListener listener;
    public JoystickView(Context context, AttributeSet attrs) {super(context, attrs);}
    public void setJoystickListener(JoystickListener listener) {this.listener = listener;}
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        centreX = w / 2f;
        centreY = h / 2f;
        rayon = Math.min(w, h) * 0.45f;
        rayonBouton = rayon * 0.35f;
        boutonX = centreX;
        boutonY = centreY;
    }
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Cercle extérieur
        paint.setColor(Color.LTGRAY);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(centreX, centreY, rayon, paint);
        // Contour
        paint.setColor(Color.DKGRAY);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        canvas.drawCircle(centreX, centreY, rayon, paint);
        // Bouton central
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#4b87be"));
        canvas.drawCircle(boutonX, boutonY, rayonBouton, paint);
    }
    @Override
	public boolean onTouchEvent(MotionEvent event) {
		switch (event.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				// Empêcher les vues parentes d'intercepter le geste
				ViewParent parent = getParent();
				if (parent != null) {parent.requestDisallowInterceptTouchEvent(true);	}
				traiterPosition(event);
				return true;
			case MotionEvent.ACTION_MOVE:
				traiterPosition(event);
				return true;
			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_CANCEL:
				ViewParent p = getParent();
				if (p != null) {	p.requestDisallowInterceptTouchEvent(false);}
				boutonX = centreX;
				boutonY = centreY;
				directionX = 0;
				directionY = 0;
				if (listener != null) {listener.onMove(0, 0);}
				invalidate();
				return true;
		}
		return true;
	}
	private void traiterPosition(MotionEvent event) {
		// Coordonnées du doigt dans le repère du joystick
		float x = event.getX();
		float y = event.getY();
		float dx = x - centreX;
		float dy = y - centreY;
		float distance = (float) Math.sqrt(dx * dx + dy * dy);
		// Position visuelle limitée au cercle
		float facteur = 1;
		if (distance > rayon) {facteur = rayon / distance;}
		boutonX = centreX + dx * facteur;
		boutonY = centreY + dy * facteur;
		// Direction et vitesse
		directionX = Math.max(-1, Math.min(1, dx / rayon));
		directionY = Math.max(-1, Math.min(1, dy / rayon));
		if (listener != null) {
			listener.onMove(directionX, directionY);
		}
		invalidate();
	}
}

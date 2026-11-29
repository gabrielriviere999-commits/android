package com.gabriel.extracteurcouleurs;
import android.view.View;
import android.view.MotionEvent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Color;
import android.content.Context;
import android.util.AttributeSet;
public class ColorPickerView extends View {
    private Bitmap bitmap;
    private Paint paint = new Paint();
    private Paint loupePaint = new Paint();
    private Paint cadrePaint = new Paint();
    private float doigtX;
    private float doigtY;
    private boolean toucher = false;
    private float echelle = 1;
    private int couleur = Color.WHITE;
    public interface ColorListener {
        void onColorChanged(int color);
    }
    private ColorListener listener;
    public ColorPickerView(Context context) {
		super(context);
		initialiser();
	}
	public ColorPickerView(Context context, AttributeSet attrs) {
		super(context, attrs);
		initialiser();
	}
	private void initialiser() {
		paint.setFilterBitmap(false);
		loupePaint.setFilterBitmap(false);
		loupePaint.setAntiAlias(true);
		cadrePaint.setColor(Color.WHITE);
		cadrePaint.setStyle(Paint.Style.STROKE);
		cadrePaint.setStrokeWidth(3);
		cadrePaint.setAntiAlias(true);
	}
    public void setColorListener(ColorListener l) {
        listener = l;
    }
    public void setBitmap(Bitmap b) {
        bitmap = b;
        invalidate();
    }
    public int getSelectedColor() {
        return couleur;
    }
    private RectF getImageRect() {
        if (bitmap == null) return new RectF();
        float sx = (float) getWidth() / bitmap.getWidth();
        float sy = (float) getHeight() / bitmap.getHeight();
        echelle = Math.min(sx, sy);
        float w = bitmap.getWidth() * echelle;
        float h = bitmap.getHeight() * echelle;
        float x = (getWidth() - w) / 2;
        float y = (getHeight() - h) / 2;
        return new RectF(x, y, x + w, y + h);
    }
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (bitmap == null) return;
        RectF zone = getImageRect();
        canvas.drawBitmap(bitmap, null, zone, paint);
        if (toucher) {
            dessinerLoupe(canvas, zone);
        }
    }
    private void dessinerLoupe(Canvas canvas, RectF zone) {
        float x = doigtX;
        float y = doigtY;
        int px = (int) ((x - zone.left) / echelle);
        int py = (int) ((y - zone.top) / echelle);
        if (px < 0 || py < 0 ||
            px >= bitmap.getWidth() ||
            py >= bitmap.getHeight()) return;
        couleur = bitmap.getPixel(px, py);
        if (listener != null) {
            listener.onColorChanged(couleur);
        }
        int taille = 100;
		int largeur = Math.min(taille, bitmap.getWidth());
		int hauteur = Math.min(taille, bitmap.getHeight());
		int gauche = Math.max(0, Math.min(px - largeur / 2, bitmap.getWidth() - largeur));
		int haut = Math.max(0, Math.min(py - hauteur / 2, bitmap.getHeight() - hauteur));
		int droite = gauche + largeur;
		int bas = haut + hauteur;
		Rect source = new Rect(gauche, haut, droite, bas);
		float rayon = 65;
		float loupeX = x;
		float loupeY = y - 120;
		if (loupeY - rayon < 0) {
			loupeY = y + 120;
		}
		if (loupeX + rayon > getWidth()) {
			loupeX = getWidth() - rayon - 5;
		}
		if (loupeX - rayon < 0) {
			loupeX = rayon + 5;
		}
		RectF destination = new RectF(loupeX - rayon,	loupeY - rayon,	loupeX + rayon,	loupeY + rayon);
        // Position du pixel comme si la loupe restait centrée sur le doigt
		float repereX = destination.left + (px - gauche + 0.5f) * destination.width() / largeur;
		float repereY = destination.top  + (py - haut   + 0.5f) * destination.height() / hauteur;
        // On décale la loupe pour que la croix soit au centre du cercle
		destination.offset(loupeX - repereX, loupeY - repereY);
		repereX = loupeX;
		repereY = loupeY;
		int sauvegarde = canvas.save();
		android.graphics.Path chemin = new android.graphics.Path();
		chemin.addCircle(loupeX, loupeY, rayon, android.graphics.Path.Direction.CW);
		canvas.clipPath(chemin);
		canvas.drawBitmap(bitmap, source, destination, loupePaint);
		canvas.restoreToCount(sauvegarde);
		canvas.drawCircle(loupeX, loupeY, rayon, cadrePaint);
        // Réticule
		canvas.drawLine(repereX - 12, repereY, repereX + 12, repereY, cadrePaint);
		canvas.drawLine(repereX, repereY - 12,	repereX, repereY + 12, cadrePaint);
    }
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null) return false;
        if (event.getAction() == MotionEvent.ACTION_DOWN ||
            event.getAction() == MotionEvent.ACTION_MOVE) {
            doigtX = event.getX();
            doigtY = event.getY();
            toucher = true;
            invalidate();
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_UP ||
            event.getAction() == MotionEvent.ACTION_CANCEL) {
            toucher = false;
            invalidate();
            return true;
        }
        return true;
    }
}

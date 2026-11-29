package com.gabriel.extracteurtexte;
import android.view.View;
import android.view.MotionEvent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.graphics.Color;
import android.content.Context;
import android.util.AttributeSet;
public class TextSelectionView extends View {
    private Bitmap bitmap;
    private Paint imagePaint = new Paint();
    private Paint selectionPaint = new Paint();
    private float debutX;
    private float debutY;
    private float finX;
    private float finY;
    private boolean selectionActive = false;
    private RectF imageRect = new RectF();
    private float echelle = 1;
    public interface SelectionListener {
        void onSelection(Bitmap bitmap);
    }
    private SelectionListener listener;
    public TextSelectionView(Context context) {
        super(context);
        initialiser();
    }
    public TextSelectionView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initialiser();
    }
    private void initialiser() {
        imagePaint.setFilterBitmap(false);
        selectionPaint.setColor(Color.YELLOW);
        selectionPaint.setStyle(Paint.Style.STROKE);
        selectionPaint.setStrokeWidth(3);
        selectionPaint.setAntiAlias(true);
    }
    public void setSelectionListener(SelectionListener l) {
        listener = l;
    }
    public void setBitmap(Bitmap b) {
        bitmap = b;
        selectionActive = false;
        invalidate();
    }
    private void calculerImageRect() {
        if (bitmap == null) return;
        float sx = (float) getWidth() / bitmap.getWidth();
        float sy = (float) getHeight() / bitmap.getHeight();
        echelle = Math.min(sx, sy);
        float w = bitmap.getWidth() * echelle;
        float h = bitmap.getHeight() * echelle;
        float x = (getWidth() - w) / 2;
        float y = (getHeight() - h) / 2;
        imageRect.set(x, y, x + w, y + h);
    }
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (bitmap == null) return;
        calculerImageRect();
        canvas.drawBitmap(bitmap, null, imageRect, imagePaint);
        if (selectionActive) {
            RectF rectangle = getSelectionRect();
            Paint fond = new Paint();
            fond.setColor(0x3300FFFF);
            fond.setStyle(Paint.Style.FILL);
            canvas.drawRect(rectangle, fond);
            canvas.drawRect(rectangle, selectionPaint);
        }
    }
    private RectF getSelectionRect() {
        return new RectF(
            Math.min(debutX, finX),
            Math.min(debutY, finY),
            Math.max(debutX, finX),
            Math.max(debutY, finY)
        );
    }
    private float limiterX(float x) {
        return Math.max(imageRect.left,
						Math.min(x, imageRect.right));
    }
    private float limiterY(float y) {
        return Math.max(imageRect.top,
						Math.min(y, imageRect.bottom));
    }
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null) return false;
        calculerImageRect();
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                debutX = limiterX(event.getX());
                debutY = limiterY(event.getY());
                finX = debutX;
                finY = debutY;
                selectionActive = true;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                finX = limiterX(event.getX());
                finY = limiterY(event.getY());
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                finX = limiterX(event.getX());
                finY = limiterY(event.getY());
                selectionActive = false;
                extraireSelection();
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                selectionActive = false;
                invalidate();
                return true;
        }
        return true;
    }
    private void extraireSelection() {
        RectF zone = getSelectionRect();
        if (zone.width() < 4 || zone.height() < 4) {
            return;
        }
        int gauche = (int) Math.floor(
            (zone.left - imageRect.left) / echelle
        );
        int haut = (int) Math.floor(
            (zone.top - imageRect.top) / echelle
        );
        int droite = (int) Math.ceil(
            (zone.right - imageRect.left) / echelle
        );
        int bas = (int) Math.ceil(
            (zone.bottom - imageRect.top) / echelle
        );
        gauche = Math.max(0, gauche);
        haut = Math.max(0, haut);
        droite = Math.min(bitmap.getWidth(), droite);
        bas = Math.min(bitmap.getHeight(), bas);
        if (droite <= gauche || bas <= haut) return;
        Bitmap resultat = Bitmap.createBitmap(
            bitmap,
            gauche,
            haut,
            droite - gauche,
            bas - haut
        );
        if (listener != null) {
            listener.onSelection(resultat);
        }
    }
}

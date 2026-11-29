package com.gabriel.selecteurdecouleur;
import android.view.View;
import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
public class ColorPickerView extends View {
    public interface OnColorChangeListener {
        void onColorChanged(int color);
    }
    private Paint paint = new Paint(3);
    private float[] hsv = {0, 1, 1};
    private OnColorChangeListener listener;
    private int alpha = 255;
    private int idZone = -1;
    private int idTeinte = -1;
    private int idAlpha = -1;
    private boolean alphaEnabled = false;
    private float largeur;
    private float hauteur;
    private float zone;
    private float debutTeinte;
    private float debutAlpha;
    private float tailleBarre;
    public ColorPickerView(Context context) {
        super(context);
    }
    public void setOnColorChangeListener(OnColorChangeListener l) {
        listener = l;
    }
    public void setColor(int color) {
        Color.colorToHSV(color, hsv);
        alpha = Color.alpha(color);
        invalidate();
    }
	public void setAlphaEnabled(boolean enabled) {
		alphaEnabled = enabled;
		invalidate();
	}
    public int getColor() {
        return Color.HSVToColor(alpha, hsv);
    }
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        largeur = getWidth();
        hauteur = getHeight();
        tailleBarre = dp(24);
        debutAlpha = hauteur - tailleBarre;
        debutTeinte = debutAlpha - dp(10) - tailleBarre;
        zone = debutTeinte - dp(10);
        int[] couleurs = {
            Color.RED,
            Color.YELLOW,
            Color.GREEN,
            Color.CYAN,
            Color.BLUE,
            Color.MAGENTA,
            Color.RED
        };
        // Zone saturation / luminosité
        // 1. Couleur de base selon la teinte sélectionnée
		int base = Color.HSVToColor(new float[] {hsv[0], 1, 1});
		paint.setShader(null);
		paint.setColor(base);
		canvas.drawRect(0, 0, largeur, zone, paint);
        // 2. Dégradé blanc horizontal
		paint.setShader(new LinearGradient(0, 0, largeur, 0, Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP));
		canvas.drawRect(0, 0, largeur, zone, paint);
        // 3. Dégradé noir vertical
		paint.setShader(new LinearGradient(0, 0, 0, zone, Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP));
		canvas.drawRect(0, 0, largeur, zone, paint);
		paint.setShader(null);
        // Curseur saturation / luminosité
        float px = hsv[1] * largeur;
        float py = (1 - hsv[2]) * zone;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2));
        paint.setColor(Color.BLACK);
        canvas.drawCircle(px, py, dp(9), paint);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(px, py, dp(7), paint);
        paint.setStyle(Paint.Style.FILL);
        // Barre de teinte
        paint.setShader(new LinearGradient(0, debutTeinte, largeur, debutTeinte, couleurs, null, Shader.TileMode.CLAMP));
        canvas.drawRect( 0, debutTeinte, largeur, debutTeinte + tailleBarre, paint);
        paint.setShader(null);
        // Curseur de teinte
        float tx = hsv[0] / 360f * largeur;
        paint.setColor(Color.BLACK);
        canvas.drawRect(tx - dp(3), debutTeinte, tx + dp(3), debutTeinte + tailleBarre, paint);
        paint.setColor(Color.WHITE);
        canvas.drawRect(tx - dp(1), debutTeinte, tx + dp(1), debutTeinte + tailleBarre, paint);
        // Damier de transparence
        int carre = dp(8);
        paint.setColor(Color.WHITE);
        for (int x = 0; x < largeur; x += carre) {
            for (int y = (int)debutAlpha;
                 y < debutAlpha + tailleBarre;
			y += carre) {
                if (((x / carre) + (y / carre)) % 2 == 0) {
                    paint.setColor(Color.WHITE);
                } else {
                    paint.setColor(Color.LTGRAY);
                }
                canvas.drawRect(
                    x, y,
                    x + carre, y + carre,
                    paint
                );
            }
        }
        // Dégradé alpha
        int rgb = Color.rgb(
            Color.red(getColor()),
            Color.green(getColor()),
            Color.blue(getColor())
        );
        paint.setShader(new LinearGradient(
							0, debutAlpha, largeur, debutAlpha,
							new int[] {
								Color.argb(0,
										   Color.red(rgb),
										   Color.green(rgb),
										   Color.blue(rgb)),
								rgb
							},
							null,
							Shader.TileMode.CLAMP
						));
        canvas.drawRect(0, debutAlpha, largeur, debutAlpha + tailleBarre, paint);
        paint.setShader(null);
        // Curseur alpha
        float ax = alpha / 255f * largeur;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(3));
        paint.setColor(Color.BLACK);
        canvas.drawRect(ax - dp(3), debutAlpha, ax + dp(3), debutAlpha + tailleBarre, paint);
        paint.setColor(Color.WHITE);
        canvas.drawRect(ax - dp(1), debutAlpha, ax + dp(1), debutAlpha + tailleBarre, paint);
        paint.setStyle(Paint.Style.FILL);
        if (!alphaEnabled) {
            paint.setColor(Color.argb(110, 200, 200, 200));
            canvas.drawRect(0, debutAlpha, largeur, debutAlpha + tailleBarre, paint);
        }
    }
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            attribuerDoigt(event, 0);
            modifierCouleurs(event);
            return true;
        }
        if (action == MotionEvent.ACTION_POINTER_DOWN) {
            int index = event.getActionIndex();
            attribuerDoigt(event, index);
            modifierCouleurs(event);
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            modifierCouleurs(event);
            return true;
        }
        if (action == MotionEvent.ACTION_POINTER_UP) {
            int id = event.getPointerId(event.getActionIndex());
            if (id == idZone) idZone = -1;
            if (id == idTeinte) idTeinte = -1;
            if (id == idAlpha) idAlpha = -1;
            return true;
        }
        if (action == MotionEvent.ACTION_UP ||
            action == MotionEvent.ACTION_CANCEL) {
            idZone = -1;
            idTeinte = -1;
            idAlpha = -1;
            getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        return true;
    }
    private void attribuerDoigt(MotionEvent event, int index) {
        float y = event.getY(index);
        int id = event.getPointerId(index);
        if (y < zone) {
            idZone = id;
        } else if (y < debutAlpha) {
            idTeinte = id;
        } else if (alphaEnabled) {
            idAlpha = id;
        }
    }
    private void modifierCouleurs(MotionEvent event) {
        boolean change = false;
        if (idZone != -1) {
            int i = event.findPointerIndex(idZone);
            if (i >= 0) {
                hsv[1] = Math.max(0,
								  Math.min(1, event.getX(i) / largeur));
                hsv[2] = 1 - Math.max(0,
									  Math.min(1, event.getY(i) / zone));
                change = true;
            }
        }
        if (idTeinte != -1) {
            int i = event.findPointerIndex(idTeinte);
            if (i >= 0) {
                hsv[0] = Math.max(0,
								  Math.min(360, event.getX(i) / largeur * 360));
                change = true;
            }
        }
        if (idAlpha != -1 && alphaEnabled) {
            int i = event.findPointerIndex(idAlpha);
            if (i >= 0) {
                alpha = Math.round(
                    Math.max(0,
							 Math.min(1, event.getX(i) / largeur)) * 255
                );
                change = true;
            }
        }
        if (change) {
            invalidate();
            if (listener != null) {
                listener.onColorChanged(getColor());
            }
        }
    }
    private int dp(float n) {
        return (int)(
            n * getResources().getDisplayMetrics().density + 0.5f
			);
    }
}

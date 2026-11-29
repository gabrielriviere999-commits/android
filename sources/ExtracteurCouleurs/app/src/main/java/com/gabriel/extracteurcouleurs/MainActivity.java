package com.gabriel.extracteurcouleurs;
import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.PopupMenu;
import java.util.Locale;
public class MainActivity extends Activity {
    private static final int DEMANDE_CAPTURE = 100;
    private MediaProjectionManager projectionManager;
    private ColorPickerView colorPicker;
    private TextView texteHex;
    private View apercuCouleur;
    private int derniereCouleur = Color.WHITE;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        colorPicker = (ColorPickerView)
            findViewById(R.id.colorPicker);
        texteHex = (TextView)
            findViewById(R.id.texteHex);
        apercuCouleur = findViewById(R.id.apercuCouleur);
        projectionManager = (MediaProjectionManager)
            getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        colorPicker.setColorListener(
            new ColorPickerView.ColorListener() {
                @Override
                public void onColorChanged(int color) {
                    afficherCouleur(color);
                }
            }
        );
        findViewById(R.id.boutonMenu).setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    afficherMenu(v);
                }
            }
        );
        CaptureService.setListener(
            new CaptureService.CaptureListener() {
                @Override
                public void onCapture(Bitmap bitmap) {
                    colorPicker.setBitmap(bitmap);
                }
            }
        );
        demanderCapture();
    }
    private void demanderCapture() {
        Intent intent =
            projectionManager.createScreenCaptureIntent();
        startActivityForResult(intent, DEMANDE_CAPTURE);
    }
    private void afficherCouleur(int color) {
        derniereCouleur = color;
        String hex = String.format(
            Locale.US,
            "#%06x",
            color & 0xFFFFFF
        );
        texteHex.setText(hex);
        apercuCouleur.setBackgroundColor(color);
    }
    private void afficherMenu(View v) {
        PopupMenu menu = new PopupMenu(this, v);
        menu.getMenu().add("Copier HEX");
        menu.getMenu().add("Copier RGB");
        menu.getMenu().add("Copier HSL");
        menu.getMenu().add("Copier HSV");
        menu.setOnMenuItemClickListener(
            new PopupMenu.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(
                    android.view.MenuItem item) {
                    String choix = item.getTitle().toString();
                    String resultat = "";
                    if (choix.equals("Copier HEX")) {
                        resultat = String.format(
                            Locale.US,
                            "#%06x",
                            derniereCouleur & 0xFFFFFF
                        );
                    } else if (choix.equals("Copier RGB")) {
                        resultat = String.format(
                            Locale.US,
                            "rgb(%d, %d, %d)",
                            Color.red(derniereCouleur),
                            Color.green(derniereCouleur),
                            Color.blue(derniereCouleur)
                        );
                    } else {
                        float[] hsv = new float[3];
                        Color.colorToHSV(
                            derniereCouleur,
                            hsv
                        );
                        if (choix.equals("Copier HSV")) {
                            resultat = String.format(
                                Locale.US,
                                "hsv(%.0f, %.0f%%, %.0f%%)",
                                hsv[0],
                                hsv[1] * 100,
                                hsv[2] * 100
                            );
                        } else {
                            float[] hsl = hsvVersHsl(hsv);
                            resultat = String.format(
                                Locale.US,
                                "hsl(%.0f, %.0f%%, %.0f%%)",
                                hsl[0],
                                hsl[1] * 100,
                                hsl[2] * 100
                            );
                        }
                    }
                    android.content.ClipboardManager clipboard =
                        (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                    android.content.ClipData clip =
                        android.content.ClipData.newPlainText(
						"Couleur",
						resultat
					);
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(
                        MainActivity.this,
                        "Copié : " + resultat,
                        Toast.LENGTH_SHORT
                    ).show();
                    return true;
                }
            }
        );
        menu.show();
    }
    private float[] hsvVersHsl(float[] hsv) {
        float h = hsv[0];
        float s = hsv[1];
        float v = hsv[2];
        float l = v * (1 - s / 2);
        float sl;
        if (l == 0 || l == 1) {
            sl = 0;
        } else {
            sl = (v - l) / Math.min(l, 1 - l);
        }
        return new float[] { h, sl, l };
    }
    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == DEMANDE_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                Intent service = new Intent(
                    MainActivity.this,
                    CaptureService.class
                );
                service.putExtra("resultat", resultCode);
                service.putExtra("donnees", data);
                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(service);
                } else {
                    startService(service);
                }
                moveTaskToBack(true);
            } else {
                Toast.makeText(
                    this,
                    "Capture annulée",
                    Toast.LENGTH_SHORT
                ).show();
            }
        }
    }
    @Override
    protected void onDestroy() {
        CaptureService.setListener(null);
        super.onDestroy();
    }
}

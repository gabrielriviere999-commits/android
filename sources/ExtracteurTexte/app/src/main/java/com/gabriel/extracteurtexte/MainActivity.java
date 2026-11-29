package com.gabriel.extracteurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.os.Bundle;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.graphics.Bitmap;
import android.os.Build;
import android.view.View;
import android.widget.ScrollView;
import android.widget.EditText;
import android.widget.Toast;
import android.content.ClipboardManager;
import android.content.ClipData;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
public class MainActivity extends Activity {
    private static final int DEMANDE_CAPTURE = 100;
    private MediaProjectionManager projectionManager;
    private TextSelectionView textSelection;
    private ProgressDialog progression;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        textSelection = (TextSelectionView)
            findViewById(R.id.textSelection);
        projectionManager = (MediaProjectionManager)
            getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        textSelection.setSelectionListener(
            new TextSelectionView.SelectionListener() {
                @Override
                public void onSelection(Bitmap bitmap) {
                    lancerOCR(bitmap);
                }
            }
        );
        CaptureService.setListener(
            new CaptureService.CaptureListener() {
                @Override
                public void onCapture(Bitmap bitmap) {
                    textSelection.setBitmap(bitmap);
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
    private void lancerOCR(final Bitmap bitmap) {
        progression = new ProgressDialog(this);
        progression.setMessage("Reconnaissance du texte...");
        progression.setCancelable(false);
        progression.show();
        new Thread(new Runnable() {
				@Override
				public void run() {
					String resultat = "";
					TessBaseAPI tess = null;
					try {
						File dossier = new File(
							getFilesDir(),
							"tesseract/tessdata"
						);
						if (!dossier.exists()) {
							dossier.mkdirs();
						}
						File fichier = new File(
							dossier,
							"fra.traineddata"
						);
						if (!fichier.exists()) {
							copierLangue(fichier);
						}
						tess = new TessBaseAPI();
						String chemin = dossier.getParentFile()
							.getAbsolutePath() + File.separator;
						if (!tess.init(chemin, "fra")) {
							throw new Exception(
								"Impossible d'initialiser Tesseract."
							);
						}
						tess.setImage(bitmap);
						resultat = tess.getUTF8Text();
					} catch (Exception e) {
						resultat = "Erreur OCR : " + e.getMessage();
					} finally {
						if (tess != null) {
							tess.end();
						}
						bitmap.recycle();
					}
					final String texte = resultat;
					runOnUiThread(new Runnable() {
							@Override
							public void run() {
								if (progression != null &&
									progression.isShowing()) {
									progression.dismiss();
								}
								afficherResultat(texte);
							}
						});
				}
			}).start();
    }
    private void copierLangue(File destination)
	throws Exception {
        InputStream input = getAssets().open(
            "tessdata/fra.traineddata"
        );
        FileOutputStream output =
            new FileOutputStream(destination);
        byte[] buffer = new byte[8192];
        int longueur;
        while ((longueur = input.read(buffer)) != -1) {
            output.write(buffer, 0, longueur);
        }
        output.close();
        input.close();
    }
    private void afficherResultat(final String texte) {
		final EditText champ = new EditText(this);
		champ.setText(texte);
		champ.setTextSize(16);
		champ.setGravity(android.view.Gravity.TOP | android.view.Gravity.LEFT);
		champ.setMinLines(5);
		ScrollView scrollView = new ScrollView(this);
		scrollView.setFillViewport(true);
		scrollView.setVerticalScrollBarEnabled(true);
		scrollView.setScrollbarFadingEnabled(false);
		scrollView.addView(champ);
		AlertDialog dialogue = new AlertDialog.Builder(this)
			.setTitle("Texte reconnu")
			.setView(scrollView)
			.setPositiveButton("Copier", null)
			.setNegativeButton("Fermer", null)
			.create();
		dialogue.show();
		dialogue.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String resultat = champ.getText().toString();
					ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
					clipboard.setPrimaryClip(ClipData.newPlainText("Texte OCR", resultat));
					Toast.makeText(MainActivity.this, "Texte copié", Toast.LENGTH_SHORT).show();
				}
			});
	}
    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        );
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

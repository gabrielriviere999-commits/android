package com.gabriel.visionneuseimages;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.net.Uri;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class AfficheurPdf extends WebView {

    private final Activity activity;

    @SuppressLint("SetJavaScriptEnabled")
    public AfficheurPdf(Activity activity) {
        super(activity);

        this.activity = activity;

        WebSettings reglages = getSettings();

        reglages.setJavaScriptEnabled(true);
        reglages.setAllowFileAccess(true);
        reglages.setAllowContentAccess(true);
        reglages.setAllowFileAccessFromFileURLs(true);
        reglages.setAllowUniversalAccessFromFileURLs(true);

        reglages.setBuiltInZoomControls(true);
        reglages.setDisplayZoomControls(false);
        reglages.setSupportZoom(true);

        setWebChromeClient(new WebChromeClient());
        setWebViewClient(new WebViewClient());
    }

    /**
     * Ouvre directement le fichier physique si possible.
     * Pour les URI content://, utilise une copie temporaire.
     */
    public void charger(Uri uri) {

        if (uri == null) {
            return;
        }

        try {

            String cheminPdf;

            if ("file".equalsIgnoreCase(uri.getScheme())) {

                // Ouverture directe du fichier physique.
                File fichier = new File(uri.getPath());

                if (!fichier.exists() || !fichier.canRead()) {
                    throw new Exception("Fichier PDF inaccessible.");
                }

                cheminPdf = uri.toString();

            } else {

                // Pour content://, copie temporaire nécessaire.
                File dossier = new File(activity.getCacheDir(), "pdfjs");

                if (!dossier.exists()) {
                    dossier.mkdirs();
                }

                File copie = new File(dossier, "pdf_temp.pdf");

                InputStream entree = null;
                FileOutputStream sortie = null;

                try {

                    entree = activity.getContentResolver().openInputStream(uri);

                    if (entree == null) {
                        throw new Exception("Impossible d'ouvrir le PDF.");
                    }

                    sortie = new FileOutputStream(copie);

                    byte[] tampon = new byte[65536];
                    int lu;

                    while ((lu = entree.read(tampon)) != -1) {
                        sortie.write(tampon, 0, lu);
                    }

                    sortie.flush();

                } finally {

                    if (entree != null) {
                        entree.close();
                    }

                    if (sortie != null) {
                        sortie.close();
                    }
                }

                cheminPdf = Uri.fromFile(copie).toString();
            }

            String adresse =
                "file:///android_asset/pdfjs/web/viewer.html?file="
                + Uri.encode(cheminPdf);

            loadUrl(adresse);

        } catch (Exception e) {

            Toast.makeText(
                activity,
                "Impossible d'ouvrir le PDF : " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }
}

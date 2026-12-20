package com.gabriel.visionneuseimages;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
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
    private File fichierOriginal;
    private File fichierTemporaire;
    private FileOutputStream sortiePdf;
    /* Code de requête pour le sélecteur d'images. */
    private static final int CODE_CHOIX_IMAGE = 1001;
    /* Callback du WebView pour les <input type="file">. */
    private ValueCallback<Uri[]> callbackChoixFichier;
    @SuppressLint("SetJavaScriptEnabled")
    public AfficheurPdf(final Activity activity) {
        super(activity);
        this.activity = activity;
        WebSettings reglages = getSettings();
        reglages.setJavaScriptEnabled(true);
        reglages.setAllowFileAccess(true);
        reglages.setAllowContentAccess(true);
        reglages.setAllowFileAccessFromFileURLs(true);
        reglages.setAllowUniversalAccessFromFileURLs(true);
        reglages.setBuiltInZoomControls(false);
        reglages.setDisplayZoomControls(false);
        reglages.setSupportZoom(false);
        /* Sans ce client, cliquer sur « Ajouter une image » dans PDF.js
         * (un <input type="file"> HTML) ne déclenche rien. */
        setWebChromeClient(new WebChromeClient() {
                @Override
                public boolean onShowFileChooser(WebView vue, ValueCallback<Uri[]> callback, FileChooserParams params) {
                    /* Annule un éventuel choix précédent non terminé. */
                    if (callbackChoixFichier != null) {callbackChoixFichier.onReceiveValue(null);}
                    callbackChoixFichier = callback;
                    try {
                        Intent intention = new Intent(Intent.ACTION_GET_CONTENT);
                        intention.addCategory(Intent.CATEGORY_OPENABLE);
                        intention.setType("image/*");
                        /* Accepte plusieurs images si la page le demande. */
                        if (params != null && params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                            intention.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                        }
                        activity.startActivityForResult(Intent.createChooser(intention, "Choisir une image"), CODE_CHOIX_IMAGE);
                        return true;
                    } catch (ActivityNotFoundException e) {
                        callbackChoixFichier = null;
                        return false;
                    }
                }
            });
        setWebViewClient(new WebViewClient());
        if (Build.VERSION.SDK_INT >= 17) {
            addJavascriptInterface(new InterfacePdf(), "AndroidPdf");
        }
    }
    /* À appeler depuis onActivityResult() de l'activité :
     *     @Override
     *     protected void onActivityResult(int requestCode, int resultCode, Intent data) {
     *         super.onActivityResult(requestCode, resultCode, data);
     *         afficheurPdf.onActivityResult(requestCode, resultCode, data);
     *     }
     */
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != CODE_CHOIX_IMAGE) {return;}
        if (callbackChoixFichier == null) {return;}
        Uri[] resultat = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
        callbackChoixFichier.onReceiveValue(resultat);
        callbackChoixFichier = null;
    }
    /* Ouvre directement le fichier physique si possible.
     * Pour les URI content://, utilise une copie temporaire. */
    public void charger(Uri uri) {
        if (uri == null) {return;}
        try {
            String cheminPdf;
            // Réinitialiser le fichier de destination.
            fichierOriginal = null;
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                // Ouverture directe du fichier physique.
                File fichier = new File(uri.getPath());
                if (!fichier.exists() || !fichier.canRead()) {throw new Exception("Fichier PDF inaccessible.");}
                fichierOriginal = fichier;
                cheminPdf = uri.toString();
            } else {
                // Pour content://, copie temporaire nécessaire.
                File dossier = new File(activity.getCacheDir(), "pdfjs");
                if (!dossier.exists() && !dossier.mkdirs()) {throw new Exception("Impossible de créer le dossier temporaire.");}
                File copie = new File(dossier, "pdf_temp.pdf");
                InputStream entree = null;
                FileOutputStream sortie = null;
                try {
                    entree = activity.getContentResolver().openInputStream(uri);
                    if (entree == null) {throw new Exception("Impossible d'ouvrir le PDF.");}
                    sortie = new FileOutputStream(copie);
                    byte[] tampon = new byte[65536];
                    int lu;
                    while ((lu = entree.read(tampon)) != -1) {sortie.write(tampon, 0, lu);}
                    sortie.flush();
                } finally {
                    if (entree != null) {entree.close();}
                    if (sortie != null) {sortie.close();}
                }
                cheminPdf = Uri.fromFile(copie).toString();
            }
            String adresse = "file:///android_asset/pdfjs/web/viewer.html?file=" + Uri.encode(cheminPdf);
            loadUrl(adresse);
        } catch (Exception e) {
            Toast.makeText(activity, "Impossible d'ouvrir le PDF : " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    /* Interface entre PDF.js et Java. */
    private class InterfacePdf {
        @JavascriptInterface
        public boolean beginSave(int taille) {
            try {
                if (Build.VERSION.SDK_INT < 17 || fichierOriginal == null || !fichierOriginal.exists() || !fichierOriginal.canWrite() ||
                    taille <= 0) {
                    return false;
                }
                File dossier = fichierOriginal.getParentFile();
                if (dossier == null || !dossier.canWrite()) {return false;}
                fichierTemporaire = new File(dossier, fichierOriginal.getName() + ".temp");
                fermerSortie();
                if (fichierTemporaire.exists()) {fichierTemporaire.delete();}
                sortiePdf = new FileOutputStream(fichierTemporaire);
                return true;
            } catch (Exception e) {
                fermerSortie();
                return false;
            }
        }
        @JavascriptInterface
        public boolean writeChunk(String donnees) {
            try {
                if (sortiePdf == null || donnees == null) {return false;}
                byte[] bloc = Base64.decode(donnees, Base64.DEFAULT);
                sortiePdf.write(bloc);
                return true;
            } catch (Exception e) {return false;}
        }
        @JavascriptInterface
        public boolean finishSave() {
            try {
                fermerSortie();
                if (fichierTemporaire == null || !fichierTemporaire.exists() || fichierTemporaire.length() == 0) {
                    return false;
                }
                // Remplacer le fichier original par le nouveau PDF.
                if (!fichierOriginal.delete()) {return false;}
                if (!fichierTemporaire.renameTo(fichierOriginal)) {return false;}
                activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(activity, "PDF enregistré avec succès.", Toast.LENGTH_LONG).show();
                        }
                    });
                return true;
            } catch (Exception e) {return false;}
        }
        @JavascriptInterface
        public void cancelSave() {
            fermerSortie();
            if (fichierTemporaire != null && fichierTemporaire.exists()) {fichierTemporaire.delete();}
        }
        private void fermerSortie() {
            try {
                if (sortiePdf != null) {
                    sortiePdf.flush();
                    sortiePdf.close();
                }
            } catch (Exception e) {}
            sortiePdf = null;
        }
    }
}

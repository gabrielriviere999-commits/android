package com.gabriel.visionneuseimages;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.graphics.Point;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
/* Affiche toutes les pages d'un PDF dans une vue défilable verticale.
 * Les pages sont rendues avec PdfRenderer (API 21+) sur un thread d'arrière-plan.
 * Pour les URI content:// non ouvrables directement, le fichier est copié dans le cache. */
public class AfficheurPdf extends ScrollView {
    private final Activity activity;
    private final LinearLayout listePages;
    private final TextView messageChargement;
    private final ExecutorService executant = Executors.newSingleThreadExecutor();
    private Uri uriChargee = null;
    public AfficheurPdf(Activity activity) {
        super(activity);
        this.activity = activity;
        setBackgroundColor(Color.DKGRAY);
        listePages = new LinearLayout(activity);
        listePages.setOrientation(LinearLayout.VERTICAL);
        int marge = (int) (8 * activity.getResources().getDisplayMetrics().density);
        listePages.setPadding(marge, marge, marge, marge);
        listePages.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        addView(listePages, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        messageChargement = new TextView(activity);
        messageChargement.setText("Chargement du PDF…");
        messageChargement.setTextColor(Color.WHITE);
        messageChargement.setPadding(0, marge * 4, 0, 0);
        listePages.addView(messageChargement);
    }
    public void charger(Uri uri) {
        if (uri == null) {return;}
        uriChargee = uri;
        listePages.removeAllViews();
        messageChargement.setText("Chargement du PDF…");
        listePages.addView(messageChargement);
        executant.execute(new Runnable() {
                @Override
                public void run() {rendrePages(AfficheurPdf.this.uriChargee);}
            });
    }
    private void rendrePages(Uri uri) {
        ParcelFileDescriptor descripteur = null;
        PdfRenderer renderer = null;
        try {
            descripteur = ouvrirDescripteur(uri);
            if (descripteur == null) {throw new Exception("Fichier inaccessible");}
            renderer = new PdfRenderer(descripteur);
            final int largeurEcran = activity.getResources().getDisplayMetrics().widthPixels;
            final int nbPages = renderer.getPageCount();
            // Largeur de rendu : deux fois la largeur de l'écran pour rester net au zoom.
            final int largeurCible = Math.max(512, largeurEcran * 2);
            for (int i = 0; i < nbPages; i++) {
                if (uriChargee != uri) {return;}
                PdfRenderer.Page page = renderer.openPage(i);
                Bitmap bitmap = rendrePage(page, largeurCible);
                page.close();
                if (bitmap == null) {continue;}
                final int position = i + 1;
                final Bitmap bitmapFinal = bitmap;
                activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {ajouterPage(bitmapFinal, position, nbPages);}
                    });
            }
            activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {listePages.removeView(messageChargement);}
                });
        } catch (final Exception e) {
            activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        messageChargement.setText("Impossible de lire ce PDF : " + e.getMessage());
                        Toast.makeText(activity, "Erreur PDF : " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
        } finally {
            if (renderer != null) {renderer.close();}
            if (descripteur != null) {
                try {descripteur.close();}
                catch (Exception e) {}
            }
        }
    }
    private Bitmap rendrePage(PdfRenderer.Page page, int largeurCible) {
        double echelle = (double) largeurCible / page.getWidth();
        int largeur = largeurCible;
        int hauteur = (int) (page.getHeight() * echelle);
        // Limite mémoire de sécurité.
        while ((long) largeur * hauteur > 24_000_000L) {
            largeur /= 2;
            hauteur /= 2;
        }
        Bitmap bitmap = Bitmap.createBitmap(largeur, hauteur, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);
        Canvas canevas = new Canvas(bitmap);
        canevas.scale((float) largeur / page.getWidth(), (float) hauteur / page.getHeight());
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        return bitmap;
    }
    private void ajouterPage(Bitmap bitmap, int numero, int total) {
        ImageView vue = new ImageView(activity);
        vue.setImageBitmap(bitmap);
        vue.setBackgroundColor(Color.WHITE);
        vue.setAdjustViewBounds(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        int marge = (int) (6 * activity.getResources().getDisplayMetrics().density);
        params.setMargins(0, marge, 0, marge);
        listePages.addView(vue, params);
    }
    /** Ouvre le fichier : directement pour file://, sinon via une copie dans le cache. */
    private ParcelFileDescriptor ouvrirDescripteur(Uri uri) throws Exception {
        // Cas simple : un vrai fichier sur le disque.
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            File fichier = new File(uri.getPath());
            if (fichier.exists()) {return ParcelFileDescriptor.open(fichier, ParcelFileDescriptor.MODE_READ_ONLY);}
        }
        // Fallback : copie dans le cache puis ouverture locale.
        File copie = new File(activity.getCacheDir(), "pdf_temp_" + System.currentTimeMillis() + ".pdf");
        InputStream entree = null;
        FileOutputStream sortie = null;
        try {
            entree = activity.getContentResolver().openInputStream(uri);
            if (entree == null) {return null;}
            sortie = new FileOutputStream(copie);
            byte[] tampon = new byte[65536];
            int lu;
            while ((lu = entree.read(tampon)) > 0) {sortie.write(tampon, 0, lu);}
            sortie.flush();
        } finally {
            if (entree != null) {try {entree.close();} catch (Exception e) {}}
            if (sortie != null) {try {sortie.close();} catch (Exception e) {}}
        }
        return ParcelFileDescriptor.open(copie, ParcelFileDescriptor.MODE_READ_ONLY);
    }
}

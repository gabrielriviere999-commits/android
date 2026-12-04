package com.gabriel.visionneuseimages;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Locale;
public class PartageFichiersProvider extends ContentProvider {
    // Création d'une URI content:// à partir d'un fichier
    public static Uri obtenirUri(File fichier, String packageName) {
        return new Uri.Builder()
            .scheme("content")
            .authority(packageName + ".partage")
            .appendPath("fichier")
            .appendPath(fichier.getAbsolutePath())
            .build();
    }
    private File obtenirFichier(Uri uri) throws FileNotFoundException {
        if (uri.getPathSegments().size() != 2) {throw new FileNotFoundException("URI invalide");}
        String chemin = uri.getPathSegments().get(1);
        File fichier = new File(chemin);
        try {
            String cheminCanonique = fichier.getCanonicalPath();
            // Autoriser uniquement les fichiers du stockage externe.
            if (!cheminCanonique.startsWith("/storage/")) {throw new FileNotFoundException("Chemin non autorisé");}
            fichier = new File(cheminCanonique);
        } catch (IOException e) {throw new FileNotFoundException("Chemin invalide");}
        if (!fichier.exists() || !fichier.isFile() || !fichier.canRead()) {throw new FileNotFoundException("Fichier inaccessible");}
        return fichier;
    }
    @Override
    public boolean onCreate() {return true;}
    @Override
    public String getType(Uri uri) {
        try {
            File fichier = obtenirFichier(uri);
            String nom = fichier.getName();
            int position = nom.lastIndexOf(".");
            if (position >= 0) {
                String extension = nom.substring(position + 1).toLowerCase(Locale.ROOT);
                String type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
                if (type != null) {return type;}
            }
        } catch (Exception e) {return "*/*";}
        return "*/*";
    }
    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        try {
            File fichier = obtenirFichier(uri);
            String[] colonnes = {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE, "_data"};
            MatrixCursor curseur = new MatrixCursor(colonnes);
            curseur.addRow(new Object[] {fichier.getName(), fichier.length(), fichier.getAbsolutePath()});
            return curseur;
        } catch (Exception e) {return null;}
    }
    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode)
    throws FileNotFoundException {
        File fichier = obtenirFichier(uri);
        int modeFichier;
        switch (mode) {
            case "r":
                modeFichier = ParcelFileDescriptor.MODE_READ_ONLY;
                break;
            case "w":
            case "wt":
                modeFichier = ParcelFileDescriptor.MODE_WRITE_ONLY | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE;
                break;
            case "wa":
                modeFichier = ParcelFileDescriptor.MODE_WRITE_ONLY | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_APPEND;
                break;
            case "rw":
                modeFichier = ParcelFileDescriptor.MODE_READ_WRITE | ParcelFileDescriptor.MODE_CREATE;
                break;
            case "rwt":
                modeFichier = ParcelFileDescriptor.MODE_READ_WRITE | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE;
                break;
            default:
                throw new FileNotFoundException("Mode non autorisé : " + mode);
        }
        return ParcelFileDescriptor.open(fichier, modeFichier);
    }
    @Override
    public Uri insert(Uri uri, ContentValues values) {throw new UnsupportedOperationException();}
    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {throw new UnsupportedOperationException();}
    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {throw new UnsupportedOperationException();}
}

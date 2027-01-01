package com.gabriel.visionneuseimages;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.ClipData;
import android.content.ActivityNotFoundException;
import android.content.ContentUris;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.BitmapFactory;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Button;
import android.widget.LinearLayout;
import java.io.File;
import java.io.InputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.BufferedInputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Calendar;
import java.util.Date;
import java.util.ArrayList;
import java.text.SimpleDateFormat;
public class ActionsImage {
    public interface ActionsListener {
        void imageRenommee(Uri ancienneUri, Uri nouvelleUri);
        void imageSupprimee(Uri uri);
    }
    private Activity activity;
    private ActionsListener listener;
    private static final String PREF_SAF = "SafPrefs";
    private static final String CLE_TREE_URI = "tree_sd_uri";
    private Uri uriDocumentSaf(File fichier) {
        if (Build.VERSION.SDK_INT < 21 || fichier == null) return null;
        try {
            String chemin = fichier.getCanonicalPath();
            java.util.List<android.content.UriPermission> permissions = activity.getContentResolver().getPersistedUriPermissions();
            for (android.content.UriPermission permission : permissions) {
                if (!permission.isWritePermission()) continue;
                try {
                    Uri arbre = permission.getUri();
                    String id = DocumentsContract.getTreeDocumentId(arbre);
                    int separateur = id.indexOf(':');
                    if (separateur < 0) continue;
                    String volume = id.substring(0, separateur);
                    String sousDossier = id.substring(separateur + 1);
                    String racine = "/storage/" + volume;
                    File[] externes = activity.getExternalFilesDirs(null);
                    if (externes != null) {
                        for (File externe : externes) {
                            if (externe == null) continue;
                            String cheminExterne = externe.getCanonicalPath();
                            int position = cheminExterne.indexOf("/Android/");
                            if (position < 0) continue;
                            String candidat = cheminExterne.substring(0, position);
                            if (candidat.endsWith("/" + volume)) {
                                racine = candidat;
                                break;
                            }
                        }
                    }
                    racine = new File(racine).getCanonicalPath();
                    if (!chemin.startsWith(racine + "/")) continue;
                    String relatif = chemin.substring(racine.length() + 1);
                    if (sousDossier.length() > 0) {
                        if (!relatif.equals(sousDossier) &&
                            !relatif.startsWith(sousDossier + "/")) {
                            continue;
                        }
                    }
                    return DocumentsContract.buildDocumentUriUsingTree(arbre, volume + ":" + relatif);
                } catch (Exception ignored) {
                    // Essayer l'autorisation SAF suivante.
                }
            }
        } catch (Exception e) {android.util.Log.e("ActionsImage", "Erreur SAF", e);}
        return null;
    }
    // --- COMPATIBILITÉ SAF --- //
    // Renommage classique puis SAF.
    private Uri renommerCompatible(File ancien, File nouveau) {
        Uri uri = uriDocumentSaf(ancien);
        if (uri == null) return null;
        try {
            return DocumentsContract.renameDocument(activity.getContentResolver(), uri, nouveau.getName());
        } catch (Exception e) {
            return null;
        }
    }
    // Suppression classique puis SAF.
    private boolean supprimerCompatible(File fichier) {
        if (fichier.delete()) {return true;}
        Uri uri = uriDocumentSaf(fichier);
        if (uri == null) return false;
        try {
            return DocumentsContract.deleteDocument(activity.getContentResolver(), uri);
        } catch (Exception e) {
            return false;
        }
    }
    public ActionsImage(Activity activity, ActionsListener listener) {
        this.activity = activity;
        this.listener = listener;
    }
    // --- MENU PRINCIPAL --- //
    public void afficherMenu(View ancre, final Uri uri) {
        if (uri == null) {
            Toast.makeText(activity, "Aucune image sélectionnée", Toast.LENGTH_SHORT).show();
            return;
        }
        PopupMenu menu = new PopupMenu(activity, ancre);
        menu.getMenu().add("Renommer");
        menu.getMenu().add("Supprimer");
        menu.getMenu().add("Montrer sur la carte");
        menu.getMenu().add("Informations");
        menu.getMenu().add("Ouvrir avec");
        menu.getMenu().add("Partager");
        menu.setOnMenuItemClickListener(
            new PopupMenu.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    String action = item.getTitle().toString();
                    if ("Renommer".equals(action)) {renommerImage(uri);}
                    else if ("Supprimer".equals(action)) {confirmerSuppression(uri);}
                    else if ("Montrer sur la carte".equals(action)) {montrerSurCarte(uri);}
                    else if ("Informations".equals(action)) {afficherInformations(uri);}
                    else if ("Ouvrir avec".equals(action)) {ouvrirAvec(uri);}
                    else if ("Partager".equals(action)) {partager(uri);}
                    return true;
                }
            }
        );
        menu.show();
    }
    // --- NOM DU FICHIER --- //
    private String obtenirNom(Uri uri) {
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            String chemin = uri.getPath();
            if (chemin != null) {return new File(chemin).getName();}
        }
        Cursor curseur = null;
        try {
            curseur = activity.getContentResolver().query(uri, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null);
            if (curseur != null && curseur.moveToFirst()) {
                int index = curseur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String nom = curseur.getString(index);
                    if (nom != null) {return nom;}
                }
            }
        } catch (Exception e) {
        } finally {
            if (curseur != null) {curseur.close();}
        }
        String nom = uri.getLastPathSegment();
        if (nom == null || nom.length() == 0) {nom = "Image";}
        return nom;
    }
    // --- RENOMMER --- //
    private void renommerImage(final Uri uri) {
        final String ancienNom = obtenirNom(uri);
        final EditText champ = new EditText(activity);
        champ.setSingleLine(true);
        champ.setText(ancienNom);
        champ.setSelection(0, ancienNom.lastIndexOf(".") > 0 ? ancienNom.lastIndexOf(".") : ancienNom.length());
        new AlertDialog.Builder(activity)
            .setTitle("Renommer l'image")
            .setView(champ)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Renommer",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(
                    android.content.DialogInterface dialog,
                    int which) {
                    String nouveauNom = champ.getText().toString().trim();
                    if (nouveauNom.length() == 0) {
                        Toast.makeText(activity, "Nom invalide", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (nouveauNom.contains("/") || nouveauNom.contains("\\")) {
                        Toast.makeText(activity, "Le nom ne doit pas contenir de / ou \\", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    // Conserver l'extension si elle a été oubliée.
                    int point = ancienNom.lastIndexOf(".");
                    if (point > 0 &&
                        nouveauNom.lastIndexOf(".") < 0) {
                        nouveauNom += ancienNom.substring(point);
                    }
                    effectuerRenommage(uri, nouveauNom);
                }
            }
        )
            .show();
    }
    private void effectuerRenommage(Uri uri, String nouveauNom) {
        Uri nouvelleUri = null;
        try {
            // Fichier classique : file://
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                String chemin = uri.getPath();
                if (chemin == null) {throw new Exception("Chemin introuvable");}
                File ancienFichier = new File(chemin);
                File nouveauFichier = new File(ancienFichier.getParentFile(), nouveauNom);
                boolean changementCasse = ancienFichier.getName().equalsIgnoreCase(nouveauNom) && !ancienFichier.getName().equals(nouveauNom);
                if (nouveauFichier.exists() && !changementCasse) {throw new Exception("Un fichier porte déjà ce nom");}
                boolean resultat;
                if (changementCasse) {
                    File temporaire = new File(ancienFichier.getParentFile(), "temp_renommage_" + System.nanoTime());
                    resultat = ancienFichier.renameTo(temporaire);
                    if (resultat) {
                        resultat = temporaire.renameTo(nouveauFichier);
                        if (!resultat) {temporaire.renameTo(ancienFichier);}
                    }
                } else {resultat = ancienFichier.renameTo(nouveauFichier);}
                if (resultat) {
                    nouvelleUri = Uri.fromFile(nouveauFichier);
                } else {
                    nouvelleUri = renommerCompatible(
                        ancienFichier,
                        nouveauFichier
                    );
                    if (nouvelleUri == null) {
                        throw new Exception("Renommage impossible");
                    }
                }
            } else if ("content".equalsIgnoreCase(uri.getScheme())) {
                // Document SAF.
                if (Build.VERSION.SDK_INT >= 21 &&
                    DocumentsContract.isDocumentUri(activity, uri)) {
                    nouvelleUri = DocumentsContract.renameDocument(activity.getContentResolver(), uri, nouveauNom);
                    if (nouvelleUri == null) {throw new Exception("Le fournisseur a refusé le renommage");}
                } else {throw new Exception("Cette image ne permet pas le renommage. " + "Ouvre-la depuis l'explorateur de fichiers.");}
            }
            else {throw new Exception("Type d'image non pris en charge");}
            Toast.makeText(activity, "Image renommée", Toast.LENGTH_SHORT).show();
            if (listener != null) {listener.imageRenommee(uri, nouvelleUri);}
        } catch (Exception e) {afficherErreur("Renommage impossible", e);}
    }
    // --- SUPPRIMER --- //
    private void confirmerSuppression(final Uri uri) {
        new AlertDialog.Builder(activity)
            .setTitle("Supprimer l'image")
            .setMessage("Veux-tu vraiment supprimer \"" + obtenirNom(uri) + "\" ?")
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Supprimer",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(
                    android.content.DialogInterface dialog,
                    int which) {
                    supprimerImage(uri);
                }
            }
        )
            .show();
    }
    private void supprimerImage(Uri uri) {
        try {
            boolean supprime = false;
            // Fichier classique.
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                String chemin = uri.getPath();
                if (chemin != null) {
                    File fichier = new File(chemin);
                    supprime = fichier.exists() && supprimerCompatible(fichier);
                }
            } else if ("content".equalsIgnoreCase(uri.getScheme())) {
                ContentResolver resolver = activity.getContentResolver();
                // Document SAF.
                if (Build.VERSION.SDK_INT >= 19 &&
                    DocumentsContract.isDocumentUri(activity, uri)) {
                    supprime = DocumentsContract.deleteDocument(resolver, uri);
                } else {
                    // Certains fournisseurs autorisent directement delete().
                    int resultat = resolver.delete(uri, null, null);
                    supprime = resultat > 0;
                }
            }
            if (!supprime) {throw new Exception("Suppression refusée ou fichier inaccessible");}
            Toast.makeText(activity, "Image supprimée", Toast.LENGTH_SHORT).show();
            if (listener != null) {listener.imageSupprimee(uri);}
        } catch (Exception e) {afficherErreur("Suppression impossible", e);}
    }
    // --- POSITION GPS ET CARTES --- //
    private void modifierPositionGps(final Uri uri) {
        String latitudeExistante = "";
        String longitudeExistante = "";
        // Lire les coordonnées GPS déjà présentes dans le fichier.
        try {
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                String chemin = uri.getPath();
                if (chemin != null) {
                    ExifInterface exif = new ExifInterface(chemin);
                    float[] coordonnees = new float[2];
                    if (exif.getLatLong(coordonnees)) {
                        latitudeExistante = String.valueOf(coordonnees[0]);
                        longitudeExistante = String.valueOf(coordonnees[1]);
                    }
                }
            }
        } catch (Exception e) {
            // Si la lecture échoue, laisser les champs vides.
        }
        final EditText champLatitude = new EditText(activity);
        champLatitude.setSingleLine(true);
        champLatitude.setHint("Latitude");
        champLatitude.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        champLatitude.setText(latitudeExistante);
        final EditText champLongitude = new EditText(activity);
        champLongitude.setSingleLine(true);
        champLongitude.setHint("Longitude");
        champLongitude.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        champLongitude.setText(longitudeExistante);
        LinearLayout panneau = new LinearLayout(activity);
        panneau.setOrientation(LinearLayout.VERTICAL);
        int marge = (int) (20 * activity.getResources().getDisplayMetrics().density);
        panneau.setPadding(marge, marge, marge, 0);
        panneau.addView(champLatitude);
        panneau.addView(champLongitude);
        new AlertDialog.Builder(activity)
            .setTitle("Modifier la position GPS")
            .setView(panneau)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(
                    android.content.DialogInterface dialogue,
                    int lequel) {
                    try {
                        double latitude = Double.parseDouble(champLatitude.getText().toString().trim().replace(',', '.'));
                        double longitude = Double.parseDouble(champLongitude.getText().toString().trim().replace(',', '.'));
                        if (latitude < -90 || latitude > 90 ||
                            longitude < -180 || longitude > 180) {
                            throw new Exception("Coordonnées GPS hors limites.");
                        }
                        if (!"file".equalsIgnoreCase(uri.getScheme())) {throw new Exception("L'écriture GPS est actuellement disponible uniquement pour les fichiers file://.");}
                        String chemin = uri.getPath();
                        if (chemin == null) {throw new Exception("Chemin du fichier introuvable.");}
                        ExifInterface exif = new ExifInterface(chemin);
                        exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, convertirEnDMS(latitude));
                        exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, latitude >= 0 ? "N" : "S");
                        exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, convertirEnDMS(longitude));
                        exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, longitude >= 0 ? "E" : "W");
                        exif.saveAttributes();
                        Toast.makeText(activity, "Position GPS enregistrée", Toast.LENGTH_LONG).show();
                    } catch (Exception e) {afficherErreur("Modification GPS impossible", e);}
                }
            })
            .show();
    }
    private String convertirEnDMS(double coordonnee) {
        double valeur = Math.abs(coordonnee);
        int degres = (int) valeur;
        double minutesCompletes = (valeur - degres) * 60.0;
        int minutes = (int) minutesCompletes;
        double secondes = (minutesCompletes - minutes) * 60.0;
        return degres + "/1," + minutes + "/1," + Math.round(secondes * 10000) + "/10000";
    }
    private void montrerSurCarte(Uri uri) {
        if (Build.VERSION.SDK_INT < 24) {
            Toast.makeText(activity, "Lecture GPS EXIF non disponible sur cette version Android", Toast.LENGTH_LONG).show();
            return;
        }
        InputStream input = null;
        try {
            input = activity.getContentResolver().openInputStream(uri);
            if (input == null) {throw new Exception("Image inaccessible");}
            ExifInterface exif = new ExifInterface(input);
            float[] coordonnees = new float[2];
            if (!exif.getLatLong(coordonnees)) {
                Toast.makeText(activity, "Cette image ne contient pas de coordonnées GPS", Toast.LENGTH_LONG).show();
                return;
            }
            double latitude = coordonnees[0];
            double longitude = coordonnees[1];
            Uri position = Uri.parse("geo:" + latitude + "," + longitude + "?q=" + latitude + "," + longitude);
            Intent intent = new Intent(Intent.ACTION_VIEW, position);
            activity.startActivity(Intent.createChooser(intent, "Ouvrir avec"));
        } catch (Exception e) {afficherErreur("Impossible de lire la position GPS", e);}
        finally {
            if (input != null) {
                try {input.close();}
                catch (Exception e) {}
            }
        }
    }
    // --- DÉTERMINER LE TYPE DU FICHIER ---
    private String obtenirTypeMime(Uri uri) {
        String type = activity.getContentResolver().getType(uri);
        if (type != null) {return type;}
        String nom = obtenirNom(uri).toLowerCase(Locale.getDefault());
        if (estUneVideo(uri)) {return "video/*";}
        if (nom.endsWith(".png")) return "image/png";
        if (nom.endsWith(".jpg") || nom.endsWith(".jpeg")) return "image/jpeg";
        if (nom.endsWith(".gif")) return "image/gif";
        if (nom.endsWith(".webp")) return "image/webp";
        if (nom.endsWith(".bmp")) return "image/bmp";
        if (nom.endsWith(".heic")) return "image/heic";
        return "*/*";
    }
    // --- OUVRIR AVEC ---
    private Uri obtenirUriPartage(Uri uri) {
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            File fichier = new File(uri.getPath());
            Uri uriMediaStore = chercherUriMediaStore(fichier);
            if (uriMediaStore != null) {return uriMediaStore;}
            return PartageFichiersProvider.obtenirUri(fichier, activity.getPackageName());
        }
        return uri;
    }
    private Uri chercherUriMediaStore(File fichier) {
        String chemin = fichier.getAbsolutePath();
        Uri[] collections = {MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaStore.Video.Media.EXTERNAL_CONTENT_URI};
        for (int i = 0; i < collections.length; i++) {
            Cursor curseur = null;
            try { curseur = activity.getContentResolver().query(collections[i], new String[] { MediaStore.MediaColumns._ID }, MediaStore.MediaColumns.DATA + "=?", new String[] { chemin }, null);
                if (curseur != null && curseur.moveToFirst()) {
                    long id = curseur.getLong(0);
                    return ContentUris.withAppendedId(collections[i], id);
                }
            } catch (Exception e) {
            } finally {
                if (curseur != null) {curseur.close();}
            }
        }
        return null;
    }
    private void ouvrirAvec(Uri uri) {
        try {
            Uri uriPartage = obtenirUriPartage(uri);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uriPartage, obtenirTypeMime(uri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            intent.setClipData(ClipData.newUri(activity.getContentResolver(), "Fichier", uriPartage));
            activity.startActivity(Intent.createChooser(intent, "Ouvrir avec"));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity, "Aucune application compatible trouvée.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {afficherErreur("Impossible d'ouvrir le fichier", e);}
    }
    // --- PARTAGER ---
    private void partager(Uri uri) {
        try {
            Uri uriPartage = obtenirUriPartage(uri);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(obtenirTypeMime(uri));
            intent.putExtra(Intent.EXTRA_STREAM, uriPartage);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            intent.setClipData(ClipData.newUri(activity.getContentResolver(), "Fichier", uriPartage));
            activity.startActivity(Intent.createChooser(intent, "Partager le fichier"));
        } catch (ActivityNotFoundException e) {Toast.makeText(activity, "Aucune application de partage disponible.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {afficherErreur("Impossible de partager le fichier", e);}
    }
    // --- DÉTECTION DES VIDÉOS --- //
    private boolean estUneVideo(Uri uri) {
        if (uri == null) return false;
        String type = activity.getContentResolver().getType(uri);
        if (type != null && type.startsWith("video/")) {
            return true;
        }
        String nom = obtenirNom(uri).toLowerCase(Locale.getDefault());
        return nom.endsWith(".mp4")
            || nom.endsWith(".3gp")
            || nom.endsWith(".mkv")
            || nom.endsWith(".webm")
            || nom.endsWith(".avi")
            || nom.endsWith(".mov")
            || nom.endsWith(".m4v")
            || nom.endsWith(".mpeg")
            || nom.endsWith(".mpg")
            || nom.endsWith(".ts");
    }
    // --- INFORMATIONS VIDÉO --- //
    private void ajouterInformationsVideo(StringBuilder infos, Uri uri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(activity, uri);
            String largeurStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            String hauteurStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
            String rotationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
            String dureeStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String debitStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
            String date = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE);
            // Dimensions
            if (largeurStr != null && hauteurStr != null) {
                int largeur = Integer.parseInt(largeurStr);
                int hauteur = Integer.parseInt(hauteurStr);
                int rotation = 0;
                if (rotationStr != null) {rotation = Integer.parseInt(rotationStr);}
                // Tenir compte de la rotation de la vidéo.
                if (rotation == 90 || rotation == 270) {
                    int temporaire = largeur;
                    largeur = hauteur;
                    hauteur = temporaire;
                }
                infos.append("Dimensions : ")
                    .append(largeur)
                    .append(" x ")
                    .append(hauteur)
                    .append(" pixels\n");
                infos.append("Résolution : ");
                if (hauteur >= 2160) {infos.append("4K");}
                else if (hauteur >= 1440) {infos.append("2K / QHD");}
                else if (hauteur >= 1080) {infos.append("Full HD");}
                else if (hauteur >= 720) {infos.append("HD");}
                else {infos.append("Standard");}
                infos.append("\n");
            } else {infos.append("Dimensions : Indisponibles\n");}
            // Durée
            if (dureeStr != null) {
                long duree = Long.parseLong(dureeStr) / 1000;
                long heures = duree / 3600;
                long minutes = (duree % 3600) / 60;
                long secondes = duree % 60;
                infos.append("Durée : ");
                if (heures > 0) {infos.append(String.format(Locale.getDefault(), "%02d:%02d:%02d", heures, minutes, secondes));}
                else {infos.append(String.format(Locale.getDefault(), "%02d:%02d", minutes, secondes));}
                infos.append("\n");
            }
            // Débit
            if (debitStr != null) {
                long debit = Long.parseLong(debitStr);
                infos.append("Débit : ").append(formaterDebit(debit)).append("\n");
            }
            // Rotation
            if (rotationStr != null) {
                infos.append("Rotation : ").append(rotationStr).append("°\n");
            }
            // Date d'enregistrement
            if (date != null && date.length() > 0) {
                infos.append("Date : ").append(date).append("\n");
            }
        } catch (Exception e) {
            infos.append("\nINFORMATIONS VIDÉO\n\n");
            infos.append("Métadonnées vidéo indisponibles\n");
        } finally {
            try {retriever.release();}
            catch (Exception e) {}
        }
    }
    // --- FORMATAGE DU DÉBIT --- //
    private String formaterDebit(long debit) {
        if (debit >= 1000000) {return String.format(Locale.getDefault(), "%.2f Mbit/s", debit / 1000000.0);}
        return String.format(Locale.getDefault(), "%.0f kbit/s", debit / 1000.0);
    }
    // --- INFORMATIONS ET METADONNEES --- //
    private String obtenirCheminPhysique(Uri uri) {
        if (uri == null) return "Indisponible";
        // Cas file://
        if ("file".equalsIgnoreCase(uri.getScheme())) {return uri.getPath();}
        // Cas content://
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            Cursor curseur = null;
            try {
                curseur = activity.getContentResolver().query(uri, new String[] { MediaStore.MediaColumns.DATA }, null, null, null);
                if (curseur != null && curseur.moveToFirst()) {
                    int index = curseur.getColumnIndex(MediaStore.MediaColumns.DATA);
                    if (index >= 0 && !curseur.isNull(index)) {
                        String chemin = curseur.getString(index);
                        if (chemin != null && chemin.length() > 0) {return chemin;}
                    }
                }
            } catch (Exception e) {
            } finally {
                if (curseur != null) {curseur.close();}
            }
        }
        return "Chemin physique non accessible";
    }
    // Récupérer la description depuis les métadonnées du fichier.
    private String obtenirDescription(Uri uri) {return DescriptionsMetadonnees.lire(activity, uri);}
    private boolean enregistrerDescription(Uri uri, String description) {return DescriptionsMetadonnees.ecrire(activity, uri, description);}
    private void modifierDescription(final Uri uri) {
        final EditText champ = new EditText(activity);
        champ.setHint("Saisir une description...");
        champ.setGravity(android.view.Gravity.TOP | android.view.Gravity.LEFT);
        champ.setText(obtenirDescription(uri));
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 16, 24, 8);
        layout.addView(champ);
        new AlertDialog.Builder(activity)
            .setTitle("Modifier la description")
            .setView(layout)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(
                    android.content.DialogInterface dialog,
                    int which) {
                    String description = champ.getText().toString().trim();
                    boolean resultat = enregistrerDescription(uri, description);
                    if (!resultat && "file".equalsIgnoreCase(uri.getScheme())) {
                        Uri uriSaf = uriDocumentSaf(new File(uri.getPath()));
                        if (uriSaf != null) {
                            resultat = enregistrerDescription(uriSaf, description);
                        }
                    }
                    if (resultat) {
                        Toast.makeText(activity, "Description enregistrée", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(activity, "Impossible d'enregistrer la description", Toast.LENGTH_LONG).show();
                    }
                }
            })
            .show();
    }
    // --- MODIFIER LA DATE DE PRISE DE VUE ---
    private void modifierDate(final Uri uri) {
        if (estUneVideo(uri)) {
            Toast.makeText(activity, "La modification de date des vidéos n'est pas encore disponible", Toast.LENGTH_LONG).show();
            return;
        }
        final Calendar calendrier = Calendar.getInstance();
        File fichierTemporaire = null;
        try {
            String chemin = null;
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                chemin = uri.getPath();
            } else if ("content".equalsIgnoreCase(uri.getScheme())) {
                InputStream input = activity.getContentResolver().openInputStream(uri);
                if (input == null) {
                    throw new Exception("Image inaccessible");
                }
                fichierTemporaire = File.createTempFile("date_exif_", ".jpg", activity.getCacheDir());
                FileOutputStream output = new FileOutputStream(fichierTemporaire);
                byte[] buffer = new byte[8192];
                int longueur;
                try {
                    while ((longueur = input.read(buffer)) != -1) {
                        output.write(buffer, 0, longueur);
                    }
                } finally {
                    input.close();
                    output.close();
                }
                chemin = fichierTemporaire.getAbsolutePath();
            }
            if (chemin != null) {
                ExifInterface exif = new ExifInterface(chemin);
                String dateExistante = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL);
                if (dateExistante != null) {
                    SimpleDateFormat format = new SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US);
                    Date date = format.parse(dateExistante);
                    if (date != null) {calendrier.setTime(date);}
                }
            }
        } catch (Exception e) {
            // Utiliser la date actuelle si la lecture échoue.
        } finally {
            if (fichierTemporaire != null) {fichierTemporaire.delete();}
        }
        DatePickerDialog dialogue = new DatePickerDialog(
            activity,
            new DatePickerDialog.OnDateSetListener() {
                @Override
                public void onDateSet(android.widget.DatePicker vue, int annee, int mois, int jour) {
                    calendrier.set(Calendar.YEAR, annee);
                    calendrier.set(Calendar.MONTH, mois);
                    calendrier.set(Calendar.DAY_OF_MONTH, jour);
                    modifierHeure(uri, calendrier);
                }
            },
            calendrier.get(Calendar.YEAR),
            calendrier.get(Calendar.MONTH),
            calendrier.get(Calendar.DAY_OF_MONTH)
        );
        dialogue.setTitle("Modifier la date de prise de vue");
        dialogue.show();
    }
    private void modifierHeure(final Uri uri, final Calendar calendrier) {
        android.app.TimePickerDialog dialogue = new android.app.TimePickerDialog(activity, new android.app.TimePickerDialog.OnTimeSetListener() {
                @Override
                public void onTimeSet(android.widget.TimePicker vue, int heure, int minute) {
                    calendrier.set(Calendar.HOUR_OF_DAY, heure);
                    calendrier.set(Calendar.MINUTE, minute);
                    calendrier.set(Calendar.SECOND, 0);
                    enregistrerDateExif(uri, calendrier);
                }
            },
            calendrier.get(Calendar.HOUR_OF_DAY), calendrier.get(Calendar.MINUTE), true);
        dialogue.setTitle("Modifier l'heure");
        dialogue.show();
    }
    private void enregistrerDateExif(Uri uri, Calendar calendrier) {
        String nouvelleDate = String.format(
            Locale.US,
            "%04d:%02d:%02d %02d:%02d:%02d",
            calendrier.get(Calendar.YEAR),
            calendrier.get(Calendar.MONTH) + 1,
            calendrier.get(Calendar.DAY_OF_MONTH),
            calendrier.get(Calendar.HOUR_OF_DAY),
            calendrier.get(Calendar.MINUTE),
            calendrier.get(Calendar.SECOND)
        );
        boolean exifModifie = false;
        boolean modificationModifiee = false;
        boolean utiliseSaf = false;
        try {
            if (!estUneVideo(uri) &&
                "file".equalsIgnoreCase(uri.getScheme())) {
                File fichier = new File(uri.getPath());
                try {
                    ExifInterface exif = new ExifInterface(fichier.getAbsolutePath());
                    exif.setAttribute(ExifInterface.TAG_DATETIME, nouvelleDate);
                    exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, nouvelleDate);
                    exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, nouvelleDate);
                    exif.saveAttributes();
                    exifModifie = true;
                } catch (Exception e) {exifModifie = false;}
                modificationModifiee = fichier.setLastModified(calendrier.getTimeInMillis());
                // Si l'écriture classique échoue, essayer le SAF.
                if (!exifModifie || !modificationModifiee) {
                    Uri uriSaf = uriDocumentSaf(fichier);
                    if (uriSaf != null) {
                        try {
                            ContentValues valeurs = new ContentValues();
                            valeurs.put(DocumentsContract.Document.COLUMN_LAST_MODIFIED, calendrier.getTimeInMillis());
                            int resultat = activity.getContentResolver().update(uriSaf, valeurs, null, null);
                            if (resultat > 0) {
                                modificationModifiee = true;
                                utiliseSaf = true;
                            }
                        } catch (Exception e) {
                        }
                    }
                }
            } else if ("content".equalsIgnoreCase(uri.getScheme())) {
                String chemin = obtenirCheminPhysique(uri);
                if (!estUneVideo(uri)) {
                    Toast.makeText(activity, "Modification EXIF impossible avec cette URI", Toast.LENGTH_LONG).show();
                }
                if (chemin != null && !chemin.equals("Chemin physique non accessible") && !chemin.equals("Indisponible")) {
                    File fichier = new File(chemin);
                    modificationModifiee = fichier.setLastModified(calendrier.getTimeInMillis());
                }
            }
            if (exifModifie && modificationModifiee) {
                Toast.makeText(activity, "Date de prise de vue et date de modification modifiées", Toast.LENGTH_LONG).show();
            } else if (exifModifie) {
                Toast.makeText(activity, "Date EXIF modifiée, mais date de modification inaccessible", Toast.LENGTH_LONG).show();
            } else if (modificationModifiee) {
                Toast.makeText(activity, utiliseSaf
                               ? "Date de modification enregistrée avec SAF"
                               : "Date de modification modifiée",
                               Toast.LENGTH_LONG
                               ).show();
            } else {
                Toast.makeText(activity, "Impossible de modifier les dates du fichier", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            afficherErreur("Impossible de modifier les dates", e);
        }
    }
    // --- CALCUL DU MD5 ---
    private String calculerMD5(Uri uri) {
        InputStream input = null;
        try {
            if ("file".equalsIgnoreCase(uri.getScheme())) {input = new FileInputStream(new File(uri.getPath()));}
            else {input = activity.getContentResolver().openInputStream(uri);}
            if (input == null) {return "Indisponible";}
            MessageDigest digest = MessageDigest.getInstance("MD5");
            BufferedInputStream buffer = new BufferedInputStream(input);
            byte[] donnees = new byte[8192];
            int longueur;
            while ((longueur = buffer.read(donnees)) != -1) {digest.update(donnees, 0, longueur);}
            byte[] hash = digest.digest();
            StringBuilder resultat = new StringBuilder();
            for (int i = 0; i < hash.length; i++) {resultat.append(String.format(Locale.US, "%02x", hash[i] & 0xff));}
            return resultat.toString();
        } catch (Exception e) {return "Calcul impossible";}
        finally {
            if (input != null) {
                try {input.close();}
                catch (Exception e) {}
            }
        }
    }
    // --- DATE DE DERNIÈRE MODIFICATION ---
    private String obtenirDateModification(Uri uri) {
        long dateModification = 0;
        try {
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                File fichier = new File(uri.getPath());
                if (fichier.exists()) {dateModification = fichier.lastModified();}
            } else {
                // Essayer de récupérer le chemin physique.
                String chemin = obtenirCheminPhysique(uri);
                if (chemin != null && !chemin.equals("Chemin physique non accessible") && !chemin.equals("Indisponible")) {
                    File fichier = new File(chemin);
                    if (fichier.exists()) {dateModification = fichier.lastModified();}
                }
            }
            if (dateModification > 0) {
                SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
                return format.format(new Date(dateModification));
            }
        } catch (Exception e) {}
        return "Indisponible";
    }
    private void afficherInformations(final Uri uri) {
        StringBuilder infos = new StringBuilder();
        String nom = obtenirNom(uri);
        final boolean video = estUneVideo(uri);
        infos.append("Nom : ").append(nom).append("\n\n");
        infos.append("Chemin : ").append(obtenirCheminPhysique(uri)).append("\n");
        infos.append("URI : ").append(uri.toString()).append("\n\n");
        long taille = obtenirTaille(uri);
        infos.append("Taille : ");
        if (taille >= 0) {infos.append(formaterTaille(taille));}
        else {infos.append("Inconnue");}
        infos.append("\n");
        infos.append("MD5 : ").append(calculerMD5(uri)).append("\n");
        infos.append("Date de modification : ").append(obtenirDateModification(uri)).append("\n\n");
        // INFORMATIONS SPÉCIFIQUES
        if (video) {
            // Pour une vidéo, utiliser MediaMetadataRetriever.
            ajouterInformationsVideo(infos, uri);
        } else {
            // Pour une image, utiliser BitmapFactory.
            InputStream input = null;
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                input = activity.getContentResolver().openInputStream(uri);
                if (input != null) {
                    BitmapFactory.decodeStream(input, null, options);
                    input.close();
                    input = null;
                    if (options.outWidth > 0 && options.outHeight > 0) {infos.append("Dimensions : ").append(options.outWidth).append(" x ").append(options.outHeight).append(" pixels\n");}
                    else {infos.append("Dimensions : Indisponibles\n");}
                }
            } catch (Exception e) {infos.append("Dimensions : Indisponibles\n");}
            finally {
                if (input != null) {
                    try {input.close();}
                    catch (Exception e) {}
                }
            }
            infos.append("Description : ");
            infos.append("\n");
            String description = obtenirDescription(uri);
            if (description.length() > 0) {infos.append(description);}
            else {infos.append("Aucune description");}
            infos.append("\n");
            // MÉTADONNÉES EXIF DES IMAGES
            infos.append("\nMÉTADONNÉES EXIF\n");
            if (Build.VERSION.SDK_INT >= 24) {
                InputStream exifInput = null;
                try {
                    exifInput = activity.getContentResolver().openInputStream(uri);
                    if (exifInput == null) {throw new Exception("Image inaccessible");}
                    ExifInterface exif = new ExifInterface(exifInput);
                    ajouterExif(infos, exif, "Marque", ExifInterface.TAG_MAKE);
                    ajouterExif(infos, exif, "Modèle", ExifInterface.TAG_MODEL);
                    ajouterExif(infos, exif, "Date de prise de vue", ExifInterface.TAG_DATETIME_ORIGINAL);
                    ajouterExif(infos, exif, "Exposition", ExifInterface.TAG_EXPOSURE_TIME);
                    ajouterExif(infos, exif, "Ouverture", ExifInterface.TAG_F_NUMBER);
                    ajouterExif(infos, exif, "ISO", ExifInterface.TAG_ISO_SPEED_RATINGS);
                    ajouterExif(infos, exif, "Distance focale", ExifInterface.TAG_FOCAL_LENGTH);
                    ajouterExif(infos, exif, "Orientation", ExifInterface.TAG_ORIENTATION);
                    float[] coordonnees = new float[2];
                    if (exif.getLatLong(coordonnees)) {
                        infos.append("Latitude : ").append(coordonnees[0]).append("\n");
                        infos.append("Longitude : ").append(coordonnees[1]).append("\n");
                    } else {infos.append("Position GPS : Absente\n");}
                    String altitude = exif.getAttribute(ExifInterface.TAG_GPS_ALTITUDE);
                    if (altitude != null) {
                        infos.append("Altitude : ").append(altitude).append(" m\n");
                    }
                } catch (Exception e) {infos.append("Métadonnées EXIF indisponibles\n");}
                finally {
                    if (exifInput != null) {
                        try {exifInput.close();}
                        catch (Exception e) {}
                    }
                }
            } else {infos.append("Lecture EXIF non disponible sur cette version Android.\n");}
        }
        // AFFICHAGE
        TextView texte = new TextView(activity);
        texte.setText(infos.toString());
        texte.setTextSize(14);
        texte.setPadding(24, 20, 24, 20);
        texte.setTextIsSelectable(true);
        android.widget.ScrollView defilement = new android.widget.ScrollView(activity);
        defilement.addView(texte);
        LinearLayout contenu = new LinearLayout(activity);
        contenu.setOrientation(LinearLayout.VERTICAL);
        // Ligne des trois boutons
        LinearLayout ligneBoutons = new LinearLayout(activity);
        ligneBoutons.setOrientation(LinearLayout.HORIZONTAL);
        Button boutonDescription = new Button(activity);
        boutonDescription.setText("Description");
        boutonDescription.setTextSize(12);
        boutonDescription.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {modifierDescription(uri);}
            });
        Button boutonDate = new Button(activity);
        boutonDate.setText("Date");
        boutonDate.setTextSize(12);
        boutonDate.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {modifierDate(uri);}
            });
        Button boutonGps = new Button(activity);
        boutonGps.setText("GPS");
        boutonGps.setTextSize(12);
        boutonGps.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {modifierPositionGps(uri);}
            });
        // Même largeur pour les trois boutons
        LinearLayout.LayoutParams paramsBouton = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ligneBoutons.addView(boutonDescription, paramsBouton);
        ligneBoutons.addView(boutonDate, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        ligneBoutons.addView(boutonGps, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        contenu.addView(ligneBoutons);
        contenu.addView(defilement, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        new AlertDialog.Builder(activity)
            .setTitle(video ? "Informations de la vidéo" : "Informations de l'image")
            .setView(contenu)
            .setPositiveButton("Fermer", null)
            .show();
    }
    private void ajouterExif(StringBuilder infos, ExifInterface exif, String titre, String tag) {
        String valeur = exif.getAttribute(tag);
        if (valeur != null && valeur.length() > 0) {infos.append(titre).append(" : ").append(valeur).append("\n");}
    }
    private long obtenirTaille(Uri uri) {
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            String chemin = uri.getPath();
            if (chemin != null) {return new File(chemin).length();}
        }
        Cursor curseur = null;
        try {
            curseur = activity.getContentResolver().query(uri, new String[] { OpenableColumns.SIZE }, null, null, null);
            if (curseur != null && curseur.moveToFirst()) {
                int index = curseur.getColumnIndex(OpenableColumns.SIZE);
                if (index >= 0 && !curseur.isNull(index)) {return curseur.getLong(index);}
            }
        } catch (Exception e) {}
        finally {if (curseur != null) {curseur.close();}}
        return -1;
    }
    private String formaterTaille(long taille) {
        if (taille < 1024) {return taille + " octets";}
        if (taille < 1024 * 1024) {return String.format(Locale.getDefault(), "%.2f Ko", taille / 1024.0);}
        if (taille < 1024L * 1024L * 1024L) {return String.format(Locale.getDefault(), "%.2f Mo", taille / (1024.0 * 1024.0));}
        return String.format(Locale.getDefault(), "%.2f Go", taille / (1024.0 * 1024.0 * 1024.0));
    }
    // --- ERREURS --- //
    private void afficherErreur(String titre, Exception erreur) {
        String message = erreur.getMessage();
        if (message == null || message.length() == 0) {message = "Une erreur est survenue";}
        new AlertDialog.Builder(activity).setTitle(titre).setMessage(message).setPositiveButton("OK", null).show();
    }
    // --- MENU POUR PLUSIEURS FICHIERS --- //
    public void afficherMenuMultiple(View ancre, final ArrayList<Uri> uris) {
        if (uris == null || uris.size() == 0) {
            Toast.makeText(activity, "Aucun fichier sélectionné", Toast.LENGTH_SHORT).show();
            return;
        }
        final ArrayList<Uri> selection = new ArrayList<Uri>(uris);
        PopupMenu menu = new PopupMenu(activity, ancre);
        menu.getMenu().add("Renommer");
        menu.getMenu().add("Supprimer");
        menu.getMenu().add("Partager");
        menu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    String action = item.getTitle().toString();
                    if ("Renommer".equals(action)) {renommerPlusieurs(selection);}
                    else if ("Supprimer".equals(action)) {confirmerSuppressionPlusieurs(selection);}
                    else if ("Partager".equals(action)) {partagerPlusieurs(selection);}
                    return true;
                }
            });
        menu.show();
    }
    // --- RENOMMER PLUSIEURS FICHIERS ---
    private void renommerPlusieurs(final ArrayList<Uri> uris) {
        final EditText champPrefixe = new EditText(activity);
        champPrefixe.setSingleLine(true);
        champPrefixe.setHint("Préfixe (texte avant le nom)");
        final EditText champSuffixe = new EditText(activity);
        champSuffixe.setSingleLine(true);
        champSuffixe.setHint("Suffixe (texte après le nom)");
        final EditText champRechercher = new EditText(activity);
        champRechercher.setSingleLine(true);
        champRechercher.setHint("Texte à rechercher");
        final EditText champRemplacer = new EditText(activity);
        champRemplacer.setSingleLine(true);
        champRemplacer.setHint("Remplacer par");
        final android.widget.CheckBox caseInsensibleCasse = new android.widget.CheckBox(activity);
        caseInsensibleCasse.setText("Recherche insensible à la casse");
        caseInsensibleCasse.setChecked(false);
        final android.widget.RadioGroup groupeCasse = new android.widget.RadioGroup(activity);
        groupeCasse.setOrientation(LinearLayout.VERTICAL);
        final android.widget.RadioButton casseInchangee = new android.widget.RadioButton(activity);
        casseInchangee.setText("Casse inchangée");
        casseInchangee.setId(1);
        final android.widget.RadioButton casseMinuscule = new android.widget.RadioButton(activity);
        casseMinuscule.setText("minuscule");
        casseMinuscule.setId(2);
        final android.widget.RadioButton casseMajuscule = new android.widget.RadioButton(activity);
        casseMajuscule.setText("MAJUSCULE");
        casseMajuscule.setId(3);
        groupeCasse.addView(casseInchangee);
        groupeCasse.addView(casseMinuscule);
        groupeCasse.addView(casseMajuscule);
        groupeCasse.check(1);
        // Conteneur vertical de tous les éléments
        LinearLayout panneau = new LinearLayout(activity);
        panneau.setOrientation(LinearLayout.VERTICAL);
        int marge = (int) (20 * activity.getResources().getDisplayMetrics().density);
        panneau.setPadding(marge, marge, marge, marge);
        // Aperçu
        TextView apercu = new TextView(activity);
        apercu.setTextSize(13);
        apercu.setTextIsSelectable(true);
        panneau.addView(apercu);
        // Champs de renommage
        panneau.addView(champPrefixe);
        panneau.addView(champSuffixe);
        panneau.addView(champRechercher);
        panneau.addView(champRemplacer);
        panneau.addView(caseInsensibleCasse);
        panneau.addView(groupeCasse);
        // ScrollView contenant tout le panneau
        ScrollView defilementPanneau = new ScrollView(activity);
        defilementPanneau.setFillViewport(true);
        defilementPanneau.addView(panneau);
        final TextView apercuFinal = apercu;
        TextWatcher observateur = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {actualiserApercu();}
            @Override
            public void afterTextChanged(Editable s) {}
            private void actualiserApercu() {
                String prefixe = champPrefixe.getText().toString();
                String suffixe = champSuffixe.getText().toString();
                String rechercher = champRechercher.getText().toString();
                String remplacer = champRemplacer.getText().toString();
                boolean insensibleCasse = caseInsensibleCasse.isChecked();
                StringBuilder texte = new StringBuilder();
                for (int i = 0; i < uris.size(); i++) {
                    String ancienNom = obtenirNom(uris.get(i));
                    String nouveauNom = calculerNouveauNom(ancienNom, prefixe, suffixe, rechercher, remplacer, insensibleCasse);
                    nouveauNom = appliquerCasse(nouveauNom, groupeCasse.getCheckedRadioButtonId());
                    texte.append(ancienNom);
                    texte.append(" → ");
                    texte.append(nouveauNom);
                    texte.append("\n\n");
                }
                apercuFinal.setText(texte.toString());
            }
        };
        observateur.onTextChanged("", 0, 0, 0);
        champPrefixe.addTextChangedListener(observateur);
        champSuffixe.addTextChangedListener(observateur);
        champRechercher.addTextChangedListener(observateur);
        champRemplacer.addTextChangedListener(observateur);
        final Runnable actualiserApercu = new Runnable() {
            @Override
            public void run() {
                String prefixe = champPrefixe.getText().toString();
                String suffixe = champSuffixe.getText().toString();
                String rechercher = champRechercher.getText().toString();
                String remplacer = champRemplacer.getText().toString();
                boolean insensibleCasse = caseInsensibleCasse.isChecked();
                int choixCasse = groupeCasse.getCheckedRadioButtonId();
                StringBuilder texte = new StringBuilder();
                for (int i = 0; i < uris.size(); i++) {
                    String ancienNom = obtenirNom(uris.get(i));
                    String nouveauNom = calculerNouveauNom(ancienNom, prefixe, suffixe, rechercher, remplacer, insensibleCasse);
                    nouveauNom = appliquerCasse(nouveauNom, choixCasse);
                    texte.append(ancienNom);
                    texte.append(" → ");
                    texte.append(nouveauNom);
                    texte.append("\n\n");
                }
                apercuFinal.setText(texte.toString());
            }
        };
        caseInsensibleCasse.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {actualiserApercu.run();}
            }
        );
        groupeCasse.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(android.widget.RadioGroup group, int checkedId) {actualiserApercu.run();}
            }
        );
        new AlertDialog.Builder(activity)
            .setTitle("Renommer " + uris.size() + " fichiers")
            .setView(defilementPanneau)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Renommer",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface dialog, int which) {
                    String prefixe = champPrefixe.getText().toString();
                    String suffixe = champSuffixe.getText().toString();
                    String rechercher = champRechercher.getText().toString();
                    String remplacer = champRemplacer.getText().toString();
                    boolean insensibleCasse = caseInsensibleCasse.isChecked();
                    if (prefixe.length() == 0 && suffixe.length() == 0 && rechercher.length() == 0 && remplacer.length() == 0 && groupeCasse.getCheckedRadioButtonId() == 1) {
                        Toast.makeText(activity, "Saisis au moins une modification", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int reussites = 0;
                    int echecs = 0;
                    for (int i = 0; i < uris.size(); i++) {
                        Uri ancienneUri = uris.get(i);
                        String ancienNom = obtenirNom(ancienneUri);
                        String nouveauNom = calculerNouveauNom(ancienNom, prefixe, suffixe, rechercher, remplacer, insensibleCasse);
                        nouveauNom = appliquerCasse(nouveauNom, groupeCasse.getCheckedRadioButtonId());
                        if (renommerFichierSansMessage(ancienneUri, nouveauNom)) {
                            reussites++;
                        } else {echecs++;}
                    }
                    Toast.makeText(activity, reussites + " fichier(s) renommé(s), " + echecs + " échec(s)",  Toast.LENGTH_LONG).show();
                }
            })
            .show();
    }
    private String appliquerCasse(String nomComplet, int choix) {
        int point = nomComplet.lastIndexOf(".");
        String nom = nomComplet;
        String extension = "";
        if (point > 0) {
            nom = nomComplet.substring(0, point);
            extension = nomComplet.substring(point);
        }
        if (choix == 2) {nom = nom.toLowerCase(Locale.ROOT);}
        else if (choix == 3) {nom = nom.toUpperCase(Locale.ROOT);}
        return nom + extension;
    }
    private boolean renommerFichierSansMessage(Uri ancienneUri, String nouveauNom) {
        try {
            Uri nouvelleUri = null;
            if ("file".equalsIgnoreCase(ancienneUri.getScheme())) {
                String chemin = ancienneUri.getPath();
                if (chemin == null) return false;
                File ancienFichier = new File(chemin);
                File nouveauFichier = new File(ancienFichier.getParentFile(), nouveauNom);
                boolean changementCasse = ancienFichier.getName().equalsIgnoreCase(nouveauNom) && !ancienFichier.getName().equals(nouveauNom);
                if (nouveauFichier.exists() && !changementCasse) {return false;}
                boolean resultat = false;
                if (changementCasse) {
                    File temporaire = new File(ancienFichier.getParentFile(), "temp_renommage_" + System.nanoTime());
                    resultat = ancienFichier.renameTo(temporaire);
                    if (resultat) {
                        resultat = temporaire.renameTo(nouveauFichier);
                        if (!resultat) {temporaire.renameTo(ancienFichier);}
                    }
                } else {
                    resultat = ancienFichier.renameTo(nouveauFichier);
                }
                if (resultat) {
                    nouvelleUri = Uri.fromFile(nouveauFichier);
                } else {
                    // Échec du renommage classique : essayer avec SAF.
                    nouvelleUri = renommerCompatible(ancienFichier, nouveauFichier);
                    if (nouvelleUri == null) {return false;}
                }
            } else if ("content".equalsIgnoreCase(ancienneUri.getScheme())) {
                if (Build.VERSION.SDK_INT >= 21 && DocumentsContract.isDocumentUri(activity, ancienneUri)) {
                    nouvelleUri = DocumentsContract.renameDocument(activity.getContentResolver(), ancienneUri, nouveauNom);
                    if (nouvelleUri == null) return false;
                } else {
                    return false;
                }
            } else {
                return false;
            }
            if (listener != null) {listener.imageRenommee(ancienneUri, nouvelleUri);}
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    private String calculerNouveauNom(String ancienNom, String prefixe, String suffixe, String rechercher, String remplacer, boolean insensibleCasse) {
        int point = ancienNom.lastIndexOf(".");
        String nomSansExtension = ancienNom;
        String extension = "";
        if (point > 0) {
            nomSansExtension = ancienNom.substring(0, point);
            extension = ancienNom.substring(point);
        }
        String nomModifie = nomSansExtension;
        if (rechercher.length() > 0) {
            if (insensibleCasse) {
                nomModifie = java.util.regex.Pattern
                    .compile(java.util.regex.Pattern.quote(rechercher), java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE)
                    .matcher(nomModifie)
                    .replaceAll(java.util.regex.Matcher.quoteReplacement(remplacer));
            } else {nomModifie = nomModifie.replace(rechercher, remplacer);}
        }
        return prefixe + nomModifie + suffixe + extension;
    }
    // --- SUPPRIMER PLUSIEURS FICHIERS --- //
    private void confirmerSuppressionPlusieurs(final ArrayList<Uri> uris) {
        new AlertDialog.Builder(activity)
            .setTitle("Supprimer les fichiers")
            .setMessage("Veux-tu vraiment supprimer les " + uris.size() + " fichiers sélectionnés ?")
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Supprimer",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface dialog, int which) {
                    int supprimes = 0;
                    for (int i = 0; i < uris.size(); i++) {
                        if (supprimerFichierSansMessage(uris.get(i))) {
                            supprimes++;
                            if (listener != null) {listener.imageSupprimee(uris.get(i));}
                        }
                    }
                    Toast.makeText(activity, supprimes + " fichier(s) supprimé(s) sur " + uris.size(), Toast.LENGTH_LONG).show();
                }
            }
        )
            .show();
    }
    private boolean supprimerFichierSansMessage(Uri uri) {
        try {
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                String chemin = uri.getPath();
                if (chemin == null) {return false;}
                File fichier = new File(chemin);
                return fichier.exists() && supprimerCompatible(fichier);
            }
            if ("content".equalsIgnoreCase(uri.getScheme())) {
                ContentResolver resolver = activity.getContentResolver();
                if (Build.VERSION.SDK_INT >= 19 && DocumentsContract.isDocumentUri(activity, uri)) {
                    return DocumentsContract.deleteDocument(resolver, uri);
                }
                return resolver.delete(uri, null, null) > 0;
            }
        } catch (Exception e) {return false;}
        return false;
    }
    // --- PARTAGER PLUSIEURS FICHIERS --- //
    private void partagerPlusieurs(ArrayList<Uri> uris) {
        try {
            ArrayList<Uri> fichiersPartage = new ArrayList<Uri>();
            for (int i = 0; i < uris.size(); i++) {
                Uri uri = obtenirUriPartage(uris.get(i));
                if (uri != null) {fichiersPartage.add(uri);}
            }
            if (fichiersPartage.size() == 0) {
                Toast.makeText(activity, "Aucun fichier partageable", Toast.LENGTH_LONG).show();
                return;
            }
            Intent intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            intent.setType("*/*");
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, fichiersPartage);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            ClipData clip = ClipData.newUri(activity.getContentResolver(), "Fichiers", fichiersPartage.get(0));
            for (int i = 1; i < fichiersPartage.size(); i++) {clip.addItem(new ClipData.Item(fichiersPartage.get(i)));}
            intent.setClipData(clip);
            activity.startActivity(Intent.createChooser(intent, "Partager les fichiers"));
        } catch (ActivityNotFoundException e) {Toast.makeText(activity, "Aucune application de partage disponible", Toast.LENGTH_LONG).show();}
        catch (Exception e) {afficherErreur("Impossible de partager les fichiers", e);}
    }
}

package com.gabriel.serveurhttp;

import java.io.*;
import android.content.Context;
import android.net.Uri;

public class FileServer extends NanoHTTPD {

    private File root;
    private Uri safUri;
    private Context ctx;

    public FileServer(Context ctx, File root, Uri safUri) {
        super(8080);
        this.ctx = ctx;
        this.root = root;
        this.safUri = safUri;
    }

    @Override
    public Response serve(String uri) {

        /*
         * Séparation du chemin et des paramètres GET.
         *
         * Exemple :
         *
         * /outils/visionneuse-photo-360-sans-webgl.html?photo=favicon.png
         *
         * devient :
         *
         * chemin = /outils/visionneuse-photo-360-sans-webgl.html
         * query  = photo=favicon.png
         *
         * Le query n'est pas utilisé ici pour chercher le fichier.
         * Il reste cependant présent dans l'URL du navigateur et
         * sera donc accessible en JavaScript avec window.location.search.
         */

        String query = null;

        int questionMark = uri.indexOf('?');

        if (questionMark >= 0) {
            query = uri.substring(questionMark + 1);
            uri = uri.substring(0, questionMark);
        }

        /*
         * Suppression éventuelle du fragment.
         *
         * Normalement le navigateur n'envoie pas la partie #fragment
         * au serveur, mais cette protection ne coûte rien.
         */

        int hash = uri.indexOf('#');

        if (hash >= 0) {
            uri = uri.substring(0, hash);
        }

        if (uri.equals("/")) {
            uri = "/index.html";
        }

        try {

            byte[] data;
            String mime = getMimeType(uri);

            /*
             * =========================
             * MODE FICHIER NORMAL
             * =========================
             */

            if (root != null) {

                /*
                 * uri commence par "/".
                 *
                 * On retire le premier caractère pour éviter les
                 * problèmes avec File(parent, "/chemin").
                 */

                String relativePath = uri;

                if (relativePath.startsWith("/")) {
                    relativePath = relativePath.substring(1);
                }

                File f = new File(root, relativePath);

                /*
                 * Si le fichier n'existe pas → 404.html
                 */

                if (!f.exists() || !f.isFile()) {

                    File notFound = new File(root, "404.html");

                    if (notFound.exists()) {
                        return Response.newBinary(
                            "text/html",
                            readFileBytes(new FileInputStream(notFound))
                        );
                    }

                    return Response.newText("404 - File Not Found");
                }

                data = readFileBytes(new FileInputStream(f));
            }

            /*
             * =========================
             * MODE SAF
             * =========================
             */

            else {

                String relativePath = uri;

                if (relativePath.startsWith("/")) {
                    relativePath = relativePath.substring(1);
                }

                Uri fileUri = Uri.withAppendedPath(
                    safUri,
                    relativePath
                );

                InputStream is = null;

                try {

                    is = ctx.getContentResolver().openInputStream(fileUri);

                } catch (Exception e) {

                    /*
                     * Fichier introuvable → 404.html via SAF
                     */

                    Uri notFoundUri = Uri.withAppendedPath(
                        safUri,
                        "404.html"
                    );

                    try {

                        InputStream nf =
                            ctx.getContentResolver().openInputStream(notFoundUri);

                        return Response.newBinary(
                            "text/html",
                            readFileBytes(nf)
                        );

                    } catch (Exception ex) {

                        return Response.newText(
                            "404 - File Not Found"
                        );
                    }
                }

                data = readFileBytes(is);
            }

            return Response.newBinary(mime, data);

        } catch (Exception e) {

            e.printStackTrace();

            return Response.newText(
                "Error reading file"
            );
        }
    }

    private byte[] readFileBytes(InputStream is) throws Exception {

        ByteArrayOutputStream bos =
            new ByteArrayOutputStream();

        byte[] buffer = new byte[4096];

        int n;

        while ((n = is.read(buffer)) != -1) {
            bos.write(buffer, 0, n);
        }

        is.close();

        return bos.toByteArray();
    }

    private String getMimeType(String name) {

        name = name.toLowerCase();

        if (name.endsWith(".html") ||
            name.endsWith(".htm")) {
            return "text/html";
        }

        if (name.endsWith(".css")) {
            return "text/css";
        }

        if (name.endsWith(".js")) {
            return "application/javascript";
        }

        if (name.endsWith(".png")) {
            return "image/png";
        }

        if (name.endsWith(".jpg") ||
            name.endsWith(".jpeg")) {
            return "image/jpeg";
        }

        if (name.endsWith(".gif")) {
            return "image/gif";
        }

        if (name.endsWith(".svg")) {
            return "image/svg+xml";
        }

        if (name.endsWith(".json")) {
            return "application/json";
        }

        if (name.endsWith(".txt")) {
            return "text/plain";
        }

        if (name.endsWith(".pdf")) {
            return "application/pdf";
        }

        return "application/octet-stream";
    }
}


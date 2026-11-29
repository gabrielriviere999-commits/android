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
         * Séparation du chemin et des paramètres URL.
         *
         * Exemple :
         *
         * /outils/visionneuse-photo-360-sans-webgl.html?photo=favicon.png
         *
         * devient :
         *
         * chemin = /outils/visionneuse-photo-360-sans-webgl.html
         * paramètres = photo=favicon.png
         *
         * Les paramètres ne servent pas à chercher le fichier.
         * Ils restent dans l'URL du navigateur et sont donc
         * accessibles avec window.location.search en JavaScript.
         */

        int questionMark = uri.indexOf('?');

        if (questionMark >= 0) {
            uri = uri.substring(0, questionMark);
        }

        /*
         * Protection supplémentaire contre un éventuel fragment.
         */

        int hash = uri.indexOf('#');

        if (hash >= 0) {
            uri = uri.substring(0, hash);
        }

        /*
         * Page d'accueil.
         */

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
                 * On retire le "/" initial.
                 *
                 * Cela permet d'éviter qu'un chemin commençant
                 * par "/" soit interprété comme un chemin absolu.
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
                            readFileBytes(
                                new FileInputStream(notFound)
                            )
                        );

                    } else {

                        return Response.newText(
                            "404 - File Not Found"
                        );
                    }
                }

                data = readFileBytes(
                    new FileInputStream(f)
                );
            }

            /*
             * =========================
             * MODE SAF
             * =========================
             *
             * Conservé pour les appareils utilisant le Storage
             * Access Framework.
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

                    is = ctx.getContentResolver()
						.openInputStream(fileUri);

                } catch (Exception e) {

                    /*
                     * Fichier introuvable → 404.html via SAF.
                     */

                    Uri notFoundUri = Uri.withAppendedPath(
                        safUri,
                        "404.html"
                    );

                    try {

                        InputStream nf =
                            ctx.getContentResolver()
							.openInputStream(notFoundUri);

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

            return Response.newBinary(
                mime,
                data
            );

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

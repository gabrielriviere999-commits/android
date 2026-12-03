package com.gabriel.visionneuseimages;
import android.content.Context;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;
import java.util.zip.InflaterInputStream;
public class DescriptionsMetadonnees {
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final byte[] SIGNATURE_PNG = new byte[] {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
    private static final String SIGNATURE_XMP_JPEG = "http://ns.adobe.com/xap/1.0/\0";
    private static final String MOT_CLE_XMP_PNG = "XML:com.adobe.xmp";
    // --- LECTURE PUBLIQUE --- //
    public static String lire(Context context, Uri uri) {
        if (context == null || uri == null) {return "";}
        try {
            byte[] donnees = lireFichier(context, uri);
            if (donnees == null || donnees.length < 8) {return "";}
            if (estUnPng(donnees)) {
                String xmp = lireXmpPng(donnees);
                return extraireDescriptionXml(xmp);
            }
            if (estUnJpeg(donnees)) {
                String xmp = lireXmpJpeg(donnees);
                return extraireDescriptionXml(xmp);
            }
        } catch (Exception e) {return "";}
        return "";
    }
    // --- ECRITURE PUBLIQUE --- //
    public static boolean ecrire(Context context, Uri uri, String description) {
        if (context == null || uri == null) {return false;}
        try {
            byte[] donnees = lireFichier(context, uri);
            if (donnees == null || donnees.length < 8) {return false;}
            String xmp = creerXmp(description);
            byte[] nouveauFichier;
            if (estUnPng(donnees)) {nouveauFichier = ecrireXmpPng(donnees, xmp);}
            else if (estUnJpeg(donnees)) {nouveauFichier = ecrireXmpJpeg(donnees, xmp);}
            else {return false;}
            if (nouveauFichier == null) {return false;}
            if (!ecrireFichier(context, uri, nouveauFichier)) {return false;}
            // Vérification après écriture.
            String descriptionVerifiee = lire(context, uri);
            return normaliser(description).equals(normaliser(descriptionVerifiee));
        } catch (Exception e) {return false;}
    }
    // --- LECTURE DU FICHIER --- //
    private static byte[] lireFichier(Context context, Uri uri) {
        InputStream input = null;
        ByteArrayOutputStream output = null;
        try {
            if ("file".equalsIgnoreCase(uri.getScheme())) {input = new FileInputStream(new File(uri.getPath()));}
            else {input = context.getContentResolver().openInputStream(uri);}
            if (input == null) {return null;}
            output = new ByteArrayOutputStream();
            byte[] tampon = new byte[8192];
            int longueur;
            while ((longueur = input.read(tampon)) != -1) {output.write(tampon, 0, longueur);}
            return output.toByteArray();
        } catch (Exception e) {return null;}
        finally {
            try {
                if (input != null) {input.close();}
            } catch (Exception e) {}
            try {
                if (output != null) {output.close();}
            } catch (Exception e) {}
        }
    }
    // --- ECRITURE DU FICHIER --- //
    private static boolean ecrireFichier(Context context, Uri uri, byte[] donnees) {
        OutputStream output = null;
        try {
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                File fichier = new File(uri.getPath());
                File temporaire = new File(fichier.getParentFile(), fichier.getName() + ".tmp");
                FileOutputStream fos = new FileOutputStream(temporaire);
                fos.write(donnees);
                fos.flush();
                fos.close();
                if (fichier.exists() && !fichier.delete()) {
                    temporaire.delete();
                    return false;
                }
                if (!temporaire.renameTo(fichier)) {
                    temporaire.delete();
                    return false;
                }
                return true;
            }
            output = context.getContentResolver().openOutputStream(uri, "wt");
            if (output == null) {return false;}
            output.write(donnees);
            output.flush();
            return true;
        } catch (Exception e) {return false;}
        finally {
            try {
                if (output != null) {output.close();}
            } catch (Exception e) {}
        }
    }
    // --- RECONNAISSANCE DES FORMATS --- //
    private static boolean estUnPng(byte[] donnees) {
        if (donnees.length < 8) {return false;}
        for (int i = 0; i < 8; i++) {
            if (donnees[i] != SIGNATURE_PNG[i]) {return false;}
        }
        return true;
    }
    private static boolean estUnJpeg(byte[] donnees) {return donnees.length >= 2 && (donnees[0] & 255) == 255 && (donnees[1] & 255) == 216;}
    // --- LECTURE XMP PNG --- //
    private static String lireXmpPng(byte[] donnees) {
        try {
            int position = 8;
            while (position + 12 <= donnees.length) {
                long longueur = lireInt(donnees, position);
                if (longueur < 0 || longueur > donnees.length - position - 12) {break;}
                int taille = (int) longueur;
                String type = new String(donnees, position + 4, 4, UTF8);
                int debut = position + 8;
                if ("iTXt".equals(type)) {
                    String texte = lireTexteITXt(donnees, debut, taille);
                    if (texte != null && !texte.isEmpty()) {return texte;}
                }
                position += taille + 12;
                if ("IEND".equals(type)) {break;}
            }
        } catch (Exception e) {}
        return "";
    }
    // --- LECTURE D'UN BLOC iTXt PNG --- //
    private static String lireTexteITXt(byte[] donnees, int debut, int longueur) {
        try {
            int fin = debut + longueur;
            int position = debut;
            int debutMotCle = position;
            while (position < fin && donnees[position] != 0) {position++;}
            if (position >= fin) {return "";}
            String motCle = new String(donnees, debutMotCle, position - debutMotCle, UTF8);
            position++;
            if (!MOT_CLE_XMP_PNG.equals(motCle)) {return "";}
            if (position + 2 > fin) {return "";}
            int compression = donnees[position] & 255;
            position++;
            int methodeCompression = donnees[position] & 255;
            position++;
            if (methodeCompression != 0) {return "";}
            // Langue.
            while (position < fin && donnees[position] != 0) {position++;}
            if (position >= fin) {return "";}
            position++;
            // Mot-clé traduit.
            while (position < fin && donnees[position] != 0) {position++;}
            if (position >= fin) {return "";}
            position++;
            int tailleTexte = fin - position;
            if (tailleTexte <= 0) {return "";}
            byte[] texte = new byte[tailleTexte];
            System.arraycopy(donnees, position, texte, 0, tailleTexte);
            if (compression == 1) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                InflaterInputStream inflater = new InflaterInputStream(new java.io.ByteArrayInputStream(texte));
                byte[] tampon = new byte[4096];
                int lu;
                while ((lu = inflater.read(tampon)) != -1) {output.write(tampon, 0, lu);}
                inflater.close();
                texte = output.toByteArray();
            } else if (compression != 0) {return "";}
            return new String(texte, UTF8);
        } catch (Exception e) {return "";}
    }
    // --- ECRITURE XMP PNG --- //
    private static byte[] ecrireXmpPng(byte[] donnees, String xmp) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            output.write(donnees, 0, 8);
            int position = 8;
            boolean xmpAjoute = false;
            while (position + 12 <= donnees.length) {
                long longueur = lireInt(donnees, position);
                if (longueur < 0 || longueur > donnees.length - position - 12) {return null;}
                int taille = (int) longueur;
                String type = new String(donnees, position + 4, 4, UTF8);
                boolean ancienXmp = false;
                if ("iTXt".equals(type)) {
                    String texte = lireTexteITXt(donnees, position + 8, taille);
                    // Le bloc XMP existant sera remplacé.
                    if (texte != null && !texte.isEmpty()) {ancienXmp = true;}
                }
                if ("IEND".equals(type) && !xmpAjoute) {
                    ajouterBlocXmpPng(output, xmp);
                    xmpAjoute = true;
                }
                if (!ancienXmp) {
                    output.write(donnees, position, taille + 12);
                }
                position += taille + 12;
                if ("IEND".equals(type)) {break;}
            }
            return output.toByteArray();
        } catch (Exception e) {return null;}
    }
    private static void ajouterBlocXmpPng(ByteArrayOutputStream output, String xmp) throws Exception {
        ByteArrayOutputStream bloc = new ByteArrayOutputStream();
        bloc.write(MOT_CLE_XMP_PNG.getBytes(UTF8));
        bloc.write(0);
        bloc.write(0);
        bloc.write(0);
        bloc.write(0);
        bloc.write(0);
        bloc.write(xmp.getBytes(UTF8));
        byte[] contenu = bloc.toByteArray();
        ecrireInt(output, contenu.length);
        byte[] type = "iTXt".getBytes(UTF8);
        output.write(type);
        output.write(contenu);
        CRC32 crc = new CRC32();
        crc.update(type);
        crc.update(contenu);
        ecrireInt(output, (int) crc.getValue());
    }
    // --- LECTURE XMP JPEG --- //
    private static String lireXmpJpeg(byte[] donnees) {
        try {
            int position = 2;
            while (position + 4 <= donnees.length) {
                if ((donnees[position] & 255) != 255) {break;}
                int marqueur = donnees[position + 1] & 255;
                if (marqueur == 218 || marqueur == 217) {break;}
                int longueur = ((donnees[position + 2] & 255) << 8) | (donnees[position + 3] & 255);
                if (longueur < 2 || position + 2 + longueur > donnees.length) {break;}
                if (marqueur == 225) {
                    int debut = position + 4;
                    int longueurSignature = SIGNATURE_XMP_JPEG.length();
                    if (longueur >= 2 + longueurSignature
                        && correspond(donnees, debut, SIGNATURE_XMP_JPEG)) {
                        int debutXmp = debut + longueurSignature;
                        int longueurXmp = longueur - 2 - longueurSignature;
                        return new String(donnees, debutXmp, longueurXmp, UTF8);
                    }
                }
                position += 2 + longueur;
            }
        } catch (Exception e) {}
        return "";
    }
    // --- ECRITURE XMP JPEG --- //
    private static byte[] ecrireXmpJpeg(byte[] donnees, String xmp) {
        try {
            byte[] signature = SIGNATURE_XMP_JPEG.getBytes(UTF8);
            byte[] contenuXmp = xmp.getBytes(UTF8);
            int longueurSegment = 2 + signature.length + contenuXmp.length;
            if (longueurSegment > 65535) {return null;}
            ByteArrayOutputStream segment = new ByteArrayOutputStream();
            segment.write(255);
            segment.write(225);
            segment.write((longueurSegment >> 8) & 255);
            segment.write(longueurSegment & 255);
            segment.write(signature);
            segment.write(contenuXmp);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            // En-tête JPEG.
            output.write(donnees, 0, 2);
            // Supprimer les anciens blocs XMP APP1.
            int position = 2;
            while (position + 4 <= donnees.length) {
                if ((donnees[position] & 255) != 255) {break;}
                int marqueur = donnees[position + 1] & 255;
                if (marqueur == 218 || marqueur == 217) {break;}
                int longueur = ((donnees[position + 2] & 255) << 8) | (donnees[position + 3] & 255);
                if (longueur < 2 || position + 2 + longueur > donnees.length) {return null;}
                boolean ancienXmp = false;
                if (marqueur == 225) {ancienXmp = correspond(donnees, position + 4, SIGNATURE_XMP_JPEG);}
                if (!ancienXmp) {
                    output.write(donnees, position, longueur + 2);}
                position += longueur + 2;
            }
            // Ajouter le nouveau bloc XMP.
            output.write(segment.toByteArray());
            // Copier le reste du JPEG.
            output.write(donnees, position, donnees.length - position);
            return output.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }
    // --- EXTRACTION DE LA DESCRIPTION XML --- //
    private static String extraireDescriptionXml(String xml) {
        if (xml == null || xml.isEmpty()) {return "";}
        try {
            // 1. Chercher le bloc dc:description.
            Pattern blocDescription = Pattern.compile("<(?:dc:)?description\\b[^>]*>(.*?)</(?:dc:)?description>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
            Matcher bloc = blocDescription.matcher(xml);
            while (bloc.find()) {
                String contenu = bloc.group(1);
                // 2. Chercher en priorité la valeur x-default.
                Pattern patternDefaut = Pattern.compile("<(?:rdf:)?li\\b[^>]*xml:lang\\s*=\\s*[\"']x-default[\"'][^>]*>(.*?)</(?:rdf:)?li>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
                Matcher matcher = patternDefaut.matcher(contenu);
                if (matcher.find()) {return nettoyerTexteXml(matcher.group(1));}
                // 3. Sinon, chercher une valeur rdf:li dans ce bloc.
                Pattern patternLi = Pattern.compile("<(?:rdf:)?li\\b[^>]*>(.*?)</(?:rdf:)?li>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
                matcher = patternLi.matcher(contenu);
                if (matcher.find()) {return nettoyerTexteXml(matcher.group(1));}
                // 4. Description directement textuelle.
                String texte = nettoyerTexteXml(contenu);
                if (!texte.isEmpty()) {return texte;}
            }
        } catch (Exception e) {}
        return "";
    }
    // --- NETTOYAGE DU TEXTE XML --- //
    private static String nettoyerTexteXml(String texte) {
        if (texte == null) {return "";}
        texte = texte.replaceAll("<[^>]+>", "");
        texte = texte.replace("&#xA;", "\n");
        texte = texte.replace("&#xD;", "\r");
        texte = texte.replace("&#10;", "\n");
        texte = texte.replace("&#13;", "\r");
        texte = texte.replace("&lt;", "<");
        texte = texte.replace("&gt;", ">");
        texte = texte.replace("&quot;", "\"");
        texte = texte.replace("&apos;", "'");
        texte = texte.replace("&amp;", "&");
        texte = texte.replace("&#x9;", "\t");
        texte = texte.replace("&#9;", "\t");
        return texte.trim();
    }
    // --- CREATION DU XMP --- //
    private static String creerXmp(String description) {
        if (description == null) {description = "";}
        String texte = echapperXml(description);
        StringBuilder xml = new StringBuilder();
        xml.append("<?xpacket begin=\"﻿\" ");
        xml.append("id=\"W5M0MpCehiHzreSzNTczkc9d\"?>");
        xml.append("<x:xmpmeta xmlns:x=\"adobe:ns:meta/\">");
        xml.append("<rdf:RDF ");
        xml.append("xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">");
        xml.append("<rdf:Description rdf:about=\"\" ");
        xml.append("xmlns:dc=\"http://purl.org/dc/elements/1.1/\">");
        xml.append("<dc:description>");
        xml.append("<rdf:Alt>");
        xml.append("<rdf:li xml:lang=\"x-default\">");
        xml.append(texte);
        xml.append("</rdf:li>");
        xml.append("</rdf:Alt>");
        xml.append("</dc:description>");
        xml.append("</rdf:Description>");
        xml.append("</rdf:RDF>");
        xml.append("</x:xmpmeta>");
        xml.append("<?xpacket end=\"w\"?>");
        return xml.toString();
    }
    private static String echapperXml(String texte) {
        texte = texte.replace("&", "&amp;");
        texte = texte.replace("<", "&lt;");
        texte = texte.replace(">", "&gt;");
        texte = texte.replace("\"", "&quot;");
        texte = texte.replace("'", "&apos;");
        return texte;
    }
    private static String normaliser(String texte) {
        if (texte == null) {return "";}
        return texte.trim();
    }
    // --- OUTILS BINAIRES PNG --- //
    private static long lireInt(byte[] donnees, int position) {
        return
            ((long) (donnees[position] & 255) << 24)
            | ((long) (donnees[position + 1] & 255) << 16)
            | ((long) (donnees[position + 2] & 255) << 8)
            | ((long) (donnees[position + 3] & 255));
    }
    private static void ecrireInt(ByteArrayOutputStream output, int valeur) throws Exception {
        output.write((valeur >> 24) & 255);
        output.write((valeur >> 16) & 255);
        output.write((valeur >> 8) & 255);
        output.write(valeur & 255);
    }
    // --- COMPARAISON DE SIGNATURE --- //
    private static boolean correspond(byte[] donnees, int position, String signature) {
        byte[] attendu = signature.getBytes(UTF8);
        if (position < 0 || position + attendu.length > donnees.length) {return false;}
        for (int i = 0; i < attendu.length; i++) {
            if (donnees[position + i] != attendu[i]) {return false;}
        }
        return true;
    }
}

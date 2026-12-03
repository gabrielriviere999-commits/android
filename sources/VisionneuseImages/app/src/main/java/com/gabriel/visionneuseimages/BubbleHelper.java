package com.gabriel.visionneuseimages;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Person;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ClipData;
import android.net.Uri;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Build;
import java.util.ArrayList;
import java.util.Collections;
public class BubbleHelper {
    private static final String CHANNEL_ID = "visionneuse_bulle";
    private static final String SHORTCUT_ID = "visionneuse_bulle_shortcut";
    private static final int NOTIFICATION_ID = 1001;
    public static void creerBulle(Context context) {
        creerBulle(context, null);
    }
    public static void creerBulle(Context context, Intent fichierIntent) {
        if (Build.VERSION.SDK_INT < 30) {return;}
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Visionneuse en bulle", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Visionneuse d'images en bulle");
        channel.setAllowBubbles(true);
        manager.createNotificationChannel(channel);
        // Intent destiné à l'activité de la bulle
        Intent intent = new Intent(context, BubbleActivity.class);
        intent.setAction("OPEN_BUBBLE");
        if (fichierIntent != null) {
            ArrayList<Uri> fichiers = new ArrayList<Uri>();
            Uri uri = fichierIntent.getData();
            if (uri != null) {fichiers.add(uri);}
            // Partage d'un fichier
            if (Intent.ACTION_SEND.equals(fichierIntent.getAction())) {
                Uri u = (Uri) fichierIntent.getParcelableExtra(Intent.EXTRA_STREAM);
                if (u != null && !fichiers.contains(u)) {fichiers.add(u);}
            }
            // Partage de plusieurs fichiers
            if (Intent.ACTION_SEND_MULTIPLE.equals(fichierIntent.getAction())) {
                ArrayList<Uri> liste = fichierIntent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (liste != null) {
                    for (int i = 0; i < liste.size(); i++) {
                        Uri u = liste.get(i);
                        if (u != null && !fichiers.contains(u)) {fichiers.add(u);}
                    }
                }
            }
            // Récupérer également ClipData
            ClipData clip = fichierIntent.getClipData();
            if (clip != null) {
                for (int i = 0; i < clip.getItemCount(); i++) {
                    Uri u = clip.getItemAt(i).getUri();
                    if (u != null && !fichiers.contains(u)) {fichiers.add(u);}
                }
            }
            ArrayList<String> fichiersTexte = new ArrayList<String>();
            for (int i = 0; i < fichiers.size(); i++) {fichiersTexte.add(fichiers.get(i).toString());}
            if (fichiersTexte.size() > 0) {
                String[] tableauFichiers = fichiersTexte.toArray(new String[fichiersTexte.size()]);
                intent.putExtra("FICHIERS_URI", tableauFichiers);
            }
            if (fichierIntent.getType() != null) {
                intent.putExtra("FICHIER_TYPE", fichierIntent.getType());
            }
            intent.putExtra("FICHIER_ACTION", fichierIntent.getAction());
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        // Création ou mise à jour du raccourci
        ShortcutInfo shortcut = new ShortcutInfo.Builder(context, SHORTCUT_ID)
            .setShortLabel("Visionneuse")
            .setLongLabel("Visionneuse d'images")
            .setIcon(
            Icon.createWithResource(context, R.drawable.ic_launcher))
            .setIntent(intent)
            .setActivity(
            new ComponentName(context, BubbleLauncherActivity.class))
            .setLongLived(true)
            .setCategories(
            Collections.singleton("android.shortcut.conversation"))
            .build();
        ShortcutManager shortcutManager = (ShortcutManager) context.getSystemService(Context.SHORTCUT_SERVICE);
        if (shortcutManager.getDynamicShortcuts().size() == 0) {shortcutManager.addDynamicShortcuts(Collections.singletonList(shortcut));}
        else {shortcutManager.updateShortcuts(Collections.singletonList(shortcut));}
        // Personne associée à la conversation
        Person personne = new Person.Builder()
            .setName("Visionneuse d'images")
            .setImportant(true)
            .build();
        // Configuration de la bulle
        Notification.BubbleMetadata bubble = new Notification.BubbleMetadata.Builder(SHORTCUT_ID)
            .setDesiredHeight(700)
            .setAutoExpandBubble(true)
            .build();
        // Création de la notification
        Notification notification = new Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Visionneuse d'images")
            .setContentText(
            fichierIntent != null
            ? "Ouverture des fichiers dans la visionneuse"
            : "Ouvrir la visionneuse"
        )
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setShortcutId(SHORTCUT_ID)
            .setStyle(
            new Notification.MessagingStyle(personne)
            .addMessage("Visionneuse d'image prête", System.currentTimeMillis(), personne)
        )
            .setBubbleMetadata(bubble)
            .setShowWhen(false)
            .build();
        manager.notify(NOTIFICATION_ID, notification);
    }
}

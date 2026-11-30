package com.gabriel.editeurtexte;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Person;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Build;
import java.util.Collections;
public class BubbleHelper {
    private static final String CHANNEL_ID = "editeur_bulle";
    private static final String SHORTCUT_ID = "editeur_bulle_shortcut";
    private static final int NOTIFICATION_ID = 1001;
    public static void creerBulle(Context context) {creerBulle(context, null);}
    public static void creerBulle(Context context, Intent fichierIntent) {
        if (Build.VERSION.SDK_INT < 30) {return;}
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        // Création du canal de notification
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Éditeur en bulle", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Éditeur de texte en bulle");
        channel.setAllowBubbles(true);
        manager.createNotificationChannel(channel);
        // Intent destiné à l'activité de la bulle
        Intent intent = new Intent(context, BubbleActivity.class);
        intent.setAction("OPEN_BUBBLE");
        if (fichierIntent != null) {
            Uri uriFichier = fichierIntent.getData();
            // Récupérer également les fichiers partagés
            if (uriFichier == null &&
                Intent.ACTION_SEND.equals(fichierIntent.getAction())) {
                Object extra = fichierIntent.getParcelableExtra(Intent.EXTRA_STREAM);
                if (extra instanceof Uri) {uriFichier = (Uri) extra;}
            }
            if (uriFichier != null) {intent.putExtra("FICHIER_URI", uriFichier.toString());}
            if (fichierIntent.getType() != null) {intent.putExtra("FICHIER_TYPE", fichierIntent.getType());}
            intent.putExtra("FICHIER_ACTION", fichierIntent.getAction());
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // Création ou mise à jour du raccourci
        ShortcutInfo shortcut = new ShortcutInfo.Builder(context, SHORTCUT_ID)
            .setShortLabel("Éditeur")
            .setLongLabel("Éditeur de texte")
            .setIcon(Icon.createWithResource(context, R.drawable.ic_launcher))
            .setIntent(intent)
            .setActivity(new ComponentName(context, BubbleLauncherActivity.class))
            .setLongLived(true)
            .setCategories(
            Collections.singleton("android.shortcut.conversation"))
            .build();
        ShortcutManager shortcutManager = (ShortcutManager) context.getSystemService(Context.SHORTCUT_SERVICE);
        if (shortcutManager.getDynamicShortcuts().size() == 0) {shortcutManager.addDynamicShortcuts(Collections.singletonList(shortcut));}
        else {shortcutManager.updateShortcuts(Collections.singletonList(shortcut));}
        // Personne associée à la conversation
        Person personne = new Person.Builder()
            .setName("Éditeur de texte")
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
            .setContentTitle("Éditeur de texte")
            .setContentText(
            fichierIntent != null
            ? "Ouverture du fichier dans l'éditeur"
            : "Ouvrir l'éditeur"
        )
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setShortcutId(SHORTCUT_ID)
            .setStyle(
            new Notification.MessagingStyle(personne)
            .addMessage("Éditeur prêt", System.currentTimeMillis(), personne)
        )
            .setBubbleMetadata(bubble)
            .setShowWhen(false)
            .build();
        // Affichage de la bulle
        manager.notify(NOTIFICATION_ID, notification);
    }
}

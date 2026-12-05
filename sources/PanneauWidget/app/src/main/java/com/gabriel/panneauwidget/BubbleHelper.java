package com.gabriel.panneauwidget;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Person;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Build;
import java.util.Collections;
public final class BubbleHelper {
    private static final String CHANNEL_ID = "panneau_widget_bulle";
    private static final String SHORTCUT_ID = "panneau_widget_bulle_shortcut";
    private static final int NOTIFICATION_ID = 1001;
    private BubbleHelper() {
        // Classe utilitaire : aucune instance nécessaire.
    }
    // Crée ou actualise la notification permettant d'ouvrir le panneau widgets dans une bulle Android.
    public static void creerBulle(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {return;}
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {return;}
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "panneau widgets en bulle", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Accès au panneau widgets depuis une bulle Android");
        channel.setAllowBubbles(true);
        notificationManager.createNotificationChannel(channel);
        // Activité affichée lorsque l'utilisateur ouvre la bulle.
        Intent bubbleIntent = new Intent(context, BubbleActivity.class);
        bubbleIntent.setAction("com.gabriel.panneauwidget.OPEN_BUBBLE");
        bubbleIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        // Raccourci dynamique associé à la bulle.
        ShortcutInfo shortcut = new ShortcutInfo.Builder(context, SHORTCUT_ID)
            .setShortLabel("Widgets")
            .setLongLabel("Ouvrir le panneau widgets")
            .setIcon(Icon.createWithResource(context, R.drawable.ic_launcher))
            .setIntent(bubbleIntent)
            .setActivity(new ComponentName(context, BubbleActivity.class))
            .setLongLived(true)
            .setCategories(Collections.singleton("android.shortcut.conversation"))
            .build();
        ShortcutManager shortcutManager = (ShortcutManager) context.getSystemService(Context.SHORTCUT_SERVICE);
        if (shortcutManager == null) {return;}
        if (shortcutManager.getDynamicShortcuts().isEmpty()) {shortcutManager.addDynamicShortcuts(Collections.singletonList(shortcut));}
        else {shortcutManager.updateShortcuts(Collections.singletonList(shortcut));}
        Person personne = new Person.Builder()
            .setName("panneau widgets")
            .setImportant(true)
            .build();
        Notification.BubbleMetadata bubbleMetadata =
            new Notification.BubbleMetadata.Builder(SHORTCUT_ID)
            .setDesiredHeight(700)
            .setAutoExpandBubble(true)
            .build();
        Notification notification = new Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("panneau widgets")
            .setContentText("Ouvrir le panneau widgets")
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setShortcutId(SHORTCUT_ID)
            .setStyle(new Notification.MessagingStyle(personne)
            .addMessage("Votre panneau widgets est prêt", System.currentTimeMillis(), personne))
            .setBubbleMetadata(bubbleMetadata)
            .setShowWhen(false)
            .build();
        notificationManager.notify(NOTIFICATION_ID, notification);
    }
}

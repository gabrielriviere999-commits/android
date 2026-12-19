package com.gabriel.clavierbluetooth;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
/* Activité principale, réduite au strict minimum : elle crée les
 * composants (routeur d'entrées, contrôleurs Bluetooth/WiFi, actions
 * GAMING, interface) et délègue tout le travail à eux.
 * Découpage :
 *  - InputRouter        : état des touches/boutons et aiguillage HID/WiFi
 *  - KeyboardUi         : construction de l'interface et des touches
 *  - KeyboardLayouts    : dispositions AZERTY / QWERTY / GAMING
 *  - GamingActions      : actions GAMING personnalisables (modèle + JSON + UI)
 *  - BluetoothController: section Bluetooth HID et connexion au service
 *  - WifiController     : section Wi-Fi (serveur Python) et reconnexion
 *  - PavetactileView    : pavé tactile (souris)
 *  - JoystickGaming     : joysticks du mode GAMING
 *  - UiHelper, KeySpec, InputSender : petits utilitaires partagés */
public class MainActivity extends Activity {
    public static final String PREFS = "clavier_bluetooth";
    public static final String PREF_MODE_WIFI = "mode_wifi";
    private InputRouter router;
    private BluetoothController bluetooth;
    private WifiController wifi;
    private GamingActions actions;
    private KeyboardUi ui;
    /* Le service demande la fermeture de l'activité via cette action. */
    private BroadcastReceiver fermetureReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            if (BluetoothHidService.ACTION_FERMER.equals(intent.getAction())) {finish();}
        }
    };
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        registerReceiver(fermetureReceiver, new IntentFilter(BluetoothHidService.ACTION_FERMER));
        router = new InputRouter();
        router.setModeWifi(getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(PREF_MODE_WIFI, false));
        bluetooth = new BluetoothController(this, router);
        wifi = new WifiController(this, router);
        actions = new GamingActions(this, router);
        actions.charger();
        ui = new KeyboardUi(this, router, bluetooth, wifi, actions);
        ui.creerInterface();
        if (router.isModeWifi() && wifi.estConnexionAutoCochee()) {wifi.programmerConnexion(1000);}
        bluetooth.initialiser();
    }
    /* Quitte complètement l'application : ferme l'activité, le service
     * et la notification. Réutilise l'action ACTION_FERMER du service. */
    public void quitter() {
        router.relacherTout();
        wifi.deconnecter();
        bluetooth.quitterApplication();
        finish();
    }
    public void afficher(String texte) {ui.afficher(texte);}
    public void afficherConnexion(String texte) {bluetooth.afficherConnexion(texte);}
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        bluetooth.onResultatActivite(requestCode, resultCode);
    }
    @Override
    protected void onPause() {
        /* Relâche les touches pour éviter une touche bloquée. Le service HID reste actif en arrière-plan. */
        router.relacherTout();
        super.onPause();
    }
    @Override
    protected void onDestroy() {
        router.relacherTout();
        bluetooth.detruire();
        wifi.detruire();
        try {unregisterReceiver(fermetureReceiver);}
        catch (Exception e) {}
        super.onDestroy();
    }
}
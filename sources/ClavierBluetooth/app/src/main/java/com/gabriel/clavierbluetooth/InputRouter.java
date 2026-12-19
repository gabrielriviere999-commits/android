package com.gabriel.clavierbluetooth;
import android.view.View;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
/* Aiguille les entrées (clavier, souris) vers le HID Bluetooth ou le
 * serveur WiFi selon le mode actif, et conserve l'état des touches
 * enfoncées, des boutons de souris et du verrouillage du défilement. */
public class InputRouter implements InputSender {
    private BluetoothHidService hidService;
    private final WifiClient clientWifi = new WifiClient();
    private boolean modeWifi = false;
    /* Touches actuellement enfoncées, par vue d'origine. */
    public final HashMap<View, KeySpec> touchesActives = new HashMap<View, KeySpec>();
    /* Nombre de joysticks actifs ; le pavé tactile et les joysticks
     * partagent le verrouillage du ScrollView. */
    private int joysticksActifs = 0;
    private boolean paveActif = false;
    /* État des boutons de souris maintenus. */
    private boolean boutonGauche = false;
    private boolean boutonDroit = false;
    private boolean boutonMolette = false;
    private boolean doubleClicGlisse = false;
    private boolean doubleClicDroitGlisse = false;
    private long dernierTapDeuxDoigts = 0;
    public void setHidService(BluetoothHidService service) {hidService = service;}
    public BluetoothHidService getHidService() {return hidService;}
    public WifiClient clientWifi() {return clientWifi;}
    public void setModeWifi(boolean wifi) {modeWifi = wifi;}
    public boolean isModeWifi() {return modeWifi;}
    public void enregistrerTouche(View vue, KeySpec spec) {touchesActives.put(vue, spec);}
    public void relacherTouche(View vue) {touchesActives.remove(vue);}
    public boolean interactionTactileActive() {return joysticksActifs > 0 || paveActif;}
    public void setPaveActif(boolean actif) {paveActif = actif;}
    /* Retourne true si c'est le premier joystick actif. */
    public boolean joystickAjoute() {joysticksActifs++; return joysticksActifs == 1;}
    /* Retourne true s'il ne reste plus aucun joystick actif. */
    public boolean joystickRetire() {if (joysticksActifs > 0) {joysticksActifs--;} return joysticksActifs == 0;}
    public void setBoutonGauche(boolean maintenu) {boutonGauche = maintenu;}
    public void setBoutonDroit(boolean maintenu) {boutonDroit = maintenu;}
    public void setBoutonMolette(boolean maintenu) {boutonMolette = maintenu;}
    public void setDoubleClicGlisse(boolean actif) {doubleClicGlisse = actif;}
    public boolean getDoubleClicGlisse() {return doubleClicGlisse;}
    public boolean getDoubleClicDroitGlisse() {return doubleClicDroitGlisse;}
    public void setDoubleClicDroitGlisse(boolean actif) {
        doubleClicDroitGlisse = actif;
        if (actif) {dernierTapDeuxDoigts = 0;}
    }
    public void memoriserTapDeuxDoigts(long heure) {dernierTapDeuxDoigts = heure;}
    public long getDernierTapDeuxDoigts() {return dernierTapDeuxDoigts;}
    public int pavBoutonsActifs() {
        int boutons = 0;
        if (boutonGauche || doubleClicGlisse) {boutons |= 1;}
        if (boutonDroit || doubleClicDroitGlisse) {boutons |= 2;}
        if (boutonMolette) {boutons |= 4;}
        return boutons;
    }
    public void envoyerSouris(int boutons, int dx, int dy, int wheel) {envoyerSouris(boutons, dx, dy, wheel, 0);}
    public void envoyerSouris(int boutons, int dx, int dy, int wheel, int pan) {
        if (dx > 32767) dx = 32767;
        if (dx < -32768) dx = -32768;
        if (dy > 32767) dy = 32767;
        if (dy < -32768) dy = -32768;
        if (wheel > 127) wheel = 127;
        if (wheel < -127) wheel = -127;
        if (pan > 127) pan = 127;
        if (pan < -127) pan = -127;
        if (modeWifi) {
            clientWifi.envoyerSouris(boutons, dx, dy, wheel, pan);
            return;
        }
        if (hidService == null) return;
        byte[] rapport = new byte[7];
        rapport[0] = (byte) boutons;
        rapport[1] = (byte) (dx & 255);
        rapport[2] = (byte) ((dx >> 8) & 255);
        rapport[3] = (byte) (dy & 255);
        rapport[4] = (byte) ((dy >> 8) & 255);
        rapport[5] = (byte) wheel;
        rapport[6] = (byte) pan;
        hidService.sendMouseReport(rapport);
    }
    /* Envoi du rapport HID à partir des touches enfoncées. */
    public void envoyerRapportClavier() {
        int modificateurs = 0;
        HashSet<Integer> usages = new HashSet<Integer>();
        Iterator<KeySpec> it = touchesActives.values().iterator();
        while (it.hasNext()) {
            KeySpec spec = it.next();
            modificateurs |= spec.modifier;
            if (spec.usage != 0) {usages.add(Integer.valueOf(spec.usage));}
        }
        envoyerClavier(modificateurs, usages);
    }
    public void envoyerClavier(int modificateurs, HashSet<Integer> usages) {
        if (modeWifi) {
            clientWifi.envoyerClavier(modificateurs, usages);
            return;
        }
        if (hidService == null) {return;}
        byte[] rapport = new byte[8];
        rapport[0] = (byte) modificateurs;
        if (usages.size() > 6) {
            for (int i = 2; i < 8; i++) {rapport[i] = 0x01;}
        } else {
            int index = 2;
            Iterator<Integer> keys = usages.iterator();
            while (keys.hasNext() && index < 8) {
                rapport[index] = (byte) keys.next().intValue();
                index++;
            }
        }
        hidService.sendReport(rapport);
    }
    /* Relâche toutes les touches et boutons, sans arrêter le service HID. */
    public void relacherTout() {
        touchesActives.clear();
        boutonGauche = false;
        boutonDroit = false;
        boutonMolette = false;
        doubleClicGlisse = false;
        doubleClicDroitGlisse = false;
        dernierTapDeuxDoigts = 0;
        if (modeWifi) {clientWifi.relacherTout();}
        if (hidService != null) {
            hidService.sendReport(new byte[8]);
            envoyerSouris(0, 0, 0, 0);
        }
    }
}
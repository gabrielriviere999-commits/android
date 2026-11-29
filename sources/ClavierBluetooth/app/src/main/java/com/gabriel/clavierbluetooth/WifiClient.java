package com.gabriel.clavierbluetooth;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
/* Client WiFi du serveur Python "server_wifi.py" (a lancer sur le PC). Protocole maison tres simple :
 *  - TCP sur le port 9798.
 *  - Chaque message = une ligne UTF-8 terminee par \n.
 *  - Connexion : client -> "HELLO", serveur -> "OK".
 *  - Commandes :
 *      "MouseMove dx,dy"        deplacement relatif de la souris
 *      "MouseScroll n"          molette verticale (n positif = vers le haut)
 *      "MouseScrollX n"         molette horizontale (n positif = vers la droite)
 *      "MouseDown b"/"MouseUp b"  b = 1 gauche, 2 droit, 3 milieu
 *      "SpecialKey Down <nom>"  touche enfoncee
 *      "SpecialKey Up <nom>"    touche relachee
 *      "SpecialKey Tap <nom>"   appui + relachement
 *      "TypeString <texte>"     texte unicode
 *      "PING"                   maintien de la connexion (sans reponse)
 *      "Quit"                   deconnexion propre
 * IMPORTANT : Android interdit toute operation reseau sur le thread
 * de l'interface (NetworkOnMainThreadException). L'interface ne fait
 * donc que deposer les messages dans une file (fileEnvoi), et un fil
 * d'ecriture dedie (filEcriture) les envoie reellement au serveur.
 * Ce meme fil emet un "PING" quand la file reste vide 600 ms, ce qui
 * garde la connexion ouverte. */
public class WifiClient {
    public interface Listener {void onStatus(String message);}
    public static final int PORT = 9798;
    private Socket socket;
    private DataInputStream entree;
    private DataOutputStream sortie;
    private Thread filEcriture = null;
    private volatile boolean connecte = false;
    private final Object verrouEcriture = new Object();
    private final LinkedBlockingQueue<String> fileEnvoi = new LinkedBlockingQueue<String>();
    private volatile Listener listenerActif = null;
    /* Etats precedents, pour n'envoyer que les changements. */
    private int modificateursPrecedents = 0;
    private int boutonsSourisPrecedents = 0;
    private final HashSet<Integer> touchesPrecedentes = new HashSet<Integer>();
    /* Nom d'un modificateur HID pour le serveur. */
    private static String nomModificateur(int bit) {
        switch (bit) {
            case 0x01: return "Ctrl";
            case 0x02: return "Shift";
            case 0x04: return "Alt";
            case 0x08: return "Win";
            case 0x10: return "Ctrl_R";
            case 0x20: return "Shift_R";
            case 0x40: return "Menu"; /* AltGr sur le serveur */
            default:   return null;
        }
    }
    /* Nom d'une touche pour le serveur, a partir de l'usage HID utilise par le reste de l'application. Toutes les touches de l'interface (AZERTY, QWERTY et GAMING) sont couvertes :   - 0x64 = touche >/< (a gauche de Maj droit)   - 0x65 = touche Menu (a cote d'AltGr) */
    public static String nomTouche(int usage) {
        if (usage >= 0x04 && usage <= 0x1D) {
            /* Lettres : l'usage HID 0x04 = 'a' ... 0x1D = 'z'. */
            return String.valueOf((char) ('a' + (usage - 0x04)));
        }
        if (usage >= 0x1E && usage <= 0x27) {
            /* Chiffres : l'usage 0x1E = '1' ... 0x27 = '0'. */
            if (usage == 0x27) return "0";
            return String.valueOf((char) ('1' + (usage - 0x1E)));
        }
        if (usage >= 0x59 && usage <= 0x61) {
            /* Pave numerique 1..9 : noms dedies, le serveur les mappe sur les VRAIES touches du pavé (VK 0x61..0x69). */
            return "Numpad" + (usage - 0x59 + 1);
        }
        if (usage >= 0x3A && usage <= 0x45) {
            /* F1..F12. */
            return "F" + (usage - 0x39);
        }
        switch (usage) {
            case 0x28: return "Return";
            case 0x29: return "Esc";
            case 0x2A: return "BackSpace";
            case 0x2B: return "Tab";
            case 0x2C: return "Space";
            case 0x2D: return "-";
            case 0x2E: return "=";
            case 0x2F: return "[";
            case 0x30: return "]";
            case 0x31: return "\\";
            case 0x33: return ";";
            case 0x34: return "'";
            case 0x35: return "#";
            case 0x36: return ",";
            case 0x37: return ".";
            case 0x38: return "/";
            case 0x39: return "Caps";
            case 0x49: return "Insert";
            case 0x4A: return "Home";
            case 0x4B: return "PgU";
            case 0x4C: return "Delete";
            case 0x4D: return "End";
            case 0x4E: return "PgD";
            case 0x4F: return "Right";
            case 0x50: return "Left";
            case 0x51: return "Down";
            case 0x52: return "Up";
            case 0x53: return "NumLock";
            case 0x54: return "NumpadDivide";
            case 0x55: return "NumpadMultiply";
            case 0x56: return "NumpadSubtract";
            case 0x57: return "NumpadAdd";
            case 0x58: return "NumpadEnter";
            case 0x62: return "Numpad0";
            case 0x63: return "NumpadDecimal";
            case 0x64: return "IntlBackslash";
            case 0x65: return "ContextMenu";
            default:   return null;
        }
    }
    /* --- Connexion --- */
    public boolean estConnecte() {return connecte;}
    /* Connexion en arriere-plan : le resultat arrive via le listener (appele depuis le thread reseau, pas depuis l'UI). */
    public void connecter(final String hote, final Listener listener) {
        listenerActif = listener;
        new Thread(new Runnable() {
            public void run() {
                try {
                    connecterSync(hote);
                    notifier(listenerActif, "Connecté au PC " + hote + " en WiFi.");
                } catch (Exception e) {
                    fermer();
                    notifier(listener, "Erreur WiFi : " + e.getMessage());
                }
            }
        }).start();
    }
    private void connecterSync(String hote) throws Exception {
        socket = new Socket();
        socket.connect(new InetSocketAddress(hote, PORT), 4000);
        socket.setTcpNoDelay(true);
        socket.setSoTimeout(4000);
        entree = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        sortie = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        /* Poignee de main : le serveur confirme qu'il est la. On est encore sur le thread de connexion, donc l'ecriture directe est autorisee. */
        ecrireDirect("HELLO");
        String reponse = lireLigne();
        if (reponse == null || !reponse.startsWith("OK")) {throw new Exception("pas de serveur clavier sur " + hote + " (port " + PORT + ")");}
        socket.setSoTimeout(0);
        connecte = true;
        fileEnvoi.clear();
        /* Fil d'ecriture unique : il prend les messages dans la file
         * et les ecrit sur le socket. La file etant vide quand on
         * n'utilise pas le clavier, il emet un "PING" toutes les
         * 600 ms pour garder la connexion ouverte (le serveur n'ecrit
         * jamais apres "OK", donc aucune reponse n'est attendue). */
        filEcriture = new Thread(new Runnable() {
            public void run() {
                try {
                    while (connecte) {
                        String message = fileEnvoi.poll(600, TimeUnit.MILLISECONDS);
                        if (!connecte) {break;}
                        if (message == null) {message = "PING";}
                        ecrireDirect(message);
                    }
                } catch (Exception e) {
                    if (connecte) {
                        connecte = false;
                        Listener l = listenerActif;
                        fermer();
                        notifier(l, "Erreur WiFi : " + e.getMessage());
                    }
                }
            }
        });
        filEcriture.setDaemon(true);
        filEcriture.start();
    }
    public void deconnecter() {
        if (connecte) {
            /* Laisse le fil d'ecriture envoyer le "Quit" proprement. */
            fileEnvoi.offer("Quit");
            try {Thread.sleep(150);}
            catch (Exception e) {}
        }
        fermer();
    }
    private synchronized void fermer() {
        connecte = false;
        fileEnvoi.clear();
        try {if (socket != null) socket.close();}
        catch (Exception e) {}
        socket = null;
        entree = null;
        sortie = null;
        filEcriture = null;
        listenerActif = null;
        touchesPrecedentes.clear();
        modificateursPrecedents = 0;
        boutonsSourisPrecedents = 0;
    }
    private void notifier(Listener listener, String message) {
        if (listener != null) {listener.onStatus(message);}
    }
    /* --- Envoi clavier / souris --- */
    /* N'envoie que les differences par rapport a l'etat precedent (Down quand une touche s'ajoute, Up quand elle disparait), exactement comme un vrai clavier. */
    public void envoyerClavier(int modificateurs, Set<Integer> usages) {
        if (!connecte) return;
        int apparitions = modificateurs & ~modificateursPrecedents;
        int disparitions = modificateursPrecedents & ~modificateurs;
        for (int bit = 0; bit < 8; bit++) {
            int masque = 1 << bit;
            String nom = nomModificateur(masque);
            if (nom == null) continue;
            if ((apparitions & masque) != 0) {ecrire("SpecialKey Down " + nom);}
            if ((disparitions & masque) != 0) {ecrire("SpecialKey Up " + nom);}
        }
        Iterator<Integer> it = usages.iterator();
        while (it.hasNext()) {
            Integer usage = it.next();
            if (!touchesPrecedentes.contains(usage)) {
                String nom = nomTouche(usage.intValue());
                if (nom != null) {ecrire("SpecialKey Down " + nom);}
                touchesPrecedentes.add(usage);
            }
        }
        Iterator<Integer> anciennes = touchesPrecedentes.iterator();
        while (anciennes.hasNext()) {
            Integer usage = anciennes.next();
            if (!usages.contains(usage)) {
                String nom = nomTouche(usage.intValue());
                if (nom != null) {ecrire("SpecialKey Up " + nom);}
                anciennes.remove();
            }
        }
        modificateursPrecedents = modificateurs;
    }
    /* boutons : bits 1 (gauche), 2 (droit), 4 (molette), comme dans le reste de l'application. */
    public void envoyerSouris(int boutons, int dx, int dy, int wheel) {envoyerSouris(boutons, dx, dy, wheel, 0);}
    /* pan positif = défilement horizontal vers la droite. */
    public void envoyerSouris(int boutons, int dx, int dy,
                              int wheel, int pan) {
        if (!connecte) return;
        if (dx != 0 || dy != 0) {ecrire("MouseMove " + dx + "," + dy);}
        /* Positif = vers le haut (le serveur gere le signe). */
        if (wheel != 0) {ecrire("MouseScroll " + wheel);}
        if (pan != 0) {ecrire("MouseScrollX " + pan);}
        int apparitions = boutons & ~boutonsSourisPrecedents;
        int disparitions = boutonsSourisPrecedents & ~boutons;
        if ((apparitions & 1) != 0) ecrire("MouseDown 1");
        if ((apparitions & 2) != 0) ecrire("MouseDown 2");
        if ((apparitions & 4) != 0) ecrire("MouseDown 3");
        if ((disparitions & 1) != 0) ecrire("MouseUp 1");
        if ((disparitions & 2) != 0) ecrire("MouseUp 2");
        if ((disparitions & 4) != 0) ecrire("MouseUp 3");
        boutonsSourisPrecedents = boutons;
    }
    /* Relache tout ce qui etait maintenu. */
    public void relacherTout() {
        if (!connecte) {
            touchesPrecedentes.clear();
            modificateursPrecedents = 0;
            boutonsSourisPrecedents = 0;
            return;
        }
        envoyerClavier(0, new HashSet<Integer>());
        envoyerSouris(0, 0, 0, 0);
    }
    /* Envoie un texte complet au PC, y compris les retours a la ligne.
     * Base64 evite que les sauts de ligne du texte coupent la commande TCP.
     * NO_WRAP garantit que l'encodage reste sur une seule ligne. */
    public boolean envoyerTexte(String texte) {
        if (!connecte || texte == null || texte.length() == 0) {return false;}
        try {
            String encode = android.util.Base64.encodeToString(texte.getBytes("UTF-8"), android.util.Base64.NO_WRAP);
            fileEnvoi.offer("TypeString64 " + encode);
            return true;
        } catch (Exception e) {return false;}
    }
    /* --- Codage des messages --- */
    /* Depose un message dans la file d'envoi. Appelable depuis le thread de l'interface : aucune operation reseau ici. */
    private void ecrire(String texte) {
        if (!connecte) {return;}
        fileEnvoi.offer(texte);
    }
    /* Ecriture reelle sur le socket. Reserve au fil d'ecriture et au thread de connexion (jamais le thread de l'interface). */
    private void ecrireDirect(String texte) throws Exception {
        synchronized (verrouEcriture) {
            sortie.write((texte + "\n").getBytes("UTF-8"));
            sortie.flush();
        }
    }
    private String lireLigne() throws Exception {
        StringBuilder ligne = new StringBuilder();
        int octet = entree.read();
        while (octet > 0 && octet != '\n') {
            ligne.append((char) octet);
            octet = entree.read();
        }
        if (octet < 0 && ligne.length() == 0) {return null;}
        return ligne.toString();
    }
}
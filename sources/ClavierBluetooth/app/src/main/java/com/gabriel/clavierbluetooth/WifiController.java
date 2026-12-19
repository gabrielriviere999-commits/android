package com.gabriel.clavierbluetooth;
import android.graphics.Color;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
/* Mode Wi-Fi : connexion au serveur Python server_wifi.py (port 9798)
 * lancé sur le PC, champ IP, envoi de texte et reconnexion automatique. */
public class WifiController {
    private static final String PREF_IP_WIFI = "ip_wifi";
    private static final String PREF_WIFI_AUTO = "wifi_connexion_auto";
    private final MainActivity activity;
    private final InputRouter router;
    private KeyboardUi ui;
    private final Handler wifiHandler = new Handler();
    private boolean wifiConnexionEnCours = false;
    private CheckBox caseConnexionAutoWifi;
    private EditText champIp;
    public WifiController(MainActivity activity, InputRouter router) {
        this.activity = activity;
        this.router = router;
    }
    /* Référence à l'interface, pour sélectionner le mode Wi-Fi. */
    public void setUi(KeyboardUi ui) {this.ui = ui;}
    public boolean estConnexionAutoCochee() {
        return caseConnexionAutoWifi != null && caseConnexionAutoWifi.isChecked();
    }
    /* Construit le contenu de la section Wi-Fi. */
    public void creerSection(LinearLayout sectionWifi) {
        UiHelper.ajouterTitreDans(activity, sectionWifi, "Wi-Fi (serveur Python)");
        caseConnexionAutoWifi = new CheckBox(activity);
        caseConnexionAutoWifi.setText("Connexion automatique");
        caseConnexionAutoWifi.setTextColor(Color.WHITE);
        caseConnexionAutoWifi.setChecked(activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).getBoolean(PREF_WIFI_AUTO, false));
        sectionWifi.addView(caseConnexionAutoWifi);
        caseConnexionAutoWifi.setOnCheckedChangeListener(
            new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).edit()
                        .putBoolean(PREF_WIFI_AUTO, isChecked)
                        .apply();
                    if (isChecked && router.isModeWifi()) {programmerConnexion(500);}
                    else {wifiHandler.removeCallbacks(reconnexionRunnable);}
                }
            }
        );
        String ipMemorisee = activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).getString(PREF_IP_WIFI, "");
        champIp = new EditText(activity);
        champIp.setHint("Adresse IP du PC (affichée par server_wifi.py)");
        champIp.setText(ipMemorisee);
        champIp.setSingleLine(true);
        sectionWifi.addView(champIp);
        UiHelper.ajouterBouton(sectionWifi, "Connecter", new View.OnClickListener() {
            public void onClick(View v) {connecter();}
        });
        UiHelper.ajouterBouton(sectionWifi, "Déconnecter", new View.OnClickListener() {
            public void onClick(View v) {deconnecter();}
        });
        UiHelper.ajouterBouton(sectionWifi, "Quitter", new View.OnClickListener() {
            public void onClick(View v) {activity.quitter();}
        });
        /* Champ multiligne pour envoyer du texte au PC en Wi-Fi. */
        final EditText champTextePC = new EditText(activity);
        champTextePC.setHint("Texte à envoyer au PC...");
        champTextePC.setTextSize(12);
        champTextePC.setMinLines(3);
        champTextePC.setMaxLines(6);
        champTextePC.setSingleLine(false);
        champTextePC.setHorizontallyScrolling(false);
        champTextePC.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent event) {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN ||
                  action == MotionEvent.ACTION_MOVE) {
                  UiHelper.bloquerDefilementParent(v, true);
                } else if (action == MotionEvent.ACTION_UP ||
                      action == MotionEvent.ACTION_CANCEL) {
                      UiHelper.bloquerDefilementParent(v, false);
                }
                return false;
            }
        });
        champTextePC.setGravity(Gravity.TOP | Gravity.LEFT);
        champTextePC.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_FLAG_MULTI_LINE |
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );
        sectionWifi.addView(champTextePC, new LinearLayout.LayoutParams(-1, UiHelper.dp(activity, 110)));
        UiHelper.ajouterBouton(sectionWifi, "Envoyer le texte au PC",
            new View.OnClickListener() {
                public void onClick(View v) {
                    String texte = champTextePC.getText().toString();
                    if (texte.length() == 0) {
                        activity.afficher("Entre un texte à envoyer.");
                        return;
                    }
                    if (!router.isModeWifi() || !router.clientWifi().estConnecte()) {
                        activity.afficher("PC non connecté en Wi-Fi.");
                        return;
                    }
                    if (router.clientWifi().envoyerTexte(texte)) {
                        champTextePC.setText("");
                        activity.afficher("Texte envoyé au PC.");
                    } else {activity.afficher("Impossible d'envoyer le texte : connexion indisponible.");}
                }
            }
        );
    }
    /* Connexion au serveur Python server_wifi.py (port 9798), lancé sur
     * le PC. Il suffit d'entrer l'IP affichée par le script dans la console. */
    public void connecter() {
        if (router.clientWifi().estConnecte() || wifiConnexionEnCours) {
            return;
        }
        final String ip = champIp.getText().toString().trim();
        if (ip.length() == 0) {
            activity.afficher("Entre l'adresse IP du PC " + "(affichée par server_wifi.py).");
            return;
        }
        activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).edit()
            .putString(PREF_IP_WIFI, ip)
            .apply();
        router.setModeWifi(true);
        if (ui != null) {ui.selectionnerModeWifi();}
        wifiConnexionEnCours = true;
        activity.afficher("Connexion Wi-Fi à " + ip + "...");
        router.clientWifi().connecter(ip, new WifiClient.Listener() {
            public void onStatus(final String message) {
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        wifiConnexionEnCours = false;
                        activity.afficher(message);
                        if (message.startsWith("Connecté au PC ")) {
                            wifiHandler.removeCallbacks(reconnexionRunnable);
                        } else if (estConnexionAutoCochee() && router.isModeWifi()) {
                            activity.afficher(message + " Nouvelle tentative dans 3 secondes.");
                            programmerConnexion(3000);
                        }
                    }
                });
            }
        });
    }
    public void deconnecter() {
        wifiHandler.removeCallbacks(reconnexionRunnable);
        wifiConnexionEnCours = false;
        router.clientWifi().deconnecter();
        activity.afficher("Connexion Wi-Fi fermée.");
    }
    /* À appeler quand on quitte le mode Wi-Fi depuis le sélecteur. */
    public void deconnecterSiConnecte() {
        if (router.clientWifi().estConnecte()) {deconnecter();}
    }
    private final Runnable reconnexionRunnable = new Runnable() {
        public void run() {
            if (!estConnexionAutoCochee() ||
                !router.isModeWifi() ||
                router.clientWifi().estConnecte() ||
                wifiConnexionEnCours) {
                return;
            }
            connecter();
        }
    };
    public void programmerConnexion(long delai) {
        wifiHandler.removeCallbacks(reconnexionRunnable);
        wifiHandler.postDelayed(reconnexionRunnable, delai);
    }
    public void detruire() {
        wifiHandler.removeCallbacksAndMessages(null);
    }
}
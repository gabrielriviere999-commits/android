package com.gabriel.clavierbluetooth;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.os.IBinder;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Set;
/* Tout ce qui concerne le Bluetooth HID : section d'interface,
 * liaison au service BluetoothHidService, activation du profil,
 * liste des appareils associés, connexion et déconnexion. */
public class BluetoothController {
    private static final int DEMANDE_BLUETOOTH = 1;
    private static final int DEMANDE_VISIBILITE = 2;
    private static final String PREF_CONNEXION_AUTO = "connexion_auto_bluetooth";
    private final MainActivity activity;
    private final InputRouter router;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothHidService hidService;
    private boolean serviceBound = false;
    private final boolean hidDisponible;
    private final ArrayList<BluetoothDevice> appareils = new ArrayList<BluetoothDevice>();
    private ArrayAdapter<String> listeAdapter;
    private Spinner listeAppareils;
    private CheckBox caseConnexionAuto;
    private TextView connexion;
    private final BluetoothHidService.Listener serviceListener = new BluetoothHidService.Listener() {
        public void onStatusChanged(String message, String connectionText) {
            activity.afficher(message);
            afficherConnexion(connectionText);
        }
    };
    private final ServiceConnection connectionService = new ServiceConnection() {
        public void onServiceConnected(ComponentName name, IBinder binder) {
            BluetoothHidService.LocalBinder local = (BluetoothHidService.LocalBinder) binder;
            hidService = local.getService();
            serviceBound = true;
            router.setHidService(hidService);
            hidService.setAutoReconnect(caseConnexionAuto.isChecked());
            hidService.setListener(serviceListener);
            activity.afficher(hidService.getStatus());
            afficherConnexion(hidService.getConnectionText());
        }
        public void onServiceDisconnected(ComponentName name) {
            if (hidService != null) {hidService.setListener(null);}
            hidService = null;
            router.setHidService(null);
            serviceBound = false;
            activity.afficher("Service Bluetooth interrompu.");
            afficherConnexion("Reconnexion du service en attente.");
        }
    };
    public BluetoothController(MainActivity activity, InputRouter router) {
        this.activity = activity;
        this.router = router;
        /* L'API BluetoothHidDevice (rôle clavier HID) n'existe publiquement
         * qu'à partir d'Android 9 (API 28). */
        hidDisponible = android.os.Build.VERSION.SDK_INT >= 28;
    }
    public boolean isHidDisponible() {return hidDisponible;}
    public void afficherConnexion(String texte) {if (connexion != null) {connexion.setText(texte);}}
    /* Construit le contenu de la section BLUETOOTH HID. */
    public void creerSection(LinearLayout section) {
        UiHelper.ajouterTitreDans(activity, section, "BLUETOOTH HID");
        caseConnexionAuto = new CheckBox(activity);
        caseConnexionAuto.setText("Connexion automatique");
        caseConnexionAuto.setTextColor(Color.WHITE);
        caseConnexionAuto.setChecked(activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).getBoolean(PREF_CONNEXION_AUTO, false));
        section.addView(caseConnexionAuto);
        caseConnexionAuto.setOnCheckedChangeListener(
            new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).edit()
                        .putBoolean(PREF_CONNEXION_AUTO, isChecked)
                        .apply();
                    if (hidService != null) {hidService.setAutoReconnect(isChecked);}
                }
            }
        );
        /* Texte d'état Bluetooth : uniquement dans cette section. */
        connexion = new TextView(activity);
        connexion.setTextColor(Color.WHITE);
        connexion.setTextSize(14);
        connexion.setText("Non connecté.");
        section.addView(connexion);
        UiHelper.ajouterBouton(section, "Activer Bluetooth", new View.OnClickListener() {
            public void onClick(View v) {activerBluetooth();}
        });
        UiHelper.ajouterBouton(section, "Activer le clavier HID", new View.OnClickListener() {
            public void onClick(View v) {demanderProfilHID();}
        });
        UiHelper.ajouterBouton(section, "Désactiver le clavier HID", new View.OnClickListener() {
            public void onClick(View v) {desactiverProfilHID();}
        });
        UiHelper.ajouterBouton(section, "Rendre détectable", new View.OnClickListener() {
            public void onClick(View v) {rendreDetectable();}
        });
        UiHelper.ajouterBouton(section, "Actualiser les ordinateurs", new View.OnClickListener() {
            public void onClick(View v) {actualiserAppareils();}
        });
        listeAdapter = new ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item, new ArrayList<String>());
        listeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        listeAppareils = new Spinner(activity);
        listeAppareils.setAdapter(listeAdapter);
        section.addView(listeAppareils);
        UiHelper.ajouterBouton(section, "Connecter", new View.OnClickListener() {
            public void onClick(View v) {connecter();}
        });
        UiHelper.ajouterBouton(section, "Déconnecter", new View.OnClickListener() {
            public void onClick(View v) {deconnecter();}
        });
        UiHelper.ajouterBouton(section, "Quitter", new View.OnClickListener() {
            public void onClick(View v) {activity.quitter();}
        });
    }
    /* Initialisation au démarrage de l'activité. */
    public void initialiser() {
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null) {
            activity.afficher("Bluetooth indisponible.");
            return;
        }
        if (bluetoothAdapter.isEnabled()) {actualiserAppareils();}
        if (!hidDisponible) {activity.afficher("Interface complète disponible, mais le clavier HID " + "nécessite Android 9 minimum.");}
        else if (bluetoothAdapter.isEnabled()) {
            if (caseConnexionAuto != null && caseConnexionAuto.isChecked()) {
                demarrerEtLierService();
            } else {activity.afficher("Bluetooth prêt. Appuie sur Connecter pour activer le clavier HID.");}
        }
        else {activity.afficher("Active le Bluetooth.");}
    }
    private void demarrerEtLierService() {
        Intent serviceIntent = new Intent(activity, BluetoothHidService.class);
        activity.startService(serviceIntent);
        activity.bindService(serviceIntent, connectionService, Context.BIND_AUTO_CREATE);
    }
    public void activerBluetooth() {
        if (bluetoothAdapter == null) {return;}
        if (!bluetoothAdapter.isEnabled()) {
            Intent intent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            activity.startActivityForResult(intent, DEMANDE_BLUETOOTH);
        } else {demanderProfilHID();}
    }
    public void demanderProfilHID() {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            activity.afficher("Active le Bluetooth.");
            return;
        }
        if (!hidDisponible) {
            activity.afficher("Clavier HID indisponible : Android 9 minimum requis.");
            return;
        }
        if (hidService != null) {
            hidService.requestHid();
            activity.afficher("Activation du clavier HID...");
        } else {
            demarrerEtLierService();
            activity.afficher("Démarrage du service Bluetooth...");
        }
    }
    public void desactiverProfilHID() {
        if (!hidDisponible) {
            activity.afficher("Le clavier HID nécessite Android 9 minimum.");
            return;
        }
        if (hidService == null) {
            activity.afficher("Le service HID n'est pas actif.");
            return;
        }
        // Libère toutes les touches et les boutons de souris.
        router.relacherTout();
        // Désactive la reconnexion automatique et mémorise le choix.
        hidService.setAutoReconnect(false);
        caseConnexionAuto.setChecked(false);
        // Désenregistre le profil HID.
        hidService.desactiverHid();
    }
    public void rendreDetectable() {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            activity.afficher("Bluetooth désactivé.");
            return;
        }
        Intent intent = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
        intent.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300);
        activity.startActivityForResult(intent, DEMANDE_VISIBILITE);
    }
    public void actualiserAppareils() {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            activity.afficher("Bluetooth désactivé.");
            return;
        }
        try {
            Set<BluetoothDevice> associes = bluetoothAdapter.getBondedDevices();
            appareils.clear();
            listeAdapter.clear();
            for (BluetoothDevice device : associes) {
                appareils.add(device);
                String nom = device.getName();
                if (nom == null) {nom = "Appareil Bluetooth";}
                listeAdapter.add(nom + " - " + device.getAddress());
            }
            listeAdapter.notifyDataSetChanged();
            activity.afficher(appareils.size() + " appareil(s) associé(s).");
        } catch (Exception e) {activity.afficher("Erreur : " + e.getMessage());}
    }
    public void connecter() {
        int position = listeAppareils.getSelectedItemPosition();
        if (position < 0 || position >= appareils.size()) {
            activity.afficher("Sélectionne un ordinateur.");
            return;
        }
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            activity.afficher("Active le Bluetooth.");
            return;
        }
        BluetoothDevice device = appareils.get(position);
        if (hidService == null) {
            demanderProfilHID();
            // La connexion sera effectuée dans onServiceConnected().
            return;
        }
        hidService.requestHid();
        hidService.connect(device.getAddress());
        activity.afficher("Connexion demandée à " + device.getName() + ".");
    }
    public void deconnecter() {
        router.relacherTout();
        if (hidService != null) {
            hidService.disconnect();
            activity.afficher("Déconnexion demandée.");
        }
    }
    /* Ferme le service et sa notification (action ACTION_FERMER). */
    public void quitterApplication() {
        if (hidDisponible) {
            Intent fermeture = new Intent(activity, BluetoothHidService.class);
            fermeture.setAction(BluetoothHidService.ACTION_FERMER);
            activity.startService(fermeture);
        }
    }
    public void onResultatActivite(int requestCode, int resultCode) {
        if (requestCode == DEMANDE_BLUETOOTH) {
            if (bluetoothAdapter != null && bluetoothAdapter.isEnabled()) {
                demanderProfilHID();
                actualiserAppareils();
            } else {activity.afficher("Bluetooth non activé.");}
        }
        if (requestCode == DEMANDE_VISIBILITE) {
            if (resultCode > 0) {
                activity.afficher("Téléphone détectable.");
            } else {activity.afficher("Visibilité refusée.");}
        }
    }
    /* Délie le service à la destruction de l'activité. Ne surtout pas
     * appeler unregisterApp() ici : l'enregistrement est géré par le service. */
    public void detruire() {
        if (serviceBound) {
            if (hidService != null) {hidService.setListener(null);}
            activity.unbindService(connectionService);
            serviceBound = false;
        }
        hidService = null;
        router.setHidService(null);
    }
}
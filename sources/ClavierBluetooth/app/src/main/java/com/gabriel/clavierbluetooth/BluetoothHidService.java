package com.gabriel.clavierbluetooth;
import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.BroadcastReceiver;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHidDevice;
import android.bluetooth.BluetoothHidDeviceAppSdpSettings;
import android.bluetooth.BluetoothProfile;
import java.util.concurrent.Executor;
public class BluetoothHidService extends Service {
	public static final String ACTION_FERMER =
    "com.gabriel.clavierbluetooth.FERMER";
    private static final String CHANNEL_ID = "clavier_bluetooth_channel";
    private static final int NOTIFICATION_ID = 2401;
    private static final String PREFS = "clavier_bluetooth";
    private static final String PREF_HOST = "ordinateur_mac";
    private static final byte[] DESCRIPTEUR_HID = {
        /* Clavier */
        (byte)0x05, (byte)0x01, (byte)0x09, (byte)0x06,
        (byte)0xA1, (byte)0x01, (byte)0x85, (byte)0x01,
        (byte)0x05, (byte)0x07, (byte)0x19, (byte)0xE0,
        (byte)0x29, (byte)0xE7, (byte)0x15, (byte)0x00,
        (byte)0x25, (byte)0x01, (byte)0x75, (byte)0x01,
        (byte)0x95, (byte)0x08, (byte)0x81, (byte)0x02,
        (byte)0x95, (byte)0x01, (byte)0x75, (byte)0x08,
        (byte)0x81, (byte)0x01, (byte)0x95, (byte)0x05,
        (byte)0x75, (byte)0x01, (byte)0x05, (byte)0x08,
        (byte)0x19, (byte)0x01, (byte)0x29, (byte)0x05,
        (byte)0x91, (byte)0x02, (byte)0x95, (byte)0x01,
        (byte)0x75, (byte)0x03, (byte)0x91, (byte)0x01,
        (byte)0x95, (byte)0x06, (byte)0x75, (byte)0x08,
        (byte)0x15, (byte)0x00, (byte)0x25, (byte)0x65,
        (byte)0x05, (byte)0x07, (byte)0x19, (byte)0x00,
        (byte)0x29, (byte)0x65, (byte)0x81, (byte)0x00,
        (byte)0xC0,
        /* Souris */
        (byte)0x05, (byte)0x01, (byte)0x09, (byte)0x02,
        (byte)0xA1, (byte)0x01, (byte)0x09, (byte)0x01,
        (byte)0xA1, (byte)0x00, (byte)0x85, (byte)0x02,
        (byte)0x05, (byte)0x09, (byte)0x19, (byte)0x01,
        (byte)0x29, (byte)0x03, (byte)0x15, (byte)0x00,
        (byte)0x25, (byte)0x01, (byte)0x95, (byte)0x03,
        (byte)0x75, (byte)0x01, (byte)0x81, (byte)0x02,
        (byte)0x95, (byte)0x01, (byte)0x75, (byte)0x05,
        (byte)0x81, (byte)0x01, (byte)0x05, (byte)0x01,
        (byte)0x09, (byte)0x30, (byte)0x09, (byte)0x31,
        (byte)0x16, (byte)0x01, (byte)0x80,
        (byte)0x26, (byte)0xFF, (byte)0x7F,
        (byte)0x75, (byte)0x10, (byte)0x95, (byte)0x02,
        (byte)0x81, (byte)0x06, (byte)0x09, (byte)0x38,
        (byte)0x15, (byte)0x81, (byte)0x25, (byte)0x7F,
        (byte)0x75, (byte)0x08, (byte)0x95, (byte)0x01,
        (byte)0x81, (byte)0x06,
        /* Défilement horizontal : Consumer Page / AC Pan (usage 0x0238). */
        (byte)0x05, (byte)0x0C, (byte)0x0A, (byte)0x38, (byte)0x02,
        (byte)0x15, (byte)0x81, (byte)0x25, (byte)0x7F,
        (byte)0x75, (byte)0x08, (byte)0x95, (byte)0x01,
        (byte)0x81, (byte)0x06, (byte)0xC0, (byte)0xC0
    };
    public interface Listener { void onStatusChanged(String message, String connectionText); }
    public class LocalBinder extends Binder {
        public BluetoothHidService getService() {return BluetoothHidService.this;}
    }
    private final IBinder binder = new LocalBinder();
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothHidDevice hidDevice;
    private BluetoothDevice ordinateur;
    private Listener listener;
    private boolean profilDemande = false;
    private boolean hidEnregistre = false;
    private boolean desactivationVolontaire = false;
    private boolean autoReconnect = false;
    private boolean connexionManuelle = false;
    private boolean receiverEnregistre = false;
    private boolean fermetureDemandee = false;
    private int tentativesConnexion = 0;
    private String status = "Initialisation du service...";
    private String connectionText = "Non connecté.";
    private Handler handler = new Handler();
    private Executor executor = new Executor() {public void execute(Runnable command) {handler.post(command);}};
    private BluetoothProfile.ServiceListener profileListener = new BluetoothProfile.ServiceListener() {
        public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (profile != BluetoothProfile.HID_DEVICE) {return;}
            hidDevice = (BluetoothHidDevice) proxy;
            profilDemande = true;
            setStatus("Profil HID disponible.", connectionText);
            enregistrerHID();
        }
        public void onServiceDisconnected(int profile) {
            if (profile != BluetoothProfile.HID_DEVICE) {return;}
            hidDevice = null;
            profilDemande = false;
            hidEnregistre = false;
            setStatus("Profil HID interrompu. Nouvelle tentative...", "Non connecté.");
            handler.postDelayed(new Runnable() {
                    public void run() {
                        if (!desactivationVolontaire) {requestHid();}
                    }
                }, 2500);
        }
    };
    private BluetoothHidDevice.Callback hidCallback =
        new BluetoothHidDevice.Callback() {
        public void onAppStatusChanged(BluetoothDevice pluggedDevice, boolean registered) {
            hidEnregistre = registered;
            if (registered && pluggedDevice != null) {
                ordinateur = pluggedDevice;
                memoriserOrdinateur(pluggedDevice.getAddress());
            }
            if (registered) {
                setStatus("Clavier HID enregistré.", connectionText);
                if (ordinateur == null) {restaurerOrdinateur();}
                if (ordinateur != null) {
                    if (autoReconnect) {programmerReconnexion(1200);}
                    else if (connexionManuelle) {tenterConnexion();}
                }
            } else {
                setStatus("Clavier HID non enregistré.", "Non connecté.");
                // Ne pas réenregistrer le profil si l'utilisateur l'a désactivé.
                if (!desactivationVolontaire) {
                    handler.postDelayed(new Runnable() {
                            public void run() {
                                if (!desactivationVolontaire &&
                                    bluetoothAdapter != null &&
                                    bluetoothAdapter.isEnabled() &&
                                    hidDevice != null &&
                                    !hidEnregistre) {
                                    enregistrerHID();
                                }
                            }
                        }, 1800);
                }
            }
        }
        public void onConnectionStateChanged(BluetoothDevice device, int state) {
            if (device != null) {ordinateur = device;}
            if (state == BluetoothProfile.STATE_CONNECTED) {
                tentativesConnexion = 0;
                connexionManuelle = false;
                if (device != null) {memoriserOrdinateur(device.getAddress());}
                String nom = "ordinateur";
                try {
                    if (device != null && device.getName() != null) {nom = device.getName();}
                } catch (Exception e) {}
                setStatus("Connexion HID établie.", "Connecté : " + nom);
            } else if (state == BluetoothProfile.STATE_CONNECTING) {setStatus("Connexion Bluetooth en cours...", "Connexion en cours...");}
              else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                setStatus("Connexion interrompue.", "Non connecté.");
                if (autoReconnect && ordinateur != null) {programmerReconnexion(2500);}
            } else if (state == BluetoothProfile.STATE_DISCONNECTING) {setStatus("Déconnexion en cours...", "Déconnexion en cours...");}
        }
    };
    private BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            if (!BluetoothAdapter.ACTION_STATE_CHANGED.equals(intent.getAction())) {return;}
            int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
            if (state == BluetoothAdapter.STATE_ON) {
                setStatus("Bluetooth activé.", connectionText);
                profilDemande = false;
                if (!desactivationVolontaire) {requestHid();}
            } else if (state == BluetoothAdapter.STATE_TURNING_OFF || state == BluetoothAdapter.STATE_OFF) {
                hidEnregistre = false;
                profilDemande = false;
                if (hidDevice != null && bluetoothAdapter != null) {
                    try {bluetoothAdapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice);}
                    catch (Exception e) {}
                }
                hidDevice = null;
                setStatus("Bluetooth désactivé.", "Non connecté.");
            }
        }
    };
    @Override
    public void onCreate() {
        super.onCreate();
        creerCanalNotification();
        demarrerNotification();
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        IntentFilter filter = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        registerReceiver(bluetoothReceiver, filter);
        receiverEnregistre = true;
        if (bluetoothAdapter == null) {setStatus("Bluetooth indisponible sur cet appareil.", "Non connecté.");}
        else if (bluetoothAdapter.isEnabled()) {setStatus("Bluetooth activé. En attente d'une connexion.", "Non connecté.");}
        else {setStatus("Active le Bluetooth.", "Non connecté.");}
    }
    @Override
	  public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null &&
            ACTION_FERMER.equals(intent.getAction())) {
            /* Marque le service comme en cours de fermeture : plus aucune notification ne doit être republiée par actualiserNotification() pendant l'arrêt. */
            fermetureDemandee = true;
            autoReconnect = false;
            handler.removeCallbacksAndMessages(null);
            /* Demande à l'activité de se fermer également. */
            Intent fermeture = new Intent(ACTION_FERMER);
            fermeture.setPackage(getPackageName());
            sendBroadcast(fermeture);
            /* Efface aussi une éventuelle notification repostée. */
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) {manager.cancel(NOTIFICATION_ID);}
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        demarrerNotification();
        return START_STICKY;
	  }
    @Override
    public IBinder onBind(Intent intent) {return binder;}
    public void setListener(Listener value) {
        listener = value;
        if (listener != null) {listener.onStatusChanged(status, connectionText);}
    }
    public String getStatus() {return status;}
    public String getConnectionText() {return connectionText;}
    private void setStatus(String message, String connection) {
        status = message;
        connectionText = connection;
        if (listener != null) {listener.onStatusChanged(status, connectionText);}
        actualiserNotification();
    }
    /* Pendant la fermeture, on ne republie jamais la notification : un notify() après stopForeground(true) la ferait réapparaître. */
    private boolean notificationActive() {return !fermetureDemandee;}
    public void requestHid() {
        if (bluetoothAdapter == null) {bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();}
        if (bluetoothAdapter == null) {
            setStatus("Bluetooth indisponible.", "Non connecté.");
            return;
        }
        if (!bluetoothAdapter.isEnabled()) {
            setStatus("Active le Bluetooth.", "Non connecté.");
            return;
        }
        // Un appel explicite à requestHid() permet de réactiver le profil.
        desactivationVolontaire = false;
        if (hidDevice != null) {
            if (!hidEnregistre) {enregistrerHID();}
            return;
        }
        if (profilDemande) {return;}
        setStatus("Recherche du profil HID...", connectionText);
        try {
            profilDemande = bluetoothAdapter.getProfileProxy(getApplicationContext(), profileListener, BluetoothProfile.HID_DEVICE);
            if (!profilDemande) {setStatus("Impossible d'obtenir le profil HID.", connectionText);}
        } catch (Exception e) {
            profilDemande = false;
            setStatus("Erreur profil HID : " + e.getMessage(), connectionText);
        }
    }
    private void enregistrerHID() {
        if (hidDevice == null || hidEnregistre) {return;}
        BluetoothHidDeviceAppSdpSettings settings = new BluetoothHidDeviceAppSdpSettings("Clavier Bluetooth", "Clavier AZERTY Android", "Gabriel", BluetoothHidDevice.SUBCLASS1_KEYBOARD, DESCRIPTEUR_HID);
        try {
            boolean result = hidDevice.registerApp(settings, null, null, executor, hidCallback);
            if (result) {setStatus("Enregistrement HID demandé...", connectionText);}
            else {setStatus("Échec de la demande d'enregistrement HID.", connectionText);}
        } catch (Exception e) {setStatus("Erreur d'enregistrement HID : " + e.getMessage(), connectionText);}
    }
    public void connect(String address) {
        if (address == null || address.length() == 0) {
            setStatus("Adresse Bluetooth invalide.", connectionText);
            return;
        }
        try {
            ordinateur = bluetoothAdapter.getRemoteDevice(address);
            memoriserOrdinateur(address);
            connexionManuelle = true;
            tentativesConnexion = 0;
            if (hidDevice == null || !hidEnregistre) {
                requestHid();
                setStatus("Ordinateur mémorisé. Attente du profil HID...", "Non connecté.");
                return;
            }
            tenterConnexion();
        } catch (Exception e) {setStatus("Erreur de connexion : " + e.getMessage(), connectionText);}
    }
    private void tenterConnexion() {
        if ((!autoReconnect && !connexionManuelle) ||
            ordinateur == null) {
            return;
        }
        if (hidDevice == null || !hidEnregistre) {
            requestHid();
            return;
        }
        try {
            int state = hidDevice.getConnectionState(ordinateur);
            if (state == BluetoothProfile.STATE_CONNECTED) {
                setStatus("Clavier déjà connecté.", "Connecté.");
                return;
            }
            if (state == BluetoothProfile.STATE_CONNECTING) {
                setStatus("Connexion Bluetooth en cours...", "Connexion en cours...");
                return;
            }
            boolean accepted = hidDevice.connect(ordinateur);
            if (accepted) {setStatus("Demande de connexion envoyée à Windows.", "Connexion en cours...");}
            else {
                setStatus("Windows n'a pas accepté la demande. Nouvelle tentative...", "Non connecté.");
                programmerReconnexion(3000);
            }
        } catch (Exception e) {
            setStatus("Erreur de connexion HID : " + e.getMessage(), "Non connecté.");
            programmerReconnexion(3000);
        }
    }
    private void programmerReconnexion(long delai) {
        if (!autoReconnect || ordinateur == null) {return;}
        handler.removeCallbacks(reconnexionRunnable);
        handler.postDelayed(reconnexionRunnable, delai);
    }
    public void setAutoReconnect(boolean enabled) {
        autoReconnect = enabled;
        if (!enabled) {
            connexionManuelle = false;
            tentativesConnexion = 0;
            handler.removeCallbacks(reconnexionRunnable);
            return;
        }
        // Récupérer le dernier ordinateur mémorisé.
        restaurerOrdinateur();
        if (ordinateur == null) {
            setStatus("Aucun ordinateur mémorisé pour la reconnexion.", "Non connecté.");
            return;
        }
        // Activer le profil HID uniquement pour la reconnexion automatique.
        requestHid();
    }
    private Runnable reconnexionRunnable = new Runnable() {
        public void run() {
            if (!autoReconnect || ordinateur == null) {return;}
            if (tentativesConnexion >= 3) {
                setStatus("Reconnexion automatique suspendue. Appuie sur Connecter.", "Non connecté.");
                return;
            }
            tentativesConnexion++;
            tenterConnexion();
        }
    };
    public void disconnect() {
        autoReconnect = false;
        tentativesConnexion = 0;
        handler.removeCallbacks(reconnexionRunnable);
        if (hidDevice == null || ordinateur == null || !hidEnregistre) {
            setStatus("Clavier déconnecté.", "Non connecté.");
            return;
        }
        try {
            hidDevice.sendReport(ordinateur, 1, new byte[8]);
            hidDevice.disconnect(ordinateur);
            setStatus("Déconnexion demandée.", "Déconnexion en cours...");
        } catch (Exception e) {setStatus("Erreur de déconnexion : " + e.getMessage(), connectionText);}
    }
    public void desactiverHid() {
        // Empêche toute reconnexion ou réactivation automatique.
        desactivationVolontaire = true;
        autoReconnect = false;
        connexionManuelle = false;
        tentativesConnexion = 0;
        handler.removeCallbacks(reconnexionRunnable);
        if (hidDevice == null) {
            hidEnregistre = false;
            setStatus("Profil HID désactivé.", "Non connecté.");
            return;
        }
        try {
            // Libère les touches du clavier et les boutons de la souris.
            if (hidEnregistre && ordinateur != null) {
                try {
                    hidDevice.sendReport(ordinateur, 1, new byte[8]);
                    hidDevice.sendReport(ordinateur, 2, new byte[7]);
                } catch (Exception e) {
                    // On poursuit la désactivation même si la libération échoue.
                }
                // Déconnecte l'ordinateur avant de désenregistrer le profil.
                try {
                    hidDevice.disconnect(ordinateur);
                } catch (Exception e) {}
                // Désenregistre réellement l'application HID.
                boolean resultat = hidDevice.unregisterApp();
                if (resultat) {setStatus("Désactivation du clavier HID demandée...", "Non connecté.");}
                else {
                    desactivationVolontaire = false;
                    setStatus("Échec de la désactivation du profil HID.", "Non connecté.");
                }
            } else {setStatus("Profil HID déjà désactivé.", "Non connecté.");}
        } catch (Exception e) {
            desactivationVolontaire = false;
            setStatus("Erreur de désactivation HID : " + e.getMessage(), "Non connecté.");
        }
    }
    public void sendReport(byte[] report) {
        if (report == null || report.length != 8) {return;}
        if (hidDevice == null || !hidEnregistre || ordinateur == null) {return;}
        try {
            if (hidDevice.getConnectionState(ordinateur) !=
                BluetoothProfile.STATE_CONNECTED) {
                return;
            }
            byte[] copy = new byte[8];
            System.arraycopy(report, 0, copy, 0, 8);
            boolean result = hidDevice.sendReport(ordinateur, 1, copy);
            if (!result) {setStatus("Échec de l'envoi du rapport clavier.", connectionText);}
        } catch (Exception e) {setStatus("Erreur d'envoi HID : " + e.getMessage(), connectionText);}
    }
    public void sendMouseReport(byte[] report) {
        if (report == null || report.length != 7) return;
        if (hidDevice == null || !hidEnregistre || ordinateur == null) return;
        try {
            if (hidDevice.getConnectionState(ordinateur) != BluetoothProfile.STATE_CONNECTED) return;
            byte[] copy = new byte[7];
            System.arraycopy(report, 0, copy, 0, 7);
            hidDevice.sendReport(ordinateur, 2, copy);
        } catch (Exception e) {setStatus("Erreur d'envoi souris : " + e.getMessage(), connectionText);}
    }
    private void memoriserOrdinateur(String address) {
        if (address == null) {return;}
        getSharedPreferences(PREFS, MODE_PRIVATE)
            .edit()
            .putString(PREF_HOST, address)
            .apply();
    }
    private void restaurerOrdinateur() {
        if (bluetoothAdapter == null) {return;}
        String address = getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREF_HOST, null);
        if (address != null) {
            try { ordinateur = bluetoothAdapter.getRemoteDevice(address);}
            catch (Exception e) {ordinateur = null;}
        }
    }
    private void creerCanalNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Clavier Bluetooth", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Maintient le clavier Bluetooth HID actif.");
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) {manager.createNotificationChannel(channel);}
        }
    }
    private void demarrerNotification() {
        if (!notificationActive()) {return;}
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {builder = new Notification.Builder(this, CHANNEL_ID);}
        else {builder = new Notification.Builder(this);}
        builder.setSmallIcon(android.R.drawable.ic_dialog_info);
        builder.setContentTitle("Clavier Bluetooth");
        builder.setContentText(connectionText);
        builder.setContentIntent(pending);
        builder.setOngoing(true);
        builder.setOnlyAlertOnce(true);
        ajouterBoutonFermer(builder);
        startForeground(NOTIFICATION_ID, builder.build());
    }
    private void actualiserNotification() {
        if (!notificationActive()) {return;}
        if (Build.VERSION.SDK_INT < 26) {return;}
        Notification.Builder builder = new Notification.Builder(this, CHANNEL_ID);
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT);
        builder.setSmallIcon(android.R.drawable.ic_dialog_info);
        builder.setContentTitle("Clavier Bluetooth");
        builder.setContentText(connectionText);
        builder.setContentIntent(pending);
        builder.setOngoing(true);
        builder.setOnlyAlertOnce(true);
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
			ajouterBoutonFermer(builder);
            manager.notify(NOTIFICATION_ID, builder.build());
        }
    }
	private void ajouterBoutonFermer(Notification.Builder builder) {
      Intent closeIntent = new Intent(this, BluetoothHidService.class);
      closeIntent.setAction(ACTION_FERMER);
      PendingIntent closePending = PendingIntent.getService(this, 10, closeIntent,PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Fermer", closePending);
	}
    @Override
    public void onDestroy() {
        autoReconnect = false;
        handler.removeCallbacksAndMessages(null);
        if (receiverEnregistre) {
            try {unregisterReceiver(bluetoothReceiver);}
            catch (Exception e) {}
            receiverEnregistre = false;
        }
        if (hidDevice != null) {
            try {
                if (hidEnregistre) {hidDevice.unregisterApp();}
                if (bluetoothAdapter != null) {bluetoothAdapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice);}
            } catch (Exception e) {}
            hidDevice = null;
            hidEnregistre = false;
        }
        stopForeground(true);
        /* Sécurité : efface une notification éventuellement repostée par actualiserNotification() avant la fermeture. */
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {manager.cancel(NOTIFICATION_ID);}
        super.onDestroy();
    }
}

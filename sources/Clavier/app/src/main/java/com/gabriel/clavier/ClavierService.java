package com.gabriel.clavier;
import android.content.res.Configuration;
import android.graphics.Color;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Build;
import java.util.ArrayList;
import java.util.HashMap;
import android.text.InputType;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodSubtype;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
public class ClavierService extends InputMethodService
implements ClavierLayout.ClavierListener,
ClavierLayout.OutilListener,
OutilHost {
    private ClavierLayout clavier;
    private static ClavierService instance;
    private ArrayList<Outil> outils = new ArrayList<Outil>();
    private boolean shiftPhysique = false;
    private boolean ctrlPhysique = false;
    private boolean fnPhysique = false;
    private boolean shiftVerrouille = false;
    private boolean shiftUneFois = false;
    private long dernierePressionShift = 0;
    private static final long DELAI_DOUBLE_CLIC_SHIFT = 350;
    private static final long DELAI_APPUI_LONG_SHIFT = 500;
    private boolean ctrlVerrouille = false;
    private boolean fnVerrouille = false;
    private boolean ctrlUtilise = false;
    private boolean fnUtilise = false;
    private long debutShift;
    private long debutCtrl;
    private long debutFn;
    private boolean selectionEnCours = false;
    private int selectionAncre = -1;
    private int selectionFocus = -1;
    private Handler handler = new Handler();
    private long delaiRepetition = Parametres.REPETITION_DEFAUT;
    private long intervalleRepetition = Parametres.VITESSE_DEFAUT;
    // Répétition indépendante pour chaque touche
    private HashMap<String, Runnable> repetitions = new HashMap<String, Runnable>();
    // --- INITIALISATION --- //
    @Override
    public boolean onEvaluateFullscreenMode() {return false;}
    @Override
    public void onWindowShown() {
        super.onWindowShown();
        if (Build.VERSION.SDK_INT < 21) {return;}
        if (getWindow() == null) {return;}
        Window w = getWindow().getWindow();
        if (w == null) {return;}
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {w.setNavigationBarContrastEnforced(false);}
    }
    @Override
    public View onCreateInputView() {
        instance = this;
        clavier = new ClavierLayout(this, this);
        clavier.setOutilListener(this);
        // Déclarer les outils
        outils.clear();
        android.content.Context contexteOutils = new android.view.ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault);
        outils.add(new PressePapiers(contexteOutils, this));
        outils.add(new Emojis(contexteOutils, this));
        outils.add(new Transformations(contexteOutils, this));
        outils.add(new TableauCSV(contexteOutils, this));
        outils.add(new DiagrammeBatons(contexteOutils, this));
        outils.add(new Calculatrice(contexteOutils));
        clavier.setOutils(outils);
        // Charger la disposition AVANT d'afficher le clavier
        Parametres parametres = new Parametres(this);
        ClavierConfig.setDisposition(parametres.getDisposition());
        // Afficher le clavier avec la bonne disposition
        clavier.afficherPage(0);
        delaiRepetition = parametres.getDelaiRepetition();
        intervalleRepetition = parametres.getVitesseRepetition();
        clavier.reglerRepetition(delaiRepetition, intervalleRepetition);
        appliquerHauteurClavier();
        appliquerMargeHorizontale();
        appliquerOpaciteFond();
        return clavier;
    }
    // --- APPLIQUER LA HAUTEUR DU CLAVIER --- //
    private void appliquerHauteurClavier() {
        if (clavier == null) {return;}
        Parametres parametres = new Parametres(this);
        int hauteur;
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
            hauteur = parametres.getHauteurPaysage();
        } else {hauteur = parametres.getHauteurPortrait();}
        int hauteurPixels = (int) (hauteur * getResources().getDisplayMetrics().density + 0.5f);
        ViewGroup.LayoutParams params = clavier.getLayoutParams();
        if (params == null) {
            params = new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, hauteurPixels);
        }
        else {params.height = hauteurPixels;}
        clavier.setLayoutParams(params);
        clavier.requestLayout();
    }
    @Override
    public void onConfigurationChanged(Configuration nouvelleConfiguration) {
        super.onConfigurationChanged(nouvelleConfiguration);
        appliquerHauteurClavier();
        appliquerMargeHorizontale();
    }
    @Override
    public void onStartInputView(android.view.inputmethod.EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        appliquerHauteurClavier();
        appliquerMargeHorizontale();
        // Détecter les champs numériques
        if (info != null) {
            int type = info.inputType & InputType.TYPE_MASK_CLASS;
            if (type == InputType.TYPE_CLASS_NUMBER) {
                // Afficher la page chiffres et symboles
                clavier.afficherPage(4);
            } else {
                // Afficher la page AZERTY / QWERTY
                clavier.afficherPage(0);
            }
        }
    }
    // APPLIQUER LA MARGE SELON L'ORIENTATION
    private void appliquerMargeHorizontale() {
        if (clavier == null) {return;}
        Parametres parametres = new Parametres(this);
        int marge;
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {marge = parametres.getMargePaysage();}
        else {marge = parametres.getMargePortrait();}
        clavier.appliquerMargeHorizontale(marge);
    }
    // --- APPLIQUER L'OPACITE DU FOND --- //
    private void appliquerOpaciteFond() {
        if (clavier == null) {return;}
        Parametres parametres = new Parametres(this);
        clavier.appliquerOpaciteFond(parametres.getOpaciteFond());
    }
    // --- OUTILHOST : SERVICES FOURNIS AUX OUTILS --- //
    @Override
    public String getSelection() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {return null;}
        try {
            // Première tentative : récupération directe.
            CharSequence selection = ic.getSelectedText(0);
            if (selection != null && selection.length() > 0) {return selection.toString();}
            // Deuxième tentative : récupération via ExtractedText.
            ExtractedText extrait = recupererTexte(ic);
            if (extrait == null || extrait.text == null) {return null;}
            int debut = extrait.selectionStart;
            int fin = extrait.selectionEnd;
            if (debut < 0 || fin < 0 || debut == fin) {return null;}
            if (debut > extrait.text.length() || fin > extrait.text.length()) {
                return null;
            }
            return extrait.text.subSequence(Math.min(debut, fin), Math.max(debut, fin)).toString();
        } catch (Exception e) {return null;}
    }
    @Override
    public void remplacerSelection(String texte) {
        if (texte == null) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ExtractedText extrait = recupererTexte(ic);
        int debut = -1;
        int fin = -1;
        if (extrait != null) {
            debut = extrait.selectionStart;
            fin = extrait.selectionEnd;
        }
        ic.commitText(texte, 1);
        // Restaurer la sélection sur le texte transformé
        if (debut >= 0 && fin >= 0 && debut != fin && texte.length() == Math.abs(fin - debut)) {
            int nouvelleFin = Math.min(debut, fin) + texte.length();
            ic.setSelection(Math.min(debut, fin), nouvelleFin);
        }
        reinitialiserSelection();
        reinitialiserVerrouillages();
        actualiserClavier();
    }
    // --- BARRE D'OUTILS --- //
    @Override
    public void onOutilClick(String identifiant) {
        if (identifiant == null || clavier == null) {return;}
        // OUVRIR LE SELECTEUR DE CLAVIER ANDROID
        if ("CHOISIR_CLAVIER".equals(identifiant)) {
            InputMethodManager gestionnaire =
                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (gestionnaire != null) {gestionnaire.showInputMethodPicker();}
            return;
        }
        // LANCER LA SAISIE VOCALE
        if ("DICTEE_VOCALE".equals(identifiant)) {
            lancerDicteeVocale();
            return;
        }
        if ("PARAMETRES".equals(identifiant)) {
            Parametres parametres = new Parametres(this);
            clavier.afficherParametres(
                parametres.getDelaiRepetition(),
                parametres.getVitesseRepetition(),
                parametres.getHauteurPortrait(),
                parametres.getHauteurPaysage(),
                parametres.getMargePortrait(),
                parametres.getMargePaysage(),
                parametres.getOpaciteFond(),
                ClavierConfig.getDisposition()
            );
            return;
        }
        if (identifiant.startsWith("PARAMETRES_ENREGISTRER:")) {
            try {
                String valeurs = identifiant.substring("PARAMETRES_ENREGISTRER:".length());
                String[] morceaux = valeurs.split(":");
                if (morceaux.length == 8) {
                    int repetition = Integer.parseInt(morceaux[0]);
                    int vitesse = Integer.parseInt(morceaux[1]);
                    int portrait = Integer.parseInt(morceaux[2]);
                    int paysage = Integer.parseInt(morceaux[3]);
                    int margePortrait = Integer.parseInt(morceaux[4]);
                    int margePaysage = Integer.parseInt(morceaux[5]);
                    int opacite = Integer.parseInt(morceaux[6]);
                    int disposition = Integer.parseInt(morceaux[7]);
                    Parametres parametres = new Parametres(this);
                    boolean resultat = parametres.enregistrer(repetition, vitesse, portrait, paysage, margePortrait, margePaysage, opacite);
                    parametres.setDisposition(disposition);
                    ClavierConfig.setDisposition(disposition);
                    if (resultat) {
                        delaiRepetition = parametres.getDelaiRepetition();
                        intervalleRepetition = parametres.getVitesseRepetition();
                        clavier.reglerRepetition(delaiRepetition, intervalleRepetition);
                        appliquerHauteurClavier();
                        appliquerMargeHorizontale();
                        appliquerOpaciteFond();
                        clavier.afficherParametres(
                            parametres.getDelaiRepetition(),
                            parametres.getVitesseRepetition(),
                            parametres.getHauteurPortrait(),
                            parametres.getHauteurPaysage(),
                            parametres.getMargePortrait(),
                            parametres.getMargePaysage(),
                            parametres.getOpaciteFond(),
                            ClavierConfig.getDisposition()
                        );
                    }
                }
            } catch (Exception e) {}
            return;
        }
        // DÉLÉGATION AUX OUTILS : le service ne connaît aucune action précise.
        for (int i = 0; i < outils.size(); i++) {
            if (outils.get(i).gererAction(identifiant)) {return;}
        }
    }
    public static void insererTexteVocal(String texte) {
        if (instance != null && texte != null) {instance.remplacerSelection(texte);}
    }
    public void lancerDicteeVocale() {
        if (Build.VERSION.SDK_INT < 11) {return;}
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm == null) {return;}
        for (InputMethodInfo im : imm.getEnabledInputMethodList()) {
            for (InputMethodSubtype subtype :
            imm.getEnabledInputMethodSubtypeList(im, true)) {
                if ("voice".equals(subtype.getMode())) {
                    if (Build.VERSION.SDK_INT < 28) {
                        switchInputMethod(im.getId());
                    } else {
                        switchInputMethod(im.getId(), subtype);
                    }
                    return;
                }
            }
        }
    }
    // --- MODIFICATEURS --- //
    private boolean shiftActif() {return shiftPhysique || shiftVerrouille || shiftUneFois;}
    private boolean ctrlActif() {return ctrlPhysique || ctrlVerrouille;}
    private boolean fnActif() {return fnPhysique || fnVerrouille;}
    @Override
    public boolean estModifierActif(String touche) {
        if (touche.equals("SHIFT")) return shiftActif();
        if (touche.equals("CTRL")) return ctrlActif();
        if (touche.equals("FN")) return fnActif();
        return false;
    }
    @Override
    public void onModifierDown(String touche) {
        if (touche.equals("SHIFT")) {
            shiftPhysique = true;
            debutShift = System.currentTimeMillis();
        }
        if (touche.equals("CTRL")) {
            ctrlPhysique = true;
            ctrlUtilise = false;
            debutCtrl = System.currentTimeMillis();
        }
        if (touche.equals("FN")) {
            fnPhysique = true;
            fnUtilise = false;
            debutFn = System.currentTimeMillis();
        }
    }
    @Override
    public void onModifierUp(String touche) {
        long maintenant = System.currentTimeMillis();
        if (touche.equals("SHIFT")) {
            long duree = maintenant - debutShift;
            shiftPhysique = false;
            // APPUI LONG
            if (duree >= DELAI_APPUI_LONG_SHIFT) {
                shiftUneFois = false;
                dernierePressionShift = 0;
            }
            // SHIFT VERROUILLE : désactiver
            else if (shiftVerrouille) {
                shiftVerrouille = false;
                shiftUneFois = false;
                dernierePressionShift = 0;
            }
            // DOUBLE-CLIC RAPIDE : verrouiller
            else if (dernierePressionShift != 0 && maintenant - dernierePressionShift <= DELAI_DOUBLE_CLIC_SHIFT) {
                shiftVerrouille = true;
                shiftUneFois = false;
                dernierePressionShift = 0;
            }
            // CLIC SIMPLE : activer ou désactiver
            else {
                shiftUneFois = !shiftUneFois;
                dernierePressionShift = maintenant;
            }
        }
        if (touche.equals("CTRL")) {
            long duree = maintenant - debutCtrl;
            ctrlPhysique = false;
            if (!ctrlUtilise && duree < 250) {ctrlVerrouille = !ctrlVerrouille;}
        }
        if (touche.equals("FN")) {
            long duree = maintenant - debutFn;
            fnPhysique = false;
            if (!fnUtilise && duree < 250) {fnVerrouille = !fnVerrouille;}
        }
        actualiserClavier();
    }
    private void actualiserClavier() {
        if (clavier != null) {clavier.actualiserModificateurs();}
    }
    // --- SELECTION --- //
    private void reinitialiserSelection() {
        selectionEnCours = false;
        selectionAncre = -1;
        selectionFocus = -1;
    }
    // --- APPUI SUR UNE TOUCHE --- //
    @Override
    public void onKeyDown(final String touche) {
        if (touche == null) {return;}
        // Éviter de démarrer deux fois la même touche
        if (repetitions.containsKey(touche)) {return;}
        // Exécuter immédiatement la touche
        traiterTouche(touche);
        Runnable nouvelleRepetition = new Runnable() {
            @Override
            public void run() {
                // Vérifier que cette touche est toujours active
                if (repetitions.get(touche) == this) {
                    traiterTouche(touche);
                    handler.postDelayed(this, intervalleRepetition);
                }
            }
        };
        repetitions.put(touche, nouvelleRepetition);
        handler.postDelayed(nouvelleRepetition, delaiRepetition);
    }
    @Override
    public void onKeyUp(String touche) {
        if (touche == null) {return;}
        Runnable ancienneRepetition = repetitions.remove(touche);
        if (ancienneRepetition != null) {handler.removeCallbacks(ancienneRepetition);}
        reinitialiserVerrouillages();
        actualiserClavier();
    }
    // --- APPUI LONG --- //
    @Override
    public void onLongPress(String toucheOriginale, String caractere) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || caractere == null) {return;}
        if (shiftActif()) {caractere = caractere.toUpperCase();}
        ic.commitText(caractere, 1);
        reinitialiserSelection();
        reinitialiserVerrouillages();
        actualiserClavier();
    }
    // --- ENVOYER UN EVENEMENT CLAVIER --- //
    private boolean envoyerTouche(InputConnection ic, int code, int meta) {
        if (ic == null) {return false;}
        long maintenant = android.os.SystemClock.uptimeMillis();
        KeyEvent evenementDown = new KeyEvent(maintenant, maintenant, KeyEvent.ACTION_DOWN, code, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE);
        boolean resultat1 = ic.sendKeyEvent(evenementDown);
        long maintenant2 = android.os.SystemClock.uptimeMillis();
        KeyEvent evenementUp = new KeyEvent(maintenant, maintenant2, KeyEvent.ACTION_UP, code, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE);
        boolean resultat2 = ic.sendKeyEvent(evenementUp);
        return resultat1 || resultat2;
    }
    // --- RECUPERER LE TEXTE AUTOUR DU CURSEUR --- //
    private ExtractedText recupererTexte(InputConnection ic) {
        if (ic == null) {return null;}
        ExtractedTextRequest request = new ExtractedTextRequest();
        request.hintMaxChars = 100000;
        request.hintMaxLines = 1000;
        try {
            return ic.getExtractedText(request, 0);
        } catch (Exception e) {return null;}
    }
    // --- SUPPRIMER TEXTE OU SELECTION --- //
    private void supprimerTexte(InputConnection ic, boolean avant) {
        if (ic == null) {return;}
        ExtractedText extrait = recupererTexte(ic);
        if (extrait != null) {
            int debut = extrait.selectionStart;
            int fin = extrait.selectionEnd;
            // Une sélection existe.
            if (debut != fin) {
                ic.commitText("", 1);
                reinitialiserSelection();
                return;
            }
        }
        if (avant) {
            // EFFACER : suppression avant le curseur.
            boolean resultat = ic.deleteSurroundingText(1, 0);
            if (!resultat) {envoyerTouche(ic, KeyEvent.KEYCODE_DEL, 0);}
        } else {
            // SUPPR : essayer d'abord l'événement clavier
            boolean resultat = envoyerTouche(ic, KeyEvent.KEYCODE_FORWARD_DEL, 0);
            // Solution de secours.
            if (!resultat) {ic.deleteSurroundingText(0, 1);}
        }
        reinitialiserSelection();
    }
    // --- TRAITEMENT DES TOUCHES --- //
    private void traiterTouche(String touche) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || touche == null) {return;}
        if (ctrlPhysique) ctrlUtilise = true;
        if (fnPhysique) fnUtilise = true;
        int meta = 0;
        if (shiftActif()) {meta |= KeyEvent.META_SHIFT_ON;}
        if (ctrlActif()) {meta |= KeyEvent.META_CTRL_ON;}
        // --- FN + CHIFFRES --- //
        if (fnActif() && touche.length() == 1 && touche.charAt(0) >= '0' && touche.charAt(0) <= '9') {
            int chiffre = touche.charAt(0) - '0';
            int code = KeyEvent.KEYCODE_F1 + (chiffre == 0 ? 9 : chiffre - 1);
            envoyerTouche(ic, code, meta);
            return;
        }
        // --- IDENTIFIER LES FLECHES --- //
        boolean gauche = touche.equals("CURSEUR_GAUCHE");
        boolean droite = touche.equals("CURSEUR_DROITE");
        boolean haut = touche.equals("CURSEUR_HAUT");
        boolean bas = touche.equals("CURSEUR_BAS");
        // --- FN + CURSEUR --- //
        if (fnActif()) {
            if (gauche) {
                reinitialiserSelection();
                envoyerTouche(ic, KeyEvent.KEYCODE_MOVE_HOME, meta);
                return;
            }
            if (droite) {
                reinitialiserSelection();
                envoyerTouche(ic, KeyEvent.KEYCODE_MOVE_END, meta);
                return;
            }
            if (haut) {
                reinitialiserSelection();
                envoyerTouche(ic, KeyEvent.KEYCODE_PAGE_UP, meta);
                return;
            }
            if (bas) {
                reinitialiserSelection();
                envoyerTouche(ic, KeyEvent.KEYCODE_PAGE_DOWN, meta);
                return;
            }
        }
        // --- CTRL + EFFACER / CTRL + SUPPR --- //
        if (touche.equals("EFFACER")) {
            if (ctrlActif()) {
                envoyerTouche(ic, KeyEvent.KEYCODE_DEL, KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON);
            } else {
                supprimerTexte(ic, true);
            }
            reinitialiserSelection();
            return;
        }
        if (touche.equals("SUPPR")) {
            if (ctrlActif()) {
                envoyerTouche(ic, KeyEvent.KEYCODE_FORWARD_DEL, KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON);
            } else {
                supprimerTexte(ic, false);
            }
            reinitialiserSelection();
            return;
        }
        // --- CTRL + LETTRES --- //
        if (ctrlActif() &&
            touche.length() == 1 &&
            Character.isLetter(touche.charAt(0))) {
            char c = Character.toUpperCase(touche.charAt(0));
            if (c >= 'A' && c <= 'Z') {
                int code = KeyEvent.KEYCODE_A + (c - 'A');
                reinitialiserSelection();
                envoyerTouche(ic, code, meta);
                return;
            }
        }
        // --- ESPACE --- //
        if (touche.equals("ESPACE")) {
            ic.commitText(" ", 1);
            reinitialiserSelection();
            return;
        }
        // --- ENTREE --- //
        if (touche.equals("ENTRÉE")) {
            envoyerTouche(ic, KeyEvent.KEYCODE_ENTER, meta);
            reinitialiserSelection();
            return;
        }
        // --- TABULATION --- //
        if (touche.equals("TAB")) {
            envoyerTouche(ic, KeyEvent.KEYCODE_TAB, meta);
            reinitialiserSelection();
            return;
        }
        // --- FLECHES --- //
        if (gauche) {
            traiterFleche(ic, "←", KeyEvent.KEYCODE_DPAD_LEFT, meta);
            return;
        }
        if (droite) {
            traiterFleche(ic, "→", KeyEvent.KEYCODE_DPAD_RIGHT, meta);
            return;
        }
        if (haut) {
            traiterFleche(ic, "↑", KeyEvent.KEYCODE_DPAD_UP, meta);
            return;
        }
        if (bas) {
            traiterFleche(ic, "↓", KeyEvent.KEYCODE_DPAD_DOWN, meta);
            return;
        }
        // --- LETTRES ET CARACTERES --- //
        if (shiftActif()) {ic.commitText(touche.toUpperCase(), 1);}
        else {ic.commitText(touche, 1);}
        reinitialiserSelection();
    }
    // --- TRAITEMENT DES FLECHES --- //
    private void traiterFleche(InputConnection ic, String direction, int code, int meta) {
        if (!shiftActif()) {
            reinitialiserSelection();
            envoyerTouche(ic, code, meta);
            return;
        }
        String directionSelection = direction;
        if (ctrlActif()) {
            if (direction.equals("←")) {directionSelection = "CTRL←";}
            if (direction.equals("→")) {directionSelection = "CTRL→";}
        }
        boolean resultat = deplacerAvecSelection(ic, directionSelection);
        if (!resultat) {
            reinitialiserSelection();
            envoyerTouche(ic, code, meta);
        }
    }
    // --- SELECTION DU TEXTE --- //
    private boolean deplacerAvecSelection(InputConnection ic, String direction) {
        ExtractedText extrait = recupererTexte(ic);
        if (extrait == null || extrait.text == null) {return false;}
        String texte = extrait.text.toString();
        int base = extrait.startOffset;
        int debut = base + extrait.selectionStart;
        int fin = base + extrait.selectionEnd;
        boolean selectionAndroidModifiee = false;
        if (selectionEnCours && selectionAncre >= 0 && selectionFocus >= 0) {
            int debutAttendu = Math.min(selectionAncre, selectionFocus);
            int finAttendue = Math.max(selectionAncre, selectionFocus);
            int debutReel = Math.min(debut, fin);
            int finReel = Math.max(debut, fin);
            if (debutReel != debutAttendu || finReel != finAttendue) {selectionAndroidModifiee = true;}
        }
        if (!selectionEnCours || selectionAndroidModifiee || selectionAncre < 0 ||
            selectionFocus < 0) {
            selectionAncre = debut;
            selectionFocus = debut;
            if (debut != fin) {
                if (direction.equals("←") || direction.equals("CTRL←")) {
                    selectionAncre = fin;
                    selectionFocus = debut;
                } else {
                    selectionAncre = debut;
                    selectionFocus = fin;
                }
            }
        }
        int position = selectionFocus - base;
        if (position < 0 || position > texte.length()) {
            reinitialiserSelection();
            return false;
        }
        int nouvellePosition = position;
        if (direction.equals("←")) {
            if (nouvellePosition > 0) {nouvellePosition--;}
        } else if (direction.equals("→")) {
            if (nouvellePosition < texte.length()) {nouvellePosition++;}
        } else if (direction.equals("CTRL←")) {
            while (nouvellePosition > 0 && Character.isWhitespace(texte.charAt(nouvellePosition - 1))) {
                nouvellePosition--;
            }
            while (nouvellePosition > 0 && Character.isLetterOrDigit(texte.charAt(nouvellePosition - 1))) {
                nouvellePosition--;
            }
        } else if (direction.equals("CTRL→")) {
            while (nouvellePosition < texte.length() && Character.isLetterOrDigit(texte.charAt(nouvellePosition))) {
                nouvellePosition++;
            }
            while (nouvellePosition < texte.length() && Character.isWhitespace(texte.charAt(nouvellePosition))) {
                nouvellePosition++;
            }
        } else if (direction.equals("↑")) {
            if (texte.indexOf('\n') == -1) {
                nouvellePosition = 0;
            } else {
                int debutLigne = texte.lastIndexOf('\n', Math.max(0, nouvellePosition - 1)) + 1;
                int colonne = nouvellePosition - debutLigne;
                if (debutLigne > 0) {
                    int finPrecedente = debutLigne - 1;
                    int debutPrecedent = texte.lastIndexOf('\n', Math.max(0, finPrecedente - 1)) + 1;
                    nouvellePosition = Math.min(debutPrecedent + colonne, finPrecedente);
                } else {nouvellePosition = 0;}
            }
        } else if (direction.equals("↓")) {
            if (texte.indexOf('\n') == -1) {
                nouvellePosition = texte.length();
            } else {
                int debutLigne = texte.lastIndexOf('\n', Math.max(0, nouvellePosition - 1)) + 1;
                int colonne = nouvellePosition - debutLigne;
                int finLigne = texte.indexOf('\n', nouvellePosition);
                if (finLigne != -1) {
                    int debutSuivant = finLigne + 1;
                    int finSuivant = texte.indexOf('\n', debutSuivant);
                    if (finSuivant == -1) {finSuivant = texte.length();}
                    nouvellePosition = Math.min(debutSuivant + colonne, finSuivant);
                } else {nouvellePosition = texte.length();}
            }
        }
        int nouveauFocus = base + nouvellePosition;
        boolean accepte = ic.setSelection(selectionAncre, nouveauFocus);
        if (accepte) {
            selectionFocus = nouveauFocus;
            selectionEnCours = true;
            return true;
        }
        return false;
    }
    // --- REINITIALISER LES VERROUILLAGES --- //
    private void reinitialiserVerrouillages() {
        shiftUneFois = false;
        ctrlVerrouille = false;
        fnVerrouille = false;
    }
    // --- DESTRUCTION --- //
    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        repetitions.clear();
        reinitialiserSelection();
        for (int i = 0; i < outils.size(); i++) {outils.get(i).nettoyer();}
        outils.clear();
        if (clavier != null) {
            clavier.nettoyer();
            clavier = null;
        }
        if (instance == this) {instance = null;}
        super.onDestroy();
    }
}

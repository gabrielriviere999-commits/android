package com.gabriel.clavierbluetooth;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;
/* Actions personnalisables de la disposition GAMING : modèle en
 * mémoire, sauvegarde/import JSON dans les préférences, et interface
 * (grille de boutons en jeu, mode d'édition, dialogues). */
public class GamingActions {
    public static class ActionPersonnalisee {
        public final String nom;
        public final String touche;
        public final int usage;
        public final Integer couleur;
        public ActionPersonnalisee(String nom, String touche, int usage) {this(nom, touche, usage, null);}
        public ActionPersonnalisee(String nom, String touche, int usage, Integer couleur) {
            this.nom = nom;
            this.touche = touche;
            this.usage = usage;
            this.couleur = couleur;
        }
    }
    private static final String PREF_ACTIONS_GAMING = "actions_gaming";
    private static final String PREF_NOMBRE_ACTIONS_PAR_LIGNE = "nombre_actions_par_ligne";
    private final MainActivity activity;
    private final InputRouter router;
    private final ArrayList<ActionPersonnalisee> actionsPersonnalisees = new ArrayList<ActionPersonnalisee>();
    private LinearLayout zoneActions;
    public boolean modeModificationActions = false;
    public int nombreActionsParLigne = 6;
    public GamingActions(MainActivity activity, InputRouter router) {
        this.activity = activity;
        this.router = router;
    }
    public boolean isModeModification() {return modeModificationActions;}
    public void basculerModification() {modeModificationActions = !modeModificationActions;}
    public void charger() {
        actionsPersonnalisees.clear();
        String sauvegarde = activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).getString(PREF_ACTIONS_GAMING, null);
        if (sauvegarde != null) {
            try {
                JSONArray tableau = new JSONArray(sauvegarde);
                for (int i = 0; i < tableau.length(); i++) {
                    JSONObject objet = tableau.getJSONObject(i);
                    Integer couleur = null;
                    if (objet.has("couleur") && !objet.isNull("couleur")) {
                        String hex = objet.getString("couleur").trim();
                        if (hex.length() > 0) {
                            couleur = Color.parseColor(hex);
                        }
                    }
                    actionsPersonnalisees.add(new ActionPersonnalisee(
                        objet.getString("nom"),
                        objet.getString("touche"),
                        objet.getInt("usage"),
                        couleur
                    ));
                }
                nombreActionsParLigne = activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).getInt(PREF_NOMBRE_ACTIONS_PAR_LIGNE, 6);
                if (nombreActionsParLigne < 1 || nombreActionsParLigne > 20) {nombreActionsParLigne = 6;}
                return;
            } catch (Exception e) {actionsPersonnalisees.clear();}
        }
        // Première utilisation : reprend les actions Gaming existantes.
        ajouterActionDefaut("Inventaire", "E", 0x08);
        ajouterActionDefaut("Jeter", "A / Q", 0x14);
        ajouterActionDefaut("2e main", "F", 0x09);
        ajouterActionDefaut("Chat", "T", 0x17);
        ajouterActionDefaut("Commande", "/", 0x38);
        ajouterActionDefaut("Menu", "Esc", 0x29);
        ajouterActionDefaut("Joueurs", "Tab", 0x2B);
        ajouterActionDefaut("Cacher interface", "F1", 0x3A);
        ajouterActionDefaut("Capture d'écran", "F2", 0x3B);
        ajouterActionDefaut("Debug", "F3", 0x3C);
        ajouterActionDefaut("Camera", "F5", 0x3E);
        ajouterActionDefaut("Zoom", "C", 0x06);
        ajouterActionDefaut("S'accroupir", "Shift", 0xE1);
        ajouterActionDefaut("Courir", "Ctrl", 0xE0);
        ajouterActionDefaut("Sauter", "Espace", 0x2C);
        ajouterActionDefaut("Entrée", "Entrée", 0x28);
        ajouterActionDefaut("Retour arrière", "⌫", 0x2A);
        sauvegarder();
    }
    private void ajouterActionDefaut(String nom, String touche, int usage) {
        actionsPersonnalisees.add(new ActionPersonnalisee(nom, touche, usage));
    }
    /* Construit la section des actions dans la zone des touches. */
    public void construireSection(LinearLayout zoneTouches) {
        zoneActions = new LinearLayout(activity);
        zoneActions.setOrientation(LinearLayout.VERTICAL);
        zoneTouches.addView(zoneActions);
        afficherActionsPersonnalisees();
    }
    public String creerJson() {
        JSONArray tableau = new JSONArray();
        try {
            for (ActionPersonnalisee action : actionsPersonnalisees) {
                JSONObject objet = new JSONObject();
                objet.put("nom", action.nom);
                objet.put("touche", action.touche);
                objet.put("usage", action.usage);
                if (action.couleur != null) {
                    objet.put("couleur", String.format("#%06X", 0xFFFFFF & action.couleur));
                }
                tableau.put(objet);
            }
        } catch (Exception e) {activity.afficher("Impossible de préparer le JSON des actions.");}
        try {return tableau.toString(2).replace("\\/", "/");}
        catch (org.json.JSONException e) {
            // Repli compatible avec les versions Android où le formatage peut échouer.
            return tableau.toString().replace("\\/", "/");
        }
    }
    public void importerJson(String json) {
        try {
            JSONArray tableau = new JSONArray(json);
            ArrayList<ActionPersonnalisee> nouvellesActions = new ArrayList<ActionPersonnalisee>();
            for (int i = 0; i < tableau.length(); i++) {
                JSONObject objet = tableau.getJSONObject(i);
                String nom = objet.getString("nom").trim();
                String touche = objet.getString("touche").trim();
                int usage = objet.getInt("usage");
                if (nom.length() == 0 || touche.length() == 0 || usage < 0 || usage > 255) {throw new Exception("Action invalide à la ligne " + (i + 1));}
                Integer couleur = null;
                if (objet.has("couleur") && !objet.isNull("couleur")) {
                    String hex = objet.getString("couleur").trim();
                    if (hex.length() > 0) {
                        if (!hex.matches("#[0-9a-fA-F]{6}")) {throw new Exception("Couleur hexadécimale invalide à la ligne " + (i + 1));}
                        couleur = Color.parseColor(hex);
                    }
                }
                nouvellesActions.add(new ActionPersonnalisee(nom, touche, usage, couleur));
            }
            actionsPersonnalisees.clear();
            actionsPersonnalisees.addAll(nouvellesActions);
            sauvegarder();
            afficherActionsPersonnalisees();
            activity.afficher("Actions importées avec succès.");
        } catch (Exception e) {activity.afficher("JSON invalide : " + e.getMessage());}
    }
    public void sauvegarder() {
        JSONArray tableau = new JSONArray();
        try {
            for (ActionPersonnalisee action : actionsPersonnalisees) {
                JSONObject objet = new JSONObject();
                objet.put("nom", action.nom);
                objet.put("touche", action.touche);
                objet.put("usage", action.usage);
                if (action.couleur != null) {
                    objet.put("couleur", String.format("#%06X", 0xFFFFFF & action.couleur));
                }
                tableau.put(objet);
            }
            activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE).edit()
                .putString(PREF_ACTIONS_GAMING, tableau.toString())
                .apply();
        } catch (Exception e) {
            activity.afficher("Impossible de sauvegarder les actions.");
        }
    }
    public void afficherActionsPersonnalisees() {
        if (zoneActions == null) return;
        zoneActions.removeAllViews();
        if (modeModificationActions) {
            Button ajouter = new Button(activity);
            ajouter.setText("+ Ajouter une action");
            ajouter.setAllCaps(false);
            zoneActions.addView(ajouter);
            ajouter.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    afficherDialogueAction(-1);
                }
            });
            // Zone d'édition/transport du JSON des actions.
            final EditText champJsonActions = new EditText(activity);
            champJsonActions.setTextSize(12);
            champJsonActions.setGravity(Gravity.TOP | Gravity.LEFT);
            champJsonActions.setSingleLine(false);
            champJsonActions.setHorizontallyScrolling(false);
            champJsonActions.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            champJsonActions.setHint("Le JSON des actions apparaîtra ici...");
            champJsonActions.setMinLines(4);
            champJsonActions.setMaxLines(20);
            champJsonActions.setOnTouchListener(new View.OnTouchListener() {
                public boolean onTouch(View v, MotionEvent event) {
                    int action = event.getActionMasked();
                    if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {UiHelper.bloquerDefilementParent(v, true);}
                    else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {UiHelper.bloquerDefilementParent(v, false);}
                    return false;
                }
            });
            champJsonActions.setVisibility(View.GONE);
            zoneActions.addView(champJsonActions, new LinearLayout.LayoutParams(-1, UiHelper.dp(activity, 150)));
            Button afficherJson = new Button(activity);
            afficherJson.setText("Afficher le JSON des actions");
            afficherJson.setAllCaps(false);
            zoneActions.addView(afficherJson);
            afficherJson.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (champJsonActions.getVisibility() != View.VISIBLE) {
                        champJsonActions.setVisibility(View.VISIBLE);
                    }
                    champJsonActions.setText(creerJson());
                    champJsonActions.setSelection(champJsonActions.length());
                }
            });
            Button importerJson = new Button(activity);
            importerJson.setText("Importer le JSON des actions");
            importerJson.setAllCaps(false);
            zoneActions.addView(importerJson);
            importerJson.setOnClickListener(new View.OnClickListener() {public void onClick(View v) {importerJson(champJsonActions.getText().toString());}});
            // Réglage du nombre maximal de boutons d'action par rangée.
            Button reglerNombreParLigne = new Button(activity);
            reglerNombreParLigne.setText("Nombre d'actions par ligne : " + nombreActionsParLigne);
            reglerNombreParLigne.setAllCaps(false);
            zoneActions.addView(reglerNombreParLigne);
            reglerNombreParLigne.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    final EditText champNombre = new EditText(activity);
                    champNombre.setSingleLine(true);
                    champNombre.setInputType(InputType.TYPE_CLASS_NUMBER);
                    champNombre.setText(String.valueOf(nombreActionsParLigne));
                    champNombre.setSelectAllOnFocus(true);
                    LinearLayout contenuNombre = new LinearLayout(activity);
                    contenuNombre.setOrientation(LinearLayout.VERTICAL);
                    contenuNombre.setPadding(UiHelper.dp(activity, 20), UiHelper.dp(activity, 8), UiHelper.dp(activity, 20), 0);
                    TextView explication = new TextView(activity);
                    explication.setText("Nombre maximum de boutons sur chaque ligne (1 à 20) :");
                    contenuNombre.addView(explication);
                    contenuNombre.addView(champNombre);
                    new AlertDialog.Builder(activity)
                        .setTitle("Actions par ligne")
                        .setView(contenuNombre)
                        .setNegativeButton("Annuler", null)
                        .setPositiveButton("Valider", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                String valeur = champNombre.getText().toString().trim();
                                int nombre;
                                try {
                                    nombre = Integer.parseInt(valeur);
                                } catch (NumberFormatException e) {
                                    activity.afficher("Entre un nombre entre 1 et 20.");
                                    return;
                                }
                                if (nombre < 1 || nombre > 20) {
                                    activity.afficher("Le nombre doit être compris entre 1 et 20.");
                                    return;
                                }
                                nombreActionsParLigne = nombre;
                                activity.getSharedPreferences(MainActivity.PREFS, MainActivity.MODE_PRIVATE)
                                    .edit()
                                    .putInt(PREF_NOMBRE_ACTIONS_PAR_LIGNE, nombreActionsParLigne)
                                    .apply();
                                afficherActionsPersonnalisees();
                                activity.afficher("Nombre d'actions par ligne enregistré : " + nombreActionsParLigne);
                            }
                        })
                        .show();
                }
            });
            for (int i = 0; i < actionsPersonnalisees.size(); i++) {
                final int index = i;
                ActionPersonnalisee action = actionsPersonnalisees.get(i);
                LinearLayout ligne = new LinearLayout(activity);
                ligne.setOrientation(LinearLayout.HORIZONTAL);
                ligne.setGravity(Gravity.CENTER_VERTICAL);
                TextView texte = new TextView(activity);
                texte.setText(action.nom + "  [" + action.touche + "]");
                texte.setTextColor(Color.WHITE);
                texte.setTextSize(13);
                ligne.addView(texte, new LinearLayout.LayoutParams(0, UiHelper.dp(activity, 46), 1));
                UiHelper.ajouterPetitBouton(ligne, "▲", new View.OnClickListener() {public void onClick(View v) { deplacerAction(index, -1); }});
                UiHelper.ajouterPetitBouton(ligne, "▼", new View.OnClickListener() {public void onClick(View v) { deplacerAction(index, 1); }});
                UiHelper.ajouterPetitBouton(ligne, "_", new View.OnClickListener() {public void onClick(View v) { afficherDialogueAction(index); }});
                UiHelper.ajouterPetitBouton(ligne, "X", new View.OnClickListener() {public void onClick(View v) { supprimerAction(index); }});
                zoneActions.addView(ligne);
            }
        } else {
            LinearLayout ligne = null;
            for (int i = 0; i < actionsPersonnalisees.size(); i++) {
                if (i % nombreActionsParLigne == 0) {
                    ligne = UiHelper.nouvelleRangeeDans(activity, zoneActions);
                }
                ActionPersonnalisee action = actionsPersonnalisees.get(i);
                ajouterBoutonAction(ligne, action);
            }
        }
    }
    private void ajouterBoutonAction(LinearLayout ligne, final ActionPersonnalisee action) {
        Button bouton = new Button(activity);
        bouton.setText(action.touche + "\n" + action.nom);
        bouton.setTextColor(UiHelper.COULEUR_TEXTE);
        bouton.setTextSize(11);
        bouton.setAllCaps(false);
        bouton.setPadding(0, 0, 0, 0);
        bouton.setMinWidth(0);
        bouton.setMinimumWidth(0);
        bouton.setMinHeight(0);
        // Même rendu que les touches du clavier : fond arrondi et
        // changement de couleur à l'appui, compatible Android 4.
        GradientDrawable fondAction = new GradientDrawable();
        int couleurAction = action.couleur != null ? action.couleur : UiHelper.COULEUR_TOUCHE;
        // Actions bleues
        if (action.couleur == null) {
            switch (action.nom) {
                case "Inventaire":
                case "Jeter":
                case "2e main":
                    couleurAction = Color.rgb(45, 80, 115);
                    break;
                // Actions marron
                case "Menu":
                case "Joueurs":
                case "Entrée":
                case "Retour arrière":
                    couleurAction = Color.rgb(95, 65, 45);
                    break;
                // Actions vertes
                case "S'accroupir":
                case "Courir":
                case "Sauter":
                    couleurAction = Color.rgb(53, 107, 69);
                    break;
            }
        }
        fondAction.setColor(couleurAction);
        fondAction.setCornerRadius(UiHelper.dp(activity, 20));
        GradientDrawable fondActionPresse = new GradientDrawable();
        fondActionPresse.setColor(Color.argb(220, 130, 170, 210));
        fondActionPresse.setCornerRadius(UiHelper.dp(activity, 20));
        StateListDrawable etatsAction = new StateListDrawable();
        etatsAction.addState(new int[] { android.R.attr.state_pressed }, fondActionPresse);
        etatsAction.addState(new int[] {}, fondAction);
        bouton.setBackgroundDrawable(etatsAction);
        bouton.setOnTouchListener(new View.OnTouchListener() {
            private int doigtActif = -1;
            public boolean onTouch(View v, MotionEvent event) {
                int evenement = event.getActionMasked();
                int index = event.getActionIndex();
                if (evenement == MotionEvent.ACTION_DOWN) {
                    doigtActif = event.getPointerId(index);
                    if (!modeModificationActions) {
                        int usage = action.usage;
                        int modifier = 0;
                        // Les usages HID 0xE0 à 0xE7 sont des modificateurs.
                        if (usage >= 0xE0 && usage <= 0xE7) {
                            modifier = 1 << (usage - 0xE0);
                            usage = 0;
                        }
                        router.enregistrerTouche(v, new KeySpec(usage, modifier));
                        v.setPressed(true);
                        router.envoyerRapportClavier();
                    }
                    return true;
                }
                if (evenement == MotionEvent.ACTION_POINTER_DOWN) {
                    return true;
                }
                if (evenement == MotionEvent.ACTION_POINTER_UP) {
                    if (event.getPointerId(index) == doigtActif) {
                        doigtActif = -1;
                        router.relacherTouche(v);
                        v.setPressed(false);
                        router.envoyerRapportClavier();
                    }
                    return true;
                }
                if (evenement == MotionEvent.ACTION_UP ||
                    evenement == MotionEvent.ACTION_CANCEL) {
                    doigtActif = -1;
                    router.relacherTouche(v);
                    v.setPressed(false);
                    router.envoyerRapportClavier();
                    return true;
                }
                return true;
            }
        });
        ligne.addView(bouton, new LinearLayout.LayoutParams(0, -1, 1));
    }
    private void deplacerAction(int index, int direction) {
        int destination = index + direction;
        if (destination < 0 || destination >= actionsPersonnalisees.size()) return;
        ActionPersonnalisee action = actionsPersonnalisees.remove(index);
        actionsPersonnalisees.add(destination, action);
        sauvegarder();
        afficherActionsPersonnalisees();
    }
    private void supprimerAction(final int index) {
        new AlertDialog.Builder(activity)
            .setTitle("Supprimer cette action ?")
            .setMessage(actionsPersonnalisees.get(index).nom)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Supprimer", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    actionsPersonnalisees.remove(index);
                    sauvegarder();
                    afficherActionsPersonnalisees();
                }
            }).show();
    }
    private void afficherDialogueAction(final int index) {
        final boolean nouvelle = index < 0;
        // Les trois champs correspondent exactement aux propriétés du JSON :
        // nom (texte), touche (texte) et usage (entier décimal).
        final EditText champNom = new EditText(activity);
        champNom.setSingleLine(true);
        champNom.setHint("Nom");
        final EditText champTouche = new EditText(activity);
        champTouche.setSingleLine(true);
        champTouche.setHint("Touche (ex. E, F6, Entrée)");
        final EditText champUsage = new EditText(activity);
        champUsage.setSingleLine(true);
        champUsage.setInputType(InputType.TYPE_CLASS_NUMBER);
        champUsage.setHint("Usage HID (nombre décimal, ex. 8)");
        final EditText champCouleur = new EditText(activity);
        champCouleur.setSingleLine(true);
        champCouleur.setHint("Couleur hexadécimale (ex. #FF0000)");
        if (!nouvelle) {
            ActionPersonnalisee action = actionsPersonnalisees.get(index);
            champNom.setText(action.nom);
            champTouche.setText(action.touche);
            champUsage.setText(String.valueOf(action.usage));
            if (action.couleur != null) {champCouleur.setText(String.format("#%06X", 0xFFFFFF & action.couleur));}
        }
        LinearLayout contenu = new LinearLayout(activity);
        contenu.setOrientation(LinearLayout.VERTICAL);
        int marge = UiHelper.dp(activity, 20);
        contenu.setPadding(marge, UiHelper.dp(activity, 8), marge, 0);
        contenu.addView(champNom);
        contenu.addView(champTouche);
        contenu.addView(champUsage);
        contenu.addView(champCouleur);
        final AlertDialog dialogue = new AlertDialog.Builder(activity)
            .setTitle(nouvelle ? "Nouvelle action" : "Modifier l'action")
            .setView(contenu)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer", null)
            .create();
        dialogue.show();
        dialogue.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String nom = champNom.getText().toString().trim();
                    String touche = champTouche.getText().toString().trim();
                    String texteUsage = champUsage.getText().toString().trim();
                    if (nom.length() == 0 || touche.length() == 0 || texteUsage.length() == 0) {
                        activity.afficher("Remplis les champs nom, touche et usage.");
                        return;
                    }
                    int usage;
                    try {usage = Integer.parseInt(texteUsage);} catch (NumberFormatException e) {
                        activity.afficher("L'usage doit être un nombre entier décimal.");
                        return;
                    }
                    if (usage < 0 || usage > 255) {
                        activity.afficher("L'usage doit être compris entre 0 et 255.");
                        return;
                    }
                    String texteCouleur = champCouleur.getText().toString().trim();
                    Integer couleur = null;
                    if (texteCouleur.length() > 0) {
                        if (!texteCouleur.matches("#[0-9a-fA-F]{6}")) {
                            activity.afficher("La couleur doit être au format #RRGGBB.");
                            return;
                        }
                        couleur = Color.parseColor(texteCouleur);
                    }
                    ActionPersonnalisee action = new ActionPersonnalisee(nom, touche, usage, couleur);
                    if (nouvelle) actionsPersonnalisees.add(action);
                    else actionsPersonnalisees.set(index, action);
                    sauvegarder();
                    afficherActionsPersonnalisees();
                    dialogue.dismiss();
                }
            });
    }
}

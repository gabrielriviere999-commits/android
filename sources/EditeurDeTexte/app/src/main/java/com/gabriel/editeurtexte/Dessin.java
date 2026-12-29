package com.gabriel.editeurtexte;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.ViewParent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.Toast;
import java.util.ArrayDeque;
import java.util.ArrayList;
/** Outils de dessin ASCII appliqués directement au contenu de l'EditText. */
public final class Dessin {
    private static final String[] OUTILS = {
        "Édition", "Libre", "Gomme", "Ligne", "Flèche",
        "Rectangle", "Ellipse", "Remplir", "Texte", "Sélection"
    };
    private final Activity activity;
    private final EditText editor;
    private Button bouton;
    private ArrayList<String> dessinEnCours;
    private ArrayList<String> baseGeste;
    private String styleRectangle = "classic";
    private int dernierX, dernierY;
    private String outil = "Édition";
    private char caractere = '*';
    private int sx, sy, ex, ey;
    private boolean geste;
    private boolean selection;
    private boolean duplicationEnCours;
    private boolean miroirCopie = false;
    private boolean miroirGaucheHaut = false;
    private char[][] blocDeplacement;
    private int origineX, origineY;
    private int ax, ay, bx, by;
    private final Paint mesure = new Paint();
    private final ApercuDrawable apercu = new ApercuDrawable();
    private Dessin(EditText e) {
        editor = e;
        activity = (Activity) e.getContext();
        android.content.SharedPreferences preferences = activity.getSharedPreferences("preferences_dessin", Activity.MODE_PRIVATE);
        caractere = preferences.getString("caractere", "*").charAt(0);
        styleRectangle = preferences.getString("styleRectangle", "classic");
        if (android.os.Build.VERSION.SDK_INT >= 18) {editor.getOverlay().add(apercu);}
        mesure.setAntiAlias(false);
        editor.setOnTouchListener(new View.OnTouchListener() {
                @Override public boolean onTouch(View v, MotionEvent event) {
                    if ("Édition".equals(outil)) return false;
                    int action = event.getActionMasked();
                    if (action == MotionEvent.ACTION_DOWN) {
                        // Empêche les ScrollView parents de voler le geste : le doigt
                        // reste capturé par l'éditeur jusqu'au relâchement.
                        ViewParent parent = editor.getParent();
                        while (parent != null) {
                            parent.requestDisallowInterceptTouchEvent(true);
                            parent = parent.getParent();
                        }
                    }
                    traiterTouch(event);
                    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                        ViewParent parent = editor.getParent();
                        while (parent != null) {
                            parent.requestDisallowInterceptTouchEvent(false);
                            parent = parent.getParent();
                        }
                    }
                    return true;
                }
            });
    }
    public static Dessin instance;
    public static void installer(EditText editor) {
        if (editor == null) return;
        instance = new Dessin(editor);
    }
    public static void afficherMenu(Activity activity, EditText editor, Button bouton) {
        if (editor == null || bouton == null) return;
        if (instance == null || instance.editor != editor) installer(editor);
        instance.bouton = bouton;
        instance.menu();
    }
    private void menu() {
        final android.widget.LinearLayout layout =
            new android.widget.LinearLayout(activity);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(12), dp(18), dp(8));
        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        scroll.addView(layout);
        // CARACTÈRE PERSONNALISÉ
        ajouterTitre(layout, "CARACTÈRE PERSONNALISÉ");
        final EditText champCaractere = new EditText(activity);
        champCaractere.setSingleLine(true);
        champCaractere.setText(String.valueOf(caractere));
        champCaractere.setTextSize(18);
        champCaractere.setHint("Exemple : *");
        champCaractere.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1)});
        layout.addView(champCaractere);
        champCaractere.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (s.length() > 0) {
                        caractere = s.charAt(0);
                    } else {
                        caractere = '*';
                    }
                    editor.invalidate();
                }
                @Override
                public void afterTextChanged(android.text.Editable s) {}
            }
        );
        // STYLE DU RECTANGLE
        ajouterTitre(layout, "STYLE DU RECTANGLE");
        final String[] nomsStyles = {
            "Classique +-|",
            "Pointillé .:",
            "Arrondi .-|",
            "Ondulé ¤~¦",
            "Caractère personnalisé"
        };
        final String[] valeursStyles = {
            "classic",
            "dotted",
            "rounded",
            "wavy",
            "character"
        };
        final android.widget.Spinner spinner = new android.widget.Spinner(activity);
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item, nomsStyles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        for (int i = 0; i < valeursStyles.length; i++) {
            if (valeursStyles[i].equals(styleRectangle)) {
                spinner.setSelection(i);
                break;
            }
        }
        layout.addView(spinner);
        spinner.setOnItemSelectedListener(
            new android.widget.AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(
                    android.widget.AdapterView<?> parent,
                    View view, int position, long id) {
                    styleRectangle = valeursStyles[position];
                    editor.invalidate();
                }
                @Override
                public void onNothingSelected(
                    android.widget.AdapterView<?> parent) {}
            }
        );
        // Choix de l'outil
        ajouterTitre(layout, "OUTILS DE DESSIN");
        final android.widget.RadioGroup groupe = new android.widget.RadioGroup(activity);
        groupe.setOrientation(android.widget.RadioGroup.VERTICAL);
        for (int i = 0; i < OUTILS.length; i++) {
            android.widget.RadioButton radio = new android.widget.RadioButton(activity);
            radio.setText(OUTILS[i]);
            radio.setId(i + 1);
            radio.setTextSize(15);
            groupe.addView(radio);
            if (OUTILS[i].equals(outil)) {
                radio.setChecked(true);
            }
        }
        layout.addView(groupe);
        groupe.setOnCheckedChangeListener(
            new android.widget.RadioGroup.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(
                    android.widget.RadioGroup group, int checkedId) {
                    if (checkedId <= 0) return;
                    String nouvelOutil = OUTILS[checkedId - 1];
                    if ("Sélection".equals(nouvelOutil)
                        && "Sélection".equals(outil)) {
                        effacerSelection();
                        nouvelOutil = "Édition";
                    }
                    if (!"Sélection".equals(nouvelOutil)
                        && !"Déplacer".equals(nouvelOutil)) {
                        effacerSelection();
                    }
                    outil = nouvelOutil;
                    if ("Édition".equals(outil)) {
                        editor.requestFocus();
                    }
                    bouton.setText("Dessin");
                    editor.invalidate();
                }
            }
        );
        // ACTIONS DE SÉLECTION
        ajouterTitre(layout, "ACTIONS DE SÉLECTION");
        android.widget.LinearLayout actions = new android.widget.LinearLayout(activity);
        actions.setOrientation(android.widget.LinearLayout.VERTICAL);
        // Case Miroir : créer une copie symétrique
        final android.widget.CheckBox caseMiroir = new android.widget.CheckBox(activity);
        caseMiroir.setText("Miroir (copier de l'autre côté)");
        caseMiroir.setChecked(miroirCopie);
        caseMiroir.setOnCheckedChangeListener(
            new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(
                    android.widget.CompoundButton button, boolean checked) {
                    miroirCopie = checked;
                }
            }
        );
        actions.addView(caseMiroir);
        // Case Gauche / Haut
        final android.widget.CheckBox caseGaucheHaut = new android.widget.CheckBox(activity);
        caseGaucheHaut.setText("Gauche / Haut");
        caseGaucheHaut.setChecked(miroirGaucheHaut);
        caseGaucheHaut.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(
                    android.widget.CompoundButton button, boolean checked) {
                    miroirGaucheHaut = checked;
                }
            }
        );
        actions.addView(caseGaucheHaut);
        ajouterBoutonAction(actions, "Déplacer", new Runnable() {
                @Override
                public void run() {
                    if (!selection) {
                        Toast.makeText(activity,
                                       "Sélectionne d'abord une zone.",
                                       Toast.LENGTH_SHORT).show();
                        return;
                    }
                    duplicationEnCours = false;
                    outil = "Déplacer";
                    Toast.makeText(activity, "Fais glisser ton doigt pour déplacer la sélection.", Toast.LENGTH_SHORT).show();
                    bouton.setText("Dessin");
                    editor.invalidate();
                }
            });
        ajouterBoutonAction(actions, "Dupliquer", new Runnable() {
                @Override public void run() {
                    dupliquer();
                }
            });
        ajouterBoutonAction(actions, "Copier (presse-papiers)", new Runnable() {
                @Override public void run() {
                    copier();
                }
            });
        ajouterBoutonAction(actions, "Inverser horizontalement", new Runnable() {
                @Override public void run() {
                    miroir(true);
                }
            });
        ajouterBoutonAction(actions, "Inverser verticalement", new Runnable() {
                @Override public void run() {
                    miroir(false);
                }
            });
        layout.addView(actions);
        // DIALOGUE PRINCIPAL
        final AlertDialog dialogue = new AlertDialog.Builder(activity)
            .setTitle("Menu de dessin")
            .setView(scroll)
            .setNegativeButton("Fermer", null)
            .create();
        // Sauvegarder les préférences à la fermeture
        dialogue.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(android.content.DialogInterface d) {
                    android.content.SharedPreferences preferences = activity.getSharedPreferences("preferences_dessin", Activity.MODE_PRIVATE);
                    preferences.edit()
                        .putString("caractere", String.valueOf(caractere))
                        .putString("styleRectangle", styleRectangle)
                        .apply();
                }
            }
        );
        dialogue.show();
    }
    private void ajouterTitre(android.widget.LinearLayout layout, String titre) {
        android.widget.TextView texte = new android.widget.TextView(activity);
        texte.setText(titre);
        texte.setTextSize(13);
        texte.setTypeface(null, android.graphics.Typeface.BOLD);
        texte.setTextColor(Color.GRAY);
        texte.setPadding(0, dp(18), 0, dp(6));
        layout.addView(texte);
    }
    private void ajouterBoutonAction(android.widget.LinearLayout layout, String texte, final Runnable action) {
        android.widget.Button boutonAction = new android.widget.Button(activity);
        boutonAction.setText(texte);
        boutonAction.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    action.run();
                }
            });
        layout.addView(boutonAction);
    }
    private int dp(int n) { return (int)(n * activity.getResources().getDisplayMetrics().density + .5f); }
    private float largeurCellule() { mesure.set(editor.getPaint()); return Math.max(1f, mesure.measureText("M")); }
    private float hauteurLigne() { return Math.max(1f, editor.getLineHeight()); }
    private int[] cellule(float x, float y) {
        int col = Math.max(0, (int)((x + editor.getScrollX() - editor.getTotalPaddingLeft()) / largeurCellule()));
        int row = Math.max(0, (int)((y + editor.getScrollY() - editor.getTotalPaddingTop()) / hauteurLigne()));
        return new int[]{col,row};
    }
    private void placerCurseur(int x, int y) {
        android.text.Editable texte = editor.getText();
        int debut = 0;
        // Trouver le début de la ligne touchée
        for (int i = 0; i < y; i++) {
            int nouvelleLigne = texte.toString().indexOf('\n', debut);
            if (nouvelleLigne == -1) {
                debut = texte.length();
                break;
            }
            debut = nouvelleLigne + 1;
        }
        // Trouver la fin de la ligne
        int fin = texte.toString().indexOf('\n', debut);
        if (fin == -1) {fin = texte.length();}
        // Positionner le curseur à la colonne touchée
        int position = Math.min(debut + x, fin);
        editor.requestFocus();
        editor.setSelection(position);
    }
    private void traiterTouch(MotionEvent e) {
        int action = e.getActionMasked();
        int[] c = cellule(e.getX(), e.getY());
        int x = c[0], y = c[1];
        if (action == MotionEvent.ACTION_DOWN) {
            placerCurseur(x, y);
            dessinEnCours = lignes();
            baseGeste = new ArrayList<String>(dessinEnCours);
            sx = x; sy = y; ex = x; ey = y; dernierX = x; dernierY = y; geste = true;
            if ("Libre".equals(outil)) { poser(x, y, caractere); actualiserApercu(); }
            else if ("Gomme".equals(outil)) { poser(x, y, ' '); actualiserApercu(); }
            else if ("Remplir".equals(outil)) {
                // Attendre le relâchement du doigt.
            }
            else if ("Texte".equals(outil)) { dessinEnCours = null; baseGeste = null; saisirTexte(x, y); geste = false; }
            else if ("Sélection".equals(outil)) { ax = bx = x; ay = by = y; selection = true; }
            else if (("Déplacer".equals(outil) || duplicationEnCours) && selection) {
                blocDeplacement = extraire();
                if (blocDeplacement == null) {
                    duplicationEnCours = false;
                    return;
                }
                int[] b = bornes();
                origineX = b[0];
                origineY = b[1];
            }
            return;
        }
        if (!geste) return;
        if (action == MotionEvent.ACTION_MOVE) {
            ex = x; ey = y;
            if ("Libre".equals(outil)) { tracerSegment(dernierX, dernierY, x, y, caractere); }
            else if ("Gomme".equals(outil)) { tracerSegment(dernierX, dernierY, x, y, ' '); }
            else if ("Sélection".equals(outil)) { bx = x; by = y; }
            else if (("Déplacer".equals(outil) || duplicationEnCours) && blocDeplacement != null) {
                dessinEnCours = new ArrayList<String>(baseGeste);
                if (duplicationEnCours) {
                    appliquerCopie(x - sx, y - sy);
                } else {
                    appliquerDeplacement(x - sx, y - sy);
                }
                actualiserApercu();
            }
            else if ("Ligne".equals(outil) || "Flèche".equals(outil) || "Rectangle".equals(outil) || "Ellipse".equals(outil)) {
                dessinEnCours = new ArrayList<String>(baseGeste);
                if ("Ligne".equals(outil)) ligne(sx, sy, ex, ey, caractere);
                else if ("Flèche".equals(outil)) dessinerFleche(sx, sy, ex, ey);
                else if ("Rectangle".equals(outil)) rectangle(sx, sy, ex, ey);
                else if ("Ellipse".equals(outil)) ellipse(sx, sy, ex, ey);
                // Aperçu conservé en mémoire pendant le glissement ;
                // l'Editable ne sera modifié qu'au relâchement.
            }
            if ("Libre".equals(outil) || "Gomme".equals(outil) || "Ligne".equals(outil) || "Flèche".equals(outil) || "Rectangle".equals(outil) || "Ellipse".equals(outil) || "Sélection".equals(outil)) actualiserApercu();
            dernierX = x; dernierY = y;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            ex = x; ey = y;
            if (action == MotionEvent.ACTION_UP) {
                if ("Remplir".equals(outil)) {
                    dessinEnCours = new ArrayList<String>(baseGeste);
                    remplir(x, y, caractere);
                }
                if ("Ligne".equals(outil) || "Flèche".equals(outil) || "Rectangle".equals(outil) || "Ellipse".equals(outil)) {
                    dessinEnCours = new ArrayList<String>(baseGeste);
                    if ("Ligne".equals(outil)) ligne(sx, sy, ex, ey, caractere);
                    else if ("Flèche".equals(outil)) dessinerFleche(sx, sy, ex, ey);
                    else if ("Rectangle".equals(outil)) rectangle(sx, sy, ex, ey);
                    else if ("Ellipse".equals(outil)) ellipse(sx, sy, ex, ey);
                } else if ("Sélection".equals(outil)) { bx = ex; by = ey; selection = true; }
                else if (("Déplacer".equals(outil) || duplicationEnCours) && blocDeplacement != null) {
                    int dx = ex - sx;
                    int dy = ey - sy;
                    dessinEnCours = new ArrayList<String>(baseGeste);
                    if (duplicationEnCours) {
                        appliquerCopie(dx, dy);
                    } else {
                        appliquerDeplacement(dx, dy);
                    }
                    ax = Math.max(0, origineX + dx);
                    ay = Math.max(0, origineY + dy);
                    bx = ax + blocDeplacement[0].length - 1;
                    by = ay + blocDeplacement.length - 1;
                    blocDeplacement = null;
                    duplicationEnCours = false;
                    selection = true;
                }
            } else if (baseGeste != null) {
                dessinEnCours = new ArrayList<String>(baseGeste);
            }
            geste = false;
            if (dessinEnCours != null) {
                ArrayList<String> fini = dessinEnCours;
                dessinEnCours = null;
                baseGeste = null;
                retirerApercu();
                ecrire(fini); // une seule modification de l'Editable au relâchement
            } else {
                retirerApercu();
            }
        }
    }
    private void dessinerFleche(int x1, int y1, int x2, int y2) {
        // 1) Segment horizontal
        int midX = x2;
        int midY = y1;
        if (x1 <= midX) {
            for (int x = x1; x <= midX; x++) {
                poser(x, midY, '-');
            }
        } else {
            for (int x = x1; x >= midX; x--) {
                poser(x, midY, '-');
            }
        }
        // 2) Segment vertical
        if (y1 <= y2) {
            for (int y = y1; y <= y2; y++) {
                poser(midX, y, '|');
            }
        } else {
            for (int y = y1; y >= y2; y--) {
                poser(midX, y, '|');
            }
        }
        // 3) Pointe de la flèche
        if (Math.abs(x2 - x1) >= Math.abs(y2 - y1)) {
            if (x2 > x1) {
                poser(x2, y2, '>');
            } else {
                poser(x2, y2, '<');
            }
        } else {
            if (y2 > y1) {
                poser(x2, y2, 'v');
            } else {
                poser(x2, y2, '^');
            }
        }
    }
    private String joindreLignes(ArrayList<String> lignes) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < lignes.size(); i++) {
            if (i > 0) b.append('\n');
            b.append(lignes.get(i));
        }
        return b.toString();
    }
    /* Modifier l'Editable existant, comme les actions Dupliquer/Supprimer ligne
     * de MainActivity. Ne pas appeler setText() : setText() remplace le buffer
     * et contourne le suivi d'annulation/rétablissement du TextView.
     * Le plus petit segment différent est remplacé pour limiter les opérations. */
    private void appliquerDansEditable(String nouveauTexte) {
        android.text.Editable editable = editor.getText();
        String ancienTexte = editable.toString();
        if (ancienTexte.equals(nouveauTexte)) return;
        int debut = 0;
        int limite = Math.min(ancienTexte.length(), nouveauTexte.length());
        while (debut < limite && ancienTexte.charAt(debut) == nouveauTexte.charAt(debut)) debut++;
        int finAncien = ancienTexte.length();
        int finNouveau = nouveauTexte.length();
        while (finAncien > debut && finNouveau > debut
               && ancienTexte.charAt(finAncien - 1) == nouveauTexte.charAt(finNouveau - 1)) {
            finAncien--;
            finNouveau--;
        }
        editable.replace(debut, finAncien, nouveauTexte.substring(debut, finNouveau));
    }
    private void actualiserApercu() {
        apercu.setBounds(0, 0, editor.getWidth(), editor.getHeight());
        apercu.invalidateSelf();
        editor.invalidate();
    }
    private void retirerApercu() {
        apercu.invalidateSelf();
        editor.invalidate();
    }
    /* L'aperçu utilise le ViewOverlay : aucune modification de l'Editable
     pendant le geste, donc aucun événement d'historique à chaque mouvement. */
    private String obtenirDimensions() {
        int largeur = Math.abs(ex - sx) + 1;
        int hauteur = Math.abs(ey - sy) + 1;
        return "l : " + largeur + " x " + "h : " + hauteur;
    }
    private final class ApercuDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        @Override public void draw(Canvas canvas) {
            paint.set(editor.getPaint());
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(editor.getCurrentTextColor());
            Paint.FontMetrics fm = paint.getFontMetrics();
            float cellW = largeurCellule();
            float lineH = hauteurLigne();
            float x0 = editor.getTotalPaddingLeft() - editor.getScrollX();
            float y0 = editor.getBaseline() - editor.getScrollY();
            // Aperçu des caractères pendant le dessin ou le déplacement
            if (dessinEnCours != null && baseGeste != null) {
                int rows = Math.max(dessinEnCours.size(), baseGeste.size());
                for (int y = 0; y < rows; y++) {
                    String current = y < dessinEnCours.size() ? dessinEnCours.get(y) : "";
                    String base = y < baseGeste.size() ? baseGeste.get(y) : "";
                    int cols = Math.max(current.length(), base.length());
                    for (int x = 0; x < cols; x++) {
                        char now = x < current.length() ? current.charAt(x) : ' ';
                        char before = x < base.length() ? base.charAt(x) : ' ';
                        if (now == before) continue;
                        float left = x0 + x * cellW;
                        float baseline = y0 + y * lineH;
                        if (now != ' ') {
                            canvas.drawText(String.valueOf(now), left, baseline, paint);
                        } else if (before != ' ') {
                            android.graphics.drawable.Drawable bg = editor.getBackground();
                            int color = bg instanceof android.graphics.drawable.ColorDrawable
                                ? ((android.graphics.drawable.ColorDrawable) bg).getColor()
                                : (editor.getSolidColor() != Color.TRANSPARENT
                                ? editor.getSolidColor() : Color.WHITE);
                            paint.setColor(color);
                            canvas.drawRect(left, baseline + fm.ascent, left + cellW, baseline + fm.descent, paint);
                            paint.setColor(editor.getCurrentTextColor());
                        }
                    }
                }
                // Afficher les dimensions pendant le geste
                if (geste && (
                    "Rectangle".equals(outil)
                    || "Ellipse".equals(outil)
                    || "Ligne".equals(outil)
                    || "Flèche".equals(outil)
                    || "Sélection".equals(outil)
                    )) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(Color.parseColor("#ff4444"));
                    paint.setTextSize(dp(14));
                    paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                    String dimensions = obtenirDimensions();
                    float x = x0 + Math.min(sx, ex) * cellW;
                    float y = y0 + Math.min(sy, ey) * lineH + fm.ascent - dp(8);
                    // Éviter que le texte sorte en haut de l'éditeur
                    if (y < dp(20)) {
                        y = y0 + Math.min(sy, ey) * lineH
                            + fm.descent + dp(20);
                    }
                    canvas.drawText(dimensions, x, y, paint);
                }
            }
            // Rectangle de sélection : toujours dessiné, même après ACTION_UP
            if (selection || ("Sélection".equals(outil) && geste)) {
                paint.setColor(Color.parseColor("#33b5e5"));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1));
                int gauche = Math.min(ax, bx);
                int droite = Math.max(ax, bx);
                int haut = Math.min(ay, by);
                int bas = Math.max(ay, by);
                canvas.drawRect(
                    x0 + gauche * cellW,
                    y0 + haut * lineH + fm.ascent,
                    x0 + (droite + 1) * cellW,
                    y0 + bas * lineH + fm.descent,
                    paint
                );
                paint.setStyle(Paint.Style.FILL);
            }
        }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(android.graphics.ColorFilter filter) { paint.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    private void tracerSegment(int x1, int y1, int x2, int y2, char ch) {
        int dx = Math.abs(x2 - x1), sx = x1 < x2 ? 1 : -1;
        int dy = -Math.abs(y2 - y1), sy = y1 < y2 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            poser(x1, y1, ch);
            if (x1 == x2 && y1 == y2) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x1 += sx; }
            if (e2 <= dx) { err += dx; y1 += sy; }
        }
    }
    private ArrayList<String> lignes() {
        if (dessinEnCours != null) return new ArrayList<String>(dessinEnCours);
        String[] a=editor.getText().toString().split("\\n",-1); ArrayList<String> r=new ArrayList<String>();
        for(String s:a) r.add(s); if(r.size()==0) r.add(""); return r;
    }
    private void ecrire(ArrayList<String> a) {
        int pos = editor.getSelectionStart();
        appliquerDansEditable(joindreLignes(a));
        editor.setSelection(Math.max(0, Math.min(pos, editor.length())));
    }
    private void poser(int x, int y, char ch) {
        if (x < 0 || y < 0 || y > 500 || x > 1000) return;
        ArrayList<String> a = lignes();
        while (a.size() <= y) a.add("");
        StringBuilder ligne = new StringBuilder(a.get(y));
        while (ligne.length() <= x) ligne.append(' ');
        ligne.setCharAt(x, ch); a.set(y, ligne.toString());
        if (dessinEnCours != null) dessinEnCours = a; else ecrire(a);
    }
    private void ligne(int x1,int y1,int x2,int y2,char ch) {
        int dx=Math.abs(x2-x1), sx=x1<x2?1:-1, dy=-Math.abs(y2-y1), sy=y1<y2?1:-1, err=dx+dy;
        while(true){poser(x1,y1,ch);if(x1==x2&&y1==y2)break;int e=2*err;if(e>=dy){err+=dy;x1+=sx;}if(e<=dx){err+=dx;y1+=sy;}}
    }
    private void rectangle(int a,int b,int c,int d) {
        int x1=Math.min(a,c),x2=Math.max(a,c),y1=Math.min(b,d),y2=Math.max(b,d);
        char tl='+', tr='+', bl='+', br='+', top='-', bottom='-', left='|', right='|';
        if ("dotted".equals(styleRectangle)) { tl='.'; tr='.'; bl=':'; br=':'; top='.'; bottom='.'; left=':'; right=':'; }
        else if ("rounded".equals(styleRectangle)) { tl='.'; tr='.'; bl='\''; br='\''; top='-'; bottom='-'; left='|'; right='|'; }
        else if ("wavy".equals(styleRectangle)) { tl='¤'; tr='¤'; bl='¤'; br='¤'; top='~'; bottom='~'; left='¦'; right='¦'; }
        else if ("character".equals(styleRectangle)) { tl=caractere; tr=caractere; bl=caractere; br=caractere; top=caractere; bottom=caractere; left=caractere; right=caractere; }
        for(int x=x1+1;x<x2;x++){poser(x,y1,top);poser(x,y2,bottom);}
        for(int y=y1+1;y<y2;y++){poser(x1,y,left);poser(x2,y,right);}
        poser(x1,y1,tl); poser(x2,y1,tr); poser(x1,y2,bl); poser(x2,y2,br);
    }
    private void ellipse(int a,int b,int c,int d) {
        int x1=Math.min(a,c),x2=Math.max(a,c),y1=Math.min(b,d),y2=Math.max(b,d); double rx=Math.max(.5,(x2-x1)/2d),ry=Math.max(.5,(y2-y1)/2d),cx=(x1+x2)/2d,cy=(y1+y2)/2d;
        for(int y=y1;y<=y2;y++)for(int x=x1;x<=x2;x++){double q=Math.pow((x-cx)/rx,2)+Math.pow((y-cy)/ry,2);if(q>.75&&q<1.3)poser(x,y,caractere);}
    }
    private void remplir(int x, int y, char remplacement) {
        ArrayList<String> a = lignes();
        if (y < 0 || y >= a.size()) return;
        char cible = x < a.get(y).length() ? a.get(y).charAt(x) : ' ';
        if (cible == remplacement) return;
        ArrayDeque<int[]> file = new ArrayDeque<int[]>();
        java.util.HashSet<Long> vus = new java.util.HashSet<Long>();
        file.add(new int[]{x,y});
        while (!file.isEmpty()) {
            int[] p = file.removeFirst(); int px=p[0], py=p[1];
            if (px < 0 || py < 0 || py >= a.size() || px > 1000) continue;
            long cle = (((long)py) << 32) | (px & 0xffffffffL);
            if (vus.contains(cle)) continue; vus.add(cle);
            String ligne = a.get(py); char actuel = px < ligne.length() ? ligne.charAt(px) : ' ';
            if (actuel != cible) continue;
            while (ligne.length() <= px) ligne += " ";
            StringBuilder sb = new StringBuilder(ligne); sb.setCharAt(px, remplacement); a.set(py, sb.toString());
            file.add(new int[]{px-1,py}); file.add(new int[]{px+1,py});
            file.add(new int[]{px,py-1}); file.add(new int[]{px,py+1});
        }
        if (dessinEnCours != null) dessinEnCours = a;
        else ecrire(a);
    }
    private void saisirTexte(final int x, final int y) {
        final EditText t = new EditText(activity);
        t.setSingleLine(false);
        t.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        t.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        new AlertDialog.Builder(activity)
            .setTitle("Texte à écrire")
            .setView(t)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Insérer",
            new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface d, int w) {
                    String texte = t.getText().toString();
                    if (texte.length() == 0) return;
                    // Récupérer le document une seule fois
                    ArrayList<String> lignesDocument = lignes();
                    String[] lignesTexte = texte.split("\\n", -1);
                    // Insérer tout le texte en mémoire
                    for (int i = 0; i < lignesTexte.length; i++) {
                        String contenu = lignesTexte[i];
                        int ligneY = y + i;
                        while (lignesDocument.size() <= ligneY) {
                            lignesDocument.add("");
                        }
                        StringBuilder ligne = new StringBuilder(lignesDocument.get(ligneY));
                        while (ligne.length() < x) {
                            ligne.append(' ');
                        }
                        for (int j = 0; j < contenu.length(); j++) {
                            int position = x + j;
                            while (ligne.length() <= position) {
                                ligne.append(' ');
                            }
                            ligne.setCharAt(position, contenu.charAt(j));
                        }
                        lignesDocument.set(ligneY, ligne.toString());
                    }
                    // Une seule modification de l'Editable
                    ecrire(lignesDocument);
                }
            })
            .show();
    }
    private void appliquerDeplacement(int dx, int dy) {
        if (blocDeplacement == null) return;
        // Effacer uniquement les caractères réels à l'emplacement initial.
        for (int y = 0; y < blocDeplacement.length; y++) {
            for (int x = 0; x < blocDeplacement[y].length; x++) {
                if (blocDeplacement[y][x] != ' ') {
                    poser(origineX + x, origineY + y, ' ');
                }
            }
        }
        // Replacer uniquement les caractères non vides.
        for (int y = 0; y < blocDeplacement.length; y++) {
            for (int x = 0; x < blocDeplacement[y].length; x++) {
                char ch = blocDeplacement[y][x];
                if (ch != ' ') {
                    poser(Math.max(0, origineX + dx + x),   Math.max(0, origineY + dy + y), ch);
                }
            }
        }
    }
    public void effacerSelection() {
        selection = false;
        ax = ay = bx = by = 0;
        blocDeplacement = null;
        dessinEnCours = null;
        retirerApercu();
    }
    private int[] bornes(){return new int[]{Math.min(ax,bx),Math.min(ay,by),Math.max(ax,bx),Math.max(ay,by)};}
    private char[][] extraire(){if(!selection)return null;int[] b=bornes();ArrayList<String> l=lignes();char[][] r=new char[b[3]-b[1]+1][b[2]-b[0]+1];for(int y=0;y<r.length;y++)for(int x=0;x<r[y].length;x++){int yy=b[1]+y,xx=b[0]+x;r[y][x]=yy<l.size()&&xx<l.get(yy).length()?l.get(yy).charAt(xx):' ';}return r;}
    private void copier(){char[][] a=extraire();if(a==null){Toast.makeText(activity,"Sélectionne d'abord une zone.",0).show();return;}StringBuilder s=new StringBuilder();for(int y=0;y<a.length;y++){if(y>0)s.append('\n');for(char c:a[y])s.append(c);}ClipboardManager cm=(ClipboardManager)activity.getSystemService(Context.CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Sélection ASCII",s));Toast.makeText(activity,"Sélection copiée !",Toast.LENGTH_SHORT).show();}
    private void dupliquer() {
        if (!selection) {
            Toast.makeText(activity, "Sélectionne d'abord une zone.", Toast.LENGTH_SHORT).show();
            return;
        }
        duplicationEnCours = true;
        outil = "Déplacer";
        Toast.makeText(activity, "Fais glisser ton doigt pour placer la copie.", Toast.LENGTH_SHORT ).show();
    }
    private void appliquerCopie(int dx, int dy) {
        if (blocDeplacement == null) return;
        for (int y = 0; y < blocDeplacement.length; y++) {
            for (int x = 0; x < blocDeplacement[y].length; x++) {
                char ch = blocDeplacement[y][x];
                if (ch != ' ') {
                    poser(Math.max(0, origineX + dx + x),   Math.max(0, origineY + dy + y), ch
                          );
                }
            }
        }
    }
    private void miroir(boolean horizontal) {
        char[][] source = extraire();
        if (source == null) {
            Toast.makeText(activity,
                           "Sélectionne d'abord une zone.",
                           Toast.LENGTH_SHORT).show();
            return;
        }
        int[] b = bornes();
        int gauche = b[0];
        int haut = b[1];
        int droite = b[2];
        int bas = b[3];
        int largeur = source[0].length;
        int hauteur = source.length;
        ArrayList<String> lignes = lignes();
        int destinationX;
        int destinationY;
        if (miroirCopie) {
            // COPIE SYMÉTRIQUE À L'EXTÉRIEUR
            if (horizontal) {
                // Miroir horizontal : gauche ou droite
                destinationX = miroirGaucheHaut
                    ? gauche - largeur
                    : droite + 1;
                destinationY = haut;
            } else {
                // Miroir vertical : haut ou bas
                destinationX = gauche;
                destinationY = miroirGaucheHaut
                    ? haut - hauteur
                    : bas + 1;
            }
            // Vérifier que la copie ne sort pas de la zone autorisée
            if (destinationX < 0 || destinationY < 0) {
                Toast.makeText(activity,
                               "Impossible de placer le miroir ici.",
                               Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            // RETOURNEMENT SUR PLACE
            destinationX = gauche;
            destinationY = haut;
        }
        if (destinationX < 0 || destinationY < 0
            || destinationX + largeur - 1 > 1000
            || destinationY + hauteur - 1 > 500) {
            Toast.makeText(activity,
                           "La symétrie dépasse les limites autorisées.",
                           Toast.LENGTH_SHORT).show();
            return;
        }
        // Dessiner la symétrie
        for (int y = 0; y < hauteur; y++) {
            for (int x = 0; x < largeur; x++) {
                char ch = source[y][x];
                if (miroirCopie && ch == ' ') {continue;}
                int cibleX;
                int cibleY;
                if (horizontal) {
                    cibleX = destinationX + largeur - 1 - x;
                    cibleY = destinationY + y;
                } else {
                    cibleX = destinationX + x;
                    cibleY = destinationY + hauteur - 1 - y;
                }
                while (lignes.size() <= cibleY) {lignes.add("");}
                StringBuilder ligne = new StringBuilder(lignes.get(cibleY));
                while (ligne.length() <= cibleX) {ligne.append(' ');}
                ligne.setCharAt(cibleX, ch);
                lignes.set(cibleY, ligne.toString());
            }
        }
        // Enregistrer toutes les modifications en une seule fois
        ecrire(lignes);
        // Si on a créé une copie, sélectionner la nouvelle zone
        if (miroirCopie) {
            ax = destinationX;
            ay = destinationY;
            bx = destinationX + largeur - 1;
            by = destinationY + hauteur - 1;
            selection = true;
        }
        actualiserApercu();
    }
}

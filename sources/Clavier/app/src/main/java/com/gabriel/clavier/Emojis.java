package com.gabriel.clavier;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import org.json.JSONArray;
import org.json.JSONObject;
public class Emojis implements Outil {
    public static final String IDENTIFIANT = "EMOJIS";
    private final Context contexte;
    private final OutilHost host;
    private LinearLayout contenuOutil;
    private int categorieActuelle = 0;
    private String[] personnels = new String[0];
    private static final String[] CATEGORIES = {
        "😀 Smileys",
        "🐶 Animaux",
        "🍎 Nourriture",
        "⚽ Activités",
        "🚗 Voyages",
        "❤️ Symboles",
        "🏳 Drapeaux",
        "← Flèches",
        "◌ Diacritiques combinantes",
        "📂 Personnels"
    };
    private static final String[][] EMOJIS = {
        // SMILEYS
        {
            "😀","😃","😄","😁","😆","😅","🤣",
            "😂","🙂","🙃","😉","😊","😇","🥰",
            "😍","🤩","😘","😗","☺️","😚","😙",
            "🥲","😋","😛","😜","🤪","😝","🤑",
            "🤗","🤭","🫢","🫣","🤫","🤔","🫡",
            "🤐","🤨","😐","😑","😶","🫥","😏",
            "😒","🙄","😬","😮‍💨","🤥","😌","😔",
            "😪","🤤","😴","😷","🤒","🤕","🤢",
            "🤮","🥵","🥶","🥴","😵","🤯","🥳",
            "🥸","😎","🤓","🧐","😕","🫤","😟",
            "🙁","☹️","😮","😯","😲","😳","🥺",
            "🥹","😦","😧","😨","😰","😥","😢",
            "😭","😱","😖","😣","😞","😓","😩",
            "😫","🥱","😤","😡","😠","🤬","😈",
            "👿","💀","☠️","💩","🤡","👹","👺",
            "👻","👽","👾","🤖","🎃"
        },
        // ANIMAUX
        {
            "🐶","🐱","🐭","🐹","🐰","🦊","🐻",
            "🐼","🐻‍❄️","🐨","🐯","🦁","🐮","🐷",
            "🐸","🐵","🙈","🙉","🙊","🐔","🐧",
            "🐦","🐤","🐣","🐥","🦆","🦅","🦉",
            "🦇","🐺","🐗","🐴","🦄","🐝","🪱",
            "🐛","🦋","🐌","🐞","🐜","🪰","🪲",
            "🪳","🦟","🦗","🕷️","🦂","🐢","🐍",
            "🦎","🦖","🦕","🐙","🦑","🦐","🦞",
            "🦀","🐡","🐠","🐟","🐬","🐳","🐋",
            "🦈","🐊","🐅","🐆","🦓","🦍","🦧",
            "🦣","🐘","🦛","🦏","🐪","🐫","🦒",
            "🦘","🦬","🐃","🐂","🐄","🐎","🐖",
            "🐏","🐑","🦙","🐐","🦌","🐕","🐩",
            "🦮","🐕‍🦺","🐈","🐈‍⬛","🪽","🪶","🐓",
            "🦃","🦤","🦚","🦜","🦢","🦩","🕊️",
            "🐇","🦝","🦨","🦡","🦫","🦦","🦥",
            "🐁","🐀","🐿️","🦔"
        },
        // NOURRITURE
        {
            "🍏","🍎","🍐","🍊","🍋","🍌","🍉",
            "🍇","🍓","🫐","🍈","🍒","🍑","🥭",
            "🍍","🥥","🥝","🍅","🍆","🥑","🥦",
            "🥬","🥒","🌶️","🫑","🌽","🥕","🫒",
            "🧄","🧅","🥔","🍠","🫘","🥐","🥯",
            "🍞","🥖","🥨","🧀","🥚","🍳","🧈",
            "🥞","🧇","🥓","🥩","🍗","🍖","🌭",
            "🍔","🍟","🍕","🫓","🥪","🥙","🧆",
            "🌮","🌯","🫔","🥗","🥘","🫕","🥫",
            "🍝","🍜","🍲","🍛","🍣","🍱","🥟",
            "🦪","🍤","🍙","🍚","🍘","🍥","🥠",
            "🥮","🍢","🍡","🍧","🍨","🍦","🥧",
            "🧁","🍰","🎂","🍮","🍭","🍬","🍫",
            "🍿","🍩","🍪","🌰","🥜","🍯","🥛",
            "🍼","☕","🫖","🍵","🧃","🥤","🧋",
            "🍶","🍺","🍻","🥂","🍷","🥃","🍸",
            "🍹","🧉","🍾","🧊"
        },
        // ACTIVITES
        {
            "⚽","🏀","🏈","⚾","🥎","🎾","🏐",
            "🏉","🥏","🎱","🪀","🏓","🏸","🏒",
            "🏑","🥍","🏏","🪃","🥅","⛳","🪁",
            "🏹","🎣","🤿","🥊","🥋","🎽","🛹",
            "🛼","🛷","⛸️","🥌","🎿","⛷️","🏂",
            "🏋️","🤼","🤸","⛹️","🤺","🤾","🏌️",
            "🏇","🧘","🏄","🏊","🚣","🧗","🚴",
            "🚵","🎯","🎮","🕹️","🎲","♟️","🎭",
            "🎨","🧵","🪡","🧶","🪢","🎼","🎵",
            "🎶","🎤","🎧","🎷","🎸","🎹","🎺",
            "🎻","🪕","🥁","🪘","🎬","🏆","🥇",
            "🥈","🥉","🏅","🎖️","🎗️","🎟️","🎫",
            "🎪","🎠","🎡","🎢","🎆","🎇","🧨",
            "✨","🎉","🎊","🎈","🎁","🎀"
        },
        // VOYAGES ET LIEUX
        {
            "🚗","🚕","🚙","🚌","🚎","🏎️","🚓",
            "🚑","🚒","🚐","🛻","🚚","🚛","🚜",
            "🛵","🏍️","🛺","🚲","🛴","🛹","🚏",
            "🛣️","🛤️","⛽","🚨","🚥","🚦","🛑",
            "🚧","⚓","🛟","⛵","🛶","🚤","🛳️",
            "⛴️","🛥️","🚢","✈️","🛩️","🛫","🛬",
            "🪂","💺","🚁","🚟","🚠","🚡","🛰️",
            "🚀","🛸","🌍","🌎","🌏","🌐","🗺️",
            "🧭","🏔️","⛰️","🌋","🗻","🏕️","🏖️",
            "🏜️","🏝️","🏞️","🏟️","🏛️","🏗️","🧱",
            "🏘️","🏚️","🏠","🏡","🏢","🏣","🏤",
            "🏥","🏦","🏨","🏩","🏪","🏫","🏬",
            "🏭","🏯","🏰","💒","🗼","🗽","⛪",
            "🕌","🛕","🕍","⛩️","🕋","⛲","⛺",
            "🌅","🌄","🌠","🎇","🌃","🌆","🌇",
            "🌉","🌌","🌈","☀️","🌤️","⛅","🌧️",
            "⛈️","🌩️","🌨️","❄️","☃️","⛄","🌊"
        },
        // SYMBOLES
        {
            "❤️","🧡","💛","💚","💙","💜","🖤",
            "🤍","🤎","🩷","🩵","🩶","💔","❣️",
            "💕","💞","💓","💗","💖","💘","💝",
            "💟","♥️","💌","💋","💍","💎","💐",
            "🌹","🌷","🌸","🌼","🌻","🌺","🪷",
            "☘️","🍀","🌿","🌱","🌴","🌳","🌵",
            "🔥","💧","🌊","⭐","🌟","💫","✨",
            "⚡","☄️","💥","💢","💦","💨","🕳️",
            "💬","🗨️","🗯️","💭","💤","🔔","🔕",
            "📢","📣","📯","🔊","🔉","🔈","🔇",
            "✅","☑️","✔️","❌","❎","➕","➖",
            "➗","✖️","♾️","‼️","⁉️","❓","❔",
            "❕","❗","〰️","➰","➿","🔴","🟠",
            "🟡","🟢","🔵","🟣","⚫","⚪","🟤",
            "🟥","🟧","🟨","🟩","🟦","🟪","⬛",
            "⬜","🟫","🔶","🔷","🔸","🔹","🔺",
            "🔻","💠","🔘","🔳","🔲","🏁","🚩",
            "🎌","🏴","🏳️","🏳️‍🌈","🏳️‍⚧️"
        },
        // DRAPEAUX
        {
            "🇫🇷","🇷🇪","🇧🇪","🇨🇭","🇨🇦","🇺🇸","🇬🇧",
            "🇩🇪","🇪🇸","🇮🇹","🇵🇹","🇳🇱","🇱🇺","🇮🇪",
            "🇸🇪","🇳🇴","🇩🇰","🇫🇮","🇮🇸","🇬🇷","🇹🇷",
            "🇷🇺","🇺🇦","🇵🇱","🇨🇿","🇦🇹","🇨🇳","🇯🇵",
            "🇰🇷","🇮🇳","🇹🇭","🇻🇳","🇮🇩","🇵🇭","🇦🇺",
            "🇳🇿","🇧🇷","🇦🇷","🇲🇽","🇨🇱","🇨🇴","🇿🇦",
            "🇪🇬","🇲🇦","🇩🇿","🇹🇳","🇸🇳","🇨🇮","🇨🇲",
            "🇲🇺","🇲🇬","🇸🇨","🇰🇪","🇳🇬","🇬🇭","🇸🇦",
            "🇦🇪","🇮🇱","🇵🇸","🇶🇦","🇰🇼","🇲🇾","🇸🇬"
        },
        {
            "←","→","↑","↓","↖","↗","↘",
            "↘","↙","⇐","⇒","⇑","⇓","⇔",
            "↔","↔","↕","↩","↪","↵","↯",
            "↭","↭","➜","➤","➔","➝","➝",
            "➞","➟","➠","➡","➢","➣","⬅",
            "⬅","➡","⬆","⬇","↰","↱","↲",
            "↳","↶","↷","⇦","⇨","⇨","⇧",
            "⇩","⤴","⤵","⟵","⟶","⟷","⟺",
            "⟺"
        },
        {
            "\u0300","\u0301","\u0302","\u0303","\u0304","\u0305","\u0306","\u0307",
            "\u0308","\u0309","\u030A","\u030B","\u030C","\u030D","\u030E","\u030F",
            "\u0310","\u0311","\u0312","\u0313","\u0314","\u0315","\u0316","\u0317",
            "\u0318","\u0319","\u031A","\u031B","\u031C","\u031D","\u031E","\u031F",
            "\u0320","\u0321","\u0322","\u0323","\u0324","\u0325","\u0326","\u0327",
            "\u0328","\u0329","\u032A","\u032B","\u032C","\u032D","\u032E","\u032F",
            "\u0330","\u0331","\u0332","\u0333","\u0334","\u0335","\u0336","\u0337",
            "\u0338","\u0339","\u033A","\u033B","\u033C","\u033D","\u033E","\u033F",
            "\u0340","\u0341","\u0342","\u0343","\u0344","\u0345","\u0346","\u0347",
            "\u0348","\u0349","\u034A","\u034B","\u034C","\u034D","\u034E","\u034F",
            "\u0350","\u0351","\u0352","\u0353","\u0354","\u0355","\u0356","\u0357",
            "\u0358","\u0359","\u035A","\u035B","\u035C","\u035D","\u035E","\u035F",
            "\u0360","\u0361","\u0362","\u0363","\u0364","\u0365","\u0366","\u0367",
            "\u0368","\u0369","\u036A","\u036B","\u036C","\u036D","\u036E","\u036F",
        }
    };
    public Emojis(Context contexte, OutilHost host) {
        this.contexte = contexte;
        this.host = host;
    }
    @Override
    public String getIdentifiant() {return IDENTIFIANT;}
    @Override
    public String getTitre() {return "😊";}
    @Override
    public int getNumeroPage() {return 8;}
    @Override
    public void afficherPage(LinearLayout contenu) {
        contenuOutil = contenu;
        contenuOutil.removeAllViews();
        // BARRE DES CATEGORIES
        HorizontalScrollView defilement = new HorizontalScrollView(contexte);
        defilement.setHorizontalScrollBarEnabled(false);
        LinearLayout ligneCategories = new LinearLayout(contexte);
        ligneCategories.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < CATEGORIES.length; i++) {
            final int position = i;
            Button boutonCategorie = new Button(contexte);
            boutonCategorie.setText(CATEGORIES[i].substring(0, 2));
            boutonCategorie.setTextSize(20);
            boutonCategorie.setAllCaps(false);
            boutonCategorie.setEllipsize(null);
            if (i == categorieActuelle) {
                boutonCategorie.setBackgroundColor(Color.argb(128, 30, 120, 220));
            } else {
                boutonCategorie.setBackgroundColor(Color.argb(128, 128, 128, 128));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(52), dp(45));
            params.setMargins(dp(2), dp(2), dp(2), dp(2));
            ligneCategories.addView(boutonCategorie, params);
            boutonCategorie.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        categorieActuelle = position;
                        afficherPage(contenuOutil);
                    }
                }
            );
        }
        defilement.addView(ligneCategories);
        contenuOutil.addView(defilement, new LinearLayout.LayoutParams(-1, dp(50)));
        // NOM DE LA CATEGORIE
        TextView titreCategorie = new TextView(contexte);
        titreCategorie.setText(CATEGORIES[categorieActuelle]);
        titreCategorie.setTextColor(Color.WHITE);
        titreCategorie.setTextSize(16);
        titreCategorie.setGravity(Gravity.CENTER_VERTICAL);
        titreCategorie.setPadding(dp(5), dp(3), dp(5), dp(3));
        contenuOutil.addView(titreCategorie, new LinearLayout.LayoutParams(-1, dp(35)));
        if (categorieActuelle == 9) {
            chargerPersonnels();
            Button importer = new Button(contexte);
            importer.setText("📂 IMPORTER JSON");
            importer.setAllCaps(false);
            importer.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(contexte, ChoisirFichierActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        contexte.startActivity(intent);
                    }
                });
            contenuOutil.addView(importer);
        }
        // GRILLE DES EMOJIS
        ajouterGrilleEmojis();
    }
    private void chargerPersonnels() {
        try {
            File fichier = new File(contexte.getFilesDir(), "emojis.json");
            FileInputStream flux = new FileInputStream(fichier);
            byte[] donnees = new byte[(int) fichier.length()];
            flux.read(donnees);
            flux.close();
            JSONObject json = new JSONObject(new String(donnees, "UTF-8"));
            JSONArray tableau = json.getJSONArray("emojis");
            personnels = new String[tableau.length()];
            for (int i = 0; i < tableau.length(); i++) {personnels[i] = tableau.getString(i);}
        } catch (Exception e) {personnels = new String[0];}
    }
    private void ajouterGrilleEmojis() {
        int colonnes = 7;
        LinearLayout ligne = null;
        String[] liste = categorieActuelle == 9 ? personnels : EMOJIS[categorieActuelle];
        for (int i = 0; i < liste.length; i++) {
            if (i % colonnes == 0) {
                ligne = new LinearLayout(contexte);
                ligne.setOrientation(LinearLayout.HORIZONTAL);
                ligne.setGravity(Gravity.CENTER);
                contenuOutil.addView(ligne, new LinearLayout.LayoutParams(-1, dp(52)));
            }
            final String emoji = liste[i];
            Button boutonEmoji = new Button(contexte);
            if (categorieActuelle == 9) {
                // Aperçu court pour les textes personnels
                String apercu = emoji.replace("\n", " ");
                if (apercu.length() > 5) {apercu = apercu.substring(0, 5) + "…";}
                boutonEmoji.setText(apercu);
                boutonEmoji.setTextSize(13);
            } else {
                boutonEmoji.setText(emoji);
                boutonEmoji.setTextSize(25);
            }
            boutonEmoji.setAllCaps(false);
            boutonEmoji.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(48), 1);
            params.setMargins(dp(1), dp(1), dp(1), dp(1));
            ligne.addView(boutonEmoji, params);
            boutonEmoji.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (host != null) {host.remplacerSelection(emoji);}
                    }
                }
            );
        }
    }
    private int dp(int valeur) {return (int) (valeur * contexte.getResources().getDisplayMetrics().density);}
    @Override
    public boolean gererAction(String action) {return IDENTIFIANT.equals(action);}
    @Override
    public void nettoyer() {contenuOutil = null;}
}

package com.gabriel.clavier;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
public class Emojis implements Outil {
    public static final String IDENTIFIANT = "EMOJIS";
    private final Context contexte;
    private final OutilHost host;
    private LinearLayout contenuOutil;
    private int categorieActuelle = 0;
    private static final String[] CATEGORIES = {
        "😀 Smileys",
        "🐶 Animaux",
        "🍎 Nourriture",
        "⚽ Activités",
        "🚗 Voyages",
        "❤️ Symboles",
        "🏳 Drapeaux",
        "← Flèches"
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
                boutonCategorie.setBackgroundColor(Color.rgb(30, 120, 220));
            } else {
                boutonCategorie.setBackgroundColor(Color.rgb(65, 65, 65));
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
        // GRILLE DES EMOJIS
        ajouterGrilleEmojis();
    }
    private void ajouterGrilleEmojis() {
        int colonnes = 7;
        LinearLayout ligne = null;
        for (int i = 0; i < EMOJIS[categorieActuelle].length; i++) {
            if (i % colonnes == 0) {
                ligne = new LinearLayout(contexte);
                ligne.setOrientation(LinearLayout.HORIZONTAL);
                ligne.setGravity(Gravity.CENTER);
                contenuOutil.addView(ligne, new LinearLayout.LayoutParams(-1, dp(52)));
            }
            final String emoji = EMOJIS[categorieActuelle][i];
            Button boutonEmoji = new Button(contexte);
            boutonEmoji.setText(emoji);
            boutonEmoji.setTextSize(25);
            boutonEmoji.setAllCaps(false);
            boutonEmoji.setPadding(0, 0, 0, 0);
            // boutonEmoji.setBackgroundColor(Color.rgb(55, 55, 55));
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

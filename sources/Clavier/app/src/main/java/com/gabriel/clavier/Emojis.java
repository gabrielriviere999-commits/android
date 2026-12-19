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
        "📂 Personnels",
        "😀 Smileys",
        "👋 Personnes",
        "🐶 Animaux & Nature",
        "🍎 Nourriture",
        "⚽ Activités",
        "🚗 Voyages",
        "💡 Objets",
        "❤️ Symboles",
        "♈ Zodiaque",
        "🏳️ Drapeaux",
        "← Flèches",
        "² Exposants et indices",
        "◌ Diacritiques"
    };
    private static final String[][] EMOJIS = {
        // SMILEYS
        {
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "🙃",
            "😉", "😊", "😇", "🥰", "😍", "🤩", "😘", "😗", "☺️", "😚",
            "😙", "🥲", "😋", "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭",
            "🫢", "🫣", "🤫", "🤔", "🫡", "🤐", "🤨", "😐", "😑", "😶",
            "🫥", "😏", "😒", "🙄", "😬", "😮‍💨", "🤥", "😌", "😔", "😪",
            "🤤", "😴", "😷", "🤒", "🤕", "🤢", "🤮", "🥵", "🥶", "🥴",
            "😵", "🤯", "🥳", "🥸", "😎", "🤓", "🧐", "😕", "🫤", "😟",
            "🙁", "☹️", "😮", "😯", "😲", "😳", "🥺", "🥹", "😦", "😧",
            "😨", "😰", "😥", "😢", "😭", "😱", "😖", "😣", "😞", "😓",
            "😩", "😫", "🥱", "😤", "😡", "😠", "🤬", "😈", "👿", "💀",
            "☠️", "💩", "🤡", "👹", "👺", "👻", "👽", "👾", "🤖", "🎃"
        },
        // PERSONNES & GESTES
        {
            "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴", "👌",
            "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙", "👈", "👉",
            "👆", "🖕", "👇", "☝️", "🫵", "👍", "👎", "✊", "👊", "🤛",
            "🤜", "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💅",
            "🤳", "💪", "🦾", "🦿", "🦵", "🦶", "👂", "🦻", "👃", "🧠",
            "🫀", "🫁", "🦷", "🦴", "👀", "👁️", "👅", "👄", "🫦", "👶",
            "🧒", "👦", "👧", "🧑", "👱", "👨", "🧔", "👩", "🧓", "👴",
            "👵", "🙍", "🙎", "🙅", "🙆", "💁", "🙋", "🧏", "🙇", "🤦",
            "🤷", "👮", "🕵️", "💂", "🥷", "👷", "🫅", "🤴", "👸", "👳",
            "👲", "🧕", "🤵", "👰", "🤰", "🤱", "👼", "🎅", "🤶", "🦸",
            "🦹", "🧙", "🧚", "🧛", "🧜", "🧝", "🧞", "🧟", "🧌", "💆",
            "💇", "🚶", "🧍", "🧎", "🏃", "💃", "🕺", "👯", "🧖", "🗣️",
            "👤", "👥", "🫂", "👣"
        },
        // ANIMAUX & NATURE
        {
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐻‍❄️", "🐨",
            "🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🙈", "🙉", "🙊", "🐔",
            "🐧", "🐦", "🐤", "🐣", "🐥", "🦆", "🦅", "🦉", "🦇", "🐺",
            "🐗", "🐴", "🦄", "🐝", "🪱", "🐛", "🦋", "🐌", "🐞", "🐜",
            "🪰", "🪲", "🪳", "🦟", "🦗", "🕷️", "🦂", "🐢", "🐍", "🦎",
            "🦖", "🦕", "🐙", "🦑", "🦐", "🦞", "🦀", "🐡", "🐠", "🐟",
            "🐬", "🐳", "🐋", "🦈", "🐊", "🐅", "🐆", "🦓", "🦍", "🦧",
            "🦣", "🐘", "🦛", "🦏", "🐪", "🐫", "🦒", "🦘", "🦬", "🐃",
            "🐂", "🐄", "🐎", "🐖", "🐏", "🐑", "🦙", "🐐", "🦌", "🐕",
            "🐩", "🦮", "🐕‍🦺", "🐈", "🐈‍⬛", "🪽", "🪶", "🐓", "🦃", "🦤",
            "🦚", "🦜", "🦢", "🦩", "🕊️", "🐇", "🦝", "🦨", "🦡", "🦫",
            "🦦", "🦥", "🐁", "🐀", "🐿️", "🦔", "🌵", "🎄", "🌲", "🌳",
            "🌴", "🪵", "🌱", "🌿", "☘️", "🍀", "🎍", "🪴", "🎋", "🍃",
            "🍂", "🍁", "🍄", "🐚", "🪨", "🌾", "💐", "🌷", "🌹", "🥀",
            "🪷", "🌺", "🌸", "🌼", "🌻"
        },
        // NOURRITURE
        {
            "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐",
            "🍈", "🍒", "🍑", "🥭", "🍍", "🥥", "🥝", "🍅", "🍆", "🥑",
            "🥦", "🥬", "🥒", "🌶️", "🫑", "🌽", "🥕", "🫒", "🧄", "🧅",
            "🥔", "🍠", "🫘", "🥐", "🥯", "🍞", "🥖", "🥨", "🧀", "🥚",
            "🍳", "🧈", "🥞", "🧇", "🥓", "🥩", "🍗", "🍖", "🌭", "🍔",
            "🍟", "🍕", "🫓", "🥪", "🥙", "🧆", "🌮", "🌯", "🫔", "🥗",
            "🥘", "🫕", "🥫", "🍝", "🍜", "🍲", "🍛", "🍣", "🍱", "🥟",
            "🦪", "🍤", "🍙", "🍚", "🍘", "🍥", "🥠", "🥮", "🍢", "🍡",
            "🍧", "🍨", "🍦", "🥧", "🧁", "🍰", "🎂", "🍮", "🍭", "🍬",
            "🍫", "🍿", "🍩", "🍪", "🌰", "🥜", "🍯", "🥛", "🍼", "☕",
            "🫖", "🍵", "🧃", "🥤", "🧋", "🍶", "🍺", "🍻", "🥂", "🍷",
            "🥃", "🍸", "🍹", "🧉", "🍾", "🧊", "🥄", "🍴", "🍽️", "🥣",
            "🥡", "🥢", "🧂"
        },
        // ACTIVITES
        {
            "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉", "🥏", "🎱",
            "🪀", "🏓", "🏸", "🏒", "🏑", "🥍", "🏏", "🪃", "🥅", "⛳",
            "🪁", "🏹", "🎣", "🤿", "🥊", "🥋", "🎽", "🛹", "🛼", "🛷",
            "⛸️", "🥌", "🎿", "⛷️", "🏂", "🏋️", "🤼", "🤸", "⛹️", "🤺",
            "🤾", "🏌️", "🏇", "🧘", "🏄", "🏊", "🚣", "🧗", "🚴", "🚵",
            "🎯", "🎮", "🕹️", "🎲", "♟️", "🎭", "🎨", "🧵", "🪡", "🧶",
            "🪢", "🎼", "🎵", "🎶", "🎤", "🎧", "🎷", "🎸", "🎹", "🎺",
            "🎻", "🪕", "🥁", "🪘", "🎬", "🏆", "🥇", "🥈", "🥉", "🏅",
            "🎖️", "🎗️", "🎟️", "🎫", "🎪", "🎠", "🎡", "🎢", "🎆", "🎇",
            "🧨", "✨", "🎉", "🎊", "🎈", "🎁", "🎀"
        },
        // VOYAGES ET LIEUX
        {
            "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑", "🚒", "🚐",
            "🛻", "🚚", "🚛", "🚜", "🛵", "🏍️", "🛺", "🚲", "🛴", "🚏",
            "🛣️", "🛤️", "⛽", "🚨", "🚥", "🚦", "🛑", "🚧", "⚓", "🛟",
            "⛵", "🛶", "🚤", "🛳️", "⛴️", "🛥️", "🚢", "✈️", "🛩️", "🛫",
            "🛬", "🪂", "💺", "🚁", "🚟", "🚠", "🚡", "🛰️", "🚀", "🛸",
            "🌍", "🌎", "🌏", "🌐", "🗺️", "🧭", "🏔️", "⛰️", "🌋", "🗻",
            "🏕️", "🏖️", "🏜️", "🏝️", "🏞️", "🏟️", "🏛️", "🏗️", "🧱", "🏘️",
            "🏚️", "🏠", "🏡", "🏢", "🏣", "🏤", "🏥", "🏦", "🏨", "🏩",
            "🏪", "🏫", "🏬", "🏭", "🏯", "🏰", "💒", "🗼", "🗽", "⛪",
            "🕌", "🛕", "🕍", "⛩️", "🕋", "⛲", "⛺", "🌅", "🌄", "🌠",
            "🌃", "🌆", "🌇", "🌉", "🌌", "🌈", "☀️", "🌤️", "⛅", "🌧️",
            "⛈️", "🌩️", "🌨️", "❄️", "☃️", "⛄", "🌊", "🌪️", "🌫️", "🌬️"
        },
        // OBJETS & TECHNOLOGIE (Nouvelle catégorie)
        {
            "⌚", "📱", "📲", "💻", "⌨️", "🖥️", "🖨️", "🖱️", "🖲️", "🕹️",
            "🗜️", "💽", "💾", "💿", "📀", "📼", "📷", "📸", "📹", "🎥",
            "📽️", "🎞️", "📞", "☎️", "📟", "📠", "📺", "📻", "🎙️", "🎚️",
            "🎛️", "🧭", "⏱️", "⏲️", "⏰", "🕰️", "⌛", "⏳", "📡", "🔋",
            "🪫", "🔌", "💡", "🔦", "🕯️", "🪔", "🧯", "🛢️", "💸", "💵",
            "💴", "💶", "💷", "🪙", "💰", "💳", "💎", "⚖️", "🪜", "🧰",
            "🪛", "🔧", "🔨", "⚒️", "🛠️", "⛏️", "🪚", "🔩", "⚙️", "🪤",
            "🧱", "⛓️", "🧲", "🔫", "💣", "🧨", "🪓", "🔪", "🗡️", "⚔️",
            "🛡️", "🚬", "⚰️", "🪦", "⚱️", "🏺", "🔮", "📿", "🧿", "💈",
            "⚗️", "🔭", "🔬", "🕳️", "🩹", "🩺", "🩻", "🩼", "💊", "💉",
            "🩸", "🧬", "🦠", "🧫", "🧪", "🌡️", "🧹", "🪠", "🧺", "🧻",
            "🚽", "🚰", "🚿", "🛁", "🛀", "🧼", "🪥", "🪒", "🧽", "🪣",
            "🧴", "🛎️", "🔑", "🗝️", "🚪", "🪑", "🛋️", "🛏️", "🛌", "🧸",
            "🪆", "🖼️", "🪞", "🪟", "🛍️", "🛒", "🎁", "🎈", "🎏", "🎀",
            "🪄", "🪅", "🎊", "🎉", "🎎", "🏮", "🎐", "🧧", "✉️", "📩",
            "📨", "📧", "💌", "📥", "📤", "📦", "🏷️", "🪧", "📪", "📫",
            "📬", "📭", "📮", "📯", "📜", "📃", "📄", "📑", "🧾", "📊",
            "📈", "📉", "🗒️", "🗓️", "📆", "📅", "🗑️", "📇", "🗃️", "🗳️",
            "🗄️", "📋", "📁", "📂", "🗂️", "🗞️", "📰", "📓", "📔", "📒",
            "📕", "📗", "📘", "📙", "📚", "📖", "🔖", "🧷", "🔗", "📎",
            "🖇️", "📐", "📏", "🧮", "📌", "📍", "✂️", "🖊️", "🖋️", "✒️",
            "🖌️", "🖍️", "📝", "✏️", "🔍", "🔎", "🔏", "🔐", "🔒", "🔓",
            "👓", "🕶️", "🥽", "🥼", "🦺", "👔", "👕", "👖", "🧣", "🧤",
            "🧥", "🧦", "👗", "👘", "🥻", "🩱", "🩲", "🩳", "👙", "👚",
            "👛", "👜", "👝", "🎒", "🩴", "👞", "👟", "🥾", "🥿", "👠",
            "👡", "🩰", "👢", "👑", "👒", "🎩", "🎓", "🧢", "🪖", "⛑️"
        },
        // SYMBOLES
        {
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "🩷",
            "🩵", "🩶", "💔", "❣️", "💕", "💞", "💓", "💗", "💖", "💘",
            "💝", "💟", "♥️", "💋", "💍", "🔥", "💧", "⭐", "🌟", "💫",
            "⚡", "☄️", "💥", "💢", "💦", "💨", "💬", "🗨️", "🗯️", "💭",
            "💤", "🔔", "🔕", "📢", "📣", "🔊", "🔉", "🔈", "🔇", "✅",
            "☑️", "✔️", "❌", "❎", "➕", "➖", "➗", "✖️", "♾️", "‼️",
            "⁉️", "❓", "❔", "❕", "❗", "〰️", "➰", "➿", "🔴", "🟠",
            "🟡", "🟢", "🔵", "🟣", "⚫", "⚪", "🟤", "🟥", "🟧", "🟨",
            "🟩", "🟦", "🟪", "⬛", "⬜", "🟫", "🔶", "🔷", "🔸", "🔹",
            "🔺", "🔻", "💠", "🔘", "🔳", "🔲", "🏁", "🚩", "🎌", "🏴",
            "🏳️", "🏳️‍🌈", "🏳️‍⚧️", "♻️", "⚜️", "🔱", "📛", "🔰", "⭕", "Ⓜ️",
            "🅿️", "ℹ️", "🆔", "🆗", "🆙", "🆒", "🆕", "🆓", "🆖", "🆘",
            "🆚", "🈁", "🈂️", "🈷️", "🈶", "🈯", "🉐", "🈹", "🈚", "🈲",
            "🉑", "🈸", "🈴", "🈳", "㊗️", "㊙️", "🈺", "🈵", "©️", "®️", "™️"
        },
        // ZODIAQUE & RELIGION
        {
            "♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑",
            "♒", "♓", "⛎", "🔯", "🕎", "☯️", "☦️", "🛐", "⛎", "✝️",
            "☪️", "🕉️", "☸️", "✡️", "☮️", "⚛️", "🆔"
        },
        // DRAPEAUX
        {
            "🇫🇷", "🇷🇪", "🇧🇪", "🇨🇭", "🇨🇦", "🇺🇸", "🇬🇧", "🇩🇪", "🇪🇸", "🇮🇹",
            "🇵🇹", "🇳🇱", "🇱🇺", "🇮🇪", "🇸🇪", "🇳🇴", "🇩🇰", "🇫🇮", "🇮🇸", "🇬🇷",
            "🇹🇷", "🇷🇺", "🇺🇦", "🇵🇱", "🇨🇿", "🇦🇹", "🇨🇳", "🇯🇵", "🇰🇷", "🇮🇳",
            "🇹🇭", "🇻🇳", "🇮🇩", "🇵🇭", "🇦🇺", "🇳🇿", "🇧🇷", "🇦🇷", "🇲🇽", "🇨🇱",
            "🇨🇴", "🇿🇦", "🇪🇬", "🇲🇦", "🇩🇿", "🇹🇳", "🇸🇳", "🇨🇮", "🇨🇲", "🇲🇺",
            "🇲🇬", "🇸🇨", "🇰🇪", "🇳🇬", "🇬🇭", "🇸🇦", "🇦🇪", "🇮🇱", "🇵🇸", "🇶🇦",
            "🇰🇼", "🇲🇾", "🇸🇬", "🇬🇵", "🇲🇶", "🇬🇫", "🇾🇹", "🇳🇨", "🇵🇫"
        },
        // FLÈCHES
        {
            "←", "→", "↑", "↓", "↖", "↗", "↘", "↙", "⇐", "⇒",
            "⇑", "⇓", "⇔", "↔", "↕", "↩", "↪", "↵", "↯", "↭",
            "➜", "➤", "➔", "➝", "➞", "➟", "➠", "➡", "➢", "➣",
            "◀", "▶", "▲", "▼", "⬅", "⬆", "⬇", "↰", "↱", "↲",
            "↳", "↶", "↷", "⇦", "⇨", "⇧", "⇩", "⤴", "⤵", "⟵",
            "⟶", "⟷", "⟺", "⇄", "⇅", "⇆", "⇇", "⇈", "⇉", "⇊",
            "↺", "↻"
        },
        // EXPOSANTS ET INDICES
        {
            "⁰","¹","²","³","⁴","⁵","⁶","⁷","⁸","⁹","⁺","⁻","⁼","⁽","⁾",
            "₀","₁","₂","₃","₄","₅","₆","₇","₈","₉","₊","₋","₌","₍","₎",
            "ᵃ","ᵇ","ᶜ","ᵈ","ᵉ","ᶠ","ᵍ","ʰ","ⁱ","ʲ","ᵏ","ˡ","ᵐ","ⁿ","ᵒ","ᵖ","ʳ","ˢ","ᵗ","ᵘ","ᵛ","ʷ","ˣ","ʸ","ᶻ",
            "ᴬ","ᴮ","ᴰ","ᴱ","ᴳ","ᴴ","ᴵ","ᴶ","ᴷ","ᴸ","ᴹ","ᴺ","ᴼ","ᴾ","ᴿ","ᵀ","ᵁ","ᵂ",
            "ₐ","ₑ","ₕ","ᵢ","ⱼ","ₖ","ₗ","ₘ","ₙ","ₒ","ₚ","ᵣ","ₛ","ₜ","ᵤ","ᵥ","ₓ"
        },
        // DIACRITIQUES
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
            "\u1AB0","\u1AB1","\u1AB2","\u1AB3","\u1AB4","\u1AB5","\u1AB6","\u1AB7",
            "\u1AB8","\u1AB9","\u1ABA","\u1ABB","\u1ABC","\u1ABD","\u1ABE","\u1ABF",
            "\u1AC0","\u1AC1","\u1AC2","\u1AC3","\u1AC4","\u1AC5","\u1AC6","\u1AC7",
            "\u1AC8","\u1AC9","\u1ACA","\u1ACB","\u1ACC","\u1ACD","\u1ACE","\u1ACF",
            "\u1AD0","\u1AD1","\u1AD2","\u1AD3","\u1AD4","\u1AD5","\u1AD6","\u1AD7",
            "\u1AD8","\u1AD9","\u1ADA","\u1ADB","\u1ADC","\u1ADD","\u1ADE","\u1ADF",
            "\u1AE0","\u1AE1","\u1AE2","\u1AE3","\u1AE4","\u1AE5","\u1AE6","\u1AE7",
            "\u1AE8","\u1AE9","\u1AEA","\u1AEB","\u1AEC","\u1AED","\u1AEE","\u1AEF",
            "\u1AF0",
            "\u1DC0","\u1DC1","\u1DC2","\u1DC3","\u1DC4","\u1DC5","\u1DC6","\u1DC7",
            "\u1DC8","\u1DC9","\u1DCA","\u1DCB","\u1DCC","\u1DCD","\u1DCE","\u1DCF",
            "\u1DD0","\u1DD1","\u1DD2","\u1DD3","\u1DD4","\u1DD5","\u1DD6","\u1DD7",
            "\u1DD8","\u1DD9","\u1DDA","\u1DDB","\u1DDC","\u1DDD","\u1DDE","\u1DDF",
            "\u1DE0","\u1DE1","\u1DE2","\u1DE3","\u1DE4","\u1DE5","\u1DE6","\u1DE7",
            "\u1DE8","\u1DE9","\u1DEA","\u1DEB","\u1DEC","\u1DED","\u1DEE","\u1DEF",
            "\u1DF0","\u1DF1","\u1DF2","\u1DF3","\u1DF4","\u1DF5","\u1DF6","\u1DF7",
            "\u1DF8","\u1DF9","\u1DFA","\u1DFB","\u1DFC","\u1DFD","\u1DFE","\u1DFF",
            "\u20D0","\u20D1","\u20D2","\u20D3","\u20D4","\u20D5","\u20D6","\u20D7",
            "\u20D8","\u20D9","\u20DA","\u20DB","\u20DC","\u20DD","\u20DE","\u20DF",
            "\u20E0","\u20E1","\u20E2","\u20E3","\u20E4","\u20E5","\u20E6","\u20E7",
            "\u20E8","\u20E9","\u20EA","\u20EB","\u20EC","\u20ED","\u20EE","\u20EF",
            "\u20F0",
            "\uFE20","\uFE21","\uFE22","\uFE23","\uFE24","\uFE25","\uFE26","\uFE27",
            "\uFE28","\uFE29","\uFE2A","\uFE2B","\uFE2C","\uFE2D","\uFE2E","\uFE2F"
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
    public int getNumeroPage() {return 7;}
    @Override
    public void afficherPage(LinearLayout contenu) {
        contenuOutil = contenu;
        contenuOutil.removeAllViews();
        // BARRE DES CATEGORIES
        final HorizontalScrollView defilement = new HorizontalScrollView(contexte);
        defilement.setHorizontalScrollBarEnabled(false);
        final LinearLayout ligneCategories = new LinearLayout(contexte);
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
        defilement.post(new Runnable() {
                @Override
                public void run() {
                    View boutonActif = ligneCategories.getChildAt(categorieActuelle);
                    if (boutonActif != null) {
                        int position = boutonActif.getLeft() - (defilement.getWidth() - boutonActif.getWidth()) / 2;
                        defilement.scrollTo(position, 0);
                    }
                }
            });
        contenuOutil.addView(defilement, new LinearLayout.LayoutParams(-1, dp(50)));
        // NOM DE LA CATEGORIE
        TextView titreCategorie = new TextView(contexte);
        titreCategorie.setText(CATEGORIES[categorieActuelle]);
        titreCategorie.setTextColor(Color.WHITE);
        titreCategorie.setTextSize(16);
        titreCategorie.setGravity(Gravity.CENTER_VERTICAL);
        titreCategorie.setPadding(dp(5), dp(3), dp(5), dp(3));
        contenuOutil.addView(titreCategorie, new LinearLayout.LayoutParams(-1, dp(35)));
        if (categorieActuelle == 0) {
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
        String[] liste;
            if (categorieActuelle == 0) {liste = personnels;} else {liste = EMOJIS[categorieActuelle - 1];}
        for (int i = 0; i < liste.length; i++) {
            if (i % colonnes == 0) {
                ligne = new LinearLayout(contexte);
                ligne.setOrientation(LinearLayout.HORIZONTAL);
                ligne.setGravity(Gravity.CENTER);
                contenuOutil.addView(ligne, new LinearLayout.LayoutParams(-1, dp(52)));
            }
            final String emoji = liste[i];
            Button boutonEmoji = new Button(contexte);
            if (categorieActuelle == 0) {
                // Aperçu court pour les textes personnels
                String apercu = emoji;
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

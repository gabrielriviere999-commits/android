package com.gabriel.clavier;
public class ClavierConfig {
    // --- TYPE DE TOUCHE --- //
    public static final String TYPE_TEXTE = "TEXTE";
    public static final String TYPE_ACTION = "ACTION";
    public static final String TYPE_PAGE = "PAGE";
    public static final String TYPE_PRESSE_PAPIERS = "PRESSE_PAPIERS";
    public static final String TYPE_PARAMETRES = "PARAMETRES";
    // --- CLASSE TOUCHE --- //
    public static class Touche {
        public String label;
        public String action;
        public String type;
        public Touche(String label, String action, String type) {
            this.label = label;
            this.action = action;
            this.type = type;
        }
    }
    // --- RACCOURCIS POUR CRÉER LES TOUCHES
    // --- Touche qui écrit un caractère
    public static Touche t(String label, String caractere) {return new Touche(label, caractere, TYPE_TEXTE);}
    // Touche qui exécute une commande
    public static Touche a(String label, String action) {
        return new Touche(label, action, TYPE_ACTION);
    }
    // Touche qui change de page Le numéro commence à 0
    public static Touche p(String label, int destination) {return new Touche(label, String.valueOf(destination), TYPE_PAGE);}
    // --- PAGE 1 : AZERTY --- //
    public static final Touche[][] PAGE_1 = {
        {
            t("1\n!","1"), t("2\n@","2"), t("3\n#","3"),
            t("4\n$","4"), t("5\n%","5"), t("6\n^","6"),
            t("7\n&","7"), t("8\n*","8"), t("9\n(","9"),
            t("0\n)","0")
        },
        {
            t("a","a"), t("z","z"), t("e","e"),
            t("r","r"), t("t","t"), t("y","y"),
            t("u","u"), t("i","i"), t("o","o"),
            t("p","p")
        },
        {
            t("q","q"), t("s","s"), t("d","d"),
            t("f","f"), t("g","g"), t("h","h"),
            t("j","j"), t("k","k"), t("l","l"),
            t("m","m")
        },
        {
            a("⇧","SHIFT"), a("↹","TAB"),
            t("w","w"), t("x","x"), t("c","c"),
            t("v","v"), t("b","b"), t("n","n"),
            a("⌫","EFFACER"),
            a("⌦","SUPPR")
        },
        {
            a("CTRL","CTRL"),
            a("FN","FN"),
            a("␣","ESPACE"),
            a("␣","ESPACE"),
            a("⏎","ENTRÉE")
        },
        {
            a("←","CURSEUR_GAUCHE"),
            a("→","CURSEUR_DROITE"),
            a("↑","CURSEUR_HAUT"),
            a("↓","CURSEUR_BAS"),
            t(",.'",","),
            p("?123",1)
        }
    };
    // --- PAGE QWERTY --- //
    public static final Touche[][] PAGE_QWERTY = {
        {
            t("1\n!","1"), t("2\n@","2"), t("3\n#","3"),
            t("4\n$","4"), t("5\n%","5"), t("6\n^","6"),
            t("7\n&","7"), t("8\n*","8"), t("9\n(","9"),
            t("0\n)","0")
        },
        {
            t("q","q"), t("w","w"), t("e","e"),
            t("r","r"), t("t","t"), t("y","y"),
            t("u","u"), t("i","i"), t("o","o"),
            t("p","p")
        },
        {
            t("a","a"), t("s","s"), t("d","d"),
            t("f","f"), t("g","g"), t("h","h"),
            t("j","j"), t("k","k"), t("l","l"),
            t(";",";")
        },
        {
            a("⇧","SHIFT"), a("↹","TAB"),
            t("z","z"), t("x","x"), t("c","c"),
            t("v","v"), t("b","b"), t("n","n"),
            t("m","m"),
            a("⌫","EFFACER"),
            a("⌦","SUPPR")
        },
        {
            a("CTRL","CTRL"), a("FN","FN"),
            a("␣","ESPACE"), a("␣","ESPACE"),
            a("⏎","ENTRÉE")
        },
        {
            a("←","CURSEUR_GAUCHE"), a("→","CURSEUR_DROITE"),
            a("↑","CURSEUR_HAUT"), a("↓","CURSEUR_BAS"),
            t(",.'",","),
            p("?123",1)
        }
    };
    // --- SYSTEME DE DISPOSITIONS --- //
    // Une disposition = un nom + la page des lettres (page 0). Pour en ajouter une : créer la page, puis l'ajouter dans DISPOSITIONS.
    public static class Disposition {
        public final String nom;
        public final Touche[][] page;
        public Disposition(String nom, Touche[][] page) {
            this.nom = nom;
            this.page = page;
        }
    }
    public static final Disposition[] DISPOSITIONS = {
        new Disposition("AZERTY", PAGE_1),
        new Disposition("QWERTY", PAGE_QWERTY)
        // new Disposition("DVORAK", PAGE_DVORAK)   ← future extension : une seule ligne
    };
    private static int dispositionActuelle = 0;
    public static int getDisposition() {return dispositionActuelle;}
    public static void setDisposition(int index) {
        if (index < 0 || index >= DISPOSITIONS.length) {index = 0;}
        dispositionActuelle = index;
    }
    public static String[] getNomsDispositions() {
        String[] noms = new String[DISPOSITIONS.length];
        for (int i = 0; i < DISPOSITIONS.length; i++) {noms[i] = DISPOSITIONS[i].nom;}
        return noms;
    }
    // --- PAGE 2 : CHIFFRES ET SYMBOLES --- //
    public static final Touche[][] PAGE_2 = {
        {
            t("1\n!","1"), t("2\n@","2"), t("3\n#","3"),
            t("4\n$","4"), t("5\n%","5"), t("6\n^","6"),
            t("7\n&","7"), t("8\n*","8"), t("9\n(","9"),
            t("0\n)","0")
        },
        {
            t("@","@"), t("#","#"), t("€","€"),
            t("&","&"), t("*","*"), t("-","-"),
            t("+","+"), t("(","("), t(")",")"),
            t("/","/")
        },
        {
            t("!","!"), t("\"","\""), t("'","'"),
            t(";",";"), t(":",":"), t(",",","),
            t(".","."), t("?","?"), t("%","%"),
            t("_","_")
        },
        {
            t("<","<"), t(">",">"), t("=","="),
            t("[","["), t("]","]"), t("{","{"),
            t("}","}"), t("\\","\\"), t("|","|"),
            t("~","~")
        },
        {
            a("⇧","SHIFT"),
            a("CTRL","CTRL"),
            a("FN","FN"),
            a("␣","ESPACE"),
            a("␣","ESPACE"),
            a("⏎","ENTRÉE")
        },
        {
            p("ABC",0),
            a("←","CURSEUR_GAUCHE"),
            a("→","CURSEUR_DROITE"),
            a("↑","CURSEUR_HAUT"),
            a("↓","CURSEUR_BAS"),
            a("⌫","EFFACER"),
            a("⌦","SUPPR"),
            p("=<>",3)
        }
    };
    // --- PAGE 3 : AUTRES SYMBOLES --- //
    public static final Touche[][] PAGE_3 = {
        {
            t("€","€"), t("£","£"), t("$","$"),
            t("¥","¥"), t("¢","¢"), t("₹","₹"),
            t("₽","₽"), t("₩","₩"), t("₿","₿"),
            t("¤","¤")
        },
        {
            t("á","á"), t("à","à"), t("â","â"),
            t("ä","ä"), t("ã","ã"), t("å","å"),
            t("æ","æ"), t("ç","ç"), t("œ","œ"),
            t("ß","ß")
        },
        {
            t("é","é"), t("è","è"), t("ê","ê"),
            t("ë","ë"), t("í","í"), t("ì","ì"),
            t("î","î"), t("ï","ï"), t("ó","ó"),
            t("ò","ò")
        },
        {
            t("ô","ô"), t("ö","ö"), t("õ","õ"),
            t("ú","ú"), t("ù","ù"), t("û","û"),
            t("ü","ü"), t("ý","ý"), t("ÿ","ÿ"),
            t("ñ","ñ")
        },
        {
            a("⇧","SHIFT"),
            a("CTRL","CTRL"),
            a("FN","FN"),
            a("␣","ESPACE"),
            a("↑","CURSEUR_HAUT"),
            a("⏎","ENTRÉE")
        },
        {
            p("ABC",0),
            a("↓","CURSEUR_BAS"),
            a("→","CURSEUR_DROITE"),
            a("⌫","EFFACER"),
            a("⌦","SUPPR"),
            p("?123",1)
        }
    };
    // --- PAGE 4 : SYMBOLES MATHEMATIQUES --- //
    public static final Touche[][] PAGE_4 = {
        { t("←","←"), t("→","→"), t("↑","↑"), t("↓","↓"), t("±","±"), t("≠","≠"), t("≈","≈"), t("≤","≤"), t("≥","≥"), t("∞","∞") },
        { t("√","√"), t("∛","∛"), t("∑","∑"), t("∏","∏"), t("∫","∫"), t("∂","∂"), t("∆","∆"), t("∇","∇"), t("π","π"), t("θ","θ") },
        { t("∀","∀"), t("∃","∃"), t("∄","∄"), t("∈","∈"), t("∉","∉"), t("⊂","⊂"), t("⊃","⊃"), t("∪","∪"), t("∩","∩"), t("⌀","⌀") },
        { t("∧","∧"), t("∨","∨"), t("¬","¬"), t("⇒","⇒"), t("⇔","⇔"), t("∴","∴"), t("∵","∵"), t("≡","≡"), t("∝","∝"), t("⊥","⊥") },
        { t("∥","∥"), t("∠","∠"), t("°","°"), t("′","′"), t("″","″"), t("×","×"), t("÷","÷"), t("·","·"), t("²","²"), t("³","³") },
        { p("?123",1), a("␣","ESPACE"), a("⌫","EFFACER"), a("⌦","SUPPR"), a("⏎","ENTRÉE"), p("ABC",0) }
    };
    // --- PAGE 5 : MODE PAVÉ NUMÉRIQUE --- //
    public static final Touche[][] PAGE_5 = {
        {t("1","1"), t("2","2"), t("3","3"), t("-","-")},
        {t("4","4"), t("5","5"), t("6","6"), t("␣","ESPACE")},
        {t("7","7"), t("8","8"), t("9","9"), t("⌫","EFFACER")},
        {t(",",","), t("0","0"), t(".","."), t("⏎","ENTRÉE")}
    };
    // --- PAGE 6 : PARAMÈTRES --- //
    public static final Touche[][] PAGE_6 = {};
    // --- PAGE 7 : PRESSE-PAPIERS --- //
    public static final Touche[][] PAGE_7 = {};
    // --- PAGE 8 : EMOJIS --- //
    public static final Touche[][] PAGE_8 = {};
    // --- PAGE 9 TRANSFORMATIONS TEXTE (CASSE) --- //
    private static final Touche[][] PAGE_9 = {};
    // --- PAGE 10 : TABLEAU CSV --- //
    public static final Touche[][] PAGE_10 = {};
    // --- PAGE 11 : DIAGRAMME BATONS --- //
    public static final Touche[][] PAGE_11 = {};
    // --- PAGE 12 : CALCULATRICE --- //
    public static final Touche[][] PAGE_12 = {};
    // --- LISTE CENTRALE DES PAGES --- //
    public static final Touche[][][] PAGES = {
        PAGE_1,
        PAGE_2,
        PAGE_3,
        PAGE_4,
        PAGE_5,
        PAGE_6,
        PAGE_7,
        PAGE_8,
        PAGE_9,
        PAGE_10,
        PAGE_11,
        PAGE_12
    };
    // --- NOMBRE DE PAGES AUTOMATIQUE --- //
    public static final int NOMBRE_PAGES = PAGES.length;
    // --- RÉCUPÉRER UNE PAGE --- //
    public static Touche[][] getPage(int numero) {
        if (numero == 0) {return DISPOSITIONS[dispositionActuelle].page;}
        if (numero < 0 || numero >= PAGES.length) {return PAGE_1;}
        return PAGES[numero];
    }
    // --- CARACTÈRES DES APPUIS LONGS --- //
    public static final String[][] TOUCHES_LONGUES = {
        {"1","!","¹","₁","½","⅓","¼","⅕","⅙","⅛"},
        {"2","@","²","₂","⅔","⅖"},
        {"3","#","³","₃","¾","⅗","⅜"},
        {"4","$","⁴","₄","⅘"},
        {"5","%","⁵","₅","⅚","⅝"},
        {"6","^","⁶","₆"},
        {"7","&","⁷","₇","⅞"},
        {"8","*","⁸","₈"},
        {"9","(","⁹","₉"},
        {"0",")","⁰","ⁿ","₀"},
        {"a","à","á","â","ã","ä","å","æ"},
        {"e","è","é","ê","ë","€"},
        {"y","ÿ","ý"},
        {"u","ù","ú","û","ü"},
        {"i","ì","í","î","ï"},
        {"o","ò","ó","ô","õ","ö","œ","ø"},
        {"p","₱","π","§"},
        {"s","§","ß"},
        {"d","đ"},
        {"f","₣"},
        {"l","λ","₤","£"},
        {"m","μ"},
        {"c","ç","\u0327","\u0300","\u0301","\u0302","\u0303","\u0308"},
        {"n","ñ"},
        {"'","’","`","´"},
        {"-","⁻","₋","–","—","_"},
        {"+","⁺","₊"},
        {"(","⁽","₍"},
        {")","⁾","₎"},
        {".","…","·","•","●"},
        {",",",","'","\"",".",":",";","¿","?","!","¡"},
        {"<","≤"},
        {">","≥"},
        {"+","±"},
        {"=","⁼","₌","≈","≠","≡"},
        {"[","『","「","〔","【"},
        {"]","』","」","〕","】"},
        {"#","№"},
        {"€","$","£","¥","₩","₽"},
        {"%","٪","‰"},
        {"?","‽","¿"},
        {"!","¡","§"},
        {"⌀","∅","⊖","⊕","⊗","⊙"}
    };
    // --- RÉCUPÉRER LES CARACTÈRES D'UNE TOUCHE --- //
    public static String[] getTouchesLongues(String touche) {
        for (int i = 0; i < TOUCHES_LONGUES.length; i++) {
            if (TOUCHES_LONGUES[i][0].equals(touche)) {return TOUCHES_LONGUES[i];}
        }
        return null;
    }
}

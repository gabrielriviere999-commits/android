package com.gabriel.clavierbluetooth;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
/* Définition des dispositions de touches : clavier complet
 * (AZERTY/QWERTY) et mode GAMING. La construction mécanique des
 * boutons est déléguée à KeyboardUi. */
public class KeyboardLayouts {
    private final KeyboardUi ui;
    public KeyboardLayouts(KeyboardUi ui) {this.ui = ui;}
    /* Clavier complet (AZERTY ou QWERTY) : touches de fonction, chiffres,
     * lettres, modificateurs, navigation et pavé numérique. */
    public void construireClavierComplet() {
        String disposition = ui.getDisposition();
        ui.ajouterTitre("CLAVIER " + disposition);
        /* Ligne des touches de fonction. */
        ui.ajouterRangee(
            new String[] {
                "Esc","F1","F2","F3","F4","F5","F6",
                "F7","F8","F9","F10","F11","F12","Suppr"
            },
            new int[] {
                0x29,0x3A,0x3B,0x3C,0x3D,0x3E,0x3F,
                0x40,0x41,0x42,0x43,0x44,0x45,0x4C
            }
        );
        /* Chiffres et caractères AZERTY. Maj permet d'obtenir les chiffres. */
        if ("AZERTY".equals(disposition)) {
            ui.ajouterRangee(
                new String[] {
                    "²","1\n&","2\né ~","3\n\" #","4\n' {",
                    "5\n( [","6\n- |","7\nè `","8\n_ \\",
                    "9\nç ^","0\nà @","°\n) ]","+\n= }","⌫"
                },
                new int[] {
                    0x35,0x1E,0x1F,0x20,0x21,
                    0x22,0x23,0x24,0x25,0x26,
                    0x27,0x2D,0x2E,0x2A
                }
            );
        } else {
            ui.ajouterRangee(
                new String[] {
                    "~\n`","!\n1","@\n2","#\n3","$\n4",
                    "%\n5","^\n6","&\n7","*\n8",
                    "(\n9",")\n0","_\n-","+\n=","⌫"
                },
                new int[] {
                    0x35,0x1E,0x1F,0x20,0x21,
                    0x22,0x23,0x24,0x25,0x26,
                    0x27,0x2D,0x2E,0x2A
                }
            );
        }
        /* Première ligne AZERTY. */
        LinearLayout row = ui.nouvelleRangee();
        ui.ajouterTouche(row, "Tab", 0x2B, 0, 1.1f);
        ui.ajouterRangeeDans(
            row,
            new String[] {
                "AZERTY".equals(disposition) ? "A" : "Q",
                "AZERTY".equals(disposition) ? "Z" : "W",
                "E","R","T","Y","U","I","O","P"
            },
            new int[] {
                0x14,0x1A,0x08,0x15,0x17,
                0x1C,0x18,0x0C,0x12,0x13
            }
        );
        if ("AZERTY".equals(disposition)) {
            ui.ajouterTouche(row, "¨\n^", 0x2F, 0, 0.8f);
            ui.ajouterTouche(row, "£\n$ ¤", 0x30, 0, 0.8f);
        } else {
            ui.ajouterTouche(row, "{\n[", 0x2F, 0, 0.8f);
            ui.ajouterTouche(row, "}\n]", 0x30, 0, 0.8f);
        }
        ui.ajouterTouche(row, "Entrée", 0x28, 0, 1.5f);
        ui.ajouterFinRangee(row);
        /* Deuxième ligne AZERTY. */
        row = ui.nouvelleRangee();
        ui.ajouterTouche(row, "Caps", 0x39, 0, 1.4f);
        ui.ajouterRangeeDans(
            row,
            new String[] {
                "AZERTY".equals(disposition) ? "Q" : "A",
                "S","D","F","G","H","J","K","L",
                "AZERTY".equals(disposition) ? "M" : ":\n;"
            },
            new int[] {
                0x04,0x16,0x07,0x09,0x0A,
                0x0B,0x0D,0x0E,0x0F,0x33
            }
        );
        if ("AZERTY".equals(disposition)) {
            ui.ajouterTouche(row, "%\nù", 0x34, 0, 0.8f);
            ui.ajouterTouche(row, "µ\n*", 0x31, 0, 0.8f);
        } else {
            ui.ajouterTouche(row, "\"\n'", 0x34, 0, 0.8f);
            ui.ajouterTouche(row, "|\n\\", 0x31, 0, 0.8f);
        }
        ui.ajouterTouche(row, "Entrée", 0x28, 0, 1.5f);
        ui.ajouterFinRangee(row);
        /* Troisième ligne AZERTY. */
        row = ui.nouvelleRangee();
        ui.ajouterTouche(row, "Maj", 0, 0x02, 1f);
        if ("AZERTY".equals(disposition)) {
            ui.ajouterRangeeDans(
                row,
                new String[] {
                    ">\n<","W","X","C","V","B","N","?\n,",".\n;","/\n:","§\n!"
                },
                new int[] {
                    0x64,0x1D,0x1B,0x06,0x19,0x05,
                    0x11,0x10,0x36,0x37,0x38
                }
            );
        } else {
            ui.ajouterRangeeDans(
                row,
                new String[] {
                    ">\n<","Z","X","C","V","B","N","M","<\n,",">\n.","?\n/"
                },
                new int[] {
                    0x64,0x1D,0x1B,0x06,0x19,0x05,
                    0x11,0x10,0x36,0x37,0x38
                }
            );
        }
        ui.ajouterTouche(row, "Maj", 0, 0x20, 3f);
        ui.ajouterFinRangee(row);
        /* Ligne des modificateurs et espace. */
        row = ui.nouvelleRangee();
        ui.ajouterTouche(row, "Ctrl", 0, 0x01, 1.2f);
        ui.ajouterTouche(row, "Win", 0, 0x08, 1.0f);
        ui.ajouterTouche(row, "Alt", 0, 0x04, 1.0f);
        ui.ajouterTouche(row, "Espace", 0x2C, 0, 5.0f);
        ui.ajouterTouche(row, "AltGr", 0, 0x40, 1.0f);
        ui.ajouterTouche(row, "Menu", 0x65, 0, 1.0f);
        ui.ajouterTouche(row, "Ctrl", 0, 0x10, 1.2f);
        ui.ajouterFinRangee(row);
        /* Touches de navigation. */
        ui.ajouterTitre("NAVIGATION");
        row = ui.nouvelleRangee();
        ui.ajouterTouche(row, "◀", 0x50, 0, 1);
        ui.ajouterTouche(row, "▶", 0x4F, 0, 1);
        ui.ajouterTouche(row, "▲", 0x52, 0, 1);
        ui.ajouterTouche(row, "▼", 0x51, 0, 1);
        ui.ajouterFinRangee(row);
        ui.ajouterRangee(
            new String[] {"Inser","Orig","Pg↑","Fin","Pg↓"},
            new int[] {0x49,0x4A,0x4B,0x4D,0x4E}
        );
        /* Pavé numérique. */
        ui.ajouterTitre("PAVÉ NUMÉRIQUE");
        ui.ajouterRangee(
            new String[] {"Verr Num","/","*","-"},
            new int[] {0x53,0x54,0x55,0x56}
        );
        ui.ajouterRangee(
            new String[] {"7","8","9","+"},
            new int[] {0x5F,0x60,0x61,0x57}
        );
        ui.ajouterRangee(
            new String[] {"4","5","6",""},
            new int[] {0x5C,0x5D,0x5E,0}
        );
        ui.ajouterRangee(
            new String[] {"1","2","3","Entrée"},
            new int[] {0x59,0x5A,0x5B,0x58}
        );
        ui.ajouterRangee(
            new String[] {"0",".","",""},
            new int[] {0x62,0x63,0,0}
        );
    }
    /* Disposition GAMING : touches essentielles pour jouer (Minecraft et
     * jeux similaires). Les usages HID sont positionnels : la touche
     * "Z/W" envoie l'usage 0x1A, que Windows interprète comme 'z' en
     * AZERTY ou 'w' en QWERTY. */
    public void creerClavierGaming() {
        LinearLayout zoneTouches = ui.getZoneTouches();
        LinearLayout rangeeJoysticks = new LinearLayout(ui.getContext());
        rangeeJoysticks.setOrientation(LinearLayout.HORIZONTAL);
        rangeeJoysticks.setGravity(Gravity.LEFT);
        rangeeJoysticks.setMotionEventSplittingEnabled(true);
        JoystickGaming joystickGauche = new JoystickGaming(ui.getContext(), ui.getRouter(), false);
        JoystickGaming joystickDroit = new JoystickGaming(ui.getContext(), ui.getRouter(), true);
        LinearLayout.LayoutParams joystickParams = new LinearLayout.LayoutParams(0, ui.dp(190), 1f);
        joystickParams.setMargins(ui.dp(5), ui.dp(4), ui.dp(5), ui.dp(6));
        rangeeJoysticks.addView(joystickGauche, joystickParams);
        rangeeJoysticks.addView(joystickDroit, joystickParams);
        zoneTouches.addView(rangeeJoysticks);
        ui.construireSectionActions();
        ui.ajouterTitre("");
        ui.ajouterRangee(
            new String[] {"1\n&","2\né ~","3\n\" #","4\n' {","5\n( [","6\n- |","7\nè `","8\n_ \\","9\nç ^","0\nà @"},
            new int[] {0x1E,0x1F,0x20,0x21,0x22,0x23,0x24,0x25,0x26,0x27}
        );
        ui.ajouterTitre("");
        Button boutonMode = new Button(ui.getContext());
        boutonMode.setText(ui.isModeModificationActions() ? "Terminer" : "Modifier les actions");
        boutonMode.setAllCaps(false);
        zoneTouches.addView(boutonMode, new LinearLayout.LayoutParams(-1, ui.dp(60)));
        boutonMode.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ui.basculerModeModification();
            }
        });
    }
}
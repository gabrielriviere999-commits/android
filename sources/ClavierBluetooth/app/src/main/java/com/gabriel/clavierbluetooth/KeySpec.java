package com.gabriel.clavierbluetooth;
/* Touche HID actuellement enfoncée : usage HID et masque de modificateurs. */
public class KeySpec {
    public final int usage;
    public final int modifier;
    public KeySpec(int usage, int modifier) {
        this.usage = usage;
        this.modifier = modifier;
    }
}
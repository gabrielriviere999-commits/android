package com.gabriel.clavierbluetooth;
import java.util.HashSet;
/* Sortie unique des entrées : HID Bluetooth ou serveur WiFi. */
public interface InputSender {
    void envoyerClavier(int modificateurs, HashSet<Integer> usages);
    void envoyerSouris(int boutons, int dx, int dy, int wheel, int pan);
    void relacherTout();
}
package com.gabriel.serveurhttp;

public class ServerState {
    private static boolean running = false;

    public static boolean isRunning() {
        return running;
    }

    public static void setRunning(boolean r) {
        running = r;
    }
}

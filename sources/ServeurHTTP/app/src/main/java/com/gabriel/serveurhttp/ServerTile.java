package com.gabriel.serveurhttp;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.content.Intent;
import android.content.SharedPreferences;

public class ServerTile extends TileService {

    @Override
    public void onStartListening() {
        super.onStartListening();

        SharedPreferences prefs = getSharedPreferences("server", MODE_PRIVATE);
        boolean running = prefs.getBoolean("server_running", false);

        Tile tile = getQsTile();
        tile.setState(running ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();

        SharedPreferences prefs = getSharedPreferences("server", MODE_PRIVATE);
        boolean running = prefs.getBoolean("server_running", false);

        if (running) {
            stopService(new Intent(this, ServerService.class));
            prefs.edit().putBoolean("server_running", false).apply();
        } else {
            startService(new Intent(this, ServerService.class));
            prefs.edit().putBoolean("server_running", true).apply();
        }

        Tile tile = getQsTile();
        tile.setState(!running ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }
}

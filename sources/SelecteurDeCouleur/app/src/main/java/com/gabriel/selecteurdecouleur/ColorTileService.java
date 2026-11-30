package com.gabriel.selecteurdecouleur;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.content.Intent;
public class ColorTileService extends TileService {
    public void onClick() {
        super.onClick();
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK |
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        );
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(Tile.STATE_INACTIVE);
            tile.updateTile();
        }
        startActivityAndCollapse(intent);
    }
    public void onStartListening() {
        super.onStartListening();
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setLabel("Sélecteur couleur");
            tile.setState(Tile.STATE_INACTIVE);
            tile.updateTile();
        }
    }
}

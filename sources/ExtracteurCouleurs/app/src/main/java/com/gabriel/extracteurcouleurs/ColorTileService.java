package com.gabriel.extracteurcouleurs;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.content.Intent;
public class ColorTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setLabel("Extraire couleur");
            tile.setState(Tile.STATE_INACTIVE);
            tile.updateTile();
        }
    }
    @Override
    public void onClick() {
        super.onClick();
        Intent intent = new Intent(
            this,
            MainActivity.class
        );
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK |
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        );
        startActivityAndCollapse(intent);
    }
}

package com.gabriel.extracteurcouleurs;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.content.Intent;
public class ColorTileService extends TileService {
    @Override
    public void onClick() {
        super.onClick();
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK |
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        );
        startActivityAndCollapse(i);
    }
}

package com.gabriel.visionneuseimages;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
public class QuickTile extends TileService {
    @Override
    public void onClick() {
        super.onClick();
        BubbleHelper.creerBulle(this);
        Tile tuile = getQsTile();
        if (tuile != null) {
            tuile.setState(Tile.STATE_INACTIVE);
            tuile.updateTile();
        }
    }
}

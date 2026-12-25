package com.gabriel.visionneuseimages;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
public class QuickTile extends TileService {
    @Override
    public void onClick() {
        super.onClick();
        if (Build.VERSION.SDK_INT >= 24) {
            Intent intent = new Intent(this, BubbleLauncherActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityAndCollapse(intent);
        }
        Tile tuile = getQsTile();
        if (tuile != null) {
            tuile.setState(Tile.STATE_INACTIVE);
            tuile.updateTile();
        }
    }
}

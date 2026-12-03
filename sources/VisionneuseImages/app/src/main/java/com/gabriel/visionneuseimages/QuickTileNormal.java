package com.gabriel.visionneuseimages;
import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;
public class QuickTileNormal extends TileService {
    @Override
    public void onClick() {
        super.onClick();
        Tile tuile = getQsTile();
        if (tuile != null) {
            tuile.setState(Tile.STATE_INACTIVE);
            tuile.updateTile();
        }
        Intent intent = getPackageManager().getLaunchIntentForPackage("com.gabriel.visionneuseimages");
        if (intent != null) {intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivityAndCollapse(intent);
        }
        else {Toast.makeText(this, "La visionneuse d'image n'est pas installée.", Toast.LENGTH_LONG).show();}
    }
}

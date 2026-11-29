package com.gabriel.serveurhttp;

import android.service.quicksettings.TileService;
import android.content.Intent;

public class OpenAppTile extends TileService {

    @Override
    public void onClick() {
        super.onClick();

        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        startActivityAndCollapse(i);
    }
}

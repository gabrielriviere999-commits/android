package com.gabriel.clavier;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.speech.RecognizerIntent;
import java.util.ArrayList;
public class ResultatDicteeReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context contexte, Intent intent) {
        if (intent == null) {return;}
        ArrayList<String> resultats = intent.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (resultats != null && !resultats.isEmpty()) {ClavierService.insererTexteVocal(resultats.get(0));}
    }
}

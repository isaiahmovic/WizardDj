package com.wizard.dj;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    MediaPlayer playerA = new MediaPlayer();
    MediaPlayer playerB = new MediaPlayer();
    TextView titleA;
    TextView titleB;
    int loadingDeck = 0;

    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER);
        return l;
    }

    LinearLayout col() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        return l;
    }

    TextView txt(String s, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(12);
        return t;
    }

    Button btn(String s, int color) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(color);
        return b;
    }

    SeekBar slim() {
        SeekBar s = new SeekBar(this);
        s.setMax(100);
        s.setProgress(50);
        s.setRotation(270);
        s.setLayoutParams(new LinearLayout.LayoutParams(50, 140));
        return s;
    }

    LinearLayout deck(final int deck, int color) {
        LinearLayout d = col();
        TextView title = txt(deck == 0 ? "DECK A" : "DECK B", color);
        if (deck == 0) titleA = title; else titleB = title;
        d.addView(title);

        Button load = btn("LOAD", color);
        load.setOnClickListener(v -> {
            loadingDeck = deck;
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("audio/*");
            startActivityForResult(i, 1);
        });
        d.addView(load);

        LinearLayout top = row();
        TextView jog = txt("◉\nJOG", color);
        jog.setTextSize(30);
        jog.setLayoutParams(new LinearLayout.LayoutParams(240, 240));
        top.addView(jog);
        top.addView(slim());
        d.addView(top);

        LinearLayout hot = row();
        for (int n = 1; n <= 4; n++) {
            hot.addView(btn("CUE " + n, color));
        }
        d.addView(hot);
        return d;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = col();
        root.setBackgroundColor(Color.parseColor("#111111"));
        root.addView(txt("━━━━ WAVEFORM A ━━━━  ━━━━ WAVEFORM B ━━━━", Color.CYAN));

        LinearLayout main = row();
        main.addView(deck(0, Color.parseColor("#1565C0")));

        LinearLayout mid = col();
        mid.addView(txt("FX ECHO REVERB FLANGER FILTER", Color.WHITE));
        LinearLayout vols = row();
        vols.addView(slim());
        vols.addView(slim());
        mid.addView(vols);
        mid.addView(txt("CH1 VOL   CH2 VOL", Color.WHITE));

        LinearLayout eq = row();
        for (int i = 0; i < 6; i++) {
            eq.addView(slim());
        }
        mid.addView(eq);
        mid.addView(txt("HI MID LOW   HI MID LOW", Color.WHITE));
        mid.addView(txt("EQ A              EQ B", Color.WHITE));
        main.addView(mid);

        main.addView(deck(1, Color.parseColor("#C62828")));
        root.addView(main);

        LinearLayout bottom = row();

        Button cueA = btn("CUE", Color.BLUE);
        cueA.setOnClickListener(v -> { try { playerA.seekTo(0); } catch (Exception e) {} });
        bottom.addView(cueA);

        Button playA = btn("▶ PLAY", Color.BLUE);
        playA.setOnClickListener(v -> {
            try {
                if (playerA.isPlaying()) playerA.pause();
                else playerA.start();
            } catch (Exception e) {}
        });
        bottom.addView(playA);
        bottom.addView(btn("SYNC", Color.DKGRAY));

        LinearLayout master = col();
        master.addView(txt("MASTER VOLUME", Color.WHITE));
        SeekBar masterBar = new SeekBar(this);
        masterBar.setMax(100);
        masterBar.setProgress(80);
        masterBar.setLayoutParams(new LinearLayout.LayoutParams(300, 50));
        masterBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                float v = p / 100f;
                try { playerA.setVolume(v, v); } catch (Exception e) {}
                try { playerB.setVolume(v, v); } catch (Exception e) {}
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        master.addView(masterBar);
        bottom.addView(master);

        Button cueB = btn("CUE", Color.RED);
        cueB.setOnClickListener(v -> { try { playerB.seekTo(0); } catch (Exception e) {} });
        bottom.addView(cueB);

        Button playB = btn("▶ PLAY", Color.RED);
        playB.setOnClickListener(v -> {
            try {
                if (playerB.isPlaying()) playerB.pause();
                else playerB.start();
            } catch (Exception e) {}
        });
        bottom.addView(playB);
        bottom.addView(btn("SYNC", Color.DKGRAY));

        root.addView(bottom);
        setContentView(root);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            MediaPlayer p = loadingDeck == 0 ? playerA : playerB;
            p.reset();
            p.setDataSource(this, uri);
            p.prepare();
            if (loadingDeck == 0) titleA.setText("DECK A LOADED");
            else titleB.setText("DECK B LOADED");
        } catch (Exception e) {
            Toast.makeText(this, "Load failed", Toast.LENGTH_SHORT).show();
        }
    }
}
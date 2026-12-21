package com.wizard.dj;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;

public class SettingsActivity extends Activity {
    SharedPreferences p;
    LinearLayout root;
    int bg = Color.rgb(5,10,28);
    int card = Color.rgb(13,25,55);
    int green = Color.rgb(0,230,140);
    int blue = Color.rgb(0,150,255);
    int pickingFolder = -1;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("wizard_settings", MODE_PRIVATE);
        build();
    }

    void build() {
        ScrollView s = new ScrollView(this);
        s.setBackgroundColor(bg);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28,28,28,40);
        s.addView(root);
        setContentView(s);

        LinearLayout top = row();
        TextView back = text("‹", 42, Color.WHITE);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        TextView title = text("  Settings", 30, Color.WHITE);
        title.setTypeface(null, Typeface.BOLD);
        top.addView(title);
        root.addView(top);

        section("RECORDING");
        choice("Record Format", "record_format", "MP3",
            new String[]{"MP3","WAV","AAC","FLAC"});
        choice("Record Quality", "record_quality", "128 kbps",
            new String[]{"64 kbps","96 kbps","128 kbps",
                "192 kbps","256 kbps","320 kbps"});
        folder("Record Save Folder", "record_folder",
            "Music/WizardDJ", 1);

        section("APPEARANCE");
        colorChoice("Accent Color", "accent_color", blue);
        colorChoice("Waveform Color", "wave_color", green);
        colorChoice("Jog Color", "jog_color",
            Color.rgb(255,140,0));
        colorChoice("Pad Color", "pad_color",
            Color.rgb(160,80,255));
        choice("Skin", "skin", "Blue",
            new String[]{"Blue","Black","Red","Gold",
                "Purple","Green","White"});
        choice("Decks", "decks", "2 Decks",
            new String[]{"2 Decks","4 Decks"});

        section("AUDIO");
        slider("Master Volume", "master_volume", 100);
        slider("Headphone Volume", "headphone_volume", 70);
        choice("Audio Latency", "latency", "Low (recommended)",
            new String[]{"Low (recommended)","Medium","High"});
        slider("Cue Mix", "cue_mix", 100);

        section("JOG WHEEL");
        slider("Scratch Sensitivity", "scratch_sens", 4, 1, 10);
        slider("Rotation Speed", "jog_speed", 5, 1, 10);
        toggle("Vinyl Mode", "vinyl_mode", false);

        section("CROSSFADER");
        choice("Crossfader Curve", "cross_curve", "Sharp",
            new String[]{"Sharp","Smooth","Linear"});
        toggle("Reverse Crossfader", "cross_reverse", false);

        section("PITCH & SYNC");
        choice("Pitch Range", "pitch_range", "±8%",
            new String[]{"±6%","±8%","±10%","±16%","±50%"});
        toggle("SYNC", "sync", true);
        toggle("Quantize", "quantize", false);
        toggle("Slip Mode", "slip_mode", false);

        section("LIBRARY");
        folder("Library Folder", "library_folder",
            "WizardDJ", 2);
        action("Rescan Library", v -> rescan());
    }

    void section(String name) {
        TextView t = text(name, 14, green);
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(4,34,0,12);
        root.addView(t);
    }

    LinearLayout cardRow() {
        LinearLayout r = row();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(26,24,26,24);
        GradientDrawable d = new GradientDrawable();
        d.setColor(card);
        d.setCornerRadius(26);
        r.setBackground(d);
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,0,0,12);
        r.setLayoutParams(lp);
        root.addView(r);
        return r;
    }

    void choice(String label, String key, String def,
                String[] options) {
        LinearLayout r = cardRow();
        r.addView(text(label,17,Color.WHITE), weight());
        TextView val = text(p.getString(key,def)+"  ›",
            16, Color.rgb(170,190,220));
        r.addView(val);
        r.setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle(label)
                .setItems(options,(d,w)->{
                    p.edit().putString(key,options[w]).apply();
                    val.setText(options[w]+"  ›");
                }).show());
    }

    void folder(String label,String key,String def,int code) {
        LinearLayout r = cardRow();
        r.addView(text(label,17,Color.WHITE), weight());
        TextView val = text(p.getString(key+"_name",def)+"  ›",
            15, Color.rgb(170,190,220));
        r.addView(val);
        r.setOnClickListener(v->{
            pickingFolder = code;
            Intent i = new Intent(
                Intent.ACTION_OPEN_DOCUMENT_TREE);
            startActivityForResult(i, 900);
        });
    }

    void colorChoice(String label,String key,int def) {
        LinearLayout r = cardRow();
        r.addView(text(label,17,Color.WHITE), weight());
        TextView dot = text("●  ›", 22,
            p.getInt(key,def));
        r.addView(dot);
        String[] names = {"Blue","Cyan","Green","Red",
            "Orange","Gold","Purple","Pink","White"};
        int[] colors = {blue,Color.CYAN,green,Color.RED,
            Color.rgb(255,140,0),Color.rgb(255,190,0),
            Color.rgb(160,80,255),Color.rgb(255,80,180),
            Color.WHITE};
        r.setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle(label)
                .setItems(names,(d,w)->{
                    p.edit().putInt(key,colors[w]).apply();
                    dot.setTextColor(colors[w]);
                }).show());
    }

    void slider(String label,String key,int def) {
        slider(label,key,def,0,100);
    }

    void slider(String label,String key,int def,
                int min,int max) {
        LinearLayout r = cardRow();
        r.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = row();
        top.addView(text(label,17,Color.WHITE), weight());
        int cur = p.getInt(key,def);
        TextView val = text(max==100 ? cur+"%" : ""+cur,
            16, Color.rgb(170,190,220));
        top.addView(val);
        r.addView(top);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max-min);
        bar.setProgress(cur-min);
        r.addView(bar);
        bar.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(
                    SeekBar s,int prog,boolean user){
                int v = prog+min;
                p.edit().putInt(key,v).apply();
                val.setText(max==100 ? v+"%" : ""+v);
            }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
    }

    void toggle(String label,String key,boolean def) {
        LinearLayout r = cardRow();
        r.addView(text(label,17,Color.WHITE), weight());
        Switch sw = new Switch(this);
        sw.setChecked(p.getBoolean(key,def));
        sw.setOnCheckedChangeListener((v,checked)->
            p.edit().putBoolean(key,checked).apply());
        r.addView(sw);
    }

    void action(String label, View.OnClickListener click) {
        LinearLayout r = cardRow();
        r.addView(text(label,17,Color.WHITE), weight());
        r.addView(text("›",20,Color.rgb(170,190,220)));
        r.setOnClickListener(click);
    }

    void rescan() {
        int count = 0;
        try {
            Cursor c = getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.Audio.Media._ID},
                MediaStore.Audio.Media.IS_MUSIC+"!=0",
                null,null);
            if(c!=null){ count=c.getCount(); c.close(); }
        } catch(Exception e){}
        Toast.makeText(this,
            "Library rescanned: "+count+" songs",
            Toast.LENGTH_LONG).show();
    }

    @Override protected void onActivityResult(
            int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==900 && res==RESULT_OK && data!=null){
            Uri uri=data.getData();
            try{ getContentResolver()
                .takePersistableUriPermission(uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
                |Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            }catch(Exception e){}
            String key = pickingFolder==1 ?
                "record_folder":"library_folder";
            String name = uri.getLastPathSegment();
            if(name==null) name="Selected folder";
            p.edit().putString(key,uri.toString())
                .putString(key+"_name",name).apply();
            build();
        }
    }

    LinearLayout row(){
        LinearLayout r=new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }
    TextView text(String s,int size,int color){
        TextView t=new TextView(this);
        t.setText(s); t.setTextSize(size);
        t.setTextColor(color); return t;
    }
    LinearLayout.LayoutParams weight(){
        return new LinearLayout.LayoutParams(0,-2,1);
    }
}
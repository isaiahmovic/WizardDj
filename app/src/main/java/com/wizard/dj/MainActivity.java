package com.wizard.dj;
import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.*;
import android.graphics.drawable.*;import android.media.*;import android.net.*;import android.os.*;import android.view.*;import android.widget.*;
public class MainActivity extends Activity{
MediaPlayer[] mp=new MediaPlayer[2];TextView[] title=new TextView[2];Button[] playB=new Button[2];
int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
public void onCreate(Bundle s){super.onCreate(s);
setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);lock();}
LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(Color.rgb(18,18,18));return l;}
LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(17);return l;}
TextView txt(String t,int sz,int c){TextView v=new TextView(this);v.setText(t);v.setTextSize(sz);v.setTextColor(c);v.setGravity(17);return v;}
Button btn(String t){Button b=new Button(this);b.setText(t);b.setTextSize(11);b.setTextColor(Color.WHITE);b.setBackgroundColor(Color.rgb(45,45,45));return b;}
GradientDrawable oval(int c){GradientDrawable g=new GradientDrawable();g.setShape(1);g.setColor(c);g.setStroke(3,Color.RED);return g;}
LinearLayout.LayoutParams lp(float w){return new LinearLayout.LayoutParams(0,-2,w);}
void toast(String t){Toast.makeText(this,t,0).show();}
View.OnClickListener clk(final String t){return new View.OnClickListener(){public void onClick(View v){toast(t);}};}
void lock(){LinearLayout r=col();r.setGravity(17);r.setPadding(50,20,50,20);
r.addView(txt("WIZARD DJ",32,Color.rgb(0,170,255)));
final EditText pin=new EditText(this);pin.setHint("Passcode");pin.setInputType(129);
pin.setTextColor(Color.WHITE);pin.setHintTextColor(Color.GRAY);pin.setGravity(17);r.addView(pin);
Button u=btn("UNLOCK");u.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(pin.getText().toString().equals("Wakwabubi.1"))starter();else toast("Wrong passcode");}});
r.addView(u);setContentView(r);}
void pick(int d){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,d+1);}
protected void onActivityResult(int q,int res,Intent data){super.onActivityResult(q,res,data);
if(res!=RESULT_OK||data==null)return;int d=q-1;Uri uri=data.getData();
try{if(mp[d]!=null)mp[d].release();mp[d]=new MediaPlayer();
mp[d].setDataSource(this,uri);mp[d].prepare();
title[d].setText("♪ "+uri.getLastPathSegment());toast("Loaded deck "+(d==0?"A":"B"));
}catch(Exception e){toast("Load failed");}}
void playPause(int d){if(mp[d]==null){pick(d);return;}
if(mp[d].isPlaying()){mp[d].pause();playB[d].setText("▶");}
else{mp[d].start();playB[d].setText("❚❚");}}
LinearLayout eq(String n){LinearLayout l=col();l.addView(txt(n+" EQ",11,Color.rgb(0,170,255)));
String[] b={"HI","MID","LOW"};for(int i=0;i<3;i++){LinearLayout r=row();
r.addView(txt(b[i],10,Color.WHITE));SeekBar s=new SeekBar(this);s.setMax(100);s.setProgress(50);
r.addView(s,lp(1));l.addView(r);}return l;}
LinearLayout sampler(){LinearLayout l=col();l.addView(txt("SAMPLER",11,Color.rgb(0,170,255)));
LinearLayout r=row();for(int i=1;i<=4;i++){Button b=btn("S"+i);b.setOnClickListener(clk("Sampler "+i));
r.addView(b,lp(1));}l.addView(r);
LinearLayout r2=row();String[] x={"LOOP 4","LOOP 8","IN","OUT"};
for(int i=0;i<4;i++){Button b=btn(x[i]);b.setOnClickListener(clk(x[i]));r2.addView(b,lp(1));}
l.addView(r2);return l;}
TextView jog(String n){TextView v=txt("⬤\n"+n,30,Color.RED);v.setBackground(oval(Color.rgb(25,25,25)));
LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(125),dp(125));p.setMargins(8,2,8,2);
v.setLayoutParams(p);return v;}
Button round(String t,int c){Button b=btn(t);b.setBackground(oval(c));
b.setLayoutParams(new LinearLayout.LayoutParams(dp(52),dp(52)));return b;}
LinearLayout deck(final int d,String side){LinearLayout l=col();l.setGravity(17);
title[d]=txt(side+"  Tap to load",13,Color.WHITE);
title[d].setOnClickListener(new View.OnClickListener(){public void onClick(View v){pick(d);}});
l.addView(title[d]);l.addView(txt("-- BPM  00:00",12,Color.CYAN));
LinearLayout r=row();r.addView(jog(side));
LinearLayout s=col();s.addView(txt("PITCH",10,Color.WHITE));
SeekBar p=new SeekBar(this);p.setMax(100);p.setProgress(50);s.addView(p);
s.addView(txt("VOL",10,Color.WHITE));SeekBar v=new SeekBar(this);
v.setMax(100);v.setProgress(80);s.addView(v);r.addView(s,lp(1));l.addView(r);
LinearLayout b=row();Button cue=round("CUE",Color.rgb(60,40,0));cue.setTextColor(Color.YELLOW);
cue.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(mp[d]!=null)mp[d].seekTo(0);}});b.addView(cue);
playB[d]=round("▶",Color.rgb(0,60,30));playB[d].setTextSize(20);
playB[d].setOnClickListener(new View.OnClickListener(){public void onClick(View v){playPause(d);}});
b.addView(playB[d]);Button sync=btn("SYNC");sync.setOnClickListener(clk("SYNC "+side));
b.addView(sync);l.addView(b);return l;}
void starter(){LinearLayout r=col();r.setPadding(6,2,6,2);
r.addView(txt("WIZARD DJ   ▂▅▂▇▃▅▂▇▅▃▂▅▇▂▃▅▂▇▃▅▂▇▅▃▂▅▇▂",14,Color.rgb(0,170,255)));
LinearLayout e=row();e.addView(eq("A"),lp(1));e.addView(sampler(),lp(1.3f));
e.addView(eq("B"),lp(1));r.addView(e);
LinearLayout mid=row();mid.addView(deck(0,"A"),lp(1));
LinearLayout center=col();center.setGravity(17);center.addView(btn("FX"));
center.addView(txt("MIXER",12,Color.WHITE));
SeekBar cross=new SeekBar(this);cross.setMax(100);cross.setProgress(50);center.addView(cross);
center.addView(txt("A  ◄ ►  B",11,Color.WHITE));mid.addView(center,lp(.7f));
mid.addView(deck(1,"B"),lp(1));r.addView(mid,new LinearLayout.LayoutParams(-1,0,1));
ListView list=new ListView(this);list.setBackgroundColor(Color.BLACK);
String[] songs={"♪ Tap A load for deck A","♪ Tap B load for deck B"};
list.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,songs));
r.addView(list,new LinearLayout.LayoutParams(-1,dp(60)));setContentView(r);}
}
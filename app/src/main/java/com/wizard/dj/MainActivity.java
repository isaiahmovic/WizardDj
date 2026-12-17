package com.wizard.dj;
import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.*;
import android.graphics.drawable.*;import android.media.*;import android.net.*;import android.os.*;import android.view.*;import android.widget.*;import java.util.*;
public class MainActivity extends Activity{
MediaPlayer[] mp=new MediaPlayer[2];TextView[] title=new TextView[2];
TextView[] time=new TextView[2];Button[] playB=new Button[2];TextView wave;
Handler h=new Handler();Random rnd=new Random();
int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
public void onCreate(Bundle s){super.onCreate(s);
setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);lock();}
LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(Color.rgb(15,15,20));return l;}
LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(17);return l;}
TextView txt(String t,int sz,int c){TextView v=new TextView(this);v.setText(t);v.setTextSize(sz);v.setTextColor(c);v.setGravity(17);return v;}
Button btn(String t){Button b=new Button(this);b.setText(t);b.setTextSize(11);b.setTextColor(Color.WHITE);b.setBackgroundColor(Color.rgb(40,40,55));return b;}
GradientDrawable oval(){GradientDrawable g=new GradientDrawable();g.setShape(1);g.setColor(Color.rgb(25,25,25));g.setStroke(4,Color.rgb(0,170,255));return g;}
LinearLayout.LayoutParams lp(float w){return new LinearLayout.LayoutParams(0,-2,w);}
void toast(String t){Toast.makeText(this,t,0).show();}
SeekBar slider(int p){SeekBar s=new SeekBar(this);s.setMax(100);s.setProgress(p);
s.getProgressDrawable().setColorFilter(Color.rgb(0,170,255),PorterDuff.Mode.SRC_IN);
s.getThumb().setColorFilter(Color.WHITE,PorterDuff.Mode.SRC_IN);return s;}
void lock(){LinearLayout r=col();r.setGravity(17);r.setPadding(50,20,50,20);
r.addView(txt("WIZARD DJ",32,Color.rgb(0,170,255)));
final EditText pin=new EditText(this);pin.setHint("Passcode");pin.setInputType(129);
pin.setTextColor(Color.WHITE);pin.setHintTextColor(Color.GRAY);pin.setGravity(17);r.addView(pin);
Button u=btn("UNLOCK");u.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(pin.getText().toString().equals("Wakwabubi.1"))starter();else toast("Wrong passcode");}});
r.addView(u);setContentView(r);}
void pick(int d){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,d+1);}
String clean(Uri u){String s=Uri.decode(u.getLastPathSegment());
if(s.contains("/"))s=s.substring(s.lastIndexOf("/")+1);
return s.replace(".mp3","").replace(".m4a","");}
protected void onActivityResult(int q,int res,Intent data){super.onActivityResult(q,res,data);
if(res!=RESULT_OK||data==null)return;int d=q-1;
try{if(mp[d]!=null)mp[d].release();mp[d]=new MediaPlayer();
mp[d].setDataSource(this,data.getData());mp[d].prepare();
title[d].setText("♪ "+clean(data.getData()));toast("Loaded");
}catch(Exception e){toast("Load failed");}}
void playPause(int d){if(mp[d]==null){pick(d);return;}
if(mp[d].isPlaying()){mp[d].pause();playB[d].setText("▶");}
else{mp[d].start();playB[d].setText("❚❚");}}
String fmt(int ms){int s=ms/1000;return String.format("%02d:%02d",s/60,s%60);}
void tick(){h.postDelayed(new Runnable(){public void run(){
boolean playing=false;StringBuilder w=new StringBuilder();
String[] bars={"▁","▂","▃","▄","▅","▆","▇"};
for(int d=0;d<2;d++)if(mp[d]!=null){time[d].setText(fmt(mp[d].getCurrentPosition())+" / "+fmt(mp[d].getDuration()));
if(mp[d].isPlaying())playing=true;}
for(int i=0;i<55;i++)w.append(playing?bars[rnd.nextInt(7)]:"▂");
if(wave!=null)wave.setText(w.toString());tick();}},180);}
LinearLayout veq(String n){LinearLayout l=col();l.setGravity(17);
l.addView(txt(n+" EQ",11,Color.rgb(0,170,255)));LinearLayout r=row();
String[] b={"HI","MID","LOW"};
for(int i=0;i<3;i++){LinearLayout c=col();c.setGravity(17);
SeekBar s=slider(50);s.setRotation(270);
LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(75),dp(38));
p.setMargins(-dp(18),0,-dp(18),0);s.setLayoutParams(p);c.addView(s);
c.addView(txt(b[i],10,Color.WHITE));r.addView(c);}
l.addView(r);return l;}
LinearLayout sampler(){LinearLayout l=col();l.addView(txt("SAMPLER / LOOP",11,Color.rgb(0,170,255)));
LinearLayout r=row();String[] x={"S1","S2","S3","S4","LOOP4","LOOP8"};
for(int i=0;i<x.length;i++){final String t=x[i];Button b=btn(t);
b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){toast(t);}});
r.addView(b,lp(1));}l.addView(r);return l;}
Button round(String t,int c){Button b=btn(t);GradientDrawable g=oval();g.setColor(c);
b.setBackground(g);b.setLayoutParams(new LinearLayout.LayoutParams(dp(50),dp(50)));return b;}
LinearLayout deck(final int d,String side){LinearLayout l=col();l.setGravity(17);
l.setPadding(6,2,6,2);title[d]=txt(side+"  Tap to load",13,Color.rgb(0,170,255));
title[d].setSingleLine(true);title[d].setEllipsize(android.text.TextUtils.TruncateAt.END);
title[d].setOnClickListener(new View.OnClickListener(){public void onClick(View v){pick(d);}});
l.addView(title[d]);time[d]=txt("00:00 / 00:00",12,Color.CYAN);l.addView(time[d]);
LinearLayout r=row();TextView jog=txt("⬤\n"+side,28,Color.rgb(0,170,255));
jog.setBackground(oval());jog.setLayoutParams(new LinearLayout.LayoutParams(dp(118),dp(118)));
r.addView(jog);LinearLayout s=col();s.addView(txt("PITCH",10,Color.WHITE));
s.addView(slider(50));s.addView(txt("VOL",10,Color.WHITE));s.addView(slider(80));
r.addView(s,lp(1));l.addView(r);
LinearLayout b=row();Button cue=round("CUE",Color.rgb(60,40,0));cue.setTextColor(Color.YELLOW);
cue.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(mp[d]!=null)mp[d].seekTo(0);}});b.addView(cue);
playB[d]=round("▶",Color.rgb(0,60,30));playB[d].setTextSize(19);
playB[d].setOnClickListener(new View.OnClickListener(){public void onClick(View v){playPause(d);}});
b.addView(playB[d]);b.addView(btn("SYNC"));l.addView(b);return l;}
void starter(){LinearLayout r=col();r.setPadding(6,2,6,2);
wave=txt("▂▂▂▂▂▂▂▂▂▂▂▂▂▂▂▂▂▂▂▂",18,Color.rgb(0,170,255));r.addView(wave);
LinearLayout mid=row();mid.addView(deck(0,"A"),lp(1));
LinearLayout center=col();center.setGravity(17);center.addView(btn("FX"));
center.addView(txt("MIXER",12,Color.WHITE));center.addView(slider(50));
center.addView(txt("A ◄ ► B",11,Color.WHITE));mid.addView(center,lp(.65f));
mid.addView(deck(1,"B"),lp(1));r.addView(mid,new LinearLayout.LayoutParams(-1,0,1));
LinearLayout bot=row();bot.addView(veq("A"),lp(1));bot.addView(sampler(),lp(1.4f));
bot.addView(veq("B"),lp(1));r.addView(bot);setContentView(r);tick();}
}
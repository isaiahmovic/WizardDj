package com.wizard.dj;
import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.*;
import android.graphics.drawable.*;import android.media.*;import android.media.audiofx.*;import android.net.*;import android.os.*;import android.view.*;import android.widget.*;import java.util.*;
public class MainActivity extends Activity{
MediaPlayer[] mp=new MediaPlayer[2];Equalizer[] eq=new Equalizer[2];
PresetReverb[] rev=new PresetReverb[2];BassBoost[] bass=new BassBoost[2];boolean[] fxOn=new boolean[3];
TextView[] title=new TextView[2];TextView[] time=new TextView[2];TextView[] bpmT=new TextView[2];
Button[] playB=new Button[2];Jog[] jog=new Jog[2];Wave wave;
SeekBar[][] eqS=new SeekBar[2][3];SeekBar[] volS=new SeekBar[2];SeekBar[] pitchS=new SeekBar[2];
int cross=50;int[] loopMs=new int[2];int[] loopStart=new int[2];int[] pitchVal={50,50};
int[] col={Color.rgb(0,170,255),Color.RED};Handler h=new Handler();Random rnd=new Random();
int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
public void onCreate(Bundle s){super.onCreate(s);
setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);lock();}
LinearLayout colL(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(Color.rgb(28,28,30));return l;}
LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(17);return l;}
TextView txt(String t,int sz,int c){TextView v=new TextView(this);v.setText(t);v.setTextSize(sz);v.setTextColor(c);v.setGravity(17);return v;}
Button btn(String t){Button b=new Button(this);b.setText(t);b.setTextSize(10);b.setTextColor(Color.WHITE);b.setBackgroundColor(Color.rgb(55,55,58));return b;}
LinearLayout.LayoutParams lp(float w){return new LinearLayout.LayoutParams(0,-2,w);}
void toast(String t){Toast.makeText(this,t,0).show();}
SeekBar slider(int p,int c){SeekBar s=new SeekBar(this);s.setMax(100);s.setProgress(p);
s.getProgressDrawable().setColorFilter(c,PorterDuff.Mode.SRC_IN);return s;}
class Wave extends View{Wave(Context c){super(c);}
protected void onDraw(Canvas cv){Paint p=new Paint();int w=getWidth(),hh=getHeight();
cv.drawColor(Color.BLACK);for(int i=0;i<90;i++){boolean left=i<45;
boolean play=mp[left?0:1]!=null&&mp[left?0:1].isPlaying();
int bh=play?5+rnd.nextInt(hh-8):4;p.setColor(left?col[0]:col[1]);
float x=i*w/90f;cv.drawRect(x,(hh-bh)/2,x+3,(hh+bh)/2,p);}}}
class Jog extends View{int d;float ang=0,last=0;boolean was=false;long lastSeek=0;
Jog(Context c,int dd){super(c);d=dd;}
protected void onDraw(Canvas cv){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy)-3;
p.setColor(Color.rgb(12,12,12));cv.drawCircle(cx,cy,r,p);p.setStyle(Paint.Style.STROKE);
p.setColor(col[d]);p.setStrokeWidth(4);cv.drawCircle(cx,cy,r-2,p);
for(int i=0;i<6;i++){p.setColor(Color.rgb(75,75,75));p.setStrokeWidth(1);
cv.drawCircle(cx,cy,r-10-i*10,p);}
p.setStyle(Paint.Style.FILL);p.setColor(Color.RED);cv.drawCircle(cx,cy,r*.28f,p);
p.setColor(col[d]);p.setStrokeWidth(6);
cv.drawLine(cx,cy,cx+(float)Math.cos(ang)*r*.85f,cy+(float)Math.sin(ang)*r*.85f,p);
p.setColor(Color.WHITE);cv.drawCircle(cx,cy,4,p);}
public boolean onTouchEvent(MotionEvent e){
float a=(float)Math.atan2(e.getY()-getHeight()/2f,e.getX()-getWidth()/2f);
if(e.getAction()==MotionEvent.ACTION_DOWN){last=a;was=mp[d]!=null&&mp[d].isPlaying();}
if(e.getAction()==MotionEvent.ACTION_MOVE){float dif=a-last;
if(dif>3)dif-=6.28f;if(dif<-3)dif+=6.28f;last=a;ang+=dif;invalidate();
long now=System.currentTimeMillis();
if(mp[d]!=null&&now-lastSeek>90){lastSeek=now;
int pos=mp[d].getCurrentPosition()+(int)(dif*900);if(pos<0)pos=0;
mp[d].seekTo(pos);if(!mp[d].isPlaying())mp[d].start();}}
if(e.getAction()==MotionEvent.ACTION_UP&&mp[d]!=null&&!was){
mp[d].pause();playB[d].setText("▶");}return true;}}
void lock(){LinearLayout r=colL();r.setGravity(17);r.setPadding(50,20,50,20);
r.addView(txt("WIZARD DJ",32,col[0]));
final EditText pin=new EditText(this);pin.setHint("Passcode");pin.setInputType(129);
pin.setTextColor(Color.WHITE);pin.setHintTextColor(Color.GRAY);pin.setGravity(17);r.addView(pin);
Button u=btn("UNLOCK");u.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(pin.getText().toString().equals("Wakwabubi.1"))starter();else toast("Wrong");}});
r.addView(u);setContentView(r);}
void pick(int d){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");
i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,d+1);}
String clean(Uri u){String s=Uri.decode(u.getLastPathSegment());
if(s.contains("/"))s=s.substring(s.lastIndexOf("/")+1);return s.replace(".mp3","");}
protected void onActivityResult(int q,int res,Intent data){super.onActivityResult(q,res,data);
if(res!=RESULT_OK||data==null)return;int d=q-1;
try{if(mp[d]!=null)mp[d].release();mp[d]=new MediaPlayer();
mp[d].setDataSource(this,data.getData());mp[d].prepare();rev[d]=null;bass[d]=null;
eq[d]=new Equalizer(0,mp[d].getAudioSessionId());eq[d].setEnabled(true);
applyEq(d);applyVol();title[d].setText((d==0?"A ♪ ":"B ♪ ")+clean(data.getData()));
}catch(Exception e){toast("Load failed");}}
void applyEq(int d){if(eq[d]==null)return;int[] band={4,2,0};
for(int i=0;i<3;i++)try{eq[d].setBandLevel((short)band[i],
(short)((eqS[d][i].getProgress()-50)*24));}catch(Exception e){}}
void applyVol(){for(int d=0;d<2;d++)if(mp[d]!=null&&volS[d]!=null){
float cf=d==0?(100-cross)/50f:cross/50f;if(cf>1)cf=1;
float v=volS[d].getProgress()/100f*cf;mp[d].setVolume(v,v);}}
void playPause(int d){if(mp[d]==null){pick(d);return;}
if(mp[d].isPlaying()){mp[d].pause();playB[d].setText("▶");}
else{mp[d].start();playB[d].setText("❚❚");}}
String fmt(int ms){int s=ms/1000;return String.format("%02d:%02d",s/60,s%60);}
void tick(){h.postDelayed(new Runnable(){public void run(){
for(int d=0;d<2;d++){bpmT[d].setText(String.format("%.1f BPM",124*(.92f+pitchVal[d]*.0016f)));
if(mp[d]!=null){time[d].setText(fmt(mp[d].getCurrentPosition())+" / "+fmt(mp[d].getDuration()));
if(mp[d].isPlaying()){jog[d].ang+=.25f;jog[d].invalidate();
if(loopMs[d]>0&&mp[d].getCurrentPosition()>loopStart[d]+loopMs[d])mp[d].seekTo(loopStart[d]);}}}
if(wave!=null)wave.invalidate();tick();}},160);}
SeekBar vSlider(int p,int c,int len){SeekBar s=slider(p,c);s.setRotation(270);
LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(dp(len),dp(34));
q.setMargins(-dp(len/2-14),0,-dp(len/2-14),0);s.setLayoutParams(q);return s;}
LinearLayout veq(final int d){LinearLayout l=colL();l.setGravity(17);
l.addView(txt((d==0?"A":"B")+" EQ",10,col[d]));LinearLayout r=row();
String[] b={"HI","MID","LOW"};
for(int i=0;i<3;i++){LinearLayout c=colL();c.setGravity(17);
eqS[d][i]=vSlider(50,col[d],60);eqS[d][i].setOnSeekBarChangeListener(
new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){applyEq(d);}
public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
c.addView(eqS[d][i]);c.addView(txt(b[i],9,Color.WHITE));r.addView(c);}
l.addView(r);return l;}
Button round(String t,int c){Button b=btn(t);GradientDrawable g=new GradientDrawable();
g.setShape(1);g.setColor(c);g.setStroke(3,Color.GRAY);b.setBackground(g);
b.setLayoutParams(new LinearLayout.LayoutParams(dp(50),dp(50)));return b;}
void toggleFx(int type,Button b){fxOn[type]=!fxOn[type];
b.setBackgroundColor(fxOn[type]?Color.rgb(0,140,70):Color.rgb(55,55,58));
for(int d=0;d<2;d++)if(mp[d]!=null)try{
if(type<2){if(rev[d]==null){rev[d]=new PresetReverb(0,mp[d].getAudioSessionId());
rev[d].setPreset((short)(type==0?PresetReverb.PRESET_LARGEHALL:PresetReverb.PRESET_MEDIUMHALL));}
rev[d].setEnabled(fxOn[type]);}
else{if(bass[d]==null){bass[d]=new BassBoost(0,mp[d].getAudioSessionId());bass[d].setStrength((short)800);}
bass[d].setEnabled(fxOn[type]);}}catch(Exception e){}
toast(b.getText()+(fxOn[type]?" ON":" OFF"));}
LinearLayout pitchCol(final int d){LinearLayout s=colL();s.setGravity(17);
s.addView(txt("PITCH",8,Color.WHITE));pitchS[d]=vSlider(50,col[d],110);
pitchS[d].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
public void onProgressChanged(SeekBar sb,int p,boolean u){pitchVal[d]=p;
if(mp[d]!=null&&mp[d].isPlaying())try{mp[d].setPlaybackParams(
mp[d].getPlaybackParams().setSpeed(.92f+p*.0016f));}catch(Exception e){}}
public void onStartTrackingTouch(SeekBar sb){}public void onStopTrackingTouch(SeekBar sb){}});
s.addView(pitchS[d]);return s;}
LinearLayout deck(final int d){String side=d==0?"A":"B";LinearLayout l=colL();l.setGravity(17);
title[d]=txt(side+"  Tap to load",13,col[d]);title[d].setSingleLine(true);
title[d].setOnClickListener(new View.OnClickListener(){public void onClick(View v){pick(d);}});
l.addView(title[d]);LinearLayout tr=row();time[d]=txt("00:00 / 00:00",11,Color.CYAN);
bpmT[d]=txt("124.0 BPM",11,Color.YELLOW);tr.addView(time[d],lp(1));tr.addView(bpmT[d],lp(1));l.addView(tr);
LinearLayout sr=row();sr.addView(txt("SAMPLER",8,Color.WHITE));
for(int i=1;i<=2;i++){final int n=d*2+i;Button b=btn("S"+n);b.setBackgroundColor(col[d]);
b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
new ToneGenerator(AudioManager.STREAM_MUSIC,90).startTone(24+n,300);}});sr.addView(b,lp(1));}
l.addView(sr);LinearLayout r=row();
if(d==0)r.addView(pitchCol(d));
jog[d]=new Jog(this,d);jog[d].setLayoutParams(new LinearLayout.LayoutParams(dp(145),dp(145)));r.addView(jog[d]);
if(d==1)r.addView(pitchCol(d));l.addView(r);
LinearLayout b=row();Button cue=round("CUE",col[d]);
cue.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(mp[d]!=null)mp[d].seekTo(0);}});b.addView(cue);
playB[d]=round("▶",Color.rgb(35,35,35));playB[d].setTextSize(18);
playB[d].setOnClickListener(new View.OnClickListener(){public void onClick(View v){playPause(d);}});
b.addView(playB[d]);String[] loops={"L4","L8","OFF"};
for(int i=0;i<3;i++){final int ms=i==0?1935:i==1?3870:0;Button lb=btn(loops[i]);
lb.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
loopMs[d]=ms;if(mp[d]!=null)loopStart[d]=mp[d].getCurrentPosition();toast("Loop "+side);}});
b.addView(lb);}l.addView(b);return l;}
void starter(){LinearLayout r=colL();r.setPadding(4,2,4,2);
wave=new Wave(this);r.addView(wave,new LinearLayout.LayoutParams(-1,dp(40)));
LinearLayout mid=row();mid.addView(deck(0),lp(1));
LinearLayout center=colL();center.setGravity(17);center.addView(txt("FX",10,Color.WHITE));
String[] fx={"ECHO","REVERB","BASS"};
for(int i=0;i<3;i++){final int k=i;final Button b=btn(fx[i]);
b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){toggleFx(k,b);}});
center.addView(b);}
Button sync=btn("SYNC");sync.setBackgroundColor(Color.rgb(0,140,70));
sync.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(mp[0]==null||mp[1]==null){toast("Load A and B");return;}
pitchVal[1]=pitchVal[0];pitchS[1].setProgress(pitchVal[0]);
mp[1].seekTo(mp[0].getCurrentPosition()%mp[1].getDuration());
if(!mp[1].isPlaying())mp[1].start();playB[1].setText("❚❚");
try{mp[1].setPlaybackParams(mp[1].getPlaybackParams().setSpeed(.92f+pitchVal[1]*.0016f));}catch(Exception e){}
toast("SYNC BPM equal");}});center.addView(sync);
LinearLayout vr=row();
for(int d=0;d<2;d++){LinearLayout c=colL();c.setGravity(17);
volS[d]=vSlider(80,col[d],100);volS[d].setOnSeekBarChangeListener(
new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){applyVol();}
public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
c.addView(volS[d]);c.addView(txt(d==0?"VOL A":"VOL B",9,col[d]));vr.addView(c);}
center.addView(vr);
SeekBar cs=slider(50,Color.WHITE);cs.setOnSeekBarChangeListener(
new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){
cross=p;applyVol();}public void onStartTrackingTouch(SeekBar s){}
public void onStopTrackingTouch(SeekBar s){}});center.addView(cs);
center.addView(txt("A ◄ ► B",10,Color.WHITE));mid.addView(center,lp(.55f));
mid.addView(deck(1),lp(1));r.addView(mid,new LinearLayout.LayoutParams(-1,0,1));
LinearLayout bot=row();bot.addView(veq(0),lp(1));
bot.addView(txt("WIZARD DJ",15,Color.GRAY),lp(1));bot.addView(veq(1),lp(1));
r.addView(bot);setContentView(r);tick();}
}
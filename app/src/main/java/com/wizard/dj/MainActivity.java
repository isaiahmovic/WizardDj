package com.wizard.dj;
import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.*;
import android.graphics.drawable.*;import android.media.*;import android.media.audiofx.*;import android.net.*;import android.os.*;import android.view.*;import android.widget.*;import java.util.*;
public class MainActivity extends Activity{
MediaPlayer[] mp=new MediaPlayer[2];Equalizer[] eq=new Equalizer[2];
TextView[] title=new TextView[2];TextView[] time=new TextView[2];Button[] playB=new Button[2];
Jog[] jog=new Jog[2];Wave wave;SeekBar[][] eqS=new SeekBar[2][3];SeekBar[] volS=new SeekBar[2];
int cross=50;int[] loopMs=new int[2];int[] loopStart=new int[2];
int[] col={Color.rgb(0,170,255),Color.RED};Handler h=new Handler();Random rnd=new Random();
int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
public void onCreate(Bundle s){super.onCreate(s);
setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);lock();}
LinearLayout colL(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(Color.rgb(28,28,30));return l;}
LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(17);return l;}
TextView txt(String t,int sz,int c){TextView v=new TextView(this);v.setText(t);v.setTextSize(sz);v.setTextColor(c);v.setGravity(17);return v;}
Button btn(String t){Button b=new Button(this);b.setText(t);b.setTextSize(11);b.setTextColor(Color.WHITE);b.setBackgroundColor(Color.rgb(55,55,58));return b;}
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
class Jog extends View{int d;float ang=0,last=0;boolean was=false;
Jog(Context c,int dd){super(c);d=dd;}
protected void onDraw(Canvas cv){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy)-3;
p.setColor(Color.rgb(12,12,12));cv.drawCircle(cx,cy,r,p);p.setStyle(Paint.Style.STROKE);
for(int i=0;i<5;i++){p.setColor(Color.rgb(70,70,70));p.setStrokeWidth(1);
cv.drawCircle(cx,cy,r-8-i*9,p);}
p.setStyle(Paint.Style.FILL);p.setColor(Color.RED);cv.drawCircle(cx,cy,r*.28f,p);
p.setColor(col[d]);p.setStrokeWidth(5);
cv.drawLine(cx,cy,cx+(float)Math.cos(ang)*r*.85f,cy+(float)Math.sin(ang)*r*.85f,p);
p.setColor(Color.WHITE);cv.drawCircle(cx,cy,4,p);}
public boolean onTouchEvent(MotionEvent e){
float a=(float)Math.atan2(e.getY()-getHeight()/2f,e.getX()-getWidth()/2f);
if(e.getAction()==MotionEvent.ACTION_DOWN){last=a;was=mp[d]!=null&&mp[d].isPlaying();}
if(e.getAction()==MotionEvent.ACTION_MOVE){float dif=a-last;
if(dif>3)dif-=6.28f;if(dif<-3)dif+=6.28f;last=a;ang+=dif;invalidate();
if(mp[d]!=null){int pos=mp[d].getCurrentPosition()+(int)(dif*900);
if(pos<0)pos=0;mp[d].seekTo(pos);if(!mp[d].isPlaying())mp[d].start();}}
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
mp[d].setDataSource(this,data.getData());mp[d].prepare();
eq[d]=new Equalizer(0,mp[d].getAudioSessionId());eq[d].setEnabled(true);
applyEq(d);applyVol();title[d].setText("♪ "+clean(data.getData()));
}catch(Exception e){toast("Load failed");}}
void applyEq(int d){if(eq[d]==null)return;int[] band={4,2,0};
for(int i=0;i<3;i++)try{eq[d].setBandLevel((short)band[i],
(short)((eqS[d][i].getProgress()-50)*24));}catch(Exception e){}}
void applyVol(){for(int d=0;d<2;d++)if(mp[d]!=null){
float cf=d==0?(100-cross)/50f:cross/50f;if(cf>1)cf=1;
float v=volS[d].getProgress()/100f*cf;mp[d].setVolume(v,v);}}
void playPause(int d){if(mp[d]==null){pick(d);return;}
if(mp[d].isPlaying()){mp[d].pause();playB[d].setText("▶");}
else{mp[d].start();playB[d].setText("❚❚");}}
String fmt(int ms){int s=ms/1000;return String.format("%02d:%02d",s/60,s%60);}
void tick(){h.postDelayed(new Runnable(){public void run(){
for(int d=0;d<2;d++)if(mp[d]!=null){
time[d].setText(fmt(mp[d].getCurrentPosition())+" / "+fmt(mp[d].getDuration()));
if(mp[d].isPlaying()){jog[d].ang+=.25f;jog[d].invalidate();
if(loopMs[d]>0&&mp[d].getCurrentPosition()>loopStart[d]+loopMs[d])
mp[d].seekTo(loopStart[d]);}}
if(wave!=null)wave.invalidate();tick();}},160);}
SeekBar vSlider(int p,int c){SeekBar s=slider(p,c);s.setRotation(270);
LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(dp(80),dp(34));
q.setMargins(-dp(22),0,-dp(22),0);s.setLayoutParams(q);return s;}
LinearLayout veq(final int d){LinearLayout l=colL();l.setGravity(17);
l.addView(txt((d==0?"A":"B")+" EQ",11,col[d]));LinearLayout r=row();
String[] b={"HI","MID","LOW"};
for(int i=0;i<3;i++){LinearLayout c=colL();c.setGravity(17);
eqS[d][i]=vSlider(50,col[d]);eqS[d][i].setOnSeekBarChangeListener(
new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){applyEq(d);}
public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
c.addView(eqS[d][i]);c.addView(txt(b[i],10,Color.WHITE));r.addView(c);}
l.addView(r);return l;}
Button round(String t,int c){Button b=btn(t);GradientDrawable g=new GradientDrawable();
g.setShape(1);g.setColor(c);g.setStroke(3,Color.GRAY);b.setBackground(g);
b.setLayoutParams(new LinearLayout.LayoutParams(dp(50),dp(50)));return b;}
LinearLayout deck(final int d){String side=d==0?"A":"B";LinearLayout l=colL();l.setGravity(17);
title[d]=txt(side+"  Tap to load",13,col[d]);title[d].setSingleLine(true);
title[d].setOnClickListener(new View.OnClickListener(){public void onClick(View v){pick(d);}});
l.addView(title[d]);time[d]=txt("00:00 / 00:00",12,Color.CYAN);l.addView(time[d]);
LinearLayout r=row();jog[d]=new Jog(this,d);
jog[d].setLayoutParams(new LinearLayout.LayoutParams(dp(122),dp(122)));r.addView(jog[d]);
LinearLayout s=colL();s.setGravity(17);s.addView(txt("PITCH",9,Color.WHITE));
SeekBar pitch=vSlider(50,col[d]);pitch.setOnSeekBarChangeListener(
new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar sb,int p,boolean u){
if(mp[d]!=null&&mp[d].isPlaying())try{mp[d].setPlaybackParams(
mp[d].getPlaybackParams().setSpeed(.92f+p*.0016f));}catch(Exception e){}}
public void onStartTrackingTouch(SeekBar sb){}public void onStopTrackingTouch(SeekBar sb){}});
s.addView(pitch);r.addView(s);l.addView(r);
LinearLayout volR=row();volR.addView(txt("VOL",10,Color.WHITE));
volS[d]=slider(80,col[d]);volS[d].setOnSeekBarChangeListener(
new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar sb,int p,boolean u){applyVol();}
public void onStartTrackingTouch(SeekBar sb){}public void onStopTrackingTouch(SeekBar sb){}});
volR.addView(volS[d],lp(1));l.addView(volR);
LinearLayout b=row();Button cue=round("CUE",col[d]);
cue.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(mp[d]!=null)mp[d].seekTo(0);}});b.addView(cue);
playB[d]=round("▶",Color.rgb(35,35,35));playB[d].setTextSize(19);
playB[d].setOnClickListener(new View.OnClickListener(){public void onClick(View v){playPause(d);}});
b.addView(playB[d]);String[] loops={"L4","L8","OFF"};
for(int i=0;i<3;i++){final int ms=i==0?2000:i==1?4000:0;Button lb=btn(loops[i]);
lb.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
loopMs[d]=ms;if(mp[d]!=null)loopStart[d]=mp[d].getCurrentPosition();toast("Loop "+side);}});
b.addView(lb);}l.addView(b);return l;}
void starter(){LinearLayout r=colL();r.setPadding(6,2,6,2);
wave=new Wave(this);r.addView(wave,new LinearLayout.LayoutParams(-1,dp(42)));
LinearLayout mid=row();mid.addView(deck(0),lp(1));
LinearLayout center=colL();center.setGravity(17);
Button fx=btn("FX");fx.setOnClickListener(new View.OnClickListener(){
public void onClick(View v){toast("FX");}});center.addView(fx);
center.addView(txt("SAMPLER",10,Color.WHITE));
LinearLayout sr=row();for(int i=1;i<=4;i++){final int n=i;Button b=btn("S"+i);
b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
new ToneGenerator(AudioManager.STREAM_MUSIC,80).startTone(24+n,250);}});
sr.addView(b,lp(1));}center.addView(sr);
center.addView(txt("MIXER",12,Color.WHITE));
SeekBar cs=slider(50,Color.WHITE);cs.setOnSeekBarChangeListener(
new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){
cross=p;applyVol();}public void onStartTrackingTouch(SeekBar s){}
public void onStopTrackingTouch(SeekBar s){}});center.addView(cs);
center.addView(txt("A ◄ ► B",11,Color.WHITE));mid.addView(center,lp(.75f));
mid.addView(deck(1),lp(1));r.addView(mid,new LinearLayout.LayoutParams(-1,0,1));
LinearLayout bot=row();bot.addView(veq(0),lp(1));
bot.addView(txt("WIZARD DJ",16,Color.GRAY),lp(1));bot.addView(veq(1),lp(1));
r.addView(bot);setContentView(r);tick();}
}
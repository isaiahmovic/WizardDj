package com.wizard.dj;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.media.*;import android.media.audiofx.*;import android.net.*;import android.os.*;import android.view.*;import android.widget.*;
public class MainActivity extends Activity{
 MediaPlayer[] p=new MediaPlayer[2];float[] pitch={1,1},vol={1,1};int[] cue={0,0};int[][] hot=new int[2][8];
 TextView[] title=new TextView[2],jog=new TextView[2],time=new TextView[2];
 WaveView[] wave=new WaveView[2];Visualizer[] vis=new Visualizer[2];Equalizer[] eqFx=new Equalizer[2];
 Button[] play=new Button[2],modeBtn=new Button[2];SeekBar[] prog=new SeekBar[2],pitchBar=new SeekBar[2];
 LinearLayout[] padsBox=new LinearLayout[2];boolean[] fxMode={false,false};
 int loading=-1;boolean fxOn=false;
 int COL(int i){return i==0?Color.rgb(0,170,255):Color.rgb(255,40,40);}
 class WaveView extends View{
  int idx;byte[] data=new byte[0];Paint paint=new Paint();
  WaveView(int i){super(MainActivity.this);idx=i;}
  void setData(byte[] d){data=d.clone();invalidate();}
  protected void onDraw(Canvas c){super.onDraw(c);paint.setColor(COL(idx));paint.setStrokeWidth(3);
   int w=getWidth(),h=getHeight(),mid=h/2;
   if(data.length==0||p[idx]==null){c.drawLine(0,mid,w,mid,paint);return;}
   for(int x=0;x<w;x+=4){int pos=x*data.length/w;int v=Math.abs(data[pos]-128);int y=v*h/128;
    c.drawLine(x,mid-y,x,mid+y,paint);}
   if(p[idx].getDuration()>0){paint.setColor(Color.WHITE);float px=w*p[idx].getCurrentPosition()/p[idx].getDuration();c.drawLine(px,0,px,h,paint);}
  }
 }
 protected void onCreate(Bundle b){super.onCreate(b);setRequestedOrientation(0);
  requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},9);
  getWindow().setFlags(1024,1024);getWindow().getDecorView().setSystemUiVisibility(5894);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.rgb(10,14,24));root.setPadding(6,6,6,6);
  TextView top=new TextView(this);top.setText("🧙 WIZARD DJ");top.setTextColor(Color.WHITE);top.setGravity(17);top.setTextSize(16);root.addView(top);
  for(int i=0;i<2;i++){wave[i]=new WaveView(i);root.addView(wave[i],new LinearLayout.LayoutParams(-1,55));}
  LinearLayout decks=new LinearLayout(this);
  decks.addView(deck(0),new LinearLayout.LayoutParams(0,-1,3));
  decks.addView(mixer(),new LinearLayout.LayoutParams(0,-1,1.2f));
  decks.addView(deck(1),new LinearLayout.LayoutParams(0,-1,3));
  root.addView(decks,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout lib=new LinearLayout(this);
  TextView lt=new TextView(this);lt.setText(" LIBRARY ");lt.setTextColor(Color.WHITE);lib.addView(lt);
  Button l1=btn("LOAD ▶ BLUE",COL(0));l1.setOnClickListener(v->load(0));lib.addView(l1);
  Button l2=btn("LOAD ▶ RED",COL(1));l2.setOnClickListener(v->load(1));lib.addView(l2);
  root.addView(lib);setContentView(root);
  new Thread(()->{while(true){try{Thread.sleep(100);}catch(Exception e){}
   runOnUiThread(()->{for(int i=0;i<2;i++)try{if(p[i]!=null){
    jog[i].setRotation(p[i].getCurrentPosition()/20f%360);
    prog[i].setMax(p[i].getDuration());prog[i].setProgress(p[i].getCurrentPosition());
    time[i].setText(fmt(p[i].getCurrentPosition())+" / "+fmt(p[i].getDuration())+"  "+(p[i].isPlaying()?"▶ PLAYING":"⏸"));
    wave[i].invalidate();
   }}catch(Exception e){}});}}).start();
 }
 void startAlive(int i){
  try{if(vis[i]!=null)vis[i].release();vis[i]=new Visualizer(p[i].getAudioSessionId());
   vis[i].setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
   vis[i].setDataCaptureListener(new Visualizer.OnDataCaptureListener(){
    public void onWaveFormDataCapture(Visualizer v,byte[] d,int r){wave[i].setData(d);}
    public void onFftDataCapture(Visualizer v,byte[] d,int r){}},Visualizer.getMaxCaptureRate()/2,true,false);
   vis[i].setEnabled(true);}catch(Exception e){Toast.makeText(this,"Allow mic permission for live wave",1).show();}
  try{eqFx[i]=new Equalizer(0,p[i].getAudioSessionId());eqFx[i].setEnabled(true);}catch(Exception e){}
 }
 void setEq(int band,int val){for(int i=0;i<2;i++)try{if(eqFx[i]!=null){
  short[] r=eqFx[i].getBandLevelRange();short lvl=(short)(r[0]+(r[1]-r[0])*val/100);
  int bands=eqFx[i].getNumberOfBands();int b=band==0?bands-1:band==1?bands/2:0;
  eqFx[i].setBandLevel((short)b,lvl);}}catch(Exception e){}}
 void load(int i){loading=i;Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("audio/*");startActivityForResult(in,1);}
 String fmt(int ms){int s=ms/1000;return s/60+":"+String.format("%02d",s%60);}
 GradientDrawable bg(int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(14);return g;}
 Button btn(String s,int c){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setBackground(bg(c));b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));return b;}
 LinearLayout deck(final int i){
  LinearLayout d=new LinearLayout(this);d.setOrientation(1);d.setPadding(8,4,8,4);d.setBackground(bg(Color.rgb(24,28,40)));
  title[i]=new TextView(this);title[i].setText((i==0?"A ♪ ":"B ♪ ")+"Tap LOAD");title[i].setTextColor(COL(i));title[i].setTextSize(13);d.addView(title[i]);
  prog[i]=new SeekBar(this);prog[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int v,boolean u){if(u&&p[i]!=null)p[i].seekTo(v);}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});d.addView(prog[i]);
  time[i]=new TextView(this);time[i].setText("0:00 / 0:00");time[i].setTextColor(Color.LTGRAY);time[i].setGravity(17);d.addView(time[i]);
  LinearLayout mid=new LinearLayout(this);mid.setGravity(17);
  jog[i]=new TextView(this);jog[i].setText("◉\nWIZARD");jog[i].setTextColor(COL(i));jog[i].setGravity(17);jog[i].setTextSize(17);
  GradientDrawable cir=new GradientDrawable();cir.setShape(1);cir.setColor(Color.rgb(35,38,52));cir.setStroke(8,COL(i));jog[i].setBackground(cir);
  jog[i].setOnTouchListener(new View.OnTouchListener(){float lastX;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==0)lastX=e.getX();
    if(e.getAction()==2&&p[i]!=null){float dx=e.getX()-lastX;lastX=e.getX();
     p[i].seekTo(Math.max(0,p[i].getCurrentPosition()+(int)dx*8));}
    return true;}});
  mid.addView(jog[i],new LinearLayout.LayoutParams(210,210));
  LinearLayout side=new LinearLayout(this);side.setOrientation(1);
  Button brake=btn("BRAKE",Color.rgb(160,0,60));brake.setOnClickListener(v->brake(i));
  modeBtn[i]=btn("HOT CUE ▼",COL(i));modeBtn[i].setOnClickListener(v->{fxMode[i]=!fxMode[i];modeBtn[i].setText(fxMode[i]?"FX ▼":"HOT CUE ▼");buildPads(i);});
  side.addView(brake);side.addView(modeBtn[i]);mid.addView(side);d.addView(mid);
  pitchBar[i]=new SeekBar(this);pitchBar[i].setMax(40);pitchBar[i].setProgress(20);
  pitchBar[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int v,boolean u){pitch[i]=.8f+v/100f;applyPitch(i);}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});d.addView(pitchBar[i]);
  padsBox[i]=new LinearLayout(this);padsBox[i].setOrientation(1);d.addView(padsBox[i]);buildPads(i);
  LinearLayout bot=new LinearLayout(this);
  Button cueB=btn("CUE",Color.rgb(255,170,0));
  cueB.setOnClickListener(v->{if(p[i]==null)return;if(p[i].isPlaying())p[i].seekTo(cue[i]);else{cue[i]=p[i].getCurrentPosition();Toast.makeText(this,"CUE set "+fmt(cue[i]),0).show();}});
  play[i]=btn("▶ PLAY",Color.rgb(0,180,80));play[i].setOnClickListener(v->toggle(i));
  Button sync=btn("SYNC",COL(i));sync.setOnClickListener(v->{pitch[i]=pitch[1-i];pitchBar[i].setProgress((int)((pitch[i]-.8f)*100));applyPitch(i);});
  bot.addView(cueB);bot.addView(play[i]);bot.addView(sync);d.addView(bot);return d;
 }
 void buildPads(final int i){
  padsBox[i].removeAllViews();
  String[] fx={"Landing","Echo Out","Reverb","Gate","Flanger","Alarm","Hydrant","Chop"};
  for(int r=0;r<2;r++){LinearLayout row=new LinearLayout(this);
   for(int c=0;c<4;c++){final int n=r*4+c;
    Button pad=btn(fxMode[i]?"FX\n"+fx[n]:"HOT\n"+(n+1),fxMode[i]?Color.rgb(52,52,64):COL(i));pad.setTextSize(10);
    pad.setOnClickListener(v->{if(fxMode[i])fx(i,n);
     else if(p[i]!=null){if(hot[i][n]==0){hot[i][n]=p[i].getCurrentPosition();Toast.makeText(this,"Hot "+(n+1)+" set",0).show();}else p[i].seekTo(hot[i][n]);}});
    pad.setOnLongClickListener(v->{hot[i][n]=0;return true;});
    row.addView(pad);}padsBox[i].addView(row);}
 }
 LinearLayout mixer(){
  LinearLayout m=new LinearLayout(this);m.setOrientation(1);m.setGravity(17);
  String[] eq={"HIGH","MID","LOW"};
  for(int k=0;k<3;k++){final int band=k;TextView l=new TextView(this);l.setText(eq[k]);l.setTextColor(Color.WHITE);l.setGravity(17);l.setTextSize(11);m.addView(l);
   SeekBar sb=new SeekBar(this);sb.setMax(100);sb.setProgress(50);
   sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar s,int v,boolean u){setEq(band,v);}
    public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});m.addView(sb);}
  TextView cf=new TextView(this);cf.setText("◀ CROSSFADER ▶");cf.setTextColor(Color.WHITE);cf.setGravity(17);cf.setTextSize(11);m.addView(cf);
  SeekBar cross=new SeekBar(this);cross.setMax(100);cross.setProgress(50);
  cross.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int v,boolean u){vol[0]=1-v/100f;vol[1]=v/100f;applyVol();}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});m.addView(cross);return m;
 }
 void toggle(int i){if(p[i]==null){Toast.makeText(this,"Load first",0).show();return;}
  if(p[i].isPlaying()){p[i].pause();play[i].setText("▶ PLAY");}
  else{p[i].start();applyPitch(i);play[i].setText("⏸ PAUSE");}}
 void applyPitch(int i){try{if(p[i]!=null&&p[i].isPlaying())setSpeed(i,pitch[i]);}catch(Exception e){}}
 void applyVol(){for(int i=0;i<2;i++)try{if(p[i]!=null)p[i].setVolume(vol[i],vol[i]);}catch(Exception e){}}
 void setSpeed(int i,float s){try{p[i].setPlaybackParams(p[i].getPlaybackParams().setSpeed(s));}catch(Exception e){}}
 void brake(int i){if(p[i]==null||!p[i].isPlaying())return;
  new Thread(()->{try{for(float s=pitch[i];s>.15f;s-=.1f){float x=s;runOnUiThread(()->setSpeed(i,x));Thread.sleep(90);}
   runOnUiThread(()->{p[i].pause();play[i].setText("▶ PLAY");});}catch(Exception e){}}).start();}
 void fx(int i,int n){
  if(n==5){new ToneGenerator(3,100).startTone(ToneGenerator.TONE_PROP_BEEP,700);return;}
  if(p[i]==null||!p[i].isPlaying())return;
  fxOn=!fxOn;if(!fxOn){applyPitch(i);applyVol();return;}
  new Thread(()->{try{while(fxOn){
   if(n==0){for(float s=.5f;s<1.4f&&fxOn;s+=.1f){float x=s;runOnUiThread(()->setSpeed(i,x));Thread.sleep(80);}fxOn=false;runOnUiThread(()->applyPitch(i));}
   else if(n==1||n==2){for(float v=vol[i];v>0&&fxOn;v-=.1f){float x=v;runOnUiThread(()->p[i].setVolume(x,x));Thread.sleep(120);}fxOn=false;runOnUiThread(()->{p[i].pause();play[i].setText("▶ PLAY");applyVol();});}
   else if(n==3||n==7){runOnUiThread(()->p[i].setVolume(0,0));Thread.sleep(150);runOnUiThread(()->applyVol());Thread.sleep(150);}
   else{runOnUiThread(()->setSpeed(i,pitch[i]*1.06f));Thread.sleep(180);runOnUiThread(()->setSpeed(i,pitch[i]*.94f));Thread.sleep(180);}
  }}catch(Exception e){}}).start();
 }
 protected void onActivityResult(int r,int res,Intent data){super.onActivityResult(r,res,data);
  if(res!=RESULT_OK||data==null||loading<0)return;Uri uri=data.getData();
  try{if(p[loading]!=null)p[loading].release();p[loading]=new MediaPlayer();
   p[loading].setDataSource(this,uri);p[loading].prepare();applyVol();cue[loading]=0;hot[loading]=new int[8];
   title[loading].setText((loading==0?"A ♪ ":"B ♪ ")+uri.getLastPathSegment());startAlive(loading);
  }catch(Exception e){Toast.makeText(this,"Load failed",1).show();}}
}
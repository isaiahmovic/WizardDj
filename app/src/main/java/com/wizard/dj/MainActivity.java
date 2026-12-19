package com.wizard.dj;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.media.*;import android.media.audiofx.*;import android.net.*;import android.os.*;import android.view.*;import android.widget.*;
public class MainActivity extends Activity{
 MediaPlayer[] p=new MediaPlayer[2];float[] pitch={1,1},chanVol={.8f,.8f},gain={1,1},level={0,0};
 float cross=.5f;int[] cue={0,0};int[][] hot=new int[2][4];
 TextView[] title=new TextView[2],jog=new TextView[2],time=new TextView[2];
 WaveView[] wave=new WaveView[2];MeterView[] meter=new MeterView[2];
 Visualizer[] vis=new Visualizer[2];Equalizer[] eqFx=new Equalizer[2];
 Button[] play=new Button[2];SeekBar[] prog=new SeekBar[2],pitchBar=new SeekBar[2];
 int loading=-1;
 int COL(int i){return i==0?Color.rgb(0,170,255):Color.rgb(255,40,40);}
 class WaveView extends View{
  int idx;byte[] data=new byte[0];Paint paint=new Paint();
  WaveView(int i){super(MainActivity.this);idx=i;}
  void setData(byte[] d){data=d.clone();float m=0;for(byte b:d)m=Math.max(m,Math.abs((b&255)-128)/128f);level[idx]=m;invalidate();}
  protected void onDraw(Canvas c){super.onDraw(c);paint.setColor(COL(idx));paint.setStrokeWidth(2);
   int w=getWidth(),h=getHeight(),mid=h/2;
   if(data.length==0||p[idx]==null){c.drawLine(0,mid,w,mid,paint);return;}
   for(int x=0;x<w;x+=4){int pos=x*data.length/w;int v=Math.abs((data[pos]&255)-128);int y=Math.max(1,v*(h/2-2)/128);
    c.drawLine(x,mid-y,x,mid+y,paint);}
   if(p[idx].getDuration()>0){paint.setColor(Color.WHITE);float px=w*p[idx].getCurrentPosition()/p[idx].getDuration();c.drawLine(px,0,px,h,paint);}
  }
 }
 class MeterView extends View{
  int idx;Paint paint=new Paint();MeterView(int i){super(MainActivity.this);idx=i;}
  protected void onDraw(Canvas c){super.onDraw(c);int h=getHeight(),w=getWidth();
   for(int s=0;s<10;s++){float t=s/10f;paint.setColor(level[idx]>t?(s>7?Color.RED:s>5?Color.YELLOW:Color.GREEN):Color.rgb(40,40,40));
    int y=h-(s+1)*h/10;c.drawRect(2,y+2,w-2,y+h/10-2,paint);}}
 }
 class KnobView extends View{
  int idx,band,val=50;String label;Paint paint=new Paint();float lastY;
  KnobView(int i,int b,String l){super(MainActivity.this);idx=i;band=b;label=l;
   setOnTouchListener((v,e)->{if(e.getAction()==0)lastY=e.getY();
    if(e.getAction()==2){val=Math.max(0,Math.min(100,val+(int)(lastY-e.getY())));lastY=e.getY();invalidate();
     if(band==0){gain[idx]=val/50f;applyVol();}else if(band<4)setEq(idx,band-1,val);}
    return true;});}
  protected void onDraw(Canvas c){super.onDraw(c);int w=getWidth(),h=getHeight(),r=Math.min(w,h-14)/2-3,cx=w/2,cy=r+3;
   paint.setColor(Color.rgb(45,48,60));c.drawCircle(cx,cy,r,paint);
   paint.setColor(COL(idx));paint.setStrokeWidth(3);paint.setStyle(Paint.Style.STROKE);
   c.drawArc(cx-r,cy-r,cx+r,cy+r,135,val*2.7f,false,paint);paint.setStyle(Paint.Style.FILL);
   double a=Math.toRadians(135+val*2.7);c.drawLine(cx,cy,cx+(float)Math.cos(a)*r,cy+(float)Math.sin(a)*r,paint);
   paint.setColor(Color.WHITE);paint.setTextSize(10);paint.setTextAlign(Paint.Align.CENTER);c.drawText(label,cx,h-2,paint);}
 }
 class FaderView extends View{
  int idx,val=80;Paint paint=new Paint();
  FaderView(int i){super(MainActivity.this);idx=i;
   setOnTouchListener((v,e)->{val=Math.max(0,Math.min(100,100-(int)(e.getY()*100/getHeight())));
    chanVol[idx]=val/100f;applyVol();invalidate();return true;});}
  protected void onDraw(Canvas c){super.onDraw(c);int w=getWidth(),h=getHeight(),cx=w/2;
   paint.setColor(Color.DKGRAY);paint.setStrokeWidth(4);c.drawLine(cx,5,cx,h-5,paint);
   int y=h-val*h/100;paint.setColor(COL(idx));c.drawRect(cx-16,y-7,cx+16,y+7,paint);
   paint.setColor(Color.WHITE);c.drawRect(cx-16,y-1,cx+16,y+1,paint);}
 }
 protected void onCreate(Bundle b){super.onCreate(b);setRequestedOrientation(0);
  requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},9);
  getWindow().setFlags(1024,1024);getWindow().getDecorView().setSystemUiVisibility(5894);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.rgb(8,10,16));root.setPadding(6,4,6,4);
  TextView top=new TextView(this);top.setText("🧙 WIZARD DJ");top.setTextColor(Color.CYAN);top.setGravity(17);top.setTextSize(16);root.addView(top);
  for(int i=0;i<2;i++){wave[i]=new WaveView(i);root.addView(wave[i],new LinearLayout.LayoutParams(-1,42));}
  LinearLayout decks=new LinearLayout(this);
  decks.addView(deck(0),new LinearLayout.LayoutParams(0,-1,3));
  decks.addView(mixer(),new LinearLayout.LayoutParams(0,-1,1.6f));
  decks.addView(deck(1),new LinearLayout.LayoutParams(0,-1,3));
  root.addView(decks,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout lib=new LinearLayout(this);
  TextView lt=new TextView(this);lt.setText(" LIBRARY ");lt.setTextColor(Color.WHITE);lib.addView(lt);
  Button l1=btn("LOAD ▶ BLUE",COL(0));l1.setOnClickListener(v->load(0));lib.addView(l1);
  Button l2=btn("LOAD ▶ RED",COL(1));l2.setOnClickListener(v->load(1));lib.addView(l2);
  root.addView(lib);setContentView(root);
  new Thread(()->{while(true){try{Thread.sleep(80);}catch(Exception e){}
   runOnUiThread(()->{for(int i=0;i<2;i++){level[i]*=.82f;meter[i].invalidate();try{if(p[i]!=null){
    jog[i].setRotation(p[i].getCurrentPosition()/20f%360);
    prog[i].setMax(p[i].getDuration());prog[i].setProgress(p[i].getCurrentPosition());
    time[i].setText(fmt(p[i].getCurrentPosition())+" / "+fmt(p[i].getDuration())+" "+(p[i].isPlaying()?"▶":"⏸"));
    wave[i].invalidate();}}catch(Exception e){}}});}}).start();
 }
 void startAlive(int i){
  try{if(vis[i]!=null)vis[i].release();vis[i]=new Visualizer(p[i].getAudioSessionId());
   vis[i].setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
   vis[i].setDataCaptureListener(new Visualizer.OnDataCaptureListener(){
    public void onWaveFormDataCapture(Visualizer v,byte[] d,int r){wave[i].setData(d);}
    public void onFftDataCapture(Visualizer v,byte[] d,int r){}},Visualizer.getMaxCaptureRate()/2,true,false);
   vis[i].setEnabled(true);}catch(Exception e){}
  try{eqFx[i]=new Equalizer(0,p[i].getAudioSessionId());eqFx[i].setEnabled(true);}catch(Exception e){}
 }
 void setEq(int i,int band,int val){try{if(eqFx[i]!=null){
  short[] r=eqFx[i].getBandLevelRange();short lvl=(short)(r[0]+(r[1]-r[0])*val/100);
  int bands=eqFx[i].getNumberOfBands();int b=band==0?bands-1:band==1?bands/2:0;
  eqFx[i].setBandLevel((short)b,lvl);}}catch(Exception e){}}
 void load(int i){loading=i;Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("audio/*");startActivityForResult(in,1);}
 String fmt(int ms){int s=ms/1000;return s/60+":"+String.format("%02d",s%60);}
 GradientDrawable bg(int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(12);return g;}
 Button btn(String s,int c){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setBackground(bg(c));b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));return b;}
 LinearLayout deck(final int i){
  LinearLayout d=new LinearLayout(this);d.setOrientation(1);d.setPadding(8,4,8,4);d.setBackground(bg(Color.rgb(20,22,32)));
  title[i]=new TextView(this);title[i].setText((i==0?"A ♪ ":"B ♪ ")+"Tap LOAD");title[i].setTextColor(COL(i));title[i].setTextSize(13);d.addView(title[i]);
  prog[i]=new SeekBar(this);prog[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int v,boolean u){if(u&&p[i]!=null)p[i].seekTo(v);}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});d.addView(prog[i]);
  time[i]=new TextView(this);time[i].setText("0:00 / 0:00");time[i].setTextColor(Color.LTGRAY);time[i].setGravity(17);d.addView(time[i]);
  LinearLayout mid=new LinearLayout(this);mid.setGravity(17);
  jog[i]=new TextView(this);jog[i].setText("◉\nWIZARD");jog[i].setTextColor(COL(i));jog[i].setGravity(17);jog[i].setTextSize(17);
  GradientDrawable cir=new GradientDrawable();cir.setShape(1);cir.setColor(Color.rgb(30,32,44));cir.setStroke(8,COL(i));jog[i].setBackground(cir);
  jog[i].setOnTouchListener(new View.OnTouchListener(){float lastX;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==0)lastX=e.getX();
    if(e.getAction()==2&&p[i]!=null){float dx=e.getX()-lastX;lastX=e.getX();
     p[i].seekTo(Math.max(0,p[i].getCurrentPosition()+(int)dx*8));}
    return true;}});
  mid.addView(jog[i],new LinearLayout.LayoutParams(210,210));d.addView(mid);
  TextView pl=new TextView(this);pl.setText("TEMPO -20%  0  +20%");pl.setTextColor(Color.LTGRAY);pl.setGravity(17);pl.setTextSize(10);d.addView(pl);
  pitchBar[i]=new SeekBar(this);pitchBar[i].setMax(40);pitchBar[i].setProgress(20);
  pitchBar[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int v,boolean u){pitch[i]=.8f+v/100f;applyPitch(i);}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});d.addView(pitchBar[i]);
  LinearLayout pads=new LinearLayout(this);
  String[] pn={"A","B","C","D"};
  for(int n=0;n<4;n++){final int k=n;Button pad=btn(pn[n],COL(i));
   pad.setOnClickListener(v->{if(p[i]!=null){if(hot[i][k]==0){hot[i][k]=p[i].getCurrentPosition();Toast.makeText(this,"
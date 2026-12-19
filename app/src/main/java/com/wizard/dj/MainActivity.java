package com.wizard.dj;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.media.audiofx.Equalizer;
import android.media.audiofx.Visualizer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.InputType;
import android.view.MotionEvent;
import android.view.View;
import android.view.Gravity;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
 MediaPlayer[] p=new MediaPlayer[2];float[] pitch={1,1},vol={1,1},deckLevel={.8f,.8f},meterLevel={0,0};
 int[] cue={0,0};int[][] hot=new int[2][8],eqValues={{50,50,50},{50,50,50}};
 boolean[][] hotSet=new boolean[2][8];
 TextView[] title=new TextView[2],jog=new TextView[2],time=new TextView[2];
 WaveView[] wave=new WaveView[2];LevelMeter[] meterViews=new LevelMeter[2];Visualizer[] vis=new Visualizer[2];Equalizer[] eqFx=new Equalizer[2];
 Button[] play=new Button[2],modeBtn=new Button[2];SeekBar[] prog=new SeekBar[2],pitchBar=new SeekBar[2];
 LinearLayout[] padsBox=new LinearLayout[2];boolean[] fxMode={false,false};
 int loading=-1;boolean fxOn=false;float crossfade=.5f;
 private final AtomicBoolean isAlive = new AtomicBoolean(true);
 private static final int REQUEST_AUDIO = 1;
 private static final int REQUEST_WALLPAPER = 2;
 private static final int REQUEST_VISUALIZER_PERMISSION = 3;
 private static final int REQUEST_RECORD_PERMISSION = 4;
 private static final int REQUEST_MEDIA_PROJECTION = 5;
 private static final String WALLPAPER_URI = "wallpaper_uri";
 private ImageView wallpaper;
 private Button recordButton;
 private TextView recordStatus;
 private MediaProjectionManager projectionManager;
 private MediaProjection mediaProjection;
 private AudioRecord audioRecord;
 private Mp3Encoder mp3Encoder;
 private FileOutputStream recordingOutput;
 private ParcelFileDescriptor recordingFile;
 private volatile boolean recording;
 private Uri recordingUri;
 private String recordingName;
 private long recordingStartedAt;
 private boolean visualizerPermissionAsked;
 private boolean projectionReceiverRegistered;
 private TextView unlockError;
 private int pendingPlayDeck=-1;
 private final Animation recordBlink=new AlphaAnimation(1f,.3f);
 private Intent pendingProjectionData;
 private int pendingProjectionResult;
 private final BroadcastReceiver projectionServiceReceiver=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent intent){
   if(pendingProjectionData!=null){
    Intent projectionData=pendingProjectionData;
    pendingProjectionData=null;
    startRecording(pendingProjectionResult,projectionData);
   }
  }
 };
 private static final String ACCESS_PREFS="wizarddj_access";
 private static final String PREF_DEVICE_ID="device_id";
 private static final String PREF_UNLOCKED="unlocked";
 private static final String DEVICE_ID_PATTERN="WDJ-[0-9A-F]{4}-[0-9A-F]{4}";
 int COL(int i){return i==0?Color.rgb(0,170,255):Color.rgb(255,40,40);}
 class WaveView extends View{
  int idx;byte[] data=new byte[0];Paint paint=new Paint();
  WaveView(int i){super(MainActivity.this);idx=i;}
  void setData(byte[] d){byte[] copy=d.clone();post(()->{data=copy;invalidate();});}
  protected void onDraw(Canvas c){super.onDraw(c);paint.setColor(COL(idx));paint.setStrokeWidth(3);
   int w=getWidth(),h=getHeight(),mid=h/2;
   if(data.length==0||p[idx]==null||!isPlaying(idx)){c.drawLine(0,mid,w,mid,paint);return;}
   for(int x=0;x<w;x+=4){int pos=x*data.length/w;int v=Math.abs((data[pos]&0xFF)-128);int y=v*h/128;
    c.drawLine(x,mid-y,x,mid+y,paint);}
   if(p[idx].getDuration()>0){paint.setColor(Color.WHITE);float px=w*p[idx].getCurrentPosition()/p[idx].getDuration();c.drawLine(px,0,px,h,paint);}
  }
 }
 interface ValueChange{void onChange(int value);}
 class KnobView extends View{
  private final Paint knobPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final int color;
  private final ValueChange listener;
  private int value=50;
  private float lastY;
  KnobView(int color,ValueChange listener){super(MainActivity.this);this.color=color;this.listener=listener;setContentDescription("EQ control");}
  @Override protected void onDraw(Canvas canvas){
   float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(getWidth(),getHeight())*.34f;
   knobPaint.setColor(Color.rgb(38,42,52));canvas.drawCircle(cx,cy,r,knobPaint);
   knobPaint.setStyle(Paint.Style.STROKE);knobPaint.setStrokeWidth(3);knobPaint.setColor(color);canvas.drawCircle(cx,cy,r,knobPaint);
   double angle=Math.toRadians(135+value*2.7);
   knobPaint.setStyle(Paint.Style.FILL);knobPaint.setStrokeWidth(3);
   canvas.drawLine(cx,cy,(float)(cx+Math.cos(angle)*r*.75),(float)(cy+Math.sin(angle)*r*.75),knobPaint);
  }
  @Override public boolean onTouchEvent(MotionEvent event){
   if(event.getAction()==MotionEvent.ACTION_DOWN){lastY=event.getY();return true;}
   if(event.getAction()==MotionEvent.ACTION_MOVE){
    int next=Math.max(0,Math.min(100,value+Math.round((lastY-event.getY())*1.5f)));
    lastY=event.getY();
    if(next!=value){value=next;listener.onChange(value);invalidate();}
    return true;
   }
   return event.getAction()==MotionEvent.ACTION_UP;
  }
 }
 class FaderView extends View{
  private final Paint faderPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final int color;
  private final ValueChange listener;
  private int value=80;
  FaderView(int color,ValueChange listener){super(MainActivity.this);this.color=color;this.listener=listener;}
  @Override protected void onDraw(Canvas canvas){
   float cx=getWidth()/2f,top=12,bottom=getHeight()-12;
   faderPaint.setColor(Color.rgb(70,74,84));faderPaint.setStrokeWidth(5);canvas.drawLine(cx,top,cx,bottom,faderPaint);
   float y=bottom-(bottom-top)*value/100f;
   faderPaint.setColor(color);canvas.drawRoundRect(cx-13,y-8,cx+13,y+8,4,4,faderPaint);
  }
  @Override public boolean onTouchEvent(MotionEvent event){
   if(event.getAction()!=MotionEvent.ACTION_DOWN&&event.getAction()!=MotionEvent.ACTION_MOVE)return true;
   int next=Math.max(0,Math.min(100,Math.round((1-event.getY()/Math.max(1,getHeight()))*100)));
   if(next!=value){value=next;listener.onChange(value);invalidate();}
   return true;
  }
 }
 class LevelMeter extends View{
  private final Paint meterPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private float level;
  LevelMeter(){super(MainActivity.this);}
  void setLevel(float value){level=Math.max(0,Math.min(1,value));postInvalidate();}
  @Override protected void onDraw(Canvas canvas){
   int segments=12;float gap=2,segmentHeight=(getHeight()-gap*(segments-1))/(float)segments;
   for(int i=0;i<segments;i++){
    float top=getHeight()-(i+1)*segmentHeight-i*gap;
    meterPaint.setColor(i/((float)segments)<level?(i>9?Color.RED:i>7?Color.YELLOW:Color.rgb(40,210,120)):Color.rgb(42,46,54));
    canvas.drawRect(1,top,getWidth()-1,top+segmentHeight,meterPaint);
   }
  }
 }
 protected void onCreate(Bundle b){super.onCreate(b);setRequestedOrientation(0);
  getWindow().setFlags(1024,1024);getWindow().getDecorView().setSystemUiVisibility(5894);
  if(!getSharedPreferences(ACCESS_PREFS,MODE_PRIVATE).getBoolean(PREF_UNLOCKED,false)){
   showLockedScreen();return;
  }
  showMixerScreen();
 }
 void showLockedScreen(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);
  root.setPadding(28,20,28,20);root.setBackgroundColor(Color.rgb(10,14,24));
  TextView logo=new TextView(this);logo.setText("WIZARD DJ");logo.setTextColor(Color.CYAN);logo.setTextSize(28);
  logo.setGravity(Gravity.CENTER);logo.setOnLongClickListener(v->{askForOwnerPassword();return true;});
  root.addView(logo,new LinearLayout.LayoutParams(-1,72));
  TextView heading=new TextView(this);heading.setText("DEVICE UNLOCK");heading.setTextColor(Color.WHITE);
  heading.setGravity(Gravity.CENTER);heading.setTextSize(18);root.addView(heading);
  TextView idLabel=new TextView(this);idLabel.setText("Your Device ID");idLabel.setTextColor(Color.LTGRAY);
  idLabel.setGravity(Gravity.CENTER);idLabel.setPadding(0,20,0,4);root.addView(idLabel);
  TextView idValue=new TextView(this);idValue.setText(getStableDeviceId());idValue.setTextColor(Color.CYAN);
  idValue.setTextSize(20);idValue.setGravity(Gravity.CENTER);root.addView(idValue);
  Button copy=btn("COPY DEVICE ID",Color.rgb(48,54,70));copy.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
  copy.setOnClickListener(v->{ClipboardManager clipboard=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
   clipboard.setPrimaryClip(ClipData.newPlainText("WizardDj Device ID",idValue.getText()));Toast.makeText(this,"Device ID copied",Toast.LENGTH_SHORT).show();});
  root.addView(copy);
  EditText codeInput=new EditText(this);codeInput.setSingleLine(true);codeInput.setHint("XXXX-XXXX");
  codeInput.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
  codeInput.setGravity(Gravity.CENTER);root.addView(codeInput,new LinearLayout.LayoutParams(-1,-2));
  unlockError=new TextView(this);unlockError.setTextColor(Color.RED);unlockError.setGravity(Gravity.CENTER);
  root.addView(unlockError,new LinearLayout.LayoutParams(-1,-2));
  Button unlock=btn("UNLOCK",Color.rgb(0,145,220));unlock.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
  unlock.setOnClickListener(v->{
   try{
    String expected=generateUnlockCode(idValue.getText().toString());
    String entered=codeInput.getText().toString().trim().toUpperCase(Locale.ROOT);
    if(MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),entered.getBytes(StandardCharsets.US_ASCII))){
     getSharedPreferences(ACCESS_PREFS,MODE_PRIVATE).edit().putBoolean(PREF_UNLOCKED,true).apply();
     showMixerScreen();
    }else unlockError.setText("Incorrect unlock code. Check it and try again.");
   }catch(Exception e){unlockError.setText("Unlock verification is unavailable.");}
  });
  root.addView(unlock,new LinearLayout.LayoutParams(-1,-2));
  TextView contact=new TextView(this);
  contact.setText("Need an unlock code? Contact WizardDj support on WhatsApp and send your Device ID.");
  contact.setTextColor(Color.LTGRAY);contact.setGravity(Gravity.CENTER);contact.setPadding(0,24,0,0);
  root.addView(contact,new LinearLayout.LayoutParams(-1,-2));
  setContentView(root);
 }
 void askForOwnerPassword(){
  EditText password=new EditText(this);password.setSingleLine(true);
  password.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
  new AlertDialog.Builder(this).setTitle("Owner access").setView(password)
   .setNegativeButton("Cancel",null).setPositiveButton("Continue",(dialog,which)->{
    if(BuildConfig.OWNER_MASTER_PASSWORD.equals(password.getText().toString()))showOwnerGenerator();
    else Toast.makeText(this,"Incorrect password",Toast.LENGTH_SHORT).show();
   }).show();
 }
 void showOwnerGenerator(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(24,18,24,18);
  root.setBackgroundColor(Color.rgb(10,14,24));
  TextView heading=new TextView(this);heading.setText("OWNER CODE GENERATOR");heading.setTextColor(Color.CYAN);
  heading.setTextSize(20);heading.setGravity(Gravity.CENTER);root.addView(heading);
  EditText customerId=new EditText(this);customerId.setSingleLine(true);customerId.setHint("WDJ-XXXX-XXXX");
  customerId.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
  root.addView(customerId,new LinearLayout.LayoutParams(-1,-2));
  TextView output=new TextView(this);output.setTextColor(Color.WHITE);output.setTextSize(22);output.setGravity(Gravity.CENTER);
  root.addView(output,new LinearLayout.LayoutParams(-1,64));
  Button generate=btn("GENERATE CODE",Color.rgb(0,145,220));generate.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
  generate.setOnClickListener(v->{
   try{output.setText(generateUnlockCode(customerId.getText().toString()));}
   catch(IllegalArgumentException e){output.setText("Enter a valid WDJ-XXXX-XXXX ID");}
   catch(Exception e){output.setText("Code generation is unavailable");}
  });
  root.addView(generate,new LinearLayout.LayoutParams(-1,-2));
  Button back=btn("BACK",Color.rgb(48,54,70));back.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
  back.setOnClickListener(v->showLockedScreen());root.addView(back,new LinearLayout.LayoutParams(-1,-2));
  setContentView(root);
 }
 String getStableDeviceId(){
  android.content.SharedPreferences prefs=getSharedPreferences(ACCESS_PREFS,MODE_PRIVATE);
  String existing=prefs.getString(PREF_DEVICE_ID,null);if(existing!=null)return existing;
  String androidId=Settings.Secure.getString(getContentResolver(),Settings.Secure.ANDROID_ID);
  if(androidId==null||androidId.isEmpty())androidId=java.util.UUID.randomUUID().toString();
  try{
   byte[] digest=MessageDigest.getInstance("SHA-256")
    .digest(("com.wizard.dj:"+androidId).getBytes(StandardCharsets.UTF_8));
   String hex=toHex(digest);
   String deviceId="WDJ-"+hex.substring(0,4)+"-"+hex.substring(4,8);
   prefs.edit().putString(PREF_DEVICE_ID,deviceId).apply();return deviceId;
  }catch(NoSuchAlgorithmException e){throw new IllegalStateException("SHA-256 is unavailable",e);}
 }
 String generateUnlockCode(String deviceId)throws Exception{
  String normalized=deviceId.trim().toUpperCase(Locale.ROOT);
  if(!normalized.matches(DEVICE_ID_PATTERN))throw new IllegalArgumentException("Invalid device ID");
  byte[] key=hexToBytes(BuildConfig.UNLOCK_HMAC_SECRET);
  Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key,"HmacSHA256"));
  byte[] digest=mac.doFinal(normalized.getBytes(StandardCharsets.UTF_8));
  String hex=toHex(digest);
  return hex.substring(0,4)+"-"+hex.substring(4,8);
 }
 byte[] hexToBytes(String hex){
  if(hex==null||hex.length()!=64||!hex.matches("[0-9a-fA-F]{64}"))throw new IllegalStateException("Invalid app unlock key");
  byte[] bytes=new byte[hex.length()/2];
  for(int i=0;i<bytes.length;i++)bytes[i]=(byte)Integer.parseInt(hex.substring(i*2,i*2+2),16);
  return bytes;
 }
 String toHex(byte[] bytes){
  StringBuilder out=new StringBuilder(bytes.length*2);
  for(byte value:bytes)out.append(String.format(Locale.US,"%02X",value&0xFF));
  return out.toString();
 }
 protected void showMixerScreen(){
  FrameLayout screen=new FrameLayout(this);
  wallpaper=new ImageView(this);wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
  screen.addView(wallpaper,new FrameLayout.LayoutParams(-1,-1));
  View shade=new View(this);shade.setBackground(new ColorDrawable(0xB3000000));
  screen.addView(shade,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(6,6,6,6);
  screen.addView(root,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView top=new TextView(this);top.setText("WIZARD DJ  |  TWO-DECK MIXER");top.setTextColor(Color.WHITE);top.setTextSize(16);
  header.addView(top,new LinearLayout.LayoutParams(0,-2,1));
  recordStatus=new TextView(this);recordStatus.setText("● READY");recordStatus.setTextColor(Color.LTGRAY);recordStatus.setGravity(Gravity.CENTER);
  header.addView(recordStatus,new LinearLayout.LayoutParams(-2,-2));
  root.addView(header,new LinearLayout.LayoutParams(-1,42));
  LinearLayout waveRow=new LinearLayout(this);waveRow.setBackgroundColor(Color.rgb(13,16,22));
  for(int i=0;i<2;i++){wave[i]=new WaveView(i);waveRow.addView(wave[i],new LinearLayout.LayoutParams(0,54,1));}
  root.addView(waveRow,new LinearLayout.LayoutParams(-1,54));
  LinearLayout decks=new LinearLayout(this);
  decks.addView(deck(0),new LinearLayout.LayoutParams(0,-1,3.4f));
  decks.addView(mixer(),new LinearLayout.LayoutParams(0,-1,1.8f));
  decks.addView(deck(1),new LinearLayout.LayoutParams(0,-1,3.4f));
  root.addView(decks,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout lib=new LinearLayout(this);
  lib.setGravity(Gravity.CENTER_VERTICAL);lib.setBackgroundColor(Color.rgb(17,20,28));
  TextView lt=new TextView(this);lt.setText(" LOCAL LIBRARY ");lt.setTextColor(Color.WHITE);lib.addView(lt);
  Button photo=btn("SET PHOTO",Color.rgb(65,65,85));
  photo.setOnClickListener(v->chooseWallpaper());lib.addView(photo);
  recordButton=btn("REC",Color.rgb(170,35,45));
  recordButton.setOnClickListener(v->toggleRecording());lib.addView(recordButton);
  Button l1=btn("LOAD A",COL(0));l1.setOnClickListener(v->load(0));lib.addView(l1);
  Button l2=btn("LOAD B",COL(1));l2.setOnClickListener(v->load(1));lib.addView(l2);
  root.addView(lib);setContentView(screen);
  recordBlink.setDuration(500);recordBlink.setRepeatMode(Animation.REVERSE);recordBlink.setRepeatCount(Animation.INFINITE);
  IntentFilter projectionFilter=new IntentFilter(MixCaptureService.ACTION_READY);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(projectionServiceReceiver,projectionFilter,Context.RECEIVER_NOT_EXPORTED);
  else registerReceiver(projectionServiceReceiver,projectionFilter,"com.wizard.dj.INTERNAL_BROADCAST",null);
  projectionReceiverRegistered=true;
  String savedWallpaper=getPreferences(MODE_PRIVATE).getString(WALLPAPER_URI,null);
  if(savedWallpaper!=null)try{wallpaper.setImageURI(Uri.parse(savedWallpaper));}catch(RuntimeException e){
   getPreferences(MODE_PRIVATE).edit().remove(WALLPAPER_URI).apply();
  }
  new Thread(() -> {
   while (isAlive.get()) {
    try {
     Thread.sleep(100);
    } catch (InterruptedException e) {
     break;
    }
    runOnUiThread(() -> {
     for (int i = 0; i < 2; i++) {
      try {
       if (p[i] != null) {
        jog[i].setRotation(p[i].getCurrentPosition()/20f%360);
        prog[i].setMax(p[i].getDuration());
        prog[i].setProgress(p[i].getCurrentPosition());
        time[i].setText(fmt(p[i].getCurrentPosition())+" / "+fmt(p[i].getDuration())+"  "+(p[i].isPlaying()?"▶ PLAYING":"⏸"));
         meterViews[i].setLevel(isPlaying(i)?meterLevel[i]:0);
        wave[i].invalidate();
       }
      } catch (IllegalStateException ignored) {
      }
     }
     if(recording)recordStatus.setText("● REC  "+timeFmt(System.currentTimeMillis()-recordingStartedAt));
    });
   }
  }).start();
 }
 void startAlive(int i){
  if(p[i]==null)return;
  if(Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){
   try{if(vis[i]!=null)vis[i].release();vis[i]=new Visualizer(p[i].getAudioSessionId());
    vis[i].setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
    vis[i].setDataCaptureListener(new Visualizer.OnDataCaptureListener(){
     public void onWaveFormDataCapture(Visualizer v,byte[] d,int r){
      wave[i].setData(d);
      double sum=0;for(byte sample:d){double centered=(sample&0xFF)-128;sum+=centered*centered;}
      meterLevel[i]=(float)Math.sqrt(sum/Math.max(1,d.length))/128f;
      meterViews[i].setLevel(meterLevel[i]);
     }
     public void onFftDataCapture(Visualizer v,byte[] d,int r){}},Visualizer.getMaxCaptureRate()/2,true,false);
    vis[i].setEnabled(true);}catch(Exception e){Toast.makeText(this,"Live waveform unavailable",Toast.LENGTH_SHORT).show();}
  }
  try{
   if(eqFx[i]!=null)eqFx[i].release();eqFx[i]=new Equalizer(0,p[i].getAudioSessionId());eqFx[i].setEnabled(true);
   for(int band=0;band<3;band++)setEq(i,band,eqValues[i][band]);
  }catch(Exception e){}
 }
 void setEq(int deck,int band,int val){eqValues[deck][band]=Math.max(0,Math.min(100,val));try{if(eqFx[deck]!=null){
  short[] r=eqFx[deck].getBandLevelRange();short lvl=(short)(r[0]+(r[1]-r[0])*eqValues[deck][band]/100);
  int bands=eqFx[deck].getNumberOfBands();int b=band==0?bands-1:band==1?bands/2:0;
  eqFx[deck].setBandLevel((short)b,lvl);}}catch(Exception e){}}
 void load(int i){
  loading=i;
  if(!hasRecordAudioPermission()&&!visualizerPermissionAsked){
   visualizerPermissionAsked=true;
   requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},REQUEST_VISUALIZER_PERMISSION);
  }else openAudioPicker();
 }
 boolean hasRecordAudioPermission(){
  return Build.VERSION.SDK_INT<23||checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
 }
 void openAudioPicker(){
  Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("audio/*");startActivityForResult(in,REQUEST_AUDIO);
 }
 void chooseWallpaper(){
  Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("image/*");
  in.addCategory(Intent.CATEGORY_OPENABLE);in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
  startActivityForResult(in,REQUEST_WALLPAPER);
 }
 void toggleRecording(){
  if(recording){stopRecording();return;}
  if(Build.VERSION.SDK_INT<29){Toast.makeText(this,"Mix recording requires Android 10 or later",Toast.LENGTH_LONG).show();return;}
  if(!hasRecordAudioPermission()){
   requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},REQUEST_RECORD_PERMISSION);
   return;
  }
  requestProjectionPermission();
 }
 void requestProjectionPermission(){
  projectionManager=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
  startActivityForResult(projectionManager.createScreenCaptureIntent(),REQUEST_MEDIA_PROJECTION);
 }
 void startRecording(int resultCode,Intent data){
  try{
   mediaProjection=projectionManager.getMediaProjection(resultCode,data);
   android.media.AudioPlaybackCaptureConfiguration captureConfig=
    new android.media.AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
     .addMatchingUsage(AudioAttributes.USAGE_MEDIA).build();
   int sampleRate=44100;
   int channelMask=AudioFormat.CHANNEL_IN_STEREO;
   int bufferSize=AudioRecord.getMinBufferSize(sampleRate,channelMask,AudioFormat.ENCODING_PCM_16BIT);
   if(bufferSize<=0)throw new IOException("Audio capture is not supported on this device");
   audioRecord=new AudioRecord.Builder()
    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
     .setSampleRate(sampleRate).setChannelMask(channelMask).build())
    .setBufferSizeInBytes(bufferSize*2).setAudioPlaybackCaptureConfig(captureConfig).build();
   if(audioRecord.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Could not initialize mix recorder");
   mp3Encoder=new Mp3Encoder(sampleRate,2,128);
   recordingName="WizardDJ-"+new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date())+".mp3";
   ContentValues values=new ContentValues();
   values.put(MediaStore.Audio.Media.DISPLAY_NAME,recordingName);
   values.put(MediaStore.Audio.Media.MIME_TYPE,"audio/mpeg");
   values.put(MediaStore.Audio.Media.RELATIVE_PATH,Environment.DIRECTORY_MUSIC+"/WizardDJ");
   values.put(MediaStore.Audio.Media.IS_PENDING,1);
   recordingUri=getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,values);
   if(recordingUri==null)throw new IOException("Could not create the recording in Music/WizardDJ");
   recordingFile=getContentResolver().openFileDescriptor(recordingUri,"w");
   if(recordingFile==null)throw new IOException("Could not open the recording file");
   recordingOutput=new FileOutputStream(recordingFile.getFileDescriptor());
   audioRecord.startRecording();
   recording=true;
   recordingStartedAt=System.currentTimeMillis();
   mediaProjection.registerCallback(new MediaProjection.Callback(){
    @Override public void onStop(){runOnUiThread(()->{if(recording)stopRecording();});}
   },new Handler(Looper.getMainLooper()));
   recordButton.setEnabled(true);recordButton.setText("■ STOP");
   recordStatus.setTextColor(Color.RED);recordStatus.startAnimation(recordBlink);
   AudioRecord recorder=audioRecord;Mp3Encoder encoder=mp3Encoder;
   MediaProjection projection=mediaProjection;Uri destination=recordingUri;
   ParcelFileDescriptor file=recordingFile;FileOutputStream output=recordingOutput;
   Thread worker=new Thread(()->recordMix(recorder,encoder,projection,file,output,destination,sampleRate),"WizardDj-Mp3Recorder");
   worker.start();
  }catch(Exception e){
   android.util.Log.e("WizardDj","Could not start MP3 mix recording",e);
   finishMp3Recording(mp3Encoder,audioRecord,mediaProjection,recordingFile,recordingOutput,recordingUri,false);
  }
 }
 void stopRecording(){
  recording=false;
  recordButton.setEnabled(false);recordButton.setText("SAVING…");
  recordStatus.clearAnimation();recordStatus.setTextColor(Color.LTGRAY);recordStatus.setText("● SAVING");
  try{if(audioRecord!=null&&audioRecord.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)audioRecord.stop();}
  catch(IllegalStateException e){Toast.makeText(this,"Could not stop the recorder cleanly",Toast.LENGTH_LONG).show();}
 }
 void recordMix(AudioRecord recorder,Mp3Encoder encoder,MediaProjection projection,ParcelFileDescriptor file,
                FileOutputStream output,Uri destination,int sampleRate){
  boolean saved=false;boolean wroteMp3Data=false;
  try{
   short[] pcm=new short[8192];
   byte[] mp3=new byte[pcm.length*5/4+7200];
   while(recording){
    int count=recorder.read(pcm,0,pcm.length,AudioRecord.READ_BLOCKING);
    if(count<0){
     if(recording)throw new IOException("Internal audio capture stopped ("+count+")");
     break;
    }
    count-=count%2;
    if(count==0)continue;
    int encoded=encoder.encode(pcm,count/2,mp3);
    if(encoded<0)throw new IOException("LAME failed to encode the internal mix ("+encoded+")");
    if(encoded>0){output.write(mp3,0,encoded);wroteMp3Data=true;}
   }
   int flushed=encoder.flush(mp3);
   if(flushed<0)throw new IOException("LAME could not finalize the MP3 ("+flushed+")");
   if(flushed>0){output.write(mp3,0,flushed);wroteMp3Data=true;}
   output.flush();
   saved=wroteMp3Data;
  }catch(Exception e){
   android.util.Log.e("WizardDj","MP3 mix recording failed",e);
  }finally{
   finishMp3Recording(encoder,recorder,projection,file,output,destination,saved);
  }
 }
 void finishMp3Recording(Mp3Encoder encoder,AudioRecord recorder,MediaProjection projection,
                         ParcelFileDescriptor file,FileOutputStream output,Uri destination,boolean success){
  if(encoder!=null)try{encoder.close();}catch(Exception ignored){}
  if(output!=null)try{output.close();}catch(Exception e){success=false;android.util.Log.e("WizardDj","Could not close MP3 recording",e);}
  if(recorder!=null)try{recorder.release();}catch(Exception ignored){}
  if(projection!=null)try{projection.stop();}catch(Exception ignored){}
  if(file!=null)try{file.close();}catch(Exception ignored){}
  if(success&&destination!=null){
   ContentValues completed=new ContentValues();completed.put(MediaStore.Audio.Media.IS_PENDING,0);
   success=getContentResolver().update(destination,completed,null,null)>0;
  }
  if(!success&&destination!=null)getContentResolver().delete(destination,null,null);
  final boolean saved=success;
  runOnUiThread(()->{
   recording=false;audioRecord=null;mp3Encoder=null;recordingOutput=null;recordingFile=null;mediaProjection=null;recordingUri=null;
   recordButton.setEnabled(true);recordButton.setText("REC");
   recordStatus.clearAnimation();recordStatus.setTextColor(Color.LTGRAY);recordStatus.setText("● READY");
   Toast.makeText(this,saved?"Saved to Music/WizardDJ/"+recordingName:"Recording could not be saved",Toast.LENGTH_LONG).show();
   stopService(new Intent(this,MixCaptureService.class));
  });
 }
 String fmt(int ms){int s=ms/1000;return s/60+":"+String.format("%02d",s%60);}
 String timeFmt(long ms){long seconds=Math.max(0,ms/1000);return String.format(Locale.US,"%02d:%02d",seconds/60,seconds%60);}
 GradientDrawable bg(int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(14);return g;}
 Button btn(String s,int c){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setBackground(bg(c));b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));return b;}
 LinearLayout deck(final int i){
  LinearLayout d=new LinearLayout(this);d.setOrientation(1);d.setPadding(8,4,8,4);d.setBackground(bg(Color.argb(205,24,28,40)));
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
  Button brake=btn("BRAKE",Color.rgb(160,0,60));brake.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));brake.setOnClickListener(v->brake(i));
  modeBtn[i]=btn("HOT CUE ▼",COL(i));modeBtn[i].setLayoutParams(new LinearLayout.LayoutParams(-1,-2));modeBtn[i].setOnClickListener(v->{fxMode[i]=!fxMode[i];modeBtn[i].setText(fxMode[i]?"FX ▼":"HOT CUE ▼");buildPads(i);});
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
     else if(p[i]!=null){if(!hotSet[i][n]){hot[i][n]=p[i].getCurrentPosition();hotSet[i][n]=true;Toast.makeText(this,"Hot "+(n+1)+" set",0).show();}else p[i].seekTo(hot[i][n]);}});
    pad.setOnLongClickListener(v->{hot[i][n]=0;hotSet[i][n]=false;return true;});
    row.addView(pad);}padsBox[i].addView(row);}
 }
 LinearLayout knobControl(int deck,int band,String label){
  LinearLayout control=new LinearLayout(this);control.setOrientation(1);control.setGravity(Gravity.CENTER);
  TextView text=new TextView(this);text.setText(label);text.setTextColor(Color.LTGRAY);text.setTextSize(9);text.setGravity(Gravity.CENTER);
  control.addView(text,new LinearLayout.LayoutParams(-1,-2));
  KnobView knob=new KnobView(COL(deck),value->setEq(deck,band,value));
  control.addView(knob,new LinearLayout.LayoutParams(42,42));return control;
 }
 LinearLayout mixer(){
  LinearLayout m=new LinearLayout(this);m.setOrientation(1);m.setGravity(Gravity.CENTER);m.setPadding(3,4,3,4);
  TextView title=new TextView(this);title.setText("MASTER MIXER");title.setTextColor(Color.WHITE);title.setTextSize(11);title.setGravity(Gravity.CENTER);
  m.addView(title,new LinearLayout.LayoutParams(-1,-2));
  for(int i=0;i<2;i++){
   final int channel=i;
   TextView channelTitle=new TextView(this);channelTitle.setText(i==0?"A  |  BLUE":"B  |  RED");
   channelTitle.setTextColor(COL(i));channelTitle.setTextSize(10);channelTitle.setGravity(Gravity.CENTER);
   m.addView(channelTitle,new LinearLayout.LayoutParams(-1,-2));
   LinearLayout eqRow=new LinearLayout(this);eqRow.setGravity(Gravity.CENTER);
   eqRow.addView(knobControl(i,0,"HIGH"),new LinearLayout.LayoutParams(0,-2,1));
   eqRow.addView(knobControl(i,1,"MID"),new LinearLayout.LayoutParams(0,-2,1));
   eqRow.addView(knobControl(i,2,"LOW"),new LinearLayout.LayoutParams(0,-2,1));
   m.addView(eqRow,new LinearLayout.LayoutParams(-1,-2));
   LinearLayout faders=new LinearLayout(this);faders.setGravity(Gravity.CENTER);
   meterViews[i]=new LevelMeter();faders.addView(meterViews[i],new LinearLayout.LayoutParams(16,82));
   FaderView fader=new FaderView(COL(i),value->setChannelLevel(channel,value/100f));
   faders.addView(fader,new LinearLayout.LayoutParams(42,82));
   m.addView(faders,new LinearLayout.LayoutParams(-1,82));
  }
  TextView crossLabel=new TextView(this);crossLabel.setText("A  ◀  CROSSFADER  ▶  B");crossLabel.setTextColor(Color.WHITE);
  crossLabel.setTextSize(9);crossLabel.setGravity(Gravity.CENTER);
  m.addView(crossLabel,new LinearLayout.LayoutParams(-1,-2));
  SeekBar cross=new SeekBar(this);cross.setMax(100);cross.setProgress(50);
  cross.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int value,boolean user){crossfade=value/100f;applyVol();}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  m.addView(cross,new LinearLayout.LayoutParams(-1,-2));return m;
 }
 void toggle(int i){
  if(p[i]==null){Toast.makeText(this,"Load first",0).show();return;}
  if(!hasRecordAudioPermission()&&!visualizerPermissionAsked){
   visualizerPermissionAsked=true;pendingPlayDeck=i;
   requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},REQUEST_VISUALIZER_PERMISSION);
   return;
  }
  togglePlayback(i);
 }
 void togglePlayback(int i){
  if(hasRecordAudioPermission()&&vis[i]==null)startAlive(i);
  if(p[i].isPlaying()){p[i].pause();play[i].setText("▶ PLAY");}
  else{p[i].start();applyPitch(i);play[i].setText("⏸ PAUSE");}}
 void applyPitch(int i){try{if(p[i]!=null&&p[i].isPlaying())setSpeed(i,pitch[i]);}catch(Exception e){}}
 void setChannelLevel(int i,float value){deckLevel[i]=Math.max(0,Math.min(1,value));applyVol();}
 void applyVol(){for(int i=0;i<2;i++)try{
  vol[i]=deckLevel[i]*(float)(i==0?Math.cos(crossfade*Math.PI/2):Math.sin(crossfade*Math.PI/2));
  if(p[i]!=null)p[i].setVolume(vol[i],vol[i]);
 }catch(Exception e){}}
 boolean isPlaying(int i){try{return p[i]!=null&&p[i].isPlaying();}catch(IllegalStateException e){return false;}}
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
  if(r==REQUEST_WALLPAPER){
   if(res==RESULT_OK&&data!=null&&data.getData()!=null){
    Uri imageUri=data.getData();
    try{
     getContentResolver().takePersistableUriPermission(imageUri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
     wallpaper.setImageURI(imageUri);
     getPreferences(MODE_PRIVATE).edit().putString(WALLPAPER_URI,imageUri.toString()).apply();
    }catch(Exception e){Toast.makeText(this,"Could not use that photo",Toast.LENGTH_LONG).show();}
   }
   return;
  }
  if(r==REQUEST_MEDIA_PROJECTION){
   if(res==RESULT_OK&&data!=null){
    pendingProjectionData=data;pendingProjectionResult=res;
    startForegroundService(new Intent(this,MixCaptureService.class));
   }
   return;
  }
  if(r!=REQUEST_AUDIO)return;
  if(res!=RESULT_OK||data==null||loading<0){loading=-1;return;}
  Uri uri=data.getData();
  if(uri==null){loading=-1;return;}
  try{
   final int takeFlags=data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
   if((takeFlags & Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)!=0){
    getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
   }
   if(p[loading]!=null){p[loading].stop();p[loading].release();}
   p[loading]=new MediaPlayer();
   if(Build.VERSION.SDK_INT>=29){
    p[loading].setAudioAttributes(new AudioAttributes.Builder()
     .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
     .setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL).build());
   }
   p[loading].setDataSource(this,uri);p[loading].prepare();applyVol();cue[loading]=0;hot[loading]=new int[8];hotSet[loading]=new boolean[8];
   title[loading].setText((loading==0?"A ♪ ":"B ♪ ")+uri.getLastPathSegment());startAlive(loading);
  }catch(Exception e){
   Toast.makeText(this,"Could not load this audio file",Toast.LENGTH_LONG).show();
  }finally{
   loading=-1;
  }}

 @Override
 public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
  super.onRequestPermissionsResult(requestCode,permissions,grantResults);
  if(requestCode==REQUEST_VISUALIZER_PERMISSION){
   boolean granted=grantResults.length>0&&grantResults[0]==PackageManager.PERMISSION_GRANTED;
   if(granted){
    for(int i=0;i<2;i++)if(p[i]!=null)startAlive(i);
   }else{
    Toast.makeText(this,"Live waveforms need audio permission; tracks can still play",Toast.LENGTH_LONG).show();
   }
   if(loading>=0)openAudioPicker();
   if(pendingPlayDeck>=0){int deck=pendingPlayDeck;pendingPlayDeck=-1;togglePlayback(deck);}
   return;
  }
  if(requestCode==REQUEST_RECORD_PERMISSION){
   if(grantResults.length>0&&grantResults[0]==PackageManager.PERMISSION_GRANTED){
    for(int i=0;i<2;i++)if(p[i]!=null)startAlive(i);
    requestProjectionPermission();
   }else Toast.makeText(this,"Audio permission is needed to record the mix and show live waveforms",Toast.LENGTH_LONG).show();
  }
 }

 @Override
 protected void onDestroy(){
  isAlive.set(false);
  fxOn=false;
  if(recording)stopRecording();
  if(projectionReceiverRegistered)unregisterReceiver(projectionServiceReceiver);
  for(int i=0;i<2;i++){
   if(vis[i]!=null){vis[i].setEnabled(false);vis[i].release();vis[i]=null;}
   if(eqFx[i]!=null){eqFx[i].release();eqFx[i]=null;}
   if(p[i]!=null){p[i].release();p[i]=null;}
  }
  super.onDestroy();
 }
}
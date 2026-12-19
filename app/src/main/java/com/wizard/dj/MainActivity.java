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
import android.content.ContentUris;
import android.database.Cursor;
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
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.TextWatcher;
import android.text.Editable;

import java.io.IOException;
import java.io.FileOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
 MediaPlayer[] p=new MediaPlayer[2];float[] pitch={1,1},vol={1,1},deckLevel={.8f,.8f},meterLevel={0,0};
 int[] cue={0,0};int[][] hot=new int[2][8],eqValues={{50,50,50},{50,50,50}};
 boolean[][] hotSet=new boolean[2][8];
 TextView[] title=new TextView[2],jog=new TextView[2],time=new TextView[2],bpmLabel=new TextView[2];
 WaveView[] wave=new WaveView[2];LevelMeter[] meterViews=new LevelMeter[2];Visualizer[] vis=new Visualizer[2];Equalizer[] eqFx=new Equalizer[2];
 Button[] play=new Button[2],modeBtn=new Button[2];SeekBar[] prog=new SeekBar[2],pitchBar=new SeekBar[2];
 FaderView[] tempoFaders=new FaderView[2];
 LinearLayout[] padsBox=new LinearLayout[2];boolean[] fxMode={false,false};
 int loading=-1;boolean fxOn=false;float crossfade=.5f;
 private int libraryDeck=-1,skinIndex=0;
 private int[] middlePadMode={0,0};
 private TextView[] middlePadLabels=new TextView[2];
 private LinearLayout[] middlePadRows=new LinearLayout[2];
 private boolean[] jogLocked={false,false};
 private float[][] bpmHistory={new float[160],new float[160]};
 private int[] bpmHistoryCount={0,0},bpmHistoryIndex={0,0},detectedBpm={0,0};
 private long[] lastBpmUpdate={0,0};
 private LinearLayout mixerRoot;
 private final int[] skinBackgrounds={Color.argb(205,11,14,22),Color.argb(205,18,23,31),Color.argb(205,24,16,31)};
 private final AtomicBoolean isAlive = new AtomicBoolean(true);
 private static final int REQUEST_AUDIO = 1;
 private static final int REQUEST_WALLPAPER = 2;
 private static final int REQUEST_VISUALIZER_PERMISSION = 3;
 private static final int REQUEST_RECORD_PERMISSION = 4;
 private static final int REQUEST_MEDIA_PROJECTION = 5;
 private static final int REQUEST_LIBRARY_PERMISSION = 6;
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
 private static final int REQUEST_SAMPLE = 7;
 private static final String SAMPLE_PREFS="wizarddj_samples";
 private int pendingSample=-1;
 private final MediaPlayer[] samplePlayers=new MediaPlayer[8];
 private final String[] sampleNames=new String[8];
 private final String[] sampleFiles=new String[8];
 private final int[] sampleVolumes=new int[8];
 private final boolean[] sampleLoops=new boolean[8];
 private Button[] sampleButtons=new Button[8];
 private final BroadcastReceiver projectionServiceReceiver=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent intent){
   if(pendingProjectionData!=null){
    Intent projectionData=pendingProjectionData;
    pendingProjectionData=null;
    startRecording(pendingProjectionResult,projectionData);
   }
  }
 };
 private boolean playbackReceiverRegistered;
 private final BroadcastReceiver playbackReceiver=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent intent){
   if(PlaybackControlService.ACTION_PLAY_PAUSE.equals(intent.getAction())){
    int deck=isPlaying(0)?0:isPlaying(1)?1:-1;
    if(deck<0)deck=p[0]!=null?0:p[1]!=null?1:-1;
    if(deck>=0)toggle(deck);
   }else if(PlaybackControlService.ACTION_NEXT.equals(intent.getAction())){
    int playing=isPlaying(0)?0:isPlaying(1)?1:-1;
    if(playing>=0&&p[1-playing]!=null){p[playing].pause();play[playing].setText("▶");togglePlayback(1-playing);}
    else if(p[0]!=null)togglePlayback(0);
    else if(p[1]!=null)togglePlayback(1);
   }
  }
 };
 private static final String ACCESS_PREFS="wizarddj_access";
 private static final String PREF_DEVICE_ID="device_id";
 private static final String PREF_UNLOCKED="unlocked";
 private static final String DEVICE_ID_PATTERN="WDJ-[0-9A-F]{4}-[0-9A-F]{4}";
 int COL(int i){return i==0?Color.rgb(52,176,255):Color.rgb(255,91,112);}
 int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
 void styleSeekBar(SeekBar bar,int color){
  android.content.res.ColorStateList tint=android.content.res.ColorStateList.valueOf(color);
  bar.setProgressTintList(tint);bar.setThumbTintList(tint);bar.setProgressBackgroundTintList(
   android.content.res.ColorStateList.valueOf(Color.rgb(65,70,82)));
  bar.setMinHeight(dp(14));bar.setMinimumHeight(dp(14));
 }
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
    meterPaint.setColor(i/((float)segments)<level?(i>9?Color.RED:i>7?Color.rgb(0,190,255):Color.rgb(40,210,120)):Color.rgb(42,46,54));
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
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(4),dp(3),dp(4),dp(3));
  root.setBackgroundColor(skinBackgrounds[skinIndex]);mixerRoot=root;
  screen.addView(root,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView top=new TextView(this);top.setText("WIZARD DJ");top.setTextColor(Color.WHITE);top.setTextSize(14);
  header.addView(top,new LinearLayout.LayoutParams(0,-2,1));
  Button skinButton=btn("SKIN",Color.rgb(53,61,77));skinButton.setTextSize(10);
   skinButton.setOnClickListener(v->chooseSettings());header.addView(skinButton,new LinearLayout.LayoutParams(dp(64),dp(30)));
  Button libraryButton=btn("LIBRARY",Color.rgb(53,61,77));libraryButton.setTextSize(10);
  libraryButton.setOnClickListener(v->load(-1));header.addView(libraryButton,new LinearLayout.LayoutParams(dp(72),dp(30)));
  recordStatus=new TextView(this);recordStatus.setText("● READY");recordStatus.setTextColor(Color.LTGRAY);recordStatus.setGravity(Gravity.CENTER);
  header.addView(recordStatus,new LinearLayout.LayoutParams(dp(64),-2));
  Button photo=btn("PHOTO",Color.rgb(53,61,77));photo.setTextSize(10);
  photo.setOnClickListener(v->chooseWallpaper());header.addView(photo,new LinearLayout.LayoutParams(dp(58),dp(30)));
  recordButton=btn("REC",Color.rgb(170,35,45));
  recordButton.setTextSize(10);recordButton.setOnClickListener(v->toggleRecording());
  header.addView(recordButton,new LinearLayout.LayoutParams(dp(48),dp(30)));
  root.addView(header,new LinearLayout.LayoutParams(-1,dp(28)));
  LinearLayout tracks=new LinearLayout(this);tracks.setOrientation(LinearLayout.HORIZONTAL);
  for(int i=0;i<2;i++){
   LinearLayout strip=new LinearLayout(this);strip.setOrientation(1);
   LinearLayout songHeader=new LinearLayout(this);songHeader.setGravity(Gravity.CENTER_VERTICAL);
   final int deckIndex=i;
   Button loadButton=btn(i==0?"LOAD A":"LOAD B",COL(i));loadButton.setTextSize(10);
   loadButton.setMinHeight(dp(22));loadButton.setMinimumHeight(dp(22));
   loadButton.setOnClickListener(v->load(deckIndex));
   title[i]=new TextView(this);title[i].setText(i==0?"A  •  No track loaded":"B  •  No track loaded");
   title[i].setTextColor(COL(i));title[i].setTextSize(11);title[i].setSingleLine(true);
   title[i].setEllipsize(android.text.TextUtils.TruncateAt.END);
   if(i==0){songHeader.addView(loadButton,new LinearLayout.LayoutParams(dp(68),dp(22)));
    songHeader.addView(title[i],new LinearLayout.LayoutParams(0,-2,1));}
   else{songHeader.addView(title[i],new LinearLayout.LayoutParams(0,-2,1));
    songHeader.addView(loadButton,new LinearLayout.LayoutParams(dp(68),dp(22)));}
   strip.addView(songHeader,new LinearLayout.LayoutParams(-1,dp(22)));
   wave[i]=new WaveView(i);
   strip.addView(wave[i],new LinearLayout.LayoutParams(-1,dp(28)));
   prog[i]=new SeekBar(this);styleSeekBar(prog[i],COL(i));
   prog[i].setPadding(dp(4),0,dp(4),0);
   prog[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar s,int v,boolean u){if(u&&p[deckIndex]!=null)p[deckIndex].seekTo(v);}
    public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
   strip.addView(prog[i],new LinearLayout.LayoutParams(-1,dp(14)));
   time[i]=new TextView(this);time[i].setText("0:00 / 0:00");time[i].setTextColor(Color.LTGRAY);
   time[i].setTextSize(8);time[i].setGravity(Gravity.CENTER);
   strip.addView(time[i],new LinearLayout.LayoutParams(-1,dp(14)));
   strip.setPadding(dp(3),0,dp(3),0);
   if(i==0)tracks.addView(strip,new LinearLayout.LayoutParams(0,-2,1));
   else tracks.addView(strip,new LinearLayout.LayoutParams(0,-2,1));
  }
  root.addView(tracks,new LinearLayout.LayoutParams(-1,dp(78)));
  root.addView(fxCenter(),new LinearLayout.LayoutParams(-1,dp(68)));
  LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(1);
  LinearLayout wheels=new LinearLayout(this);wheels.setGravity(Gravity.CENTER);
  wheels.addView(deck(0),new LinearLayout.LayoutParams(0,-1,1));
  wheels.addView(deck(1),new LinearLayout.LayoutParams(0,-1,1));
  bottom.addView(wheels,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout footer=new LinearLayout(this);footer.setGravity(Gravity.CENTER_VERTICAL);
  footer.addView(deckButtons(0),new LinearLayout.LayoutParams(0,dp(38),1.05f));
  SeekBar cross=new SeekBar(this);cross.setMax(100);cross.setProgress(50);styleSeekBar(cross,Color.rgb(113,169,255));
  cross.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int value,boolean user){crossfade=value/100f;applyVol();}
   public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  LinearLayout crossBox=new LinearLayout(this);crossBox.setOrientation(1);crossBox.setGravity(Gravity.CENTER);
  TextView crossLabel=new TextView(this);crossLabel.setText("CROSSFADER");crossLabel.setTextColor(Color.LTGRAY);crossLabel.setTextSize(8);
  crossBox.addView(crossLabel,new LinearLayout.LayoutParams(-1,dp(10)));
  crossBox.addView(cross,new LinearLayout.LayoutParams(-1,dp(28)));
  footer.addView(crossBox,new LinearLayout.LayoutParams(0,dp(38),.9f));
  footer.addView(deckButtons(1),new LinearLayout.LayoutParams(0,dp(38),1.05f));
  bottom.addView(footer,new LinearLayout.LayoutParams(-1,dp(40)));
  root.addView(bottom,new LinearLayout.LayoutParams(-1,0,1));
  loadSamples();
  setContentView(screen);
  recordBlink.setDuration(500);recordBlink.setRepeatMode(Animation.REVERSE);recordBlink.setRepeatCount(Animation.INFINITE);
  IntentFilter projectionFilter=new IntentFilter(MixCaptureService.ACTION_READY);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(projectionServiceReceiver,projectionFilter,Context.RECEIVER_NOT_EXPORTED);
  else registerReceiver(projectionServiceReceiver,projectionFilter,"com.wizard.dj.INTERNAL_BROADCAST",null);
  projectionReceiverRegistered=true;
  IntentFilter playbackFilter=new IntentFilter();
  playbackFilter.addAction(PlaybackControlService.ACTION_PLAY_PAUSE);
  playbackFilter.addAction(PlaybackControlService.ACTION_NEXT);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(playbackReceiver,playbackFilter,Context.RECEIVER_NOT_EXPORTED);
  else registerReceiver(playbackReceiver,playbackFilter);
  playbackReceiverRegistered=true;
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
        prog[i].setMax(p[i].getDuration());
        prog[i].setProgress(p[i].getCurrentPosition());
         time[i].setText(fmt(p[i].getCurrentPosition())+" / "+fmt(p[i].getDuration())+"  "+(p[i].isPlaying()?"▶":"⏸"));
         if(meterViews[i]!=null)meterViews[i].setLevel(isPlaying(i)?meterLevel[i]:0);
        wave[i].invalidate();
       }
      } catch (IllegalStateException ignored) {
      }
       if(jog[i]!=null)updateJogLabel(i);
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
      if(meterViews[i]!=null)meterViews[i].setLevel(meterLevel[i]);
      recordBpmSample(i,meterLevel[i]);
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
 synchronized void recordBpmSample(int deck,float energy){
  float[] history=bpmHistory[deck];history[bpmHistoryIndex[deck]]=energy;
  bpmHistoryIndex[deck]=(bpmHistoryIndex[deck]+1)%history.length;
  bpmHistoryCount[deck]=Math.min(history.length,bpmHistoryCount[deck]+1);
  long now=System.currentTimeMillis();if(now-lastBpmUpdate[deck]<1000||bpmHistoryCount[deck]<40)return;
  lastBpmUpdate[deck]=now;int count=Math.min(100,bpmHistoryCount[deck]);
  float mean=0;for(int n=0;n<count;n++)mean+=history[(bpmHistoryIndex[deck]-1-n+history.length)%history.length];
  mean/=count;double best=-1;int bestLag=0;
  for(int lag=3;lag<=15;lag++){
   double correlation=0,left=0,right=0;int samples=count-lag;
   for(int n=0;n<samples;n++){
    double a=history[(bpmHistoryIndex[deck]-1-n+history.length)%history.length]-mean;
    double b=history[(bpmHistoryIndex[deck]-1-n-lag+history.length)%history.length]-mean;
    correlation+=a*b;left+=a*a;right+=b*b;
   }
   double score=correlation/Math.sqrt(Math.max(1e-12,left*right));
   if(score>best){best=score;bestLag=lag;}
  }
  if(bestLag>0&&best>.18){
   int bpm=Math.round(600f/bestLag);
   if(bpm>=40&&bpm<=200)detectedBpm[deck]=bpm;
  }
 }
 void load(int i){
  if(i<0){
   new AlertDialog.Builder(this).setTitle("Load track to").setItems(new String[]{"Deck A","Deck B"},(dialog,which)->load(which)).show();
   return;
  }
  libraryDeck=i;
  if(hasLibraryPermission())openLibrary(i);
  else if(Build.VERSION.SDK_INT>=23){
   String permission=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":"android.permission.READ_EXTERNAL_STORAGE";
   requestPermissions(new String[]{permission},REQUEST_LIBRARY_PERMISSION);
  }else openLibrary(i);
 }
 boolean hasLibraryPermission(){
  if(Build.VERSION.SDK_INT<23)return true;
  String permission=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":"android.permission.READ_EXTERNAL_STORAGE";
  return checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;
 }
 void openLibrary(int deck){
  List<Uri> uris=new ArrayList<>();List<String> labels=new ArrayList<>();
  try(Cursor cursor=getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
   new String[]{MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.DISPLAY_NAME},
   MediaStore.Audio.Media.IS_MUSIC+"!=0",null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")){
   if(cursor!=null)while(cursor.moveToNext()){
    long id=cursor.getLong(0);String name=cursor.getString(1);String artist=cursor.getString(2);
    if(name==null||name.trim().isEmpty())name=cursor.getString(3);
    if(name==null)name="Unknown track";
    uris.add(ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,id));
    labels.add(artist==null||artist.isEmpty()?name:name+"  •  "+artist);
   }
  }catch(SecurityException e){
   Toast.makeText(this,"Audio library permission is unavailable",Toast.LENGTH_LONG).show();return;
  }catch(Exception e){
   Toast.makeText(this,"Could not read the phone library",Toast.LENGTH_LONG).show();return;
  }
  LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(12),dp(8),dp(12),dp(8));content.setMinimumHeight(dp(240));
  EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Search songs on this phone");
  content.addView(search,new LinearLayout.LayoutParams(-1,dp(48)));
  ListView list=new ListView(this);list.setMinimumHeight(dp(180));List<Uri> filteredUris=new ArrayList<>(uris);
  ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>(labels));
  list.setAdapter(adapter);content.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Library • Deck "+(deck==0?"A":"B"))
   .setView(content).setNegativeButton("CANCEL",null)
   .setNeutralButton("BROWSE FILES",(d,w)->{loading=deck;openAudioPicker();}).create();
  list.setOnItemClickListener((parent,view,position,id)->{
   String selected=adapter.getItem(position);
   try{if(position<filteredUris.size())loadTrack(deck,filteredUris.get(position),selected);}
   catch(IOException e){Toast.makeText(this,"Could not load this audio file",Toast.LENGTH_LONG).show();}
   dialog.dismiss();
  });
  search.addTextChangedListener(new TextWatcher(){
   @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   @Override public void onTextChanged(CharSequence s,int start,int before,int count){
    String query=s.toString().toLowerCase(Locale.ROOT);adapter.clear();filteredUris.clear();
    for(int index=0;index<labels.size();index++)if(labels.get(index).toLowerCase(Locale.ROOT).contains(query)){
     adapter.add(labels.get(index));filteredUris.add(uris.get(index));
    }
   }
   @Override public void afterTextChanged(Editable s){}
  });
  if(labels.isEmpty())search.setHint("No songs indexed — use BROWSE FILES");
  dialog.show();
 }
 boolean hasRecordAudioPermission(){
  return Build.VERSION.SDK_INT<23||checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
 }
 void openAudioPicker(){
  Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);in.setType("audio/*");
  in.addCategory(Intent.CATEGORY_OPENABLE);
  in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
  startActivityForResult(in,REQUEST_AUDIO);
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
 GradientDrawable bg(int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(10));return g;}
 Button btn(String s,int c){
  Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setTextSize(11);b.setAllCaps(false);
  b.setBackground(bg(c));b.setMinHeight(dp(30));b.setMinimumHeight(dp(30));
  b.setPadding(dp(3),0,dp(3),0);b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));return b;
 }
  void chooseSettings(){
   new AlertDialog.Builder(this).setTitle("Settings")
    .setItems(new String[]{"Skin","Photo","Samples"},(dialog,which)->{
     if(which==0)chooseSkin();
     else if(which==1)chooseWallpaper();
     else showSamplesManager();
    }).setNegativeButton("Close",null).show();
  }
  void loadSamples(){
   android.content.SharedPreferences prefs=getSharedPreferences(SAMPLE_PREFS,MODE_PRIVATE);
   for(int i=0;i<8;i++){
    sampleNames[i]=prefs.getString("name_"+i,"Sample "+(i+1));
    sampleFiles[i]=prefs.getString("file_"+i,null);
    sampleVolumes[i]=prefs.getInt("volume_"+i,100);
    sampleLoops[i]=prefs.getBoolean("loop_"+i,false);
   }
   refreshSampleButtons();
  }
  void refreshSampleButtons(){
   for(int i=0;i<8;i++)if(sampleButtons[i]!=null){
    boolean loaded=sampleFiles[i]!=null&&new File(getFilesDir(),"samples/"+sampleFiles[i]).exists();
    sampleButtons[i].setText(loaded?sampleNames[i]:"S"+(i+1));
    sampleButtons[i].setBackground(bg(loaded?Color.rgb(0,145,220):Color.rgb(62,68,82)));
   }
  }
  void pickSample(int index){
   pendingSample=index;
   Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT);
   in.setType("audio/*");in.addCategory(Intent.CATEGORY_OPENABLE);
   in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
   startActivityForResult(in,REQUEST_SAMPLE);
  }
  void saveSample(int index,Uri uri){
   String sourceName=uri.getLastPathSegment();
   if(sourceName==null||sourceName.trim().isEmpty())sourceName="sample_"+(index+1)+".audio";
   String lower=sourceName.toLowerCase(Locale.ROOT);
   String extension=".audio";
   if(lower.endsWith(".mp3"))extension=".mp3";
   else if(lower.endsWith(".wav"))extension=".wav";
   String fileName="sample_"+(index+1)+extension;
   File dir=new File(getFilesDir(),"samples");if(!dir.exists())dir.mkdirs();
   File destination=new File(dir,fileName);
   try(InputStream in=getContentResolver().openInputStream(uri);
       FileOutputStream out=new FileOutputStream(destination)){
    if(in==null)throw new IOException("Could not open selected audio");
    byte[] buffer=new byte[8192];int count;
    while((count=in.read(buffer))!=-1)out.write(buffer,0,count);
    String base=sourceName;
    int slash=Math.max(base.lastIndexOf('/'),base.lastIndexOf('\\'));
    if(slash>=0)base=base.substring(slash+1);
    int dot=base.lastIndexOf('.');
    if(dot>0)base=base.substring(0,dot);
    if(base.trim().isEmpty())base="Sample "+(index+1);
    sampleNames[index]=base.trim();sampleFiles[index]=fileName;
    if(sampleVolumes[index]==0)sampleVolumes[index]=100;
    if(samplePlayers[index]!=null){samplePlayers[index].release();samplePlayers[index]=null;}
    saveSamplePrefs(index);
    refreshSampleButtons();
    Toast.makeText(this,"Saved permanently: "+sampleNames[index],Toast.LENGTH_LONG).show();
   }catch(Exception e){
    Toast.makeText(this,"Could not import this MP3/WAV",Toast.LENGTH_LONG).show();
   }
  }
  void saveSamplePrefs(int index){
   getSharedPreferences(SAMPLE_PREFS,MODE_PRIVATE).edit()
    .putString("name_"+index,sampleNames[index])
    .putString("file_"+index,sampleFiles[index])
    .putInt("volume_"+index,sampleVolumes[index])
    .putBoolean("loop_"+index,sampleLoops[index]).apply();
  }
  void playSample(int index){
   if(sampleFiles[index]==null||!new File(getFilesDir(),"samples/"+sampleFiles[index]).exists()){
    Toast.makeText(this,"Long-press this pad to load an MP3 or WAV",Toast.LENGTH_SHORT).show();
    return;
   }
   try{
    MediaPlayer player=samplePlayers[index];
    if(player==null){
     player=new MediaPlayer();
     player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
     player.setDataSource(new File(getFilesDir(),"samples/"+sampleFiles[index]).getAbsolutePath());
     player.prepare();
     samplePlayers[index]=player;
    }
    float volume=sampleVolumes[index]/100f;
    player.setVolume(volume,volume);player.setLooping(sampleLoops[index]);
    if(player.isPlaying())player.seekTo(0);
    else{player.seekTo(0);player.start();}
   }catch(Exception e){
    if(samplePlayers[index]!=null){samplePlayers[index].release();samplePlayers[index]=null;}
    Toast.makeText(this,"Could not play "+sampleNames[index],Toast.LENGTH_SHORT).show();
   }
  }
  void showSamplesManager(){
   ScrollView scroll=new ScrollView(this);
   LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(12),dp(8),dp(12),dp(8));
   scroll.addView(content,new FrameLayout.LayoutParams(-1,-2));
   for(int i=0;i<8;i++){
    final int index=i;
    LinearLayout row=new LinearLayout(this);row.setOrientation(1);row.setPadding(dp(4),dp(6),dp(4),dp(6));
    TextView title=new TextView(this);title.setText((i+1)+". "+sampleNames[i]);title.setTextColor(Color.WHITE);title.setTextSize(13);
    title.setOnClickListener(v->renameSample(index));row.addView(title,new LinearLayout.LayoutParams(-1,-2));
    LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER_VERTICAL);
    Button replace=btn("REPLACE",Color.rgb(53,61,77));replace.setTextSize(9);replace.setOnClickListener(v->pickSample(index));
    controls.addView(replace,new LinearLayout.LayoutParams(dp(74),dp(32)));
    CheckBox loop=new CheckBox(this);loop.setText("Loop");loop.setTextColor(Color.LTGRAY);loop.setChecked(sampleLoops[index]);
    loop.setOnCheckedChangeListener((button,checked)->{sampleLoops[index]=checked;saveSamplePrefs(index);
     if(samplePlayers[index]!=null)samplePlayers[index].setLooping(checked);});
    controls.addView(loop,new LinearLayout.LayoutParams(dp(70),-2));
    Button delete=btn("DELETE",Color.rgb(170,35,45));delete.setTextSize(9);delete.setOnClickListener(v->deleteSample(index));
    controls.addView(delete,new LinearLayout.LayoutParams(dp(70),dp(32)));
    row.addView(controls,new LinearLayout.LayoutParams(-1,-2));
    TextView volumeLabel=new TextView(this);volumeLabel.setText("Volume "+sampleVolumes[index]+"%");
    volumeLabel.setTextColor(Color.LTGRAY);volumeLabel.setTextSize(9);row.addView(volumeLabel);
    SeekBar volume=new SeekBar(this);volume.setMax(100);volume.setProgress(sampleVolumes[index]);
    styleSeekBar(volume,Color.rgb(0,145,220));
    volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
     public void onProgressChanged(SeekBar bar,int value,boolean fromUser){
      sampleVolumes[index]=value;volumeLabel.setText("Volume "+value+"%");
      if(fromUser)saveSamplePrefs(index);
      if(samplePlayers[index]!=null){float v=value/100f;samplePlayers[index].setVolume(v,v);}
     }
     public void onStartTrackingTouch(SeekBar bar){}
     public void onStopTrackingTouch(SeekBar bar){}
    });
    row.addView(volume,new LinearLayout.LayoutParams(-1,dp(28)));
    content.addView(row,new LinearLayout.LayoutParams(-1,-2));
   }
   new AlertDialog.Builder(this).setTitle("Settings > Samples").setView(scroll)
    .setNeutralButton("RENAME SELECTED",null).setNegativeButton("Close",null).show();
  }
  void renameSample(int index){
   EditText input=new EditText(this);input.setText(sampleNames[index]);input.setSelection(input.getText().length());
   new AlertDialog.Builder(this).setTitle("Rename sample").setView(input)
    .setPositiveButton("SAVE",(dialog,which)->{
     String name=input.getText().toString().trim();if(name.isEmpty())return;
     sampleNames[index]=name;saveSamplePrefs(index);refreshSampleButtons();
     showSamplesManager();
    }).setNegativeButton("Cancel",null).show();
  }
  void deleteSample(int index){
   new AlertDialog.Builder(this).setTitle("Delete "+sampleNames[index]+"?")
    .setMessage("This removes the saved sample from the app.")
    .setPositiveButton("DELETE",(dialog,which)->{
     if(samplePlayers[index]!=null){samplePlayers[index].release();samplePlayers[index]=null;}
     if(sampleFiles[index]!=null){new File(getFilesDir(),"samples/"+sampleFiles[index]).delete();}
     sampleNames[index]="Sample "+(index+1);sampleFiles[index]=null;sampleVolumes[index]=100;sampleLoops[index]=false;
     getSharedPreferences(SAMPLE_PREFS,MODE_PRIVATE).edit()
      .remove("name_"+index).remove("file_"+index).remove("volume_"+index).remove("loop_"+index).apply();
     refreshSampleButtons();showSamplesManager();
    }).setNegativeButton("Cancel",null).show();
  }
 void chooseSkin(){
  String[] skins={"Midnight","Graphite","Violet"};
  new AlertDialog.Builder(this).setTitle("Choose skin").setSingleChoiceItems(skins,skinIndex,(dialog,which)->{
   skinIndex=which;if(mixerRoot!=null)mixerRoot.setBackgroundColor(skinBackgrounds[skinIndex]);dialog.dismiss();
  }).setNegativeButton("Cancel",null).show();
 }
 LinearLayout fxCenter(){
  LinearLayout center=new LinearLayout(this);center.setOrientation(1);center.setPadding(dp(2),dp(1),dp(2),dp(1));
  center.setBackgroundColor(Color.argb(170,18,22,31));
  String[] names={"ECHO","REVERB","GATE","CHOP"};
  for(int deckIndex=0;deckIndex<2;deckIndex++){
   final int i=deckIndex;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
   TextView label=new TextView(this);middlePadLabels[i]=label;label.setTextColor(COL(i));label.setTextSize(7);label.setGravity(Gravity.CENTER);
   updateMiddleLabel(label,i);
   label.setOnClickListener(v->{middlePadMode[i]=(middlePadMode[i]+1)%3;updateMiddleLabel(label,i);updateMiddlePads(row,i,names);});
   middlePadRows[i]=row;
   row.addView(label,new LinearLayout.LayoutParams(dp(44),-2));
   for(int fxIndex=0;fxIndex<names.length;fxIndex++){
    final int n=fxIndex;Button effect=btn("CUE "+(n+1),Color.rgb(46,53,67));effect.setTextSize(8);
    effect.setOnClickListener(v->{
     if(middlePadMode[i]==2)fx(i,n==0?1:n==1?2:n==2?3:7);
     else if(p[i]==null)Toast.makeText(this,"Load a track first",Toast.LENGTH_SHORT).show();
     else{
      int cueIndex=n+(middlePadMode[i]*4);
      if(!hotSet[i][cueIndex]){hot[i][cueIndex]=p[i].getCurrentPosition();hotSet[i][cueIndex]=true;}
      else p[i].seekTo(hot[i][cueIndex]);
       updateMiddlePads(row,i,names);
     }
    });
    effect.setOnLongClickListener(v->{
     if(middlePadMode[i]<2){int cueIndex=n+(middlePadMode[i]*4);hot[i][cueIndex]=0;hotSet[i][cueIndex]=false;
      updateMiddlePads(row,i,names);Toast.makeText(this,"Hot cue "+(cueIndex+1)+" cleared",Toast.LENGTH_SHORT).show();return true;}
     return false;
    });
    effect.setMinHeight(dp(20));effect.setMinimumHeight(dp(20));
    row.addView(effect,new LinearLayout.LayoutParams(0,dp(20),1));
   }
   if(i==0)center.addView(row,new LinearLayout.LayoutParams(-1,0,1));
   else center.addView(row,new LinearLayout.LayoutParams(-1,0,1));
  }
  TextView stems=new TextView(this);stems.setText("AI STEMS  •  MODEL REQUIRED");stems.setTextColor(Color.LTGRAY);stems.setTextSize(8);
  stems.setGravity(Gravity.CENTER);stems.setOnClickListener(v->Toast.makeText(this,
   "On-device stem separation is not available until a compatible model and audio pipeline are added.",Toast.LENGTH_LONG).show());
   LinearLayout sampleRow=new LinearLayout(this);sampleRow.setGravity(Gravity.CENTER_VERTICAL);
   TextView sampleLabel=new TextView(this);sampleLabel.setText("SAMPLES");sampleLabel.setTextColor(Color.WHITE);sampleLabel.setTextSize(7);
   sampleLabel.setGravity(Gravity.CENTER);sampleRow.addView(sampleLabel,new LinearLayout.LayoutParams(dp(44),-2));
   for(int n=0;n<8;n++){
    final int sampleIndex=n;
    Button pad=btn("S"+(n+1),Color.rgb(62,68,82));pad.setTextSize(8);
    pad.setMinHeight(dp(20));pad.setMinimumHeight(dp(20));
    pad.setOnClickListener(v->playSample(sampleIndex));
    pad.setOnLongClickListener(v->{pickSample(sampleIndex);return true;});
    sampleButtons[n]=pad;sampleRow.addView(pad,new LinearLayout.LayoutParams(0,dp(20),1));
   }
   center.addView(stems,new LinearLayout.LayoutParams(-1,dp(14)));
   center.addView(sampleRow,new LinearLayout.LayoutParams(-1,dp(22)));
   refreshSampleButtons();
  return center;
 }
 void updateMiddleLabel(TextView label,int deck){
  String side=deck==0?"A":"B";
  label.setText(middlePadMode[deck]==2?side+" FX":side+" CUE "+(middlePadMode[deck]==0?"1-4":"5-8"));
 }
 void updateMiddlePads(LinearLayout row,int deck,String[] effects){
  for(int index=1;index<row.getChildCount();index++){
   Button pad=(Button)row.getChildAt(index);
   if(middlePadMode[deck]==2){
    pad.setText(effects[index-1]);pad.setBackground(bg(Color.rgb(46,53,67)));
   }else{
    int cueIndex=(middlePadMode[deck]*4)+index-1;
    pad.setText((hotSet[deck][cueIndex]?"● ":"")+"CUE "+(cueIndex+1));pad.setBackground(bg(COL(deck)));
   }
  }
 }
 void refreshMiddlePads(int deck){
  if(middlePadRows[deck]!=null)updateMiddlePads(middlePadRows[deck],deck,new String[]{"ECHO","REVERB","GATE","CHOP"});
  if(middlePadLabels[deck]!=null)updateMiddleLabel(middlePadLabels[deck],deck);
 }
 LinearLayout deck(final int i){
  LinearLayout d=new LinearLayout(this);d.setGravity(Gravity.CENTER);d.setPadding(dp(2),dp(2),dp(2),dp(2));
  d.setBackground(bg(Color.argb(155,24,28,40)));
  FaderView tempo=new FaderView(COL(i),value->{pitch[i]=.8f+value/250f;applyPitch(i);updateJogLabel(i);});
  tempo.value=50;tempoFaders[i]=tempo;
  FaderView volume=new FaderView(COL(i),value->setChannelLevel(i,value/100f));
  volume.value=Math.round(deckLevel[i]*100);
  LinearLayout tempoBox=new LinearLayout(this);tempoBox.setOrientation(1);tempoBox.setGravity(Gravity.CENTER);
  TextView tempoText=new TextView(this);tempoText.setText("TEMPO");tempoText.setTextColor(Color.LTGRAY);tempoText.setTextSize(7);
  tempoBox.addView(tempoText,new LinearLayout.LayoutParams(-1,dp(12)));
  tempoBox.addView(tempo,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout volumeBox=new LinearLayout(this);volumeBox.setOrientation(1);volumeBox.setGravity(Gravity.CENTER);
  TextView volumeText=new TextView(this);volumeText.setText("VOL");volumeText.setTextColor(Color.LTGRAY);volumeText.setTextSize(7);
  volumeBox.addView(volumeText,new LinearLayout.LayoutParams(-1,dp(12)));
  volumeBox.addView(volume,new LinearLayout.LayoutParams(-1,0,1));
  jog[i]=new TextView(this);jog[i].setTextColor(COL(i));jog[i].setGravity(Gravity.CENTER);
  jog[i].setTextSize(11);jog[i].setMaxLines(3);updateJogLabel(i);
  GradientDrawable cir=new GradientDrawable();cir.setShape(GradientDrawable.OVAL);cir.setColor(Color.rgb(25,29,39));cir.setStroke(dp(3),COL(i));
  jog[i].setBackground(cir);
  jog[i].setOnTouchListener(new View.OnTouchListener(){float lastX;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==MotionEvent.ACTION_DOWN){
     jogLocked[i]=true;lastX=e.getX();updateJogLabel(i);return true;
    }
    if(e.getAction()==MotionEvent.ACTION_MOVE&&p[i]!=null){
     float dx=e.getX()-lastX;lastX=e.getX();
     try{p[i].seekTo(Math.max(0,p[i].getCurrentPosition()+(int)(dx*8)));}catch(IllegalStateException ignored){}
     return true;
    }
    if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL){
     jogLocked[i]=false;updateJogLabel(i);v.performClick();return true;
    }
    return true;
   }});
  jog[i].setOnClickListener(v->{});
  if(i==0){
   d.addView(tempoBox,new LinearLayout.LayoutParams(dp(27),-1));
   d.addView(jog[i],new LinearLayout.LayoutParams(0,-1,1));
   d.addView(volumeBox,new LinearLayout.LayoutParams(dp(25),-1));
  }else{
   d.addView(volumeBox,new LinearLayout.LayoutParams(dp(25),-1));
   d.addView(jog[i],new LinearLayout.LayoutParams(0,-1,1));
   d.addView(tempoBox,new LinearLayout.LayoutParams(dp(27),-1));
  }
  return d;
 }
 void updateJogLabel(int i){
  if(jog[i]==null)return;
  String bpm=detectedBpm[i]>0?String.format(Locale.US,"%d BPM",detectedBpm[i]):"BPM --";
  jog[i].setText((jogLocked[i]?"🔒 LOCKED":"◉")+"\n"+bpm+"\n"+String.format(Locale.US,"%+.1f%%",(pitch[i]-1f)*100f));
  if(tempoFaders[i]!=null){tempoFaders[i].value=Math.max(0,Math.min(100,Math.round((pitch[i]-.8f)*250f)));tempoFaders[i].invalidate();}
 }
 LinearLayout deckButtons(int i){
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);
  Button cueButton=btn("CUE",COL(i));cueButton.setTextSize(10);
  cueButton.setOnClickListener(v->{if(p[i]==null)return;if(p[i].isPlaying())p[i].seekTo(cue[i]);
   else{cue[i]=p[i].getCurrentPosition();Toast.makeText(this,"CUE set "+fmt(cue[i]),Toast.LENGTH_SHORT).show();}});
  play[i]=btn("▶",Color.rgb(27,139,92));play[i].setTextSize(14);play[i].setOnClickListener(v->toggle(i));
  Button sync=btn("SYNC",Color.rgb(54,63,79));sync.setTextSize(10);sync.setOnClickListener(v->{
   if(detectedBpm[i]>0&&detectedBpm[1-i]>0){
    pitch[i]=Math.max(.8f,Math.min(1.2f,pitch[i]*detectedBpm[1-i]/detectedBpm[i]));
   }else pitch[i]=pitch[1-i];
   applyPitch(i);updateJogLabel(i);
  });
  row.addView(cueButton,new LinearLayout.LayoutParams(0,-1,1));
  row.addView(play[i],new LinearLayout.LayoutParams(0,-1,1));
  row.addView(sync,new LinearLayout.LayoutParams(0,-1,1));
  return row;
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
  if(p[i].isPlaying()){p[i].pause();play[i].setText("▶");}
  else{p[i].start();applyPitch(i);play[i].setText("⏸");}
  updatePlaybackNotification();
 }
 void updatePlaybackNotification(){
  int playing=isPlaying(0)?0:isPlaying(1)?1:-1;
  boolean anyPlaying=playing>=0;
  String titleNotif=playing>=0?(title[playing]==null?"WizardDj":title[playing].getText().toString()):"WizardDj";
  Intent intent=new Intent(this,PlaybackControlService.class);
  intent.setAction(PlaybackControlService.ACTION_UPDATE);
  intent.putExtra("title",titleNotif);intent.putExtra("playing",anyPlaying);
  if(Build.VERSION.SDK_INT>=26){
   startForegroundService(intent);
  }else startService(intent);
 }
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
   runOnUiThread(()->{p[i].pause();play[i].setText("▶");});}catch(Exception e){}}).start();}
 void fx(int i,int n){
  if(n==5){new ToneGenerator(3,100).startTone(ToneGenerator.TONE_PROP_BEEP,700);return;}
  if(p[i]==null||!p[i].isPlaying())return;
  fxOn=!fxOn;if(!fxOn){applyPitch(i);applyVol();return;}
  new Thread(()->{try{while(fxOn){
   if(n==0){for(float s=.5f;s<1.4f&&fxOn;s+=.1f){float x=s;runOnUiThread(()->setSpeed(i,x));Thread.sleep(80);}fxOn=false;runOnUiThread(()->applyPitch(i));}
   else if(n==1||n==2){for(float v=vol[i];v>0&&fxOn;v-=.1f){float x=v;runOnUiThread(()->p[i].setVolume(x,x));Thread.sleep(120);}fxOn=false;runOnUiThread(()->{p[i].pause();play[i].setText("▶");applyVol();});}
   else if(n==3||n==7){runOnUiThread(()->p[i].setVolume(0,0));Thread.sleep(150);runOnUiThread(()->applyVol());Thread.sleep(150);}
   else{runOnUiThread(()->setSpeed(i,pitch[i]*1.06f));Thread.sleep(180);runOnUiThread(()->setSpeed(i,pitch[i]*.94f));Thread.sleep(180);}
  }}catch(Exception e){}}).start();
 }
 protected void onActivityResult(int r,int res,Intent data){super.onActivityResult(r,res,data);
   if(r==REQUEST_SAMPLE){
    if(res==RESULT_OK&&data!=null&&data.getData()!=null&&pendingSample>=0){
     Uri sampleUri=data.getData();
     try{
      getContentResolver().takePersistableUriPermission(sampleUri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
     }catch(Exception ignored){}
     saveSample(pendingSample,sampleUri);
    }
    pendingSample=-1;
    return;
   }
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
   loadTrack(loading,uri,uri.getLastPathSegment());
  }catch(Exception e){
   Toast.makeText(this,"Could not load this audio file",Toast.LENGTH_LONG).show();
  }finally{
   loading=-1;
  }}
 void loadTrack(int deck,Uri uri,String name)throws IOException{
  MediaPlayer player=null;
  try{
   if(vis[deck]!=null){vis[deck].release();vis[deck]=null;}
   if(eqFx[deck]!=null){eqFx[deck].release();eqFx[deck]=null;}
   if(p[deck]!=null){try{p[deck].stop();}catch(IllegalStateException ignored){}p[deck].release();}
   player=new MediaPlayer();p[deck]=player;
   if(Build.VERSION.SDK_INT>=29){
    player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
     .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL).build());
   }
   player.setDataSource(this,uri);player.prepare();applyVol();cue[deck]=0;hot[deck]=new int[8];hotSet[deck]=new boolean[8];
   bpmHistoryCount[deck]=0;bpmHistoryIndex[deck]=0;detectedBpm[deck]=0;
   refreshMiddlePads(deck);
   title[deck].setText((deck==0?"A  •  ":"B  •  ")+(name==null?"Unknown track":name));
   play[deck].setText("▶");player.setOnCompletionListener(mp->play[deck].setText("▶"));
   startAlive(deck);
  }catch(Exception e){
   if(player!=null)player.release();
   p[deck]=null;throw new IOException("Unable to load selected audio",e);
  }
 }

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
   return;
  }
  if(requestCode==REQUEST_LIBRARY_PERMISSION){
   if(grantResults.length>0&&grantResults[0]==PackageManager.PERMISSION_GRANTED)openLibrary(libraryDeck);
   else{
    Toast.makeText(this,"Opening the system file picker instead",Toast.LENGTH_SHORT).show();
    loading=libraryDeck;openAudioPicker();
   }
  }
 }

 @Override
 protected void onDestroy(){
  isAlive.set(false);
  fxOn=false;
  if(playbackReceiverRegistered){try{unregisterReceiver(playbackReceiver);}catch(Exception ignored){}}
  stopService(new Intent(this,PlaybackControlService.class));
  for(int i=0;i<samplePlayers.length;i++)if(samplePlayers[i]!=null){samplePlayers[i].release();samplePlayers[i]=null;}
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
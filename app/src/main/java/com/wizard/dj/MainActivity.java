package com.wizard.dj;
import android.app.*;import android.content.pm.*;import android.graphics.*;
import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
public class MainActivity extends Activity{
int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
public void onCreate(Bundle s){super.onCreate(s);
setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);lock();}
LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(Color.BLACK);return l;}
LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(17);return l;}
TextView txt(String t,int sz,int c){TextView v=new TextView(this);v.setText(t);v.setTextSize(sz);v.setTextColor(c);v.setGravity(17);return v;}
Button btn(String t){Button b=new Button(this);b.setText(t);b.setTextColor(Color.WHITE);b.setBackgroundColor(Color.rgb(35,35,35));return b;}
GradientDrawable oval(int c){GradientDrawable g=new GradientDrawable();g.setShape(1);g.setColor(c);g.setStroke(3,Color.rgb(0,170,255));return g;}
LinearLayout.LayoutParams lp(float w){return new LinearLayout.LayoutParams(0,-2,w);}
void toast(String t){Toast.makeText(this,t,0).show();}
void lock(){LinearLayout r=col();r.setGravity(17);r.setPadding(50,20,50,20);
r.addView(txt("WIZARD DJ",32,Color.rgb(0,170,255)));
final EditText pin=new EditText(this);pin.setHint("Passcode");pin.setInputType(129);
pin.setTextColor(Color.WHITE);pin.setHintTextColor(Color.GRAY);pin.setGravity(17);r.addView(pin);
Button u=btn("UNLOCK");u.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(pin.getText().toString().equals("Wakwabubi.1"))starter();else toast("Wrong passcode");}});
r.addView(u);setContentView(r);}
LinearLayout eq(String n){LinearLayout l=col();l.addView(txt(n+" EQ",12,Color.rgb(0,170,255)));
String[] b={"HI","MID","LOW"};for(int i=0;i<3;i++){LinearLayout r=row();
r.addView(txt(b[i],11,Color.WHITE));SeekBar s=new SeekBar(this);s.setMax(100);s.setProgress(50);
r.addView(s,lp(1));l.addView(r);}return l;}
LinearLayout sampler(){LinearLayout l=col();l.addView(txt("SAMPLER",12,Color.rgb(0,170,255)));
LinearLayout r=row();for(int i=1;i<=4;i++){final int n=i;Button b=btn("S"+i);
b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){toast("Sampler "+n);}});
r.addView(b,lp(1));}l.addView(r);return l;}
TextView jog(String n){TextView v=txt("◉\n"+n,36,Color.WHITE);v.setBackground(oval(Color.rgb(20,20,20)));
LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(165),dp(165));p.setMargins(15,2,15,2);
v.setLayoutParams(p);return v;}
Button round(String t,int c){Button b=btn(t);b.setBackground(oval(c));
b.setLayoutParams(new LinearLayout.LayoutParams(dp(62),dp(62)));return b;}
LinearLayout deckBtns(){LinearLayout r=row();Button cue=round("CUE",Color.rgb(60,40,0));
cue.setTextColor(Color.YELLOW);cue.setOnClickListener(new View.OnClickListener(){
public void onClick(View v){toast("CUE");}});r.addView(cue);
Button p=round("▶",Color.rgb(0,60,30));p.setTextSize(22);
p.setOnClickListener(new View.OnClickListener(){public void onClick(View v){toast("PLAY");}});
r.addView(p);return r;}
void starter(){LinearLayout r=col();r.setPadding(8,2,8,2);
LinearLayout top=row();top.addView(txt("♪ Tap to load",15,Color.WHITE),lp(1));
Button set=btn("●");set.setTextColor(Color.rgb(0,170,255));
set.setOnClickListener(new View.OnClickListener(){public void onClick(View v){menu();}});
top.addView(set);top.addView(txt("Tap to load ♪",15,Color.WHITE),lp(1));r.addView(top);
LinearLayout e=row();e.addView(eq("LEFT"),lp(1));e.addView(sampler(),lp(1.2f));
e.addView(eq("RIGHT"),lp(1));r.addView(e);
LinearLayout mid=row();mid.addView(jog("1"));
LinearLayout center=col();center.setGravity(17);center.addView(btn("FX"));
center.addView(txt("MIXER ∨",14,Color.WHITE));mid.addView(center,lp(1));
mid.addView(jog("2"));r.addView(mid,new LinearLayout.LayoutParams(-1,0,1));
LinearLayout bot=row();bot.addView(deckBtns(),lp(1));
SeekBar cross=new SeekBar(this);cross.setMax(100);cross.setProgress(50);
bot.addView(cross,lp(1.5f));bot.addView(deckBtns(),lp(1));r.addView(bot);setContentView(r);}
void menu(){new AlertDialog.Builder(this).setTitle("Settings")
.setItems(new String[]{"STARTER","CLASSIC","AUTOMIX","REC","Settings"},
new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface d,int i){
toast("Mode "+i);}}).show();}
}
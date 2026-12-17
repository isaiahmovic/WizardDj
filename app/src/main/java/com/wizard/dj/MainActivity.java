package com.wizard.dj;
import android.app.*;import android.content.pm.*;import android.graphics.*;
import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;
public class MainActivity extends Activity{
public void onCreate(Bundle s){super.onCreate(s);
setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
lock();}
LinearLayout col(int c){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(c);return l;}
LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);return l;}
TextView txt(String t,int sz,int c){TextView v=new TextView(this);v.setText(t);v.setTextSize(sz);v.setTextColor(c);v.setGravity(17);return v;}
Button btn(String t){Button b=new Button(this);b.setText(t);b.setTextColor(Color.WHITE);b.setBackgroundColor(Color.rgb(35,35,35));return b;}
GradientDrawable oval(int c){GradientDrawable g=new GradientDrawable();g.setShape(1);g.setColor(c);g.setStroke(3,Color.rgb(0,170,255));return g;}
LinearLayout.LayoutParams lp(float w){return new LinearLayout.LayoutParams(0,-2,w);}
void lock(){LinearLayout r=col(Color.BLACK);r.setGravity(17);r.setPadding(50,20,50,20);
r.addView(txt("WIZARD DJ",32,Color.rgb(0,170,255)));
final EditText pin=new EditText(this);pin.setHint("Passcode");pin.setInputType(129);
pin.setTextColor(Color.WHITE);pin.setHintTextColor(Color.GRAY);pin.setGravity(17);r.addView(pin);
Button u=btn("UNLOCK");u.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
if(pin.getText().toString().equals("Wakwabubi.1"))starter();
else Toast.makeText(MainActivity.this,"Wrong passcode",0).show();}});r.addView(u);setContentView(r);}
void starter(){LinearLayout r=col(Color.BLACK);r.setPadding(8,4,8,4);
LinearLayout top=row();top.addView(txt("♪ Tap to load",16,Color.WHITE),lp(1));
Button set=btn("●");set.setTextColor(Color.rgb(0,170,255));
set.setOnClickListener(new View.OnClickListener(){public void onClick(View v){menu();}});
top.addView(set);top.addView(txt("Tap to load ♪",16,Color.WHITE),lp(1));r.addView(top);
LinearLayout mid=row();mid.addView(jog("1"),lp(1));
LinearLayout center=col(Color.BLACK);center.setGravity(17);
center.addView(btn("FX"));center.addView(txt("MIXER ∨",14,Color.WHITE));
mid.addView(center);mid.addView(jog("2"),lp(1));
r.addView(mid,new LinearLayout.LayoutParams(-1,0,1));
LinearLayout bot=row();bot.addView(play(),lp(1));
SeekBar cross=new SeekBar(this);cross.setMax(100);cross.setProgress(50);
bot.addView(cross,lp(2));bot.addView(play(),lp(1));r.addView(bot);setContentView(r);}
TextView jog(String n){TextView v=txt("◉\n"+n,42,Color.WHITE);v.setBackground(oval(Color.rgb(20,20,20)));
LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-1);p.setMargins(25,5,25,5);v.setLayoutParams(p);return v;}
Button play(){Button b=btn("▶");b.setTextSize(24);b.setBackground(oval(Color.rgb(35,35,35)));return b;}
void menu(){new AlertDialog.Builder(this).setTitle("Settings")
.setItems(new String[]{"STARTER","CLASSIC","AUTOMIX","REC","Settings"},
new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface d,int i){
Toast.makeText(MainActivity.this,"Mode "+i,0).show();}}).show();}
}
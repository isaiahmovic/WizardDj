package com.wizard.dj;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public class PlaybackControlService extends Service {
 public static final String ACTION_UPDATE="com.wizard.dj.PLAYBACK_UPDATE";
 public static final String ACTION_PLAY_PAUSE="com.wizard.dj.PLAYBACK_PLAY_PAUSE";
 public static final String ACTION_NEXT="com.wizard.dj.PLAYBACK_NEXT";
 private static final String CHANNEL="wizarddj_playback";
 private static final int NOTIFICATION_ID=7412;

 @Override public IBinder onBind(Intent intent){return null;}

 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent!=null&&ACTION_UPDATE.equals(intent.getAction())){
   String title=intent.getStringExtra("title");
   boolean playing=intent.getBooleanExtra("playing",false);
   startForeground(NOTIFICATION_ID,buildNotification(title==null?"WizardDj":title,playing));
  }
  return START_STICKY;
 }

 private Notification buildNotification(String title,boolean playing){
  NotificationManager manager=(NotificationManager)getSystemService(Context.NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26){
   NotificationChannel channel=new NotificationChannel(CHANNEL,"WizardDj playback",NotificationManager.IMPORTANCE_LOW);
   channel.setDescription("Deck playback controls");
   manager.createNotificationChannel(channel);
  }
  Intent open=new Intent(this,MainActivity.class);open.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  PendingIntent content=PendingIntent.getActivity(this,1,open,
   PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0));
  Intent playPause=new Intent(ACTION_PLAY_PAUSE).setPackage(getPackageName());
  PendingIntent playPausePending=PendingIntent.getBroadcast(this,2,playPause,
   PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0));
  Intent next=new Intent(ACTION_NEXT).setPackage(getPackageName());
  PendingIntent nextPending=PendingIntent.getBroadcast(this,3,next,
   PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0));
  Notification.Builder builder;
  if(Build.VERSION.SDK_INT>=26)builder=new Notification.Builder(this,CHANNEL);
  else builder=new Notification.Builder(this);
  builder.setSmallIcon(android.R.drawable.ic_media_play)
   .setContentTitle(title)
   .setContentText(playing?"Playing":"Paused")
   .setContentIntent(content)
   .setOngoing(playing)
   .setOnlyAlertOnce(true)
   .addAction(android.R.drawable.ic_media_pause,"Play/Pause",playPausePending)
   .addAction(android.R.drawable.ic_media_next,"Next",nextPending);
  return builder.build();
 }
}

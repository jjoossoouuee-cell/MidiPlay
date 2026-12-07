package com.midiplay.app;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.media.*;
import android.os.*;
import android.view.KeyEvent;

public class PlaybackService extends Service {
 public static final String CHANNEL="midiplay_playback";
 public static MediaPlayer player;
 public static String title="MidiPlay";
 public static Runnable onChange;
 public static boolean preparing=false;
 private AudioManager audioManager;
 private final AudioManager.OnAudioFocusChangeListener focus=change->{
  if(player==null)return;
  if(change==AudioManager.AUDIOFOCUS_LOSS||change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT){if(player.isPlaying()){player.pause();notifyState();}}
  else if(change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK){player.setVolume(.25f,.25f);}
  else if(change==AudioManager.AUDIOFOCUS_GAIN){player.setVolume(1f,1f);}
 };
 @Override public void onCreate(){super.onCreate();audioManager=(AudioManager)getSystemService(AUDIO_SERVICE);NotificationChannel channel=new NotificationChannel(CHANNEL,"Reprodução de música",NotificationManager.IMPORTANCE_LOW);channel.setDescription("Controles de áudio do MidiPlay");getSystemService(NotificationManager.class).createNotificationChannel(channel);}
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  String action=intent==null?"":intent.getAction();if("toggle".equals(action)){toggle();}else if("stop".equals(action)){stopPlayback();stopSelf();return START_NOT_STICKY;}else if("next".equals(action)){if(MainActivity.nextAction!=null)MainActivity.nextAction.run();}else if("prev".equals(action)){if(MainActivity.prevAction!=null)MainActivity.prevAction.run();}
  if(player!=null||preparing)startForeground(5,notification());return START_STICKY;
 }
 public static void setPlayer(MediaPlayer p,String name){player=p;title=name;preparing=false;notifyState();}
 public static void notifyState(){if(onChange!=null)onChange.run();}
 public static void toggle(){if(player==null||preparing)return;try{if(player.isPlaying())player.pause();else player.start();notifyState();}catch(Exception ignored){}}
 public static void stopPlayback(){if(player!=null){try{player.stop();player.release();}catch(Exception ignored){}player=null;}preparing=false;notifyState();}
 private PendingIntent action(String name,int code){Intent i=new Intent(this,PlaybackService.class).setAction(name);return PendingIntent.getService(this,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 private Notification notification(){
  Intent open=new Intent(this,MainActivity.class);PendingIntent tap=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  boolean playing=player!=null&&!preparing&&player.isPlaying();
  Notification.Builder n=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(title).setContentText(playing?"Reproduzindo no MidiPlay":"Pausado").setContentIntent(tap).setOngoing(playing).setVisibility(Notification.VISIBILITY_PUBLIC)
  .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_previous,"Anterior",action("prev",1)).build())
  .addAction(new Notification.Action.Builder(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing?"Pausar":"Reproduzir",action("toggle",2)).build())
  .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_next,"Próxima",action("next",3)).build())
  .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,"Fechar",action("stop",4)).build());
  n.setStyle(new Notification.MediaStyle().setShowActionsInCompactView(0,1,2));return n.build();
 }
 @Override public void onDestroy(){stopPlayback();if(audioManager!=null)audioManager.abandonAudioFocus(focus);super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}

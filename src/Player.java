package cn.hibi.nihongostation;
import android.app.*;
import android.os.*;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.content.res.AssetFileDescriptor;
public class Player extends Service{
 static volatile String state="";
 static int latest;
 static Player active;
 int ticket;
 boolean hasFocus;
 PowerManager.WakeLock between;
 // Don't stop a pending foreground-service launch before startForeground runs.
 static void cancelPlayback(){
  ++latest;state="";
  if(active!=null)active.halt();
 }
 boolean current(){return active==this&&ticket==latest;}
 void releaseBetween(){if(between!=null&&between.isHeld())between.release();}
 void halt(){
  h.removeCallbacksAndMessages(null);release();releaseBetween();
  if(current()&&!"error".equals(state))state="";
  if(active==this)active=null;
  stopSelf();
 }
 Handler h=new Handler(Looper.getMainLooper());
 MediaPlayer p; String[] tracks; int pos,left,loops,gap;float rate;boolean repeat;
 MediaSession session; AudioManager am; AudioFocusRequest focus;
 AudioAttributes attr=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
 Runnable next=()->{
  if(!current())return;
  if(--left<=0){left=loops;pos++;}
  startTrack();
 };
 BroadcastReceiver unplug=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(current())halt();}};
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){
 am=getSystemService(AudioManager.class);
 between=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Hibi:SentenceGap");
 between.setReferenceCounted(false);
 focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attr).setOnAudioFocusChangeListener(x->{if(x<0){hasFocus=false;if(current())halt();}}).build();
 session=new MediaSession(this,"hibi");
 session.setCallback(new MediaSession.Callback(){public void onStop(){if(current())halt();}public void onPause(){if(current())halt();}public void onSkipToNext(){jump(1);}public void onSkipToPrevious(){jump(-1);}});
 session.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_STOP|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS).setState(PlaybackState.STATE_PLAYING,0,1).build());
 getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("listen","离线朗读",NotificationManager.IMPORTANCE_LOW));
 IntentFilter f=new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
 if(Build.VERSION.SDK_INT>=33)registerReceiver(unplug,f,RECEIVER_NOT_EXPORTED);else registerReceiver(unplug,f);
 }
 public int onStartCommand(Intent i,int flags,int id){
 if(i==null||!i.hasExtra("list")){halt();return START_NOT_STICKY;}
 int requested=i.getIntExtra("ticket",-1);
 try{
 h.removeCallbacksAndMessages(null);
 tracks=i.getStringExtra("list").split(",");pos=i.getIntExtra("i",0);loops=left=i.getIntExtra("loops",1);gap=i.getIntExtra("gap",1);rate=i.getFloatExtra("rate",1);repeat=i.getBooleanExtra("repeat",false);
 PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
 PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Player.class),PendingIntent.FLAG_IMMUTABLE);
 Notification n=new Notification.Builder(this,"listen").setContentTitle("日语小站").setContentText("正在离线朗读").setSmallIcon(android.R.drawable.ic_media_play).setContentIntent(open).setOngoing(true).addAction(android.R.drawable.ic_media_pause,"停止",stop).setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0)).build();
 startForeground(12,n);
 if(requested!=latest){stopSelf(id);return START_NOT_STICKY;}
 ticket=requested;active=this;
 if(pos<0||pos>=tracks.length||loops<1||gap<0||gap>10||rate<.5f||rate>2f)throw new IllegalArgumentException();
 session.setActive(true);
 if(!hasFocus)hasFocus=am.requestAudioFocus(focus)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
 if(!hasFocus){state="error";halt();return START_NOT_STICKY;}
 int m=i.getIntExtra("min",0);if(m>0)h.postDelayed(()->stopSelf(),m*60000L);
 startTrack();
 }catch(RuntimeException e){
  android.util.Log.w("Hibi","Audio setup failed",e);
  if(requested==latest){state="error";halt();}else stopSelf(id);
 }
 return START_NOT_STICKY;
 }
 void jump(int d){if(!current()||tracks==null)return;h.removeCallbacks(next);pos=(pos+d+tracks.length)%tracks.length;left=loops;startTrack();}
 void release(){if(p!=null){p.setOnCompletionListener(null);p.setOnErrorListener(null);p.release();p=null;}}
 void startTrack(){
 if(!current())return;
 release();
 if(pos>=tracks.length){if(repeat)pos=0;else{halt();return;}}
 state=pos+":"+tracks[pos];
 try(AssetFileDescriptor fd=getAssets().openFd("a/"+tracks[pos]+".mp3")){
 p=new MediaPlayer();p.setAudioAttributes(attr);p.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
 p.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
 p.setOnErrorListener((q,a,b)->{
  if(q==p&&current()){android.util.Log.e("Hibi","media "+a+" "+b);state="error";halt();}
  return true;
 });
 p.setOnCompletionListener(q->{
  if(q!=p||!current())return;
  if(left<=1&&pos+1>=tracks.length&&!repeat){halt();return;}
  // Keep pos at the audible track during the gap. A headset skip now moves one sentence.
  between.acquire(gap*1000L+5000L);
  h.postDelayed(next,gap*1000L);
 });
 p.prepare();if(rate!=1)p.setPlaybackParams(new PlaybackParams().setSpeed(rate));p.start();
 }catch(Exception e){android.util.Log.e("Hibi","playback",e);state="error";halt();}finally{releaseBetween();}
 }
 public void onDestroy(){
  if(current()&&!"error".equals(state))state="";
  if(active==this)active=null;
  h.removeCallbacksAndMessages(null);release();releaseBetween();
  session.release();unregisterReceiver(unplug);am.abandonAudioFocusRequest(focus);
  stopForeground(true);super.onDestroy();
 }
}


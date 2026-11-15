package dev.dov.iconmatch;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.IBinder;

/** Idle, event-driven Android service. No microphone, polling or wake lock. */
public final class InstallWatchService extends Service {
 private boolean registered;
 private final BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context context,Intent event){
  String pkg=event.getData()==null?null:event.getData().getSchemeSpecificPart();if(pkg==null)return;
  Intent signal=new Intent("dev.dov.iconmatch.PACKAGES_CHANGED").putExtra("package",pkg).putExtra("event",event.getAction()).putExtra("replacing",event.getBooleanExtra(Intent.EXTRA_REPLACING,false));
  new EventReceiver().onReceive(context,signal);
 }};
 public static void enable(Context context){if(!context.getSharedPreferences("settings",0).getBoolean("auto",false))return;try{context.startForegroundService(new Intent(context,InstallWatchService.class));}catch(Exception error){context.getSharedPreferences("settings",0).edit().putString("watcher_error",Failure.message(error)).apply();}}
 public void onCreate(){super.onCreate();NotificationManager manager=getSystemService(NotificationManager.class);NotificationChannel channel=new NotificationChannel("installs","Automatic matching",NotificationManager.IMPORTANCE_LOW);channel.setShowBadge(false);manager.createNotificationChannel(channel);}
 public int onStartCommand(Intent intent,int flags,int id){
  if((intent!=null&&"stop".equals(intent.getAction()))||!getSharedPreferences("settings",0).getBoolean("auto",false)){
   getSharedPreferences("settings",0).edit().putBoolean("auto",false).apply();Jobs.cancel(this);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY;
  }
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,InstallWatchService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  int icon=getResources().getIdentifier("brand_monochrome","drawable",getPackageName());
  Notification notification=new Notification.Builder(this,"installs").setSmallIcon(icon).setContentTitle("Icon Match").setContentText("Automatic icon matching").setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).addAction(new Notification.Action.Builder(null,"Stop",stop).build()).build();
  startForeground(4814,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
  if(!registered){IntentFilter filter=new IntentFilter();filter.addAction(Intent.ACTION_PACKAGE_ADDED);filter.addAction(Intent.ACTION_PACKAGE_REPLACED);filter.addAction(Intent.ACTION_PACKAGE_REMOVED);filter.addAction(Intent.ACTION_PACKAGE_CHANGED);filter.addDataScheme("package");registerReceiver(receiver,filter,Context.RECEIVER_EXPORTED);registered=true;}
  getSharedPreferences("settings",0).edit().putString("watcher_error","").apply();return START_STICKY;
 }
 public void onDestroy(){if(registered)unregisterReceiver(receiver);super.onDestroy();}
 public IBinder onBind(Intent intent){return null;}
}

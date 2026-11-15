package dev.dov.iconmatch;
import android.content.*;
import android.os.*;
import java.lang.reflect.*;
import java.io.IOException;

/** Starts and binds like the installed Theme Park client, using this app's registered caller. */
public final class RegisteredCaller implements AutoCloseable {
 private static final String AUTH="dev.dov.iconmatch.caller",PACKAGE="dev.dov.iconmatch";
 private final Object manager;private final Class<?> activityApi,connectionApi;private final IBinder hold=new Binder();
 private Object connection,provider,source;private Method providerCall;private String token;private boolean acquired,bound;
 public RegisteredCaller()throws Exception{
  Class<?> activity=Class.forName("android.app.ActivityManager");Method get=activity.getDeclaredMethod("getService");get.setAccessible(true);manager=get.invoke(null);
  activityApi=Class.forName("android.app.IActivityManager");connectionApi=Class.forName("android.app.IServiceConnection");
 }
 private Bundle bridge(String method,String argument)throws Exception{
  Bundle response=(Bundle)providerCall.invoke(provider,source,AUTH,method,argument,null);
  if(response==null)throw new IOException("The app bridge returned no result.");if(response.containsKey("error"))throw new IOException(response.getString("error"));return response;
 }
 public IBinder bind(Intent intent)throws Exception{
  Object holder=activityApi.getMethod("getContentProviderExternal",String.class,int.class,IBinder.class,String.class).invoke(manager,AUTH,0,hold,"IconMatch");
  if(holder==null)throw new IOException("The app caller bridge is unavailable.");acquired=true;
  Field field=holder.getClass().getField("provider");field.setAccessible(true);provider=field.get(holder);
  Class<?> sourceType=Class.forName("android.content.AttributionSource"),builderType=Class.forName("android.content.AttributionSource$Builder");
  Object builder=builderType.getConstructor(int.class).newInstance(android.os.Process.myUid());builderType.getMethod("setPackageName",String.class).invoke(builder,"android");source=builderType.getMethod("build").invoke(builder);
  providerCall=Class.forName("android.content.IContentProvider").getMethod("call",sourceType,String.class,String.class,String.class,Bundle.class);
  Bundle prepared=bridge("prepare_service",null);token=prepared.getString("token");IBinder application=prepared.getBinder("application_thread"),callback=prepared.getBinder("connection");
  if(application==null||callback==null||token==null)throw new IOException("The app caller or connection callback is unavailable.");
  Class<?> appApi=Class.forName("android.app.IApplicationThread");
  String callerPackage=android.os.Process.myUid()==1000?"android":PACKAGE;
  Object caller=Class.forName("android.app.IApplicationThread$Stub").getMethod("asInterface",IBinder.class).invoke(null,application);
  connection=Class.forName("android.app.IServiceConnection$Stub").getMethod("asInterface",IBinder.class).invoke(null,callback);
  // The supplied Samsung client starts ThemeManagerService before binding it.
  ComponentName started=(ComponentName)activityApi.getMethod("startService",appApi,Intent.class,String.class,boolean.class,String.class,String.class,int.class).invoke(manager,caller,intent,null,false,callerPackage,null,0);
  if(started==null)throw new IOException("Samsung's icon service could not be started.");
  if(started.getPackageName().startsWith("!"))throw new IOException("Samsung refused to start its icon service: "+started.getClassName());
  int result=(Integer)activityApi.getMethod("bindServiceInstance",appApi,IBinder.class,Intent.class,String.class,connectionApi,long.class,String.class,String.class,int.class).invoke(manager,caller,null,intent,null,connection,1L,null,callerPackage,0);
  if(result<=0)throw new IOException("Samsung service binding returned "+result+".");bound=true;
  long until=SystemClock.elapsedRealtime()+10000;String status="pending";
  do{
   Bundle current=bridge("service_status",token);status=current.getString("status","pending");IBinder service=current.getBinder("service");
   if("connected".equals(status)&&service!=null&&service.isBinderAlive())return service;
   if("null_binding".equals(status))throw new IOException("Samsung returned a null icon-service binding after startService.");
   if(status.equals("binding_died")||status.equals("disconnected")||status.equals("dead_binder"))throw new IOException("Samsung service callback: "+status+"; component="+current.getString("component")+"; descriptor="+current.getString("descriptor")+"; callerUid="+android.os.Process.myUid());
   Thread.sleep(100);
  }while(SystemClock.elapsedRealtime()<until);
  throw new IOException("Samsung icon-service callback timed out (start="+started.flattenToShortString()+", bind="+result+", callback="+status+").");
 }
 public void close(){
  if(bound)try{activityApi.getMethod("unbindService",connectionApi).invoke(manager,connection);}catch(Exception ignored){}
  if(token!=null)try{bridge("release_service",token);}catch(Exception ignored){}
  if(acquired)try{activityApi.getMethod("removeContentProviderExternalAsUser",String.class,IBinder.class,int.class).invoke(manager,AUTH,hold,0);}catch(Exception ignored){}
 }
}

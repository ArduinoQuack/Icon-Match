import android.app.*;
import android.content.*;
import android.os.*;
import dev.dov.iconmatch.RegisteredCaller;
import dev.dov.iconmatch.ServiceCallback;
import java.util.*;

/** Runs production root connection/callback code against explicit fake framework boundaries. */
public final class RootLifecycleCheck {
 public static final class Loaded {final Binder nativeDispatcher=new Binder();boolean forgotten;ServiceConnection listener;public IInterface getServiceDispatcher(ServiceConnection c,Context ctx,Handler handler,long flags){if(flags!=1)throw new AssertionError("Wrong flags");listener=c;return ()->nativeDispatcher;}public void forgetServiceDispatcher(Context ctx,ServiceConnection c){if(c!=listener)throw new AssertionError("Wrong cleanup callback");forgotten=true;}}
 public static final class AppContext extends Context{final Loaded mPackageInfo=new Loaded();}

 public static final class Holder {public IContentProvider provider;Holder(IContentProvider p){provider=p;}}
 public static final class Framework implements IActivityManager,IContentProvider {
  final List<String> events=new ArrayList<>();final Binder application=new Binder(),service=new Binder();
  final AppContext context=new AppContext();final ServiceCallback callback;String mode;boolean released;
  Framework(String mode)throws Exception{this.mode=mode;callback=new ServiceCallback(context);}
  public Object getContentProviderExternal(String authority,int user,IBinder hold,String tag){events.add("acquire");return new Holder(this);}
  public void removeContentProviderExternalAsUser(String a,IBinder h,int user){events.add("remove");}
  public Bundle call(AttributionSource source,String authority,String method,String arg,Bundle extra)throws Exception{
   if(source.uid!=android.os.Process.myUid())throw new AssertionError("Incorrect caller attribution");
   events.add(method);Bundle out=new Bundle();
   if(method.equals("prepare_service")){out.putString("token","session");out.putBinder("application_thread",application);out.putBinder("connection",context.mPackageInfo.nativeDispatcher);}
   if(method.equals("service_status")){
    // Exercise actual callback snapshot through public framework-shaped reflection.
    java.lang.reflect.Method snapshot=ServiceCallback.class.getDeclaredMethod("snapshot");snapshot.setAccessible(true);return (Bundle)snapshot.invoke(callback);
   }
   if(method.equals("release_service")){callback.close();released=true;}return out;
  }
  public ComponentName startService(IApplicationThread caller,Intent intent,String type,boolean foreground,String pkg,String feature,int user){
   if(caller.asBinder()!=application)throw new AssertionError("Lost registered caller");if(!pkg.equals(android.os.Process.myUid()==1000?"android":"dev.dov.iconmatch"))throw new AssertionError("Caller package mismatch");events.add("start");return mode.equals("start-denied")?new ComponentName("!","Permission denied"):new ComponentName("com.samsung.android.themecenter","ThemeManagerService");
  }
  public int bindServiceInstance(IApplicationThread caller,IBinder token,Intent intent,String type,IServiceConnection conn,long flags,String instance,String pkg,int user)throws Exception{
   if(!events.contains("start"))throw new AssertionError("Bound before start");if(conn.asBinder()!=context.mPackageInfo.nativeDispatcher)throw new AssertionError("Wrong callback owner");
   events.add("bind");if(mode.equals("bind-denied"))return -1;
   ComponentName component=new ComponentName("com.samsung.android.themecenter","ThemeManagerService");
   if(mode.equals("null"))context.mPackageInfo.listener.onNullBinding(component);
   else if(mode.equals("dead"))context.mPackageInfo.listener.onBindingDied(component);
   else if(!mode.equals("timeout"))context.mPackageInfo.listener.onServiceConnected(component,service);

   return 1;
  }
  public boolean unbindService(IServiceConnection c){events.add("unbind");return true;}
 }
 static void run(String mode,String expected)throws Exception{
  SystemClock.now=0;SystemClock.step=mode.equals("timeout")?6000:0;Framework framework=new Framework(mode);ActivityManager.service=framework;
  try(RegisteredCaller caller=new RegisteredCaller()){
   try{IBinder service=caller.bind(new Intent());if(!mode.equals("success")||service!=framework.service)throw new AssertionError("Wrong binding result");}
   catch(java.io.IOException e){if(expected==null||!e.getMessage().contains(expected))throw e;}
  }
  if(!framework.context.mPackageInfo.forgotten)throw new AssertionError("Framework dispatcher leaked");
  if(!framework.released||!framework.events.get(framework.events.size()-1).equals("remove"))throw new AssertionError("Leaked provider/session");
  if(!mode.equals("start-denied")&&!mode.equals("bind-denied")&&!framework.events.contains("unbind"))throw new AssertionError("Leaked service binding");
 }
 public static void main(String[] args)throws Exception{
  android.os.Process.uid=1000;run("success",null);android.os.Process.uid=0;run("success",null);run("null","null icon-service binding");run("dead","binding_died");run("timeout","callback timed out");run("start-denied","refused to start");run("bind-denied","returned -1");
  System.out.println("PASS: production start-before-bind sequence, framework-owned callback dispatcher and root/system attribution, success/null/dead/timeout handling and provider/session/binding cleanup.");
  System.out.println("Framework simulation does not verify Samsung firmware behavior.");
 }
}

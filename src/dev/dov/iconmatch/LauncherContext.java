package dev.dov.iconmatch;
import android.content.Context;
import java.io.IOException;
import java.lang.reflect.*;

/** A fresh application context; createPackageContext inherits the system's android op identity. */
public final class LauncherContext {
 private final Object thread,apk;private final String host;private final int uid;
 private LauncherContext(Object thread,Object apk,String host,int uid){this.thread=thread;this.apk=apk;this.host=host;this.uid=uid;}
 public static LauncherContext prepare(Context system,String host,int uid)throws Exception{
  // Resolve LoadedApk while still root. This temporary inherited context is never used after setuid.
  Context inherited=system.createPackageContext(host,Context.CONTEXT_IGNORE_SECURITY);Object apk=null;
  for(Class<?> type=inherited.getClass();type!=null;type=type.getSuperclass())try{Field field=type.getDeclaredField("mPackageInfo");field.setAccessible(true);apk=field.get(inherited);break;}catch(NoSuchFieldException ignored){}
  if(apk==null)throw new IOException("Could not resolve the launcher's LoadedApk");Object thread=Class.forName("android.app.ActivityThread").getMethod("currentActivityThread").invoke(null);if(thread==null)throw new IOException("Framework thread is unavailable");return new LauncherContext(thread,apk,host,uid);
 }
 public Context activate()throws Exception{
  if(android.os.Process.myUid()!=uid)throw new IOException("Launcher UID has not been set");Class<?> impl=Class.forName("android.app.ContextImpl"),at=Class.forName("android.app.ActivityThread"),loaded=Class.forName("android.app.LoadedApk");Context context;
  try{Method create=impl.getDeclaredMethod("createAppContext",at,loaded,String.class);create.setAccessible(true);context=(Context)create.invoke(null,thread,apk,host);}
  catch(NoSuchMethodException older){Method create=impl.getDeclaredMethod("createAppContext",at,loaded);create.setAccessible(true);context=(Context)create.invoke(null,thread,apk);}
  verify(context,host,uid);return context;
 }
 public static void verify(Context context,String host,int uid)throws Exception{
  String op=(String)Context.class.getMethod("getOpPackageName").invoke(context);
  if(android.os.Process.myUid()!=uid||context.getApplicationInfo().uid!=uid||!host.equals(context.getPackageName())||!host.equals(op)||context.getAttributionSource().getUid()!=uid||!host.equals(context.getAttributionSource().getPackageName()))throw new IOException("Launcher context identity mismatch: package="+context.getPackageName()+", opPackage="+op+", attribution="+context.getAttributionSource().getPackageName()+", uid="+context.getAttributionSource().getUid());
 }
}

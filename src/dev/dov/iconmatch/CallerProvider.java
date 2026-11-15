package dev.dov.iconmatch;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import org.lsposed.hiddenapibypass.HiddenApiBypass;
import java.util.*;

/** Private root bridge to this app's own registered caller and callback. */
public final class CallerProvider extends ContentProvider {
 private final Map<String,ServiceCallback> sessions=new HashMap<>();
 public boolean onCreate(){return true;}
 public Bundle call(String method,String arg,Bundle extras){
  int uid=Binder.getCallingUid();if(uid!=0&&uid!=1000&&uid!=android.os.Process.myUid())throw new SecurityException("Private caller bridge");
  Bundle result=new Bundle();
  try{
   synchronized(sessions){
    if("service_status".equals(method)){ServiceCallback session=sessions.get(arg);if(session==null)throw new IllegalStateException("The service connection expired.");return session.snapshot();}
    if("release_service".equals(method)){ServiceCallback old=sessions.remove(arg);if(old!=null)old.close();return result;}
    if(!"prepare_service".equals(method))throw new IllegalArgumentException("Unknown private bridge method.");
    long now=SystemClock.elapsedRealtime();Iterator<ServiceCallback> iterator=sessions.values().iterator();while(iterator.hasNext()){ServiceCallback old=iterator.next();if(now-old.created>60000){old.close();iterator.remove();}}
    if(sessions.size()>=8)throw new IllegalStateException("Too many pending service connections.");
    Class<?> type=Class.forName("android.app.ActivityThread");Object thread,application;
    try{thread=type.getMethod("currentActivityThread").invoke(null);application=type.getMethod("getApplicationThread").invoke(thread);}
    catch(ReflectiveOperationException blocked){thread=HiddenApiBypass.invoke(type,null,"currentActivityThread");application=HiddenApiBypass.invoke(type,thread,"getApplicationThread");}
    String token=UUID.randomUUID().toString();ServiceCallback callback=new ServiceCallback(getContext());sessions.put(token,callback);
    result.putBinder("application_thread",((IInterface)application).asBinder());result.putBinder("connection",callback.binder);result.putString("token",token);
   }
  }catch(Throwable error){result.putString("error",Failure.message(error));}
  return result;
 }
 public Cursor query(Uri uri,String[] a,String b,String[] c,String d){return null;}
 public String getType(Uri uri){return null;}
 public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
 public int update(Uri uri,ContentValues values,String selection,String[] args){throw new UnsupportedOperationException();}
 public int delete(Uri uri,String selection,String[] args){throw new UnsupportedOperationException();}
}

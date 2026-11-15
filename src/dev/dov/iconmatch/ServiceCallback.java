package dev.dov.iconmatch;
import android.content.*;
import android.os.*;
import org.lsposed.hiddenapibypass.HiddenApiBypass;
import java.lang.reflect.Field;

/** Android's own LoadedApk dispatcher decodes the device's IServiceConnection protocol. */
public final class ServiceCallback implements ServiceConnection,AutoCloseable {
 private volatile IBinder service;private volatile String status="pending",component="",descriptor="";
 final long created=SystemClock.elapsedRealtime();private final Context context;private final Object loaded;final IBinder binder;
 public ServiceCallback(Context supplied)throws Exception{
  Context base=supplied;while(base instanceof ContextWrapper)base=((ContextWrapper)base).getBaseContext();context=base;
  Object found=null;for(Field field:HiddenApiBypass.getInstanceFields(base.getClass()))if(field.getName().equals("mPackageInfo")){field.setAccessible(true);found=field.get(base);break;}
  if(found==null)throw new IllegalStateException("The app's LoadedApk dispatcher is unavailable.");loaded=found;
  Object dispatcher=HiddenApiBypass.invoke(loaded.getClass(),loaded,"getServiceDispatcher",this,context,new Handler(Looper.getMainLooper()),1L);binder=((IInterface)dispatcher).asBinder();
 }
 public void onServiceConnected(ComponentName name,IBinder incoming){component=name.flattenToShortString();service=incoming;try{descriptor=incoming.getInterfaceDescriptor();}catch(Exception ignored){}status=incoming.isBinderAlive()?"connected":"dead_binder";}
 public void onServiceDisconnected(ComponentName name){component=name.flattenToShortString();service=null;status="disconnected";}
 public void onBindingDied(ComponentName name){component=name.flattenToShortString();service=null;status="binding_died";}
 public void onNullBinding(ComponentName name){component=name.flattenToShortString();service=null;status="null_binding";}
 Bundle snapshot(){Bundle out=new Bundle();out.putString("status",status);out.putString("component",component);out.putString("descriptor",descriptor);if(service!=null)out.putBinder("service",service);return out;}
 public void close(){try{HiddenApiBypass.invoke(loaded.getClass(),loaded,"forgetServiceDispatcher",context,this);}catch(Throwable ignored){}}
}

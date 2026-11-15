package dev.dov.iconmatch;
import android.content.Context;
import android.os.Looper;
public final class RootEnvironment {
 public static Context context()throws Exception{
  try{Class<?> vm=Class.forName("dalvik.system.VMRuntime");Object runtime=vm.getDeclaredMethod("getRuntime").invoke(null);vm.getDeclaredMethod("setHiddenApiExemptions",String[].class).invoke(runtime,(Object)new String[]{"L"});}catch(Throwable ignored){}
  if(Looper.myLooper()==null){if(Looper.getMainLooper()==null)Looper.prepareMainLooper();else Looper.prepare();}
  Class<?> cls=Class.forName("android.app.ActivityThread");Object thread=null;
  try{thread=cls.getMethod("currentActivityThread").invoke(null);}catch(Throwable ignored){}
  if(thread==null){try{thread=cls.getMethod("systemMain").invoke(null);}catch(Throwable original){java.lang.reflect.Constructor<?> ctor=cls.getDeclaredConstructor();ctor.setAccessible(true);thread=ctor.newInstance();}}
  return (Context)cls.getMethod("getSystemContext").invoke(thread);
 }
}

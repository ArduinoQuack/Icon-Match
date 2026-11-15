package android.app;import android.content.*;import android.content.pm.ApplicationInfo;public final class ContextImpl extends Context{
 private final LoadedApk mPackageInfo;private final String op;private final AttributionSource attribution;
 public ContextImpl(String pkg,int uid,String op){mPackageInfo=new LoadedApk(pkg,uid);this.op=op;attribution=new AttributionSource(android.os.Process.myUid(),op);}
 public Context createPackageContext(String pkg,int flags){return new ContextImpl(pkg,10158,op);}
 static ContextImpl createAppContext(ActivityThread thread,LoadedApk apk,String op){return new ContextImpl(apk.pkg,apk.uid,op);}
 public String getPackageName(){return mPackageInfo.pkg;}public String getOpPackageName(){return op;}public ApplicationInfo getApplicationInfo(){return new ApplicationInfo(mPackageInfo.uid);}public AttributionSource getAttributionSource(){return attribution;}
}

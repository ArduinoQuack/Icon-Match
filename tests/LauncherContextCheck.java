import dev.dov.iconmatch.LauncherContext;import android.content.Context;import android.app.ContextImpl;import java.io.IOException;
public final class LauncherContextCheck{
 public static void main(String[] args)throws Exception{String host="com.sec.android.app.launcher";int uid=10158;android.os.Process.uid=0;Context system=new ContextImpl("android",1000,"android"),inherited=system.createPackageContext(host,2);LauncherContext prepared=LauncherContext.prepare(system,host,uid);
  try{prepared.activate();throw new AssertionError("Wrong process UID accepted");}catch(IOException expected){}
  android.os.Process.uid=uid;
  if(!host.equals(inherited.getPackageName())||!"android".equals(inherited.getOpPackageName()))throw new AssertionError("Regression fixture is not inherited framework identity");
  try{LauncherContext.verify(inherited,host,uid);throw new AssertionError("Stale android attribution accepted");}catch(IOException expected){}
  Context fresh=prepared.activate();LauncherContext.verify(fresh,host,uid);if(!host.equals(fresh.getAttributionSource().getPackageName())||fresh.getAttributionSource().getUid()!=uid)throw new AssertionError("Fresh context has stale attribution");
  System.out.println("PASS: reproduced android op-package inheritance at UID 10158; fresh app context matches package, op-package, attribution and application UID; wrong UID/stale context rejected before service access.");
 }
}

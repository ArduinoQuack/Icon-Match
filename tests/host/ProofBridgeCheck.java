import android.app.*;import android.content.*;import android.os.*;import dev.dov.iconmatch.ProofBridge;import java.util.*;
public final class ProofBridgeCheck {
 public static final class Holder{public IContentProvider provider;Holder(IContentProvider provider){this.provider=provider;}}
 public static final class Framework implements IActivityManager,IContentProvider{
  final List<String> calls=new ArrayList<>();boolean fail,absent;
  public Object getContentProviderExternal(String auth,int user,IBinder token,String tag){if(!auth.equals(ProofBridge.AUTH)||user!=0||token==null)throw new AssertionError("Invalid external acquisition");calls.add("acquire");return absent?null:new Holder(this);}
  public void removeContentProviderExternalAsUser(String auth,IBinder token,int user){calls.add("release");}
  public Bundle call(AttributionSource source,String auth,String method,String pkg,Bundle extras)throws Exception{calls.add("verify");if(source.uid!=0||!"root".equals(source.pkg))throw new AssertionError("Wrong root attribution");if(!auth.equals(ProofBridge.AUTH)||!method.equals("verify")||!pkg.equals("net.gsantner.markor")||!extras.getString("backend").equals("files"))throw new AssertionError("Wrong proof request");if(fail)throw new java.io.IOException("provider failed");Bundle out=new Bundle();out.putString("result","verified");return out;}
  public ComponentName startService(IApplicationThread t,Intent i,String a,boolean b,String c,String d,int e){throw new AssertionError("Unexpected app-thread service binding");}
  public int bindServiceInstance(IApplicationThread t,IBinder b,Intent i,String s,IServiceConnection c,long f,String x,String p,int u){throw new AssertionError("Unexpected app-thread service binding");}
  public boolean unbindService(IServiceConnection c){throw new AssertionError("Unexpected binding");}
 }
 public static void main(String[] args)throws Exception{android.os.Process.uid=0;Framework f=new Framework();ActivityManager.service=f;if(!ProofBridge.verify("net.gsantner.markor","files").equals("verified"))throw new AssertionError("Lost proof");if(!f.calls.equals(Arrays.asList("acquire","verify","release")))throw new AssertionError("Leaked reference");f.calls.clear();f.fail=true;try{ProofBridge.verify("net.gsantner.markor","files");throw new AssertionError("Failure accepted");}catch(java.lang.reflect.InvocationTargetException expected){}if(!f.calls.equals(Arrays.asList("acquire","verify","release")))throw new AssertionError("Failure leaked provider");android.os.Process.uid=10158;try{ProofBridge.verify("net.gsantner.markor","files");throw new AssertionError("Non-root bridge accepted");}catch(SecurityException expected){}
  System.out.println("PASS: production external-provider bridge uses root attribution, fixed private authority and no fake application thread; releases provider on success/failure; rejects non-root callers.");
 }
}

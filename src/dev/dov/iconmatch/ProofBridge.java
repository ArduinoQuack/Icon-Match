package dev.dov.iconmatch;
import android.content.AttributionSource;
import android.os.*;
import java.io.IOException;
import java.lang.reflect.*;

/** External-provider access, like Android's content command; no unregistered app-thread impersonation. */
public final class ProofBridge {
 public static final String AUTH="dev.dov.iconmatch.proof";
 public static String verify(String target,String backend)throws Exception{
  if(android.os.Process.myUid()!=0)throw new SecurityException("Root proof bridge only");IconFileNames.of(target,java.util.Collections.emptyList());
  Class<?> am=Class.forName("android.app.ActivityManager"),api=Class.forName("android.app.IActivityManager");Method get=am.getDeclaredMethod("getService");get.setAccessible(true);Object manager=get.invoke(null);IBinder hold=new Binder();boolean acquired=false;
  try{Object holder=api.getMethod("getContentProviderExternal",String.class,int.class,IBinder.class,String.class).invoke(manager,AUTH,0,hold,"Icon Match icon proof");if(holder==null)throw new IOException("The registered icon verifier could not start");acquired=true;
   Field field=holder.getClass().getField("provider");field.setAccessible(true);Object provider=field.get(holder);if(provider==null)throw new IOException("The icon verifier returned no provider");
   AttributionSource source=new AttributionSource.Builder(0).setPackageName("root").build();Bundle extras=new Bundle();extras.putString("backend",backend);
   Bundle result=(Bundle)Class.forName("android.content.IContentProvider").getMethod("call",AttributionSource.class,String.class,String.class,String.class,Bundle.class).invoke(provider,source,AUTH,"verify",target,extras);
   if(result==null||result.getString("result")==null)throw new IOException("The registered icon verifier returned no proof");return result.getString("result");
  }finally{if(acquired)try{api.getMethod("removeContentProviderExternalAsUser",String.class,IBinder.class,int.class).invoke(manager,AUTH,hold,0);}catch(Exception ignored){}}
 }
}

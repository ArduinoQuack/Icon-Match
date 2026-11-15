package dev.dov.iconmatch;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import java.util.concurrent.*;
import org.json.JSONObject;
import org.lsposed.hiddenapibypass.HiddenApiBypass;

/** Android starts and registers this private process before it uses Settings or launcher APIs. */
public final class IconProofProvider extends ContentProvider {
 private HandlerThread worker;private Handler handler;
 public boolean onCreate(){HiddenApiBypass.addHiddenApiExemptions("L");worker=new HandlerThread("iconmatch-proof");worker.start();handler=new Handler(worker.getLooper());return true;}
 public Bundle call(String method,String arg,Bundle extras){
  int uid=Binder.getCallingUid();if(uid!=0&&uid!=android.os.Process.myUid())throw new SecurityException("Private icon proof bridge");if(!"verify".equals(method))throw new IllegalArgumentException("Unknown proof request");
  long identity=Binder.clearCallingIdentity();FutureTask<JSONObject> task=null;
  try{IconFileNames.of(arg,java.util.Collections.emptyList());String backend=extras==null?"files":extras.getString("backend","files");if(!backend.equals("files")&&!backend.equals("resources"))throw new IllegalArgumentException("Unknown proof backend");
   final String target=arg;final String route=backend;task=new FutureTask<>(()->LauncherIconProbe.verify(getContext(),target,route));if(!handler.post(task))throw new IllegalStateException("Icon verifier is shutting down");Bundle result=new Bundle();result.putString("result",task.get(12,TimeUnit.SECONDS).toString());return result;
  }catch(Throwable error){if(task!=null)task.cancel(true);Bundle result=new Bundle();try{result.putString("result",new JSONObject().put("ok",false).put("verified",false).put("stage","registered-provider").put("error",Failure.message(error)).put("detail",Failure.detail(error)).toString());}catch(Exception ignored){}return result;}
  finally{Binder.restoreCallingIdentity(identity);}
 }
 public void shutdown(){if(worker!=null)worker.quitSafely();super.shutdown();}
 public Cursor query(Uri uri,String[] a,String b,String[] c,String d){throw new UnsupportedOperationException();}
 public String getType(Uri uri){return null;}public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
 public int update(Uri uri,ContentValues values,String selection,String[] args){throw new UnsupportedOperationException();}
 public int delete(Uri uri,String selection,String[] args){throw new UnsupportedOperationException();}
}

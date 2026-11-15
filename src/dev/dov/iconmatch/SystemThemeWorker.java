package dev.dov.iconmatch;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.system.Os;
import android.util.Base64;
import org.json.*;
import java.io.*;

/** Root-launched child drops to the theme service's system UID before opening Binder. */
public final class SystemThemeWorker {
 static void reply(JSONObject message){System.out.println("ICONMATCH_WORKER="+message);System.out.flush();}
 public static void main(String[] args){try{
  if(android.os.Process.myUid()!=0||args.length!=0)throw new SecurityException("Invalid theme-worker launch");
  try{Os.class.getMethod("setgroups",int[].class).invoke(null,(Object)new int[0]);}catch(NoSuchMethodException ignored){}
  Os.setgid(1000);Os.setuid(1000);if(android.os.Process.myUid()!=1000)throw new SecurityException("System UID was not set");
  Context context=RootEnvironment.context();
  new Thread(()->{try(ThemeProtocol protocol=new ThemeProtocol(context);BufferedReader reader=new BufferedReader(new InputStreamReader(System.in,"UTF-8"))){
   protocol.connect();reply(new JSONObject().put("ok",true).put("uid",android.os.Process.myUid()).put("stage","connected"));
   String line;while((line=reader.readLine())!=null){if(line.length()>900000)throw new IOException("Theme command too large");JSONObject request=new JSONObject(line);String action=request.getString("action");if(action.equals("close"))break;
    if(action.equals("add")){
     String pkg=request.getString("package");if(!pkg.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))throw new SecurityException("Invalid icon package");byte[] png=Base64.decode(request.getString("png"),Base64.NO_WRAP);if(png.length>512000)throw new IOException("Icon data too large");Bitmap icon=BitmapFactory.decodeByteArray(png,0,png.length);if(icon==null||icon.getWidth()>512||icon.getHeight()>512)throw new IOException("Invalid icon data");try{protocol.add(pkg,icon);}finally{icon.recycle();}
    }else if(action.equals("refresh"))protocol.refresh();else throw new SecurityException("Unknown theme action");
    reply(new JSONObject().put("ok",true).put("stage",action));
   }
  }catch(Throwable error){try{reply(new JSONObject().put("ok",false).put("message",Failure.message(error)).put("detail",Failure.detail(error)));}catch(Exception ignored){}}finally{System.exit(0);}},"iconmatch-system-theme").start();
  Looper.loop();
 }catch(Throwable error){try{reply(new JSONObject().put("ok",false).put("message",Failure.message(error)).put("detail",Failure.detail(error)));}catch(Exception ignored){}System.exit(1);}}
}

package dev.dov.iconmatch;
import android.graphics.Bitmap;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.util.concurrent.*;

/** Keeps privileged file backup in the root parent; only Samsung calls run as UID 1000. */
public final class SystemThemeBridge implements AutoCloseable {
 private Process child;private BufferedWriter input;private final BlockingQueue<String> messages=new LinkedBlockingQueue<>();private final StringBuilder diagnostics=new StringBuilder();
 public void connect()throws Exception{
  File helper=new File(System.getenv("CLASSPATH")==null?System.getProperty("java.class.path"):System.getenv("CLASSPATH")).getCanonicalFile();File folder=helper.getParentFile();if(!helper.getName().equals("helper.jar")||!folder.getPath().startsWith("/data/local/tmp/iconmatch."))throw new SecurityException("Unexpected helper staging path.");
  android.system.Os.chown(folder.getAbsolutePath(),0,1000);android.system.Os.chmod(folder.getAbsolutePath(),0750);
  child=new ProcessBuilder("/system/bin/app_process","/system/bin","dev.dov.iconmatch.SystemThemeWorker").redirectErrorStream(true).start();
  input=new BufferedWriter(new OutputStreamWriter(child.getOutputStream(),"UTF-8"));
  Thread reader=new Thread(()->{try(BufferedReader lines=new BufferedReader(new InputStreamReader(child.getInputStream(),"UTF-8"))){String line;while((line=lines.readLine())!=null){int at=line.indexOf("ICONMATCH_WORKER=");if(at>=0)messages.offer(line.substring(at+17));else synchronized(diagnostics){if(diagnostics.length()<6000)diagnostics.append(line).append('\n');}}}catch(IOException ignored){}finally{messages.offer("{\"ok\":false,\"message\":\"System theme worker exited.\"}");}},"iconmatch-theme-replies");reader.setDaemon(true);reader.start();response(16000);
 }
 private void response(long timeout)throws Exception{String line=messages.poll(timeout,TimeUnit.MILLISECONDS);if(line==null)throw new IOException("System theme worker timed out. "+diagnostics);JSONObject result=new JSONObject(line);if(!result.optBoolean("ok"))throw new IOException(result.optString("message")+"\n"+result.optString("detail")+"\n"+diagnostics);}
 private void command(JSONObject value)throws Exception{input.write(value.toString());input.newLine();input.flush();response(6000);}
 public void add(String target,Bitmap icon)throws Exception{ByteArrayOutputStream png=new ByteArrayOutputStream();icon.compress(Bitmap.CompressFormat.PNG,100,png);command(new JSONObject().put("action","add").put("package",target).put("png",Base64.encodeToString(png.toByteArray(),Base64.NO_WRAP)));}
 public void refresh()throws Exception{command(new JSONObject().put("action","refresh"));}
 public void close(){try{if(input!=null){input.write("{\"action\":\"close\"}\n");input.flush();input.close();}}catch(Exception ignored){}try{if(child!=null&&!child.waitFor(1200,TimeUnit.MILLISECONDS))child.destroy();}catch(Exception ignored){if(child!=null)child.destroy();}}
}

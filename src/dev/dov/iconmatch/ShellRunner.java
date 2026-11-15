package dev.dov.iconmatch;
import java.io.*;
import java.util.concurrent.TimeUnit;
public final class ShellRunner {
 public static final class Result {public final int code;public final String text;public final boolean timeout;Result(int c,String t,boolean x){code=c;text=t;timeout=x;}}
 public static Result run(String[] command,long timeout)throws Exception{
  Process process=new ProcessBuilder(command).redirectErrorStream(true).start();ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  Thread reader=new Thread(()->{try(InputStream in=process.getInputStream()){byte[] data=new byte[4096];int n;while((n=in.read(data))!=-1){synchronized(bytes){if(bytes.size()<262144)bytes.write(data,0,Math.min(n,262144-bytes.size()));}}}catch(IOException ignored){}});reader.setDaemon(true);reader.start();
  boolean done;
  try{done=process.waitFor(timeout,TimeUnit.MILLISECONDS);}catch(InterruptedException cancelled){process.destroy();throw cancelled;}
  if(!done)process.destroy();reader.join(1000);String text;synchronized(bytes){text=bytes.toString("UTF-8");}
  return new Result(done?process.exitValue():-1,text,!done);
 }
 public static String quote(String text){return "'"+text.replace("'","'\\''")+"'";}
 public static String result(String output){String prefix="ICONMATCH_RESULT=";for(String line:output.split("[\\r\\n]+")){int at=line.indexOf(prefix);if(at>=0)return line.substring(at+prefix.length()).trim();}return null;}
}

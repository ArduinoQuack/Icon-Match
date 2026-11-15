package dev.dov.iconmatch;
import android.app.job.*;
import java.util.concurrent.ConcurrentHashMap;

public final class IconJob extends JobService {
 private static final WorkGate gate=new WorkGate();
 private static final RetryGate retries=new RetryGate();
 private final ConcurrentHashMap<Integer,Thread> running=new ConcurrentHashMap<>();
 public static boolean requestIfRunning(){return gate.request();}
 public static void retry(android.content.Context context){retries.request(()->Jobs.scheduleRetry(context));}
 public static void cancelRetry(){retries.cancel();}
 public boolean onStartJob(JobParameters parameters){
  if(!gate.begin())return false;
  retries.started();
  Thread worker=new Thread(()->{
   boolean drained=false,follow=false;
   try{
    do{
     if(getSharedPreferences("settings",0).getBoolean("auto",false))InstallWatchService.enable(this);
     IconEngine.run(this);
     if(Thread.currentThread().isInterrupted())return;
    }while(gate.again());drained=true;
    getSharedPreferences("settings",0).edit().putString("last_error","").putLong("last_run",System.currentTimeMillis()).apply();
   }catch(Exception error){getSharedPreferences("settings",0).edit().putString("last_error",String.valueOf(error.getMessage())).apply();Jobs.notice(this,"Open the app to finish icon setup.");}
   finally{
    if(!drained)follow=gate.failed();running.remove(parameters.getJobId(),Thread.currentThread());jobFinished(parameters,false);retries.finished(()->Jobs.scheduleRetry(this));if(follow)Jobs.kick(this);
   }
  },"iconmatch-work");running.put(parameters.getJobId(),worker);worker.start();return true;
 }
 public boolean onStopJob(JobParameters parameters){Thread worker=running.remove(parameters.getJobId());if(worker!=null)worker.interrupt();return true;}
}

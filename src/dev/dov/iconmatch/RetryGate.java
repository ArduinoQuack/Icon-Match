package dev.dov.iconmatch;
/** A retry must not replace the JobScheduler job that is still processing the queue. */
public final class RetryGate {
 private int workers;private boolean requested;
 public synchronized void started(){workers++;}
 public synchronized void request(Runnable schedule){if(workers>0)requested=true;else schedule.run();}
 public synchronized void finished(Runnable schedule){if(workers<=0)throw new IllegalStateException("No active worker");workers--;if(workers==0&&requested){requested=false;schedule.run();}}
 public synchronized void cancel(){requested=false;}
}

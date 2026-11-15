package dev.dov.iconmatch;
/** Shared batch eligibility and progress rules; pack coverage is not proof of application. */
public final class BatchPolicy {
 public static boolean excluded(String status){return "locked".equals(status)||"restored".equals(status);}
 public static boolean working(String status){return "queued".equals(status)||"ready".equals(status)||"generating".equals(status)||"reviewing".equals(status)||"applying".equals(status);}
 public static boolean queue(String status){return !excluded(status)&&!working(status);}
 public static final class Counts {
  public int total,applied,pending,attention,skipped;
  public void add(String status){total++;if("applied".equals(status))applied++;else if(excluded(status)||"removed".equals(status))skipped++;else if(working(status))pending++;else attention++;}
  public boolean running(){return pending>0;}
 }
}

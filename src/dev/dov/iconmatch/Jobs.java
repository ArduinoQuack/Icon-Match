package dev.dov.iconmatch;

import android.app.*;
import android.app.job.*;
import android.content.*;

public final class Jobs {
    private static JobScheduler scheduler(Context context){return (JobScheduler)context.getSystemService(Context.JOB_SCHEDULER_SERVICE);}
    private static JobInfo.Builder job(Context context,int id){return new JobInfo.Builder(id,new ComponentName(context,IconJob.class));}
    public static void kick(Context context){if(IconJob.requestIfRunning())return;scheduler(context).schedule(job(context,4810).setMinimumLatency(0).setOverrideDeadline(2000).build());}
    public static void periodic(Context context){scheduler(context).schedule(job(context,4811).setPersisted(true).setPeriodic(15*60*1000L).build());}
    public static void retry(Context context){IconJob.retry(context);}
    static void scheduleRetry(Context context){scheduler(context).schedule(job(context,4812).setMinimumLatency(15*60*1000L).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setBackoffCriteria(15*60*1000L,JobInfo.BACKOFF_POLICY_EXPONENTIAL).build());}
    public static void cancel(Context context){IconJob.cancelRetry();for(int id:new int[]{4810,4811,4812})scheduler(context).cancel(id);}
    public static void notice(Context context,String message){
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.createNotificationChannel(new NotificationChannel("iconmatch","Icon Match status",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(context,0,new Intent(context,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        try{manager.notify(4810,new Notification.Builder(context,"iconmatch").setSmallIcon(android.R.drawable.ic_menu_manage).setContentTitle("Icon Match").setContentText(message).setContentIntent(open).setAutoCancel(true).build());}catch(SecurityException ignored){}
    }
}

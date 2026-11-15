package dev.dov.iconmatch;
import android.content.*;
public final class BootReceiver extends BroadcastReceiver{
    public void onReceive(Context context,Intent event){if((Intent.ACTION_BOOT_COMPLETED.equals(event.getAction())||Intent.ACTION_MY_PACKAGE_REPLACED.equals(event.getAction()))&&context.getSharedPreferences("settings",0).getBoolean("auto",false)){InstallWatchService.enable(context);Jobs.periodic(context);Jobs.kick(context);}}
}

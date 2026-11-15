package dev.dov.iconmatch;
import android.content.*;
public final class EventReceiver extends BroadcastReceiver{
    public void onReceive(Context context,Intent event){
        if(!"dev.dov.iconmatch.PACKAGES_CHANGED".equals(event.getAction())||!context.getSharedPreferences("settings",0).getBoolean("auto",false))return;
        String pkg=event.getStringExtra("package"),change=event.getStringExtra("event");
        if(pkg!=null&&pkg.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")&&!event.getBooleanExtra("replacing",false)){
            try(AppDb db=new AppDb(context)){
                if(Intent.ACTION_PACKAGE_REMOVED.equals(change)){if(db.known(pkg))db.state(pkg,"removed","",0,false);}
                else if(Intent.ACTION_PACKAGE_ADDED.equals(change)&&!pkg.equals(context.getPackageName())&&!pkg.equals(PackCatalog.PACK)){
                    try{String label=context.getPackageManager().getApplicationLabel(context.getPackageManager().getApplicationInfo(pkg,0)).toString();db.queue(pkg,label);}catch(Exception ignored){}
                }
            }
        }
        Jobs.kick(context);
    }
}

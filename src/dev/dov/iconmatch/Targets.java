package dev.dov.iconmatch;

import android.content.*;
import android.content.pm.*;
import java.util.*;

public final class Targets {
    public final String label, pkg; public final ComponentName component;
    Targets(String label, ComponentName component) { this.label=label; this.component=component; pkg=component.getPackageName(); }
    public static List<Targets> list(Context context) {
        Map<String,Targets> unique = new HashMap<>();
        for (ResolveInfo info : context.getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            String pkg=info.activityInfo.packageName;
            if (pkg.equals(PackCatalog.PACK)) continue;
            if (!unique.containsKey(pkg)) unique.put(pkg,new Targets(info.loadLabel(context.getPackageManager()).toString(),new ComponentName(pkg,info.activityInfo.name)));
        }
        List<Targets> out=new ArrayList<>(unique.values()); out.sort((a,b)->a.label.compareToIgnoreCase(b.label)); return out;
    }
}

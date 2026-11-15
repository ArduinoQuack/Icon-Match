package dev.dov.iconmatch;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.net.*;
import org.json.JSONObject;
import java.io.*;
import java.nio.channels.*;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;

public final class IconEngine {
    public static File ready(Context context,String pkg){return new File(new File(context.getFilesDir(),"ready"),pkg+".png");}
    public static void baseline(Context context) { try(AppDb db=new AppDb(context)){for(Targets target:Targets.list(context))db.baseline(target.pkg,target.label);} }
    public static void run(Context context) throws Exception {
        try(RandomAccessFile f=new RandomAccessFile(new File(context.getFilesDir(),"engine.lock"),"rw");FileChannel channel=f.getChannel()) {
            FileLock lock; try {lock=channel.tryLock();}catch(OverlappingFileLockException busy){return;}
            if(lock==null)return;
            try {
                PackCatalog pack=new PackCatalog(context);
                Map<String,Targets> installed=new HashMap<>();
                for(Targets target:Targets.list(context))installed.put(target.pkg,target);
                boolean automatic=context.getSharedPreferences("settings",0).getBoolean("auto",false);
                try(AppDb db=new AppDb(context)) {
                    if(automatic)for(Targets target:installed.values())if(!db.known(target.pkg)||"removed".equals(db.row(target.pkg).status))db.queue(target.pkg,target.label);
                    List<AppDb.Row> rows=db.rows();
                    // Apply ready/cached pack artwork before spending time on missing AI logos.
                    rows.sort(java.util.Comparator.comparingInt(row->{Targets t=installed.get(row.pkg);return ready(context,row.pkg).isFile()||(t!=null&&pack.lookup(t.component,t.label)!=null)?0:1;}));
                    for(AppDb.Row row:rows) {
                        if(Thread.currentThread().isInterrupted())return;
                        Targets target=installed.get(row.pkg);
                        if(target==null){db.state(row.pkg,"removed","",0,false);continue;}
                        if(Arrays.asList("restored","removed","needs_review","locked").contains(row.status)||row.retry>System.currentTimeMillis())continue;
                        boolean cachedArtwork=ready(context,row.pkg).isFile()||pack.lookup(target.component,target.label)!=null;
                        if(LauncherRefreshPlan.flushBefore(cachedArtwork,!pendingRefresh(context).isEmpty()))finishRefresh(context,db);
                        process(context,db,pack,target,row);
                        if(LauncherRefreshPlan.flushAfter(pendingRefresh(context).size()))finishRefresh(context,db);
                    }
                    finishRefresh(context,db);
                }
            } finally {lock.release();}
        }
    }
    private static Set<String> pendingRefresh(Context context){return new HashSet<>(context.getSharedPreferences("settings",0).getStringSet("launcher_refresh_pending",Collections.emptySet()));}
    private static boolean finishingRefresh(AppDb.Row row){return row!=null&&(row.status.equals("applying")||row.status.equals("apply_error")&&row.error.startsWith("The image was verified, but home screen refresh needs retrying:"));}
    private static void finishRefresh(Context context,AppDb db)throws Exception{
        Set<String> targets=pendingRefresh(context);if(targets.isEmpty())return;
        try{JSONObject result=RootClient.call(context,"refresh","dev.dov.iconmatch");if(!result.optBoolean("themeChanged"))throw new IOException("One UI's icon theme was not refreshed");
            for(String pkg:targets){AppDb.Row row=db.row(pkg);if(finishingRefresh(row))db.state(pkg,"applied","",0,false);}
        }catch(Exception refresh){for(String pkg:targets){AppDb.Row row=db.row(pkg);if(finishingRefresh(row))db.state(pkg,"apply_error","The image was verified, but home screen refresh needs retrying: "+ProviderConfig.redact(context,refresh.getMessage()),System.currentTimeMillis()+15*60*1000L,false);}Jobs.retry(context);}
    }
    private static void process(Context context,AppDb db,PackCatalog pack,Targets target,AppDb.Row row) throws Exception {
        String source=OriginalIcons.identity(context,target);
        File output=ready(context,target.pkg);
        boolean force=context.getSharedPreferences("settings",0).getBoolean("force_ai_"+target.pkg,false);
        if(!force&&row.status.equals("applied")&&row.source.equals(source)&&row.style.equals(pack.styleHash)&&output.isFile()){return;}
        boolean legacyCache=!row.source.startsWith("apk:")&&row.source.matches("[0-9a-f]{64}");
        boolean cached=!force&&(row.source.equals(source)||legacyCache)&&row.style.equals(pack.styleHash)&&output.isFile();
        if(cached&&legacyCache){OriginalIcons.Snapshot input=OriginalIcons.load(context,target,256);try{StyleRenderer.save(input.image,OriginalIcons.cached(context,target.pkg));}finally{input.image.recycle();if(input.monochrome!=null)input.monochrome.recycle();}db.generated(target.pkg,source,pack.styleHash,row.kind);}
        Bitmap original=null,monochrome=null;
        if(!cached) {
            try {
                OriginalIcons.Snapshot input=OriginalIcons.load(context,target,256);original=input.image;monochrome=input.monochrome;StyleRenderer.save(original,OriginalIcons.cached(context,target.pkg));
                String reference=context.getSharedPreferences("settings",0).getString("reference_"+target.pkg,""),chosenDrawable=context.getSharedPreferences("settings",0).getString("drawable_"+target.pkg,"");
                String drawable=force?null:pack.lookup(target.component,target.label),kind;
                if(!force&&!chosenDrawable.isEmpty()){
                    if(!pack.hasIcon(chosenDrawable))throw new IOException("The chosen icon is no longer in OneGlass.");drawable=chosenDrawable;
                }else if(!force&&!reference.isEmpty()){
                    Targets chosen=null;for(Targets candidate:Targets.list(context))if(candidate.pkg.equals(reference)){chosen=candidate;break;}
                    if(chosen==null||(drawable=pack.lookup(chosen.component,chosen.label))==null)throw new IOException("The chosen icon is no longer installed.");
                }
                Bitmap prepared;
                if(drawable!=null){prepared=pack.read(drawable);kind="OneGlass";}
                else {
                    Bitmap glyph;
                    File savedVector=new File(context.getFilesDir(),"vectors/"+target.pkg+".json");
                    if(!force&&target.pkg.equals("com.pnc.ecommerce.mobile")){glyph=StyleRenderer.generatedPnc(context);kind="AI logo · GPT-6.1 Sol";}
                    else if(!force&&row.source.equals(source)&&savedVector.isFile()){
                        glyph=StyleRenderer.vector(new JSONObject(new String(java.nio.file.Files.readAllBytes(savedVector.toPath()),"UTF-8")));kind="AI vector logo";
                    }
                    else if(!force&&(glyph=monochrome)!=null){kind="Original monochrome logo";}
                    else {
                        if(!KeyStoreSecret.configured(context)){db.state(target.pkg,"waiting_ai","AI setup is needed for this logo.",0,false);return;}
                        ConnectivityManager network=(ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
                        if(network.getActiveNetwork()==null){db.state(target.pkg,"waiting_network","Will generate when internet is available.",0,false);Jobs.retry(context);return;}
                        if(row.attempts>=3){db.state(target.pkg,"needs_review","AI could not produce a valid logo after three attempts. Select the app to retry.",0,false);return;}
                        if(!reserveAiCall(context)){db.state(target.pkg,"daily_limit","Daily AI limit reached. Work resumes tomorrow.",System.currentTimeMillis()+60*60*1000L,false);return;}
                        db.state(target.pkg,"generating","",0,true);
                        JSONObject design=new AiClient(context).generate(target.label,target.pkg,original,pack.examples());
                        glyph=StyleRenderer.vector(design);kind="AI vector logo";
                        Bitmap candidate=StyleRenderer.compose(pack.frame,glyph);
                        AppDb.Row latest=db.row(target.pkg);if(latest!=null&&latest.status.equals("locked")){candidate.recycle();glyph.recycle();return;}
                        db.state(target.pkg,"reviewing","",0,false);
                        try{new AiClient(context).verify(original,candidate,pack.examples());}finally{candidate.recycle();}
                        File vector=new File(context.getFilesDir(),"vectors/"+target.pkg+".json");vector.getParentFile().mkdirs();
                        try(FileOutputStream out=new FileOutputStream(vector)){out.write(design.toString().getBytes("UTF-8"));}
                    }
                    prepared=StyleRenderer.compose(pack.frame,glyph);glyph.recycle();
                }
                if(prepared==null)throw new IOException("The icon resource could not be rendered.");
                AppDb.Row current=db.row(target.pkg);if(current!=null&&Arrays.asList("locked","restored").contains(current.status)){prepared.recycle();return;}
                StyleRenderer.save(prepared,output);prepared.recycle();db.generated(target.pkg,source,pack.styleHash,kind);
                context.getSharedPreferences("settings",0).edit().remove("force_ai_"+target.pkg).apply();
            } catch(Exception error) {
                AppDb.Row latest=db.row(target.pkg);if(latest!=null&&Arrays.asList("locked","restored").contains(latest.status))return;
                db.state(target.pkg,"retry",error.getMessage(),System.currentTimeMillis()+15*60*1000L,false);Jobs.retry(context);return;
            } finally {if(original!=null)original.recycle();if(monochrome!=null&&!monochrome.isRecycled())monochrome.recycle();}
        }
        AppDb.Row current=db.row(target.pkg);if(current!=null&&Arrays.asList("locked","restored").contains(current.status))return;
        try {
            db.state(target.pkg,"applying","",0,false);
            JSONObject applied=RootClient.call(context,"apply",target.pkg);JSONObject proof=applied.optJSONObject("launcherVerification");if(proof==null&&"samsung-icon-files".equals(applied.optString("backend")))proof=applied.optJSONObject("verification");if(proof==null||!proof.optBoolean("verified"))throw new IOException("The launcher did not verify the matching icon.");
            // Keep Applying until the post-write theme change completes for this batch.
        } catch(Exception error) {
            db.state(target.pkg,context.getSharedPreferences("settings",0).getBoolean("root_granted",false)?"apply_error":"root_needed",ProviderConfig.redact(context,error.getMessage()),System.currentTimeMillis()+15*60*1000L,false);Jobs.retry(context);
        }
    }
    private static boolean reserveAiCall(Context context){
        android.content.SharedPreferences prefs=context.getSharedPreferences("settings",0);
        String today=new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date());
        int used=today.equals(prefs.getString("ai_day",""))?prefs.getInt("ai_used",0):0;
        int limit=prefs.getInt("ai_limit",20);if(used+2>limit)return false;
        // Reserve generation + an independent visual review before spending either call.
        prefs.edit().putString("ai_day",today).putInt("ai_used",used+2).commit();return true;
    }
}

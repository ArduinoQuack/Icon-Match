package dev.dov.iconmatch;
import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import org.lsposed.hiddenapibypass.HiddenApiBypass;
import java.io.*;
import java.security.MessageDigest;

/** Reads the APK's original drawable, excluding Icon Match's runtime resource overlay. */
public final class OriginalIcons {
 public static final class Snapshot{public final Bitmap image,monochrome;Snapshot(Bitmap i,Bitmap m){image=i;monochrome=m;}}
 public static String identity(Context context,Targets target)throws Exception{
  PackageInfo pkg=context.getPackageManager().getPackageInfo(target.pkg,0);ApplicationInfo app=pkg.applicationInfo;
  String value=target.component.flattenToString()+":"+pkg.getLongVersionCode()+":"+pkg.lastUpdateTime+":"+app.sourceDir;
  return "apk:"+PackCatalog.hex(MessageDigest.getInstance("SHA-256").digest(value.getBytes("UTF-8")));
 }
 public static Snapshot load(Context context,Targets target,int size)throws Exception{
  ApplicationInfo app=context.getPackageManager().getApplicationInfo(target.pkg,0);ActivityInfo activity=context.getPackageManager().getActivityInfo(target.component,0);AssetManager assets=null;
  try{
   assets=(AssetManager)HiddenApiBypass.newInstance(AssetManager.class);
   HiddenApiBypass.invoke(AssetManager.class,assets,"addAssetPath",app.sourceDir);
   if(app.splitSourceDirs!=null)for(String path:app.splitSourceDirs)HiddenApiBypass.invoke(AssetManager.class,assets,"addAssetPath",path);
   Resources res=new Resources(assets,context.getResources().getDisplayMetrics(),context.getResources().getConfiguration());Drawable drawable=res.getDrawable(activity.getIconResource(),null);
   return new Snapshot(PackCatalog.draw(drawable,size),StyleRenderer.monochrome(drawable));
  }catch(Throwable error){
   // Fall back only before our overlay has changed this package. Never silently trace our own output.
   try(AppDb db=new AppDb(context)){AppDb.Row row=db.row(target.pkg);if(row!=null&&row.source.startsWith("apk:")){
    Bitmap cached=BitmapFactory.decodeFile(cached(context,target.pkg).getAbsolutePath());if(cached!=null&&row.source.equals(identity(context,target)))return new Snapshot(cached,null);if(cached!=null)cached.recycle();throw new IOException("Could not read the unmodified app icon: "+Failure.message(error));
   }}
   Drawable drawable=context.getPackageManager().getActivityIcon(target.component);return new Snapshot(PackCatalog.draw(drawable,size),StyleRenderer.monochrome(drawable));
  }finally{if(assets!=null)assets.close();}
 }
 public static File cached(Context context,String pkg){return new File(new File(context.getFilesDir(),"original-icons"),pkg+".png");}
}

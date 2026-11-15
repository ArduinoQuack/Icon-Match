package dev.dov.iconmatch;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.system.*;
import org.json.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Samsung's per-package icon files, without Theme Park activation or its Binder service. */
public final class SamsungIconFiles {
 private static final File ICONS=new File("/data/overlays/themepark/icons");
 private final Context context;private final File files;private final String target;private final List<File> created=new ArrayList<>();private final IconFileStore store;
 public SamsungIconFiles(Context context,File files,String target)throws Exception{
  this.context=context;this.files=files;this.target=target;
  try{String path=(String)Class.forName("android.content.om.SamsungThemeConstants").getField("PATH_THEMEPARK_ICON").get(null);if(!new File(path).getAbsolutePath().equals(ICONS.getAbsolutePath()))throw new IOException("Samsung icon path changed");
  for(File directory:new File[]{new File("/data/overlays"),new File("/data/overlays/themepark"),ICONS}){if(Files.isSymbolicLink(directory.toPath())||!directory.getCanonicalPath().equals(directory.getAbsolutePath()))throw new IOException("Unexpected Samsung icon directory link");if(!directory.exists()){if(!directory.mkdir())throw new IOException("Cannot create Samsung icon directory");created.add(directory);Os.chown(directory.getAbsolutePath(),1000,1000);Os.chmod(directory.getAbsolutePath(),0755);label(directory);}if(!directory.isDirectory())throw new IOException("Samsung icon storage is unavailable");}
  store=new IconFileStore(ICONS,new File(new File(files,"samsung-icon-files"),target),target,new IconFileStore.Policy(){
   public String capture(File file)throws Exception{StructStat s=Os.stat(file.getAbsolutePath());String label="";try{label=Objects.toString(Class.forName("android.os.SELinux").getMethod("getFileContext",String.class).invoke(null,file.getAbsolutePath()),"");}catch(Exception ignored){}return new JSONObject().put("uid",s.st_uid).put("gid",s.st_gid).put("mode",s.st_mode&0777).put("label",label).toString();}
   public void installed(File file)throws Exception{Os.chown(file.getAbsolutePath(),1000,1000);Os.chmod(file.getAbsolutePath(),0644);label(file);}
   public void restored(File file,String metadata)throws Exception{JSONObject p=new JSONObject(metadata);Os.chown(file.getAbsolutePath(),p.getInt("uid"),p.getInt("gid"));Os.chmod(file.getAbsolutePath(),p.getInt("mode"));String prior=p.optString("label","");if(!prior.isEmpty()){Object ok=Class.forName("android.os.SELinux").getMethod("setFileContext",String.class,String.class).invoke(null,file.getAbsolutePath(),prior);if(!Boolean.TRUE.equals(ok))throw new IOException("Cannot restore icon label");}else label(file);}
  });if(created.contains(ICONS)){StructStat inode=Os.stat(ICONS.getAbsolutePath());Files.write(new File(new File(files,"samsung-icon-files"),"directory-owned").toPath(),(inode.st_dev+":"+inode.st_ino).getBytes("UTF-8"));}}catch(Exception failure){cleanup();throw failure;}
 }
 private static void label(File file)throws Exception{ShellRunner.Result result=ShellRunner.run(new String[]{"/system/bin/restorecon",file.getAbsolutePath()},2500);if(result.code!=0)throw new IOException("Cannot label Samsung icon storage: "+result.text);}
 public boolean hasState(){return store.hasState();}
 private void cleanup(){Collections.reverse(created);for(File directory:created){String[] names=directory.list();if(names!=null&&names.length==0)directory.delete();}created.clear();}
 public JSONObject apply()throws Exception{
  try{Intent intent=context.getPackageManager().getLaunchIntentForPackage(target);if(intent==null)throw new IOException("No launcher icon is installed");
   List<String> classes=new ArrayList<>();for(ResolveInfo entry:context.getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(target),PackageManager.MATCH_DISABLED_COMPONENTS)){classes.add(entry.activityInfo.name);if(entry.activityInfo.targetActivity!=null)classes.add(entry.activityInfo.targetActivity);}
   ApplicationInfo app=context.getPackageManager().getApplicationInfo(target,0);if(app.name!=null)classes.add(app.name);classes.add(intent.getComponent().getClassName());List<String> names=IconFileNames.of(target,classes);
   File image=new File(new File(files,"ready"),target+".png");Bitmap bitmap=BitmapFactory.decodeFile(image.getAbsolutePath());if(bitmap==null)throw new IOException("Prepared icon is missing");try{if(bitmap.getWidth()>512||bitmap.getHeight()>512)throw new IOException("Prepared icon is too large");}finally{bitmap.recycle();}
   final JSONObject[] proof={null};store.apply(names,image,()->{proof[0]=probe(target,image,"files");if(!proof[0].optBoolean("ok")||!proof[0].optBoolean("verified"))throw new IOException("One UI icon-tray verification failed: "+proof[0]);});
   return new JSONObject().put("ok",true).put("stage","samsung-launcher-icon-verified").put("backend","samsung-icon-files").put("target",target).put("undoAvailable",true).put("verification",proof[0]).put("refresh",packageRefresh(context,target)).put("message","Matched PNG verified through Samsung's icon-tray loader, including live-icon precedence.");
  }catch(Exception error){cleanup();throw error;}
 }
 public JSONObject undo()throws Exception{try{store.undo();File marker=new File(new File(files,"samsung-icon-files"),"directory-owned");String[] remaining=ICONS.list();if(marker.isFile()&&remaining!=null&&remaining.length==0){StructStat inode=Os.stat(ICONS.getAbsolutePath());if((inode.st_dev+":"+inode.st_ino).equals(new String(Files.readAllBytes(marker.toPath()),"UTF-8"))){Files.delete(ICONS.toPath());Files.delete(marker.toPath());}}return new JSONObject().put("ok",true).put("stage","samsung-icon-files-restored").put("target",target).put("undoAvailable",false).put("refresh",packageRefresh(context,target));}finally{cleanup();}}
 public static JSONObject probe(String target,File image,String backend)throws Exception{return new JSONObject(ProofBridge.verify(target,backend));}
 public static JSONObject refreshAfterUndo(Context context)throws Exception{String active=android.provider.Settings.System.getString(context.getContentResolver(),SamsungThemeContract.device().key);if(ThemeLease.owns(active))return refresh(context);reloadLauncher();return new JSONObject().put("ok",true).put("stage","previous-icon-theme-preserved").put("launcherReload","requested");}
 public static String packageRefresh(Context context,String target){try{int uid=context.getPackageManager().getApplicationInfo(target,0).uid;ShellRunner.Result result=ShellRunner.run(new String[]{"/system/bin/am","broadcast","--user","0","-a","android.intent.action.PACKAGE_CHANGED","-d","package:"+target,"--esa","android.intent.extra.changed_component_name_list",target,"--ei","android.intent.extra.UID",String.valueOf(uid),"--ei","android.intent.extra.user_handle","0","--ez","android.intent.extra.DONT_KILL_APP","true","--receiver-include-background"},4000);return result.code==0?"package-change-sent":"pending: "+result.text;}catch(Exception error){return "pending: "+Failure.message(error);}}
 public static JSONObject refresh(Context context)throws Exception{
  JSONObject refreshed=SamsungIconTheme.refresh(context);
  ShellRunner.Result result=ShellRunner.run(new String[]{"/system/bin/am","broadcast","--user","0","-a","com.samsung.android.theme.themecenter.THEME_APPLY","-p","com.sec.android.app.launcher","--receiver-foreground","--receiver-include-background"},5000);refreshed.put("broadcast",result.code==0?"sent":"pending: "+result.text);
  // Drop the launcher process's in-memory icon model after the post-write theme change.
  // No launcher database, files, preferences or component states are edited.
  reloadLauncher();
  return refreshed.put("launcherReload","requested");
 }
 private static void reloadLauncher()throws Exception{ShellRunner.Result reload=ShellRunner.run(new String[]{"/system/bin/am","force-stop","--user","0","com.sec.android.app.launcher"},5000);if(reload.code!=0)throw new IOException("One UI Home could not reload its icons: "+reload.text);}
}

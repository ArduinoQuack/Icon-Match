package dev.dov.iconmatch;
import android.content.Context;
import android.content.pm.*;
import android.content.res.Resources;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Activates an app-signed native icon renderer using Samsung's required package prefix. */
public final class SamsungIconTheme {
 private final File files;private final ThemeLease lease;
 public SamsungIconTheme(Context context,File files)throws Exception{
  this.files=files;SamsungThemeContract contract=SamsungThemeContract.device();
  ensureInstalled(context);Resources r=context.getPackageManager().getResourcesForApplication(ThemeLease.OWNER);
  for(String name:new String[]{"icon_bg_range","icon_scale_size"}){int id=r.getIdentifier(name,"integer",ThemeLease.OWNER);if(id==0||r.getInteger(id)!=(name.equals("icon_bg_range")?2:100))throw new IOException("Icon rendering metadata is missing: "+name);}
  for(String name:new String[]{"mask_from_theme","enable_icon_shadow","liveicon_from_theme","calendar_liveicon_from_theme","clock_liveicon_from_theme"}){int id=r.getIdentifier(name,"bool",ThemeLease.OWNER);if(id==0||r.getBoolean(id))throw new IOException("Static icon rendering metadata is missing: "+name);}
  restoreLegacyActivation(files);
  lease=new ThemeLease(setting(contract.key),new File(files,"samsung-icon-activation.properties"));
 }
 private static void ensureInstalled(Context context)throws Exception{ensureInstalled(context,ThemeLease.OWNER,"samsung-renderer.apk");ensureInstalled(context,ThemeLease.ALTERNATE,"samsung-renderer-alternate.apk");}
 private static void ensureInstalled(Context context,String renderer,String asset)throws Exception{
  PackageManager pm=context.getPackageManager();PackageInfo existing=null;try{existing=pm.getPackageInfo(renderer,0);}catch(PackageManager.NameNotFoundException ignored){}
  if(existing!=null){if(pm.checkSignatures("dev.dov.iconmatch",renderer)!=PackageManager.SIGNATURE_MATCH)throw new IOException("Another app owns the icon renderer package");if(existing.getLongVersionCode()>=16)return;}
  File stage=File.createTempFile("iconmatch-renderer-",".apk",new File("/data/local/tmp"));
  try{try(InputStream in=context.createPackageContext("dev.dov.iconmatch",Context.CONTEXT_IGNORE_SECURITY).getAssets().open(asset);FileOutputStream out=new FileOutputStream(stage)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);out.getFD().sync();}
   android.system.Os.chmod(stage.getAbsolutePath(),0644);
   ShellRunner.Result result=ShellRunner.run(new String[]{"/system/bin/pm","install","-r","--user","0",stage.getAbsolutePath()},20000);
   if(result.code!=0)throw new IOException("Cannot install the icon renderer: "+result.text);
   if(pm.checkSignatures("dev.dov.iconmatch",renderer)!=PackageManager.SIGNATURE_MATCH||pm.getPackageInfo(renderer,0).getLongVersionCode()<16)throw new IOException("Icon renderer installation did not verify");
  }finally{Files.deleteIfExists(stage.toPath());}
 }
 private static ThemeLease.Setting setting(String key){return new ThemeLease.Setting(){public String get()throws Exception{String s=command(key,"get").trim();return s.equals("null")?null:s;}public void set(String value)throws Exception{if(value==null)command(key,"delete");else command(key,"put",value);}};}
 private static String command(String key,String operation,String... value)throws Exception{List<String> args=new ArrayList<>(Arrays.asList("/system/bin/settings","--user","0",operation,"system",key));args.addAll(Arrays.asList(value));ShellRunner.Result result=ShellRunner.run(args.toArray(new String[0]),3000);if(result.code!=0)throw new IOException("Samsung icon setting "+operation+" failed: "+result.text);return result.text;}
 private static void restoreLegacyActivation(File files)throws Exception{
  File journal=new File(files,"icon-theme-activation.properties");if(!journal.isFile())return;
  // 0.14 wrote only this old key. Never reinterpret its backup as a modern-key backup.
  Properties p=new Properties();try(InputStream in=new FileInputStream(journal)){p.load(in);}if(!"1".equals(p.getProperty("version")))throw new IOException("Unknown legacy activation journal");
  ThemeLease.Setting old=setting(SamsungThemeContract.LEGACY_KEY);if("dev.dov.iconmatch".equals(old.get())){String prior="true".equals(p.getProperty("present"))?p.getProperty("value"):null;old.set(prior);if(!Objects.equals(prior,old.get()))throw new IOException("Cannot restore the obsolete icon setting");}Files.delete(journal.toPath());
 }
 private boolean hasOwnedIcons()throws Exception{File[] states=new File(files,"samsung-icon-files").listFiles();if(states!=null)for(File state:states){File journal=new File(state,"state.properties");if(state.isDirectory()&&journal.isFile()){Properties p=new Properties();try(InputStream in=new FileInputStream(journal)){p.load(in);}String status=p.getProperty("state");if("active".equals(status)||"pending".equals(status))return true;if(!"restored".equals(status))throw new IOException("Unknown Samsung icon journal state");}}return false;}
 public static org.json.JSONObject refresh(Context context)throws Exception{
  SamsungThemeContract contract=SamsungThemeContract.device();ensureInstalled(context);ThemeLease.Setting state=setting(contract.key);
  String previous=state.get();String selected=LauncherRefreshPlan.next(previous);state.set(selected);
  if(!selected.equals(state.get()))throw new IOException("Samsung did not retain the icon refresh setting");
  return new org.json.JSONObject().put("ok",true).put("stage","launcher-icon-theme-changed").put("previous",previous).put("activeIconTheme",selected).put("iconThemeSetting",contract.key).put("themeChanged",true);
 }
 public void begin()throws Exception{try{lease.begin(hasOwnedIcons());}catch(Exception error){try{lease.rollback(hasOwnedIcons());}catch(Exception rollback){error.addSuppressed(rollback);}throw error;}}
 public void failed()throws Exception{lease.rollback(hasOwnedIcons());}
 public void release()throws Exception{lease.release(hasOwnedIcons());}
}

package dev.dov.iconmatch;
import android.content.Context;
import org.json.JSONObject;
import java.io.*;
public final class RootClient {
 public static synchronized void probe(Context context)throws Exception{
  phase(context,"Checking root permission");
  ShellRunner.Result result=ShellRunner.run(new String[]{"su","-c","id -u"},20000);
  boolean granted=result.code==0&&result.text.trim().matches("(?s).*\\b0\\s*$");
  context.getSharedPreferences("settings",0).edit().putBoolean("root_granted",granted).putLong("root_checked",System.currentTimeMillis()).apply();
  if(!granted){String message=result.timeout?"The root permission prompt did not finish. Allow Icon Match in KernelSU, then tap Check again.":"KernelSU did not grant root to Icon Match.";phase(context,message);throw new IOException(message);}
  phase(context,"Root connected");
 }
 public static synchronized JSONObject call(Context context,String action,String target)throws Exception{
  if(!context.getSharedPreferences("settings",0).getBoolean("root_granted",false)||System.currentTimeMillis()-context.getSharedPreferences("settings",0).getLong("root_checked",0)>300000)probe(context);
  if(action.equals("root"))return new JSONObject().put("ok",true).put("message","Root connected");
  phase(context,action.equals("apply")?"Root connected · applying icon":action.equals("undo")?"Restoring previous icon":action.equals("refresh")?"Refreshing home screen icons":"Starting install watcher");
  android.content.pm.PackageInfo installed=context.getPackageManager().getPackageInfo(context.getPackageName(),0);
  File helper=new File(context.getCodeCacheDir(),"root-helper-"+installed.getLongVersionCode()+"-"+installed.lastUpdateTime+".jar");
  if(!helper.isFile()){
   File temporary=new File(context.getCodeCacheDir(),"root-helper-v3.tmp");
   try(InputStream in=context.getAssets().open("root-helper.jar");FileOutputStream out=new FileOutputStream(temporary)){byte[] bytes=new byte[32768];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);out.getFD().sync();}
   if(!temporary.renameTo(helper))throw new IOException("Could not stage the root helper.");
  }
  String q=ShellRunner.quote(helper.getAbsolutePath());
  String command="stage=$(/system/bin/mktemp -d /data/local/tmp/iconmatch.XXXXXX) || exit 61; "+
   "/system/bin/cp "+q+" \"$stage/helper.jar\" || exit 62; /system/bin/chmod 0444 \"$stage/helper.jar\"; "+
   "CLASSPATH=\"$stage/helper.jar\" /system/bin/app_process /system/bin dev.dov.iconmatch.RootMain "+ShellRunner.quote(action)+" "+ShellRunner.quote(context.getFilesDir().getAbsolutePath())+" "+ShellRunner.quote(target)+
   "; result=$?; /system/bin/rm -f \"$stage/helper.jar\"; /system/bin/rmdir \"$stage\" 2>/dev/null; exit $result";
  ShellRunner.Result output=ShellRunner.run(new String[]{"su","-c",command},45000);
  String frame=ShellRunner.result(output.text);
  if(frame==null){String detail=output.text.trim();if(detail.length()>1600)detail=detail.substring(detail.length()-1600);String message=output.timeout?"Root was granted, but the helper did not finish within 45 seconds.":"Root was granted, but the helper stopped (exit "+output.code+").";message+=(detail.isEmpty()?"":"\n"+detail);phase(context,message);throw new IOException(message);}
  JSONObject result=new JSONObject(frame);
  if(!result.optBoolean("ok")){String message=result.optString("message","Samsung could not apply the icon.");context.getSharedPreferences("settings",0).edit().putString("last_root_target",target).putString("last_root_detail",result.optString("stage")+"\n"+result.optString("detail",message)+"\n\n"+result.optString("diagnostics","")).putString("root_detail_"+target,result.optString("stage")+"\n"+result.optString("detail",message)+"\n\n"+result.optString("diagnostics","")).apply();phase(context,"Couldn’t apply icon");throw new IOException(message);}
  if(action.equals("refresh")){
   if(!result.optBoolean("themeChanged"))throw new IOException("Samsung did not complete the icon theme refresh.");
   android.content.SharedPreferences prefs=context.getSharedPreferences("settings",0);android.content.SharedPreferences.Editor edit=prefs.edit();
   for(String pkg:prefs.getStringSet("launcher_refresh_pending",java.util.Collections.emptySet()))edit.putString("root_detail_"+pkg,prefs.getString("root_detail_"+pkg,"")+"\n\nHome screen refresh\n"+result.toString());
   edit.remove("launcher_refresh_pending").putString("last_launcher_refresh",result.toString()).apply();phase(context,"Root connected");return result;
  }
  if(action.equals("apply")){android.content.SharedPreferences p=context.getSharedPreferences("settings",0);java.util.Set<String> pending=new java.util.HashSet<>(p.getStringSet("launcher_refresh_pending",java.util.Collections.emptySet()));pending.add(target);p.edit().putStringSet("launcher_refresh_pending",pending).apply();}
  if(action.equals("undo")){android.content.SharedPreferences p=context.getSharedPreferences("settings",0);java.util.Set<String> pending=new java.util.HashSet<>(p.getStringSet("launcher_refresh_pending",java.util.Collections.emptySet()));pending.remove(target);p.edit().putStringSet("launcher_refresh_pending",pending).apply();}
  String report=result.optString("stage")+"\n"+result.toString();context.getSharedPreferences("settings",0).edit().putString("last_root_target",target).putString("last_root_detail",report).putString("root_detail_"+target,report).apply();
  phase(context,"Root connected");return result;
 }
 private static void phase(Context context,String message){context.getSharedPreferences("settings",0).edit().putString("root_phase",message).apply();}
}

package dev.dov.iconmatch;
import android.content.*;
import android.content.pm.*;
import org.json.*;
import java.util.*;
import java.util.regex.*;

/** Local, bounded diagnostics for the theme service and this app's overlay identifiers. */
public final class RootDiagnostics {
 public static JSONObject collect(Context context,String target){JSONObject out=new JSONObject();try{
  ApplicationInfo app=context.getPackageManager().getApplicationInfo("com.samsung.android.themecenter",PackageManager.MATCH_DISABLED_COMPONENTS);
  ServiceInfo service=context.getPackageManager().getServiceInfo(new ComponentName(app.packageName,"com.samsung.android.thememanager.ThemeManagerService"),PackageManager.MATCH_DISABLED_COMPONENTS);
  out.put("themePackage",app.packageName).put("themeEnabled",app.enabled).put("serviceEnabled",service.enabled).put("exported",service.exported).put("servicePermission",service.permission).put("uid",app.uid).put("process",service.processName);
  ShellRunner.Result crash=ShellRunner.run(new String[]{"/system/bin/logcat","-b","crash","-b","main","-b","system","-d","-t","800","-v","brief","AndroidRuntime:E","ThemeManagerService:W","ThemeManager:W","OverlayManager:W","IdmapManager:W","idmap2:V","idmap2d:V","idmap:V","installd:W","auditd:W","ActivityManager:W","libc:F","DEBUG:F","*:S"},3000);
  out.put("serviceErrors",filter(crash.text,app.packageName,target));
 }catch(Exception error){try{out.put("diagnosticsError",Failure.message(error));}catch(Exception ignored){}}return out;}
 public static String filter(String text,String service,String target){
  String[] lines=text.split("\\r?\\n");Set<String> processIds=new HashSet<>();Pattern pid=Pattern.compile("\\(\\s*(\\d+)\\)");
  for(String line:lines)if(line.contains("Process: "+service)||line.contains("Process: "+service+":")){Matcher match=pid.matcher(line);if(match.find())processIds.add(match.group(1));}
  StringBuilder out=new StringBuilder();for(String line:lines){Matcher match=pid.matcher(line);boolean same=match.find()&&processIds.contains(match.group(1));
   if(same||line.toLowerCase(java.util.Locale.ROOT).contains("idmap")||line.contains("Failed to read binary")||line.contains("failed to serialize")||line.contains("failed to write to frro")||line.contains("avc: denied")&&line.contains("resource")||line.contains("ThemeManagerService")||line.contains("ThemePark_dev_dov_iconmatch_")||(line.contains("OverlayManager")&&line.contains(target))){if(out.length()+line.length()>14000)break;out.append(line).append('\n');}
  }return out.length()==0?"No matching service errors were present in the bounded log window.":out.toString();
 }
}

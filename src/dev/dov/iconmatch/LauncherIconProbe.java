package dev.dov.iconmatch;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.UserHandle;
import org.json.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;

/** Runs inside the Android-registered :iconproof process with its real application context. */
public final class LauncherIconProbe {
 public static JSONObject verify(Context context,String target,String backend){JSONObject out=new JSONObject();String stage="registered-context";try{
  IconFileNames.of(target,Collections.emptyList());String pkg=context.getPackageName();int uid=android.os.Process.myUid();String op=(String)Context.class.getMethod("getOpPackageName").invoke(context);
  if(!pkg.equals("dev.dov.iconmatch")||!pkg.equals(op)||context.getApplicationInfo().uid!=uid||context.getAttributionSource().getUid()!=uid||!pkg.equals(context.getAttributionSource().getPackageName()))throw new SecurityException("Registered verifier identity does not match its app");
  out.put("package",pkg).put("opPackage",op).put("attributionPackage",context.getAttributionSource().getPackageName()).put("uid",uid).put("processMode","registered-provider");
  File source=new File(new File(context.getFilesDir(),"ready"),target+".png");if(!source.isFile()||source.length()>8*1024*1024)throw new IOException("Invalid prepared PNG");
  Bitmap expected=BitmapFactory.decodeFile(source.getAbsolutePath());if(expected==null||expected.getWidth()>512||expected.getHeight()>512)throw new IOException("Invalid prepared icon");byte[] digest=IconProof.digest(new FileInputStream(source));
  String host=context.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY).activityInfo.packageName;
  if(!host.equals("com.sec.android.app.launcher"))throw new IOException("One UI Home is not the current launcher");
  stage="list-launcher-activities";LauncherApps launcher=context.getSystemService(LauncherApps.class);List<LauncherActivityInfo> activities=launcher.getActivityList(target,UserHandle.getUserHandleForUid(0));if(activities.isEmpty())throw new IOException("No enabled launcher activities");
  stage="render-icon-tray";
  try{Class<?> pm=Class.forName("android.app.ApplicationPackageManager");Method clear=pm.getDeclaredMethod("configurationChanged");clear.setAccessible(true);clear.invoke(null);}catch(ReflectiveOperationException ignored){}
  Class<?> solutionType=Class.forName("android.app.SemAppIconSolution");Object solution=solutionType.getMethod("getInstance",Context.class).invoke(null,context);solutionType.getMethod("checkAppIconThemePackage",Context.class).invoke(solution,context);
  SamsungThemeContract contract=SamsungThemeContract.device();String active=android.provider.Settings.System.getString(context.getContentResolver(),contract.key);out.put("iconThemeSetting",contract.key).put("themeParkPrefix",contract.prefix).put("activeIconTheme",active).put("nightMode",(context.getResources().getConfiguration().uiMode&48)==32);
  if(backend.equals("files")&&!ThemeLease.owns(active))throw new IOException("Icon Match's static icon settings are not active");
  for(String field:new String[]{"mAppIconPackageName","mIsThemeParkExist","mSamsungThemeAppIconRange","mSamsungThemeAppIconScale"})try{Field f=solutionType.getDeclaredField(field);f.setAccessible(true);out.put(field,f.get(solution));}catch(ReflectiveOperationException ignored){}
  Drawable reference=new BitmapDrawable(context.getResources(),expected);Bitmap day=PackCatalog.draw(reference,expected.getWidth());Bitmap night=null;
  try{Drawable shaded=(Drawable)solutionType.getMethod("applyNightLayer",Context.class,Drawable.class,int.class).invoke(solution,context,new BitmapDrawable(context.getResources(),expected),128);night=PackCatalog.draw(shaded,expected.getWidth());}catch(ReflectiveOperationException ignored){}
  JSONArray checks=new JSONArray();boolean verified=true;for(LauncherActivityInfo activity:activities){
   Drawable icon=(Drawable)LauncherActivityInfo.class.getMethod("semGetBadgedIconForIconTray",int.class).invoke(activity,context.getResources().getDisplayMetrics().densityDpi);if(icon==null)throw new IOException("The launcher icon loader returned no image");Bitmap actual=PackCatalog.draw(icon,expected.getWidth());
   PixelCheck.Score score=PixelCheck.compare(pixels(day),pixels(actual));String basis="launcher-day";if(!score.matches&&night!=null){PixelCheck.Score dark=PixelCheck.compare(pixels(night),pixels(actual));if(dark.matches){score=dark;basis="launcher-night-layer";}}
   boolean exact=true;String selected="";if(backend.equals("files")){List<String> names=IconFileNames.of(target,Collections.singletonList(activity.getComponentName().getClassName()));File scoped=new File("/data/overlays/themepark/icons",names.get(1));File selectedFile=scoped.isFile()?scoped:new File("/data/overlays/themepark/icons",names.get(0));selected=selectedFile.getAbsolutePath();exact=IconProof.sameBytes(digest,new FileInputStream(selectedFile));}
   boolean match=exact&&score.matches;verified&=match;checks.put(new JSONObject().put("component",activity.getComponentName().flattenToString()).put("match",match).put("basis",match?basis:"none").put("exactPng",exact).put("selectedFile",selected).put("drawable",icon.getClass().getName()).put("intrinsicWidth",icon.getIntrinsicWidth()).put("visibleMeanError",score.mean).put("visibleMaximumError",score.maximum));actual.recycle();
  }
  day.recycle();if(night!=null)night.recycle();expected.recycle();out.put("ok",true).put("verified",verified).put("uid",uid).put("host",host).put("api","semGetBadgedIconForIconTray").put("activities",checks);
 }catch(Throwable error){try{out.put("ok",false).put("verified",false).put("stage",stage).put("error",Failure.message(error)).put("detail",Failure.detail(error));}catch(Exception ignored){}}
 return out;
 }
 private static int[] pixels(Bitmap image){int[] p=new int[image.getWidth()*image.getHeight()];image.getPixels(p,0,image.getWidth(),0,0,image.getWidth(),image.getHeight());return p;}
}

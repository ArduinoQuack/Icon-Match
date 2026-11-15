package dev.dov.iconmatch;
import java.io.IOException;
/** Resolve the device's contract instead of inferring Samsung keys from an older framework. */
public final class SamsungThemeContract {
 public interface Constants {String get(String className,String field)throws Exception;}
 public static final String LEGACY_KEY="current_sec_appicon_themepackage",MODERN_KEY="current_sec_appicon_theme_package";
 public final String key,prefix;
 public SamsungThemeContract(Constants constants)throws Exception{
  key=constants.get("android.provider.Settings$System","SEM_CURRENT_APP_ICON_PACKAGE");
  if(!LEGACY_KEY.equals(key)&&!MODERN_KEY.equals(key))throw new IOException("Unsupported Samsung icon setting: "+key);
  prefix=constants.get("android.content.om.SamsungThemeConstants","PREFIX_THEMEPARK_CATEGORY");
  if(prefix==null||prefix.isEmpty()||!ThemeLease.OWNER.startsWith(prefix+"."))throw new IOException("Unsupported Samsung native icon package prefix: "+prefix);
 }
 public static SamsungThemeContract device()throws Exception{return new SamsungThemeContract((type,field)->(String)Class.forName(type).getField(field).get(null));}
}

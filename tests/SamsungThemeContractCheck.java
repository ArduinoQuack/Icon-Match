import dev.dov.iconmatch.SamsungThemeContract;
import dev.dov.iconmatch.ThemeLease;
public final class SamsungThemeContractCheck {
 static SamsungThemeContract resolve(String key,String prefix)throws Exception{return new SamsungThemeContract((type,field)->type.equals("android.provider.Settings$System")?key:prefix);}
 public static void main(String[] args)throws Exception{
  if(!resolve("current_sec_appicon_theme_package","com.samsung.android.themedesigner").key.equals(SamsungThemeContract.MODERN_KEY))throw new AssertionError("Modern Samsung key lost");
  if(!resolve("current_sec_appicon_themepackage","com.samsung.android.themedesigner").key.equals(SamsungThemeContract.LEGACY_KEY))throw new AssertionError("Legacy Samsung key lost");
  try{resolve("another_setting","com.samsung.android.themedesigner");throw new AssertionError("Unknown key accepted");}catch(java.io.IOException expected){}
  try{resolve(SamsungThemeContract.MODERN_KEY,"com.other");throw new AssertionError("Wrong prefix accepted");}catch(java.io.IOException expected){}
  try{resolve(SamsungThemeContract.MODERN_KEY,"");throw new AssertionError("Empty prefix accepted");}catch(java.io.IOException expected){}
  if(ThemeLease.OWNER.equals("dev.dov.iconmatch"))throw new AssertionError("Non-Theme-Park owner returned");
  System.out.println("PASS: framework-resolved modern/legacy keys; required native-file package prefix; unknown contracts fail closed.");
 }
}

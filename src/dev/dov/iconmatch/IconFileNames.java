package dev.dov.iconmatch;
import java.io.IOException;
import java.util.*;
public final class IconFileNames {
 public static List<String> of(String pkg,Collection<String> activities)throws IOException{
  if(!pkg.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))throw new IOException("Invalid icon package");
  LinkedHashSet<String> names=new LinkedHashSet<>();names.add(pkg+".png");
  for(String activity:activities)if(activity!=null&&!activity.isEmpty()){if(!activity.matches("[A-Za-z0-9_.$]+"))throw new IOException("Invalid icon activity");names.add(pkg+"-"+Integer.toHexString(activity.hashCode())+".png");}
  if(names.size()>256)throw new IOException("Too many launcher aliases");return new ArrayList<>(names);
 }
 public static boolean valid(String pkg,String name){return name.equals(pkg+".png")||name.matches(java.util.regex.Pattern.quote(pkg)+"-[0-9a-f]{1,8}\\.png");}
}

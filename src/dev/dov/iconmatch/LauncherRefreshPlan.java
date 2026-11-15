package dev.dov.iconmatch;
import java.io.IOException;
/** Identical native-file renderers provide a real settings change after PNG writes. */
public final class LauncherRefreshPlan {
 public static String next(String active)throws IOException{
  if(ThemeLease.OWNER.equals(active))return ThemeLease.ALTERNATE;
  if(ThemeLease.ALTERNATE.equals(active))return ThemeLease.OWNER;
  throw new IOException("The icon theme changed while matching. Retry Apply to use Icon Match again.");
 }
 public static boolean flushBefore(boolean cachedArtwork,boolean pending){return pending&&!cachedArtwork;}
 public static boolean flushAfter(int pending){return pending>=8;}
}

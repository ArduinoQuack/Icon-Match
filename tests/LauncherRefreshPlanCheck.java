import dev.dov.iconmatch.*;
import java.nio.file.*;
import java.io.*;
public final class LauncherRefreshPlanCheck {
 static void check(boolean value){if(!value)throw new AssertionError();}
 static final class Setting implements ThemeLease.Setting{String value="user.theme";public String get(){return value;}public void set(String v){value=v;}}
 public static void main(String[] args)throws Exception{
  check(LauncherRefreshPlan.next(ThemeLease.OWNER).equals(ThemeLease.ALTERNATE));
  check(LauncherRefreshPlan.next(ThemeLease.ALTERNATE).equals(ThemeLease.OWNER));
  try{LauncherRefreshPlan.next("user.theme");throw new AssertionError("Overwrote user choice");}catch(IOException expected){}
  check(LauncherRefreshPlan.flushBefore(false,true));check(!LauncherRefreshPlan.flushBefore(true,true));check(!LauncherRefreshPlan.flushBefore(false,false));
  check(LauncherRefreshPlan.flushAfter(8));check(!LauncherRefreshPlan.flushAfter(7));
  Setting s=new Setting();File journal=Files.createTempDirectory("theme-refresh").resolve("state.properties").toFile();ThemeLease lease=new ThemeLease(s,journal);lease.begin(false);s.set(LauncherRefreshPlan.next(s.get()));
  // A second icon must keep the selected twin, not reset activation before writing its PNG.
  lease=new ThemeLease(s,journal);lease.begin(true);check(s.get().equals(ThemeLease.ALTERNATE));lease.rollback(true);check(s.get().equals(ThemeLease.ALTERNATE));
  s.set(LauncherRefreshPlan.next(s.get()));lease=new ThemeLease(s,journal);lease.begin(true);lease.release(true);check(s.get().equals(ThemeLease.OWNER));
  s.set(LauncherRefreshPlan.next(s.get()));lease.release(false);check(s.get().equals("user.theme")&&!journal.exists());
  System.out.println("PASS: post-write renderer changes alternate; unrelated themes preserved; flush before AI and at eight icons; Apply/rollback retain selected twin; last Undo restores original theme.");
 }
}

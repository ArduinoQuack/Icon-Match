import dev.dov.iconmatch.ThemeLease;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public final class ThemeLeaseCheck {
 static final class Setting implements ThemeLease.Setting{String value;boolean reject;Setting(String value){this.value=value;}public String get(){return value;}public void set(String value)throws Exception{if(reject&&ThemeLease.OWNER.equals(value))throw new IOException("Rejected");this.value=value;}}
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  File journal=Files.createTempDirectory("theme-lease").resolve("activation.properties").toFile();Setting s=new Setting(null);ThemeLease l=new ThemeLease(s,journal);
  l.begin(false);check(ThemeLease.OWNER.equals(s.value));l.rollback(false);check(s.value==null&&!journal.exists());
  s.value="previous.theme";l=new ThemeLease(s,journal);l.begin(false);l.release(true);check(ThemeLease.OWNER.equals(s.value));
  l=new ThemeLease(s,journal);l.begin(true);l.rollback(true);check(ThemeLease.OWNER.equals(s.value));l.release(false);check(s.value.equals("previous.theme")&&!journal.exists());
  // User changes theme while other PNGs remain: next failure restores that new choice.
  l=new ThemeLease(s,journal);l.begin(false);s.value="user.theme";l=new ThemeLease(s,journal);l.begin(true);l.rollback(true);check(s.value.equals("user.theme"));l.begin(true);l.release(false);check(s.value.equals("user.theme"));
  // Process dies after activation but before the first PNG commits.
  s.value="original";l=new ThemeLease(s,journal);l.begin(false);l=new ThemeLease(s,journal);l.begin(false);l.rollback(false);check(s.value.equals("original")&&!journal.exists());
  // Pending PNG is recovered to empty during Apply: rollback still releases activation.
  l=new ThemeLease(s,journal);l.begin(false);l=new ThemeLease(s,journal);l.begin(true);l.rollback(false);check(s.value.equals("original")&&!journal.exists());
  // Undo must not overwrite a theme selected afterwards.
  l=new ThemeLease(s,journal);l.begin(false);s.value="another.theme";l.release(false);check(s.value.equals("another.theme")&&!journal.exists());
  s.reject=true;l=new ThemeLease(s,journal);try{l.begin(false);throw new AssertionError();}catch(IOException expected){l.rollback(false);}check(s.value.equals("another.theme")&&!journal.exists());
  s.reject=false;s.value="";l=new ThemeLease(s,journal);l.begin(false);l.release(false);check(s.value.equals(""));
  System.out.println("PASS: icon-theme activation, failed Apply rollback, first-Apply crash recovery, pending recovery, multi-icon retention, last undo and later user choice.");
 }
}

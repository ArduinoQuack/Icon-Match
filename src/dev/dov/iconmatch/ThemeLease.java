package dev.dov.iconmatch;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Transactional ownership of Samsung's icon-package setting, separate from PNG journals. */
public final class ThemeLease {
 public interface Setting {String get()throws Exception;void set(String value)throws Exception;}
 public static final String OWNER="com.samsung.android.themedesigner.iconmatch";
 public static final String ALTERNATE=OWNER+".alternate";
 public static boolean owns(String value){return OWNER.equals(value)||ALTERNATE.equals(value);}
 private final Setting setting;private final File journal;private String attemptBefore;private boolean changed;
 public ThemeLease(Setting setting,File journal){this.setting=setting;this.journal=journal;}
 private String original()throws Exception{Properties p=new Properties();try(InputStream in=new FileInputStream(journal)){p.load(in);}if(!"1".equals(p.getProperty("version")))throw new IOException("Unknown icon activation journal");return p.getProperty("present").equals("true")?p.getProperty("value"):null;}
 private void save(String value)throws Exception{File parent=journal.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("Cannot save icon activation backup");Properties p=new Properties();p.setProperty("version","1");p.setProperty("present",String.valueOf(value!=null));if(value!=null)p.setProperty("value",value);File temp=new File(parent,journal.getName()+".tmp");try(FileOutputStream out=new FileOutputStream(temp)){p.store(out,"Icon Match icon-package setting backup");out.getFD().sync();}Files.move(temp.toPath(),journal.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
 public void begin(boolean hasOwnedIcons)throws Exception{
  String current=setting.get();
  // A process death before the first PNG commit must not abandon global activation.
  if(journal.isFile()&&!hasOwnedIcons){if(owns(current)){String prior=original();setting.set(prior);if(!Objects.equals(prior,setting.get()))throw new IOException("Cannot recover icon activation");current=prior;}Files.delete(journal.toPath());}
  // If the user chose another theme since our last Apply, that becomes the new restore point.
  if(!journal.isFile()||!owns(current))save(current);
  else original();
  attemptBefore=current;changed=!owns(current);
  if(changed){setting.set(OWNER);if(!owns(setting.get()))throw new IOException("Samsung did not activate Icon Match's icon settings");}
 }
 public void rollback(boolean hasOwnedIcons)throws Exception{if(owns(setting.get())&&(changed||!hasOwnedIcons&&journal.isFile())){String prior=hasOwnedIcons?attemptBefore:original();setting.set(prior);if(!Objects.equals(prior,setting.get()))throw new IOException("Cannot restore icon activation after failed Apply");}if(!hasOwnedIcons&&!owns(setting.get()))Files.deleteIfExists(journal.toPath());changed=false;}
 public void release(boolean hasOwnedIcons)throws Exception{if(hasOwnedIcons||!journal.isFile())return;if(owns(setting.get())){String prior=original();setting.set(prior);if(!Objects.equals(prior,setting.get()))throw new IOException("Cannot restore the previous icon theme");}Files.delete(journal.toPath());}
}

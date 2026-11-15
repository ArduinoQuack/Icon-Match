package dev.dov.iconmatch;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Atomic, per-package PNG replacement with guarded rollback and persistent undo. */
public final class IconFileStore {
 public interface Policy{String capture(File file)throws Exception;void installed(File file)throws Exception;void restored(File file,String metadata)throws Exception;}
 public interface Verify{void run()throws Exception;}
 public static final class RollbackFailure extends IOException{RollbackFailure(Throwable failure,Throwable rollback){super("Icon files need recovery: "+failure+"; rollback: "+rollback,failure);}}
 private final File icons,backup,state,originals,rollback;private final String pkg;private final Policy policy;
 public IconFileStore(File icons,File backup,String pkg,Policy policy)throws Exception{
  IconFileNames.of(pkg,Collections.emptyList());this.icons=icons;this.backup=backup;this.pkg=pkg;this.policy=policy;state=new File(backup,"state.properties");originals=new File(backup,"originals");rollback=new File(backup,"rollback");
  directory(icons,false);directory(backup,true);directory(originals,true);directory(rollback,true);
 }
 public boolean hasState(){return state.isFile();}
 private static void directory(File folder,boolean create)throws Exception{if(Files.isSymbolicLink(folder.toPath())||!folder.getCanonicalPath().equals(folder.getAbsolutePath()))throw new IOException("Unexpected icon directory link");if(create&&!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Cannot create icon backup directory");if(!folder.isDirectory())throw new IOException("Icon directory is unavailable");}
 private File file(File root,String name)throws Exception{if(!IconFileNames.valid(pkg,name))throw new IOException("Unexpected icon filename");File f=new File(root,name);if(Files.isSymbolicLink(f.toPath())||!f.getCanonicalFile().getParentFile().equals(root.getCanonicalFile()))throw new IOException("Unexpected icon file link");return f;}
 private static String hash(File file)throws Exception{if(!file.exists())return "-";if(!file.isFile()||Files.isSymbolicLink(file.toPath())||file.length()>8*1024*1024)throw new IOException("Invalid icon file");byte[] hash=IconProof.digest(new FileInputStream(file));StringBuilder text=new StringBuilder();for(byte b:hash)text.append(String.format(Locale.ROOT,"%02x",b&255));return text.toString();}
 private Properties load(File file)throws Exception{Properties p=new Properties();if(file.isFile()){if(Files.isSymbolicLink(file.toPath())||file.length()>262144)throw new IOException("Invalid icon journal");try(InputStream in=new FileInputStream(file)){p.load(in);}}return p;}
 private void save(File file,Properties p)throws Exception{File temp=File.createTempFile("journal-",".tmp",backup);try{try(FileOutputStream out=new FileOutputStream(temp)){p.store(out,"Icon Match per-app undo");out.getFD().sync();}Files.move(temp.toPath(),file.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(temp.toPath());}}
 private List<String> names(Properties p)throws Exception{if(!pkg.equals(p.getProperty("target")))throw new IOException("Icon journal target mismatch");List<String> result=new ArrayList<>();for(String name:p.getProperty("names","").split(",")){if(!IconFileNames.valid(pkg,name)||result.contains(name))throw new IOException("Invalid icon journal names");result.add(name);}if(result.isEmpty()||result.size()>256)throw new IOException("Invalid icon journal length");return result;}
 private void copy(File from,File to,String metadata,boolean restoring)throws Exception{
  if(!from.isFile()||Files.isSymbolicLink(from.toPath()))throw new IOException("Icon backup is missing");File temp=File.createTempFile(".iconmatch-",".png",icons);
  try{try(InputStream in=new FileInputStream(from);FileOutputStream out=new FileOutputStream(temp)){byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);out.getFD().sync();}policy.installed(temp);Files.move(temp.toPath(),to.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);if(restoring)policy.restored(to,metadata);else policy.installed(to);}finally{Files.deleteIfExists(temp.toPath());}
 }
 private void capture(File source,File destination)throws Exception{if(!source.exists())return;Files.copy(source.toPath(),destination.toPath(),StandardCopyOption.REPLACE_EXISTING);}
 private void check(Properties p,String prefix,String alternative)throws Exception{for(String name:names(p)){String now=hash(file(icons,name));if(!now.equals(p.getProperty(prefix+name))&&!now.equals(p.getProperty(alternative+name)))throw new IOException("This app's icon changed outside Icon Match: "+name);}}
 private void recover(Properties pending)throws Exception{
  check(pending,"after.","operation.");for(String name:names(pending)){File destination=file(icons,name);String before=pending.getProperty("operation."+name);if(before.equals("-"))Files.deleteIfExists(destination.toPath());else{File saved=file(rollback,name);if(!hash(saved).equals(before))throw new IOException("Rollback backup integrity check failed");copy(saved,destination,pending.getProperty("operationMeta."+name,""),true);}}
  Properties prior=load(new File(backup,"previous.properties"));if(prior.isEmpty())Files.deleteIfExists(state.toPath());else save(state,prior);
 }
 public void recover()throws Exception{Properties p=load(state);if("pending".equals(p.getProperty("state")))recover(p);}
 public void apply(List<String> selected,File png,Verify verify)throws Exception{
  recover();Properties old=load(state);if(!old.isEmpty())check(old,"after.","before.");if("restored".equals(old.getProperty("state")))old=new Properties();
  LinkedHashSet<String> union=new LinkedHashSet<>(selected);if(!old.isEmpty())union.addAll(names(old));if(union.isEmpty()||union.size()>256)throw new IOException("Invalid icon file selection");for(String name:union)file(icons,name);
  Properties next=new Properties();next.putAll(old);next.setProperty("target",pkg);next.setProperty("names",String.join(",",union));next.setProperty("state","pending");String prepared=hash(png);if(prepared.equals("-"))throw new IOException("Prepared icon is missing");
  for(String name:union){File current=file(icons,name);String before=hash(current),metadata=current.exists()?policy.capture(current):"";capture(current,file(rollback,name));next.setProperty("operation."+name,before);next.setProperty("operationMeta."+name,metadata);if(!next.containsKey("before."+name)){next.setProperty("before."+name,before);next.setProperty("meta."+name,metadata);capture(current,file(originals,name));}next.setProperty("after."+name,prepared);}
  save(new File(backup,"previous.properties"),old);save(state,next);
  try{for(String name:union){copy(png,file(icons,name),"",false);if(!hash(file(icons,name)).equals(prepared))throw new IOException("Icon PNG readback failed");}verify.run();next.setProperty("state","active");save(state,next);}
  catch(Exception failure){try{recover(next);}catch(Exception restore){throw new RollbackFailure(failure,restore);}throw failure;}
 }
 public void undo()throws Exception{recover();Properties p=load(state);if(p.isEmpty())return;check(p,"after.","before.");for(String name:names(p)){File destination=file(icons,name);String before=p.getProperty("before."+name);if(before.equals("-"))Files.deleteIfExists(destination.toPath());else{File saved=file(originals,name);if(!hash(saved).equals(before))throw new IOException("Original icon integrity check failed");copy(saved,destination,p.getProperty("meta."+name,""),true);}if(!hash(destination).equals(before))throw new IOException("Restored icon readback failed");}p.setProperty("state","restored");save(state,p);}
}

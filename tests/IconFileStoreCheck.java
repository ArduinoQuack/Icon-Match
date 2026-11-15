import dev.dov.iconmatch.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class IconFileStoreCheck {
 interface Attempt{void run()throws Exception;}
 static void reject(Attempt attempt)throws Exception{try{attempt.run();}catch(IOException expected){return;}throw new AssertionError("Unsafe operation accepted");}
 static void same(File file,byte[] expected)throws Exception{if(!Arrays.equals(Files.readAllBytes(file.toPath()),expected))throw new AssertionError("Wrong bytes: "+file);}
 static final class Policy implements IconFileStore.Policy {
  int restored,installed;boolean failOnce;
  public String capture(File file){return "saved-metadata";}
  public void installed(File file)throws Exception{installed++;if(failOnce){failOnce=false;throw new IOException("injected file-label failure");}}
  public void restored(File file,String metadata){if(!metadata.equals("saved-metadata"))throw new AssertionError("Metadata lost");restored++;}
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("iconmatch-store-");File icons=Files.createDirectory(root.resolve("icons")).toFile(),backup=root.resolve("backup").toFile(),source=root.resolve("new.png").toFile();String pkg="com.google.android.apps.maps";
  List<String> names=IconFileNames.of(pkg,Arrays.asList("com.google.android.maps.MapsActivity","com.google.android.maps.MapsActivity","com.google.android.maps.Alias"));if(names.size()!=3)throw new AssertionError("Aliases not deduplicated");
  if(!names.get(1).equals(pkg+"-"+Integer.toHexString("com.google.android.maps.MapsActivity".hashCode())+".png"))throw new AssertionError("Samsung filename mismatch");
  byte[] original={1,2,3},fresh={9,8,7},second={7,7,7},other={4,5,6};File first=new File(icons,names.get(0)),alias=new File(icons,names.get(1)),unrelated=new File(icons,"other.app.png");Files.write(first.toPath(),original);Files.write(unrelated.toPath(),other);Files.write(source.toPath(),fresh);Policy policy=new Policy();IconFileStore store=new IconFileStore(icons,backup,pkg,policy);
  reject(()->store.apply(names,source,()->{throw new IOException("Launcher returned a live stock icon");}));same(first,original);if(alias.exists()||store.hasState())throw new AssertionError("Failed proof was kept");same(unrelated,other);
  store.apply(names,source,()->{same(first,fresh);same(alias,fresh);});same(first,fresh);same(alias,fresh);if(!store.hasState())throw new AssertionError("Undo journal missing");
  Files.write(source.toPath(),second);reject(()->store.apply(names,source,()->{throw new IOException("Second proof failed");}));same(first,fresh);same(alias,fresh);
  store.apply(names,source,()->{});same(first,second);store.undo();same(first,original);if(alias.exists()||new File(icons,names.get(2)).exists())throw new AssertionError("Created aliases not removed");same(unrelated,other);if(policy.restored==0)throw new AssertionError("Metadata restoration not invoked");
  store.apply(names,source,()->{});Files.write(alias.toPath(),other);reject(store::undo);same(alias,other);reject(()->store.apply(names,source,()->{}));
  Files.write(alias.toPath(),second);store.undo();
  // Process interruption after writes: next process restores the immediately preceding state.
  Files.write(source.toPath(),fresh);try{store.apply(names,source,()->{throw new AssertionError("simulated process death");});}catch(AssertionError expected){}
  IconFileStore resumed=new IconFileStore(icons,backup,pkg,policy);resumed.recover();same(first,original);if(alias.exists())throw new AssertionError("Interrupted apply was not recovered");
  policy.failOnce=true;reject(()->resumed.apply(names,source,()->{}));same(first,original);
  reject(()->resumed.apply(Collections.singletonList("../outside.png"),source,()->{}));
  Files.createSymbolicLink(alias.toPath(),unrelated.toPath());reject(()->resumed.apply(names,source,()->{}));same(unrelated,other);
  reject(()->new IconFileStore(icons,backup,"bad/package",policy));
  try(java.util.stream.Stream<Path> entries=Files.list(icons.toPath())){if(entries.anyMatch(p->p.getFileName().toString().startsWith(".iconmatch-")))throw new AssertionError("Temporary file leaked");}
  System.out.println("PASS: Samsung package/alias names; exact writes; rollback on loader/label failure; repeated apply preserves original undo; outside edits, traversal and symlinks rejected; interrupted apply recovered; unrelated icons preserved.");
 }
}

package dev.dov.iconmatch;
import java.io.*;
import java.nio.file.*;
import java.util.*;
public final class FrroSliceCheck {
 interface Attempt{void run()throws Exception;}
 static void reject(Attempt action)throws Exception{try{action.run();}catch(IOException expected){return;}throw new AssertionError("Invalid embedded resource accepted");}
 public static void main(String[] args)throws Exception{
  File cache=Files.createTempDirectory("iconmatch-frro-").toFile();String target="dev.busung.s25uroot",name="android-"+FrroSlice.overlayName(target)+"-OtwW.frro";
  if(!name.equals("android-ThemePark_dev_dov_iconmatch_bdad909418002a8d15691248-OtwW.frro"))throw new AssertionError("Overlay identity changed");
  File file=new File(cache,name);byte[] png=new byte[15061];new Random(9).nextBytes(png);System.arraycopy(new byte[]{(byte)137,80,78,71,13,10,26,10},0,png,0,8);
  try(RandomAccessFile out=new RandomAccessFile(file,"rw")){out.setLength(15077);out.seek(15077);out.write(png);out.write(new byte[]{42,43,44});}
  String base="frro://data/resource-cache/"+name,uri=base+"?offset=15077&size=15061";byte[] hash=IconProof.digest(new ByteArrayInputStream(png));
  for(String address:new String[]{uri,uri.replace("frro://","frro:/"),uri.replace("frro://","frro:///")})if(!IconProof.sameBytes(hash,FrroSlice.open(address,target,cache)))throw new AssertionError("Exact reported slice failed");
  png[100]++;if(IconProof.sameBytes(IconProof.digest(new ByteArrayInputStream(png)),FrroSlice.open(uri,target,cache)))throw new AssertionError("Different PNG accepted");
  reject(()->FrroSlice.open(uri,"other.app",cache));reject(()->FrroSlice.open(base+"?offset=15077&size=15065",target,cache));
  for(String query:new String[]{"?offset=0&size=1","?offset=-1&size=1","?offset=16&size=0","?offset=16&size=8388609","?offset=9223372036854775808&size=1","?offset=9223372036854775807&size=2","?offset=16&size=1&size=1","?offset=16&size=1#x"})reject(()->FrroSlice.open(base+query,target,cache));
  reject(()->FrroSlice.open(uri.replace(name,"../"+name),target,cache));reject(()->FrroSlice.open(uri.replace("resource-cache/","resource-cache/%2e%2e/"),target,cache));
  InputStream truncated=FrroSlice.open(uri,target,cache);try(RandomAccessFile out=new RandomAccessFile(file,"rw")){out.setLength(15078);}reject(()->{try(InputStream in=truncated){IconProof.digest(in);}});
  Files.delete(file.toPath());File other=new File(cache,"unrelated");Files.write(other.toPath(),new byte[40000]);Files.createSymbolicLink(file.toPath(),other.toPath());reject(()->FrroSlice.open(uri,target,cache));
  Files.delete(file.toPath());Files.delete(other.toPath());Files.delete(cache.toPath());
  System.out.println("PASS: reported FRRO offset/size, exact hash, range boundaries, wrong-artifact rejection, ownership, traversal, symlinks, malformed ranges and truncation.");
 }
}

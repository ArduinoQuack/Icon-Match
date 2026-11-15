package dev.dov.iconmatch;
import java.io.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.regex.*;

/** Reads only the selected binary resource in this app's per-target overlay. */
public final class FrroSlice {
 private static final Pattern URI=Pattern.compile("frro:/+data/resource-cache/([^/?#]+)\\?offset=([0-9]+)&size=([0-9]+)");
 public static String overlayName(String target)throws Exception{
  if(!target.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))throw new IOException("Invalid overlay target");
  byte[] hash=MessageDigest.getInstance("SHA-256").digest(target.getBytes("UTF-8"));StringBuilder hex=new StringBuilder();for(byte b:hash)hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
  return "ThemePark_dev_dov_iconmatch_"+hex.substring(0,24);
 }
 public static InputStream open(String uri,String target)throws Exception{return open(uri,target,new File("/data/resource-cache"));}
 static InputStream open(String uri,String target,File cache)throws Exception{
  Matcher match=URI.matcher(uri);if(!match.matches())throw new IOException("Unsupported embedded icon address");
  String fileName=match.group(1);if(!fileName.matches(Pattern.quote("android-"+overlayName(target)+"-")+"[A-Za-z0-9_-]+\\.frro"))throw new IOException("Embedded icon belongs to another overlay");
  long offset,size;try{offset=Long.parseLong(match.group(2));size=Long.parseLong(match.group(3));}catch(NumberFormatException error){throw new IOException("Invalid embedded icon range",error);}
  if(offset<16||size<1||size>8*1024*1024)throw new IOException("Invalid embedded icon range");
  File file=new File(cache,fileName);if(Files.isSymbolicLink(cache.toPath())||Files.isSymbolicLink(file.toPath())||!file.getCanonicalFile().getParentFile().equals(cache.getCanonicalFile())||!file.isFile())throw new IOException("Invalid embedded icon file");
  final RandomAccessFile input=new RandomAccessFile(file,"r");
  try{long length=input.length();if(offset>length||size>length-offset)throw new IOException("Embedded icon extends beyond its overlay");input.seek(offset);}catch(Exception error){input.close();throw error;}
  final long count=size;
  return new InputStream(){long remaining=count;boolean closed;
   private void check()throws IOException{if(closed)throw new IOException("Embedded icon stream is closed");}
   public int read()throws IOException{check();if(remaining==0)return -1;int value=input.read();if(value<0)throw new EOFException("Embedded icon was truncated");remaining--;return value;}
   public int read(byte[] bytes,int off,int len)throws IOException{check();if(off<0||len<0||len>bytes.length-off)throw new IndexOutOfBoundsException();if(len==0)return 0;if(remaining==0)return -1;int n=input.read(bytes,off,(int)Math.min(len,remaining));if(n<0)throw new EOFException("Embedded icon was truncated");remaining-=n;return n;}
   public void close()throws IOException{if(!closed){closed=true;input.close();}}
  };
 }
}

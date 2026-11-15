package dev.dov.iconmatch;
import java.io.*;
import java.security.MessageDigest;
import java.util.Arrays;
/** Exact artifact identity is authoritative; visible equality also allows renderer rounding. */
public final class IconProof {
 public static byte[] digest(InputStream stream)throws Exception{try(InputStream in=stream){MessageDigest hash=MessageDigest.getInstance("SHA-256");byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1)if(n>0)hash.update(buffer,0,n);return hash.digest();}}
 public static boolean sameBytes(byte[] expected,InputStream actual)throws Exception{return Arrays.equals(expected,digest(actual));}
 public static String basis(boolean exactPng,PixelCheck.Score rendered){return exactPng&&rendered.validInput?"exact-png":rendered.matches?"visible-pixels":"none";}
}

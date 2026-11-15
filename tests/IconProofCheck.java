import dev.dov.iconmatch.IconProof;
import dev.dov.iconmatch.PixelCheck;
import java.io.*;
import java.util.*;
public final class IconProofCheck{
 public static void main(String[] args)throws Exception{
  byte[] png={(byte)137,80,78,71,13,10,26,10,1,2,3,4};byte[] hash=IconProof.digest(new ByteArrayInputStream(png));
  if(!IconProof.sameBytes(hash,new ByteArrayInputStream(png)))throw new AssertionError("Identical resource bytes rejected");
  byte[] other=png.clone();other[other.length-1]++;if(IconProof.sameBytes(hash,new ByteArrayInputStream(other)))throw new AssertionError("Different resource bytes accepted");
  int[] expected=new int[100];Arrays.fill(expected,0xffffffff);int[] wrong=new int[100];Arrays.fill(wrong,0xff000000);
  PixelCheck.Score equal=PixelCheck.compare(expected,expected),different=PixelCheck.compare(expected,wrong),blank=PixelCheck.compare(new int[100],new int[100]);
  if(!IconProof.basis(false,equal).equals("visible-pixels"))throw new AssertionError("Visible proof rejected");
  if(!IconProof.basis(false,different).equals("none"))throw new AssertionError("Different artifact/render accepted");
  if(!IconProof.basis(true,different).equals("exact-png"))throw new AssertionError("Exact resource identity overridden by Canvas conversion");
  if(!IconProof.basis(true,blank).equals("none"))throw new AssertionError("Blank expected icon accepted");
  System.out.println("PASS: exact resource-byte identity, changed-byte rejection, visible fallback, mismatch rejection and blank-input rejection.");
 }
}

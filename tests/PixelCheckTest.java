import dev.dov.iconmatch.PixelCheck;
import java.util.Arrays;
public final class PixelCheckTest{
 public static void main(String[] args){
  int[] icon=new int[100];Arrays.fill(icon,0x77ffffff);if(!PixelCheck.compare(icon,icon.clone()).matches)throw new AssertionError("Exact image rejected");
  int[] rounding=icon.clone();rounding[0]=0x76fefefe;if(!PixelCheck.compare(icon,rounding).matches)throw new AssertionError("Rounding rejected");
  if(PixelCheck.compare(icon,new int[100]).matches)throw new AssertionError("Blank applied icon accepted");
  if(PixelCheck.compare(new int[100],new int[100]).matches)throw new AssertionError("Two blank images accepted");
  int[] wrong=icon.clone();Arrays.fill(wrong,0xff000000);if(PixelCheck.compare(icon,wrong).matches)throw new AssertionError("Different image accepted");
  if(PixelCheck.compare(icon,new int[99]).matches)throw new AssertionError("Mismatched dimensions accepted");
  // Reproduce the reported ~3.7 raw mean / 255 maximum with near-transparent fringe pixels.
  int[] fringe=new int[192*192];Arrays.fill(fringe,0x77ffffff);int[] drawn=fringe.clone();for(int i=0;i<711;i++){fringe[i]=0x01ffffff;drawn[i]=0x00000000;}
  PixelCheck.Score fringeScore=PixelCheck.compare(fringe,drawn);if(fringeScore.rawMaximum!=255||fringeScore.rawMean<3.6||fringeScore.rawMean>3.8||!fringeScore.matches||fringeScore.maximum>1)throw new AssertionError("Transparent-fringe false positive remains");
  int[] white=new int[100];Arrays.fill(white,0xffffffff);if(PixelCheck.compare(white,new int[100]).matches)throw new AssertionError("Missing white glyph accepted");
  int[] black=new int[100];Arrays.fill(black,0xff000000);if(PixelCheck.compare(black,new int[100]).matches)throw new AssertionError("Black/transparent ambiguity accepted");
  int[] changed=white.clone();changed[0]=0xfffffff6;if(PixelCheck.compare(white,changed).matches)throw new AssertionError("Visible maximum tolerance weakened");
  System.out.println("Fringe regression: rawMean="+fringeScore.rawMean+", rawMax="+fringeScore.rawMaximum+", visibleMean="+fringeScore.mean+", visibleMax="+fringeScore.maximum);
  System.out.println("PASS: exact/rounding matches accepted; empty, wrong and mismatched-size resource images rejected.");
 }
}

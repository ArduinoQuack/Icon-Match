package dev.dov.iconmatch;
/** Compare visible output on both black and white, preserving strict visible-error limits. */
public final class PixelCheck {
 public static final class Score{
  public final double mean,rawMean;public final int maximum,rawMaximum;public final boolean matches,validInput;
  Score(double mean,int maximum,double rawMean,int rawMaximum,boolean matches,boolean validInput){this.mean=mean;this.maximum=maximum;this.rawMean=rawMean;this.rawMaximum=rawMaximum;this.matches=matches;this.validInput=validInput;}
 }
 private static int premultiplied(int channel,int alpha){return (channel*alpha+127)/255;}
 public static Score compare(int[] expected,int[] actual){
  if(expected.length==0||expected.length!=actual.length)return new Score(255,255,255,255,false,false);
  long total=0,rawTotal=0;int max=0,rawMax=0,expectedVisible=0,actualVisible=0;
  for(int i=0;i<expected.length;i++){
   int e=expected[i],a=actual[i],ea=e>>>24,aa=a>>>24;if(ea>16)expectedVisible++;if(aa>16)actualVisible++;
   int alphaError=Math.abs(ea-aa);total+=alphaError;max=Math.max(max,alphaError);rawTotal+=alphaError;rawMax=Math.max(rawMax,alphaError);
   for(int shift=0;shift<24;shift+=8){
    int ec=(e>>>shift)&255,ac=(a>>>shift)&255;
    int rawError=ea==0&&aa==0?0:Math.abs(ec-ac);rawTotal+=rawError;rawMax=Math.max(rawMax,rawError);
    int eb=premultiplied(ec,ea),ab=premultiplied(ac,aa);
    int blackError=Math.abs(eb-ab),whiteError=Math.abs((eb+255-ea)-(ab+255-aa));
    total+=blackError+whiteError;max=Math.max(max,Math.max(blackError,whiteError));
   }
  }
  double mean=total/(7.0*expected.length),rawMean=rawTotal/(4.0*expected.length);
  return new Score(mean,max,rawMean,rawMax,expectedVisible>=9&&actualVisible>=9&&mean<=1&&max<=8,expectedVisible>=9);
 }
}

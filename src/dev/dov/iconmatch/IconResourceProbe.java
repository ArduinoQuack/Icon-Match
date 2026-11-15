package dev.dov.iconmatch;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.*;
import org.json.*;
import java.io.*;

/** Fresh process: verify the resolved PNG bytes and alpha-correct rendered output. */
public final class IconResourceProbe {
 public static void main(String[] args){JSONObject result=new JSONObject();try{
  if(android.os.Process.myUid()!=0||args.length!=3||!args[0].matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))throw new SecurityException("Invalid resource check");
  Context context=RootEnvironment.context();Resources resources=context.getPackageManager().getResourcesForApplication(args[0]);Bitmap expected=BitmapFactory.decodeFile(args[2]);if(expected==null||expected.getWidth()>512||expected.getHeight()>512)throw new IllegalArgumentException("Invalid expected icon");
  byte[] expectedDigest=IconProof.digest(new FileInputStream(args[2]));JSONArray checks=new JSONArray();boolean verified=true,allPixels=true;
  for(String part:args[1].split(",")){
   int id=Integer.parseInt(part);Bitmap actual=PackCatalog.draw(resources.getDrawable(id,null),expected.getWidth());
   PixelCheck.Score score=PixelCheck.compare(pixels(expected),pixels(actual));boolean exact=false;String rawError="",asset="",rawSource="resource-stream";
   try{android.util.TypedValue value=new android.util.TypedValue();resources.getValue(id,value,true);asset=value.string==null?"":value.string.toString();
    if(asset.startsWith("frro:")){rawSource="frro-slice";exact=IconProof.sameBytes(expectedDigest,FrroSlice.open(asset,args[0]));}
    else exact=IconProof.sameBytes(expectedDigest,resources.openRawResource(id));
   }catch(Exception unavailable){rawError=Failure.message(unavailable);}
   String basis=IconProof.basis(exact,score);boolean match=!basis.equals("none");verified&=match;allPixels&=score.matches;
   checks.put(new JSONObject().put("id",id).put("name",resources.getResourceName(id)).put("match",match).put("basis",basis).put("exactPng",exact)
    .put("pixelsMatch",score.matches).put("visibleMeanError",score.mean).put("visibleMaximumError",score.maximum)
    .put("rawMeanError",score.rawMean).put("rawMaximumError",score.rawMaximum).put("resourceAsset",asset).put("rawSource",rawSource).put("rawReadError",rawError));actual.recycle();
  }
  expected.recycle();result.put("ok",true).put("verified",verified).put("pixelsMatch",allPixels).put("comparison","composited-black-white").put("resources",checks);
 }catch(Throwable error){try{result.put("ok",false).put("error",Failure.message(error));}catch(Exception ignored){}}
 System.out.println("ICONMATCH_RESULT="+result);System.exit(result.optBoolean("ok")&&result.optBoolean("verified")?0:1);
 }
 private static int[] pixels(Bitmap bitmap){int[] pixels=new int[bitmap.getWidth()*bitmap.getHeight()];bitmap.getPixels(pixels,0,bitmap.getWidth(),0,0,bitmap.getWidth(),bitmap.getHeight());return pixels;}
}

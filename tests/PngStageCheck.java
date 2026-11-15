import dev.dov.iconmatch.PngStage;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public final class PngStageCheck{
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("iconmatch-stage-test"),cache=Files.createDirectory(root.resolve("cache")),source=root.resolve("source.png");byte[] bytes={1,2,3,4,5};Files.write(source,bytes);Path unrelated=cache.resolve("existing.frro");Files.write(unrelated,new byte[]{7});
  File staged;boolean[] prepared={false};try(PngStage stage=PngStage.create(source.toFile(),cache.toFile(),file->{if(!Arrays.equals(Files.readAllBytes(file.toPath()),bytes))throw new AssertionError("Label ran before copy");prepared[0]=true;})){staged=stage.file;if(!prepared[0]||!staged.exists())throw new AssertionError("Stage not ready");}
  if(staged.exists()||!Files.exists(source)||!Files.exists(unrelated))throw new AssertionError("Incorrect successful cleanup");
  try{PngStage.create(source.toFile(),cache.toFile(),file->{throw new IOException("label failed");});throw new AssertionError("Preparation failure swallowed");}catch(IOException expected){}
  try(java.util.stream.Stream<Path> remaining=Files.list(cache)){if(remaining.count()!=1)throw new AssertionError("Failed stage leaked");}
  Path link=root.resolve("linked");Files.createSymbolicLink(link,cache);
  try{PngStage.create(source.toFile(),link.toFile(),file->{});throw new AssertionError("Symlink cache accepted");}catch(IOException expected){}
  Files.delete(link);Files.delete(unrelated);Files.delete(cache);Files.delete(source);Files.delete(root);
  System.out.println("PASS: staged bytes, preparation ordering, normal/error cleanup, unrelated-file preservation and symlink rejection.");
 }
}

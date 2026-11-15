package dev.dov.iconmatch;
import java.io.*;
import java.nio.file.*;

/** Owns exactly one temporary PNG; failure cleanup never touches unrelated cache files. */
public final class PngStage implements AutoCloseable {
 public interface Policy{void prepare(File file)throws Exception;}
 public final File file;private PngStage(File file){this.file=file;}
 public static PngStage create(File source,File directory,Policy policy)throws Exception{
  if(!directory.isDirectory()||Files.isSymbolicLink(directory.toPath()))throw new IOException("Android resource cache is unavailable.");
  File file=File.createTempFile("iconmatch-png-",".png",directory);boolean prepared=false;
  try{Files.copy(source.toPath(),file.toPath(),StandardCopyOption.REPLACE_EXISTING);policy.prepare(file);prepared=true;return new PngStage(file);}
  finally{if(!prepared)Files.deleteIfExists(file.toPath());}
 }
 public void close()throws IOException{Files.deleteIfExists(file.toPath());}
}

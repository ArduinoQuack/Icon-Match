import dev.dov.iconmatch.DexProtocol;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;

/** JVM tests against the real supplied client APK, without loading Android or Samsung code. */
public final class ProtocolCheck {
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("Provide the supplied Theme Park APK and an unrelated APK.");
        DexProtocol.Codes actual=DexProtocol.discover(new File(args[0]));
        if(actual.add!=88||actual.refresh!=89)throw new AssertionError("Unexpected protocol in supplied Theme Park 1.1.02.2.");
        System.out.println("PASS: real Theme Park client resolves add=88, refresh=89, with method signatures checked.");
        rejects(new File(args[1]));System.out.println("PASS: unrelated APK is rejected, with no guessed transaction fallback.");
        File incompatible=File.createTempFile("iconmatch-incompatible-",".apk");
        try{
            try(ZipFile source=new ZipFile(args[0]);ZipOutputStream out=new ZipOutputStream(new FileOutputStream(incompatible))){
                Enumeration<? extends ZipEntry> entries=source.entries();boolean changed=false;
                while(entries.hasMoreElements()){
                    ZipEntry entry=entries.nextElement();if(!entry.getName().matches("classes[0-9]*\\.dex"))continue;
                    ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=source.getInputStream(entry)){byte[] buffer=new byte[16384];int n;while((n=in.read(buffer))!=-1)bytes.write(buffer,0,n);}
                    byte[] data=bytes.toByteArray();byte[] pattern="TRANSACTION_addIconForThemePark".getBytes("UTF-8");
                    for(int i=0;i<=data.length-pattern.length;i++){
                        boolean match=true;for(int j=0;j<pattern.length;j++)if(data[i+j]!=pattern[j]){match=false;break;}
                        if(match){data[i+pattern.length-1]='X';changed=true;}
                    }
                    out.putNextEntry(new ZipEntry(entry.getName()));out.write(data);out.closeEntry();
                }
                if(!changed)throw new AssertionError("Compatibility test did not change the client protocol field.");
            }
            rejects(incompatible);System.out.println("PASS: client with a removed/renamed icon transaction is rejected.");
        }finally{Files.deleteIfExists(incompatible.toPath());}
        File corrupt=File.createTempFile("iconmatch-corrupt-",".apk");
        try{try(ZipOutputStream out=new ZipOutputStream(new FileOutputStream(corrupt))){out.putNextEntry(new ZipEntry("classes.dex"));out.write(new byte[112]);out.closeEntry();}rejects(corrupt);System.out.println("PASS: malformed DEX is rejected.");}finally{Files.deleteIfExists(corrupt.toPath());}
    }
    private static void rejects(File apk)throws Exception{try{DexProtocol.discover(apk);throw new AssertionError("Incompatible APK was accepted.");}catch(IOException expected){}}
}

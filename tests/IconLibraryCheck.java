import dev.dov.iconmatch.IconLibrary;
import java.io.*;
import java.util.*;
import java.util.zip.*;
public final class IconLibraryCheck {
 public static void main(String[] args)throws Exception{
  IconLibrary library=new IconLibrary();try(ZipFile pack=new ZipFile(args[0])){
   try(InputStream gallery=pack.getInputStream(pack.getEntry("assets/drawable.xml"))){library.readGallery(gallery);}if(library.search("").size()!=4148)throw new AssertionError("Gallery icons lost");
   try(InputStream mapping=pack.getInputStream(pack.getEntry("assets/appfilter.xml"))){library.readGallery(mapping);}
  }
  List<IconLibrary.Entry> all=library.search("");if(all.size()!=4261)throw new AssertionError("Mapping-only icons lost: "+all.size());
  if(library.search("drawer fingerprint dark").isEmpty())throw new AssertionError("Alternate design search failed");
  if(library.search("DRAWER").size()!=library.search("drawer").size())throw new AssertionError("Case-sensitive search");
  Set<String> unique=new HashSet<>();for(IconLibrary.Entry e:all)if(!unique.add(e.id)||e.label.isEmpty())throw new AssertionError("Duplicate or unnamed icon");
  library.add("../outside","");if(library.contains("../outside"))throw new AssertionError("Unsafe resource name accepted");
  List<IconLibrary.Entry> ordered=library.search("");for(int i=1;i<ordered.size();i++)if(ordered.get(i-1).label.compareToIgnoreCase(ordered.get(i).label)>0)throw new AssertionError("Unstable ordering");
  if(args.length>1){String table=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[1])),"UTF-8");java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\bdrawable/([a-z0-9_]+)").matcher(table);Set<String> available=new HashSet<>();while(m.find())available.add(m.group(1));library.retain(available::contains);if(library.search("").size()!=4136)throw new AssertionError("Missing/stale resources were not excluded");System.out.println("PASS: 4136 actual drawable icons retained; 125 stale pack declarations excluded.");}
  String external="<!DOCTYPE resources [<!ENTITY x SYSTEM 'file:///not-to-be-read'>]><resources><category title='Test'/><item drawable='safe'/>&x;</resources>";IconLibrary safe=new IconLibrary();safe.readGallery(new ByteArrayInputStream(external.getBytes("UTF-8")));if(!safe.contains("safe"))throw new AssertionError("Entity handling broke gallery");
  System.out.println("PASS: actual OneGlass gallery (4148), mapping union (4261), alternates, search, deduplication, names, ordering and blocked external entities.");
 }
}

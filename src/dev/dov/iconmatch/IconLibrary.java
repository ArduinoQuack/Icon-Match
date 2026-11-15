package dev.dov.iconmatch;
import java.io.*;
import java.util.*;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Complete pack gallery, with mapping-only icons included as well. No installed-app dependency. */
public final class IconLibrary {
 public static final class Entry {
  public final String id,label,category;
  Entry(String id,String category){this.id=id;this.category=category;StringBuilder title=new StringBuilder();for(String word:id.split("_")){if(word.isEmpty())continue;if(title.length()>0)title.append(' ');title.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));}label=title.toString();}
 }
 private final Map<String,Entry> icons=new LinkedHashMap<>();
 public void add(String id,String category){if(id==null||!id.matches("[a-z][a-z0-9_]*"))return;Entry old=icons.get(id);if(old==null||!category.isEmpty())icons.put(id,new Entry(id,category));}
 public boolean contains(String id){return icons.containsKey(id);}
 public void retain(java.util.function.Predicate<String> available){icons.entrySet().removeIf(entry->!available.test(entry.getKey()));}
 public void readGallery(InputStream stream)throws Exception{
  SAXParserFactory factory=SAXParserFactory.newInstance();factory.setNamespaceAware(false);
  factory.newSAXParser().parse(stream,new DefaultHandler(){String category="";
   public InputSource resolveEntity(String publicId,String systemId){return new InputSource(new StringReader(""));}
   public void startElement(String uri,String local,String name,Attributes attributes){if(name.equals("category"))category=Objects.toString(attributes.getValue("title"),"");else if(name.equals("item"))add(attributes.getValue("drawable"),category);}
  });
 }
 public List<Entry> search(String query){String[] words=query.toLowerCase(Locale.ROOT).trim().split("\\s+");List<Entry> result=new ArrayList<>();for(Entry e:icons.values()){String text=(e.id.replace('_',' ')+" "+e.label+" "+e.category).toLowerCase(Locale.ROOT);boolean matches=true;for(String word:words)if(!text.contains(word)){matches=false;break;}if(matches)result.add(e);}result.sort(Comparator.comparing((Entry e)->e.label,String.CASE_INSENSITIVE_ORDER).thenComparing(e->e.id));return result;}
}

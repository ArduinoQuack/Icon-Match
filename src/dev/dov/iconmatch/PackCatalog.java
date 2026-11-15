package dev.dov.iconmatch;

import android.content.*;
import android.content.pm.*;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.*;
import android.graphics.drawable.*;
import org.xmlpull.v1.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

public final class PackCatalog {
    public static final String PACK = "com.eatos.oneglass";
    private final Context pack;
    private final Resources resources;
    private final Map<String, String> exact = new HashMap<>();
    private final Map<String, Set<String>> packages = new HashMap<>();
    private final IconLibrary library=new IconLibrary();
    public final Bitmap frame;
    public final String styleHash;

    public PackCatalog(Context context) throws Exception {
        pack = context.createPackageContext(PACK, Context.CONTEXT_IGNORE_SECURITY);
        resources = pack.getResources();
        XmlPullParser parser;
        InputStream stream = null;
        String frameName = null;
        try {
            try {
                stream = pack.getAssets().open("appfilter.xml");
                parser = XmlPullParserFactory.newInstance().newPullParser(); parser.setInput(stream, "UTF-8");
            } catch (IOException missingAsset) {
                int id = resources.getIdentifier("appfilter", "xml", PACK);
                if (id == 0) throw new IOException("OneGlass has no readable icon mapping.");
                parser = resources.getXml(id);
            }
            int event;
            while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
                if (event != XmlPullParser.START_TAG) continue;
                if ("iconback".equals(parser.getName())) {
                    frameName = parser.getAttributeValue(null, "img");
                    if (frameName == null) frameName = parser.getAttributeValue(null, "img1");
                }
                if (!"item".equals(parser.getName())) continue;
                String component = parser.getAttributeValue(null, "component"), name = parser.getAttributeValue(null, "drawable");
                library.add(name,"");
                if (component == null || name == null) continue;
                if (component.startsWith("ComponentInfo{")) component = component.substring(14, component.length() - 1);
                ComponentName cn = ComponentName.unflattenFromString(component);
                if (cn == null) continue;
                exact.put(cn.flattenToString(), name);
                Set<String> names = packages.get(cn.getPackageName());
                if (names == null) { names = new HashSet<>(); packages.put(cn.getPackageName(), names); }
                names.add(name);
            }
        } finally { if (stream != null) stream.close(); }
        try(InputStream gallery=pack.getAssets().open("drawable.xml")){library.readGallery(gallery);}
        catch(IOException noAsset){int gallery=resources.getIdentifier("drawable","xml",PACK);if(gallery!=0){XmlResourceParser entries=resources.getXml(gallery);try{String category="";while(entries.next()!=XmlPullParser.END_DOCUMENT){if(entries.getEventType()!=XmlPullParser.START_TAG)continue;if("category".equals(entries.getName()))category=Objects.toString(entries.getAttributeValue(null,"title"),"");else if("item".equals(entries.getName()))library.add(entries.getAttributeValue(null,"drawable"),category);}}finally{entries.close();}}}
        library.retain(id->resources.getIdentifier(id,"drawable",PACK)!=0);
        if (frameName == null) throw new IOException("OneGlass does not declare a shared background.");
        frame = read(frameName);
        if (frame == null) throw new IOException("Cannot read the actual OneGlass glass frame.");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); frame.compress(Bitmap.CompressFormat.PNG, 100, bytes);
        PackageInfo info = context.getPackageManager().getPackageInfo(PACK, 0);
        styleHash = hex(MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray())) + ":" + info.getLongVersionCode()+":renderer4";
    }

    public String lookup(ComponentName component, String label) {
        String name = exact.get(component.flattenToString());
        if (name != null&&resources.getIdentifier(name,"drawable",PACK)!=0) return name;
        Set<String> candidates = packages.get(component.getPackageName());
        // Activity aliases are safe only when all entries for the package agree.
        if (candidates != null && candidates.size() == 1) {String candidate=candidates.iterator().next();if(resources.getIdentifier(candidate,"drawable",PACK)!=0)return candidate;}
        String resourceName = label.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
        if (resourceName.length() > 2 && resources.getIdentifier(resourceName, "drawable", PACK) != 0) return resourceName;
        return null;
    }
    public Bitmap read(String name) throws Exception {
        int id = resources.getIdentifier(name, "drawable", PACK);
        if (id == 0) return null;
        try (InputStream in = resources.openRawResource(id)) {
            BitmapFactory.Options options = new BitmapFactory.Options(); options.inScaled = false;
            Bitmap png = BitmapFactory.decodeStream(in, null, options);
            if (png != null) return png;
        }
        return draw(resources.getDrawable(id, pack.getTheme()), 192);
    }
    public boolean hasIcon(String id){return library.contains(id)&&resources.getIdentifier(id,"drawable",PACK)!=0;}
    public List<IconLibrary.Entry> icons(String query){return library.search(query);}
    public Bitmap[] examples() throws Exception { return new Bitmap[]{read("claude"), read("instagram"), read("gmail")}; }
    public static Bitmap draw(Drawable drawable, int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, size, size); drawable.draw(new Canvas(bitmap)); return bitmap;
    }
    public static String hex(byte[] bytes) { StringBuilder out = new StringBuilder(); for (byte b : bytes) out.append(String.format(Locale.ROOT, "%02x", b & 255)); return out.toString(); }
}

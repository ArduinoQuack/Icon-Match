package dev.dov.iconmatch;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import org.json.*;
import java.io.*;

/** The frame is copied at native size. AI controls only bounded, monochrome paths. */
public final class StyleRenderer {
    public static Bitmap compose(Bitmap frame, Bitmap glyph) throws Exception {
        Rect bounds = visibleBounds(glyph);
        if (bounds == null || bounds.width() < 3 || bounds.height() < 3) throw new IOException("The generated logo is empty.");
        Bitmap out = frame.copy(Bitmap.Config.ARGB_8888, true);
        // Match the measured ~116–124px largest logo dimension on a 192px OneGlass tile.
        float maximum = frame.getWidth() * .635f;
        float scale = maximum / Math.max(bounds.width(), bounds.height());
        float width = bounds.width() * scale, height = bounds.height() * scale;
        RectF destination = new RectF((out.getWidth() - width) / 2, (out.getHeight() - height) / 2,
                (out.getWidth() + width) / 2, (out.getHeight() + height) / 2);
        new Canvas(out).drawBitmap(glyph, bounds, destination, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        return out;
    }
    public static Bitmap monochrome(Drawable icon) {
        if (!(icon instanceof AdaptiveIconDrawable)) return null;
        Drawable mono = ((AdaptiveIconDrawable) icon).getMonochrome();
        if (mono == null) return null;
        Bitmap glyph = PackCatalog.draw(mono, 256);
        int[] pixels = new int[glyph.getWidth() * glyph.getHeight()]; glyph.getPixels(pixels, 0, glyph.getWidth(), 0, 0, glyph.getWidth(), glyph.getHeight());
        int nonzero = 0;
        for (int i = 0; i < pixels.length; i++) { int alpha = Color.alpha(pixels[i]); if (alpha > 32) nonzero++; pixels[i] = Color.argb(alpha, 255, 255, 255); }
        if (nonzero < 100 || nonzero > pixels.length * .8) return null;
        glyph.setPixels(pixels, 0, glyph.getWidth(), 0, 0, glyph.getWidth(), glyph.getHeight()); return glyph;
    }
    public static Bitmap generatedPnc(Context context) throws Exception {
        try(InputStream in=context.getAssets().open("pnc-logo.json")){java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return vector(new JSONObject(out.toString("UTF-8")));}
    }
    public static Bitmap vector(JSONObject json) throws Exception {
        if (json.getDouble("confidence") < .88) throw new IOException("AI was not confident about this logo; it will not be applied.");
        JSONArray paths = json.getJSONArray("paths");
        if (paths.length() < 1 || paths.length() > 16) throw new IOException("Invalid logo layer count.");
        Bitmap glyph = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(glyph); canvas.scale(5.12f, 5.12f);
        int total = 0;
        for (int i = 0; i < paths.length(); i++) {
            JSONObject layer = paths.getJSONObject(i); JSONArray commands = layer.getJSONArray("commands");
            if (commands.length() < 2 || commands.length() > 500 || (total += commands.length()) > 1000) throw new IOException("Logo path is too complex.");
            Path path = new Path(); path.setFillType(Path.FillType.EVEN_ODD);
            for (int j = 0; j < commands.length(); j++) {
                JSONObject command = commands.getJSONObject(j); String op = command.getString("op"); JSONArray values = command.getJSONArray("v");
                int expected = op.equals("M") || op.equals("L") ? 2 : op.equals("C") ? 6 : op.equals("Q") ? 4 : op.equals("Z") ? 0 : -1;
                if (values.length() != expected || (j == 0 && !op.equals("M"))) throw new IOException("AI returned an invalid drawing command.");
                float[] v = new float[expected];
                for (int k = 0; k < expected; k++) { v[k] = (float) values.getDouble(k); if (!Float.isFinite(v[k]) || v[k] < -5 || v[k] > 105) throw new IOException("AI coordinates are out of bounds."); }
                if (op.equals("M")) path.moveTo(v[0], v[1]);
                else if (op.equals("L")) path.lineTo(v[0], v[1]);
                else if (op.equals("C")) path.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]);
                else if (op.equals("Q")) path.quadTo(v[0], v[1], v[2], v[3]); else path.close();
            }
            double opacity = layer.getDouble("opacity");
            // Calibrated to the pack's composited secondary whites, never arbitrary AI colors.
            double[] palette={.3,.45,.6,.8,1};double chosen=1,distance=Double.MAX_VALUE;
            for(double allowed:palette)if(Math.abs(allowed-opacity)<distance){distance=Math.abs(allowed-opacity);chosen=allowed;}
            int alpha = (int)Math.round(chosen*255);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); paint.setColor(Color.argb(alpha, 255, 255, 255)); canvas.drawPath(path, paint);
        }
        Rect bounds = visibleBounds(glyph);
        if (bounds == null) throw new IOException("AI generated no visible logo.");
        return glyph;
    }
    private static Rect visibleBounds(Bitmap glyph) {
        int width = glyph.getWidth(), height = glyph.getHeight(); int[] pixels = new int[width * height]; glyph.getPixels(pixels, 0, width, 0, 0, width, height);
        int left = width, top = height, right = -1, bottom = -1;
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) if (Color.alpha(pixels[y * width + x]) > 16) { left = Math.min(left, x); right = Math.max(right, x); top = Math.min(top, y); bottom = Math.max(bottom, y); }
        return right < left ? null : new Rect(left, top, right + 1, bottom + 1);
    }
    public static void save(Bitmap image, File destination) throws Exception {
        if (!destination.getParentFile().isDirectory() && !destination.getParentFile().mkdirs()) throw new IOException("Cannot create icon cache.");
        File temporary = new File(destination.getParentFile(), destination.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temporary)) { if (!image.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("Cannot save icon."); out.getFD().sync(); }
        android.system.Os.rename(temporary.getAbsolutePath(), destination.getAbsolutePath());
    }
}

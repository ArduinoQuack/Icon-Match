package dev.dov.iconmatch;

import android.content.Context;
import android.graphics.*;
import android.os.Looper;
import android.system.*;
import org.json.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Short-lived root helper for queued Apply, Undo and launcher refresh. */
public final class RootMain {
    private static final File ICONS = new File("/data/overlays/themepark/icons");
    private static String stage = "root";
    private static File appFiles, backup;
    private static JSONObject journal;

    public static void main(String[] args) {
        try {
            if (android.os.Process.myUid() != 0) throw new Exception("Root access was not granted.");
            if (args.length != 3 || !Arrays.asList("apply", "undo", "root", "watch-start", "watch-stop", "refresh").contains(args[0])) throw new Exception("Invalid request.");
            if (!args[2].matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) throw new Exception("Invalid target package.");
            if(args[0].equals("root")){System.out.println("ICONMATCH_RESULT={\"ok\":true,\"stage\":\"permission\",\"message\":\"Root access granted.\"}");System.exit(0);return;}
            stage="framework-bootstrap";
            Context context = RootEnvironment.context();
            appFiles = new File(args[1]).getCanonicalFile();
            File expected = new File(context.getPackageManager().getApplicationInfo("dev.dov.iconmatch", 0).dataDir, "files").getCanonicalFile();
            if (!appFiles.equals(expected)) throw new Exception("Unexpected app files directory.");
            backup = new File(new File(appFiles, "native-icon-backups"), args[2]);
            new Thread(() -> {
                JSONObject result;
                try { result = execute(context, args[0], args[2]); }
                catch (Throwable error) {
                    result = new JSONObject();
                    try {
                        result.put("ok", false).put("stage", stage).put("message", Failure.message(error)).put("detail",Failure.detail(error));
                        result.put("undoAvailable", new File(backup, "journal.json").isFile()||new File(new File(new File(appFiles,"samsung-icon-files"),args[2]),"state.properties").isFile()||new File(new File(new File(appFiles,"resource-icons"),args[2]),"state.json").isFile());
                        result.put("diagnostics",RootDiagnostics.collect(context,args[2]));
                    } catch (JSONException ignored) {}
                }
                System.out.println("ICONMATCH_RESULT=" + result.toString());
                System.out.flush();
                System.exit(result.optBoolean("ok") ? 0 : 1);
            }, "iconmatch-native").start();
            Looper.loop();
        } catch (Throwable error) {
            JSONObject result = new JSONObject();
            try { result.put("ok", false).put("stage", stage).put("message", Failure.message(error)).put("detail",Failure.detail(error)); } catch (JSONException ignored) {}
            System.out.println("ICONMATCH_RESULT=" + result.toString());
            System.exit(1);
        }
    }

    private static JSONObject execute(Context context, String action, String target) throws Exception {
        if (action.equals("root")) return new JSONObject().put("ok", true).put("message", "Root access is ready.");
        if (action.equals("watch-start")) return WatcherMain.start(context, appFiles);
        if (action.equals("watch-stop")) return WatcherMain.stop(appFiles);
        if(action.equals("refresh")){stage="refresh-home-icons";return SamsungIconFiles.refresh(context);}
        if(action.equals("undo")){
            JSONArray restored=new JSONArray();
            if(new File(new File(new File(appFiles,"samsung-icon-files"),target),"state.properties").isFile()){
                stage="restore-samsung-icon-files";restored.put(new SamsungIconFiles(context,appFiles,target).undo());
            }
            stage="restore-resource-icon";ResourceIcon resource=new ResourceIcon(context,appFiles,target);if(resource.hasState())restored.put(resource.undo());
            if(new File(backup,"journal.json").isFile()){stage="restore-legacy-icon-files";restored.put(undo());}
            new SamsungIconTheme(context,appFiles).release();SamsungIconFiles.refreshAfterUndo(context);
            return new JSONObject().put("ok",true).put("stage","icon-restored").put("target",target).put("undoAvailable",false).put("restored",restored);
        }
        stage="activate-icon-rendering";SamsungIconTheme theme=new SamsungIconTheme(context,appFiles);theme.begin();
        JSONObject applied;
        try{stage="samsung-icon-files";applied=new SamsungIconFiles(context,appFiles,target).apply();}
        catch(Exception error){try{theme.failed();}catch(Exception rollback){error.addSuppressed(rollback);}throw error;}
        applied.put("iconTheme",applied.getJSONObject("verification").optString("activeIconTheme"));
        try{new ResourceIcon(context,appFiles,target).retire();applied.put("legacyResourceOverlay","retired");}catch(Exception cleanup){applied.put("legacyResourceCleanup",Failure.message(cleanup));}return applied;
    }

    private static JSONObject undo() throws Exception {
        stage = "read-backup";
        File journalFile = new File(backup, "journal.json");
        if (!journalFile.isFile()) return new JSONObject().put("ok", true).put("stage", "nothing-to-undo").put("message", "No test is active.").put("undoAvailable", false);
        journal = new JSONObject(new String(Files.readAllBytes(journalFile.toPath()), "UTF-8"));
        JSONObject before = journal.getJSONObject("before"), after = journal.optJSONObject("after");
        if (after == null) throw new Exception("The previous test was interrupted before changes were recorded. Reapply your saved icon set in Theme Park to restore it.");
        JSONObject current = snapshot();
        Set<String> changes = changed(before, after);
        // Only restore files changed by this test. Refuse to overwrite a subsequent change.
        for (String rel : changes) {
            String now = hash(current, rel);
            if (!Objects.equals(now, hash(after, rel)) && !Objects.equals(now, hash(before, rel)))
                throw new Exception("An icon file changed after the test. Reapply your saved icon set in Theme Park to restore it.");
        }
        stage = "restore-original-icons";
        for (String rel : changes) {
            if (Objects.equals(hash(current, rel), hash(before, rel))) continue;
            File destination = inside(ICONS, rel);
            if (!before.has(rel)) {
                Files.deleteIfExists(destination.toPath());
            } else {
                File source = inside(new File(backup, "originals"), rel);
                JSONObject metadata = before.getJSONObject(rel);
                if (!digest(source).equals(metadata.getString("sha256"))) throw new IOException("Undo backup integrity check failed.");
                if (!destination.getParentFile().isDirectory() && !destination.getParentFile().mkdirs()) throw new IOException("Cannot recreate icon directory.");
                Files.copy(source.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Os.chown(destination.getAbsolutePath(), metadata.getInt("uid"), metadata.getInt("gid"));
                Os.chmod(destination.getAbsolutePath(), metadata.getInt("mode"));
                restoreLabel(destination, metadata.optString("label", ""));
            }
        }
        stage = "refresh-restored-icons";
        JSONObject restored = snapshot();
        for (String rel : changes) if (!Objects.equals(hash(restored, rel), hash(before, rel))) throw new IOException("Could not verify the restored icon files.");
        removeTree(backup);
        return new JSONObject().put("ok", true).put("stage", "restored").put("message", "Original icon files restored. Check your app drawer.").put("undoAvailable", false);
    }

    private static JSONObject snapshot() throws Exception {
        TreeMap<String, JSONObject> files = new TreeMap<>();
        long[] total = {0}; scan(ICONS, files, total, 0);
        JSONObject out = new JSONObject();
        for (Map.Entry<String, JSONObject> e : files.entrySet()) out.put(e.getKey(), e.getValue());
        return out;
    }
    private static void scan(File folder, Map<String, JSONObject> files, long[] total, int depth) throws Exception {
        if (depth > 5) throw new IOException("Unexpected icon directory layout.");
        File[] children = folder.listFiles();
        if (children == null) throw new IOException("Cannot read Samsung icon files.");
        for (File f : children) {
            if (Files.isSymbolicLink(f.toPath())) throw new IOException("Unexpected symbolic link in icon storage.");
            if (f.isDirectory()) { scan(f, files, total, depth + 1); continue; }
            if (!f.isFile()) throw new IOException("Unexpected icon storage entry.");
            total[0] += f.length();
            if (files.size() >= 8192 || f.length() > 8L * 1024 * 1024 || total[0] > 192L * 1024 * 1024) throw new IOException("Icon theme is too large for this test backup.");
            StructStat st = Os.stat(f.getAbsolutePath());
            JSONObject metadata = new JSONObject().put("sha256", digest(f)).put("uid", st.st_uid).put("gid", st.st_gid).put("mode", st.st_mode & 0777);
            try { metadata.put("label", Class.forName("android.os.SELinux").getMethod("getFileContext", String.class).invoke(null, f.getAbsolutePath())); } catch (Exception ignored) {}
            String rel = ICONS.toPath().relativize(f.toPath()).toString();
            files.put(rel, metadata);
        }
    }
    private static void restoreLabel(File file, String label) throws Exception {
        if (!label.isEmpty()) {
            try {
                Object ok = Class.forName("android.os.SELinux").getMethod("setFileContext", String.class, String.class).invoke(null, file.getAbsolutePath(), label);
                if (Boolean.TRUE.equals(ok)) return;
            } catch (Exception ignored) {}
        }
        Process restore = new ProcessBuilder("/system/bin/restorecon", file.getAbsolutePath()).redirectErrorStream(true).start();
        if (!restore.waitFor(5, java.util.concurrent.TimeUnit.SECONDS) || restore.exitValue() != 0) throw new IOException("The original file security label could not be restored.");
    }
    private static Set<String> changed(JSONObject a, JSONObject b) throws Exception {
        Set<String> all = new TreeSet<>(keys(a)); all.addAll(keys(b));
        Set<String> out = new TreeSet<>();
        for (String rel : all) if (!Objects.equals(hash(a, rel), hash(b, rel))) out.add(rel);
        return out;
    }
    private static String hash(JSONObject map, String rel) throws Exception { return map.has(rel) ? map.getJSONObject(rel).getString("sha256") : null; }
    private static boolean same(JSONObject a, JSONObject b) throws Exception { return changed(a, b).isEmpty(); }
    private static List<String> keys(JSONObject json) { List<String> out = new ArrayList<>(); Iterator<String> it = json.keys(); while (it.hasNext()) out.add(it.next()); return out; }
    private static File inside(File root, String rel) throws Exception {
        File file = new File(root, rel).getCanonicalFile();
        if (rel.startsWith("/") || !file.getPath().startsWith(root.getCanonicalPath() + "/")) throw new IOException("Unexpected icon file path.");
        return file;
    }
    private static String digest(File file) throws Exception {
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(file)) { byte[] bytes = new byte[32768]; int n; while ((n = in.read(bytes)) != -1) sha.update(bytes, 0, n); }
        StringBuilder hex = new StringBuilder(); for (byte b : sha.digest()) hex.append(String.format(Locale.ROOT, "%02x", b & 255)); return hex.toString();
    }
    private static void removeTree(File root) throws Exception {
        if (Files.isSymbolicLink(root.toPath())) throw new IOException("Unexpected link in backup.");
        File[] children = root.listFiles();
        if (children != null) for (File child : children) { if (child.isDirectory()) removeTree(child); else Files.delete(child.toPath()); }
        Files.deleteIfExists(root.toPath());
    }
}

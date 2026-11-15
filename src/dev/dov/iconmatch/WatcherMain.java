package dev.dov.iconmatch;

import android.content.*;
import android.net.Uri;
import android.os.*;
import org.json.JSONObject;
import java.io.*;
import java.nio.channels.*;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;

/** Root-owned, event-driven package watcher. No timers, microphone, polling or wake lock. */
public final class WatcherMain {
    private static RandomAccessFile lockFile;
    private static FileLock lock;
    public static void main(String[] args) throws Exception {
        if (android.os.Process.myUid() != 0 || args.length != 1) return;
        File files = new File(args[0]).getCanonicalFile();
        lockFile = new RandomAccessFile(new File(files, "watcher.lock"), "rw");
        lock = lockFile.getChannel().tryLock(); if (lock == null) return;
        Context context = RootEnvironment.context();
        File expected = new File(context.getPackageManager().getApplicationInfo("dev.dov.iconmatch", 0).dataDir, "files").getCanonicalFile();
        if (!files.equals(expected)) return;
        File pid = new File(files, "watcher.pid");
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED); filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED); filter.addAction(Intent.ACTION_PACKAGE_CHANGED); filter.addDataScheme("package");
        context.registerReceiver(new BroadcastReceiver() {
            public void onReceive(Context ctx, Intent event) {
                String pkg = event.getData() == null ? null : event.getData().getSchemeSpecificPart();
                if (pkg == null) return;
                if(pkg.equals("dev.dov.iconmatch") && Intent.ACTION_PACKAGE_REMOVED.equals(event.getAction()) && !event.getBooleanExtra(Intent.EXTRA_REPLACING,false)) System.exit(0);
                try {
                    Intent signal = new Intent("dev.dov.iconmatch.PACKAGES_CHANGED").setComponent(new ComponentName("dev.dov.iconmatch", "dev.dov.iconmatch.EventReceiver"));
                    signal.putExtra("package", pkg);
                    signal.putExtra("event",event.getAction());signal.putExtra("replacing",event.getBooleanExtra(Intent.EXTRA_REPLACING,false));
                    UserHandle owner = (UserHandle) UserHandle.class.getMethod("of", int.class).invoke(null, 0);
                    Context.class.getMethod("sendBroadcastAsUser", Intent.class, UserHandle.class).invoke(context, signal, owner);
                    if (pkg.equals("dev.dov.iconmatch") && Intent.ACTION_PACKAGE_REPLACED.equals(event.getAction())) System.exit(0);
                } catch (Exception failure) { System.err.println("Package event delivery failed: " + failure.getClass().getSimpleName()); }
            }
        }, filter, Context.RECEIVER_EXPORTED);
        try (FileOutputStream out = new FileOutputStream(pid)) { out.write(Integer.toString(android.os.Process.myPid()).getBytes("UTF-8")); }
        Looper.loop();
    }
    private static int alive(File files) {
        try {
            int pid = Integer.parseInt(new String(Files.readAllBytes(new File(files, "watcher.pid").toPath()), "UTF-8").trim());
            String command = new String(Files.readAllBytes(new File("/proc/" + pid + "/cmdline").toPath()), "UTF-8");
            return command.contains("IconMatchWatcher") ? pid : 0;
        } catch (Exception ignored) { return 0; }
    }
    public static JSONObject start(Context context, File files) throws Exception {
        if (alive(files) != 0) return new JSONObject().put("ok", true).put("message", "Automatic install watcher is running.");
        String apk = System.getenv("CLASSPATH");
        if(apk==null||apk.isEmpty())throw new IOException("The root helper classpath is unavailable.");
        ProcessBuilder command = new ProcessBuilder("/system/bin/app_process", "/system/bin", "--nice-name=IconMatchWatcher", "dev.dov.iconmatch.WatcherMain", files.getAbsolutePath());
        command.environment().put("CLASSPATH", apk);
        command.redirectOutput(new File(files, "watcher.log")).redirectErrorStream(true); command.start();
        for (int i = 0; i < 20; i++) { Thread.sleep(100); if (alive(files) != 0) return new JSONObject().put("ok", true).put("message", "Automatic install watcher started."); }
        throw new IOException("The install watcher could not start. Automatic reconciliation will retry later.");
    }
    public static JSONObject stop(File files) throws Exception {
        int pid = alive(files); if (pid != 0) android.os.Process.sendSignal(pid, 15);
        for(int i=0;i<20&&alive(files)==pid&&pid!=0;i++)Thread.sleep(50);
        return new JSONObject().put("ok", true).put("message", "Automatic install watcher stopped.");
    }
}

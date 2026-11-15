package dev.dov.iconmatch;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;

public final class AppDb extends SQLiteOpenHelper {
    public AppDb(Context context) { super(context, "icons.db", null, 3); }
    public void onCreate(SQLiteDatabase db) { db.execSQL("CREATE TABLE apps(pkg TEXT PRIMARY KEY,label TEXT,source TEXT DEFAULT '',style TEXT DEFAULT '',kind TEXT DEFAULT '',status TEXT DEFAULT 'existing',attempts INTEGER DEFAULT 0,retry INTEGER DEFAULT 0,error TEXT DEFAULT '',touched INTEGER DEFAULT 0,started INTEGER DEFAULT 0)");db.execSQL("CREATE TABLE batch_apps(pkg TEXT PRIMARY KEY)"); }
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {if(oldVersion<2)db.execSQL("ALTER TABLE apps ADD COLUMN started INTEGER DEFAULT 0");if(oldVersion<3)db.execSQL("CREATE TABLE batch_apps(pkg TEXT PRIMARY KEY)");}
    public boolean known(String pkg) { try (Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM apps WHERE pkg=?", new String[]{pkg})) { return c.moveToFirst(); } }
    public void baseline(String pkg, String label) { ContentValues v = new ContentValues(); v.put("pkg", pkg); v.put("label", label); getWritableDatabase().insertWithOnConflict("apps", null, v, SQLiteDatabase.CONFLICT_IGNORE); }
    public void queue(String pkg, String label) { baseline(pkg, label); ContentValues v = new ContentValues(); v.put("status", "queued"); v.put("error", ""); v.put("retry", 0); v.put("attempts", 0);v.put("started",0);v.put("touched",System.currentTimeMillis()); getWritableDatabase().update("apps", v, "pkg=?", new String[]{pkg}); }
    public Row row(String pkg) { try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM apps WHERE pkg=?", new String[]{pkg})) { return c.moveToFirst() ? new Row(c) : null; } }
    public List<Row> rows() { List<Row> out = new ArrayList<>(); try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM apps WHERE status<>'existing' ORDER BY touched DESC,label COLLATE NOCASE", null)) { while (c.moveToNext()) out.add(new Row(c)); } return out; }
    public List<Row> batchRows(){List<Row> out=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT apps.* FROM batch_apps JOIN apps ON apps.pkg=batch_apps.pkg ORDER BY apps.label COLLATE NOCASE",null)){while(c.moveToNext())out.add(new Row(c));}return out;}
    public int queueAll(List<Targets> installed){SQLiteDatabase database=getWritableDatabase();int count=0;database.beginTransaction();try{
        database.delete("batch_apps",null,null);
        for(Targets target:installed){Row prior=row(target.pkg);String status=prior==null?"existing":prior.status;if(BatchPolicy.excluded(status))continue;
            if(BatchPolicy.queue(status))queue(target.pkg,target.label);
            ContentValues member=new ContentValues();member.put("pkg",target.pkg);database.insertOrThrow("batch_apps",null,member);count++;
        }
        database.setTransactionSuccessful();return count;
    }finally{database.endTransaction();}}
    public void state(String pkg, String status, String error, long retry, boolean increment) {
        if(status.equals("generating"))getWritableDatabase().execSQL("UPDATE apps SET started=? WHERE pkg=?",new Object[]{System.currentTimeMillis(),pkg});
        else if(status.equals("applying"))getWritableDatabase().execSQL("UPDATE apps SET started=? WHERE pkg=? AND (started=0 OR status NOT IN ('ready','reviewing','generating'))",new Object[]{System.currentTimeMillis(),pkg});
        ContentValues v = new ContentValues(); v.put("status", status); v.put("error", error); v.put("retry", retry); v.put("touched", System.currentTimeMillis()); getWritableDatabase().update("apps", v, "pkg=?", new String[]{pkg});
        if (increment) getWritableDatabase().execSQL("UPDATE apps SET attempts=attempts+1 WHERE pkg=?", new Object[]{pkg});
    }
    public void generated(String pkg, String source, String style, String kind) {
        ContentValues v = new ContentValues(); v.put("source", source); v.put("style", style); v.put("kind", kind); v.put("status", "ready"); v.put("attempts", 0); v.put("error", ""); v.put("retry", 0); v.put("touched", System.currentTimeMillis()); getWritableDatabase().update("apps", v, "pkg=?", new String[]{pkg});
    }
    public static final class Row {
        public final String pkg,label,source,style,kind,status,error; public final int attempts; public final long retry,started,touched;
        Row(Cursor c) { pkg = s(c,"pkg"); label=s(c,"label"); source=s(c,"source"); style=s(c,"style"); kind=s(c,"kind"); status=s(c,"status"); error=s(c,"error"); attempts=c.getInt(c.getColumnIndexOrThrow("attempts")); retry=c.getLong(c.getColumnIndexOrThrow("retry"));started=c.getLong(c.getColumnIndexOrThrow("started"));touched=c.getLong(c.getColumnIndexOrThrow("touched")); }
        private String s(Cursor c, String key) { return c.getString(c.getColumnIndexOrThrow(key)); }
    }
}

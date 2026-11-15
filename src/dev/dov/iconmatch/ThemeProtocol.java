package dev.dov.iconmatch;

import android.content.*;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.os.*;
import java.io.File;
import java.lang.reflect.*;

/** Discover the installed Samsung client's own Binder protocol; no copied Samsung code. */
public final class ThemeProtocol implements AutoCloseable {
    private static final String DESCRIPTOR = "com.samsung.android.thememanager.IThemeManager";
    private final Context context;
    private volatile IBinder binder;
    private final int addCode, refreshCode;
    private RegisteredCaller registeredCaller;
    public ThemeProtocol(Context context) throws Exception {
        this.context = context;
        ApplicationInfo themePark = context.getPackageManager().getApplicationInfo("com.samsung.android.themedesigner", 0);
        DexProtocol.Codes codes=DexProtocol.discover(new File(themePark.sourceDir));
        addCode = codes.add;
        refreshCode = codes.refresh;
        if (addCode == refreshCode) throw new IOExceptionLike("Samsung protocol is not compatible.");
    }
    public void connect() throws Exception {
        Intent intent = new Intent().setComponent(new ComponentName("com.samsung.android.themecenter", "com.samsung.android.thememanager.ThemeManagerService"));
        registeredCaller=new RegisteredCaller();binder=registeredCaller.bind(intent);
        if (!DESCRIPTOR.equals(binder.getInterfaceDescriptor())) throw new IOExceptionLike("Unexpected theme service interface.");
    }
    public void add(String packageName, Bitmap bitmap) throws Exception {
        Parcel data = Parcel.obtain(), reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR); data.writeString(packageName); data.writeString(null);
            data.writeInt(1); bitmap.writeToParcel(data, 0);
            if (!binder.transact(addCode, data, reply, 0)) throw new IOExceptionLike("Samsung rejected the icon transaction.");
            reply.readException();
        } finally { reply.recycle(); data.recycle(); }
    }
    public void refresh() throws Exception {
        Parcel data = Parcel.obtain(), reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR); data.writeInt(1);
            if (!binder.transact(refreshCode, data, reply, 0)) throw new IOExceptionLike("Samsung rejected the refresh transaction.");
            reply.readException();
        } finally { reply.recycle(); data.recycle(); }
    }
    public void close() {
        if(registeredCaller!=null)registeredCaller.close();
    }
    private static final class IOExceptionLike extends Exception { IOExceptionLike(String message) { super(message); } }
}

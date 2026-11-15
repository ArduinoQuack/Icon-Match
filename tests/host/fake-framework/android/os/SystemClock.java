package android.os;public final class SystemClock{public static long now=0,step=0;public static long elapsedRealtime(){now+=step;return now;}}

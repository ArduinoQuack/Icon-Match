package android.content;import android.os.*;public interface IContentProvider{Bundle call(AttributionSource source,String authority,String method,String arg,Bundle extras)throws Exception;}

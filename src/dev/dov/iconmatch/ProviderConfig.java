package dev.dov.iconmatch;
import android.content.Context;
import org.json.JSONObject;
import java.net.URI;
public final class ProviderConfig {
 public static final String DEFAULT_BASE="https://cliproxy.dovgertz.com/v1",DEFAULT_MODEL="gpt-6.1-sol";
 public static String base(Context context){return context.getSharedPreferences("settings",0).getString("baseURL",DEFAULT_BASE);}
 public static String model(Context context){return DEFAULT_MODEL;}
 public static String authorizedKey(Context context)throws Exception{String host=new URI(base(context)).getHost(),bound=context.getSharedPreferences("settings",0).getString("key_host","");if(!host.equals(bound))throw new Exception("Import your connection file to authorize this AI endpoint.");return KeyStoreSecret.read(context);}
 public static void save(Context context,JSONObject config)throws Exception{
  String provider=config.optString("provider","openai");if(!provider.equals("openai"))throw new Exception("Use an OpenAI-compatible provider.");
  String base=config.optString("baseURL",DEFAULT_BASE).trim().replaceAll("/+$","");URI uri=new URI(base);
  if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null)throw new Exception("Use an HTTPS API base URL without credentials in the address.");
  String model=DEFAULT_MODEL;
  String key=config.optString("apiKey","").trim();String oldHost=context.getSharedPreferences("settings",0).getString("key_host","");
  if(key.isEmpty()&&KeyStoreSecret.configured(context)&&!oldHost.isEmpty()&&!oldHost.equals(uri.getHost()))throw new Exception("Import or enter the key for the new API host.");
  if(!key.isEmpty())KeyStoreSecret.save(context,key);
  context.getSharedPreferences("settings",0).edit().putString("provider",provider).putString("baseURL",base).putString("model",model).putString("key_host",uri.getHost()).apply();
 }
 public static java.util.function.UnaryOperator<String> redactor(Context context){String saved="";try{saved=KeyStoreSecret.read(context);}catch(Exception ignored){}final String key=saved;return text->text==null?"":key.isEmpty()?text:text.replace(key,"[redacted]");}
 public static String redact(Context context,String text){return redactor(context).apply(text);}
}

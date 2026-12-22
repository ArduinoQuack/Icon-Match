package dev.dov.iconmatch;
import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.os.*;
import android.util.Base64;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
 private final Object catalogLock=new Object();private WebView web;private final Handler main=new Handler(Looper.getMainLooper());private final ExecutorService work=Executors.newSingleThreadExecutor(),reads=Executors.newSingleThreadExecutor();
 private final Map<String,Targets> targets=new LinkedHashMap<>();private final Set<String> packMatches=new HashSet<>();
 private volatile String catalogKey="",lastStatePayload="",lastUiState="";private long catalogSerial;
 private volatile PackCatalog pack;private volatile boolean loaded;private volatile String preview="",lastError="";
 public void onCreate(Bundle state){super.onCreate(state);if(state!=null)lastUiState=state.getString("uiState","");migrate();
  web=new WebView(this);web.setBackgroundColor(Color.rgb(16,17,18));web.setOverScrollMode(View.OVER_SCROLL_NEVER);
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(false);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setSupportMultipleWindows(false);settings.setAlgorithmicDarkeningAllowed(false);
  getSharedPreferences("settings",0).edit().putString("user_agent",WebSettings.getDefaultUserAgent(this)).apply();
  web.addJavascriptInterface(new Bridge(),"Native");web.setWebViewClient(new WebViewClient(){public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}});
  FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Color.rgb(16,17,18));frame.addView(web,new FrameLayout.LayoutParams(-1,-1));
  frame.setOnApplyWindowInsetsListener((view,insets)->{Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());view.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});
  setContentView(frame);try{web.loadDataWithBaseURL("https://appassets.androidplatform.net/",read(getAssets().open("index.html"),2*1024*1024),"text/html","UTF-8",null);}catch(Exception error){lastError=error.getMessage();}
 }
 private void migrate(){android.content.SharedPreferences p=getSharedPreferences("settings",0);if(!p.getBoolean("ui3",false)){
   p.edit().putBoolean("ui3",true).putString("model",ProviderConfig.DEFAULT_MODEL).putString("baseURL",ProviderConfig.DEFAULT_BASE).putBoolean("root_granted",false).putBoolean("filter_missing",true).putBoolean("filter_system",true).apply();
   try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows())if(Arrays.asList("root_needed","retry","apply_error").contains(r.status))db.queue(r.pkg,r.label);}
  }if(!p.getBoolean("ui4",false)){p.edit().putBoolean("ui4",true).putString("model",ProviderConfig.DEFAULT_MODEL).putBoolean("ai_verified",false).apply();try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows())if(Arrays.asList("root_needed","retry","apply_error").contains(r.status))db.queue(r.pkg,r.label);}}if(!p.getBoolean("ui5",false)){
   p.edit().putBoolean("ui5",true).apply();try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows())if(Arrays.asList("root_needed","apply_error","generating","reviewing","applying").contains(r.status))db.queue(r.pkg,r.label);}Jobs.kick(this);
  }if(!p.getBoolean("ui6",false)){p.edit().putBoolean("ui6",true).apply();try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows())if(Arrays.asList("root_needed","apply_error","applying").contains(r.status))db.queue(r.pkg,r.label);}Jobs.kick(this);}if(!p.getBoolean("ui7",false)){p.edit().putBoolean("ui7",true).apply();try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
   // This update changes transport only; its launcher artwork is identical to 0.6.
   if(r.pkg.equals(getPackageName())&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
   if(Arrays.asList("root_needed","apply_error","applying").contains(r.status))db.queue(r.pkg,r.label);
  }}Jobs.kick(this);}if(!p.getBoolean("ui8",false)){p.edit().putBoolean("ui8",true).apply();try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
   if(r.pkg.equals(getPackageName())&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
   if(Arrays.asList("root_needed","apply_error","applying").contains(r.status))db.queue(r.pkg,r.label);
  }}Jobs.kick(this);}if(!p.getBoolean("ui9",false)){p.edit().putBoolean("ui9",true).apply();try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
   if(r.pkg.equals(getPackageName())&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
   if(Arrays.asList("root_needed","apply_error","applying").contains(r.status))db.queue(r.pkg,r.label);
  }}Jobs.kick(this);}if(!p.getBoolean("ui10",false)){try(AppDb db=new AppDb(this)){AppDb.Row r=db.row(getPackageName());if(r!=null&&!BatchPolicy.excluded(r.status)&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}}p.edit().putBoolean("ui10",true).apply();}if(!p.getBoolean("ui11",false)){try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
   if(r.pkg.equals(getPackageName())&&!BatchPolicy.excluded(r.status)&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
   if(!BatchPolicy.excluded(r.status)&&Arrays.asList("apply_error","root_needed","applying").contains(r.status))db.queue(r.pkg,r.label);
  }for(Targets target:Targets.list(this))if(Arrays.asList("com.sec.android.app.clockpackage","com.samsung.android.calendar","com.android.calendar","com.android.deskclock","com.samsung.android.game.gamehome").contains(target.pkg)){AppDb.Row row=db.row(target.pkg);if(row==null||!BatchPolicy.excluded(row.status))db.queue(target.pkg,target.label);}}p.edit().putBoolean("ui11",true).apply();Jobs.kick(this);}if(!p.getBoolean("ui12",false)){try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
   if(r.pkg.equals(getPackageName())&&!BatchPolicy.excluded(r.status)&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
   if(!BatchPolicy.excluded(r.status)&&Arrays.asList("apply_error","root_needed","applying").contains(r.status))db.queue(r.pkg,r.label);
  }}p.edit().putBoolean("ui12",true).apply();Jobs.kick(this);}if(!p.getBoolean("ui13",false)){try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
   if(r.pkg.equals(getPackageName())&&!BatchPolicy.excluded(r.status)&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
   if(!BatchPolicy.excluded(r.status)&&Arrays.asList("apply_error","root_needed","applying").contains(r.status))db.queue(r.pkg,r.label);
  }}p.edit().putBoolean("ui13",true).apply();Jobs.kick(this);}if(!p.getBoolean("ui14",false)){try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
   if(r.pkg.equals(getPackageName())&&!BatchPolicy.excluded(r.status)&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
   if(!BatchPolicy.excluded(r.status)&&Arrays.asList("apply_error","root_needed","applying").contains(r.status))db.queue(r.pkg,r.label);
  }}p.edit().putBoolean("ui14",true).apply();Jobs.kick(this);}if(!p.getBoolean("ui15",false)){try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
   if(r.pkg.equals(getPackageName())&&!BatchPolicy.excluded(r.status)&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
   if(!BatchPolicy.excluded(r.status)&&Arrays.asList("apply_error","root_needed","applying").contains(r.status))db.queue(r.pkg,r.label);
  }}p.edit().putBoolean("ui15",true).apply();Jobs.kick(this);}if(!p.getBoolean("ui16",false)){
   java.util.Set<String> pending=new java.util.HashSet<>(p.getStringSet("launcher_refresh_pending",java.util.Collections.emptySet()));
   try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows()){
    if(r.pkg.equals(getPackageName())&&!BatchPolicy.excluded(r.status)&&r.source.startsWith("apk:")&&IconEngine.ready(this,r.pkg).isFile())try{db.generated(r.pkg,OriginalIcons.identity(this,new Targets(r.label,new ComponentName(r.pkg,MainActivity.class.getName()))),r.style,r.kind);}catch(Exception ignored){}
    if(!BatchPolicy.excluded(r.status)&&java.util.Arrays.asList("applied","apply_error","root_needed","applying").contains(r.status))db.queue(r.pkg,r.label);
   }}p.edit().putStringSet("launcher_refresh_pending",pending).putBoolean("ui16",true).apply();Jobs.kick(this);}}
 protected void onPause(){if(web!=null){web.onPause();web.pauseTimers();}super.onPause();}
 protected void onResume(){super.onResume();if(web!=null){web.resumeTimers();web.onResume();}InstallWatchService.enable(this);if(loaded)reads.execute(()->{try{catalog();sendState();}catch(Exception ignored){}});}
 private final class Bridge{
  @JavascriptInterface public void request(String action,String data){
   if(data==null||data.length()>65536||isDestroyed())return;
   try{JSONObject value=new JSONObject(data);long request=value.optLong("_request",0);
    if(action.equals("uiState")){value.remove("_request");lastUiState=value.toString();return;}
    if(action.equals("state")){sendState();ack(request,action,true);return;}
    if(action.equals("import")){main.post(()->{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),81);ack(request,action,true);});return;}
    if(action.equals("finish")){main.post(()->finish());return;}
    if(action.equals("init")){final String restore=lastUiState;reads.execute(()->{try{catalog();sendState();if(!restore.isEmpty())emit(new JSONObject().put("type","restoreUi").put("value",new JSONObject(restore)));work.execute(()->{try{checkRoot();}catch(Exception error){lastError=ProviderConfig.redact(MainActivity.this,error.getMessage());sendState();}});ack(request,action,true);}catch(Exception error){lastError=ProviderConfig.redact(MainActivity.this,error.getMessage());toast(lastError,false);sendState();ack(request,action,false);}});return;}
    ExecutorService executor=Arrays.asList("detail","references","copyDetails","filters","budget").contains(action)?reads:work;
    executor.execute(()->{boolean ok=false;try{handle(action,value);ok=true;}catch(Exception error){lastError=ProviderConfig.redact(MainActivity.this,error.getMessage());toast(lastError,false);sendState();}finally{ack(request,action,ok);}});
   }catch(Exception ignored){}
  }
 }
 private void ack(long request,String action,boolean ok){if(request<=0)return;try{emit(new JSONObject().put("type","ack").put("request",request).put("action",action).put("ok",ok));}catch(Exception ignored){}}
 private void handle(String action,JSONObject value)throws Exception{
  if(action.equals("init")){catalog();sendState();try{checkRoot();}catch(Exception error){lastError=error.getMessage();sendState();}return;}
  if(action.equals("detail")){detail(value.getString("pkg"));return;}
  if(action.equals("references")){references(value);return;}
  if(action.equals("copyDetails")){
   String text="";String pkg=value.optString("pkg","");
   if(pkg.isEmpty())text=lastError;
   else try(AppDb db=new AppDb(this)){AppDb.Row row=db.row(pkg);if(row!=null){text=row.label+"\n"+row.pkg+"\n"+row.status+"\n"+row.kind+"\n"+row.error;android.content.SharedPreferences p=getSharedPreferences("settings",0);text+="\n\n"+p.getString("root_detail_"+pkg,pkg.equals(p.getString("last_root_target",""))?p.getString("last_root_detail",""):"");}}
   final String copy=ProviderConfig.redact(this,text);main.post(()->{getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Icon Match details",copy));});toast("Details copied.",false);return;
  }
  if(action.equals("root")){checkRoot();toast("Root is connected.",false);sendState();return;}
  if(action.equals("applyAll")){
   new PackCatalog(this);android.content.SharedPreferences prefs=getSharedPreferences("settings",0);
   if(!prefs.getBoolean("root_granted",false)||System.currentTimeMillis()-prefs.getLong("root_checked",0)>300000)RootClient.probe(this);
   int count;try(AppDb db=new AppDb(this)){BatchPolicy.Counts progress=new BatchPolicy.Counts();for(AppDb.Row r:db.batchRows())progress.add(r.status);
    if(progress.running()){Jobs.kick(this);sendState();return;}count=db.queueAll(Targets.list(this));}
   Jobs.kick(this);lastError="";toast(count==0?"No app icons to apply.":"Applying "+count+" app icons.",false);sendState();return;
  }
  if(action.equals("filters")){getSharedPreferences("settings",0).edit().putBoolean("filter_missing",value.optBoolean("missing",true)).putBoolean("filter_system",value.optBoolean("hideSystem",true)).apply();sendState();return;}
  if(action.equals("budget")){int limit=value.optInt("limit",20);if(limit<2||limit>100)throw new Exception("Choose a daily limit between 2 and 100.");getSharedPreferences("settings",0).edit().putInt("ai_limit",limit).apply();toast("Daily limit saved.",false);sendState();return;}
  if(action.equals("saveConfig")){ProviderConfig.save(this,value);getSharedPreferences("settings",0).edit().putBoolean("ai_verified",false).apply();retryAi();lastError="";toast("Connection saved. You can check it in Settings.",true);sendState();return;}
  if(action.equals("testAi")){new AiClient(this).test();getSharedPreferences("settings",0).edit().putBoolean("ai_verified",true).apply();lastError="";toast("AI connection verified · "+ProviderConfig.model(this),false);sendState();return;}
  if(action.equals("auto")){
   boolean enabled=value.optBoolean("enabled",false);if(enabled){new PackCatalog(this);if(!getSharedPreferences("settings",0).getBoolean("auto",false))IconEngine.baseline(this);getSharedPreferences("settings",0).edit().putBoolean("auto",true).apply();Jobs.periodic(this);sendState();
    if(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)main.post(()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},3));
    InstallWatchService.enable(this);Jobs.kick(this);toast("Automatic matching on.",false);
   }else{getSharedPreferences("settings",0).edit().putBoolean("auto",false).apply();Jobs.cancel(this);stopService(new Intent(this,InstallWatchService.class));toast("Automatic matching off.",false);}lastError="";sendState();return;
  }
  String pkg=value.optString("pkg","");Targets target; synchronized(targets){target=targets.get(pkg);}if(target==null)throw new Exception("This app is no longer installed.");
  try(AppDb db=new AppDb(this)){AppDb.Row running=db.row(pkg);if(running!=null&&("applying".equals(running.status)||(Arrays.asList("generating","reviewing").contains(running.status)&&!action.equals("lock"))))throw new Exception("Wait for the current match to finish.");}
  if(action.equals("useIcon")){
   String drawable=value.getString("drawable");if(pack==null||!pack.hasIcon(drawable))throw new Exception("That icon is no longer available in OneGlass.");
   getSharedPreferences("settings",0).edit().putString("drawable_"+pkg,drawable).remove("reference_"+pkg).remove("force_ai_"+pkg).apply();
   File cached=IconEngine.ready(this,pkg);if(cached.exists()&&!cached.delete())throw new IOException("Could not replace the cached icon.");
   try(AppDb db=new AppDb(this)){db.queue(pkg,target.label);}Jobs.kick(this);lastError="";sendState();return;
  }
  if(action.equals("match")||action.equals("generate")){
   if(action.equals("generate")){if(!KeyStoreSecret.configured(this))throw new Exception("Import your AI connection first.");getSharedPreferences("settings",0).edit().putBoolean("force_ai_"+pkg,true).remove("reference_"+pkg).remove("drawable_"+pkg).apply();}
   try(AppDb db=new AppDb(this)){db.queue(pkg,target.label);}Jobs.kick(this);lastError="";sendState();return;
  }
  if(action.equals("lock")){try(AppDb db=new AppDb(this)){db.baseline(pkg,target.label);db.state(pkg,"locked","",0,false);}sendState();return;}
  if(action.equals("undo")){RootClient.call(this,"undo",pkg);try(AppDb db=new AppDb(this)){db.state(pkg,"restored","",0,false);}lastError="";toast("Previous icon restored.",false);sendState();}
 }
 private void checkRoot()throws Exception{
  RootClient.probe(this);lastError="";sendState();
  if(!getSharedPreferences("settings",0).getStringSet("launcher_refresh_pending",Collections.emptySet()).isEmpty())Jobs.kick(this);
  if(!loaded)catalog();if(getSharedPreferences("settings",0).getBoolean("auto",false)){Jobs.periodic(this);Jobs.kick(this);}else try(AppDb db=new AppDb(this)){for(AppDb.Row row:db.batchRows())if(BatchPolicy.working(row.status)){Jobs.kick(this);break;}}sendState();
 }
 private void retryAi(){try(AppDb db=new AppDb(this)){for(AppDb.Row r:db.rows())if(Arrays.asList("waiting_ai","retry","daily_limit","needs_review").contains(r.status))db.queue(r.pkg,r.label);}Jobs.kick(this);}
 private void catalog()throws Exception{synchronized(catalogLock){
  List<Targets> list=Targets.list(this);Map<String,ApplicationInfo> infos=new HashMap<>();StringBuilder fingerprint=new StringBuilder();
  try{fingerprint.append(getPackageManager().getPackageInfo(PackCatalog.PACK,0).getLongVersionCode());}catch(Exception missing){fingerprint.append("missing");}
  for(Targets target:list){ApplicationInfo info=getPackageManager().getApplicationInfo(target.pkg,0);infos.put(target.pkg,info);fingerprint.append('|').append(target.component.flattenToString()).append(':').append(target.label).append(':').append(info.sourceDir).append(':').append(OriginalIcons.cached(this,target.pkg).lastModified());}
  String key=fingerprint.toString();if(loaded&&key.equals(catalogKey))return;
  try{pack=new PackCatalog(this);}catch(Exception error){pack=null;lastError="Keep OneGlass installed so Icon Match can read its icons. Good Lock’s icon theme can stay off.";}
  long token=++catalogSerial;emit(new JSONObject().put("type","catalogBegin").put("token",token));JSONArray page=new JSONArray();int characters=0;
  synchronized(targets){targets.clear();packMatches.clear();for(Targets target:list){targets.put(target.pkg,target);
   JSONObject app=new JSONObject().put("pkg",target.pkg).put("label",target.label);ApplicationInfo info=infos.get(target.pkg);
   app.put("system",(info.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0);boolean match=pack!=null&&pack.lookup(target.component,target.label)!=null;if(match)packMatches.add(target.pkg);app.put("pack",match).put("active",false);
   try{Bitmap icon=BitmapFactory.decodeFile(OriginalIcons.cached(this,target.pkg).getAbsolutePath());if(icon==null)icon=PackCatalog.draw(getPackageManager().getActivityIcon(target.component),64);try{Bitmap thumb=Bitmap.createScaledBitmap(icon,64,64,true);try{app.put("icon",data(thumb));}finally{if(thumb!=icon)thumb.recycle();}}finally{icon.recycle();}}catch(Exception ignored){}
   int size=app.toString().length();if(page.length()>0&&(page.length()>=24||characters+size>180000)){emit(new JSONObject().put("type","catalogPage").put("token",token).put("apps",page));page=new JSONArray();characters=0;}page.put(app);characters+=size;
  }}
  if(page.length()>0)emit(new JSONObject().put("type","catalogPage").put("token",token).put("apps",page));catalogKey=key;loaded=true;emit(new JSONObject().put("type","catalogEnd").put("token",token));
 }}
 private void detail(String pkg)throws Exception{
  Targets target;synchronized(targets){target=targets.get(pkg);}if(target==null)throw new Exception("This app is not installed.");
  Bitmap rendered=null;File cached=IconEngine.ready(this,pkg);if(cached.isFile())rendered=BitmapFactory.decodeFile(cached.getAbsolutePath());
  String description="We’ll create only the missing logo. The OneGlass glass background stays unchanged.";
  if(pack!=null&&rendered==null){
   String mapped=pack.lookup(target.component,target.label);
   if(mapped!=null){rendered=pack.read(mapped);description="An exact icon already exists in OneGlass. We’ll apply the original artwork.";}
   else if(target.pkg.equals("com.pnc.ecommerce.mobile")){Bitmap glyph=StyleRenderer.generatedPnc(this);rendered=StyleRenderer.compose(pack.frame,glyph);glyph.recycle();description="A bundled AI-created PNC logo on the original OneGlass frame. This preview and apply test work without an AI connection.";}
   else{Bitmap mono=StyleRenderer.monochrome(getPackageManager().getActivityIcon(target.component));if(mono!=null){rendered=StyleRenderer.compose(pack.frame,mono);mono.recycle();description="Your app supplies a monochrome logo. We can match it locally without an AI request.";}}
  }
  JSONObject message=new JSONObject().put("type","detail").put("pkg",pkg).put("description",description);if(rendered!=null){message.put("preview",data(rendered));rendered.recycle();}
  try(AppDb db=new AppDb(this)){AppDb.Row row=db.row(pkg);if(row!=null){android.content.SharedPreferences prefs=getSharedPreferences("settings",0);java.util.function.UnaryOperator<String> redact=ProviderConfig.redactor(this);message.put("updated",row.touched).put("error",WireText.limit(redact.apply(row.error),60000)).put("detail",WireText.limit(redact.apply(prefs.getString("root_detail_"+pkg,"")),100000));}}emit(message);
 }
 private void references(JSONObject request)throws Exception{
  if(pack==null)throw new IOException("OneGlass is not installed.");String query=request.optString("query","");if(query.length()>128)query=query.substring(0,128);int offset=Math.max(0,request.optInt("offset",0));
  List<IconLibrary.Entry> found=pack.icons(query);offset=Math.min(offset,found.size());int end=Math.min(offset+60,found.size()),next=offset,characters=0;JSONArray list=new JSONArray();
  for(int i=offset;i<end;i++){IconLibrary.Entry entry=found.get(i);Bitmap art=pack.read(entry.id);if(art==null){next=i+1;continue;}try{Bitmap thumb=Bitmap.createScaledBitmap(art,96,96,true);try{JSONObject icon=new JSONObject().put("id",entry.id).put("label",entry.label).put("category",entry.category).put("icon",data(thumb));int size=icon.toString().length();if(list.length()>0&&characters+size>350000)break;characters+=size;list.put(icon);next=i+1;}finally{if(thumb!=art)thumb.recycle();}}finally{art.recycle();}}
  emit(new JSONObject().put("type","references").put("query",query).put("token",request.optLong("token",0)).put("offset",offset).put("next",next).put("total",found.size()).put("icons",list));
 }
 private synchronized void sendState(){try{
  android.content.SharedPreferences p=getSharedPreferences("settings",0);JSONObject itemMap=new JSONObject(),batch=new JSONObject();java.util.function.UnaryOperator<String> redact=ProviderConfig.redactor(this);
  try(AppDb db=new AppDb(this)){for(AppDb.Row row:db.rows())itemMap.put(row.pkg,new JSONObject().put("pkg",row.pkg).put("label",row.label).put("status",row.status).put("kind",row.kind).put("started",row.started).put("updated",row.touched).put("retryAt",row.retry).put("error",WireText.summary(redact.apply(row.error))));
   BatchPolicy.Counts counts=new BatchPolicy.Counts();String current="";for(AppDb.Row row:db.batchRows()){counts.add(row.status);if(Arrays.asList("generating","reviewing","applying").contains(row.status))current=row.label;}
   batch.put("total",counts.total).put("applied",counts.applied).put("pending",counts.pending).put("attention",counts.attention).put("skipped",counts.skipped).put("running",counts.running()).put("current",current);
  }
  boolean configured=KeyStoreSecret.configured(this)&&new java.net.URI(ProviderConfig.base(this)).getHost().equals(p.getString("key_host",""));
  JSONObject payload=new JSONObject().put("type","state").put("loaded",loaded).put("auto",p.getBoolean("auto",false)).put("root",p.getBoolean("root_granted",false))
   .put("rootPhase",p.getString("root_phase","")).put("key",configured).put("aiVerified",p.getBoolean("ai_verified",false)&&configured)
   .put("provider",ProviderConfig.provider(this)).put("baseURL",ProviderConfig.base(this)).put("model",ProviderConfig.model(this)).put("aiLimit",p.getInt("ai_limit",20))
   .put("lastError",WireText.limit(lastError,3000)).put("items",itemMap).put("batch",batch)
   .put("filters",new JSONObject().put("missing",p.getBoolean("filter_missing",true)).put("hideSystem",p.getBoolean("filter_system",true)));String encoded=payload.toString();if(!encoded.equals(lastStatePayload)){lastStatePayload=encoded;emit(payload);}
 }catch(Exception ignored){}}
 private void toast(String message,boolean close){try{emit(new JSONObject().put("type","toast").put("message",ProviderConfig.redact(this,message)).put("close",close));}catch(Exception ignored){}}
 private void emit(JSONObject value){String script="window.IconMatch && window.IconMatch.receive("+value.toString()+")";main.post(()->{if(!isDestroyed())web.evaluateJavascript(script,null);});}
 private static String data(Bitmap image){ByteArrayOutputStream out=new ByteArrayOutputStream();image.compress(Bitmap.CompressFormat.PNG,100,out);return "data:image/png;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);}
 private static String read(InputStream stream,int cap)throws Exception{try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1){if(out.size()+n>cap)throw new IOException("This file is too large.");out.write(bytes,0,n);}return out.toString("UTF-8");}}
 protected void onActivityResult(int request,int result,Intent intent){super.onActivityResult(request,result,intent);if(request==81&&result==RESULT_OK&&intent!=null&&intent.getData()!=null){work.execute(()->{try{JSONObject config=new JSONObject(read(getContentResolver().openInputStream(intent.getData()),65536));ProviderConfig.save(this,config);getSharedPreferences("settings",0).edit().putBoolean("ai_verified",false).apply();lastError="";retryAi();toast("Connection imported · "+ProviderConfig.model(this),false);sendState();}catch(Exception error){toast(error.getMessage(),false);}});}}
 protected void onSaveInstanceState(Bundle saved){saved.putString("uiState",lastUiState);super.onSaveInstanceState(saved);}
 public void onBackPressed(){web.evaluateJavascript("window.IconMatch.back && window.IconMatch.back()",null);}
 protected void onDestroy(){if(web!=null){web.removeJavascriptInterface("Native");web.destroy();}work.shutdown();reads.shutdown();super.onDestroy();}
}

package dev.dov.iconmatch;
import android.content.*;
import android.content.pm.*;
import android.content.res.Resources;
import android.graphics.*;
import android.os.*;
import org.json.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;

/** Per-app binary drawable overlay. Never edits the target APK or another theme's overlays. */
public final class ResourceIcon {
 public static final class RollbackFailure extends IOException{RollbackFailure(String message,Throwable cause){super(message,cause);}}
 private final Context context;private final File files,folder,stateFile,lastImage;private final String target,name;
 private final Class<?> txType,txBuilder,overlayType,identifierType,api;private final Object manager,identifier;
 public ResourceIcon(Context context,File files,String target)throws Exception{
  this.context=context;this.files=files;this.target=target;
  name=FrroSlice.overlayName(target);
  folder=new File(new File(files,"resource-icons"),target);stateFile=new File(folder,"state.json");lastImage=new File(folder,"last.png");
  txType=Class.forName("android.content.om.OverlayManagerTransaction");txBuilder=Class.forName(txType.getName()+"$Builder");overlayType=Class.forName("android.content.om.FabricatedOverlay");identifierType=Class.forName("android.content.om.OverlayIdentifier");api=Class.forName("android.content.om.IOverlayManager");
  IBinder binder=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"overlay");
  manager=Class.forName(api.getName()+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);if(manager==null)throw new IOException("Android overlay service is unavailable.");
  identifier=identifierType.getConstructor(String.class,String.class).newInstance("android",name);
 }
 public boolean hasState(){return stateFile.isFile();}
 public void retire()throws Exception{
  Object current=info();if(current!=null){enabled();Object tx=txBuilder.getConstructor().newInstance();txBuilder.getMethod("unregisterFabricatedOverlay",identifierType).invoke(tx,identifier);commit(tx);if(info()!=null)throw new IOException("Old Icon Match overlay could not be retired");}
  if(hasState()){JSONObject prior=state();prior.put("state","migrated-to-native");save(prior);}
 }
 private Object info()throws Exception{return api.getMethod("getOverlayInfoByIdentifier",identifierType,int.class).invoke(manager,identifier,0);}
 private boolean enabled()throws Exception{Object info=info();if(info==null)return false;String pkg=(String)info.getClass().getField("targetPackageName").get(info);if(!target.equals(pkg))throw new SecurityException("Overlay target does not match the requested app.");return (Boolean)info.getClass().getMethod("isEnabled").invoke(info);}
 private void commit(Object builder)throws Exception{api.getMethod("commit",txType).invoke(manager,txBuilder.getMethod("build").invoke(builder));}
 private void disable()throws Exception{
  if(info()==null)return;Object tx=txBuilder.getConstructor().newInstance();txBuilder.getMethod("setEnabled",identifierType,boolean.class,int.class).invoke(tx,identifier,false,0);commit(tx);
  if(enabled())throw new IOException("The icon overlay could not be disabled.");
 }
 private PngStage stagePng(File source)throws Exception{
  return PngStage.create(source,new File("/data/resource-cache"),staged->{
   android.system.Os.chown(staged.getAbsolutePath(),1000,1000);android.system.Os.chmod(staged.getAbsolutePath(),0600);
   ShellRunner.Result label=ShellRunner.run(new String[]{"/system/bin/restorecon",staged.getAbsolutePath()},2500);if(label.code!=0)throw new IOException("Could not label the temporary icon for the overlay daemon: "+label.text);
  });
 }
 private void register(File png,JSONArray resources)throws Exception{
  Class<?> builderType=Class.forName("android.content.om.FabricatedOverlay$Builder");Object builder=builderType.getConstructor(String.class,String.class,String.class).newInstance("android",name,target);
  Method set=builderType.getMethod("setResourceValue",String.class,ParcelFileDescriptor.class,String.class);List<ParcelFileDescriptor> descriptors=new ArrayList<>();
  try(PngStage staged=stagePng(png)){
   for(int i=0;i<resources.length();i++)for(String config:new String[]{null,"night","anydpi-v"+Build.VERSION.SDK_INT,"night-anydpi-v"+Build.VERSION.SDK_INT}){
    ParcelFileDescriptor fd=ParcelFileDescriptor.open(staged.file,ParcelFileDescriptor.MODE_READ_ONLY);descriptors.add(fd);set.invoke(builder,resources.getJSONObject(i).getString("name"),fd,config);
   }
   Object overlay=builderType.getMethod("build").invoke(builder),tx=txBuilder.getConstructor().newInstance();txBuilder.getMethod("registerFabricatedOverlay",overlayType).invoke(tx,overlay);txBuilder.getMethod("setEnabled",identifierType,boolean.class,int.class).invoke(tx,identifier,true,0);commit(tx);
  }finally{for(ParcelFileDescriptor fd:descriptors)try{fd.close();}catch(IOException ignored){}}
  if(!enabled()){Object state=info();String status="missing";if(state!=null)try{status=String.valueOf(state.getClass().getField("state").get(state));}catch(Exception ignored){}throw new IOException("Android rejected the icon resource overlay (state="+status+").");}
 }
 private JSONArray resources()throws Exception{
  PackageManager pm=context.getPackageManager();Intent launch=pm.getLaunchIntentForPackage(target);if(launch==null)throw new IOException("The selected app has no launcher icon.");
  ActivityInfo activity=pm.getActivityInfo(launch.getComponent(),0);ApplicationInfo app=pm.getApplicationInfo(target,0);Resources res=pm.getResourcesForApplication(app);Set<Integer> ids=new LinkedHashSet<>();ids.add(activity.getIconResource());ids.add(app.icon);
  try{int round=(Integer)ApplicationInfo.class.getField("roundIconRes").get(app);if(round!=0)ids.add(round);}catch(Exception ignored){}
  JSONArray list=new JSONArray();for(int id:ids){if(id==0)continue;String type=res.getResourceTypeName(id);if(!type.equals("mipmap")&&!type.equals("drawable"))continue;String resource=res.getResourceName(id);if(!resource.startsWith(target+":"))continue;list.put(new JSONObject().put("id",id).put("name",resource));}
  if(list.length()==0)throw new IOException("No drawable launcher-icon resource can be replaced for this app.");return list;
 }
 private JSONObject probe(JSONArray resources,File png)throws Exception{
  StringBuilder ids=new StringBuilder();for(int i=0;i<resources.length();i++){if(i>0)ids.append(',');ids.append(resources.getJSONObject(i).getInt("id"));}
  ShellRunner.Result result=ShellRunner.run(new String[]{"/system/bin/app_process","/system/bin","dev.dov.iconmatch.IconResourceProbe",target,ids.toString(),png.getAbsolutePath()},15000);
  String frame=ShellRunner.result(result.text);if(frame==null)throw new IOException("Fresh icon-resource verification failed: "+(result.timeout?"timed out":result.text));return new JSONObject(frame);
 }
 private String refresh(){try{int uid=context.getPackageManager().getApplicationInfo(target,0).uid;ShellRunner.Result result=ShellRunner.run(new String[]{"/system/bin/am","broadcast","--user","0","-a","android.intent.action.PACKAGE_CHANGED","-d","package:"+target,"--esa","android.intent.extra.changed_component_name_list",target,"--ei","android.intent.extra.UID",String.valueOf(uid),"--ei","android.intent.extra.user_handle","0","--ez","android.intent.extra.DONT_KILL_APP","true","--receiver-include-background"},4000);return result.code==0?"package-change-sent":"pending: "+result.text;}catch(Exception error){return "pending: "+Failure.message(error);}}
 private JSONObject state()throws Exception{return new JSONObject(new String(Files.readAllBytes(stateFile.toPath()),"UTF-8"));}
 private void save(JSONObject value)throws Exception{
  if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Cannot save icon restore state.");File temp=new File(folder,"state.tmp");try(FileOutputStream out=new FileOutputStream(temp)){out.write(value.toString().getBytes("UTF-8"));out.getFD().sync();}android.system.Os.rename(temp.getAbsolutePath(),stateFile.getAbsolutePath());
 }
 public JSONObject apply()throws Exception{
  File image=new File(new File(files,"ready"),target+".png");Bitmap test=BitmapFactory.decodeFile(image.getAbsolutePath());if(test==null)throw new IOException("Prepared icon is missing.");try{if(test.getWidth()>512||test.getHeight()>512)throw new IOException("Prepared icon exceeds the supported size.");}finally{test.recycle();}
  JSONArray resources=resources();boolean previousActive=enabled();JSONObject old=hasState()?state():null;if(old!=null&&!target.equals(old.getString("target")))throw new SecurityException("Unexpected icon restore target.");
  if(previousActive&&(old==null||!lastImage.isFile()))throw new IOException("The existing icon overlay has no recoverable artwork.");
  if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Cannot create icon restore storage.");File previous=new File(folder,"previous.png");if(previousActive)Files.copy(lastImage.toPath(),previous.toPath(),StandardCopyOption.REPLACE_EXISTING);
  JSONObject journal=new JSONObject().put("target",target).put("identifier","android:"+name).put("resources",resources).put("state","prepared");save(journal);
  try{
   register(image,resources);JSONObject check=probe(resources,image);if(!check.optBoolean("ok")||!check.optBoolean("verified"))throw new IOException("Icon resource proof did not match the generated image: "+check);
   JSONObject launcher=SamsungIconFiles.probe(target,image,"resources");if(!launcher.optBoolean("ok")||!launcher.optBoolean("verified"))throw new IOException("Launcher icon-tray proof failed despite a resource match: "+launcher);
   Files.copy(image.toPath(),lastImage.toPath(),StandardCopyOption.REPLACE_EXISTING);journal.put("state","active").put("verification",check).put("launcherVerification",launcher);save(journal);Files.deleteIfExists(previous.toPath());
   return new JSONObject().put("ok",true).put("stage","resource-icon-verified").put("backend","resource-overlay").put("target",target).put("undoAvailable",true).put("verification",check).put("launcherVerification",launcher).put("refresh",refresh()).put("message","Generated PNG verified in fresh application resources.");
  }catch(Exception failure){
   try{if(previousActive){register(previous,old.getJSONArray("resources"));save(old);}else{disable();if(old!=null)save(old);else Files.deleteIfExists(stateFile.toPath());}}
   catch(Exception rollback){throw new RollbackFailure("Icon overlay failed and rollback needs attention: "+Failure.message(failure)+"; rollback: "+Failure.message(rollback),failure);}
   throw new IOException("Icon resource overlay was rolled back: "+Failure.message(failure),failure);
  }
 }
 public JSONObject undo()throws Exception{
  if(!hasState())return new JSONObject().put("ok",true).put("stage","nothing-to-undo");JSONObject prior=state();if(!target.equals(prior.getString("target")))throw new SecurityException("Unexpected restore target.");disable();prior.put("state","restored");save(prior);refresh();
  return new JSONObject().put("ok",true).put("stage","resource-icon-restored").put("target",target).put("undoAvailable",false).put("message","Icon Match's icon overlay is disabled; the existing theme is retained.");
 }
}

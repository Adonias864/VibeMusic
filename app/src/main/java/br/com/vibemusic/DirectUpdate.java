package br.com.vibemusic;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.Toast;
import java.io.*;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

// Native updater; Android always owns the final installation confirmation.
final class DirectUpdate {
 private final Activity activity;
 private final SharedPreferences prefs;
 private final DownloadManager dm;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private boolean active,prompt,checking;
 private long dismissedId=-1;
 private final Runnable tick=this::poll;
 DirectUpdate(Activity a){activity=a;prefs=a.getSharedPreferences("vibe-update",Context.MODE_PRIVATE);dm=(DownloadManager)a.getSystemService(Context.DOWNLOAD_SERVICE);}
 static boolean valid(String v,int code,String hash){return v!=null&&v.matches("[0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6}")&&code>0&&hash!=null&&(hash.isEmpty()||hash.matches("[0-9a-fA-F]{64}"));}
 static String url(String v){return "https://github.com/Adonias864/VibeMusic/releases/download/v"+v+"/VibeMusic.apk";}
 private int installed(){try{return activity.getPackageManager().getPackageInfo(activity.getPackageName(),0).versionCode;}catch(Exception e){return Integer.MAX_VALUE;}}
 private void message(String s){Toast.makeText(activity,s,Toast.LENGTH_LONG).show();}
 void resume(){active=true;handler.removeCallbacks(tick);poll();}
 void pause(){active=false;handler.removeCallbacks(tick);}
 private void clear(){long id=prefs.getLong("id",-1);try{if(id>=0&&dm!=null)dm.remove(id);}catch(Exception ignored){}prefs.edit().clear().apply();dismissedId=-1;}
 void offer(String version,int code,String hash,boolean manual){
  if(!valid(version,code,hash)||code<=installed()){if(manual)message("Atualização inválida ou já instalada.");return;}
  if(!active||activity.isFinishing())return;
  long id=prefs.getLong("id",-1);
  if(id>=0&&prefs.getInt("code",0)==code){if(manual){dismissedId=-1;message("Verificando o download da atualização.");}poll();return;}
  if(prompt)return;
  prompt=true;
  new AlertDialog.Builder(activity).setTitle("VibeMusic "+version).setMessage("Uma nova versão está disponível. O download será feito aqui; o Android pedirá sua confirmação para instalar.")
   .setPositiveButton("Atualizar",(d,w)->begin(version,code,hash))
   .setNegativeButton("Depois",null).setOnDismissListener(d->prompt=false).show();
 }
 private void begin(String version,int code,String hash){
  if(!valid(version,code,hash)||code<=installed())return;
  try{
   if(dm==null)throw new IOException("Download indisponível");
   clear();
   String filename="VibeMusic-"+version+"-"+UUID.randomUUID()+".apk";
   DownloadManager.Request req=new DownloadManager.Request(Uri.parse(url(version)));
   req.setMimeType("application/vnd.android.package-archive");
   req.setTitle("VibeMusic "+version);
   req.setDescription("Baixando atualização oficial");
   req.setDestinationInExternalFilesDir(activity,Environment.DIRECTORY_DOWNLOADS,filename);
   req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
   long id=dm.enqueue(req);
   prefs.edit().putLong("id",id).putInt("code",code).putString("name",version).putString("file",filename).putString("hash",hash.toLowerCase(Locale.ROOT)).apply();
   message("Baixando a atualização…");poll();
  }catch(Exception e){fallback(version);}
 }
 private void poll(){
  handler.removeCallbacks(tick);
  if(!active||activity.isFinishing()||dm==null)return;
  long id=prefs.getLong("id",-1);if(id<0)return;
  int code=prefs.getInt("code",0);String version=prefs.getString("name","");
  if(code<=installed()){clear();return;}
  try(Cursor c=dm.query(new DownloadManager.Query().setFilterById(id))){
   if(c==null||!c.moveToFirst()){clear();fallback(version);return;}
   int status=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
   if(status==DownloadManager.STATUS_FAILED){clear();fallback(version);return;}
   if(status==DownloadManager.STATUS_SUCCESSFUL){
    if(!prompt&&!checking&&dismissedId!=id){checking=true;verify(id,version,code);}
    return;
   }
  }catch(Exception e){clear();fallback(version);return;}
  handler.postDelayed(tick,1000);
 }
 private File file(){String n=prefs.getString("file","");if(!n.matches("VibeMusic-[0-9.]+-[0-9a-f-]+\\.apk"))return null;File directory=activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);return directory==null?null:new File(directory,n);}
 private static String sha(File f)throws Exception{MessageDigest md=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[] b=new byte[8192];for(int n;(n=in.read(b))!=-1;)md.update(b,0,n);}StringBuilder out=new StringBuilder();for(byte b:md.digest())out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();}
 private Signature[] signatures(PackageInfo p){return Build.VERSION.SDK_INT>=28?(p.signingInfo==null?null:p.signingInfo.getApkContentsSigners()):p.signatures;}
 private boolean matches(File f,int code,String hash)throws Exception{
  if(f==null||!f.isFile()||(hash!=null&&!hash.isEmpty()&&!hash.equalsIgnoreCase(sha(f))))return false;
  PackageManager pm=activity.getPackageManager();
  int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
  PackageInfo apk=pm.getPackageArchiveInfo(f.getAbsolutePath(),flags), current=pm.getPackageInfo(activity.getPackageName(),flags);
  if(apk==null||!activity.getPackageName().equals(apk.packageName)||apk.versionCode!=code||apk.versionCode<=current.versionCode)return false;
  Signature[] a=signatures(apk),b=signatures(current);return a!=null&&b!=null&&a.length>0&&Arrays.equals(a,b);
 }
 private void verify(long id,String version,int code){
  final File f=file();final String digest=prefs.getString("hash","");
  new Thread(()->{boolean ok=false;try{ok=matches(f,code,digest);}catch(Exception ignored){}
   final boolean valid=ok;activity.runOnUiThread(()->{
    checking=false;if(id!=prefs.getLong("id",-1))return;
    if(!valid){clear();if(active)message("A atualização não passou na verificação. Tente novamente.");return;}
    if(active&&!activity.isFinishing())installPrompt(id,version);
   });
  }).start();
 }
 private void installPrompt(long id,String version){
  if(prompt)return;prompt=true;dismissedId=id;
  new AlertDialog.Builder(activity).setTitle("Atualização baixada")
   .setMessage("VibeMusic "+version+" está pronto para instalar. Seus dados serão mantidos.")
   .setPositiveButton("Instalar",(d,w)->install(id,version))
   .setNegativeButton("Depois",null).setOnDismissListener(d->prompt=false).show();
 }
 private void install(long id,String version){
  try{
   if(id!=prefs.getLong("id",-1))return;
   if(!activity.getPackageManager().canRequestPackageInstalls()){
    new AlertDialog.Builder(activity).setTitle("Permissão do Android")
     .setMessage("Permita que o VibeMusic instale suas próprias atualizações. Depois volte ao app para confirmar a instalação.")
     .setPositiveButton("Abrir configuração",(d,w)->{dismissedId=-1;try{activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())));}catch(Exception e){fallback(version);}})
     .setNegativeButton("Depois",null).show();return;
   }
   Uri uri=dm.getUriForDownloadedFile(id);if(uri==null)throw new IOException("Arquivo indisponível");
   Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   i.setClipData(ClipData.newRawUri("Atualização VibeMusic",uri));
   activity.startActivity(i);
  }catch(Exception e){fallback(version);}
 }
 private void fallback(String version){
  if(!valid(version,1,"")||!active||activity.isFinishing())return;
  new AlertDialog.Builder(activity).setTitle("Download não concluído")
   .setMessage("Tente baixar diretamente o APK oficial, sem abrir a página do repositório.")
   .setPositiveButton("Baixar APK",(d,w)->{try{activity.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url(version))));}catch(Exception ignored){message("Não foi possível abrir o download.");}})
   .setNegativeButton("Depois",null).show();
 }
}

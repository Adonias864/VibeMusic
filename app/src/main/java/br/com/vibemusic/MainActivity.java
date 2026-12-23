package br.com.vibemusic;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.database.Cursor;import android.net.Uri;import android.os.*;import android.provider.MediaStore;import android.webkit.*;import android.graphics.Color;import android.view.*;import java.io.*;import java.net.*;import org.json.*;
public class MainActivity extends Activity{
 WebView web; final String BASE="https://raw.githubusercontent.com/Adonias864/VibeMusic/main/"; final String RELEASE="https://github.com/Adonias864/VibeMusic/releases"; File ui; SharedPreferences prefs; DirectUpdate directUpdate;
 public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(16,13,28));getWindow().setNavigationBarColor(Color.rgb(16,13,28));if(Build.VERSION.SDK_INT>=35)getWindow().getDecorView().setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets bars=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return WindowInsets.CONSUMED;});prefs=getSharedPreferences("vibe",MODE_PRIVATE);directUpdate=new DirectUpdate(this);ui=new File(getFilesDir(),"interface.html");web=new WebView(this);web.setBackgroundColor(Color.rgb(16,13,28));setContentView(web);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);web.setWebChromeClient(new WebChromeClient());web.addJavascriptInterface(new Bridge(),"Vibe");web.setWebViewClient(new WebViewClient(){public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));}});showUi();requestAudio();new Thread(()->checkUpdates(false)).start();}
 void showUi(){try{String html=ui.exists()?read(new FileInputStream(ui),2000000):read(getAssets().open("interface.html"),2000000);web.loadDataWithBaseURL("https://vibemusic.local/",html,"text/html","UTF-8",null);}catch(Exception e){web.loadData("<h2>Não foi possível abrir o VibeMusic.</h2>","text/html","UTF-8");}}
 void requestAudio(){String p=Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_AUDIO:Manifest.permission.READ_EXTERNAL_STORAGE;if(checkSelfPermission(p)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{p},10);}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10&&web!=null)web.evaluateJavascript("refreshLibrary()",null);}
 static String read(InputStream input,int max)throws Exception{try(InputStream in=input;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>max)throw new IOException("Arquivo grande");out.write(buf,0,n);}return out.toString("UTF-8");}}
 String fetch(String url,int max)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(9000);c.setReadTimeout(9000);c.setInstanceFollowRedirects(false);try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());return read(c.getInputStream(),max);}finally{c.disconnect();}}
 void checkUpdates(boolean manual){try{JSONObject m=new JSONObject(fetch(BASE+"docs/update.json",30000));int rev=m.optInt("uiVersion",1);boolean changed=false;if(rev>prefs.getInt("uiVersion",1)){String html=fetch(BASE+"docs/interface.html",2000000);if(!html.contains("VibeMusic")||!html.contains("refreshLibrary"))throw new IOException("Interface inválida");File tmp=new File(getFilesDir(),"ui.tmp");try(FileOutputStream f=new FileOutputStream(tmp)){f.write(html.getBytes("UTF-8"));}if(!tmp.renameTo(ui))throw new IOException("Falha ao salvar");prefs.edit().putInt("uiVersion",rev).apply();changed=true;}int installed=1;try{installed=getPackageManager().getPackageInfo(getPackageName(),0).versionCode;}catch(Exception ignored){}int target=m.optInt("versionCode",1);boolean apk=target>installed;boolean updated=changed;String version=m.optString("versionName",""), hash=m.optString("apkSha256","");runOnUiThread(()->{if(updated)showUi();if(apk)directUpdate.offer(version,target,hash,manual);else if(manual)android.widget.Toast.makeText(this,updated?"Interface atualizada":"Você está atualizado!",android.widget.Toast.LENGTH_SHORT).show();});}catch(Exception e){if(manual)runOnUiThread(()->android.widget.Toast.makeText(this,"Não foi possível verificar agora. O player continua offline.",android.widget.Toast.LENGTH_LONG).show());}}
 class Bridge{
 @JavascriptInterface public String library(){
  JSONArray rows=new JSONArray();
  if(Build.VERSION.SDK_INT>=29){
   if(!readLibrary(rows,android.provider.MediaStore.MediaColumns.RELATIVE_PATH)) {
    rows=new JSONArray();readLibrary(rows,android.provider.MediaStore.MediaColumns.DATA);
   }
  }else readLibrary(rows,android.provider.MediaStore.MediaColumns.DATA);
  return rows.toString();
 }
 boolean readLibrary(JSONArray rows,String pathColumn){
  Uri u=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
  String[] cols={"_id","title","artist","album","duration","_display_name",pathColumn};
  try(Cursor c=getContentResolver().query(u,cols,"is_music != 0 AND duration > 0",null,"title COLLATE NOCASE ASC")){
   if(c==null)return true;
   while(c.moveToNext()){
    String file=c.getString(5),path=c.getString(6);
    if(AudioFilter.isWhatsApp(path,file))continue;
    JSONObject o=new JSONObject();
    o.put("id",c.getLong(0));o.put("title",c.getString(1));o.put("artist",c.getString(2));o.put("album",c.getString(3));o.put("duration",c.getLong(4));o.put("file",file);
    o.put("folder",AudioFilter.folder(path,pathColumn.equals(android.provider.MediaStore.MediaColumns.RELATIVE_PATH)));
    o.put("uri",ContentUris.withAppendedId(u,c.getLong(0)).toString());rows.put(o);
   }
   return true;
  }catch(Exception e){return false;}
 }
 @JavascriptInterface public String version(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "1.0.2";}}
 @JavascriptInterface public void play(String q,int i){runOnUiThread(()->{try{JSONArray arr=new JSONArray(q);if(i<0||i>=arr.length())return;for(int n=0;n<arr.length();n++)if(!arr.getJSONObject(n).optString("uri").matches("content://media/external/audio/media/[0-9]+"))return;Intent intent=new Intent(MainActivity.this,PlayerService.class).setAction("play").putExtra("queue",q).putExtra("index",i);startForegroundService(intent);}catch(Exception ignored){}});}
 @JavascriptInterface public String state(){PlayerService p=PlayerService.current;return p==null?"{}":p.state().toString();}
 @JavascriptInterface public void command(String cmd,int val){runOnUiThread(()->{PlayerService p=PlayerService.current;if(p==null)return;switch(cmd){case "toggle":if(p.playing())p.pause();else p.resume();break;case "next":p.next(1);break;case "prev":p.next(-1);break;case "seek":p.seek(val);break;case "shuffle":p.shuffle=!p.shuffle;break;case "repeat":p.repeat=!p.repeat;break;case "timer":p.stopAt=val<=0?0:System.currentTimeMillis()+val*60000L;break;case "eq":p.equalize(val);break;}});}
 @JavascriptInterface public String presets(){PlayerService p=PlayerService.current;return p==null?"[]":p.presets().toString();}
 @JavascriptInterface public void permission(){runOnUiThread(()->requestAudio());}
 @JavascriptInterface public String saved(){return prefs.getString("saved","{}");}
 @JavascriptInterface public void save(String data){if(data.length()<2000000)prefs.edit().putString("saved",data).apply();}
 @JavascriptInterface public void update(){new Thread(()->checkUpdates(true)).start();}
 @JavascriptInterface public void resetUi(){runOnUiThread(()->{ui.delete();prefs.edit().remove("uiVersion").apply();showUi();});}
 }
 @Override protected void onResume(){super.onResume();if(directUpdate!=null)directUpdate.resume();}
 @Override protected void onPause(){if(directUpdate!=null)directUpdate.pause();super.onPause();}
 public void onBackPressed(){web.evaluateJavascript("goBack()",null);}
}

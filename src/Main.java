package cn.hibi.nihongostation;
import android.app.*;
import android.os.*;
import android.content.*;
import android.webkit.*;
import android.view.*;
import android.widget.FrameLayout;
import android.graphics.*;
import java.io.*;
public class Main extends Activity{
 WebView w;
 public void onCreate(Bundle b){
 super.onCreate(b);
 Window window = getWindow();
 FrameLayout viewport = new FrameLayout(this);
 viewport.setBackgroundColor(Color.WHITE);
 if (Build.VERSION.SDK_INT >= 30) {
   window.setDecorFitsSystemWindows(false);
   WindowManager.LayoutParams params = window.getAttributes();
   params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
   window.setAttributes(params);
   window.setStatusBarColor(Color.TRANSPARENT);
   window.setNavigationBarColor(Color.TRANSPARENT);
   window.setNavigationBarContrastEnforced(false);
   // Resize the actual WebView bounds, including sticky headers and fixed controls.
   // Insets overlap. Applying their union once also handles keyboard changes.
   viewport.setOnApplyWindowInsetsListener((view, insets) -> {
     Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
         | WindowInsets.Type.displayCutout() | WindowInsets.Type.mandatorySystemGestures()
         | WindowInsets.Type.ime());
     view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
     return WindowInsets.CONSUMED;
   });
 } else {
   // Android 8–10 fit the activity content to the system bars and adjustResize.
   window.setStatusBarColor(Color.WHITE);
   window.setNavigationBarColor(Color.WHITE);
   window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
       | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
 }
 w = new WebView(this);
 viewport.addView(w, new FrameLayout.LayoutParams(
     ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
 setContentView(viewport);
 if (Build.VERSION.SDK_INT >= 30) {
   WindowInsetsController controller = window.getInsetsController();
   int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
             | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
   if (controller != null) controller.setSystemBarsAppearance(light, light);
 }
 viewport.requestApplyInsets();
 WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);
 w.setWebViewClient(new WebViewClient(){
 public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
 public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
 String path=r.getUrl().getPath().substring(1);
 try{if(path.matches("[a-z]+[.](html|png|css|js|txt)")){
 String type=path.endsWith(".js")?"application/javascript":path.endsWith(".png")?"image/png":path.endsWith(".css")?"text/css":path.endsWith(".txt")?"text/plain":"text/html";
 return new WebResourceResponse(type,"UTF-8",getAssets().open(path));}}catch(Exception ignored){}
 return new WebResourceResponse("text/plain","UTF-8",null);}
 });
 w.addJavascriptInterface(new Bridge(),"Native");w.loadUrl("https://appassets.androidplatform.net/index.html");
 }
 public class Bridge{
 @JavascriptInterface public void play(String list,int i,float rate,int loops,int gap,int minutes,boolean repeat){
 runOnUiThread(()->{
  if(isDestroyed()||list==null||list.length()>90000||!list.matches("[a-f0-9,]+")){
   Player.cancelPlayback();Player.state="error";return;
  }
  int ticket=++Player.latest;Player.state="pending";
  Intent it=new Intent(Main.this,Player.class).putExtra("list",list).putExtra("i",i).putExtra("rate",rate).putExtra("loops",loops).putExtra("gap",gap).putExtra("min",minutes).putExtra("repeat",repeat).putExtra("ticket",ticket);
  try{if(startForegroundService(it)==null)throw new IllegalStateException();}
  catch(RuntimeException e){android.util.Log.w("Hibi","Cannot start audio",e);Player.cancelPlayback();Player.state="error";}
 });
 }
 @JavascriptInterface public void stop(){runOnUiThread(Player::cancelPlayback);}
 @JavascriptInterface public String state(){return Player.state;}
 @JavascriptInterface public void exportStudy(String data,String name){
   if(data==null||data.length()>2400000||!name.matches("Hibi-[0-9-]+[.]json"))return;
   runOnUiThread(()->{
    pendingStudy=data;
    openPicker(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,name),901);
   });
 }
 @JavascriptInterface public void pickStudy(){
  runOnUiThread(()->openPicker(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),902));
 }
 }
 private String pendingStudy;
 private void openPicker(Intent i,int code){
  try{startActivityForResult(i,code);}catch(Exception e){pendingStudy=null;notice("无法打开文件选择器");}
 }
 private void notice(String s){android.widget.Toast.makeText(this,s,android.widget.Toast.LENGTH_LONG).show();}
 public void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code!=901&&code!=902)return;
  final String pending=pendingStudy;pendingStudy=null;
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  final android.net.Uri uri=data.getData();
  if(!"content".equals(uri.getScheme())){notice("文件位置不受支持");return;}
  new Thread(()->{
   try{
    if(code==901){
     if(pending==null)throw new IOException();
     try(OutputStream os=getContentResolver().openOutputStream(uri,"wt")){
      if(os==null)throw new IOException();
      os.write(pending.getBytes("UTF-8"));
     }
     runOnUiThread(()->notice("备份已保存"));
    }else{
     ByteArrayOutputStream out=new ByteArrayOutputStream();
     try(InputStream in=getContentResolver().openInputStream(uri)){
      if(in==null)throw new IOException();
      byte[] buf=new byte[8192];int n;
      while((n=in.read(buf))!=-1){
       if(out.size()+n>2400000)throw new IOException();
       out.write(buf,0,n);
      }
     }
     String file=org.json.JSONObject.quote(out.toString("UTF-8"));
     runOnUiThread(()->{if(!isDestroyed())w.evaluateJavascript("inspect15("+file+")",null);});
    }
   }catch(Exception e){runOnUiThread(()->notice("文件读写失败，请检查文件和存储位置"));}
  }).start();
 }


 public void onBackPressed(){w.evaluateJavascript("typeof back==='function'&&back()",r->{if(!"true".equals(r))moveTaskToBack(true);});}
 public void onDestroy(){w.destroy();super.onDestroy();}
}

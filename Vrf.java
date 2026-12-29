package eu.kanade.tachiyomi.extension.all.mangafireplus;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import okhttp3.Headers;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Assinatura das requisições /api/v2 (parâmetro vrf) e descriptografia das respostas (x-enc: 1).
 *
 * O site gera o token a cada janela de 600 s:
 *   token = base36(epochSeconds / 600)
 *   vrf   = keyId + "." + token + "." + base64url(HMAC-SHA256(hmacKey, token + "\n" + pathAndQuery)[0..12])
 *
 * As chaves (keyId, HMAC e AES-256-GCM) são geradas pelo build atual do site e mudam a cada
 * deploy. Por isso a extensão tenta renová-las sozinha: busca a home do MangaFire, compara o
 * build com o último conhecido e, quando muda, executa o polyfill do próprio site num WebView
 * oculto com um hook em crypto.subtle.importKey/XMLHttpRequest para capturar as novas chaves.
 * As chaves atuais ficam em cache nas preferências do app; as constantes abaixo são apenas
 * fallback caso a renovação automática falhe.
 */
final class Vrf {
 private static final String KEY_ID_FALLBACK="c73";
 private static final long TIME_STEP_SECONDS=600L;
 private static final int MAC_LENGTH=12;
 private static final int IV_LENGTH=12;
 private static final String MASK="mangafire-plus";
 private static final String HMAC_KEY_FALLBACK_B64="SYX5KTcQI2FF5DZzrxdNpXroTOqwtC13zTN0zG5tyTI=";
 private static final String AES_KEY_FALLBACK_B64="lzqmFxYDSLd2ViJZlhmGgQUABLYCkYtv0K39ujufZEk=";

 private static final long CHECK_INTERVAL_MS=30000L;
 private static final String PREFS="mangafire_plus_vrf";
 private static final Pattern BUILD_PATTERN=Pattern.compile("window\\.__build\\s*=\\s*\"([0-9a-fA-F]+)\"");

 private static final class Keys {
  final String keyId; final byte[] hmac; final byte[] aes; final String build;
  Keys(String keyId,byte[] hmac,byte[] aes,String build){this.keyId=keyId;this.hmac=hmac;this.aes=aes;this.build=build==null?"":build;}
 }

 private static volatile Keys keys=new Keys(KEY_ID_FALLBACK,unmask(HMAC_KEY_FALLBACK_B64),unmask(AES_KEY_FALLBACK_B64),"");
 private static volatile long lastCheck=0L;
 private static volatile Context appContextRef;
 private static final Object LOCK=new Object();

 private Vrf(){}

 /** Keeps an application context supplied by the host (settings screen) as a fallback. */
 static void attachContext(Context context){
  if(context!=null)try{appContextRef=context.getApplicationContext();}catch(Throwable ignored){}
 }

 static void invalidate(){lastCheck=0L;}

 static void ensure(OkHttpClient client,Headers headers){
  long now=System.currentTimeMillis();
  if(now-lastCheck<CHECK_INTERVAL_MS)return;
  synchronized(LOCK){
   now=System.currentTimeMillis();
   if(now-lastCheck<CHECK_INTERVAL_MS)return;
   try{
    Context ctx=appContext();
    if(ctx!=null)loadCached(ctx,keys.build);
    if(client==null)return;
     Request req=new Request.Builder().url("https://mangafire.to/").headers(headers).get().build();
    Response res=client.newCall(req).execute();
    String html="";
    try{okhttp3.ResponseBody rb=res.body();if(rb!=null)html=rb.string();}finally{res.close();}
    Matcher m=BUILD_PATTERN.matcher(html);
    String build=m.find()?m.group(1):"";
    if(build.isEmpty()){lastCheck=System.currentTimeMillis();return;}
    if(ctx!=null)loadCached(ctx,build);
    if(build.equals(keys.build)){lastCheck=System.currentTimeMillis();return;}
    if(ctx==null){lastCheck=System.currentTimeMillis();return;}
    Keys fresh=extractWithWebView(ctx,html,build);
    if(fresh!=null){
     keys=fresh;
     saveCached(ctx,fresh);
    }
   }catch(Throwable ignored){
    // mantém as chaves atuais (cache ou fallback) e tenta de novo depois
   }finally{
    lastCheck=System.currentTimeMillis();
   }
  }
 }

 private static Context appContext(){
  try{
   Class<?> app=Class.forName("ani.dantotsu.App");
   Object companion=app.getField("Companion").get(null);
   if(companion!=null){
    for(String name:new String[]{"getContext","currentContext","currentActivity"}){
     try{
      Object v=companion.getClass().getMethod(name).invoke(companion);
      if(v instanceof Context)return (Context)v;
     }catch(Throwable ignored){}
    }
   }
  }catch(Throwable ignored){}
  if(appContextRef!=null)return appContextRef;
  try{
   Class<?> at=Class.forName("android.app.ActivityThread");
   Object app=at.getMethod("currentApplication").invoke(null);
   if(app instanceof Context)return (Context)app;
  }catch(Throwable ignored){}
  return null;
 }

 private static void loadCached(Context ctx,String expectedBuild){
  try{
   SharedPreferences p=ctx.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
   String build=p.getString("build","");
   String kid=p.getString("keyId","");
   String hm=p.getString("hmac","");
   String ae=p.getString("aes","");
   if(build.isEmpty()||kid.isEmpty()||hm==null||ae==null)return;
   if(expectedBuild!=null&&!expectedBuild.isEmpty()&&!expectedBuild.equals(build))return;
   byte[] h=hex(hm),a=hex(ae);
   if(h.length!=32||a.length!=32)return;
   if(!build.equals(keys.build)||!kid.equals(keys.keyId))keys=new Keys(kid,h,a,build);
  }catch(Throwable ignored){}
 }

 private static void saveCached(Context ctx,Keys k){
  try{
   ctx.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit()
    .putString("build",k.build).putString("keyId",k.keyId)
    .putString("hmac",toHex(k.hmac)).putString("aes",toHex(k.aes)).apply();
  }catch(Throwable ignored){}
 }

 private static final String HOOK_SCRIPT=
  "<script>(function(){"+
  "var hm=null,ae=null,kid=null,sent=false;"+
  "function hx(d){try{var u;if(d instanceof ArrayBuffer)u=new Uint8Array(d);else if(ArrayBuffer.isView(d))u=new Uint8Array(d.buffer,d.byteOffset,d.byteLength);else return null;var s='';for(var i=0;i<u.length;i++){var x=u[i].toString(16);s+=x.length<2?'0'+x:x;}return s;}catch(e){return null;}}"+
  "function done(){if(sent||!hm||!ae||!kid)return;sent=true;try{window.__mfKeys.keys(hm,ae,kid);}catch(e){}}"+
  "try{if(window.crypto&&crypto.subtle){var st=crypto.subtle;var orig=st.importKey;st.importKey=function(f,d,a,x,u){try{if(f==='raw'){var h=hx(d);if(h&&h.length===64){if(a&&a.name==='HMAC'&&!hm)hm=h;else if(a&&a.name==='AES-GCM'&&!ae)ae=h;done();}}}catch(e){}return orig.apply(this,arguments);};}}catch(e){}"+
  "try{var XO=XMLHttpRequest.prototype.open;XMLHttpRequest.prototype.open=function(m,u){try{var s=String(u);var r=s.match(/[?&]vrf=([^&]+)/);if(r){kid=r[1].split('.')[0];done();}}catch(e){}return XO.apply(this,arguments);};}catch(e){}"+
  "function poke(){try{var x=new XMLHttpRequest();x.open('GET','/api/v2/filter-options');x.setRequestHeader('Accept','application/json');x.send();}catch(e){}}"+
  "try{setTimeout(poke,2500);setTimeout(poke,6000);}catch(e){}"+
  "})();</script>";

 private static final class Bridge {
  final CountDownLatch latch=new CountDownLatch(1);
  volatile String hmac,aes,keyId;
  @JavascriptInterface public void keys(String h,String a,String k){hmac=h;aes=a;keyId=k;latch.countDown();}
 }

 private static Keys extractWithWebView(Context ctx,String html,String build){
  if(Looper.myLooper()==Looper.getMainLooper())return null;
  final Bridge bridge=new Bridge();
  final WebView[] holder=new WebView[1];
  final String page=injectHook(html);
  Handler main=new Handler(Looper.getMainLooper());
  main.post(new Runnable(){public void run(){
   try{
    WebView w=new WebView(ctx);
    holder[0]=w;
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setDomStorageEnabled(true);
    w.getSettings().setBlockNetworkImage(true);
    w.addJavascriptInterface(bridge,"__mfKeys");
    w.setWebViewClient(new WebViewClient(){
     @Override public void onPageFinished(WebView view,String url){
      try{view.evaluateJavascript("(function(){try{var x=new XMLHttpRequest();x.open('GET','/api/v2/filter-options');x.setRequestHeader('Accept','application/json');x.send();}catch(e){}})()",null);}catch(Throwable ignored){}
     }
    });
    w.loadDataWithBaseURL("https://mangafire.to/",page,"text/html","UTF-8",null);
   }catch(Throwable ignored){}
  }});
  try{
   boolean ok=bridge.latch.await(25,TimeUnit.SECONDS);
   if(ok){
    String h=bridge.hmac,a=bridge.aes,k=bridge.keyId;
    if(k!=null&&h!=null&&a!=null&&k.matches("[A-Za-z0-9]+")&&h.length()==64&&a.length()==64){
     return new Keys(k,hex(h),hex(a),build);
    }
   }
  }catch(Throwable ignored){
  }finally{
   main.post(new Runnable(){public void run(){try{if(holder[0]!=null)holder[0].destroy();}catch(Throwable ignored){}}});
  }
  return null;
 }

 private static String injectHook(String html){
  int i=html.indexOf("<head>");
  if(i>=0)return html.substring(0,i+6)+HOOK_SCRIPT+html.substring(i+6);
  return HOOK_SCRIPT+html;
 }

 private static Keys current(){return keys;}

 static String token(long nowMillis){
  return Long.toString(nowMillis/1000L/TIME_STEP_SECONDS,36);
 }

 static String sign(String pathWithQuery){
  try{
   Keys k=current();
   String token=token(System.currentTimeMillis());
   Mac mac=Mac.getInstance("HmacSHA256");
   mac.init(new SecretKeySpec(k.hmac,"HmacSHA256"));
   byte[] full=mac.doFinal((token+"\n"+pathWithQuery).getBytes(StandardCharsets.UTF_8));
   byte[] truncated=new byte[MAC_LENGTH];
   System.arraycopy(full,0,truncated,0,MAC_LENGTH);
   return k.keyId+"."+token+"."+Base64.encodeToString(truncated,Base64.URL_SAFE|Base64.NO_PADDING|Base64.NO_WRAP);
  }catch(Exception e){
   throw new IllegalStateException("Falha ao assinar a requisição do MangaFire.",e);
  }
 }

 /**
  * Corpo criptografado: 12 bytes de IV || ciphertext AES-256-GCM || 16 bytes de tag.
  * O texto claro é DEFLATE cru (sem cabeçalho zlib) de um JSON UTF-8.
  */
 static byte[] decrypt(byte[] raw){
  try{
   if(raw==null||raw.length<IV_LENGTH+16+1)throw new IOException("Resposta criptografada inválida.");
   byte[] iv=new byte[IV_LENGTH];
   System.arraycopy(raw,0,iv,0,IV_LENGTH);
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
   cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(current().aes,"AES"),new GCMParameterSpec(128,iv));
   byte[] deflated=cipher.doFinal(raw,IV_LENGTH,raw.length-IV_LENGTH);
   Inflater inflater=new Inflater(true);
   try{
    inflater.setInput(deflated);
    ByteArrayOutputStream out=new ByteArrayOutputStream(Math.max(1024,deflated.length*4));
    byte[] buf=new byte[8192];
    while(!inflater.finished()){
     int n=inflater.inflate(buf);
     if(n>0)out.write(buf,0,n);
     else if(inflater.needsInput()||inflater.needsDictionary())break;
    }
    return out.toByteArray();
   }finally{
    inflater.end();
   }
  }catch(Exception e){
   throw new IllegalStateException("Falha ao descriptografar a resposta do MangaFire.",e);
  }
 }

 private static byte[] unmask(String b64){
  byte[] raw=Base64.decode(b64,Base64.DEFAULT);
  for(int i=0;i<raw.length;i++)raw[i]^=(byte)MASK.charAt(i%MASK.length());
  return raw;
 }

 private static String toHex(byte[] b){
  StringBuilder sb=new StringBuilder(b.length*2);
  for(byte x:b){int v=x&0xff;if(v<16)sb.append('0');sb.append(Integer.toHexString(v));}
  return sb.toString();
 }

 private static byte[] hex(String s){
  if(s==null)return new byte[0];
  String t=s.trim();
  if((t.length()&1)!=0)return new byte[0];
  byte[] out=new byte[t.length()/2];
  try{
   for(int i=0;i<out.length;i++)out[i]=(byte)Integer.parseInt(t.substring(i*2,i*2+2),16);
  }catch(NumberFormatException e){return new byte[0];}
  return out;
 }
}

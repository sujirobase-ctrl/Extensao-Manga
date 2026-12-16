package eu.kanade.tachiyomi.extension.all.mangafireplus;

import android.content.*;
import android.os.Looper;
import java.io.*;
import java.net.URL;
import java.text.Normalizer;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Names {
 final String original;
 final LinkedHashSet<String> titles=new LinkedHashSet<>();
 private final LinkedHashSet<String> primary=new LinkedHashSet<>();
 private final LinkedHashSet<String> confirmed=new LinkedHashSet<>();
 final int id;
 static long waitUntil;
 static String key(String s){return Normalizer.normalize(s,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");}
 Names(String query){original=query;id=0;titles.add(query);primary.add(query);}
 Names(String query,JSONObject media)throws JSONException{
  original=query;id=media.getInt("id");
  JSONObject t=media.getJSONObject("title");
  for(String lang:new String[]{"english","romaji","native"})if(!t.isNull(lang)&&!t.optString(lang).isEmpty()){titles.add(t.optString(lang));primary.add(t.optString(lang));}
  JSONArray synonyms=media.optJSONArray("synonyms");
  if(synonyms!=null)for(int i=0;i<synonyms.length();i++)if(!synonyms.isNull(i)&&synonyms.optString(i).length()<=220)titles.add(synonyms.optString(i));
  confirmed.addAll(titles);titles.add(query);
 }
 String first(){return titles.iterator().next();}
 int confidence(String q){for(String s:primary)if(key(s).equals(q))return 4;for(String s:confirmed)if(key(s).equals(q))return 2;return 0;}
 int rank(String title){
  String k=key(title);if(k.isEmpty())return 0;
  for(String s:primary)if(key(s).equals(k))return 100;
  for(String s:titles)if(key(s).equals(k))return 90;
  for(String s:titles){String q=key(s);if(q.length()>=4&&k.contains(q))return 10;}
  return 0;
 }
 static SharedPreferences prefs(){
  try{
   Context c=(Context)Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
   return c.getSharedPreferences("mangafireplus_names_v2",Context.MODE_PRIVATE);
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 static synchronized Names find(String query){
  Names fallback=new Names(query);String k=key(query);
  if(k.length()<2||query.length()>220||query.contains("://")||query.contains("@"))return fallback;
  SharedPreferences prefs=prefs();if(!prefs.getBoolean("enabled",true))return fallback;long now=System.currentTimeMillis();Names stale=null;
  try{
   JSONObject cached=new JSONObject(prefs.getString("media_"+k,""));stale=new Names(query,cached);
   if(prefs.getLong("time_"+k,0)>now-86400000L)return stale;
  }catch(Exception ignored){}
  if(!prefs.getBoolean("enabled",true)||now<waitUntil||prefs.getLong("miss_"+k,0)>now-900000L||Looper.myLooper()==Looper.getMainLooper())return stale==null?fallback:stale;
  HttpsURLConnection h=null;
  try{
   h=(HttpsURLConnection)new URL("https://graphql.anilist.co").openConnection();
   h.setInstanceFollowRedirects(false);h.setConnectTimeout(2400);h.setReadTimeout(3500);
   h.setRequestMethod("POST");h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");h.setRequestProperty("Accept","application/json");h.setRequestProperty("User-Agent","MangaFirePlus/1.4.2");
   JSONObject body=new JSONObject().put("query","query($q:String!){Page(perPage:5){media(search:$q,type:MANGA){id format title{english romaji native} synonyms}}}").put("variables",new JSONObject().put("q",query));
   try(OutputStream out=h.getOutputStream()){out.write(body.toString().getBytes("UTF-8"));}
   if(h.getResponseCode()!=200){waitUntil=now+(h.getResponseCode()==429?90000:15000);return stale==null?fallback:stale;}
   ByteArrayOutputStream b=new ByteArrayOutputStream();
   try(InputStream in=h.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(b.size()+n>131072)return fallback;b.write(buf,0,n);}}
   JSONArray entries=new JSONObject(b.toString("UTF-8")).getJSONObject("data").getJSONObject("Page").getJSONArray("media");
   Names best=null;JSONObject chosen=null;int top=0;
   for(int i=0;i<entries.length();i++){
    JSONObject m=entries.getJSONObject(i);
    if("NOVEL".equals(m.optString("format")))continue;
    Names a=new Names(query,m);int score=a.confidence(k);
    if(score>top){top=score;best=a;chosen=m;}else if(score==top){best=null;chosen=null;}
   }
   if(best==null||top==0){prefs.edit().putLong("miss_"+k,now).apply();return stale==null?fallback:stale;}
   prefs.edit().putString("media_"+k,chosen.toString()).putLong("time_"+k,now).apply();return best;
  }catch(Exception ignored){waitUntil=now+10000;return stale==null?fallback:stale;}
  finally{if(h!=null)h.disconnect();}
 }
}

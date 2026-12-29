package eu.kanade.tachiyomi.extension.all.mangafireplus;

import eu.kanade.tachiyomi.source.online.HttpSource;
import eu.kanade.tachiyomi.source.model.*;
import okhttp3.*;
import org.json.*;
import java.util.*;
import java.io.IOException;
import java.net.URLEncoder;

 public final class MangaFire extends HttpSource implements eu.kanade.tachiyomi.source.ConfigurableSource {
 private final String language;
 public MangaFire(String lang){language=lang;}
 public String getName(){return "MangaFire Plus";}
 public String getLang(){return language;}
 public String getBaseUrl(){return "https://mangafire.to";}
 public boolean getSupportsLatest(){return true;}
 public void setupPreferenceScreen(androidx.preference.PreferenceScreen screen){
  try{Vrf.attachContext(screen.getContext());}catch(Throwable ignored){}
  androidx.preference.SwitchPreferenceCompat automatic=new androidx.preference.SwitchPreferenceCompat(screen.getContext());
  automatic.setKey("mangafire_auto_names");automatic.setTitle("Buscar nomes alternativos automaticamente");
  automatic.setSummary("Consulta títulos de mangá em inglês, japonês e romaji no AniList. Envia o nome pesquisado e guarda os resultados neste dispositivo.");
  automatic.setDefaultValue(Names.prefs().getBoolean("enabled",true));
  automatic.setOnPreferenceChangeListener((p,v)->{Names.prefs().edit().putBoolean("enabled",(Boolean)v).apply();return true;});
  screen.addPreference(automatic);
  androidx.preference.ListPreference chapterLang=new androidx.preference.ListPreference(screen.getContext());
  chapterLang.setKey("mangafire_chapter_language");chapterLang.setTitle("Idioma dos capítulos");
  chapterLang.setSummary("%s");chapterLang.setDefaultValue("all");
  chapterLang.setEntries(new String[]{"Todos os idiomas","English","Português (Brasil)","Português","Español","Español (Latinoamérica)","Français","日本語","Seguir idioma da fonte"});
  chapterLang.setEntryValues(new String[]{"all","en","pt-br","pt","es","es-la","fr","ja","source"});
  String chapterPref;try{chapterPref=Names.prefs().getString("mangafire_chapter_language","all");}catch(Throwable e){chapterPref="all";}
  chapterLang.setValue(chapterPref);
  chapterLang.setOnPreferenceChangeListener((p,v)->{Names.prefs().edit().putString("mangafire_chapter_language",String.valueOf(v)).apply();return true;});
  screen.addPreference(chapterLang);
 }
 private volatile OkHttpClient client;
 public synchronized OkHttpClient getClient(){
  if(client==null)client=getNetwork().getCloudflareClient().newBuilder().addInterceptor(chain->{
   Response response=chain.proceed(chain.request());
   if(response.code()!=403)return response;
   try(Response denied=response){
    String body=denied.peekBody(4096).string();
    String kind=body.contains("captcha_required")?"verificação manual necessária":
     "challenge".equals(denied.header("cf-mitigated"))?"verificação no navegador necessária":
     body.trim().startsWith("<")?"acesso recusado pelo site":"requisição recusada pela API";
    if(body.contains("key_retired")){
     Vrf.invalidate();
     throw new IOException("MangaFire HTTP 403: chave desativada pelo serviço (key_retired). A integração precisa de uma chave válida.");
    }
    throw new IOException("MangaFire HTTP 403: "+kind+". Abra a fonte no WebView.");
   }
  }).build();
  return client;
 }
 public Headers.Builder headersBuilder(){return super.headersBuilder().set("Referer",getBaseUrl()+"/").set("Accept","application/json");}
 private static String enc(String s){
  try{
   return URLEncoder.encode(s,"UTF-8").replace("+","%20").replace("%7E","~").replace("%21","!").replace("%27","'").replace("%28","(").replace("%29",")").replace("%2A","*");
  }catch(Exception e){throw new IllegalArgumentException(e);}
 }
 private String code(){return language.toLowerCase(Locale.ROOT);}
 private Request api(String path,Map<String,String> params){
  StringBuilder query=new StringBuilder();
  for(Map.Entry<String,String> e:params.entrySet()){
   if(e.getValue()==null)continue;
   if(query.length()>0)query.append('&');
   query.append(enc(e.getKey())).append('=').append(enc(e.getValue()));
  }
  String signed="/api/v2"+path+(query.length()>0?"?"+query:"");
  Vrf.ensure(getClient(),getHeaders());
  String url=getBaseUrl()+signed+(query.length()>0?'&':'?')+"vrf="+Vrf.sign(signed);
  return new Request.Builder().url(url).headers(getHeaders()).get().build();
 }
 private Request api(String path){return api(path,Collections.emptyMap());}
 private JSONObject json(Response r){
  try{
   if(!r.isSuccessful()){
    String body=r.peekBody(4096).string();
    if(r.code()==403&&body.contains("key_retired")){Vrf.invalidate();throw new IOException("MangaFire HTTP 403: chave desativada pelo serviço (key_retired). A integração precisa de uma chave válida.");}
    if(r.code()==403&&body.contains("captcha_required"))throw new IOException("MangaFire pede verificação. Abra o site no WebView do Dantotsu, resolva a verificação e tente novamente.");
    String message="";
    try{message=new JSONObject(body).optString("message","");}catch(Exception ignored){}
    throw new IOException("MangaFire retornou HTTP "+r.code()+(message.isEmpty()?"":" — "+message)+". Tente novamente ou abra o WebView.");
   }
   ResponseBody body=r.body();
   if(body==null)throw new IOException("Resposta vazia do MangaFire.");
   byte[] bytes=body.bytes();
   if(bytes.length==0)throw new IOException("Resposta vazia do MangaFire.");
   String text;
   if("1".equals(r.header("x-enc")))text=new String(Vrf.decrypt(bytes),java.nio.charset.StandardCharsets.UTF_8);
   else text=new String(bytes,java.nio.charset.StandardCharsets.UTF_8);
   return new JSONObject(text);
  }catch(Exception e){throw new IllegalStateException(e.getMessage(),e);}
 }
 private Request list(int page,String query,String order){
  Map<String,String> params=new LinkedHashMap<>();
  params.put("languages[]",code());params.put("page",String.valueOf(page));params.put("limit","50");
  if(query!=null&&!query.trim().isEmpty())params.put("keyword",query.trim());
  if(order!=null)params.put("order["+order+"]","desc");
  return api("/titles",params);
 }
 public Request popularMangaRequest(int page){return list(page,null,"views_30d");}
 public Request latestUpdatesRequest(int page){return list(page,null,"chapter_updated_at");}
 public Request searchMangaRequest(int page,String q,FilterList filters){
  String query=q.trim();
  if(query.matches("https://mangafire\\.to/(?:title|manga)/[^/?#]+/?(?:[?#].*)?"))return api("/titles/"+hid(query));
  if(query.isEmpty())return list(page,query,null);
  Names names=Names.find(query);
  return list(page,names.first(),null).newBuilder().tag(Names.class,names).build();
 }
 public MangasPage searchMangaParse(Response r){
  Names names=(Names)r.request().tag(Names.class);
  MangasPage first=parseList(r,names);
  if(names==null||names.id==0||!"1".equals(r.request().url().queryParameter("page")))return first;
  LinkedHashMap<String,SManga> results=new LinkedHashMap<>();
  for(SManga m:first.getMangas()){
   results.put(m.getUrl(),m);
   if(names.rank(m.getTitle())>=90)return first;
  }
  int attempts=0;
  for(String alias:names.titles){
   if(alias.equals(names.first()))continue;
   if(++attempts>3)break;
   try(Response next=getClient().newCall(list(1,alias,null)).execute()){
    if(!next.isSuccessful())break;
    MangasPage page=parseList(next,names);boolean matched=false;
    for(SManga m:page.getMangas()){results.put(m.getUrl(),m);if(names.rank(m.getTitle())>=90)matched=true;}
    if(matched)break;
   }catch(IOException e){break;}
  }
  List<SManga> out=new ArrayList<>(results.values());out.sort((a,b)->Integer.compare(names.rank(b.getTitle()),names.rank(a.getTitle())));
  return new MangasPage(out,false);
 }
 private MangasPage parseList(Response r,Names names){
  JSONObject data=json(r);JSONArray items=data.optJSONArray("data");
  if(items==null){
   JSONObject detail=data.optJSONObject("data");
   if(detail!=null&&!value(detail,"id").isEmpty())return new MangasPage(Collections.singletonList(manga(detail)),false);
   throw new IllegalStateException("Lista de mangás em formato inesperado.");
  }
  List<SManga> out=new ArrayList<>();
  for(int i=0;i<items.length();i++){JSONObject o=items.optJSONObject(i);if(o!=null&&!value(o,"id").isEmpty())out.add(manga(o));}
  String query=responseKeyword(r);
  if(names!=null)out.sort((a,b)->Integer.compare(names.rank(b.getTitle()),names.rank(a.getTitle())));
  else if(!query.isEmpty())out.sort((a,b)->Integer.compare(searchRank(b.getTitle(),query),searchRank(a.getTitle(),query)));
  JSONObject meta=data.optJSONObject("meta");
  boolean hasNext=meta!=null&&(meta.has("has_more")?meta.optBoolean("has_more",false):meta.optBoolean("hasNext",false));
  return new MangasPage(out,hasNext);
 }
 private static String responseKeyword(Response r){String q=r.request().url().queryParameter("keyword");return q==null?"":q;}
 private static int searchRank(String title,String query){
  String t=java.text.Normalizer.normalize(title,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");
  String q=java.text.Normalizer.normalize(query,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");
  return !q.isEmpty()&&t.equals(q)?2:!q.isEmpty()&&t.contains(q)?1:0;
 }
 public MangasPage popularMangaParse(Response r){return searchMangaParse(r);}
 public MangasPage latestUpdatesParse(Response r){return searchMangaParse(r);}
 private static String value(JSONObject o,String key){return o.isNull(key)?"":o.optString(key,"");}
 private static String names(JSONObject o,String key){
  JSONArray a=o.optJSONArray(key);if(a==null)return "";List<String> out=new ArrayList<>();
  for(int i=0;i<a.length();i++){
   JSONObject v=a.optJSONObject(i);
   if(v!=null){String n=value(v,"name");if(n.isEmpty())n=value(v,"title");if(!n.isEmpty())out.add(n);}
   else if(!a.isNull(i)){String n=a.optString(i,"");if(!n.isEmpty())out.add(n);}
  }
  return String.join(", ",out);
 }
 private static String text(String html){return org.jsoup.Jsoup.parse(html).text();}
 private SManga manga(JSONObject o){
  SManga m=SManga.Companion.create();
  String id=value(o,"id");if(id.isEmpty())id=o.optString("hid");
  String slug=value(o,"slug"),url=value(o,"url");
  if(url.isEmpty())url="/title/"+id+(slug.isEmpty()?"":"-"+slug);
  m.setUrl(url);m.setTitle(value(o,"title"));
  JSONObject poster=o.optJSONObject("poster");
  if(poster!=null){String img=value(poster,"large");if(img.isEmpty())img=value(poster,"medium");if(img.isEmpty())img=value(poster,"small");m.setThumbnail_url(img);}
  m.setAuthor(names(o,"authors"));m.setArtist(names(o,"artists"));
  String genres=names(o,"genres"),themes=names(o,"themes"),demo=names(o,"demographics");
  StringBuilder genre=new StringBuilder(genres);
  if(!themes.isEmpty())genre.append(genre.length()==0?"":", ").append(themes);
  if(!demo.isEmpty())genre.append(genre.length()==0?"":", ").append(demo);
  m.setGenre(genre.toString());
  String description=text(value(o,"synopsis_html"));JSONArray alt=o.optJSONArray("alt_titles");
  if(alt!=null&&alt.length()>0){
   List<String> titles=new ArrayList<>();
   for(int i=0;i<alt.length();i++){if(!alt.isNull(i)){String t=alt.optString(i,"");if(!t.isEmpty())titles.add(t);}}
   if(!titles.isEmpty())description+=(description.isEmpty()?"":"\n\n")+"Títulos alternativos\n"+String.join(" • ",titles);
  }
  m.setDescription(description.trim());
  String status=value(o,"status");
  m.setStatus(status.equals("finished")||status.equals("completed")?2:status.equals("releasing")?1:status.equals("on_hiatus")||status.equals("hiatus")?4:status.equals("discontinued")||status.equals("cancelled")?5:0);
  return m;
 }
 static String hid(String url){
  String path=url.replaceFirst("^https?://[^/]+","").replaceFirst("[?#].*$","").replaceAll("/+$","");
  String s=path.substring(path.lastIndexOf('/')+1);
  return s.contains(".")?s.substring(s.lastIndexOf('.')+1):s.contains("-")?s.substring(0,s.indexOf('-')):s;
 }
 public Request mangaDetailsRequest(SManga m){return api("/titles/"+hid(m.getUrl()));}
 public SManga mangaDetailsParse(Response r){JSONObject d=json(r).optJSONObject("data");if(d==null)throw new IllegalStateException("Ficha ausente.");return manga(d);}
 private String chapterLanguage(){
  try{
   String v=Names.prefs().getString("mangafire_chapter_language","all");
   if(v==null||v.isEmpty())return "all";
   if("source".equals(v))return code();
   return v.toLowerCase(Locale.ROOT);
  }catch(Throwable e){return "all";}
 }
 private Request chapters(String hid,int page){
  Map<String,String> p=new LinkedHashMap<>();p.put("language",chapterLanguage());p.put("page",String.valueOf(page));p.put("limit","200");p.put("with_total","1");
  return api("/titles/"+hid+"/chapters",p);
 }
 public Request chapterListRequest(SManga m){return chapters(hid(m.getUrl()),1);}
 public List<SChapter> chapterListParse(Response response){
  JSONObject data=json(response);String path=response.request().url().encodedPath();
  String[] parts=path.split("/");String id=parts.length>=2?parts[parts.length-2]:hid(response.request().url().toString());
  List<SChapter> out=new ArrayList<>();Set<String> seen=new HashSet<>();
  int page=1;
  while(true){
   JSONArray items=data.optJSONArray("data");if(items==null)throw new IllegalStateException("Capítulos em formato inesperado.");
   for(int i=0;i<items.length();i++){
    JSONObject o=items.optJSONObject(i);if(o==null)continue;
    String cid=value(o,"id");if(cid.isEmpty()||!seen.add(cid))continue;
    SChapter c=SChapter.Companion.create();double number=o.optDouble("number",0);String numberText=number==(long)number?String.valueOf((long)number):String.valueOf(number);
    c.setUrl("/title/"+id+"/chapter/"+cid);
    c.setName("Cap. "+numberText+(value(o,"name").isEmpty()?"":" — "+value(o,"name")));
    c.setChapter_number((float)number);c.setDate_upload(o.optLong("created_at")*1000L);
    String lang=value(o,"language").toUpperCase(Locale.ROOT);String kind=value(o,"type");
    c.setScanlator(lang.isEmpty()?kind:lang);out.add(c);
   }
   JSONObject meta=data.optJSONObject("meta");
   if(meta==null)break;
   boolean hasMore=meta.has("has_more")?meta.optBoolean("has_more",false):page<meta.optInt("last_page",page);
   if(!hasMore)break;
   if(page>=150)throw new IllegalStateException("Lista de capítulos excedeu o limite. Atualize a ficha.");
   try(Response next=getClient().newCall(chapters(id,++page)).execute()){data=json(next);}catch(IOException e){throw new IllegalStateException(e);}
  }
  out.sort((a,b)->Float.compare(b.getChapter_number(),a.getChapter_number()));return out;
 }
 public Request pageListRequest(SChapter c){
  String url=c.getUrl();String last=url.substring(url.lastIndexOf('/')+1);
  int marker=last.indexOf("-chapter-");
  if(marker>0)last=last.substring(0,marker);
  if(!last.matches("[A-Za-z0-9_-]+"))throw new IllegalArgumentException("Atualize os capítulos desta obra.");
  return api("/chapters/"+enc(last));
 }
 public List<Page> pageListParse(Response r){
  JSONObject data=json(r).optJSONObject("data");JSONObject pages=data==null?null:data.optJSONObject("pages");
  JSONArray a=pages==null?null:pages.optJSONArray("items");
  if(a==null||a.length()==0)throw new IllegalStateException("O capítulo não retornou páginas.");
  List<Page> out=new ArrayList<>();
  for(int i=0;i<a.length();i++){
   JSONObject p=a.optJSONObject(i);String url=p==null?"":value(p,"url");
   if(!url.startsWith("https://"))throw new IllegalStateException("URL de página inválida.");
   out.add(new Page(i,"",url,null));
  }
  return out;
 }
 public String imageUrlParse(Response r){throw new UnsupportedOperationException("URL de imagem já informada na página.");}
 public String getChapterUrl(SChapter c){return getBaseUrl()+c.getUrl();}
 public String getMangaUrl(SManga m){return getBaseUrl()+m.getUrl();}
}

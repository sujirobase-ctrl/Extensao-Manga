import pathlib as p,subprocess as s,os,zipfile,shutil
import xml.etree.ElementTree as ET
P=p.Path
os.chdir(P(__file__).resolve().parent)
import argparse
parser=argparse.ArgumentParser(description='Compile the extension using a local Android SDK.')
parser.add_argument('--build-tools',type=P,required=True,help='Android build-tools directory')
parser.add_argument('--android-jar',type=P,required=True,help='Android platform android.jar')
parser.add_argument('--keystore',type=P,help='Optional signing keystore, never tracked in Git')
parser.add_argument('--key-alias',default='release',help='Alias inside the optional keystore')
args=parser.parse_args()
sdk=args.build_tools.resolve()
android=args.android_jar.resolve()
if args.keystore and not os.environ.get('APK_STORE_PASSWORD'):
 parser.error('Set APK_STORE_PASSWORD in the environment to sign an APK.')

def run(*args):s.run(list(map(str,args)),check=True)
def stub(pkg,name,body):
 path=P('stubs')/pkg.replace('.','/')/(name+'.java');path.parent.mkdir(parents=True,exist_ok=True);path.write_text('package '+pkg+';public '+body)
base='eu.kanade.tachiyomi.source';model=base+'.model'
stub(base,'Source','interface Source {}')
stub(base,'SourceFactory','interface SourceFactory {java.util.List<Source> createSources();}')
stub(model,'SManga','interface SManga {Companion Companion=null; class Companion {public SManga create(){return null;}} String getUrl(); String getTitle();void setUrl(String s); void setTitle(String s); void setThumbnail_url(String s); void setAuthor(String s); void setArtist(String s); void setGenre(String s); void setDescription(String s); void setStatus(int s);}')
stub(model,'SChapter','interface SChapter {Companion Companion=null; class Companion {public SChapter create(){return null;}} String getUrl();void setUrl(String s); void setName(String s);void setChapter_number(float n);float getChapter_number();void setDate_upload(long n);void setScanlator(String s);}')
stub(model,'MangasPage','class MangasPage {public MangasPage(java.util.List<SManga> list,boolean next){} public java.util.List<SManga> getMangas(){return null;}public boolean getHasNextPage(){return false;}}')
stub(model,'FilterList','class FilterList {}')
stub(model,'Page','class Page {public Page(int i,String url,String image,android.net.Uri uri){}}')
stub(base+'.online','HttpSource','class HttpSource implements '+base+'.Source {public '+model+'.FilterList getFilterList(){return null;} public okhttp3.Headers.Builder headersBuilder(){return null;} public okhttp3.Headers getHeaders(){return null;}public eu.kanade.tachiyomi.network.NetworkHelper getNetwork(){return null;}}')
stub('eu.kanade.tachiyomi.network','NetworkHelper','class NetworkHelper {public okhttp3.OkHttpClient getCloudflareClient(){return null;}}')
stub('okhttp3','Headers','class Headers {public static class Builder {public Builder set(String k,String v){return this;}}}')
stub('okhttp3','Request','class Request {public HttpUrl url(){return null;}public Object tag(Class c){return null;}public Builder newBuilder(){return null;} public static class Builder {public Builder tag(Class c,Object o){return this;}public Builder url(String s){return this;}public Builder headers(Headers h){return this;}public Builder get(){return this;}public Request build(){return null;}}}')
stub('okhttp3','HttpUrl','class HttpUrl {public String encodedPath(){return null;}public String queryParameter(String k){return null;}}')
stub('okhttp3','Response','class Response implements java.io.Closeable {public boolean isSuccessful(){return true;}public int code(){return 0;}public String header(String n){return null;}public ResponseBody body(){return null;}public ResponseBody peekBody(long n){return null;}public Request request(){return null;}public void close(){}}')
stub('okhttp3','ResponseBody','class ResponseBody {public String string() throws java.io.IOException{return null;}public byte[] bytes() throws java.io.IOException{return null;}}')
stub('okhttp3','Interceptor','interface Interceptor { Response intercept(Chain chain) throws java.io.IOException; interface Chain { Request request(); Response proceed(Request request) throws java.io.IOException; }}')
stub('okhttp3','OkHttpClient','class OkHttpClient {public Builder newBuilder(){return null;} public static class Builder {public Builder addInterceptor(Interceptor i){return this;} public OkHttpClient build(){return null;}} public Call newCall(Request r){return null;}}')
stub('okhttp3','Call','interface Call {Response execute() throws java.io.IOException;}')
stub('org.jsoup','Jsoup','class Jsoup {public static org.jsoup.nodes.Document parse(String s){return null;}}')
stub('org.jsoup.nodes','Document','class Document {public String text(){return null;}}')
stub(base,'ConfigurableSource','interface ConfigurableSource extends Source {void setupPreferenceScreen(androidx.preference.PreferenceScreen p);}')
prefs='androidx.preference'
stub(prefs,'Preference','class Preference {public void setKey(String s){} public void setTitle(CharSequence s){} public void setSummary(CharSequence s){} public void setDefaultValue(Object v){} public interface OnPreferenceChangeListener{boolean onPreferenceChange(Preference p,Object v);} public void setOnPreferenceChangeListener(OnPreferenceChangeListener l){} }')
stub(prefs,'PreferenceScreen','class PreferenceScreen {public android.content.Context getContext(){return null;} public boolean addPreference(Preference p){return true;} }')
stub(prefs,'SwitchPreferenceCompat','class SwitchPreferenceCompat extends Preference {public SwitchPreferenceCompat(android.content.Context c){}}')
stub(prefs,'ListPreference','class ListPreference extends Preference {public ListPreference(android.content.Context c){} public void setEntries(CharSequence[] e){} public void setEntryValues(CharSequence[] e){} public void setValue(String v){} public String getValue(){return null;}}')
import shutil
for folder in ['api','out','dex']:
 target=P(folder).resolve()
 assert target.parent==P.cwd().resolve()
 if target.exists():shutil.rmtree(target)
 target.mkdir()
run('javac','--release','8','-cp',android,'-d','api',*P('stubs').rglob('*.java'))
run('javac','-encoding','UTF-8','--release','8','-cp',str(android)+';api','-d','out',*P('.').glob('*.java'))
run('java','-cp',sdk/'lib/d8.jar','com.android.tools.r8.D8','--min-api','26','--lib',android,'--classpath','api','--output','dex',*P('out').rglob('*.class'))
run(sdk/'aapt.exe','package','-f','-M','AndroidManifest.xml','-S','res','-I',android,'-F','base.apk')
with zipfile.ZipFile('base.apk','a') as z:
 z.write('dex/classes.dex','classes.dex')
 z.write('LICENSE-upstream','assets/LICENSE-upstream')
 z.write('NOTICE.txt','assets/NOTICE.txt')
run(sdk/'zipalign.exe','-f','4','base.apk','aligned.apk')
sign=['java','-jar',sdk/'lib/apksigner.jar']
version=ET.parse('AndroidManifest.xml').getroot().get('{http://schemas.android.com/apk/res/android}versionName')
apk='MangaFire-Plus-'+version+'.apk'
if args.keystore:
 run(*sign,'sign','--ks',args.keystore.resolve(),'--ks-key-alias',args.key_alias,'--ks-pass','env:APK_STORE_PASSWORD','--out',apk,'aligned.apk')
 run(*sign,'verify',apk)
else:
 shutil.copyfile('aligned.apk',apk.replace('.apk','-unsigned.apk'))
 print('Unsigned APK created. Supply --keystore and --key-alias to sign a local build.')

package eu.kanade.tachiyomi.extension.all.mangafireplus;
import org.json.*;
public final class NamesTest {
 static int count;
 static void check(boolean b){if(!b)throw new AssertionError("check "+(count+1));count++;}
 public static void main(String[] args)throws Exception{
  JSONObject media=new JSONObject().put("id",7).put("title",new JSONObject().put("english","Flower of the Fox").put("romaji","Kitsune no Hana").put("native","狐の花")).put("synonyms",new JSONArray().put("Fox Flower"));
  Names n=new Names("a different search hint",media);
  check(n.confidence(Names.key("Flower of the Fox"))==4);
  check(n.confidence(Names.key("Kitsune no Hana"))==4);
  check(n.confidence(Names.key("狐の花"))==4);
  check(n.confidence(Names.key("Fox Flower"))==2);
  check(n.confidence(Names.key("a different search hint"))==0);
  check(n.first().equals("Flower of the Fox"));
  check(n.rank("Kitsune no Hana")==100);
  check(n.rank("狐の花")==100);
  check(n.rank("Fox Flower")==90);
  check(n.rank("Flower of the Fox: Extra")<n.rank("Flower of the Fox"));
  check(n.rank("Another manga")==0);
  check(Names.key("Ｆｌｏｗｅｒ—of the FOX!").equals(Names.key("Flower of the Fox")));
  Names fallback=new Names("Uncatalogued Title");check(fallback.first().equals("Uncatalogued Title")&&fallback.id==0);
  System.out.println(count+" name matching checks passed");
 }
}

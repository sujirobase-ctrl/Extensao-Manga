package eu.kanade.tachiyomi.extension.all.mangafireplus;
import eu.kanade.tachiyomi.source.*;
import java.util.*;
public final class MangaFireFactory implements SourceFactory {
 public List<Source> createSources(){return Arrays.asList(new MangaFire("pt-BR"),new MangaFire("pt"),new MangaFire("en"),new MangaFire("ja"),new MangaFire("es"),new MangaFire("es-la"),new MangaFire("fr"));}
}

# MangaFire Plus

Extensão de mangá para Dantotsu e aplicativos compatíveis com a API de fontes do Tachiyomi/Aniyomi, baseada na versão funcional 1.4.2.

## Downloads

- **[MangaFire_V3](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/MangaFire_V3)** — versão atual. `versionName=1.4.4`, `versionCode=4`, assinada com a mesma chave da V2. Arquivos: `MangaFire_V3.apk` e `MangaFire_V3-source.zip`.
- **[MangaFire_V2 (Outdated)](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/V2)** — suporte à API v2, mas com o nome de versão `V2` rejeitado pelo Dartotsu.
- **[MangaFire_V1 (Outdated)](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/V1)** — versão antiga, incompatível com a API atual do MangaFire.

Quem tem a V2 instalada pode atualizar diretamente para o MangaFire_V3. A V2 usou uma chave diferente da V1; quem ainda está na V1 precisa desinstalá-la antes.

A fonte MangaFire Plus disponibiliza PT-BR, PT, inglês, japonês, espanhol e francês. A validação mais extensa foi em PT-BR e inglês.

## O que o MangaFire_V3 adapta

- Corrige o nome de versão para `1.4.4` (`versionCode` 4). O Dartotsu lê a API `1.4` do prefixo do nome de versão; o antigo `V2` era rejeitado antes de carregar a fonte. O pacote e os IDs das fontes permanecem iguais.
- Corrige a renovação de chaves (`Vrf`) para funcionar em qualquer aplicativo hospedeiro: obtém o contexto pelo `ani.dantotsu.App` (Dantotsu), por `ActivityThread.currentApplication()` (Aniyomi/Anikku/Animiru/Dartotsu) ou pela tela de configurações. Antes, fora do Dantotsu, o contexto era nulo, as chaves embutidas expiravam e a API respondia 403 `key_retired` indefinidamente.
- Trata respostas 403 com mensagens claras (`key_retired`, `captcha_required`, desafio Cloudflare, HTML) e invalida o cache de chaves quando o serviço informa `key_retired`.
- Mantém a API v2, a assinatura `vrf`, a descriptografia AES-256-GCM + DEFLATE, a busca automática por nomes no AniList e os capítulos paginados.

## Recursos

A extensão pesquisa obras, carrega detalhes, lista capítulos paginados e entrega as imagens ao leitor. Preserva numeração decimal, títulos, datas e grupos. Populares e últimas atualizações também possuem paginação.

A busca automática consulta no AniList nomes de mangá em inglês, japonês, romaji e sinônimos confirmados. Prioriza correspondências exatas e tenta variantes no MangaFire. Não há cadastro manual por obra. Se não conseguir identificar metadados suficientes, mantém a busca direta do site.

Na engrenagem, **Buscar nomes alternativos automaticamente** permite desligar a consulta. Quando ativada, o título é enviado ao AniList e os metadados ficam no dispositivo. O nome encontrado pode aparecer em inglês enquanto os capítulos continuam em PT-BR.

## API v2 e renovação de chaves

A extensão usa a API `/api/v2` do MangaFire. Cada requisição é assinada com o parâmetro `vrf`:

    token = base36(epochSeconds / 600)
    vrf   = keyId + "." + token + "." + base64url(HMAC-SHA256(hmacKey, token + "\n" + pathAndQuery)[0..12])

As respostas com `x-enc: 1` vêm em AES-256-GCM (12 bytes de IV, ciphertext e tag de 16 bytes) com o texto claro em DEFLATE cru de um JSON UTF-8.

As chaves (`keyId`, HMAC e AES) mudam a cada build do site. A extensão busca a home do MangaFire, compara o `window.__build` e, quando o build muda, executa o polyfill do próprio site em um WebView oculto com um hook em `crypto.subtle.importKey` e `XMLHttpRequest.open` para capturar as novas chaves. Elas ficam em cache nas preferências do app e são reutilizadas nos próximos inícios; as constantes embutidas no código são apenas fallback. A primeira consulta após uma troca de build pode levar alguns segundos enquanto as chaves são extraídas.

## Compilação no Windows

Requer Python 3, JDK 21, Android platform 36 e Android build-tools 36 (testado com `36.0.0` e `android-36`). API da fonte, OkHttp e Jsoup são fornecidos pelo aplicativo. Os stubs são usados só na compilação e não entram no APK.

    python build.py --build-tools "$env:ANDROID_SDK_ROOT\build-tools\36.0.0" --android-jar "$env:ANDROID_SDK_ROOT\platforms\android-36\android.jar"

Sem keystore, o comando gera `MangaFire-Plus-1.4.4-unsigned.apk`. Para assinar, acrescente `--keystore` e `--key-alias` e defina `APK_STORE_PASSWORD` no ambiente; o resultado é `MangaFire-Plus-1.4.4.apk`. O APK assinado é publicado na release como `MangaFire_V3.apk` (padrão `MangaFire_VX`, com X = número da versão da release) e o zip do código-fonte como `MangaFire_V3-source.zip`. A chave das releases não é distribuída. Outra assinatura não atualiza uma instalação anterior.

Para o teste local de nomes, obtenha org.json 20240303 e coloque o JAR antes do Android no classpath.

    javac -encoding UTF-8 -cp "json.jar;$env:ANDROID_SDK_ROOT\platforms\android-36\android.jar" -d tests Names.java tests/NamesTest.java
    java -cp "tests;json.jar;$env:ANDROID_SDK_ROOT\platforms\android-36\android.jar" eu.kanade.tachiyomi.extension.all.mangafireplus.NamesTest

## Validação

Passaram 13 verificações locais de nomes. Na V2, foram verificados no Dantotsu 3.2.2 busca, ficha, lista de capítulos, leitura e imagens do CDN.

No MangaFire_V3 (build 1.4.4), a validação em emulador Android 12 (API 32) cobriu:

- **Dartotsu 1.2.2:** a fonte MangaFire Plus (en) carrega Populares; busca por One Piece; ficha; 1203 capítulos; leitor com 52 páginas e imagens do CDN respondendo 200; renovação automática de chaves após a rotação do site.
- **Dantotsu 3.2.2:** o APK 1.4.4 assinado com a mesma chave da V2 foi instalado sobre a V2; a lista de capítulos em PT-BR foi atualizada (1164 capítulos) e o leitor abriu com as páginas do CDN.

Animiru e Anikku carregam extensões de anime, não a API de mangá desta extensão. Download offline e recuperação interativa de CAPTCHA não foram testados; quando o site exigir verificação no navegador, abra a fonte no WebView. A disponibilidade e as mudanças do MangaFire podem afetar a fonte.

## Licença e atribuição

O assinador de requisições e a estrutura da API derivam da extensão pública MangaFire do Keiyoushi. Consulte `LICENSE` e `NOTICE.txt` para Apache 2.0 e a atribuição.

# MangaFire Plus

Extensão de mangá para Dantotsu e aplicativos compatíveis com a API de fontes do Tachiyomi, baseada na versão funcional 1.4.2.

## Downloads

- **[V2 (Latest)](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/V2)** — versão atual, com suporte à API v2 do MangaFire.
- **[V1 (Outdated)](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/V1)** — versão antiga, incompatível com a API atual do MangaFire.

A V2 está assinada com uma chave diferente da V1. Se você tem a V1 instalada, desinstale-a antes de instalar a V2.

A fonte MangaFire Plus disponibiliza PT-BR, PT, inglês, japonês, espanhol e francês. A validação mais extensa foi em PT-BR.

## Recursos

A extensão pesquisa obras, carrega detalhes, lista capítulos paginados e entrega as imagens ao leitor. Preserva numeração decimal, títulos, datas e grupos. Populares e últimas atualizações também possuem paginação.

A busca automática consulta no AniList nomes de mangá em inglês, japonês, romaji e sinônimos confirmados. Prioriza correspondências exatas e tenta variantes no MangaFire. Não há cadastro manual por obra. Se não conseguir identificar metadados suficientes, mantém a busca direta do site.

Na engrenagem, **Buscar nomes alternativos automaticamente** permite desligar a consulta. Quando ativada, o título é enviado ao AniList e os metadados ficam no dispositivo. O nome encontrado pode aparecer em inglês enquanto os capítulos continuam em PT-BR.

## API v2 e renovação de chaves

A extensão usa a API `/api/v2` do MangaFire. Cada requisição é assinada com o parâmetro `vrf`:

    token = base36(epochSeconds / 600)
    vrf   = keyId + "." + token + "." + base64url(HMAC-SHA256(hmacKey, token + "\n" + pathAndQuery)[0..12])

As respostas com `x-enc: 1` vêm em AES-256-GCM (12 bytes de IV, ciphertext e tag de 16 bytes) com o texto claro em DEFLATE cru de um JSON UTF-8.

As chaves (`keyId`, HMAC e AES) mudam a cada build do site. A extensão busca a home do MangaFire, compara o `window.__build` e, quando o build muda, executa o polyfill do próprio site em um WebView oculto com um hook em `crypto.subtle.importKey` e `XMLHttpRequest.open` para capturar as novas chaves. Elas ficam em cache nas preferências do app e são reutilizadas nos próximos inícios; as constantes embutidas no código são apenas fallback.

## Compilação no Windows

Requer Python 3, JDK 21, Android platform 35 e Android build-tools. API da fonte, OkHttp e Jsoup são fornecidos pelo aplicativo. Os stubs são usados só na compilação e não entram no APK.

    python build.py --build-tools "$env:ANDROID_SDK_ROOT\build-tools\35.0.0" --android-jar "$env:ANDROID_SDK_ROOT\platforms\android-35\android.jar"

Sem keystore, o comando gera um APK sem assinatura. Para assinar, acrescente `--keystore` e `--key-alias` e defina `APK_STORE_PASSWORD` no ambiente. A chave das releases não é distribuída. Outra assinatura não atualiza uma instalação anterior.

Para o teste local, obtenha org.json 20240303 e coloque o JAR antes do Android no classpath.

    javac -encoding UTF-8 -cp "json.jar;$env:ANDROID_SDK_ROOT\platforms\android-35\android.jar" -d tests Names.java tests/NamesTest.java
    java -cp "tests;json.jar;$env:ANDROID_SDK_ROOT\platforms\android-35\android.jar" eu.kanade.tachiyomi.extension.all.mangafireplus.NamesTest

## Validação

Passaram 13 verificações locais e 22 buscas em oito obras dentro do processo do Dantotsu. As variantes em inglês, japonês e romaji retornaram o mesmo identificador por obra em PT-BR.

Na V2, foram verificados no Dantotsu 3.2.2 (emulador Android 12): busca por Chainsaw Man, ficha da obra, lista com 228 capítulos, leitura com 135 páginas e imagens do CDN respondendo 200. A renovação automática de chaves também foi conferida, incluindo o reaproveitamento do cache após reiniciar o aplicativo.

A validação de leitura da V1 abrangeu 254 imagens em nove capítulos de One Piece, Frieren e Demon Slayer. A disponibilidade dos capítulos depende da fonte. O extra 205.5 de Demon Slayer não foi aprovado por timeout e HTTP 522.

Download offline e recuperação de CAPTCHA não foram testados. A leitura foi validada em PT-BR e inglês; os outros idiomas estão registrados, mas sem a mesma cobertura. A fonte depende da disponibilidade e das mudanças do MangaFire.

## Licença e atribuição

O assinador de requisições e a estrutura da API derivam da extensão pública MangaFire do Keiyoushi. Consulte `LICENSE` e `NOTICE.txt` para Apache 2.0 e a atribuição.

O nome de versão do APK é V2. A versão da API de extensão é declarada explicitamente no manifesto (`tachiyomi.extensionLib` = 1.4), mantendo os códigos de atualização anteriores. Essa declaração foi conferida no carregador do Dantotsu 3.2.2. Outros clientes que dependam exclusivamente do prefixo numérico do nome de versão podem precisar de adaptação.

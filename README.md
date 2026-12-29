# MangaFire Plus

Extensão de mangá para Dantotsu e aplicativos compatíveis com a API de fontes do Tachiyomi/Aniyomi, baseada na versão funcional 1.4.2.

## Downloads

- **[MangaFire_V4](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/MangaFire_V4)** — versão atual. `versionName=1.4.5`, `versionCode=5`. Arquivos: `MangaFire_V4.apk` e `MangaFire_V4-source.zip`.
- **[MangaFire_V3 (Outdated)](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/MangaFire_V3)** — `1.4.4`; não tinha todas as traduções nem a opção de filtro por idioma.
- **[MangaFire_V2 (Outdated)](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/V2)** — suporte à API v2, mas com o nome de versão `V2` rejeitado pelo Dartotsu.
- **[MangaFire_V1 (Outdated)](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/V1)** — versão antiga, incompatível com a API atual do MangaFire.

As versões V2, V3 e V4 usam a mesma chave de assinatura; quem tem a V2 ou a V3 pode atualizar diretamente. A V1 usou outra chave e precisa ser desinstalada antes.

## Idiomas e capítulos

A fonte disponibiliza os 7 idiomas do site: English (`en`), Français (`fr`), Español (`es`), Español (Latinoamérica) (`es-la`), Português (`pt`), Português (Brasil) (`pt-br`) e 日本語 (`ja`).

Por padrão, a lista de capítulos busca `language=all` — o equivalente a **All languages** no site — e mostra todas as traduções disponíveis para a obra. Cada capítulo recebe no campo **Scanlator** o código do idioma (`PT-BR`, `PT`, `EN`, `ES`, `ES-LA`, `FR`, `JA`), permitindo filtrar por idioma no seletor de Scanlator do cliente (no Dantotsu: aba READ → Scanlator).

Nas configurações da fonte existe a opção **Idioma dos capítulos**:

- **Todos os idiomas** (padrão): mostra todas as traduções, como o filtro "All languages" do site.
- **English / Português (Brasil) / Português / Español / Español (Latinoamérica) / Français / 日本語**: a extensão já busca somente os capítulos daquele idioma.
- **Seguir idioma da fonte**: usa o idioma da fonte selecionada (por exemplo, `en` na fonte MangaFire Plus (en)).

Em obras muito longas (por exemplo, One Piece, com mais de 7 mil capítulos considerando todos os idiomas), "Todos os idiomas" exige várias páginas de capítulos; para carregar mais rápido, escolha um idioma específico nas configurações.

## O que o MangaFire_V4 adapta

- Adiciona a fonte Español (Latinoamérica) (`es-la`); agora são 7 fontes de idioma.
- Capítulos em todos os idiomas por padrão (`language=all`), com o idioma no campo Scanlator para filtragem no cliente.
- Preferência **Idioma dos capítulos** nas configurações da fonte (todos, um idioma específico ou o idioma da fonte).
- Mantém as correções da V3: `Vrf` funciona fora do Dantotsu (contexto por `ani.dantotsu.App`, `ActivityThread.currentApplication()` e tela de configurações), tratamento de 403 (`key_retired`, `captcha_required`, desafio Cloudflare, HTML) e invalidação de chave.
- Mantém a API v2, a assinatura `vrf`, a descriptografia AES-256-GCM + DEFLATE, a busca automática por nomes no AniList e os capítulos paginados.

## Recursos

A extensão pesquisa obras, carrega detalhes, lista capítulos paginados e entrega as imagens ao leitor. Preserva numeração decimal, títulos, datas e grupos. Populares e últimas atualizações também possuem paginação.

A busca automática consulta no AniList nomes de mangá em inglês, japonês, romaji e sinônimos confirmados. Prioriza correspondências exatas e tenta variantes no MangaFire. Não há cadastro manual por obra. Se não conseguir identificar metadados suficientes, mantém a busca direta do site.

Na engrenagem, **Buscar nomes alternativos automaticamente** permite desligar a consulta. Quando ativada, o título é enviado ao AniList e os metadados ficam no dispositivo. O nome encontrado pode aparecer em inglês enquanto os capítulos continuam no idioma escolhido.

## API v2 e renovação de chaves

A extensão usa a API `/api/v2` do MangaFire. Cada requisição é assinada com o parâmetro `vrf`:

    token = base36(epochSeconds / 600)
    vrf   = keyId + "." + token + "." + base64url(HMAC-SHA256(hmacKey, token + "\n" + pathAndQuery)[0..12])

As respostas com `x-enc: 1` vêm em AES-256-GCM (12 bytes de IV, ciphertext e tag de 16 bytes) com o texto claro em DEFLATE cru de um JSON UTF-8.

As chaves (`keyId`, HMAC e AES) mudam a cada build do site. A extensão busca a home do MangaFire, compara o `window.__build` e, quando o build muda, executa o polyfill do próprio site em um WebView oculto com um hook em `crypto.subtle.importKey` e `XMLHttpRequest.open` para capturar as novas chaves. Elas ficam em cache nas preferências do app e são reutilizadas nos próximos inícios; as constantes embutidas no código são apenas fallback. A primeira consulta após uma troca de build pode levar alguns segundos enquanto as chaves são extraídas.

## Compilação no Windows

Requer Python 3, JDK 21, Android platform 36 e Android build-tools 36 (testado com `36.0.0` e `android-36`). API da fonte, OkHttp e Jsoup são fornecidos pelo aplicativo. Os stubs são usados só na compilação e não entram no APK.

    python build.py --build-tools "$env:ANDROID_SDK_ROOT\build-tools\36.0.0" --android-jar "$env:ANDROID_SDK_ROOT\platforms\android-36\android.jar"

Sem keystore, o comando gera `MangaFire-Plus-1.4.5-unsigned.apk`. Para assinar, acrescente `--keystore` e `--key-alias` e defina `APK_STORE_PASSWORD` no ambiente; o resultado é `MangaFire-Plus-1.4.5.apk`. O APK assinado é publicado na release como `MangaFire_V4.apk` (padrão `MangaFire_VX`, com X = número da versão da release) e o zip do código-fonte como `MangaFire_V4-source.zip`. A chave das releases não é distribuída. Outra assinatura não atualiza uma instalação anterior.

Para o teste local de nomes, obtenha org.json 20240303 e coloque o JAR antes do Android no classpath.

    javac -encoding UTF-8 -cp "json.jar;$env:ANDROID_SDK_ROOT\platforms\android-36\android.jar" -d tests Names.java tests/NamesTest.java
    java -cp "tests;json.jar;$env:ANDROID_SDK_ROOT\platforms\android-36\android.jar" eu.kanade.tachiyomi.extension.all.mangafireplus.NamesTest

## Validação

Passaram 13 verificações locais de nomes. Na V2, foram verificados no Dantotsu 3.2.2 busca, ficha, lista de capítulos, leitura e imagens do CDN.

No **MangaFire_V4 (1.4.5)**, a validação em emulador Android 12 (API 32) cobriu:

- **Dartotsu 1.2.2:** busca por "More Than a Married Couple, but Not Lovers."; a lista padrão (Todos os idiomas) exibiu **418 capítulos** com rótulos `PT-BR`, `FR`, `EN`, `ES-LA`, `JA` no Scanlator; um capítulo em PT-BR abriu com 38 páginas e imagens do CDN respondendo 200. Ao escolher **Idioma dos capítulos → Português (Brasil)** nas configurações da fonte, a lista passou a mostrar apenas os **84 capítulos PT-BR**; depois foi restaurada para Todos os idiomas. A página de configurações exibiu todas as opções de idioma.
- **Dantotsu 3.2.2:** o APK 1.4.5 assinado com a mesma chave da V2/V3 foi instalado sobre a V3; a obra foi atualizada salvando **418 capítulos** (todos os idiomas) e o seletor de **Scanlator** da aba READ passou a listar os idiomas como filtros. Na validação anterior (1.4.4) também foram conferidos 1164 capítulos PT-BR e leitura no One Piece.

Animiru e Anikku carregam extensões de anime, não a API de mangá desta extensão. Download offline e recuperação interativa de CAPTCHA não foram testados; quando o site exigir verificação no navegador, abra a fonte no WebView. A disponibilidade e as mudanças do MangaFire podem afetar a fonte.

## Licença e atribuição

O assinador de requisições e a estrutura da API derivam da extensão pública MangaFire do Keiyoushi. Consulte `LICENSE` e `NOTICE.txt` para Apache 2.0 e a atribuição.

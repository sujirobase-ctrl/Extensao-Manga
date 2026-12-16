# MangaFire Plus

Extensão de mangá para a API legada de fontes do Dantotsu e aplicativos compatíveis. Publicação V1, baseada na versão funcional 1.4.2 e validada no Dantotsu 3.2.2 em Android 15.

O APK está na [release V1](https://github.com/sujirobase-ctrl/Extensao-Manga/releases/tag/V1). A fonte MangaFire Plus disponibiliza PT-BR, PT, inglês, japonês, espanhol e francês. A validação mais extensa foi em PT-BR.

A extensão pesquisa obras, carrega detalhes, lista capítulos paginados e entrega as imagens ao leitor. Preserva numeração decimal, títulos, datas e grupos. Populares e últimas atualizações também possuem paginação.

A busca automática consulta no AniList nomes de mangá em inglês, japonês, romaji e sinônimos confirmados. Prioriza correspondências exatas e tenta variantes no MangaFire. Não há cadastro manual por obra. Se não conseguir identificar metadados suficientes, mantém a busca direta do site.

Na engrenagem, Buscar nomes alternativos automaticamente permite desligar a consulta. Quando ativada, o título é enviado ao AniList e os metadados ficam no dispositivo. O nome encontrado pode aparecer em inglês enquanto os capítulos continuam em PT-BR.

**Compilação no Windows**

Requer Python 3, JDK 21, Android platform 35 e Android build-tools. API da fonte, OkHttp e Jsoup são fornecidos pelo aplicativo. Os stubs são usados só na compilação e não entram no APK.

    python build.py --build-tools "$env:ANDROID_SDK_ROOT\build-tools\35.0.0" --android-jar "$env:ANDROID_SDK_ROOT\platforms\android-35\android.jar"

Sem keystore, o comando gera um APK sem assinatura. Para assinar, acrescente --keystore e --key-alias e defina APK_STORE_PASSWORD no ambiente. A chave das releases não é distribuída. Outra assinatura não atualiza uma instalação da release.

Para o teste local, obtenha org.json 20240303 e coloque o JAR antes do Android no classpath.

    javac -encoding UTF-8 -cp "json.jar;$env:ANDROID_SDK_ROOT\platforms\android-35\android.jar" -d tests Names.java tests/NamesTest.java
    java -cp "tests;json.jar;$env:ANDROID_SDK_ROOT\platforms\android-35\android.jar" eu.kanade.tachiyomi.extension.all.mangafireplus.NamesTest

**Validação**

Passaram 13 verificações locais e 22 buscas em oito obras dentro do processo do Dantotsu. As variantes em inglês, japonês e romaji retornaram o mesmo identificador por obra em PT-BR.

Também foram abertas fichas e páginas no leitor. Uma rodada adicional conferiu o download de 254 imagens, com decodificação Android, em capítulos do começo, meio e fim de One Piece, Frieren e Demon Slayer. Foram os capítulos 1/601/1201, 1/74/147 e 1/103/205, respectivamente. O extra 205.5 de Demon Slayer não foi aprovado por timeout e HTTP 522. Há capítulos ausentes na resposta PT-BR da fonte. Isso descreve a verificação realizada, sem garantir disponibilidade futura.

Download offline e recuperação de CAPTCHA não foram testados nesta publicação. A leitura foi validada em PT-BR e inglês. Os outros idiomas estão registrados, mas sem a mesma cobertura. A fonte depende da disponibilidade e das mudanças do MangaFire.

O assinador de requisições e a estrutura da API derivam da extensão pública MangaFire do Keiyoushi. Consulte LICENSE e NOTICE.txt para Apache 2.0 e a atribuição.

O nome de versão do APK é V1. A versão da API de extensão é declarada explicitamente no manifesto, como 14 para anime ou 1.4 para mangá, mantendo os códigos de atualização anteriores. Essa declaração foi conferida no carregador do Dantotsu 3.2.2. Outros clientes que dependam exclusivamente do prefixo numérico do nome de versão podem precisar de adaptação.

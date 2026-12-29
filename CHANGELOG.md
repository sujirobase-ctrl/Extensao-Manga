# MangaFire_V4 (1.4.5)

- Adiciona a fonte Español (Latinoamérica) (`es-la`): agora são os 7 idiomas do site (en, fr, es, es-la, pt, pt-br, ja).
- Capítulos passam a usar `language=all` por padrão ("Todos os idiomas"), exibindo todas as traduções disponíveis da obra, como o filtro "All languages" do site.
- O campo Scanlator recebe o idioma do capítulo (`PT-BR`, `PT`, `EN`, `ES`, `ES-LA`, `FR`, `JA`), permitindo filtrar por idioma no seletor de Scanlator do cliente.
- Nova preferência **Idioma dos capítulos** nas configurações da fonte: Todos os idiomas (padrão), cada idioma individual ou "Seguir idioma da fonte".
- `versionName` 1.4.5 e `versionCode` 5; usa a mesma chave da V2/V3 (atualização direta).
- Assets publicados: `MangaFire_V4.apk` e `MangaFire_V4-source.zip` (padrão `MangaFire_VX`).
- Validado em Dartotsu 1.2.2 (418 capítulos em 5 idiomas na obra de teste; filtro para 84 capítulos PT-BR pelas configurações; leitura PT-BR com 38 páginas) e Dantotsu 3.2.2 (418 capítulos salvos e filtro de Scanlator por idioma).

# MangaFire_V3 (1.4.4, Outdated)

- Corrigia o `versionName` para `1.4.4` e o `versionCode` para 4, permitindo o carregamento no Dartotsu.
- Corrigia a obtenção de contexto em `Vrf` fora do Dantotsu (`ActivityThread.currentApplication()` e contexto da tela de configurações); antes as chaves expiravam e a API retornava 403 `key_retired`.
- Tratava respostas 403 com mensagens específicas e invalidava o cache de chaves em `key_retired`.
- Mantinha API v2, assinatura `vrf`, AES-256-GCM + DEFLATE, busca automática via AniList e capítulos paginados.

# MangaFire_V2 (Outdated)

Versão anterior da MangaFire Plus, com suporte à API v2 do MangaFire.

- Migração das rotas antigas (`/api/titles` etc., que passaram a responder 404) para `/api/v2`.
- Assinatura das requisições com o parâmetro `vrf` (token em base36 por janela de 600 s + HMAC-SHA256 truncado).
- Descriptografia das respostas com `x-enc: 1` (AES-256-GCM + DEFLATE cru).
- Atualização dos formatos de resposta de busca, ficha, capítulos e páginas.
- Renovação automática das chaves quando o build do site muda, via WebView oculto executando o polyfill do próprio site, com cache nas preferências do app e fallback embutido.
- `versionCode` 3 e `versionName` V2; assinada com chave diferente da V1.

# MangaFire_V1 (Outdated)

Versão antiga, incompatível com a API atual do MangaFire. Mantida apenas para histórico.

Primeira publicação do projeto no GitHub. Base funcional MangaFire Plus 1.4.2, com busca automática por nomes em inglês, japonês e romaji, capítulos paginados e leitura no Dantotsu. `versionCode` 2 e `versionName` V1.

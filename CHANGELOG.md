# MangaFire_V3 (1.4.4)

- Corrige o `versionName` para `1.4.4` e incrementa o `versionCode` para 4; o prefixo `1.4` é aceito pelo Dartotsu e o build usa a versão do manifesto no nome dos APKs.
- Corrige a obtenção de contexto em `Vrf`: além do `ani.dantotsu.App` (Dantotsu), usa `ActivityThread.currentApplication()` e o contexto da tela de configurações. Fora do Dantotsu, as chaves embutidas expiravam sem renovação e a API retornava 403 `key_retired`.
- Trata respostas 403 (`key_retired`, `captcha_required`, desafio Cloudflare e HTML) com mensagens específicas e invalida o cache de chaves em `key_retired`.
- Mantém API v2, assinatura `vrf`, AES-256-GCM + DEFLATE, busca automática via AniList e capítulos paginados.
- Assinada com a mesma chave da V2 (atualização direta para quem já tem a V2).
- Validada em Dartotsu 1.2.2 (Populares, busca, ficha, 1203 capítulos e leitura com 52 páginas) e Dantotsu 3.2.2 (capítulos PT-BR e leitor) em Android 12 (API 32).
- Assets publicados: `MangaFire_V3.apk` e `MangaFire_V3-source.zip` (padrão `MangaFire_VX`).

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

# V2

Versão atual da MangaFire Plus, com suporte à API v2 do MangaFire.

- Migração das rotas antigas (`/api/titles` etc., que passaram a responder 404) para `/api/v2`.
- Assinatura das requisições com o parâmetro `vrf` (token em base36 por janela de 600 s + HMAC-SHA256 truncado).
- Descriptografia das respostas com `x-enc: 1` (AES-256-GCM + DEFLATE cru).
- Atualização dos formatos de resposta de busca, ficha, capítulos e páginas.
- Renovação automática das chaves quando o build do site muda, via WebView oculto executando o polyfill do próprio site, com cache nas preferências do app e fallback embutido.
- Ajuste dos stubs de compilação (`Response.header`, `ResponseBody.bytes`).
- `versionCode` 3 e `versionName` V2.

A V2 está assinada com uma chave diferente da V1. Quem tem a V1 instalada precisa desinstalá-la antes de instalar a V2.

# V1 (Outdated)

Versão antiga, incompatível com a API atual do MangaFire. Mantida apenas para histórico.

Primeira publicação do projeto no GitHub. Base funcional MangaFire Plus 1.4.2, com busca automática por nomes em inglês, japonês e romaji, capítulos paginados e leitura no Dantotsu. `versionCode` 2 e `versionName` V1.

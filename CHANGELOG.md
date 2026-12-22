# V1

Primeira publicação do projeto no GitHub.

Base funcional MangaFire Plus 1.4.2. Inclui busca automática por nomes em inglês, japonês e romaji, capítulos paginados e leitura no Dantotsu.

O APK apresenta versão V1, mantém o código interno de atualização anterior e declara a API da extensão no manifesto. O código e os dados de execução são idênticos aos da base funcional testada. O carregamento da versão V1 foi conferido no Dantotsu 3.2.2.

A publicação exclui credenciais, sessões, chaves privadas, capturas e registros privados. Os scripts de build passaram a receber caminhos por argumentos e a senha de assinatura pelo ambiente.

## Correção pós-V1: API v2

- Migração das rotas antigas (`/api/titles` etc., que passaram a responder 404) para `/api/v2`.
- Assinatura das requisições com o parâmetro `vrf` (token em base36 por janela de 600 s + HMAC-SHA256 truncado).
- Descriptografia das respostas com `x-enc: 1` (AES-256-GCM + DEFLATE cru).
- Atualização dos formatos de resposta de busca, ficha, capítulos e páginas.
- Renovação automática das chaves quando o build do site muda, via WebView oculto executando o polyfill do próprio site, com cache nas preferências do app e fallback embutido.
- Ajuste dos stubs de compilação (`Response.header`, `ResponseBody.bytes`).

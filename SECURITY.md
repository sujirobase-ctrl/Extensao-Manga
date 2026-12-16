# Segurança e privacidade

O código e o APK desta publicação foram revisados antes do envio. Não foram incluídos credenciais de teste, tokens pessoais, cookies, sessões, chaves privadas de assinatura, dumps de dados do aplicativo ou capturas de contas.

As chaves de assinatura ficam fora do Git. O build usa APK_STORE_PASSWORD no ambiente quando a assinatura é solicitada. Nenhuma senha é definida no projeto. Os arquivos gerados e configurações locais são ignorados por .gitignore. O certificado público da assinatura do APK não é a chave privada.

A revisão incluiu Gitleaks 8.30.1 nos arquivos preparados e inspeção das strings DEX dos APKs. Nenhum segredo pessoal foi identificado. Isso não substitui uma auditoria completa do aplicativo.

Relate problemas com descrição do comportamento e versão, sem publicar credenciais, tokens, cookies ou dados de conta.

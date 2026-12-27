# Política de Privacidade — PlateMargin

**Data de vigência:** 27 de dezembro de 2026  
**Desenvolvedor:** Northfield Software LTD (Maani Singh)  
**Endereço:** 89 Queens Head Road, Birmingham, Reino Unido  
**E-mail de contato:** maanindersinghsidhu@gmail.com  
**Telefone:** +447821354276

## 1. Armazenamento Local Offline-First
O PlateMargin armazena seus ingredientes de fornecedores, sub-receitas, pratos do cardápio e preferências localmente no dispositivo usando Android Room e DataStore. Nenhuma conta é necessária para usar os recursos principais de custos, cálculo de rendimento ou exportação CSV.

## 2. Sincronização na Nuvem e Login com Google (Opcional)
Se você optar por entrar com o Google nas configurações do Estúdio para backup Pro na nuvem, seu endereço de e-mail e ID de usuário do Firebase serão usados exclusivamente para autenticar sua sessão isolada por locatário e armazenar seu catálogo no Cloud Firestore (`fleet-02-maani` / banco de dados `plate-margin`) em `/users/{uid}/`.

## 3. Leitor de Notas Gemini 2.5 Flash (Pro)
Quando você envia explicitamente a foto de uma nota fiscal ou texto de itens para a ferramenta Pro de OCR, o conteúdo é enviado ao Firebase AI Logic (`gemini-2.5-flash`) apenas para extrair tamanhos de embalagem e preços dos ingredientes. O PlateMargin não acessa sua câmera ou galeria em segundo plano e solicita zero permissões perigosas (usando o Seletor de Fotos sem permissões do Android).

## 4. Faturamento do Google Play
Assinaturas no aplicativo e desbloqueios vitalícios são processados com segurança pelo Google Play Billing. A Northfield Software LTD nunca recebe nem armazena os dados do seu cartão de pagamento.

## 5. Exclusão de Dados e Suporte
Você pode excluir registros locais a qualquer momento dentro do aplicativo ou solicitar a exclusão de dados na nuvem enviando um e-mail para `maanindersinghsidhu@gmail.com`.

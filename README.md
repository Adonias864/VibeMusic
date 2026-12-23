# VibeMusic 1.0.0
Player offline Android 8+. UI HTML local, atualizável do repositório público, e serviço nativo Java.
## Publicação 
1. Use o repositório público Adonias864/VibeMusic. Ative Pages em Settings > Pages, branch main, pasta /docs.
2. Gere uma chave privada de assinatura: `keytool -genkeypair -keystore vibe.jks -alias vibe -keyalg RSA -keysize 2048 -validity 10000`. Guarde a chave e senhas fora do Git.
3. Configure os secrets de Actions: VIBE_KEYSTORE_BASE64 (arquivo JKS em base64), VIBE_STORE_PASSWORD, VIBE_KEY_ALIAS, VIBE_KEY_PASSWORD. Use a mesma chave em todas as versões.
4. Crie a tag v1.0.0. A action compila e publica VibeMusic.apk. A página aponta automaticamente para o último release.
## Atualizações
Interface: edite docs/interface.html e incremente uiVersion em docs/update.json. O app verifica o GitHub ao iniciar e mantém a última interface em cache; sem internet funciona offline. Alterações nativas: aumente versionCode/versionName em app/build.gradle e docs/update.json, compile e publique nova tag. O app avisa e abre o release para a instalação Android sobre a versão atual.
## Build local
JDK 17, SDK Android 35 e Gradle 8.9: gradle :app:assembleDebug. APK de debug não substitui versões assinadas com outra chave.
## Validação
Antes de publicar, teste em Android físico: biblioteca/permissões, formatos de áudio locais, reprodução com tela bloqueada, foco de áudio, playlists, temporizador, equalizador (dependente do aparelho), temas, atualização offline e instalação por cima da versão anterior. Não foram executados testes Android nesta sessão.

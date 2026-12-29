# MEDIA STUDIO

Aplicativo Android nativo em Kotlin + Jetpack Compose. Projeto em desenvolvimento.

## Implementado nesta versão
- Dashboard e navegação inicial.
- Photo Lab: seleção de imagem pelo seletor do Android, prévia, brilho, contraste, saturação, temperatura, matiz, comparação com o original, redefinição e exportação JPEG em Pictures/MediaStudio.
- A exportação cria um novo arquivo e não sobrescreve a imagem original.

## Ainda em desenvolvimento
Video Lab, Audio Lab, Media Tools, Meus Projetos, Smart Engine e aprimoramento por IA. As telas desses módulos ainda não são ferramentas funcionais.

## Requisitos e build
- Android Studio, JDK 17 e Android SDK 35.
- Abra esta pasta no Android Studio e execute `assembleDebug`.
- APK: `app/build/outputs/apk/debug/app-debug.apk`.

Sem API paga, conta ou servidor obrigatório. Processamento de foto atual é local.


## Build status
A compilação automatizada é executada pelo GitHub Actions a cada atualização do módulo Android.

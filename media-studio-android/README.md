# MEDIA STUDIO for Android

Aplicativo Android nativo em Kotlin + Jetpack Compose, desenvolvido do zero.

O código-fonte completo do protótipo está sendo estruturado em um projeto Android independente. O app é offline-first e não exige conta nem APIs pagas.

## Módulos já prototipados
- Photo Lab: seleção por Android Photo Picker, prévia, comparação original/editada, ajustes de exposição, contraste, saturação e temperatura, exportação como novo JPEG.
- Video Lab: reprodução Media3, busca, saltos de 10 segundos, velocidade e volume.
- Audio Lab: reprodução, equalizador de cinco bandas e efeitos de graves/virtualização estéreo quando suportados pelo aparelho.
- Media Tools: compressão JPEG e redimensionamento.
- Meus Projetos: lista de exportações do app.
- Smart Engine: leitura de hardware, memória, taxa de atualização e estado térmico.

## Limitações atuais
Ainda não estão integrados modelos de IA, super-resolução, restauração de foco, exportação de edição de vídeo, separação de áudio ou banco persistente de projetos. Os efeitos de áudio usam APIs do Android e não representam Dolby Atmos/DTS:X certificados. O protótipo precisa passar por build e testes em dispositivos antes de ser considerado instalável.

## Build
Requisitos: JDK 17, Android SDK 35 e Gradle 8.9.

```bash
gradle assembleDebug
```

O projeto completo local usa Kotlin, Jetpack Compose, AndroidX Media3 e Android Photo Picker.
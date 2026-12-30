# MEDIA STUDIO

Aplicativo Android nativo em Kotlin + Jetpack Compose. Projeto em desenvolvimento ativo.

## Funcionalidades implementadas no código

### Photo Lab
- Importação de imagens pelo seletor oficial do Android.
- Ajustes locais de brilho, contraste, saturação, temperatura e matiz.
- Comparação entre original e edição.
- Exportação JPEG em `Pictures/MediaStudio`, sem sobrescrever o original.
- Salvamento de projetos de foto no armazenamento privado do app e reabertura para continuar a edição.
- AI Photo Enhance com Real-ESRGAN General x4v3 via ONNX Runtime. O primeiro uso baixa o modelo; depois o processamento pode ocorrer offline. A inferência é dividida em blocos para reduzir o pico de memória e a saída fica limitada a 4096 px no maior lado.

### Video Lab
- Reprodução local com Media3/ExoPlayer.
- Corte por ponto inicial e final, com marcação pela posição atual.
- Exportação MP4 em `Movies/MediaStudio`.
- Ajustes de brilho, contraste e saturação durante a exportação.
- Opção para remover o áudio original.
- Exportação cria um novo arquivo e mantém o original.

### Audio Lab
- Seleção e reprodução de áudio local com busca na faixa.
- Perfis Cinema, Música, Voz e Imersivo.
- Graves, equalização e espacialização virtual com efeitos nativos Android, quando disponibilizados pelo dispositivo.
- A espacialização não é certificação Dolby/DTS nem cria canais reais adicionais.

### Media Tools
- Conversão de imagem para JPEG, PNG ou WEBP.
- Redimensionamento e qualidade de exportação.
- Conversão de vídeo para MP4.
- Extração da faixa de áudio de um vídeo para M4A.
- Arquivos resultantes são salvos em pastas do MEDIA STUDIO e os originais são preservados.

### Meus Projetos
- Lista de projetos de foto salvos localmente.
- Reabertura de uma edição para continuar trabalhando.
- Histórico simples das exportações recentes (imagens, vídeos e áudio).

### Smart Engine
- Leitura informativa do SoC, arquitetura, núcleos lógicos, memória RAM, atualização da tela e estado térmico.
- Classificação heurística do aparelho em Ultra, Premium, Standard ou Lite.
- O tamanho dos blocos de IA de foto é ajustado conforme a memória disponível.

## Ainda pendente
- AI Video Enhance temporal. Não foi ativada porque processar quadros isolados pode gerar cintilação e não garante sincronização, áudio ou estabilidade térmica.
- Edição de vídeo em linha do tempo com múltiplos clipes, divisão, junção, texto e trilhas.
- DSP imersivo próprio mais avançado, para além dos efeitos disponibilizados pelo Android.
- Mais conversores e ferramentas de mídia.
- Projetos de vídeo/áudio e histórico avançado.
- Adaptação dinâmica completa de carga durante a renderização.
- Testes em aparelhos físicos, consumo térmico prolongado, compatibilidade por codec e polimento final.

## Requisitos e build
- Android Studio, JDK 17 e Android SDK 35.
- Abra esta pasta no Android Studio e execute `assembleDebug`.
- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- O workflow GitHub Actions gera um APK debug a cada atualização do módulo.

Sem API paga, conta ou servidor obrigatório. O modelo de IA precisa ser baixado na primeira utilização e depois fica no armazenamento privado do aplicativo.

Consulte `THIRD_PARTY_NOTICES.md` para os avisos de licenças do modelo de IA e do ONNX Runtime.

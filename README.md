# Otimizador Android (v8)

v8: correção da leitura do FPS (ignora camadas de fundo, lê 3 colunas de horários) e contador afastado da borda curva da tela. O diagnóstico agora mostra as camadas e uma amostra do dumpsys.

Novidades da v7: contador de FPS com barra preta no canto inferior esquerdo e botões para abrir o Free Fire / Free Fire MAX pelo app.

Novidade da v6: função **Mostrar FPS** (contador no canto inferior esquerdo, atualiza a cada 1 s). Correção da v5: minSdk 24 (exigido pelo Shizuku 13.1.5).

Novidades da v4: a função **Desempenho iOS 16 Pro Max** agora usa o script completo e cada linha tem desfazer. Banner "MODO TURBO" e ícone do app vieram da v2.

App nativo em Kotlin que aplica, pelo Shizuku, ajustes do sistema para deixar o celular mais liso em jogos (Free Fire), sem delay de tela e com menos gasto de bateria. Usa a mesma estrutura, layout e conexão com o Shizuku do Proxy Android v3.

## Funções
Cada função tem um interruptor que aplica na hora, e há dois botões: **ATIVAR COMBO (TUDO)** e **DESATIVAR TUDO (RESTAURAR)**.

1. **Desempenho para jogos**: animações em 0, renderizador `skiagl`, modo Desempenho do Free Fire (normal e MAX, se instalados) e limpeza de apps em segundo plano.
2. **Zero delay**: cursor rápido (`pointer_speed 5`), toque longo e multi-toque em 250 ms.
3. **Economia de bateria**: desliga busca de Wi-Fi/Bluetooth em segundo plano, liga bateria adaptável e tira o Google Play Services da lista de exceção do modo soneca.

Ao ativar, o app guarda os valores originais do aparelho. Ao desativar, devolve esses valores. Se não houver original guardado, usa os padrões: animações 1, cursor 3, toque longo 400 ms, multi-toque 300 ms.

4. **Desempenho iOS 16 Pro Max**: script completo do usuário (props de FPS/GPU/toque, nome e chip do "iPhone 16 Pro Max", `memory-factor`, `thermalservice`, modo desempenho fixo) mais tela em 120 Hz. Ao desativar, apaga as chaves criadas e reverte os comandos. Importante: isso NÃO dá root nem muda o modelo real do sistema; as propriedades `ro.*` são somente leitura sem root.

5. **Mostrar FPS**: overlay no canto inferior esquerdo com o FPS do Free Fire (normal ou MAX), lido pelo Shizuku via `dumpsys SurfaceFlinger --latency`. Precisa da permissão "Exibir sobre outros apps". Fica fora do combo.

## Gerar APK pelo GitHub
1. Envie o conteúdo desta pasta para um repositório GitHub.
2. Abra a aba **Actions** e execute **Build APK** (ou espere o build automático ao enviar para `main`).
3. Baixe o artefato **Otimizador-debug**.

## Requisitos
Shizuku rodando e autorizado (página **Conectar** do app). No Xiaomi/HyperOS, ative também **Depuração USB (configurações de segurança)** nas Opções do desenvolvedor, senão o `settings put` é bloqueado.

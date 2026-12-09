# Retomada — sessões prolongadas e cristais de XP

Incremento de **25/11/2026**, depois do registro do contexto inicial das partidas
([entrega anterior](RETOMADA_CONTEXTO_DAS_PARTIDAS.md), 631 testes aprovados,
OpenGL e Windows). Preservar todas as alterações não commitadas; não usar
reset/checkout/clean nem descartar arquivos de outras entregas.

## Objetivo

Verificar estabilidade em sessões prolongadas e corrigir o acúmulo contínuo
de cristais nos mesmos pontos durante farming sem coleta. Agrupar cristais
próximos preservando a XP base total, as regras de atração/coleta e a coleta
automática ao sair da sala. Criar um ensaio sustentado separado dos smokes rápidos.
Logs de falhas/tela de diagnóstico ficam para outro incremento.

## Marcos

| Marco | Entrega | Estado |
| --- | --- | --- |
| E0 | Auditar acumuladores e definir o incremento | Concluído |
| E1 | Compactação espacial, integração e testes de conservação | Concluído |
| E2 | Smoke rápido e ensaio sustentado com métricas observacionais | Concluído |
| E3 | Verificar regras, OpenGL, recursos e documentos | Concluído |
| E4 | Pacote Windows, diagnóstico e hashes | Concluído |

## Contratos

- `XpOrbCompaction` é uma instância por GameScreen, sobre a mesma lista `orbs`.
  `compact(list, playerCenterX, playerCenterY, attractionRadius)` retorna quantos
  cristais visuais foram agrupados. Não concede XP nem muda o relógio/RNG.
- Ativar somente acima de 256 cristais. Células de 8×8 em coordenadas do mundo,
  usando o centro do cristal (x+3,y+3), inclusive em coordenadas negativas.
- Agrupar só os que estão além do raio de atração atual mais a diagonal da
  célula (~11,32 unidades). Os cristais atraídos/coletáveis permanecem individuais.
- Manter a primeira posição e somar XP inteira de cristais na mesma célula.
  Uma soma que exceda Integer.MAX_VALUE mantém outro cristal, sem saturação/perda.
  Não é um limite global rígido de entidades: reduz repetição nos mesmos pontos.
- Não compactar coordenadas inválidas/fora do intervalo da chave. Não reter
  referências a entidades no índice após a operação. Texturas continuam emprestadas.
- Integrar depois da atração/coleta/remoção por distância no update ativo.
  Pausa, menus e escolha de dádivas congelam esse trabalho. Os 900 de remoção
  por distância e a coleta integral na saída conservam as regras anteriores.
- A XP do grupo recebe Atena ao ser coletada, como a XP individual. Preservar
  toda a fila de escolhas quando a coleta causar vários níveis.
- Ensaio sustentado `:lwjgl3:stabilitySmoke` usa progresso em memória e carga
  artificial explícita: 600 s simulados em passos até .05, sem fingir partida
  humana. Registrar passos/renders/contagens/custo das chamadas/heap Java.
- Recursos gráficos são comparados no mesmo ponto após aquecimento e descarte;
  não interpretar heap como VRAM ou custo de chamada como FPS/GPU/homologação.

## Trabalho e próxima ação

**Incremento concluído.** Modelo, integração GameScreen, diagnóstico nativo e
documentos implementados. Não há implementação técnica pendente neste lote.
Há 10 testes novos de conservação/grade/proteção/overflow. O índice usa LongMap,
é limpo em finally, e os cristais conservados mantêm ordem/posição/textura.

`core:test` passou com **641 testes, zero falhas/erros/ignorados**; desktop
compilado. Revisão de invariantes encerrada sem regressão no fluxo produtivo.
O smoke rápido passou com `XP_COMPACTION_SMOKE_OK` e `XP_COMPACTION_ONLY_OK`
em `build/xp-stability-quick-validation.log`. O conjunto gráfico completo está
aprovado em `build/xp-stability-full-gl-validation.log`, com `DEMO_SMOKE_OK`.

StabilitySmoke passou com `STABILITY_SMOKE_OK`: **600 s simulados**, 12.002
updates reais, 302 desenhos explícitos, 20 renders de escolha e dez ciclos
arena/chefe/prévia/abertura/menu. Pico amostrado: 160 inimigos, 285 cristais
e 770 tiles. Cada retorno ao menu ficou em 15 texturas/4 shaders gerenciados,
e o descarte da fixture retornou à referência externa. Perfis/settings em memória.
Artefatos: `build/stability/samples.csv` e `build/stability/README.md`.

O primeiro ensaio falhou porque o controle artificial mantinha o ataque
pressionado ao escolher dádivas. A proteção do jogo funcionou; o teste agora
solta o ataque durante as escolhas e o restaura ao voltar. Não houve mudança
de produção nesse ajuste. Log inicial preservado em
`build/xp-stability-sustained-first-attempt.log`.

ZIP gerado e diagnóstico nativo aprovado com `WINDOWS_PACKAGE_OK`, exigindo
`PACKAGED_XP_COMPACTION_SMOKE_OK`. JAR/LEIA-ME e as classes XpOrbCompaction/
OrbeXP dentro do JAR coincidem com os arquivos atuais, por SHA-256.

Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.421.578 bytes**, SHA-256:
`6d60e52c4699ecf7e026a1696d54322d3a453c761cbd8dd010a687849b181c6e`.

Próxima ação: partidas completas do autor (a versão anterior ainda não havia
sido testada), observação do acúmulo/coleta de XP e verificação prolongada em
Windows real. Continuar a revisão humana do Submundo antes de ampliar regiões.
Logs de falhas e diagnóstico local permanecem possíveis próximos incrementos.

## Logs e resultados aprovados

- `build/xp-stability-core-validation.log`
- `build/xp-stability-quick-validation.log`
- `build/xp-stability-sustained-validation.log`
- `build/xp-stability-full-gl-validation.log`
- `build/xp-stability-final-validation.log`
- `build/xp-stability-native-validation.log`
- `build/xp-stability-package-hashes.log`
- Artefatos do ensaio em `build/stability/`.

Comandos executados, para repetir somente após novas mudanças ou falhas:

```powershell
.\gradlew.bat :core:test :lwjgl3:compileJava --console=plain *> build\xp-stability-core-validation.log
.\gradlew.bat :lwjgl3:xpCompactionSmoke --console=plain *> build\xp-stability-quick-validation.log
.\gradlew.bat :lwjgl3:smokeTest --console=plain *> build\xp-stability-full-gl-validation.log
.\gradlew.bat :lwjgl3:stabilitySmoke --console=plain *> build\xp-stability-sustained-validation.log
.\gradlew.bat :lwjgl3:packageWinX64 --console=plain *> build\xp-stability-final-validation.log
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\verify_windows_package.ps1 *> build\xp-stability-native-validation.log
```

Não iniciar builds simultâneos. O ZIP acima contém a compactação. Futuras
alterações de código/assets/instruções exigem novo pacote/verificação. Não
chamar o Submundo/M7 de concluído pelo ensaio: partidas e outros hardwares
seguem necessários.

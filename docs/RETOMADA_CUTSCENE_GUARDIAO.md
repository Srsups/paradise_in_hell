# Retomada — cutscene do Guardião

Atualizado em **20/11/2026**. Este é o registro de continuidade da implementação
autorizada pelo autor. Em caso de interrupção, ler este arquivo antes de editar.

## Objetivo e limites

Implementar uma cena curta na própria sala do Guardião: cruzar um gatilho,
encenação com sprites/câmera/falas, gesto e objeto acionados por eventos,
pulo protegido, retomada por checkpoint e liberação segura do combate.
A abertura `opening-v1` é preservada. Perspectiva 3D e dublagem não fazem parte
deste protótipo. Usar eventos explícitos de conclusão, com fallback de tempo
declarado para voz ausente e proteção contra callbacks de cenas antigas.

## Ponto de partida

- Projeto Java 21/libGDX 1.13.1; raiz `C:\Users\Usuario\Documents\paradise_in_hell`.
- Base anterior: presságios/rotas, 572 testes de lógica, OpenGL e Windows aprovados.
- Existem alterações NÃO COMMITADAS dos lotes de fornecimento/presságios.
  Preservar todas: não executar reset/checkout/clean nem descartar arquivos.
- `BossRoomScreen` atual inicia o combate imediatamente; `Main.setScreen` descarta
  a tela anterior. A cena será um modo da mesma tela, mantendo o mundo vivo.
- Direção e critérios: `docs/CUTSCENES_E_ABERTURA.md`.

## Marcos de implementação

| Marco | Entrega | Estado |
| --- | --- | --- |
| C0 | Mapear integração e registrar plano/estado de retomada | Concluído |
| C1 | Gatilho espacial e diretor/script por eventos, com testes puros | Concluído; testes passaram |
| C2 | Estado da cena por tentativa e checkpoints retrocompatíveis | Concluído; testes passaram |
| C3 | Encenação na arena, diálogo, câmera, objeto, pulo e devolução de controle | OpenGL completo aprovado |
| C4 | Testes completos, inspeção gráfica, pacote Windows e documentação | Concluído; Windows nativo aprovado |

Concluir um marco significa salvar os arquivos e atualizar este registro;
não significa aprovar o equilíbrio/artes ou publicar/commitar o projeto.

## Procedimento de retomada

1. Ler esta página e conferir `git status --short`; preservar o trabalho existente.
2. Ler o último estado abaixo e os resultados dos logs. Não assumir aprovação
   de uma verificação que não tenha resultado registrado.
3. Verificar processos Gradle em andamento antes de iniciar outro build.
   Se uma sessão de ferramenta se perder, consultar o log durável correspondente.
4. Continuar pelo primeiro marco pendente. Validar alterações novas e registrar
   falhas/correções e a próxima ação antes de interromper.

## Estado final e próxima ação

**C0–C4 concluídos em 20/11/2026.** Os 596 testes de lógica, a integração OpenGL
completa, o teste gráfico isolado e a execução nativa Windows passaram.
O ZIP tem 61.105.306 bytes; JAR e LEIA-ME internos têm os mesmos hashes dos
arquivos finais. `WINDOWS_PACKAGE_OK` inclui o novo diagnóstico da cutscene.

O incremento está entregue. A próxima ação é revisar o piloto em uma nova
tentativa (checkpoints anteriores permanecem LEGACY), colher o parecer sobre
ritmo/poses/diálogo e definir outro incremento. Não refazer etapas aprovadas
sem nova alteração ou falha. Não há agente ou build pendente desta entrega.

Logs duráveis usados:

- `build/guardian-scene-core-validation.log`: primeira rodada de lógica.
- `build/guardian-scene-gl-validation.log`: core novamente e OpenGL completo.
- `build/guardian-scene-gl-package-validation.log`: cena isolada e ZIP final.
- `build/guardian-scene-native-validation.log`: verificador Windows aprovado.

Comando rápido para retomar somente a verificação da cena:

```powershell
.\gradlew.bat :lwjgl3:guardianSceneSmoke --console=plain
```

## Histórico técnico e decisões

**C0 concluído:** a cena permanece na mesma BossRoomScreen. Usar diretamente
`ProfileService.saveCheckpoint(..., ROOM_START)` na conclusão, conservando a
tela em caso de falha. Não usar `Main.reachSafePoint`, que troca e descarta telas.

**C1 em implementação:** arquivos novos SceneTrigger/CutsceneScript/
CutsceneDirector/GuardianIntro, por `cutscene_core`. Diretor puro possui estados
dos atores/câmera/prop, DialoguePlayback e filas de eventos/som. Identidade da
execução filtra callbacks atrasados; confirmação e fim da voz são distintos.

**C2 produção escrita:** RunSceneState e campo opcional guardianIntroState no
checkpoint, por `scene_persistence`. PENDING/COMPLETED/SKIPPED/LEGACY por tentativa;
legado sem campo fica LEGACY e não recebe uma cena nova ao retomar.

**C3 em implementação:** SceneApproach permite posicionar/dash na entrada sem
avançar PlayerState ou run. PlayerState.stopDirectedMotion encerra somente
dash/guard ativos; cooldowns, estamina e bônus não são recarregados.
DialoguePanel recebeu overload com retrato/recorte emprestado. Próxima ação:
integrar o diretor em BossRoomScreen e montar a apresentação/input da cena.

**C1/C2 fontes prontas:** 13 testes do diretor/gatilho e oito de persistência
preparados. C3 está integrado em BossRoomScreen com SceneMode explícito,
GuardianSceneUi, entrada sem relógios de combate e confirmação de pulo.
Há três testes adicionais de aproximação/dash/encerramento de movimento.

**Primeira validação:** `core:test` passou em **596 testes, zero falhas/erros/
ignorados**. Log: `build/guardian-scene-core-validation.log`.
Depois desse teste, o gatilho foi ampliado para toda a largura caminhável
(evitar contorná-lo pela lateral); reexecutar o core antes da entrega final.

Fixtures antigas de combate em DemoSmokeTest agora declaram LEGACY antes da
entrada no chefe. O teste novo GuardianSceneSmoke continua usando PENDING e
profile/checkpoints reais em memória. Ele foi integrado ao conjunto OpenGL.

Próxima ação: concluir GuardianSceneSmoke, executar core e OpenGL, corrigir
falhas com registro aqui, inspecionar capturas e então gerar/verificar Windows.
O pacote anterior ainda não contém esta entrega.

**Primeiro OpenGL:** interrompido em uma fixture antiga do Necromante que
esperava encerrar o combate sem passar pela nova introdução. Essa fixture
agora declara LEGACY antes de entrar no chefe, como as demais verificações
isoladas de combate. Não enfraquecer os testes do novo GuardianSceneSmoke.

Também foram alinhados pausa do diretor e bloqueios de confirmação: o texto
de continuar consulta `canAccept()` (proteção de 1,5 s da fala), Espaço retoma
a pausa da aproximação, e callbacks de uma tela descartada são cancelados.
Próxima execução: core + OpenGL completos, log `guardian-scene-gl-validation.log`.

**Segundo OpenGL:** chegou à cutscene, confirmou congelamento/overlays e gerou
a captura de diálogo. O driver do teste tentou retomar a pausa antes de expirar
o guard de 0,2 s: uma chamada `render(.5)` é limitada a `.05` pela arena.
GuardianSceneSmoke foi corrigido para esperar vários frames e verificar
explicitamente `paused == false` após retomar. Reexecutar o conjunto.
O retrato emprestado do Guardião agora recorta cabeça/tronco da própria folha,
sem adicionar textura ou alterar a hitbox da arena.

**Terceiro OpenGL aprovado:** `GUARDIAN_SCENE_SMOKE_OK` e `DEMO_SMOKE_OK` no
log completo; 596 testes de lógica passaram novamente. As quatro capturas
foram inspecionadas. O objeto cenográfico foi ajustado para usar o próprio
sprite de coluna de pedra, em vez do efeito de aviso das pedras.

Foi criado `:lwjgl3:guardianSceneSmoke` (mesmo teste da cena, isolado), para
retomar ajustes sem repetir todo o conjunto. A próxima execução deve validar
esse último ajuste visual e gerar o ZIP. O diagnóstico nativo agora exige
`PACKAGED_GUARDIAN_SCENE_SMOKE_OK`, com conversa desenhada e devolução protegida.
As instruções `docs/DEMO_WINDOWS.txt` já foram atualizadas para empacotar.

**Teste isolado e ZIP concluídos:** `:lwjgl3:guardianSceneSmoke` passou com
`GUARDIAN_SCENE_ONLY_OK`; a captura do objeto final foi inspecionada. O ZIP
Windows foi gerado, com 61.105.306 bytes. Falta executar o verificador nativo
e comparar os hashes do JAR/LEIA-ME empacotados. Não repetir os testes anteriores
se não houver nova mudança, falha ou dúvida concreta.

## Reprodução das verificações e artefatos

As verificações acima foram executadas. Comandos para alterações futuras:

```powershell
.\gradlew.bat :core:test --console=plain *> build\guardian-scene-core-validation.log
.\gradlew.bat :lwjgl3:smokeTest :lwjgl3:packageWinX64 --console=plain *> build\guardian-scene-gl-package-validation.log
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\verify_windows_package.ps1 *> build\guardian-scene-native-validation.log
```

Os comandos precisam de acesso ao cache Gradle/execução gráfica, conforme as
permissões já usadas no projeto. Não executar simultaneamente builds sobre
os mesmos diretórios. Saves dos diagnósticos devem ficar em memória.

Pacote esperado: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`.
O ZIP final desta entrega foi gerado e verificado. Uma alteração posterior de
código/assets/instruções exigirá nova geração antes de apresentá-lo como atualizado.

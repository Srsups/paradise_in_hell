# Retomada — foco da janela e retomada protegida

Incremento de **29/11/2026**, após a ficha do personagem (710 testes, OpenGL e
pacote Windows aprovados). Preservar todas as alterações anteriores não commitadas;
não executar reset, checkout, clean ou commits.

## Objetivo

Completar o comportamento ao Alt+Tab/minimizar: suspender globalmente a chamada
ao render da tela, preservar a situação exata e exigir retorno consciente com
inputs liberados. Não alterar combate, economia, saves, arte ou conteúdo.

## Marcos

| Marco | Entrega | Estado |
| --- | --- | --- |
| P0 | Auditar callbacks e política de preservação | Concluído |
| P1 | Modelo de suspensão e testes | Concluído |
| P2 | Painel global, hooks de entrada e ponte desktop | Concluído |
| P3 | Lógica/OpenGL, estados/modais e revisão visual | Concluído |
| P4 | Instruções, pacote Windows e hashes | Concluído |

## Evidência e contratos

- Bytecode local libGDX 1.13.1: pauseWhenMinimized=true e
  pauseWhenLostFocus=false por padrão. Flags disparam pause/resume, mas render
  contínuo ainda pode ocorrer. screen.render(0) também processa entradas.
- Callbacks de foco ocorrem antes da atualização do campo focused do backend.
  Usar os parâmetros/tupla própria (foco, minimizado), sem contador de eventos.
- DesktopFocusListener publica a tupla em Main.windowPresenceChanged. No launcher
  de produção, desligar os dois flags automáticos e usar apenas essa ponte;
  os smokes ocultos não instalam listener nem roubam foco do desktop.
- FocusSuspension é puro: fontes independentes de foco/minimização/lifecycle,
  eventos idempotentes, espera de 0,2 s, liberação dos inputs, confirmação fresca
  por Enter/Esc/clique e nova liberação antes de voltar. Main consome o quadro
  que encerra o gate. Reperder foco reinicia o fluxo.
- Foco nativo não chama screen.pause: isso alteraria beforePause/boons/level-up/
  cutscene. Main.pause/resume legados conservam seu comportamento e são fonte
  de suspensão separada. Gate não chama setScreen nem render/update da tela.
- FocusPauseView tem recursos próprios/viewport e não retém a tela. Interface
  FocusInputScreen.suspendFocusInput só reinicia guardas/arrastos, sem mudar
  pausa, rascunhos, texto, escolha ou progresso.
- Foco gerado dentro de video.busy acumula apenas a última tupla. Uma mudança
  transitória que termina com foco não abre pausa; perda real cancela prévia
  pendente e suspende antes de processar a tela seguinte.
- Diagnóstico reinicia o intervalo e não amostra o painel de suspensão.

## Divisão e próxima ação

- Root: Main/ponte desktop/launcher, runner/Gradle, nativo e docs.
- focus_lifecycle_audit: FocusSuspension e testes puros.
- focus_pause_view: View/interface e hooks em telas/painéis.
- focus_pause_smoke: smoke OpenGL com Main.render real e stores em memória.
- Gradle centralizado no root, sem execuções simultâneas.

Componentes integrados, com 13 testes novos do modelo puro. A revisão local
identificou dois detalhes do backend, já corrigidos antes da validação:
o guard de video.busy precisa anteceder qualquer draw do painel (resize pode
reentrar em render durante apply); created ocorre antes de setVisible, portanto
a amostragem inicial foi adiada com window.postRunnable para não pausar todo
lançamento por uma janela inicialmente oculta. Setters/APIs confirmados no JAR local.

Core e desktop compilado aprovados: **723 testes, zero falhas/erros/ignorados**,
em `build/focus-core-validation.log` e `build/focus-test-totals.json`.

O primeiro smoke avançou pelos estados/modais, mas o caso de áudio tentou usar
checkpointState de campanha para observar uma demo. Corrigido apenas o helper
da fixture para capturar jogador/relógio/contagens da demo pelas APIs permitidas. Log preservado em
`build/focus-quick-first-attempt.log`. Capturas iniciais do painel em 800×600
foram revisadas e estão legíveis.

Smoke isolado aprovado com `FOCUS_PAUSE_SMOKE_OK` e `FOCUS_PAUSE_ONLY_OK` em
`build/focus-quick-validation.log`. Verificou Main.render real, fontes cruzadas,
confirmar/liberar, modais/cenas, áudio/captura F3 e vídeo reentrante/busy sem
gravação. Capturas `build/smoke/m8-focus-*.png` revisadas em 800×600.

Conjunto OpenGL completo aprovado com `FOCUS_PAUSE_SMOKE_OK` e `DEMO_SMOKE_OK`
em `build/focus-full-gl-validation.log`. As jornadas, ficha e smokes anteriores
continuaram aprovados. Instruções do jogador atualizadas antes de empacotar.

**Incremento concluído.** O ZIP passou nos três diagnósticos Windows, com Java
incluído, PATH sem Java externo e progresso em memória. `WINDOWS_PACKAGE_OK`
exige também `PACKAGED_FOCUS_SMOKE_OK`, que invoca os callbacks da ponte,
desenha o painel e verifica que a tela original fica congelada até a liberação.
A confirmação nativa é controlada pelo modelo; o smoke OpenGL verifica inputs.
Os smokes ocultos não disputam o foco real nem simulam Alt+Tab do sistema.

JAR, LEIA-ME, FocusSuspension/View/InputScreen, DesktopFocusListener e classes
de integração no JAR coincidem com o build atual por SHA-256. Script local:
`build/verify-focus-content.ps1` (ExecutionPolicy Bypass somente no processo
da conferência, sem alterar a política do sistema).

Pacote atual: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.492.587 bytes**, SHA-256:
`b152c698f8a33e36f55ff723ef6f78e0e94eb67069ce6fbe89b1e0efc4432a09`.

Não há implementação pendente neste lote. Próxima ação: testar Alt+Tab e
minimização visíveis nos três modos de exibição, inclusive durante escolha,
ficha, cena, captura F3 e prévia F2. Conferir outra combinação de monitores/
HiDPI/hardware e continuar as partidas do Submundo para orientar equilíbrio.
Não houve novo esquema de save, preferência, região ou ajuste de combate.

Logs aprovados: build/focus-{core,quick,full-gl,package,native}-validation.log
e build/focus-package-hashes.log. Capturas em build/smoke/.

Pacote anterior: 62.483.956 bytes, SHA-256
`2d6012315d108a3774438ded56d3dabc806088bd6c5c7b97083b8ae5882a15ef`.
Alt+Tab visível, monitores/HiDPI e outro hardware continuam com aceite humano aberto.

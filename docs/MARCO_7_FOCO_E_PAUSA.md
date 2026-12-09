# M7 — foco da janela e retomada protegida

Incremento de **29/11/2026**. [Marcos e resultados](RETOMADA_FOCO_E_PAUSA.md).

## Comportamento

Perder o foco da janela, usar Alt+Tab ou minimizar suspende globalmente a
aplicação. A tela atual permanece viva, com sua pausa, escolhas, ficha,
diálogo, cena e rascunhos preservados. Nenhum render/update da tela é chamado
durante a suspensão; usar delta zero não seria suficiente para bloquear inputs.

Um painel próprio mostra que o jogo está pausado. Ao voltar à janela:

1. Aguardar a proteção inicial de 0,2 s e soltar teclas/botões.
2. Confirmar com **Enter**, **Esc** ou clique em **Continuar**.
3. Soltar a confirmação e os demais controles antes de voltar ao jogo.

O quadro de liberação também é consumido. A confirmação não atravessa para
uma dádiva, fala, ataque ou botão do menu que estava por baixo. Se já havia
pausa manual, ela continua; uma ficha ou escolha permanece na mesma página.
Perder foco novamente reinicia a proteção. Restaurar a janela ainda minimizada,
ou recuperar só uma das condições, não libera a partida.

Prévia de vídeo ainda não confirmada é revertida, mantendo a política de
segurança existente. Rascunhos de controles e captura de associação são
preservados com guardas rearmadas; arrastos de áudio/HUD são encerrados sem
gravação causada pela perda de foco. Efeitos sonoros em andamento são parados.
Não há salvamento automático da run: checkpoints e pontos seguros continuam
com as regras já existentes.

## Integração

FocusSuspension é um modelo puro com fontes independentes para foco,
minimização e lifecycle. Eventos duplicados não somam contadores nem pulam
etapas. Só confirma depois de uma liberação observada; a confirmação aceita
continua bloqueando até uma chamada posterior com entradas soltas.

Main desenha apenas FocusPauseView enquanto bloqueado, sem setScreen, sem
descartar a arena e sem render(0). O painel possui viewport e recursos próprios,
criados sob demanda e descartados com Main. FocusInputScreen reinicia somente
guardas/arrastos dos painéis, sem alterar o estado de jogo ou apresentação.
Main.pause/resume legados conservam seus hooks; o foco desktop usa a fonte
nativa própria para preservar exatamente os estados anteriores.

DesktopFocusListener mantém a tupla (foco, minimizado), a partir dos parâmetros
dos callbacks. O backend só atualiza seus campos depois desses callbacks;
consultá-los ali daria estado antigo. Os callbacks automáticos de pause/resume
do backend ficam desligados para evitar fontes duplicadas. A amostragem inicial
usa window.postRunnable, após setVisible: o backend cria a janela inicialmente
oculta, o que não deve gerar uma falsa pausa no lançamento.

Eventos durante video.busy são coalescidos para a última tupla. Foco perdido e
recuperado dentro de uma troca nativa não cria pausa desnecessária. Uma perda
que persiste suspende e reverte a prévia. O guard de busy antecede qualquer
draw, inclusive o painel, pois resize pode reentrar em render durante apply.

O diagnóstico técnico reinicia o intervalo e não amostra renders de suspensão.
Não há novo arquivo de preferência, campo de save ou mudança de balanceamento.

## Verificação e limites

13 testes puros cobrem fontes cruzadas, eventos duplicados, confirmações,
liberação posterior e deltas inválidos. `:lwjgl3:focusPauseSmoke` usa Main.render
real com stores JSON em memória e verifica telas/modais/cenas, vídeo busy,
captura F3, áudio e ausência de escritas em saves/preferências.
O teste integra `:lwjgl3:smokeTest`. Capturas: `build/smoke/m8-focus-*.png`.

O pacote exige `PACKAGED_FOCUS_SMOKE_OK`: callbacks da ponte são invocados
diretamente, com painel real e tela cujo contador deve permanecer congelado.
A confirmação do diagnóstico nativo é controlada pelo modelo; as entradas
reais são verificadas no smoke OpenGL. Os smokes ocultos não registram o listener
do desktop nem trazem a janela para frente. Não simulam Alt+Tab do sistema.

Alt+Tab visível, múltiplos monitores/HiDPI e outro hardware continuam precisando
de revisão humana. Resultados efetivos e hash do ZIP estão no registro de retomada.

**Validação concluída:** 723 testes de lógica, zero falhas/erros/ignorados;
smoke isolado e OpenGL completo aprovados, incluindo as jornadas e a ficha.
Os três diagnósticos do pacote Windows passaram; JAR, instruções e classes
atuais conferidos por hash. Isso não encerra a revisão humana indicada acima.

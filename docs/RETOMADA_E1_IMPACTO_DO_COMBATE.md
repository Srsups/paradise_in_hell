# Retomada — E1: impacto e leitura do combate

Iniciado em **30/11/2026**, conforme autorização do autor para começar a nova
fase. Direção: [roteiro E1](ROTEIRO_DE_MELHORIAS.md#e1--impacto-e-leitura-do-combate).
Playtests seguem em paralelo. Este arquivo registra o lote para retomada após
interrupção; os resultados técnicos serão preenchidos somente após execução.

## Recorte do primeiro lote

Arco, espada e pistola como amostra; maldição contínua, aliados e escudo como
checagem contra excesso de efeitos. Pausa breve de impacto só em eventos
selecionados, tremor ajustável aplicado ao desenho, números de dano efetivo com
densidade configurável e sete sons próprios revisados. Sem ajuste de atributos,
metas, drops, profissão, dificuldade ou progressão.

## Marcos de retomada

| Marco | Estado | Próxima conferência |
| --- | --- | --- |
| R0 — pontos de integração e contratos | Concluído | Modais antes do combate; câmera lógica estável; áudio fora da simulação |
| R1 — impacto e entrada | Concluído tecnicamente | Lógica, smoke E1, regressão e pacote aprovados; percepção humana em paralelo |
| R2 — preferência e números | Concluído tecnicamente | HUD v1→v2, rascunho/aplicar/cancelar, redução/desligamento e dano efetivo conferidos |
| R3 — áudio piloto | Concluído tecnicamente | Arquivos e reprodução nativa aprovados; audição humana pendente |
| R4 — validação integrada | Concluído | 741 testes, smoke E1, OpenGL completo e pacote Windows aprovados |
| R5 — avaliação em partidas | Pendente; paralelo | Fluidez, percepção de acerto, mira/avisos, fadiga visual e sonora |

## Cuidados preservados

- Impacto não pausa a cada projétil, tick, aliado ou cristal de XP.
- Não executar atualizações de combate com delta zero para simular a pausa.
- Comandos curtos são mantidos até o próximo tick; foco/menu cancelam pendências.
- Mira, colisão, HUD e marcações de perigo usam a câmera/projeção estáveis.
- Preferências são globais; saves e checkpoints não guardam efeitos transitórios.
- Arte/sons atuais seguem como piloto, sem alegar aceite artístico ou diversão
  com base em testes automáticos.

## Estado da verificação

**741 testes de lógica passaram, sem falhas**, após corrigir a normalização de
zero no tremor encerrado. A referência anterior é o lote de foco, com 723 testes.
Logs: `build/e1-core-validation.log` e `build/e1-quick-validation.log`.

Smoke E1 aprovado: `COMBAT_IMPACT_SMOKE_OK` e `COMBAT_IMPACT_ONLY_OK`.
Conferiu golpes reais, congelamento/sobra de tempo, mira/câmera invariantes,
clique/dash preservados, descarte na transição, menus durante impacto,
preferências, pistola, dano contínuo, escudo e Guardião no ar.
A primeira execução usava Space como dash na fixture; corrigida para Shift
conforme o binding padrão. `build/e1-quick-first-attempt.log` preserva a falha.
Capturas `build/smoke/e1-*.png`, inclusive 800×600, foram revisadas.

A regressão completa encontrou cenários legados com avanço direto do relógio
do jogador, dano/XP injetados e render com delta zero. Essas fixtures agora usam
`legacyFrameTiming`, com a opção de pausa desligada apenas em seus stores em
memória. Isso conserva a comparação dos cenários de tempo manual. A produção
mantém o padrão ligado; `CombatImpactSmoke` usa fixture própria com os padrões
e verifica explicitamente pausa ligada/desligada, buffer, sobra de tempo e menus.
As tentativas anteriores estão em `build/e1-full-{first,second,third}-attempt.log`.

**Regressão OpenGL completa aprovada**, incluindo `COMBAT_IMPACT_SMOKE_OK` e
`DEMO_SMOKE_OK`, em `build/e1-full-validation.log`. Travessias, ficha, foco,
checkpoints, galeria e demais smokes continuam aprovados.

**Pacote Windows gerado e executado com Java incluído**, PATH sem Java externo,
progresso em memória e OpenAL em dispositivo nulo. Os três diagnósticos passaram
com `WINDOWS_PACKAGE_OK`, em `build/e1-native-validation.log`; o áudio nativo
carregou/reproduziu os 24 efeitos e a música em streaming. Não houve audição
por alto-falantes nem homologação de outra máquina. Build do pacote registrado
em `build/e1-package-validation.log`.

Áudio conferido também por script em `build/e1-audio-verification.log`.
JAR, instruções, classes novas/alteradas e sete WAVs do ZIP coincidem por SHA-256
com o build atual: 33 entradas de classes/sons verificadas, além de instruções
e origem sonora. Resultado em `build/e1-package-content.json`.

Pacote atual: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.488.116 bytes**, SHA-256:
`0b4187ad64be1cd95fb2761b3d515ea970f6037069c8657cac749bf525cefeee`.

**Primeiro lote de E1 encerrado tecnicamente.** Não há implementação pendente
neste recorte. R5 continua aberto: comparar fluidez, arma lenta/cadência alta,
dash, números, tremor e fadiga sonora em partidas. Morte/entrada dos bandos,
partículas adicionais e restante do áudio permanecem lotes artísticos futuros
de E1/E5; o próximo incremento funcional é o piloto da Centelha em E2. O ciclo
de playtests acompanha esses trabalhos sem bloquear tarefas independentes.

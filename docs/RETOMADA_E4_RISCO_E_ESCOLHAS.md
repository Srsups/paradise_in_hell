# Retomada — E4: Pacto de Caronte e Passo da Travessia

Iniciado e tecnicamente verificado em **08/12/2026**, autorizado por “avance para a próxima etapa”.
O autor confirmou o Pacto e o Passo da Travessia. Baseline anterior: 877 testes
do E3; as provas próprias deste incremento estão abaixo.

## Contrato aprovado

Após Estige, escolher Cinzas ou Sombras abre uma oferta de Caronte, uma vez por
tentativa, antes da sala. Aceitar: inimigos causam **25% mais dano apenas nessa
sala**, sem vida extra. Cumprir as três metas e sair vivo concede **15 Óbolos
extras fixos**, além da recompensa normal, e desbloqueia permanentemente nesse
personagem o **Passo da Travessia**. Recusar/Esc grava a recusa e volta à seleção
de rota, sem abandonar a tentativa ou oferecer novamente.

O Passo é uma escolha gratuita no refúgio/altar para novas tentativas:
NORMAL mantém dash de 0,15s e recarga de 1s; TRAVESSIA dura 0,1875s (+25%) com
recarga de 1,5s (+50%). Velocidade e custo de estamina permanecem. Não concede
invulnerabilidade. Padrão NORMAL; demo permanece NORMAL. Seleção pessoal,
bloqueada com checkpoint/liquidação pendentes; outra profissão continua exigindo
outro save. Não criar moeda, atributo de rank ou preço para esse desbloqueio.

## Persistência e segurança

- `PactTrial`: AVAILABLE/OFFERED/DECLINED/ACCEPTED/ACTIVE/READY/CLAIMED/FAILED/LEGACY;
  destino fixo Cinzas/Sombras. READY após metas, CLAIMED somente na saída viva.
- Usar Stage.ROUTE para a oferta, mantendo JSON/fingerprint da região e os
  estágios existentes. Checkpoints antigos sem pacto usam LEGACY, sem oferta
  retroativa. Oferta, aceitação e recusa são preservadas antes de avançar.
- `ProfileService.decidePact` e `claimPact` gravam candidato de checkpoint/perfil
  antes de alterar sessão viva. Falha de IO mantém a decisão/recompensa repetível
  sem débito, crédito ou desbloqueio parcial. Claim inclui unlock e consumo juntos.
- Os 15 Óbolos são derivados de CLAIMED e somados depois do multiplicador da
  dificuldade; não usar moeda diretamente no perfil ou permitir material extra.
- Checkpoint de jogador novo aceita estilo em versão 3; versão 2 antiga restaura
  NORMAL. A retomada usa o estilo capturado, sem importar preferência mais nova.
- Oferta usa espera 1,5s e soltura física do ataque. Recusar abre RouteScreen
  novo com proteção para não reutilizar o mesmo Esc/clique.

## Responsáveis e arquivos

- Root: RunSession, Main, PactScreen, RunContext, RunReport/Screen/Export,
  PactSessionTest, retomada e builds. RouteScreen mantém seus cartões existentes.
- Agente `e4_route_audit`: PactTrial + testes puros; depois documentação.
- Agente `e4_progression_audit`: TraversalStyle, PlayerState, CampaignProfile,
  ProfileService, RefugeScreen e testes próprios.
- Agente `e4_validation_audit`: PactSmoke + flag/task/suíte integrada.

APIs combinadas: `run.pact()`, `offerPact(destination)`, `decidePact(accept)`,
`claimPactReward()`, `prepareTraversalStyle(style)`; `PactTrial.status()` com
`Status.OFFERED/READY`, `destination()`, `claim():boolean`; perfil
`traversalUnlocked()/traversalStyle()`, serviço `selectTraversalStyle(style)`,
`decidePact(run,bool)` e `claimPact(run,stage)`.

## Marcos

- [x] Auditar rotas, progressão, economia e checkpoint; confirmar recompensa.
- [x] Modelos e migrações: 910 testes core aprovados, incluindo 33 novos.
- [x] Oferta, fluxo real, recompensa atômica e escolha no refúgio, com smoke focado aprovado.
- [x] Contexto inicial, checkpoints antigos, falhas de gravação e retomada.
- [x] Suíte unitária, smoke focado/completo e capturas 800×600.
- [x] Documentação, ZIP auditado e execução nativa Windows.

Não reverter/limpar a árvore de trabalho. Gradle centralizado no root, offline,
JDK21 e cache local. Logs `build/e4-pact-*`; novas tentativas usam a revisão
`submundo-2026-12-08-pacto-r1`. Não iniciar E5 neste lote. Playtests humanos de
aceitar/recusar conforme build e utilidade do estilo seguem em paralelo.

## Provas finais

Implementação e revisão estática concluídas. Guia `DEMO_WINDOWS.txt` congelado
antes de empacotar. `build/e4-pact-opengl.log` contém `PACT_SMOKE_OK` e
`PACT_ONLY_OK`. Capturas `build/smoke/e4-*-800.png`: oferta, retry de gravação,
altar bloqueado e desbloqueado. As quatro foram inspecionadas, assim como a
página de contexto inicial do relatório, com o estilo e o layout em 800×600.

- **910 testes unitários**, incluindo 33 novos; zero falhas, erros ou testes ignorados. XMLs em `core/build/test-results/test`; resumo em `build/e4-pact-unit-summary.json`.
- `build/e4-pact-full.log`: `:core:test :lwjgl3:smokeTest :lwjgl3:packageWinX64` concluídos com código 0, incluindo E4 e os fluxos anteriores de campanha, dádivas, Guardião, hordas, saves e cutscenes.
- `build/e4-pact-native.log`: executável final com Java incluído e saves em memória; inicialização **3,31s**, áudio **3,41s**, modos de exibição **2,93s**. Limite original de 20s por caso preservado.
- `build/e4-pact-package-content.json`: **414 classes e 69 recursos** idênticos byte a byte aos arquivos atuais; guia idêntico, runtime presente e três placeholders excluídos fora do JAR.

Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`, **63.673.693 bytes**.
SHA-256: `dce0e6f39d83beff824fae71f762e3fdbaf358921f9887109a86c505ab8a7fbb`.

As quatro falhas da primeira rodada core eram fixtures de versões antigas:
ParryTest/PlayerCheckpointTest agora usam CURRENT_VERSION+1 para versão futura;
ParryTest/SparkPersistenceTest removem traversalStyle ao simular v1. A fixture
gráfica de BoonBehaviorSmoke recebeu a mesma correção. O parser
permaneceu estrito. Uma fixture de encontros sem NPC foi corrigida para respeitar
seus invariantes. O smoke também corrigiu a recusa com texto gradual: depois
da espera, Esc/botão não dependem de terminar a fala, e Enter continua revelando
antes de aceitar. Nenhum validador de save foi afrouxado.

Os sete Markdowns do incremento receberam o carimbo final. A primeira execução
integrada, antes da correção da fixture, está em `build/e4-pact-full-first.log`.
Auditoria reproduzível: `build/e4-pact-package-audit.py`. Não alterar o guia
congelado sem novo empacotamento e auditoria.

**O escopo técnico de E4 está concluído, sem pendências de implementação,
testes, documentação ou pacote.** E5 não foi iniciado; aceitação humana do
risco/recompensa e da utilidade do Passo continua em playtests paralelos.

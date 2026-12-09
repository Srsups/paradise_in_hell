# Retomada — E3, lote 4: arena do Guardião

Iniciado e tecnicamente verificado em **07/12/2026**, autorizado por “avance
para a próxima etapa”. Base anterior: composições com 862 testes. As provas
próprias deste incremento estão abaixo; playtests seguem em paralelo.

## Contrato deste lote

Na segunda fase, o chão alterna duas linhas de selos circulares nas bordas.
SIDES usa seis círculos por lado, em x=16/464 e y=38..202; ENDS usa onze por
borda, em y=16/224 e x=38..442. Raio 22, centros fixos, sem obstáculos físicos.
O centro [54,426]×[54,186] fica livre deste novo perigo; os ataques do chefe
continuam valendo nessa região.

Cada aviso dura **2,4s**, seguido de **3s ativos** e **2,2s de descanso**.
O eixo alterna a cada novo aviso, inclusive depois de uma interrupção do salto.
Dano base **10**, escalado pela dificuldade de inimigos, intervalo compartilhado
de **0,8s** e colisão com a máscara opaca real do personagem. Somar o hit de chão
aos hits do chefe antes de uma única resolução de defesa; não acumular impactos
no mesmo frame. Chão ignora guarda/aparo, respeitando as proteções existentes.

Durante LEAP inteiro, incluindo pouso e recuperação, cancelar todos os selos;
ao voltar, exigir aviso completo. Derrota, saída e descarte também limpam tudo.
Menus, foco, cutscene, handoff e impacto congelam o mesmo relógio do combate.
Não criar campos em saves, RNG novo, buffs de vida/dano dos ataques, inimigos,
HUD permanente ou arte nova. Reutilizar sprites warning/pool com cor própria.

## Marcos

- [x] Auditar luta, geometria, velocidades mínimas, salto, defesa e pausas.
- [x] Modelo puro e suíte core: 877 testes aprovados, incluindo 15 novos.
- [x] Integração e apresentação no BossRoomScreen revisadas e verificadas em OpenGL.
- [x] Smoke focado e completo, capturas 800×600 e revisão.
- [x] Documentos finais, ZIP auditado e execução nativa Windows.

## Retomada técnica

Modelos: `GuardianArena`; visual: `GuardianArenaVisuals`; integração:
`BossRoomScreen`; smoke: `GuardianArenaSmoke`. Root centraliza Gradle offline,
JDK21/cache local. Não reverter/limpar a árvore de trabalho já modificada.

Revisão das novas tentativas: `submundo-2026-12-07-arena-r1`; tentativas antigas
conservam seu contexto registrado. Schemas checkpoint/jogador/dádivas/parry
3/2/1/1 e fingerprint da região permanecem. Checkpoint de entrada reinicia luta
e selos, sem recriar entidades ou serializar timers de combate.

`CombatDefense` interrompe a fila restante quando uma retaliação mata o dono;
dois testes adicionais cobrem a morte e o caso em que ele sobrevive e o chão
deve continuar causando dano. Nenhum campo foi acrescentado aos saves.

## Provas finais

- **877 testes unitários**, incluindo 15 novos, sem falhas, erros ou ignorados; XMLs em `core/build/test-results/test` e resumo em `build/e3-guardian-arena-unit-summary.json`.
- `build/e3-guardian-arena-opengl.log`: `GUARDIAN_ARENA_SMOKE_OK` e `GUARDIAN_ARENA_ONLY_OK`, com fuga andando pelas quatro bordas/cantos, guarda/exaustão, máscaras, dano de chão, pausas/foco, salto/dash e retomada segura.
- `build/e3-guardian-arena-full.log`: `:core:test :lwjgl3:smokeTest :lwjgl3:packageWinX64` concluídos com código 0. Inclui os fluxos anteriores, travessias completas, cutscenes, hordas, presságios, dádivas, composições e a nova arena.
- `build/e3-guardian-arena-native.log`: executável final com Java incluído e saves em memória; inicialização **4,17s**, áudio **3,95s**, modos de exibição **3,41s**. Limite original de 20s preservado.
- `build/e3-guardian-arena-package-content.json`: **409 classes e 69 recursos** conferidos byte a byte, guia idêntico, runtime presente e os três placeholders excluídos fora do JAR.
- `build/smoke/e3-guardian-arena-*-800.png`: cinco capturas revisadas, com avisos/selos ativos nas duas orientações e a Queda vermelha sem perigos secundários.

Ocorrências de validação encerradas: chamada JSON e precisão float em fixtures
novas foram corrigidas; o smoke passou a vincular a sessão ao personagem por
`profiles.prepareRun` e a testar a sessão restaurada por `Main.resumeCampaign`.
Os validadores de checkpoint e as regras de progressão permaneceram.

Guia `DEMO_WINDOWS.txt` congelado antes do empacotamento.
Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`, **63.656.198 bytes**.
SHA-256: `e5202e924a424234576591f1aa8c490dea25b6bfc3f98fe3b21f5c3f2f16810e`.

**O escopo técnico do lote 4 está concluído**, sem trabalho de implementação,
testes, documentação ou pacote em aberto. O aceite humano de balanceamento
continua nos playtests; a próxima implementação segue E4.

## Próximo marco

Após fechar este lote, retomar E4 conforme o roteiro: encontro opcional de risco
e escolha de metaprogressão. Não iniciar E4 nesta entrega. O cozinheiro com
mezzaluna continua dependendo da localização da sub-área da “2ª fase”.
O aceite humano de leitura, espaço de fuga, duração e dificuldade continua
em playtests paralelos.

Continuação em **08/12/2026**: E4 foi entregue com o
[Pacto de Caronte e o Passo da Travessia](RETOMADA_E4_RISCO_E_ESCOLHAS.md).
As provas e o hash acima registram o fechamento histórico do lote E3; a retomada
atual segue o incremento mais recente e o roteiro vigente.

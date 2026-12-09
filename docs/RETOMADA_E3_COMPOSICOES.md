# Retomada — E3, lote 3: composições de encontros

Iniciado e tecnicamente verificado em **07/12/2026**, autorizado por “avance para a próxima etapa”. Base anterior: lote 2 do Destilador com 844 testes. Este incremento possui suas próprias provas abaixo. Playtests continuam em paralelo.

## Recorte

Famílias de **três ondas normais da campanha**, sem adiantar spawns nem aumentar a quantidade ou reduzir o intervalo. Cada slot conserva exatamente seu `EnemyType`, na mesma ordem da lista após `GoalSupply`. Somente Comuns podem assumir um papel especial.

- Patrulha: inimigos básicos.
- Escolta do Arauto: até um Arauto por família.
- Vigília de arqueiros: até dois arqueiros por família.
- Destilaria: até um Destilador por família.
- Revoada: até um morcego por família, somente nas salas da Ninhada.

Os limites por onda/mundo e os tempos de acesso aos papéis permanecem. Um papel indisponível vira básico. Arauto não é acrescentado enquanto há Destilador ativo; Destilador não entra com Arauto ativo, mais de oito rápidos ativos ou mais de um rápido na onda. Cotas são consumidas após spawn real, não por tentativa de posicionamento.

O baralho usa semente própria por tentativa/sala e índice de onda normal, sem consumir RNG de dádivas, recompensas ou hordas. Ninhada acrescenta cartas de Revoada; Vigília aumenta a presença de sua carta de arqueiros. Evitar repetição direta quando houver alternativa. As antigas chances por Comum passam a ser históricas para o escalonamento da campanha; a demo conserva o caminho anterior.

Chegada agrupada em uma faixa fora da câmera atual. A semente/direção se mantém na família, mas novos pontos são recalculados a partir da câmera atual; inimigos existentes nunca são reposicionados. Tentar pontos alternativos válidos na mesma faixa e, se bloqueada, outra borda navegável. Nunca aparecer na tela, em estruturas ou fora do mapa para completar uma cota.

As **quatro hordas homogêneas**, seus intervalos, pausas e formação antiga permanecem. Não há novo inimigo, buff, dano, arte ou contador permanente no HUD neste lote.

## Marcos

- [x] Auditar ondas de 1–6 slots, assistência das metas, formações, RNG e checkpoints.
- [x] Diretor puro, cotas e posicionamento; 862 testes aprovados, incluindo 18 novos.
- [x] Integração no GameScreen sem alterar a demo/hordas/metas, com smoke focado aprovado.
- [x] Smoke focado, suíte integrada e capturas 800×600.
- [x] Documentos finais, ZIP auditado e execução nativa Windows.

## Arquivos e retomada

Modelos: `EncounterDirector`, `EncounterApproach`; integração: `GameScreen`; smoke: `CompositionSmoke`. Estado local do diretor/planos reinicia com a sala no checkpoint seguro, sem novo schema. Preservar os schemas atuais e o fingerprint da região.

Logs deste lote: `build/e3-compositions-*`. Revisão de novas tentativas: `submundo-2026-12-07-composicoes-r1`. Tentativas antigas conservam o contexto de início já gravado.

## Provas finais

- **862 testes unitários**, incluindo 18 novos; zero falhas, erros ou ignorados nos XMLs de `core/build/test-results/test`.
- `build/e3-compositions-opengl.log`: smoke focado aprovado, com `COMPOSITION_SMOKE_OK` e `COMPOSITION_ONLY_OK`.
- `build/e3-compositions-full.log`: `:core:test :lwjgl3:smokeTest :lwjgl3:packageWinX64` concluídos com código 0. Inclui presságios, hordas, Arauto, Destilador, composições, Guardião, pausas, saves e travessias completas.
- `build/e3-compositions-package-final.log`: reempacotamento aprovado após corrigir as referências históricas a chances no guia, sem alterar código ou recursos de jogo.
- `build/e3-compositions-native-final.log`: executável final com runtime incluído e saves em memória; inicialização **3,78s**, áudio **3,74s**, três modos de exibição **3,28s**. Limite original de 20s por caso preservado.
- `build/e3-compositions-package-content.json`: **403 classes e 69 recursos** idênticos byte a byte aos arquivos atuais, guia idêntico e runtime presente. Os três placeholders excluídos continuam fora do JAR.
- `build/smoke/e3-composition-*-800.png`: quatro famílias inspecionadas em 800×600. A câmera exclusiva do catálogo enquadra os membros após as asserções de spawn fora da câmera normal, usando o renderer real e sem mover entidades.

A revisão corrigiu a escolha de uma faixa apenas parcialmente navegável: procura
limitada nas quatro bordas, preferência para todos os slots e separação mínima
de 19 unidades no fallback de uma onda. Durante a validação, foi ajustada a
tolerância de uma asserção float e atualizada a fixture histórica `OmenSmoke`
para percorrer famílias naturais, mantendo os limites reais 10/6 e a carta extra
da Vigília. Nenhuma regra do produto foi alterada para satisfazer as expectativas
antigas. A primeira tentativa integrada permanece em `e3-compositions-full-first.log`.

Guia `DEMO_WINDOWS.txt` atualizado e congelado antes do empacotamento final:
probabilidades antigas de arqueiros/Ninhada/Vigília distinguem a regra histórica
das quotas atuais da campanha. A demo conserva o sorteio anterior de arqueiros.
Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`, **63.647.436 bytes**.
SHA-256: `03a4f9afde3899cb91ec60f32a02c2e2a922f4b0ba37f2885d851561bd054a45`.

**O escopo técnico do lote 3 está concluído, sem pendências de implementação,
testes, documentação ou pacote.** E3 completo e o aceite de balanceamento em
partidas continuam abertos conforme o próximo lote abaixo.

Não reverter/limpar a árvore de trabalho. Centralizar Gradle, offline, JDK21 e cache local. Verificação nativa com saves em memória e runtime incluído; fora do sandbox quando necessário.

## Próximo lote

Arena do Guardião na fase 2 continua planejada, sem início nesta entrega. O cozinheiro com mezzaluna ainda depende da localização da sub-área da “2ª fase”. O aceite humano de pressão, leitura dos grupos e espera pela última meta segue aberto.

Continuação de **07/12/2026**: a arena foi entregue no lote 4, com
[marcos e provas próprios](RETOMADA_E3_ARENA_DO_GUARDIAO.md). O ZIP e os números
acima registram o fechamento histórico das composições; a retomada atual segue
o lote mais recente e o roteiro vigente.

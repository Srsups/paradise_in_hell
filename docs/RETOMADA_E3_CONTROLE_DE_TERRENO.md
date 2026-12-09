# Retomada — E3, lote 2: controle de terreno

Iniciado em **06/12/2026** e tecnicamente concluído em **07/12/2026**. Autorizado por “continue para a próxima etapa”, após concluir Arauto/chegada do Carrasco; fechamento retomado por “finalize o que ficou em aberto do passo anterior”. Playtests acompanham o desenvolvimento.

## Recorte e decisões

**Destilador do Estige**: inimigo com ânfora integrada ao corpo e campos temporários. Papel COMMON, sem novo `EnemyType`, mudança das três metas ou do fingerprint. Vida 22, caminhada 20, contato 4, campo 8 escalável pela dificuldade, tamanho 18, XP 4, Almas 3, força 2,2. Valores iniciais.

Conversão de COMMON após `GoalSupply`, apenas em ondas normais da campanha depois de 30s; chance 14%, máximo um ativo e um por onda. Arqueiros e Destilador compartilham o limite de seis ativos e dois por onda. O Arauto não protege o Destilador.

Aviso/cast de **1,5s**, centro fixado no jogador ao iniciar, raio 22. Poça por 3,4s, recuperação de 2s. Máximo de duas zonas totais, incluindo avisos. Dano GROUND com recarga compartilhada de 0,8s, sem acumular sobreposições, reduzir caminhada, atordoar ou curar. É possível sair andando mesmo com o escudo erguido do Guerreiro. Antes de lançar, validar destino ocupável, linha de visão e pelo menos uma fuga navegável a raio 36 fora dos campos existentes, com folga 13 para o corpo visível. A rota não pode cruzar outra poça; se já começar dentro de uma, deve afastar-se dela continuamente. Sem fuga: adiar o lançamento.

Morte, descarte e saída de visão do emissor invalidam seus campos imediatamente. WARNING/HORDE/RECOVERY suspendem casts e limpam campos, sem novo spawn nessa janela. Menus, foco e chegada do Carrasco congelam os relógios. Ao retomar checkpoint, campos antigos não são recriados: são entidades locais da sala.

## Marcos

- [x] Conferir roteiro, papéis atuais, terreno, defesa e velocidades das profissões.
- [x] Modelos/campos, elegibilidade, caps e testes unitários.
- [x] Arte original do Destilador e efeitos, atlas compartilhado e máscaras do corpo.
- [x] Integrar movimento, campos, aviso sonoro, defesa, ondas e descarte no GameScreen.
- [x] Smoke gráfico focado, suíte integrada e capturas em 800×600.
- [x] Documentos atualizados, ZIP Windows auditado e executável nativo validado.

## Arquivos e integração

`StygianDistiller`, `DistillerFields` e `Inimigo`; `DistillerArt`, `PilotArt` e `ReactionArt`; `EnemyWaves`, `HeraldSupport`, `GameScreen`, `DistillerVisuals` e helper temporal puro de `HordeSchedule`.

`GameScreen.distillerFields` é por sala. Avançar campos após movimento/navegação; resolver dano após mortes para matar o emissor cancelar seu perigo no mesmo frame. Avaliar a janela das hordas pelo tempo atual sem consumir seus batches antes da hora. Colisão deve respeitar a máscara visível do protagonista e o chão/linha de visão.

Arte em `visual/e3-distiller.*`; fontes/prompts em `tools/art-sources/e3-distiller/`. Revisão de novas tentativas: `submundo-2026-12-06-terreno-r1`; contexto de tentativas antigas permanece como foi iniciado.

## Verificação final

**844 testes unitários, zero falhas/erros/ignorados**, OpenGL focado/completo e pacote Windows aprovados neste lote. A rodada final inclui a validação de toda a rota de fuga e a folga conservadora para as máscaras do protagonista.

- `build/e3-terrain-core.log`: primeira rodada, 843 testes antes da revisão da rota.
- `build/e3-terrain-opengl.log`: rodada final de unitários e smoke gráfico, com `DISTILLER_SMOKE_OK`/`DISTILLER_ONLY_OK`.
- `core/build/test-results/test/TEST-*.xml`: 844 testes finais, sem falhas, erros ou ignorados.
- `build/e3-terrain-full.log`: suíte integrada completa (`DEMO_SMOKE_OK`, incluindo Destilador) e geração do ZIP.
- `build/e3-terrain-native.log`: executável final com runtime incluído e saves em memória; inicialização 3,70s, áudio 3,89s, três modos de exibição 3,57s. Limite original de 20s por caso preservado.
- `build/e3-terrain-package-content.json`: auditoria byte a byte de **393 classes e 69 recursos**, guia e runtime. Os três placeholders excluídos em `core/build.gradle` continuam fora do JAR.
- `build/smoke/e3-distiller-*`: capturas inspecionadas, incluindo 800×600.

Atlas final: 1024×528, 119 regiões (105 quadros de corpo, 168 poses com espelhos e 14 FX), PNG com 601.138 bytes. Corpos/equipamento, máscaras e campos correspondem ao desenho. Originais, prompts e manifesto permanecem no projeto; geração por `image_gen` integrado.

Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`, **63.628.538 bytes**.
SHA-256: `759aa6a21ab07529095e4d50c4bfe6f5e9b851b021be04ffc98ee6f979227935`.

Não reverter/limpar a árvore de trabalho. Gradle centralizado, offline, JDK21/cache local. A execução nativa final foi realizada fora do sandbox, com saves em memória e runtime incluído.

## Próximos lotes

**O escopo técnico deste lote está concluído.** Composições adicionais e arena do Guardião na fase 2 continuam fora deste lote; não foram iniciadas nesta entrega. O cozinheiro com mezzaluna ainda precisa da localização da sub-área da “2ª fase”.

Playtests paralelos: avaliar clareza dos campos, fuga nas estruturas reais, pressão junto de rápidos/Arauto, prioridade de derrotar o Destilador e leitura da ânfora em voo. Os valores permanecem iniciais; testes técnicos não encerram o balanceamento nem a avaliação artística em partidas.

Continuação autorizada em **07/12/2026**: o lote 3 possui sua própria
[retomada de composições](RETOMADA_E3_COMPOSICOES.md), com os novos contratos
e resultados. Os números e o ZIP acima registram o fechamento histórico do lote 2.

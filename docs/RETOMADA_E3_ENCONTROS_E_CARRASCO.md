# Retomada — E3, primeiro lote de encontros

Primeiro lote iniciado e tecnicamente concluído em **06/12/2026**, após o E2 de dádivas/sinergias. Autorização: “continue para a próxima etapa”; fechamento retomado por “finalize o que ficou em aberto do passo anterior”. Desenvolvimento e playtests seguem em paralelo.

## Recorte deste lote

- Arauto do Tártaro: primeiro papel de suporte, com silhueta própria. Identidade de meta COMMON, sem novo `EnemyType` nem alteração do fingerprint da região. Substitui um comum em ondas normais de campanha; máximo um ativo/por onda. Não entra nas hordas homogêneas.
- Canalização visível de 0,9s, proteção de 30% por 3s para até dois comuns/tanks normais próximos, raio 96 e linha de visão; recarga 6s. Sem cura, aumento de velocidade, proteção ao próprio emissor, rápidos ou elites. Morte/descarte/saída de visão do emissor encerra os benefícios. Valores iniciais para playtests.
- Entrada encenada do Carrasco: fala exata do Guardião com retrato, corpo arremessado para pouso seguro e efeito de impacto. Combate congelado na leitura/animação. Nenhum dano/XP/colisão antes do pouso; entrada não é ataque de movimento. Preservar suas duas habilidades atuais.
- O controlador de terreno e a evolução da arena do Guardião ficam para lotes seguintes de E3. O cozinheiro com mezzaluna depende da localização da sub-área da “2ª fase”.

## Marcos

- [x] Auditar arquitetura, metas, saves, hordas, cenas e arte existente.
- [x] Modelos do suporte, seleção limitada, conversão de COMMON e testes unitários.
- [x] Arte original, atlas, cinco direções autorais/espelhamento, reações e hitbox ligada ao corpo.
- [x] Modelo/apresentação do Carrasco e testes de leitura, pausa, skip e commit único.
- [x] Integrar ambos no combate, som, controles, pausas/foco e descarte.
- [x] Verificação OpenGL focada, suíte integrada, pacote Windows e execução nativa.
- [x] Atualizar documentos com resultados reais e próximos lotes.

## Regras de integração

O suporte converte apenas slots COMMON depois de `GoalSupply`, sem somar quantidade ou diminuir o fornecimento de rápidos/tanks. Preservar limites e intervalos de hordas. `HeraldSupport.advance` acontece antes do dano; `refresh` após mortes remove proteção no mesmo frame.

`CarrascoArrival` é apresentação local, separada de `MiniBossEncounter` e `CutsceneDirector`. `miniBoss` permanece ausente até o commit de pouso. Encontrar ponto visível, ocupável, alcançável, com linha de visão e afastado do jogador antes de marcar o spawn. Dar prioridade a level-up pendente. Bloquear comandos mantidos na entrada/saída. Menus, TAB e perda de foco congelam a apresentação; cancelar ao sair/descartar a tela.

Fala: **“Quem ousa causar esse tumulto todo no meu território? Ei você, vai lá resolver isso”**.

Entidades e efeitos locais não entram no checkpoint: fechar no combate retoma o começo da sala, como aprovado. Não conceder novo crédito na entrada. Manter três metas e compatibilidade com versões anteriores; registrar nova revisão de balanceamento para tentativas novas.

## Verificação e arquivos

**824 testes unitários, zero falhas/erros/ignorados**, incluindo 23 cenários novos dos modelos. OpenGL focado/completo e execução nativa do ZIP final aprovados. Recursos em `visual/e3-herald.*`, originais/prompts em `tools/art-sources/e3-herald/`.

- `build/e3-encounters-core.log`: testes unitários e compilação do núcleo.
- `build/e3-encounters-opengl.log`: primeira aprovação gráfica focada.
- `build/e3-encounters-full.log`: suíte integrada completa e empacotamento.
- `build/e3-encounters-final.log`: verificação gráfica e ZIP após o último ajuste visual do arremesso.
- `build/e3-encounters-native.log`: executável final fora do sandbox, com saves em memória, runtime incluído e PATH sem Java. Inicialização **3,26s**, áudio **3,28s**, três modos de vídeo **2,92s**; limite original de 20s por caso preservado.
- `build/e3-encounters-package-content.json`: auditoria byte a byte das **382 classes e 67 recursos**, guia e runtime. Os três placeholders excluídos em `core/build.gradle` continuam fora do JAR.
- `build/smoke/e3-*`: capturas da apresentação, menus, proteção e catálogo, incluindo 800×600.

Pacote final: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`, **63.004.876 bytes**.
SHA-256: `deb6a9d6923717088b360d27736bcc6d4f9cfad8ef1882288932f3871fb9798d`.

Arte final em atlas 1024×512, 105 quadros autorais/168 poses lógicas. Os testes gráficos cobrem controles reais simulados, snapshot congelado, pausa/foco, suporte, metas, limite de presença, máscaras e capturas 800×600. Correções feitas na revisão: pausa durante a chegada não pode deixar o combate avançar um frame; canalização do Arauto não abaixa a trompa no instante da proteção. O arremesso começa à esquerda, numa altura que mantém o corpo visível abaixo do HUD. As fixtures antigas passaram a concluir a apresentação antes de medir o combate, sem desativar a cena globalmente.

A primeira tentativa de verificar o ZIP final não chegou a executar: a revisão automática de aprovação atingiu o limite de uso. Na retomada, a ação foi aprovada e a verificação final foi concluída. O log `build/e3-encounters-native-first.log` pertence ao pacote anterior ao último ajuste visual; a evidência do pacote atual é `build/e3-encounters-native.log` junto da auditoria com o hash acima.

Não reverter/limpar a árvore de trabalho: contém alterações anteriores. Centralizar Gradle numa única execução, JDK21, cache local e modo offline. A execução nativa Windows fora do sandbox foi necessária no lote anterior; preservar logs quando houver timeout, sem atribuí-lo automaticamente ao jogo.

## Próxima retomada

**O escopo técnico deste lote está concluído.** Nenhuma implementação do próximo lote foi iniciada. E3 segue aberto para o controlador de terreno, composições adicionais de encontros/hordas e evolução anunciada da arena do Guardião. O cozinheiro com mezzaluna ainda depende da localização da sub-área da “2ª fase”.

Playtests paralelos: avaliar prioridade de matar o Arauto, clareza da proteção e do seu encerramento, pressão dos rápidos, leitura/ritmo da convocação e retorno do controle após o pouso. Os valores são iniciais; a aprovação técnica não encerra o balanceamento nem a revisão artística em partidas.

Continuação em 07/12/2026: o controlador de terreno foi concluído no [lote 2 — Destilador do Estige](RETOMADA_E3_CONTROLE_DE_TERRENO.md). O estado final do pacote e os próximos lotes estão nesse registro.

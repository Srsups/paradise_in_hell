# Retomada — E2: dádivas comportamentais e combinações

Atualizado em 03/12/2026. Incremento autorizado por “continue para a próxima etapa”.

## Escopo

Implementar Aparo de Atena, Rastro de Héstia e Foco de Apolo; combinações automáticas Maré do Estige (Poseidon + Eco) e Tempestade de Cinzas (Choque + Queimadura). Consultar combinações pelo TAB e botão/tecla J. Entrada cinematográfica do Carrasco e cozinheiro permanecem para etapas futuras.

## Marcos de retomada

- [x] Modelos de combate, elegibilidade, parry e ícones originais.
- [x] Integrar efeitos visuais, controles, indicadores e consulta de combinações.
- [x] Validar compatibilidade: checkpoint v3, jogador v2, dádivas/parry v1; leitura das versões anteriores e preservação de versões futuras.
- [x] Executar testes unitários e smoke OpenGL de dádivas, depois suíte integrada.
- [x] Atualizar documentos, empacotar Windows e validar o executável com runtime incluído.

## Estado conhecido

Base anterior: 771 testes unitários e suíte integrada aprovados no incremento da Centelha. Esses resultados **não** validam este incremento. Os logs novos usarão `build/e2-boons-*`. Nenhum playtest humano de equilíbrio é pré-requisito para continuar o desenvolvimento.

Nova execução: **801 testes unitários, zero falhas/erros/ignorados**, compilação desktop, OpenGL focado/completo e novo pacote Windows aprovados. As fixtures de versões antigas foram convertidas em dados realmente legados, preservando a cobertura de migração v1/v2.

- `build/e2-boons-core.log`: testes unitários e compilação desktop.
- `build/e2-boons-opengl.log`: primeira verificação gráfica do lote.
- `build/e2-boons-full.log`: suíte integrada completa e empacotamento.
- `build/e2-boons-final.log`: nova verificação gráfica e pacote após compactar o texto do Aparo no TAB.
- `build/e2-boons-native.log`: execução nativa, áudio e três modos de vídeo, todos aprovados com runtime do pacote e PATH sem Java.
- `build/e2-boons-package-content.json`: auditoria byte a byte de **370 classes e 65 recursos**, guia atualizado e runtime incluído. Os três placeholders excluídos intencionalmente em `core/build.gradle` continuam fora do JAR.

Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`, **62.549.020 bytes**.
SHA-256: `cbfd9eebe8c8277013813593c8a6145c4b2ccd149ff576eecd114e9fd63f9ae3`.

As primeiras verificações nativas dentro do sandbox estouraram o prazo em etapas diferentes, inclusive antes do primeiro log. O teste isolado de vídeo passou em 11,18s. A rodada completa fora do sandbox passou com o limite original de 20s por caso: inicialização 7,97s, áudio 4,33s e vídeo 3,57s. Os logs iniciais foram preservados em `build/e2-boons-native-{initial,second,sandbox}.log`. O verificador agora registra a saída e o tempo de cada caso e aceita um prazo explícito, mantendo o padrão de 20s. Não foi necessário alterar o jogo para essa verificação.

Arquivos centrais: `Upgrade`, `BoonState`, `BoonSynergies`, `ParryState`, `PlayerState`, `CombatEffects`, `CombatDefense`, `DivineVisuals`, `BoonPanel`, telas de combate e testes correspondentes. Ícones em `core/assets/visual/e2-boons.*`; originais e prompts em `tools/art-sources/e2-boons/`.

Não reverter a árvore de trabalho: ela contém trabalho de incrementos anteriores. Não executar instâncias Gradle em paralelo. Acesso ao cache Gradle requer a permissão habitual fora do workspace; usar JDK 21 e modo offline.

## Próxima retomada

O escopo técnico deste lote está concluído. As verificações cobrem pressão nova, remapeamento, pausas/foco, dano de chão não aparável, defesa antiga do Guerreiro, colisão/linha de visão das áreas, ausência de procs recursivos, limite das zonas, timers na retomada e reset entre tentativas; há capturas dos 25 ícones e das combinações em `build/smoke/e2-*`.

O ajuste fino continua em playtests paralelos: avaliar custo/retorno do Aparo, risco de ficar parado com Foco, leitura do fogo no chão e força dos dois pares em armas de cadências diferentes. Próximo marco: **E3**, variações de encontros/hordas e papéis de inimigos, com a entrada encenada do Carrasco e evolução da arena do Guardião. Não foi iniciado neste lote. O cozinheiro da sub-área da “2ª fase” ainda precisa de localização e recorte definidos.

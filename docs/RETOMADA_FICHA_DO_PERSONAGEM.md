# Retomada — ficha do personagem e recursos

Incremento de **29/11/2026**, após a travessia integrada (698 testes, OpenGL e
Windows aprovados). Preservar todas as alterações anteriores não commitadas;
não executar reset, checkout, clean ou commits.

## Objetivo e limites

Iniciar o inventário geral previsto com uma ficha de consulta: profissão,
arma/raridade, atributos base/permanentes/atuais, recursos e progresso. Acesso
pelo controle de dádivas (TAB inicial), sem informação permanente extra no HUD.
Não cria equipamentos trocáveis, novos itens/drops, compras ou regras de combate.
Não altera a abertura, regiões, balanceamento ou persistência dos saves.

## Marcos

| Marco | Entrega | Estado |
| --- | --- | --- |
| F0 | Definir consulta, acesso e isolamento | Concluído |
| F1 | Snapshot imutável e testes das informações | Concluído |
| F2 | Render e integração no refúgio, arena e chefe | Concluído |
| F3 | Verificações de regras/OpenGL e revisão visual | Concluído |
| F4 | Documentos, pacote Windows e conferência | Concluído |

## Contratos de retomada

- CharacterSheet é um snapshot headless, imutável, sem RNG/relógio/gravação.
  Compara base da classe/ferramenta, altar/forja permanentes e estado atual.
  Não usa o contexto histórico inicial como se fosse a progressão atual.
- Factories forRun(RunSession,CampaignProfile,SharedProgress) e
  forRefuge(CampaignProfile,SharedProgress). Demo não recebe dados de save.
  Dados de personagem incompatível ficam indisponíveis; Almas globais podem
  ser desconhecidas se o serviço ainda não estiver carregado.
- Main fornece fontes usando apenas o shared já carregado, sem chamar shared()
  ao consultar a ficha: isso evita migrações/escritas ocultas de outros slots.
- CharacterSheetView.draw(batch,shapes,font,sheet,page,footer) é stateless,
  usa os recursos da tela e tem duas páginas. Sem novos assets ou arma separada.
- BoonPanel conserva a lista padrão e suas páginas. Quando aberto, C/botão
  alterna ficha/dádivas; setas mudam página; TAB/Esc fecha. Supplier captura o
  snapshot apenas ao abrir a ficha, não a cada render.
- Refúgio abre a ficha diretamente por ControlAction.BOONS, somente caminhando.
  Não troca/dispose telas nem cria RunSession fictícia. Entrada e saída consomem
  o quadro; atributos, movimento e combate ficam congelados. Controles mantidos
  exigem liberação antes de voltar ao jogo.
- Campos Refuge: sheetOpen, sheetPage, sheet, sheetDelay, sheetReleased.
  BoonPanel: hasSheet/showingSheet/toggleSheet/boundsSheet.

## Divisão

- Root: Main/Refuge/Game/Boss, runner/Gradle, diagnóstico nativo e docs.
- character_sheet_model: CharacterSheet e testes próprios.
- character_sheet_ui: CharacterSheetView e BoonPanel.
- character_sheet_smoke: CharacterSheetSmoke, sem Gradle.
- Nenhum Gradle simultâneo; execução centralizada pelo root.

## Próxima ação

Modelo, UI e integrações implementados. `core:test` e compilação desktop/testes
gráficos aprovados: **710 testes, zero falhas/erros/ignorados** (12 testes novos
de snapshot, com cenários das nove profissões e duas ferramentas do Fazendeiro).

As primeiras execuções gráficas encontraram gravações legítimas de tutorial
na preparação/gameplay ativo da fixture. O tiro novo após fechar registra ATTACK;
o rastreamento adicional também provou a gravação de BOONS ao construir a arena,
pois a fixture já tinha aplicado sete dádivas antes do baseline da consulta.
Somente esses tópicos precisam ser preparados como aprendidos; a verificação
de isolamento também ocorre antes do tiro. Nenhuma proteção de produção foi
reduzida. Logs iniciais preservados como quick-first/second/third-attempt.log
com prefixo `build/character-sheet-`.

Revisão visual inicial: fundo da ficha tornou-se opaco para ocultar o HUD sob
o painel; estados desconhecidos usam “Não disponível”, sem expor detalhes de
carregamento. Rodapé duplicado de paginação no refúgio corrigido.

Smoke isolado aprovado com `CHARACTER_SHEET_SMOKE_OK` e
`CHARACTER_SHEET_ONLY_OK`. Capturas em `build/smoke/m8-character-*.png`, incluindo
refúgio/Fazendeiro, foice Rara/pressão de movimento e dados de campanha/demo.
Leitura revisada em 800×600. O refúgio passa a rotular explicitamente a coluna
como “Prévia”, referente ao início da próxima tentativa.

OpenGL completo aprovado com `DEMO_SMOKE_OK` e `CHARACTER_SHEET_SMOKE_OK` em
`build/character-sheet-full-gl-validation.log`, incluindo as jornadas e os
smokes anteriores. Nenhum recurso gráfico novo pertence à ficha.

**Incremento concluído.** O ZIP passou nos três diagnósticos Windows com Java
incluído, PATH sem Java externo e progresso em memória. `WINDOWS_PACKAGE_OK`
exige `PACKAGED_CHARACTER_SHEET_SMOKE_OK`; a verificação desenha as páginas de
campanha/demo e compara o progresso antes/depois. Áudio usa dispositivo nulo
OpenAL nativo, e os modos de vídeo são restaurados.

JAR, LEIA-ME e classes CharacterSheet/View/BoonPanel/Main/Refuge/Game/Boss/
ControlAction no JAR coincidem com o build atual por SHA-256. Script local:
`build/verify-character-sheet-content.ps1` (ExecutionPolicy Bypass somente no
processo da conferência, sem mudar a política do sistema).

Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.483.956 bytes**, SHA-256:
`2d6012315d108a3774438ded56d3dabc806088bd6c5c7b97083b8ae5882a15ef`.

Não há implementação pendente neste lote. Próxima ação: revisar a ficha nas
partidas do Submundo e coletar parecer sobre leitura, controles e equilíbrio.
A definição de outros itens guardáveis continua em aberto. Nenhum equipamento
trocável, novo drop, compra, região ou regra de combate foi criado nesta entrega.

Logs aprovados em build/character-sheet-{core,quick,full-gl,package,native}-validation.log
e build/character-sheet-package-hashes.log.

Pacote anterior: 62.461.736 bytes, SHA-256
`ac00fadc0d1a79fa0cb86187f923951dab4bd851d512e701f3cacd4def7ded7b`.
O autor ainda não testou a versão anterior; o aceite humano do Submundo permanece aberto.

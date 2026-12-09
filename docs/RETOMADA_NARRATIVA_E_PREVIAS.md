# Retomada — galeria e conteúdo das cenas

Incremento iniciado em **20/11/2026**, após o piloto do Guardião (596 testes,
OpenGL e Windows aprovados). Em caso de interrupção, ler esta página antes de
editar. O registro anterior é `RETOMADA_CUTSCENE_GUARDIAO.md`.

## Objetivo

Permitir rever abertura/encontro pelo menu e preparar a edição de novas cenas
por dados. Externalizar o roteiro do Guardião e identificar o ator das falas
por ID, sem depender do nome mostrado. Manter o diálogo e o comportamento
atual da campanha. A prévia não pode iniciar combate, gravar dados, conceder
ganhos ou modificar a tentativa suspensa de um personagem.

Durante a verificação, o autor respondeu ao playtest: os vídeos de referência
agora estão em `docs/`; o encontro deve começar imediatamente ao entrar na
arena e todos os falantes devem ter retratos próprios. O escopo foi acrescido
de entrada automática e retrato do Guardião. Falas condicionais, regiões e
dublagem permanecem futuras; a abertura em camadas é preservada.

## Marcos

| Marco | Entrega | Estado |
| --- | --- | --- |
| N0 | Conferir base e registrar continuidade | Concluído |
| N1 | Roteiro externo e ator lógico nas falas, com validação | Concluído: testes de lógica aprovados |
| N2 | Galeria e prévia independente da campanha | Concluído |
| N3 | Testes, inspeção gráfica, Windows e documentação | Aprovado antes do adendo abaixo |
| N4 | Pedido do playtest: entrada imediata, retrato próprio e padrões | Concluído |
| N5 | Revalidar e gerar o pacote com o adendo | Concluído |

## Base e cuidados de retomada

- Há alterações não commitadas de fornecimento, presságios e cutscene. Preservar
  todo o trabalho: não executar reset/checkout/clean nem descartar arquivos.
- `Main.setScreen` descarta a tela anterior. A volta da galeria usa fornecedores
  de telas novas, nunca uma arena/refúgio já descartado.
- `BossRoomScreen.completeIntro` grava e habilita combate no fluxo normal.
  A prévia precisa sair por um ramo próprio antes dessa cadeia.
- Checkpoints existentes e `guardianIntroState` não mudam neste incremento.
- Não repetir testes já aprovados sem nova alteração/falha/dúvida concreta.

## Estado atual e próxima ação

**Incremento concluído, incluindo o adendo do playtest.** Passaram **611 testes
de lógica, zero falhas/erros/ignorados**, testes isolados, OpenGL completo e
Windows nativo (`WINDOWS_PACKAGE_OK`). Não há implementação técnica pendente
neste lote. A próxima ação é avaliar ritmo/poses/retratos pela galeria e a
entrada automática em uma nova tentativa, mantendo a revisão humana do M6/M7.

ZIP atual: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.411.282 bytes**. SHA-256:
`eeb45308e9726e0128c6e33b62a85d24d96bd6fbaa6288d4a2c67b24c09441be`.
JAR/LEIA-ME e PNG/JSON dentro do JAR coincidem com suas fontes atuais.

- Entrada automática implementada em BossRoomScreen, sem ramo APPROACH;
  GuardianScenePersistenceTest e GuardianSceneSmoke verificam retomada e entrada.
- DialoguePortrait.GUARDIAN identifica o carregamento lazy de
  `visual/portrait-guardian.png` em ExpandedArt (propriedade/dispose deste),
  seleção da imagem inteira em GuardianSceneUi e JSON com identidade GUARDIAN.
  Catálogos/testes atualizados. PNG de 1254×1254 gerado com image_gen integrado,
  com transparência preservada; imagem inspecionada. Fonte, prompt e manifesto
  estão em `tools/art-sources/m7-guardian-portrait`.
- O smoke agora confere que o draw usa a imagem inteira do Guardião, que o
  catálogo/UI reutilizam a textura e que a fala curse troca para PROTAGONIST.
- Novas amostras dos vídeos em docs/ foram inspecionadas. Padrões registrados em
  CUTSCENES_E_ABERTURA/CAMPANHA_TECNICA/ROTEIRO_DE_MELHORIAS; README/instruções/
  arte atualizados. Abertura em camadas permanece intacta.
- Aprovados: **611 testes de lógica, zero falhas/erros/ignorados** e testes
  isolados da cena/galeria em `build/narrative-standards-scene-validation.log`.
  Capturas do Guardião e protagonista em 800×600 foram inspecionadas.
- OpenGL completo + ZIP aprovados em
  `build/narrative-standards-final-validation.log`; nativo em
  `build/narrative-standards-native-validation.log`. JAR, LEIA-ME, retrato e
  roteiro conferidos em `build/narrative-standards-package-hashes.log`.

### Histórico das verificações da galeria

`core:test` passou com **611 testes, zero falhas/erros/
ignorados**, e `lwjgl3:compileJava` compilou o desktop. O primeiro OpenGL completo
passou até a nova galeria, mas falhou na comparação do arquivo original com o
perfil temporário de leitura indisponível. A fixture agora tem snapshots
independentes de JSON durável e em memória, mantendo ambas as igualdades e zero
gravações. O teste isolado passou com `SCENE_GALLERY_ONLY_OK`.

Capturas da galeria e prévia foram inspecionadas em 800×600. O cartão da abertura
recebeu os retratos existentes sobre o fundo do Estige. O conjunto passou em
`build/narrative-preview-final-validation.log` (core, OpenGL e packageWinX64).
O nativo passou em `build/narrative-preview-native-validation.log`.

### Verificações do adendo N4/N5

```powershell
.\gradlew.bat :core:test :lwjgl3:guardianSceneSmoke :lwjgl3:sceneGallerySmoke --console=plain *> build\narrative-standards-scene-validation.log
.\gradlew.bat :lwjgl3:smokeTest :lwjgl3:packageWinX64 --console=plain *> build\narrative-standards-final-validation.log
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\verify_windows_package.ps1 *> build\narrative-standards-native-validation.log
```

Os três comandos passaram, assim como a comparação dos hashes. O diagnóstico
nativo exige a cena iniciada imediatamente, o retrato inteiro e a prévia
isolada. Não confundir com os logs anteriores da galeria.

- `CutsceneScriptJson` valida campos exatos, tipos, números finitos, limites,
  atores e estado final. `GuardianIntro` carrega `/cinematics/guardian-intro.json`
  do classpath sem Gdx; mesmo ID, ações e tempos do piloto anterior.
- `Say.actorId` / `CutsceneDirector.speakerActor()` selecionam o retrato sem
  depender de `speaker`. O construtor antigo de Say foi preservado.
- `Main.openScenes`, `SceneGalleryScreen`, `Main.openGuardianPreview` e
  `GuardianPreview.session` usam fornecedores de telas novas. Prévia tem
  sessão sem vínculo, fora da região da campanha, sem chamadas de progressão.
- `BossRoomScreen` sai da prévia antes de `finishGuardianIntro`/checkpoint;
  barreiras também em update, attack, save e finish. TutorialPanel não é criado
  na prévia: F1/H não podem modificar as dicas do personagem.
- Menu volta protegido (0,2 s + soltura). CENAS/G abre galeria; I direto para
  abertura permanece. Overlays de configurações congelam o diretor.
- Diagnóstico nativo exige `PACKAGED_SCENE_GALLERY_SMOKE_OK` e confere JSON
  pessoal/compartilhado antes/depois da prévia com roteiro incluído no JAR.

## Verificação e logs

Logs aprovados da galeria, anteriores ao adendo N4:

```powershell
.\gradlew.bat :core:test --console=plain *> build\narrative-preview-core-validation.log
.\gradlew.bat :lwjgl3:smokeTest --console=plain *> build\narrative-preview-gl-validation.log
.\gradlew.bat :lwjgl3:sceneGallerySmoke --console=plain *> build\narrative-preview-gallery-validation.log
.\gradlew.bat :core:test :lwjgl3:smokeTest :lwjgl3:packageWinX64 --console=plain *> build\narrative-preview-final-validation.log
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\verify_windows_package.ps1 *> build\narrative-preview-native-validation.log
```

Não executar builds simultâneos no mesmo diretório. Se uma sessão se perder,
consultar os logs e os processos antes de iniciar outra. O ZIP acima contém
entrada automática e retrato do playtest. Futuras mudanças de código, assets
ou instruções exigem nova geração/verificação antes de distribuí-lo.

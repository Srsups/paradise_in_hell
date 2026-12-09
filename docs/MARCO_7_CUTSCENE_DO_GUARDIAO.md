# M7 — Encontro encenado com o Guardião

Implementação de **20/11/2026**. Direção: personagens na própria sala,
entrada de sala e ações comandadas por eventos, conforme
[CUTSCENES_E_ABERTURA.md](CUTSCENES_E_ABERTURA.md). A abertura `opening-v1`
mantém seu roteiro, ilustrações e registro.

Estado de continuidade e verificações pendentes:
[RETOMADA_CUTSCENE_GUARDIAO.md](RETOMADA_CUTSCENE_GUARDIAO.md).

## Experiência do piloto

Em uma tentativa nova, a cutscene começa imediatamente ao entrar na sala do
chefe, antes de qualquer comando de combate. O protagonista parte de (240,72)
e caminha automaticamente até a marca. A entrada automática substitui a faixa
de gatilho do primeiro piloto, conforme o parecer do autor em 20/11/2026.
Retomar um checkpoint PENDING também inicia a cena automaticamente.

O protagonista caminha até a marca, olha para o Guardião e a câmera enquadra
os interlocutores. O Guardião pede uma credencial de morto; o protagonista
oferece a maldição de Zeus como documento. A conversa termina com a exigência
de uma luta e um gesto que libera um carimbo de pedra cenográfico.

As poses reutilizam as folhas atuais de caminhada/repouso e conjuração, com
armas integradas. O protagonista usa seu retrato existente; o Guardião usa
uma ilustração própria de cabeça e ombros, em vez de recortar sua animação.
O objeto usa sprites existentes. É uma primeira encenação funcional, sem
dublagem ou cenário 3D neste lote.

Enter, interação remapeada ou clique no painel revela/continua uma fala.
Cada fala tem proteção mínima de 1,5 s; revelar texto não confirma a leitura.
T alterna texto gradual/instantâneo. Espaço pausa/continua. Esc ou o botão
Pular pede confirmação, com espera de 0,2 s e soltura da entrada. Cancelar
retoma de onde parou. F1/F2/F3, áudio e consulta de dádivas suspendem a cena;
pausa da aplicação também exige retomada explícita.

Concluir ou pular aplica o mesmo estado final: protagonista no centro (240,96),
Guardião em (240,172), câmera (240,135), zoom 1. A entrada usada na confirmação
é consumida, e ataques/movimento segurados exigem soltura antes do combate.
O encontro não concede moedas, XP, dádivas, vitória ou Centelha.

## Separação da simulação

`BossRoomScreen` conserva a mesma instância e mundo com três modos:

```text
CUTSCENE → SAVE_PENDING → COMBAT
```

O movimento de entrada pertence ao roteiro de apresentação. Não altera
estamina, buffs, recargas ou métricas. Quando o diretor assume o personagem,
`stopDirectedMotion` encerra dash/escudo ativos sem restaurar seus recursos.

Durante a cena não são chamados os updates de PlayerState, BossEncounter,
RunSession, aliados, efeitos de combate ou projéteis. A callback de ataque
também tem uma barreira de modo/pausa/devolução de controle. Só o relógio de
apresentação e as entradas da interface continuam. A câmera é conservada em
resize e sobreposições. Ao descartar a arena, a execução é cancelada e seus
sons de efeito são interrompidos.

## Roteiro e eventos

O primeiro piloto usava `SceneTrigger` para detectar a passagem pela faixa,
inclusive durante um dash. Essa classe e `SceneApproach` permanecem como
componentes testados para outras cenas; o Guardião agora inicia pelo evento
de entrada na arena, sem exigir deslocamento manual.

`CutsceneScript` contém instruções imutáveis de mover, orientar, câmera,
gesto com marcador, fala, espera de evento, objeto, som e término. O primeiro
roteiro é carregado por `GuardianIntro` de `cinematics/guardian-intro.json`,
separado da tela e da abertura.

`CutsceneDirector` contém somente dados de apresentação: posições, poses,
câmera, objeto, diálogo e filas de eventos/som. O desenho apenas lê snapshots;
não cria objetos nem concede ganhos. Eventos são identificados e emitidos
uma única vez. O exemplo do piloto é:

```text
confirmou fala → aguardar término declarado da fala
fim da fala → gesto de conjuração
marcador guardian.stamp → liberar objeto
fim da queda → som de impacto
restaurar câmera → aplicar estado final → gravar → liberar combate
```

Texto revelado, leitura confirmada e término de voz são eventos diferentes.
O piloto não tem arquivos de voz: usa durações declaradas como fallback.
Uma futura integração de áudio pode chamar `signal(executionId,eventId)`;
IDs antigos, eventos desconhecidos ou duplicados são ignorados. A confirmação
precoce não elimina o fallback pendente. Esperas de eventos têm timeout e
registram a saída por timeout, sem inventar um marcador ausente.

Áudio mudo/indisponível não impede a continuação. Sons do gesto são de efeito,
sem usar o retorno booleano de GameAudio como confirmação de fim de fala.
Geometria 3D, canal real de voz, mais atores e novos retratos terão incrementos
próprios quando houver uma cena que os demande.

## Checkpoint e recuperação

`guardianIntroState` pertence à tentativa: PENDING, COMPLETED, SKIPPED ou LEGACY.
Uma tentativa nova do Submundo começa PENDING. Checkpoints antigos sem o campo
recebem LEGACY e continuam diretamente no comportamento anterior; regravar
não os converte para PENDING. Uma tentativa posterior pode apresentar a cena.

Após concluir/pular, `ProfileService.saveCheckpoint(ROOM_START)` registra o
estado na própria arena, antes de liberar a luta. O relógio/abates da sala
ainda são zero. Falha mantém SAVE_PENDING e a mesma tela/mapa/texturas, com
retry por Enter/S ou botão. Não usar Main.reachSafePoint para esse retry,
pois a troca de telas descarta a arena.

Fechar antes de gravar retoma o checkpoint de entrada e permite assistir/pular
novamente. Fechar durante o combate, depois da gravação, retoma a luta com
a cena já resolvida. Não existe serialização de posição intermediária da
cutscene ou de entidades hostis. Conclusão e pulo são idempotentes e não alteram
recibos de recompensas, progresso compartilhado ou fatos da abertura.

## Verificação e próximos incrementos

**596 testes de lógica passaram, sem falhas/erros/ignorados**, incluindo 24 novos:
13 do diretor/gatilho, oito de persistência e três da entrada/movimento.
**OpenGL completo, teste isolado da cena e execução nativa Windows aprovados.**
O conjunto registra `GUARDIAN_SCENE_SMOKE_OK` e `DEMO_SMOKE_OK`; o teste isolado
registra também `GUARDIAN_SCENE_ONLY_OK`. O executável empacotado desenha a
conversa, verifica o diretor e o retorno protegido ao combate com
`PACKAGED_GUARDIAN_SCENE_SMOKE_OK`. `verify_windows_package.ps1` exige esse
marcador e retornou `WINDOWS_PACKAGE_OK`.

O pacote usa Java incluído, áudio OpenAL nativo silenciado e perfis em memória.
Não foram alterados saves reais. O ZIP final está em
`lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`; JAR e LEIA-ME
internos foram comparados por hash com os arquivos finais.

As capturas `build/smoke/m7-guardian-scene-dialogue-800.png`,
`m7-guardian-scene-gesture-800.png`, `m7-guardian-scene-object-800.png` e
`m7-guardian-scene-save-error-800.png` foram inspecionadas. Os logs e comandos
de retomada ficam no registro de continuidade. `:lwjgl3:guardianSceneSmoke`
permite revisar só esse fluxo sem repetir todos os testes gráficos.

O aceite visual ainda depende de uma partida: continuidade das poses,
legibilidade da caixa de diálogo e ritmo entre fala, gesto e luta. Este piloto
implementa a base do primeiro encontro, sem encerrar o acabamento cinematográfico
ou o M7 maior. Os próximos ajustes podem incluir novas poses de atuação,
falas condicionais entre tentativas e produção de novas cenas. A galeria e o
adendo de entrada/retrato estão no
[registro atual](RETOMADA_NARRATIVA_E_PREVIAS.md); os resultados acima registram
a versão inicial, antes desse adendo.

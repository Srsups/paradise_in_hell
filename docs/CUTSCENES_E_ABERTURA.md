# Cutscenes e diálogos — encenação, prévias e direção visual

**Atualização de 20/11/2026:** o primeiro
[protótipo encenado no Guardião](MARCO_7_CUTSCENE_DO_GUARDIAO.md) está implementado,
com gatilho, diretor por eventos, diálogo, gesto/objeto, pulo e checkpoint.
Os 596 testes de lógica, a integração OpenGL e a execução nativa do pacote
Windows passaram. [Marcos e retomada](RETOMADA_CUTSCENE_GUARDIAO.md).
O incremento seguinte, de **20/11/2026**, acrescentou uma galeria de cenas,
prévia isolada do encontro e roteiro externo editável, com **611 testes de
lógica, OpenGL e execução nativa Windows aprovados**. Os 596 testes acima
pertencem ao piloto anterior. A revisão seguinte, solicitada pelo autor,
inicia a cena imediatamente ao entrar na arena e acrescenta retrato próprio
do Guardião; esses ajustes também passaram nos **611 testes de lógica,
testes gráficos e execução nativa Windows**, com JAR, instruções, retrato e
roteiro do pacote conferidos por hash.
[Marcos atuais e retomada](RETOMADA_NARRATIVA_E_PREVIAS.md).
Voz real, geometria 3D e novos elencos permanecem futuros. A composição da
abertura em camadas é preservada.

**Registro de direção de 27/10/2026.** Após o piloto da abertura, o autor definiu **Castlevania:
Symphony of the Night (1997) e Metal Slug** como referências para o estilo visual
e a encenação das próximas cutscenes e diálogos. Também pediu gatilhos espaciais,
sequências comandadas por eventos e uso de geometria 3D texturizada quando a
cena precisar desse efeito. **Esta é uma orientação para trabalhos futuros:
não refazer a abertura agora.**

O [piloto da abertura](PILOTO_DA_ABERTURA.md) permanece com suas ilustrações
animadas em camadas, modelo, persistência, apresentação e atlas implementados.
Essa foi a direção aprovada para produzir o piloto. Zeus clássico e esposa
grega adulta continuam como referências de identidade; nome e detalhes de
personalidade da esposa seguem abertos.
Os 412 testes de lógica passaram sem falhas ou erros; OpenGL e a execução
nativa do pacote Windows do piloto foram aprovados em 27/10/2026.

## Direção para as próximas cutscenes e diálogos

As cenas devem ser encenadas em tempo real no cenário, com personagens em
sprites, poses e ações próprias. **Symphony of the Night orienta a conversa
encenada e sua continuidade com a sala; Metal Slug orienta a expressividade,
o movimento e o humor físico.** Câmera, retratos, texto, efeitos e som ajudam
a contar a cena. O enquadramento deve funcionar na perspectiva deste jogo.

| Elemento | Direção registrada |
| --- | --- |
| Personagens na sala | Caminhar até marcas, virar para o interlocutor, respirar, gesticular, reagir e executar ações ligadas à fala |
| Animação | Sequências de quadros com antecipação, ação e recuperação; manter pés/pivôs consistentes e transições legíveis |
| Conversas | Retrato expressivo, nome, texto legível e atuação do sprite ao mesmo tempo; preservar a leitura manual e a revelação instantânea |
| Identidade de quem fala | Cada personagem que fala deve ter retrato próprio, coerente com seu visual; não usar outro personagem nem recortar o corpo para substituir o retrato |
| Objetos de cena | Props com estados e animações próprios, como um objeto que sai da mão, cai e se quebra |
| Câmera e cenário | Enquadramento da ação, profundidade e efeitos pontuais de perspectiva com planos ou geometria 3D texturizados |
| Integração | Uma condição da sala inicia a sequência, o diretor assume os atores e depois devolve o controle ao jogador |

Os vídeos agora estão em `docs/` e foram reexaminados em **20/11/2026** por
amostragem de quadros com ffmpeg 7.1, aproximadamente a cada quatro segundos.
As duas folhas de contato foram abertas para inspeção visual. As observações
abaixo são qualitativas; não medem sincronismo de áudio ou fluidez de cada
transição. Os arquivos originais não foram alterados.

| Arquivo de referência | Conteúdo observado | O que aproveitar |
| --- | --- | --- |
| videoplayback.mp4 (Castlevania, cópia local do autor) — 45,05 s, 640×360, 29,97 FPS | Richter e Drácula permanecem na sala do trono durante o diálogo; retrato e nome alternam com as falas, o texto aparece progressivamente e Drácula muda de pose perto do final | Conservar a continuidade entre arena e conversa, dar um retrato próprio a cada interlocutor e ligar momentos da fala a poses/gestos legíveis |
| videoplayback (1).mp4 (Metal Slug, cópia local do autor) — 52,11 s, 640×360, 30 FPS | Personagens e criaturas mudam de pose e reagem com o corpo inteiro; há ações encadeadas diante da máquina/criatura e cortes para um segundo cenário e de volta | Variar antecipação, ação e reação em vez de congelar os sprites; usar silhuetas e humor físico claros, com cortes quando a cena precisar |

As amostras e os metadados desta revisão ficam em
`build/video-reference-review/sotn-contact-sheet.png`,
`metal-slug-contact-sheet.png`, `sotn-metadata.log` e `metal-slug-metadata.log`.
Os hashes abaixo foram calculados novamente e coincidem com os da revisão de
27/10/2026, quando os mesmos vídeos estavam em Downloads. São referências de
direção; seus quadros não são assets do jogo.
Em 09/12/2026 os dois vídeos foram retirados do repositório, que é público, por
serem trechos de jogos de terceiros; ficam somente na máquina do autor.

Identificação das fontes locais para futuras revisões:

```text
videoplayback.mp4
SHA-256: 1df98125fcbe64a81b0dea6fdd77a42c5faa07c485c95c2008a3a53c6db6b350
videoplayback (1).mp4
SHA-256: 4c9c5420cb47f9966a969a01072eeed3009a52ae26f217a5bf54e11ee7cef719
```

A amostragem confirma escolhas de apresentação. Ela não revela o código dos
jogos originais. Os exemplos de gatilho por pixel, término de áudio e economia
de memória trazidos pelo autor serão tratados como **referências de projeto**;
a arquitetura abaixo é uma proposta nossa para Java/libGDX, sem afirmar que
cada trecho dos jogos foi implementado exatamente dessa maneira.

## Gatilhos e direção de cena — base implementada e ampliações futuras

O primeiro piloto do Guardião usava `APPROACH → CUTSCENE → SAVE_PENDING → COMBAT`
na própria `BossRoomScreen`, sem descartar a arena. **A revisão solicitada em
20/11/2026 substitui a aproximação manual: ao carregar a sala, a cena pendente
começa imediatamente.** Não é necessário andar ou cruzar uma marca para vê-la;
os deslocamentos previstos no roteiro ficam sob o controle do diretor. Depois
de concluir/pular e salvar, a luta começa normalmente. Uma cena já registrada
no checkpoint conserva sua política de retomada, sem obrigar a rever a introdução.

`SceneTrigger` e `SceneApproach` continuam disponíveis para futuras cenas que
precisem de aproximação ou cruzamento espacial. O gatilho detecta o segmento
entre posições, inclusive dash, com política para entrada já dentro da faixa;
não depende de um pixel da tela. O encontro atual passa a usar a entrada na
sala como condição. A repetição e conclusão continuam por `guardianIntroState`;
o [contrato do piloto](MARCO_7_CUTSCENE_DO_GUARDIAO.md) registra a base anterior.

`CutsceneScript` e `CutsceneDirector` já comandam movimento, orientação,
câmera, fala, gesto, marcador, espera, objeto e som. Cada ação tem ID; eventos
pertencem à execução e não dependem de desenhar um quadro. A versão editável
do encontro está descrita abaixo. Condições narrativas gerais, políticas por
personagem e novos atores serão ampliações desses contratos, conforme as cenas.

Durante a encenação o combate não atualiza: comandos de arma, IA, projéteis,
dano, coleta, relógio e Fúria ficam suspensos. Câmera, sprites e objeto da cena
continuam atualizando. Pausa da aplicação e painéis sobrepostos congelam a
sequência. O fallback declarado permite a leitura sem voz real.

`Main.setScreen()` descarta a tela anterior. A campanha mantém o encontro
como modo da própria sala; a galeria cria uma sessão isolada e retorna a uma
galeria nova. Nenhum desses fluxos tenta reutilizar um `GameScreen` descartado.

`OpeningStory`/`OpeningPlayback` continuam específicos de `opening-v1`; o novo
roteiro não muda a composição, os textos ou o registro da abertura.

### Sincronismo de fala, animação e objetos

O exemplo abaixo registra a lógica desejada pelo autor; os nomes são
ilustrativos e não constituem API implementada ou novo roteiro para Zeus:

```text
cruzou_gatilho("sala_do_trono") → assumir_controle_da_cena
fala("dialogo_x")
fim_da_fala("dialogo_x") → animar("personagem", "beber")
marcador_da_animacao("soltar_objeto") → instanciar("calice_caindo")
fim_da_animacao("calice_caindo") → tocar_som("impacto")
sequencia_concluida → aplicar_estado_final → devolver_controle
```

Separar **fim do áudio**, **texto totalmente revelado** e **confirmação de
leitura**. A condição que libera uma ação deve ser declarada pelo roteiro.
Revelar o texto instantaneamente não deve executar toda a sequência. Uma ação
ligada ao fim da voz pode acontecer enquanto o texto ainda permanece visível;
a próxima fala pode aguardar a confirmação do jogador.

Planejar um canal de voz com conclusão identificável. A interface
[Music do libGDX 1.13.1](https://github.com/libgdx/libgdx/blob/1.13.1/gdx/src/com/badlogic/gdx/audio/Music.java)
oferece listener de término. A interface
[Sound da mesma versão](https://github.com/libgdx/libgdx/blob/1.13.1/gdx/src/com/badlogic/gdx/audio/Sound.java)
não oferece esse callback; o booleano atual de GameAudio.play tampouco informa
fim de fala. O diretor deverá receber eventos do controlador de voz e dos
marcadores de animação, sem inferir conclusão pelo desenho de um frame.

Volume zero deve conservar a sequência lógica. Sem dublagem, dispositivo ou
arquivo disponível, usar duração de leitura/fala declarada e confirmação de
texto. Esperas terão limites e uma saída definida para falhas ou marcadores
ausentes. Pausa congela áudio e relógio; callbacks de uma cena cancelada são
ignorados pelo ID da execução. As cenas continuam funcionando com legendas.

### Geometria 3D no cenário 2D

Planejar planos/quads ou uma malha simples com texturas 2D, mais câmera
ortográfica ou de perspectiva conforme o efeito. Isso pode servir a um salão,
piso em perspectiva, rotação ou aproximação localizada. Personagens continuam
em sprites; colisão, navegação e gatilhos mantêm suas coordenadas 2D.

O libGDX já fornece renderização de modelos via
[ModelBatch](https://libgdx.com/wiki/graphics/3d/modelbatch). O protótipo futuro
deve separar as passagens de cenário, atores/props e interface; definir
profundidade/ordenação, transparência, oclusão e restauração do estado gráfico.
Preservar escala dos pixels e nitidez durante movimentos da câmera.

**Geometria texturizada não garante economia de memória.** Comparar custo das
texturas, chamadas de desenho, carregamento e tempo de quadro com a composição
2D equivalente. Escolher o recurso pelo efeito e pelo custo medido. A
justificativa histórica sobre memória do PS1 não está validada pelos vídeos.

### Saída, pulo e persistência

Cada roteiro terá um estado final explícito: posições, orientações, poses,
objetos, câmera, HUD, controle e fatos narrativos. Conclusão e pulo confirmado
aplicam esse estado de forma idempotente; uma recompensa, quando existir,
depende da transação de progressão, não de desenhar um gesto ou ouvir um som.
Replay é somente apresentação. Fechar no meio segue a política de retomada
definida por cena, sem registrar conclusão por acidente.

Consumir a entrada usada para avançar/pular antes de devolver o controle e
restaurar áudio, câmera e atualização do mundo. A API futura de registros deve
distinguir fatos por personagem e por tentativa/sala, preservando os estados
atuais de `opening-v1` e os desbloqueios compartilhados.

## Aceite da encenação e próximos ensaios

O primeiro protótipo na própria sala já foi entregue com o Guardião: gatilho,
aproximação, conversa, gesto, objeto por marcador e passagem ao combate. Essa
é a base histórica; a revisão atual inicia a cena pela entrada na sala.
Seu lote anterior tem verificação registrada; ritmo, atuação, retratos e
transição ainda precisam de parecer humano. A galeria facilita essa revisão
sem exigir outra travessia. O efeito de geometria 3D terá um ensaio visual
específico quando houver cena que o exija.

O aceite atual deve incluir início imediato na entrada, retomada sem repetir
o registro e retratos corretos dos dois interlocutores. Nos futuros gatilhos
espaciais, incluir também dash, reentrada e disparo único. Conservar os casos de
áudio ausente/mudo; leitura manual/instantânea; pausa/F2/Alt+Tab; marcador
ausente; pulo em qualquer etapa; falha de save; replay sem ganhos; e retorno
à arena sem dano ou tempo de combate acumulado. Produzir uma cena curta
permite medir quantos quadros/poses e quanto trabalho cada minuto exige.
O registro de **27/10/2026** era somente documental; a implementação vigente
do Guardião e a preparação das prévias são os incrementos de **20/11/2026**.

## Apresentação do piloto existente

Fundos, personagens e primeiro plano são imagens separadas, com deslocamento
suave, aproximação da câmera, respiração discreta, transições e sons. O piloto
usa SpriteBatch e uma linha do tempo própria, independente do combate. Não
exige vídeo pré-renderizado ou dublagem. Legendas acompanham o falante mesmo
com áudio silenciado.

Referências técnicas do libGDX: [animação por quadros](https://libgdx.com/wiki/graphics/2d/2d-animation)
e [ações/transformações 2D](https://libgdx.com/wiki/graphics/2d/scene2d/scene2d).
Elas explicam possibilidades do motor; o piloto atual usa OpeningPlayback e
SpriteBatch, sem depender de um sistema Scene2D de cutscenes.

O enquadramento é 16:9 com letterbox e legendas em área própria. A composição
funciona com o movimento pausado. Portais, luz localizada, som e fades sugerem
o poder de Zeus sem flashes obrigatórios de tela inteira. O humor recai sobre
sua vaidade e a burocracia do Submundo; o sequestro é uma violência de Zeus,
sem responsabilizar a esposa.

## Storyboard adotado no piloto

| Quadro | Duração | Acontecimento |
| --- | --- | --- |
| HOME — cotidiano | 6 s | O casal aparece antes da interrupção divina. O protagonista é apresentado sem impor arma ou trocar a profissão escolhida. |
| ARRIVAL — Zeus | 7 s | Zeus interrompe com pompa e anuncia que levará a esposa para o Olimpo. |
| ABDUCTION — sequestro | 7 s | A esposa recusa ser levada; o protagonista exige que Zeus a solte. |
| CURSE — maldição | 9 s | Zeus o condena a lamentar a perda repetidamente; o confronto termina e leva à transição ao Submundo. |
| STYX — despertar | 7 s | O protagonista desperta na margem do Estige, surpreso por sua jornada continuar. |
| CHARON — recepção | 9 s | Caronte comenta o problema deixado por Zeus. O protagonista pede para voltar; a cena leva ao refúgio. |

São **45 segundos na linha do tempo**, alteráveis por pausa ou avanço manual.
Falas e composição podem ser refinadas durante os testes. A maldição explica
os retornos; a **Centelha da Insurgência continua sendo conquistada somente
após o Guardião**. A abertura não entrega esse poder nem encerra o resgate.

## Controles, entradas e registro

I no menu permite assistir à abertura sem criar personagem. CENAS [G] abre a
galeria com abertura e encontro do Guardião. I no refúgio revê
a cena sem registrar progresso. Na primeira entrada de campanha de um personagem
com profissão/dificuldade confirmadas, a abertura pendente aparece antes do refúgio.
Criar ou jogar pela demo não a dispara automaticamente na demo.

Espaço pausa/continua; Enter/Próximo avança depois de 1,5 s por quadro.
Esc/Pular pede confirmação, com 0,2 s de proteção e soltura do mouse; Esc na
pergunta continua assistindo. F2 abre vídeo sem avançar a cena. Uma pausa da
aplicação pausa a apresentação; Espaço permite retomá-la.

O registro pessoal fica em cinematics, separado dos eventos da Centelha,
Caronte e tutorial. UNSEEN, COMPLETED, SKIPPED e LEGACY distinguem
pendência, conclusão, pulo e personagens anteriores ao piloto. Legados sem o
campo e com tentativas anteriores recebem LEGACY, sem fingir que assistiram.
Fechar no meio não registra conclusão. Ver/pular pelo menu ou refúgio não
concede moedas ou altera conquistas. Regras completas de identidade, falha
de gravação e retry estão no [documento do piloto](PILOTO_DA_ABERTURA.md).

## Galeria e prévia do Guardião

CENAS [G] no menu abre dois cartões de **Assistir**. Clique ou use 1/I/Enter
para a abertura e 2/G para o encontro do Guardião; Esc volta ao menu.
A abertura conserva seu atalho direto I e seu comportamento anterior.

A prévia do Guardião começa automaticamente na encenação, sem exigir caminhar
até o gatilho. Usa uma sessão separada, com a profissão do personagem atual
ou Caçador se o slot estiver vazio. Concluir ou confirmar o pulo fecha a
prévia antes de habilitar o combate e retorna a uma galeria nova. Não cria
personagem, grava checkpoint, liquida tentativa, entrega recompensa ou modifica
a tentativa suspensa. A galeria empresta imagens dos cenários já existentes.

F2, F3, O e Tab abrem os painéis existentes e congelam a cena enquanto estão
sobrepostos. F1 e H não atuam nessa prévia: o guia poderia registrar aprendizado
ou preferência no personagem. Espaço, Enter, T e Esc mantêm os comandos da
encenação. Entrar na galeria ou voltar a ela exige 0,2 s e a soltura das teclas
de navegação, do botão esquerdo e do ataque físico configurado, evitando que
um comando mantido abra outra cena. As telas de retorno são criadas novamente.

## Roteiro editável do encontro

O arquivo [guardian-intro.json](../core/assets/cinematics/guardian-intro.json)
contém falas, ações e estado final. `GuardianIntro` o carrega pelo classpath;
não há recarga durante a partida. Editar em UTF-8, reiniciar a execução e
gerar novamente o pacote para distribuir uma alteração. O ID permanece
**`guardian-intro-v1`**, assim como as identidades, tempos e estado final do
piloto. Não há mudança de esquema ou migração de saves neste incremento.

| Campo | Contrato |
| --- | --- |
| `id` | Identidade do roteiro; o carregador do Guardião exige `guardian-intro-v1` |
| `actions` | Lista ordenada de 1 a 128 ações; IDs únicos, `END` apenas na última posição |
| `type` | `MOVE`, `FACE`, `CAMERA`, `SAY`, `WAIT_EVENT`, `GESTURE`, `PROP`, `SOUND` ou `END` |
| `actor` / `actorId` | Atores lógicos suportados: `player` e `guardian`; o nome exibido não é uma identidade |
| `line` de `SAY` | `speaker`, `text` e `portrait`; `minReadSeconds` e `voiceFallbackSeconds` controlam as esperas |
| `finalState` | Posições e orientações dos dois atores, posição da câmera e zoom aplicados ao concluir/pular |

Por exemplo, `actorId: "guardian"` seleciona o ator da fala enquanto
`line.speaker: "Guardião do Tártaro"` é somente o nome mostrado. O diretor
expõe `speakerActor()` e o painel escolhe o retrato por esse ID, sem comparar
prefixos do nome. É possível revisar uma fala ou o nome exibido sem trocar o
falante. O retrato do Guardião é uma ilustração própria, junto ao retrato
existente do protagonista. `DialoguePortrait.GUARDIAN` resolve a imagem inteira
`visual/portrait-guardian.png`, carregada sob demanda e mantida em cache por
ExpandedArt. Fonte, prompt e manifesto estão em
[m7-guardian-portrait](../tools/art-sources/m7-guardian-portrait/manifest.json).

Para novas cutscenes e revisões, cada personagem com fala deve ter um retrato
próprio associado a seu ID lógico e usar esse retrato em `line.portrait`.
Nome, retrato e corpo devem representar o mesmo personagem; uma imagem de
outro ator ou um recorte de corpo não atende ao aceite visual. O elenco atual
de NPCs já tem retratos próprios. Essa regra não muda agora a composição do
piloto da abertura em camadas, preservada pelo pedido anterior do autor.

O parser rejeita campos desconhecidos, repetidos ou ausentes, tipos incorretos,
atores/direções/enums inválidos e valores numéricos não finitos. Há limite de
131.072 caracteres para o JSON, 100 para IDs/nomes e 600 para o texto da fala.
Durações e velocidades são positivas; o tempo mínimo de leitura e o instante
do marcador podem ser zero, e o marcador deve caber na duração do gesto.
`WAIT_EVENT` sempre declara timeout. Esses limites validam dados; não criam
novos clipes, atores ou recompensas por edição do arquivo.

Ao alterar ações, manter as ligações entre `markerId` e `eventId` e entre o ID
da fala e seu evento `.voice-ended`. Revisar o estado final e testar também
pulo, pausa e retomada antes de incorporar a alteração. O roteiro conserva
o fallback de leitura, sem acrescentar áudio real, falas condicionais,
geometria 3D ou região. Galeria, dados, entrada imediata e retratos passaram em
611 testes, OpenGL completo e Windows nativo. Logs e hashes estão no
[registro atual](RETOMADA_NARRATIVA_E_PREVIAS.md).

## Continuidade do trabalho

O autor pediu para conservar o piloto agora. Avaliações de ritmo, poses,
recortes, câmera, legendas e sons podem orientar uma revisão futura, que deverá
seguir a direção de sprites e eventos registrada acima. O protótipo encenado
já existe no Guardião; a galeria e o roteiro externo permitem sua revisão.
O passo atual ajusta o início e a identidade visual do Guardião.
Depois da verificação técnica, recolher parecer
de ritmo, leitura e passagem à luta junto aos playtests do Submundo.
As opções de vídeo, remapeamento e tamanho do HUD têm incrementos próprios já
entregues. O ajuste atual cobre a entrada imediata e o retrato do Guardião;
voz real, novos atores/atuações, falas condicionais e perspectiva 3D dependem
das próximas cenas. O M7 maior e a revisão humana do M6 continuam abertos;
a abertura não será refeita agora.

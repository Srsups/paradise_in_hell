# Design do jogo — versão completa

Documento de trabalho iniciado em 07/10/2026. As decisões confirmadas vêm da
conversa com o autor; propostas de conteúdo e números servem para discussão e
playtests. Este documento descreve a campanha planejada, ainda em desenvolvimento.

**Revisão de prioridades em 30/11/2026:** desenvolver impacto do combate,
Centelha jogável e escolhas de build antes de multiplicar conteúdo/regiões.
Playtests correm em paralelo ao desenvolvimento e informam os lotes seguintes.
[Sequência vigente E1–E6](ROTEIRO_DE_MELHORIAS.md#sequência-atual-de-desenvolvimento)
e [análise do feedback](ANALISE_DO_FEEDBACK_2026_11.md). O primeiro lote de
[impacto e leitura de E1](E1_IMPACTO_DO_COMBATE.md) está implementado; o restante
do conteúdo continua sendo entregue nos lotes abaixo. A [ativação piloto da Centelha](E2_CENTELHA_JOGAVEL.md)
também está implementada, com validação em [marcos de retomada](RETOMADA_E2_CENTELHA.md). A campanha
completa e as regras confirmadas abaixo permanecem; Early Access está em avaliação.

**Atualização de 08/12/2026 — E4 implementado e tecnicamente verificado:**
[Pacto de Caronte e Passo da Travessia](E4_PACTO_E_TRAVESSIA.md), aprovado pelo
autor. Antes de Cinzas/Sombras, Caronte propõe um risco limitado àquela sala:
inimigos causam 25% mais dano. Cumprir as três metas e sair vivo conquista 15
Óbolos extras fixos, sem multiplicar esse bônus pela dificuldade, e uma escolha
lateral permanente para o personagem. Recusar é viável, é gravado e volta à rota.

O Passo da Travessia é gratuito na última página do altar: dash de 0,1875 s
em troca de recarga de 1,5 s, contra 0,15 s/1 s no Normal. Velocidade e estamina
são iguais e não há invulnerabilidade adicional. A escolha pode voltar a Normal,
vale para novas runs e é bloqueada enquanto há checkpoint/liquidação pendentes.
O estilo é pessoal; a demo usa Normal e retomar conserva o snapshot da tentativa.

Oferta, decisão e recompensa têm consumo persistido, sem material extra,
moeda nova ou troca da profissão fixa. O desbloqueio confirmado sobrevive à
morte posterior; morrer antes de sair vivo falha o pacto. Os 877 testes do
incremento E3 são históricos. E4 passou em **910 testes unitários, sem falhas,
erros ou ignorados, OpenGL focado/completo e execução nativa Windows**; validação própria em
[RETOMADA_E4_RISCO_E_ESCOLHAS.md](RETOMADA_E4_RISCO_E_ESCOLHAS.md).
E5 será a consolidação visual/sonora e revisão do recorte da demo; playtests
de risco/recompensa e utilidade do estilo continuam em paralelo.

**Atualização de 03/12/2026:** [três dádivas e duas combinações de E2](E2_DADIVAS_E_SINERGIAS.md)
estão implementadas e tecnicamente verificadas. Aparo de Atena, Rastro de Héstia e
Foco de Apolo ampliam o catálogo para **25 dádivas**; Maré do Estige e Tempestade
de Cinzas ativam ao reunir os componentes. A consulta Tab oferece Combinações/J.
E3 começou pelo lote de suporte/chegada descrito a seguir; o controlador foi
acrescentado no segundo lote. Composições de encontros estão implementadas
no terceiro lote; a arena do Guardião está tecnicamente verificada no quarto.
O incremento passou em **801 testes unitários sem falhas, OpenGL focado/completo
e execução nativa do pacote Windows em 03/12/2026**. Playtests humanos de
equilíbrio, ritmo e leitura continuam pendentes e ocorrem em paralelo.

**Atualização de 06/12/2026 — primeiro lote E3:**
[Arauto do Tártaro e entrada encenada do Carrasco](E3_ARAUTO_E_ENTRADA_DO_CARRASCO.md)
implementados e tecnicamente verificados: 824 testes unitários sem falhas,
OpenGL focado/completo e execução nativa do pacote Windows aprovados.
O Arauto oferece um alvo prioritário: protege até dois comuns/tanks próximos,
por tempo limitado, sem cura, aceleração ou empilhamento. Surge apenas nas
ondas normais da campanha, contando como Comum e preservando as três metas.
Os quatro bandos homogêneos e suas pausas continuam sem novas variantes neste
lote. O Carrasco chega depois da fala do Guardião com retrato, voo e pouso sem
dano; Esc pula a encenação e preserva o encontro. Novas partidas usam
`submundo-2026-12-06-encontros-r1`, sem mudar os schemas de save/fingerprint.
**E3 não está encerrado:** o controlador veio no segundo lote abaixo e as
composições estão no terceiro lote. A arena do Guardião na segunda fase está
no quarto lote, descrito abaixo.
O cozinheiro ainda depende da localização
da sub-área pedida. Playtests humanos continuam em paralelo.

**Atualização de 07/12/2026 — segundo lote E3, iniciado em 06/12:**
[Destilador do Estige](E3_DESTILADOR_E_CONTROLE_DE_TERRENO.md), tecnicamente
verificado: 844 testes unitários sem falhas, OpenGL focado/completo e execução
nativa do pacote Windows aprovados. Lança uma ânfora
para criar poça de duração limitada numa marca fixa. O aviso de 1,5 s e a
validação de fuga permitem sair andando mesmo com a guarda do Guerreiro. O
perigo de chão não pode ser defendido/aparado; não causa lentidão ou atordoamento.
Até dois campos compartilham a recarga de dano, sem somar impactos sobrepostos.

No lote 2, o papel usou slot Comum de onda normal da campanha, após 30 s, chance inicial de
14%, máximo um vivo/um por onda. Divide o limite de seis fontes à distância/dois
por onda com arqueiros. O Arauto não o protege; morte, descarte ou saída da tela
cancelam seus campos imediatamente. As janelas dos bandos suspendem o ataque e
limpam poças. A chegada do Carrasco e os menus congelam seus relógios.

Corpo/ânfora integrados e sprites de aviso, poça e projétil têm fontes próprias
em `tools/art-sources/e3-distiller/`. Metas e saves são preservados; tentativas
novas usam `submundo-2026-12-06-terreno-r1`. A arte/pressão continuam sujeitas aos
playtests paralelos. As composições são o terceiro lote abaixo; a evolução da
arena do Guardião está tecnicamente verificada no quarto lote.

**Atualização de 07/12/2026 — terceiro lote E3, implementado e tecnicamente verificado:**
[composições de encontros](E3_COMPOSICOES_DE_ENCONTROS.md). Famílias de três
ondas normais organizam a Patrulha, Escolta do Arauto, Vigília dos Arqueiros,
Destilaria e Revoada das salas da Ninhada. Os grupos começam gradualmente,
inclusive com apenas um slot por onda no início. Não há geração antecipada,
aumento de tamanho/intervalo ou mudança na lista de tipos após a assistência
às metas.

Cada tentativa/sala tem um baralho próprio. As quotas de papéis são consumidas
quando um inimigo aparece de verdade; papéis indisponíveis ficam básicos.
Faixas de aproximação acompanham a câmera para os novos spawns e buscam pontos
fora da tela e navegáveis quando há estruturas. Os inimigos existentes
continuam em suas posições. As capacidades dos rápidos e dos especialistas
são preservadas, com restrições para evitar acrescentar Arauto e Destilador
juntos ou controlador numa onda já pressionada por rápidos.

Ninhada acrescenta Revoadas ao baralho e Vigília aumenta a presença de arqueiros.
Procissão conserva a variação mais pesada dos tipos. Os quatro bandos
homogêneos, suas pausas e formação atual permanecem. Não há nova arte nem HUD.
O sorteio por slot dos lotes históricos é substituído na campanha pelas quotas
planejadas; a demo conserva o comportamento anterior. A revisão nova é
`submundo-2026-12-07-composicoes-r1`, mantendo metas, schemas e checkpoint seguro.
**862 testes unitários sem falhas, erros ou testes ignorados, OpenGL
focado/completo e execução nativa do ZIP Windows auditado aprovados.** Equilíbrio
e variedade continuam avaliados em partidas paralelas. A arena do Guardião na
segunda fase está no quarto lote abaixo; E3 inteiro permanece aberto.

**Atualização de 07/12/2026 — quarto lote E3, implementado e tecnicamente verificado:**
[arena do Guardião](E3_ARENA_DO_GUARDIAO.md). Ao chegar a metade da vida ou menos,
o chefe ativa selos nas bordas, alternando laterais e extremidades a cada aviso.
Cada círculo tem raio 22: avisa por 2,4 s, fica ativo por 3 s e descansa por
2,2 s. O centro fica livre dos novos selos; os demais ataques continuam valendo.
Os círculos têm dano base 10 escalado pela entrada e compartilham a recarga de
0,8 s. O perigo não permite parry/escudo frontal, respeitando resistências e
proteções existentes. Não aumenta os atributos dos quatro ataques anteriores.

O salto inteiro, incluindo recuperação, cancela os selos e preserva o dash de
esquiva. Ao retomar, a próxima orientação começa com aviso completo. O
Guerreiro com guarda consegue sair andando sem bônus. Pausas/foco e cutscenes
não avançam o ciclo; morte/encerramento limpam o perigo. Estado local, sem
RNG, save novo, obstáculo físico ou contador permanente. O visual reutiliza
sprites em âmbar/vermelho sob os atores. A revisão de novas tentativas é
`submundo-2026-12-07-arena-r1`; schemas 3/2/1/1 permanecem.

**877 testes unitários aprovados, incluindo 15 novos, sem falhas, erros ou
testes ignorados. OpenGL focado/completo e execução nativa Windows aprovados.**
O ZIP teve 409 classes, 69 recursos, guia e runtime conferidos. As provas dos
lotes anteriores permanecem históricas. Equilíbrio e leitura continuam nos
playtests paralelos. E3 permanece aberto ao aceite humano. Nesse fechamento,
E4 ficou para o incremento seguinte; a implementação de 08/12 está descrita
acima. O cozinheiro com mezzaluna aguarda a localização da sub-área.

## Decisões confirmadas

| Tema | Direção escolhida |
| --- | --- |
| Gênero | Roguelite 2D de hordas, com progressão narrativa |
| Referências | Combinações de poderes e hordas; travessia por fases, NPCs e chefes |
| Combate principal | Mira pelo mouse e ataques da arma escolhida ao segurar o botão esquerdo |
| Protagonista | Um mortal comum que decide enfrentar os deuses |
| Motivação | Resgatar a esposa, raptada por Zeus para ser sua concubina |
| Jornada | Buscar um item ou poder no submundo e alcançar o Olimpo |
| Poder buscado | Centelha da Insurgência: permitirá ferir deuses; conquista narrativa permanente e piloto de ruptura jogável em E2 |
| Desfecho principal | Confrontar Zeus e completar a história |
| Tom | Sátira, humor leve e ação frequente |
| Estrutura de tentativa | Percorrer a jornada inteira, com duração aproximada de 30–40 minutos |
| Morte | Reiniciar a jornada, preservando avanços de história e desbloqueios |
| Melhoria da forja | Permanente no personagem, incluindo raridade, bônus e poder após morte e entre runs |
| Material da forja | Uma unidade por andar/região por save; estoque e região premiada persistem entre runs |
| Profissão com muita sorte | Usa somente socos; sorte favorece drops, eventos e dádivas superiores |
| Categorias de dádivas | Comum, Rara, Épica e Mitológica conforme a força dos efeitos |
| Explicação do retorno | Zeus amaldiçoa o protagonista para prolongar o sofrimento; ele aproveita o retorno após a morte para continuar a busca |
| Dificuldade do personagem | Fácil, Média ou Difícil, escolhida e fixada na criação do save; maior desafio dá melhores recompensas |
| Nova profissão Épica | Fazendeiro: ancinho em estocada e troca para foice com corte circular completo |
| Acesso ao Fazendeiro | Desafio de NPC com probabilidade de encontro por run |
| Dádivas por andar | Mais opções gerais e ao menos uma exclusiva de cada região |
| Apresentação | HUD essencial com barra de XP, nova tipografia, diálogos com retratos, sprites/animações próprios para classes, inimigos e poderes |

Essas novas direções foram confirmadas em 13/10/2026. O M1 foi implementado
em 14/10/2026: HUD essencial, visibilidade sonora do Carrasco, revisão do Guardião
e métricas do encontro. O M2 também está implementado: dificuldade fixa e moedas
por modo. O M3 piloto entrou em 15/10/2026 com fontes, sprites direcionais,
efeitos e conversa com retrato de Caronte. O M4 entrou em 22/10/2026 com sete
dádivas novas e três compras do altar. O M5 entrou em 23/10/2026 com Camponesa,
missão persistente e Fazendeiro Épico: 290 testes unitários, OpenGL e pacote Windows
aprovados. Playtests/balanceamento continuam; o M7 maior segue em aberto e parte do M6
foi antecipada. [Entrega do M4](MARCO_4_DADIVAS_E_ALTAR.md) e
[entrega do M5](MARCO_5_FAZENDEIRO.md).
O lote de diálogos do M6 entrou em 23/10/2026: expressões e falas condicionais de
Caronte, Ferreiro e Camponesa, com leitura compartilhada. O lote passou em 302
testes unitários, OpenGL e execução nativa do pacote Windows. O M6 geral segue em
andamento, com o [lote de dano/morte](MARCO_6_DANO_E_MORTE.md) aprovado em 320 testes,
OpenGL e pacote Windows. Em **25/10/2026**, o lote de
[cenários e rotas](MARCO_6_CENARIOS_E_ROTAS.md) acrescentou cinco temas e passagem
animada, com **336 testes de lógica/0 falhas, integração OpenGL e execução nativa
do pacote Windows aprovados**. O M6 continua em revisão humana.
Em **27/10/2026**, o primeiro incremento do M7 implementou tutorial contextual,
guia por F1 e desfecho da Centelha da Insurgência, **implementados e verificados**. O autor
aprovou o nome e sua função de permitir ferir deuses; este lote registra somente
a conquista narrativa, sem efeito nos atributos ou combate.
Os **372 testes de lógica passaram sem falhas**, incluindo 36 novos: 18 de
persistência, 11 do guia e sete da história. **Integração OpenGL aprovada**;
**execução nativa do pacote Windows aprovada** em 27/10. Playtests humanos continuam pendentes.
[Entrega do incremento](MARCO_7_TUTORIAL_E_CENTELHA.md).
[Entrega do lote](MARCO_6_DIALOGOS_E_NPCS.md).
A dificuldade fixa e o desbloqueio por NPC foram esclarecidos pelo autor.
Multiplicadores iniciais estão em [MARCO_2_DIFICULDADES_E_ECONOMIA.md](MARCO_2_DIFICULDADES_E_ECONOMIA.md).
A missão do M5 já está implementada; próximos conteúdos e acabamento da região
seguem o [roteiro de melhorias](ROTEIRO_DE_MELHORIAS.md).

Os 30–40 minutos são uma meta para uma tentativa bem-sucedida. Tentativas que
terminam em morte podem ser curtas. Conversas opcionais, pausa e escolhas podem
alongar o tempo real da sessão. A campanha termina por cumprir seus objetivos e
derrotar o chefe final; a duração não concede vitória automaticamente.

## Experiência pretendida

O protagonista usa poderes emprestados, itens e rivalidades divinas para atravessar
o caminho até Zeus. A força cresce durante cada tentativa, mas o mortal continua
dependendo de suas escolhas, da mira e do posicionamento para vencer.

A história avança mesmo após derrotas: NPCs reconhecem encontros anteriores,
informações descobertas continuam disponíveis e novas possibilidades são abertas.
Uma tentativa seguinte deve oferecer tanto uma nova combinação de poderes quanto
uma chance de descobrir algo sobre os personagens e o resgate.

## Ciclo de uma tentativa

```mermaid
flowchart TD
    A[Refúgio: conversar e preparar a tentativa] --> B[Partir com a profissão do save]
    B --> C[Arena de combate]
    C --> D[Recompensa e escolha de caminho]
    D --> E[Próxima arena ou encontro com NPC]
    E --> C
    D --> F[Chefe da região]
    F --> G[Próxima região]
    G --> C
    F --> H[Zeus na região final]
    H --> I[Resgate e conclusão da história]
    C --> J[Morte]
    F --> J
    H --> J
    J --> K[Registrar história e desbloqueios]
    K --> A
```

O retorno após a morte acontece no refúgio. A explicação escolhida é uma maldição
de Zeus, criada para fazer o protagonista sofrer eternamente com a perda da esposa.
O protagonista aproveita esse retorno para tentar novamente, aprender e conseguir
novos recursos e aliados. Os NPCs lembram dos encontros entre tentativas.

O poder procurado no Submundo foi definido pelo autor em 27/10/2026 como a
**Centelha da Insurgência**, que permitirá ferir os deuses e abre o próximo arco.
Vencer o Guardião na campanha conquista esse avanço permanente por personagem.
Neste incremento ela não concede bônus de combate. A aplicação jogável contra
deuses pertence à expansão; nome e função narrativa já estão definidos.

Depois da vitória, Caronte e protagonista escolhem retornar voluntariamente ao
refúgio para preparar a ascensão. A maldição continua explicando o retorno após
morte. O desfecho avisa que a continuação está em desenvolvimento; resgate e
confronto com Zeus ainda não são conteúdo jogável. A descoberta e a leitura
permanecem no save, com consulta por V no refúgio ou C no resultado.

## Progressão durante a tentativa e entre tentativas

| Elemento | Ao passar para a próxima arena | Após morrer e iniciar outra tentativa |
| --- | --- | --- |
| Nível, XP e dádivas escolhidas | Mantidos | Reiniciados |
| Vida e estado de combate | Mantidos; descanso pode oferecer recuperação | Reiniciados conforme os atributos iniciais |
| Itens temporários e consumíveis | Mantidos | Reiniciados |
| Moeda para compras da tentativa | Mantida | Reiniciada; regra exata ainda a definir |
| Profissão e arma inicial | Fixas para o save; Fazendeiro alterna ancinho/foice por Q e mantém a ferramenta entre salas | Mantidas; Fazendeiro começa com ancinho; outra profissão exige outro save |
| Dificuldade implementada | Fixa para o save, sem troca no meio da tentativa | Mantida; personagens antigos assumem Média |
| Desafio da Camponesa | Aceitação e semente mantidas no personagem | Aceitação/semente persistem; conclusão libera novos Fazendeiros em todos os saves |
| Armas futuras desbloqueadas | Disponíveis conforme as regras da profissão | Permanecem disponíveis; catálogo e regras ainda a definir |
| Informações e eventos de história | Mantidos | Permanecem registrados |
| Centelha e leitura do desfecho | Conquista e recarga preservadas entre salas; leitura permanece por personagem | Conquista permanece e habilita a ruptura; recarga pronta na nova tentativa |
| Dicas aprendidas e preferência H | Mantidas por personagem | Mantidas; F1 continua disponível para consulta |
| Óbolos e atributos comprados no refúgio | Atributos mantidos; Óbolos da travessia guardados no retorno | Saldo e compras preservados |
| Relações e encontros com NPCs | Atualizados pelos eventos | Memória dos encontros preservada |
| Fragmentos de Forja | Guardados imediatamente no save | Mantidos até gastar |
| Região que já concedeu fragmento | Bloqueada no save | Continua bloqueada mesmo após gastar; outra região tem limite próprio |
| Raridade/poder da arma forjada | Mantidos | Mantidos permanentemente no save |
| Arena e caminho em andamento | A tentativa continua | A travessia começa novamente |

O autor confirmou atributos permanentes comprados no refúgio, separados das
dádivas que reiniciam. O protótipo usa Óbolos e fontes/custos provisórios:
abates, chefe, baús e um presente inicial de Caronte. Há cinco níveis por atributo
para limitar crescimento. A economia e o balanceamento ainda precisam de playtests.

O autor também pediu baús aleatórios durante a tentativa, com cura e benefícios.
O protótipo oferece vida, XP, estamina e Óbolos em locais alcançáveis. Regras:
[REFUGIO_E_PROGRESSAO.md](REFUGIO_E_PROGRESSAO.md). Desbloqueios de armas, itens e
outras opções permanentes continuam em discussão.

## Proposta de regiões para a primeira campanha

| Região | Função na jornada | Duração ativa proposta, incluindo seu chefe |
| --- | --- | --- |
| Submundo | Conhecer aliados, buscar o poder e aprender as escolhas de caminho | 9–12 min |
| Ascensão ao Olimpo | Explorar rivalidades, combinar poderes e enfrentar ameaças mais complexas | 9–12 min |
| Olimpo | Enfrentar as consequências das escolhas e chegar ao confronto com Zeus | 12–16 min |

Total proposto: 30–40 minutos de combate e travessia. Nomes finais, quantidade de
arenas, chefes intermediários e distribuição de encontros ainda serão definidos.

Como ponto de partida, cada região terá arenas conectadas, uma área de descanso
ou encontro e um chefe principal. Rotas alternativas devem mudar as recompensas
e o risco da tentativa, mantendo sua duração dentro de uma faixa semelhante.

A primeira versão comercial proposta terá três regiões e três chefes principais,
incluindo Zeus. Esse recorte é uma proposta de escopo, ainda sujeita à discussão.

## Regras de combate confirmadas nesta revisão

- A geração por fase será contínua, aleatória ou em hordas do mesmo tipo, sem
  uma quantidade total fixa de inimigos nem prazo de encerramento.
- Cada tipo dará XP específico conforme sua dificuldade: valores iniciais de
  1 para comum, 2 para rápido e 5 para tank, sujeitos a balanceamento.
- Liberar acesso ao chefe exige todas as metas de abate por tipo. Exemplo escolhido:
  40 comuns, 30 rápidos e 8 tanks. Um tipo não compensa a meta de outro.
- O jogador poderá seguir assim que cumprir as metas, com inimigos ainda vivos.
  Não precisa localizar ou eliminar inimigos fora da tela.
- Inimigos devem contornar estruturas para continuar perseguindo o jogador.
- Na criação de um save, o narrador pergunta a profissão uma única vez. Ela muda
  a arma e as bases de atributos: arco, espada, pistola ou socos no protótipo. Outra
  profissão exige outro save. Caçador, Ferreiro, Vigilante, Apostador, Feiticeira, Sacerdote, Necromante, Guerreiro e Fazendeiro
  são profissões implementadas com nomes/valores provisórios.
- O Apostador luta com socos em um alvo e tem sorte elevada. O protótipo usa 4×,
  favorecendo material, encontro com ferreiro e categorias superiores de dádivas.
- Dádivas têm categorias Comum, Rara, Épica e Mitológica conforme seu poder, com
  pesos distintos no sorteio. São categorias de efeitos, separadas dos níveis de repetição.
- Dádivas de atributos base e compras permanentes usam percentuais sobre as bases
  da profissão, preservando dano fracionário. Bônus de XP, cura e poderes específicos
  mantêm suas regras próprias.
- Uma dádiva temporária de ímã facilita a coleta dos cristais de XP.
- Vida e dano dos inimigos crescem linearmente pelo tempo total da tentativa e
  pela dificuldade da sala; o dano já causado aos inimigos é preservado.

## Combate, itens e encontros

Manter a arma principal com mira manual. Dádivas automáticas, como a aura de
Poseidon e a Égide já existentes, compõem a construção do personagem. A combinação
entre arma, poderes, dash e posicionamento deve ser o centro do combate.

Propostas para as arenas:

- Cumprir metas de abate por tipo, liberando a passagem sem encerrar as hordas pelo relógio.
- Eliminar um inimigo de elite enquanto controla a horda.
- Escolher um desafio opcional para obter uma recompensa melhor.
- Derrotar um chefe com ataques sinalizados, intervalos de reação e fases próprias.

Ao concluir uma arena, permitir recolher as recompensas antes de sair. Evitar que
a mudança de fase descarte experiência sem que o jogador compreenda a consequência.

Itens temporários podem modificar ataques ou oferecer recursos limitados; armas
e artefatos narrativos podem ter desbloqueios permanentes. O catálogo e seus efeitos
serão definidos após validar a primeira região.

NPCs devem oferecer consequências jogáveis: informação, troca, favor, desafio ou
uma escolha que altere a rota. Conversas principais serão curtas, em locais seguros,
com detalhes opcionais para quem quiser explorar mais a história.

## Variedade entre tentativas — desenvolvimento futuro

O autor pediu diferenças de gameplay entre runs para sustentar a vontade de
repetir. O encontro com o Ferreiro Errante foi implementado: 3% base por tentativa,
material persistente com 1,5% base por mini-boss e forja permanente. O mini-boss
tem giro e pedras, sem ataque de movimento, entre hordas. O limite é um fragmento
por região por save, mesmo após gastar, morrer ou repetir a região.
O Apostador tem sorte 4× e dádivas superiores mais frequentes; a seleção por
categorias já cria diferenças entre runs. Regras:
[FERREIRO_E_MINI_BOSS.md](FERREIRO_E_MINI_BOSS.md) e
[SORTE_E_RARIDADE.md](SORTE_E_RARIDADE.md).

Cinzas oferece um baú de recuperação/moeda; Sombras oferece uma dádiva extra
Rara ou superior. Cada sala sorteia um evento de hordas, mantido ao reabrir a rota
e apresentado antes da entrada. O protótipo registra a forja permanentemente no save.
Regras: [ROTAS_DO_SUBMUNDO.md](ROTAS_DO_SUBMUNDO.md).

O M5 acrescentou a Camponesa das Cinzas: 10% base por tentativa, ou 40% para o
Apostador, em encontro opcional seguro após liberar a passagem do Estige.
Aceitar, obter uma semente garantida de um Carrasco e vencer o Guardião do Submundo
libera o Fazendeiro para novos personagens. Aceitação/semente são pessoais e
persistem entre mortes, abandonos e sessões; a recompensa é compartilhada e não
gasta moedas. J consulta o diário no refúgio e Tab mostra o objetivo aceito.

Os sistemas abaixo permanecem como propostas de conteúdo:

- Encontros sorteados com NPCs, escolhas e efeitos no caminho ou nas recompensas.
- Ampliar as recompensas e desafios próprios das rotas, a partir de Cinzas e Sombras.
- Ampliar os eventos de hordas com modificadores de arena e inimigos de elite que
  exijam mudar o posicionamento.
- Sinergias e condições nas dádivas que favoreçam construções diferentes dentro
  da mesma profissão, já que ela permanece fixa para o personagem.
- Eventos narrativos que abram novas possibilidades conforme o progresso do save.

Testar se o encontro com o ferreiro, as recompensas distintas e os eventos mudam
as decisões na primeira região e só então ampliar o catálogo. Variedade precisa oferecer
escolhas com consequências; trocar cores ou aumentar números tem alcance limitado.

## Adições futuras registradas em 01/12/2026

Pedidos do autor registrados em 01/12/2026. Aparo e duas combinações foram
implementados e tecnicamente verificados em E2 em 03/12. A entrada encenada do
Carrasco foi implementada e tecnicamente verificada no primeiro lote E3 de 06/12. O
cozinheiro permanece planejado. Os playtests continuam em paralelo.

### Cozinheiro com mezzaluna

Novo **sub-boss cozinheiro**, encontrado em uma **sub-área da 2ª fase**, portando
uma **mezzaluna** e usando um **golpe giratório**. É um encontro distinto do
Carrasco atual e do chefe principal. Nome, demais padrões, atributos, acesso e
recompensas ficam para o planejamento dessa área.

Manter “2ª fase” como localização pedida: ainda não foi definido se corresponde
a uma sala, região ou outro trecho da campanha. Não atribuir automaticamente
à Ascensão nem à segunda fase da luta do Guardião.

### Entrada encenada do Carrasco

**Implementado e tecnicamente verificado no primeiro lote E3 de 06/12/2026:** o Carrasco
do Tártaro é **jogado/arremessado para dentro da tela** ao surgir, acompanhado
pela fala do Guardião pedida originalmente:

> Quem ousa causar esse tumulto todo no meu território? Ei você, vai lá resolver isso

A fala usa o retrato do Guardião, conforme o padrão de diálogos. A apresentação
congela o combate e segue diálogo, voo de 0,7 s e pouso de 0,45 s sem dano; o
combatente nasce ao final. Esc pula para o pouso, sem cancelar o encontro ou
conceder recompensas. O arremesso não é um ataque de movimento. A atuação
piloto pode receber poses exclusivas no acabamento. [Contrato e critérios do
lote](E3_ARAUTO_E_ENTRADA_DO_CARRASCO.md).

### Dádiva de parry — aparar

**Implementado em E2:** Aparo de Atena é uma dádiva Épica, limite 1, para
Ferreiro, Guerreiro, Apostador e Fazendeiro (ancinho/foice), usando a arma ou
os punhos. A Feiticeira apara com escudo mágico. Usa Defesa/GUARD, botão direito
por padrão, respeitando o remapeamento. A janela de 0,18 s absorve um impacto
frontal em 120°, sem aparar ataques de chão; custa 15 de estamina, devolve 8
no sucesso e recarrega em 1,8 s. A defesa mantida e o revide raro do Guerreiro
conservam suas funções. [Contrato e verificação técnica](E2_DADIVAS_E_SINERGIAS.md).

### Dádivas melhoradas pela combinação

**Implementado em E2:** Correnteza de Poseidon + Eco do Estige ativa **Maré do
Estige**, acrescentando pulso imediato junto ao personagem ao dashar, enquanto
preserva o eco atrasado na origem e compartilha sua recarga. Faísca de Zeus +
Brasa de Héstia ativa **Tempestade de Cinzas**: um acerto direto em alvo já
queimando consome a queimadura e causa explosão. Os pares são automáticos,
sem sorteio adicional; Tab → Combinações/J mostra componentes e estado.

Rastro de Héstia deixa fogo na origem do dash; Foco de Apolo recompensa ficar
parado antes de acertar a arma. As três novas dádivas têm limites e recargas
próprios. Checkpoints v3, jogador v2, dádivas v1 e aparo v1 conservam seus
estados com leitura dos legados; morrer e iniciar outra tentativa limpa esses
poderes temporários. A revisão usada no lote E2 foi
`submundo-2026-12-03-dadivas-r1`. Regras completas e resultados da verificação estão
no [documento de E2](E2_DADIVAS_E_SINERGIAS.md). Outros pares continuam futuros.

## Direção narrativa proposta

O humor pode surgir da vaidade dos deuses, de disputas de prestígio, de favores
cobrados e da indignação prática do protagonista. Sua jornada cresce de uma
questão pessoal até um conflito com a organização do Olimpo.

### Maldição de Zeus e encontros com Caronte

A premissa da maldição foi escolhida pelo autor. Zeus pretende perpetuar o sofrimento
do marido; a persistência do mortal transforma o castigo em oportunidades para
desafiar o próprio Zeus. O motivo dos retornos deve aparecer cedo, para o jogador
compreender a ligação entre história e repetição das tentativas.

Regras propostas para desenvolver essa premissa:

- O protagonista ainda sofre dano, perde combates e morre. A maldição o faz retornar.
- O crescimento entre tentativas vem de aprendizado, desbloqueios e relações,
  com regras próprias para recursos permanentes. Evitar bônus infinitos por morrer.
- Cada retorno começa uma nova travessia; os poderes temporários serão reconstruídos.
- Zeus percebe gradualmente que o castigo está ajudando seu adversário.
- Definir o que impede Zeus de simplesmente revogar a maldição ao perceber o risco.
  Uma possibilidade é um juramento divino com condições e consequências próprias;
  essa regra seria uma criação do jogo, inspirada na mitologia.

O autor sugeriu uma interação cômica em que o protagonista tenta subornar Caronte.
Ela pode virar um encontro recorrente, com falas que mudam conforme as tentativas,
a relação com o barqueiro e o avanço até o Olimpo. Mecânicas de desconto, favores
ou trocas continuam como possibilidades a discutir.

Exemplo de diálogo original, ainda não aprovado como roteiro:

> **Protagonista:** Te dou uma moeda se você me devolver vivo.
>
> **Caronte:** Você já vai ser devolvido vivo.
>
> **Protagonista:** Então me devolve perto do Olimpo.
>
> **Caronte:** Uma moeda compra uma travessia, não uma mudança de endereço.

### Inspiração mitológica

A premissa funciona como adaptação satírica. Na *Teogonia*, Hesíodo descreve a punição
de Prometeu imposta por Zeus, com o fígado regenerando após ser devorado pela águia.
Isso oferece referência para sofrimento repetido sustentado por uma condição divina.
[Teogonia, trecho iniciado no verso 507](https://www.theoi.com/Text/HesiodTheogony.html).

No *Hino Homérico a Afrodite*, Zeus concede imortalidade a Titono a pedido de Eos,
que não pede também juventude permanente. É uma referência para poder divino e
uma existência prolongada com consequências indesejadas.
[Hino Homérico a Afrodite, versos 218–238](https://chs.harvard.edu/primary-source/homeric-hymn-to-aphrodite-sb/).

Caronte aparece como barqueiro em *As Rãs*, comédia de Aristófanes, e cobra a travessia
de Dioniso. A obra oferece uma referência antiga para o uso cômico desse encontro.
[As Rãs](https://classics.mit.edu/Aristophanes/frogs.html).

Essas referências não descrevem a maldição do protagonista. O retorno após a morte,
suas condições e a tentativa de suborno serão criações deste jogo.

Propostas a discutir:

- A esposa tem personalidade própria e participa do resgate, descobrindo informações
  ou sabotando planos enquanto o protagonista tenta alcançá-la.
- Aliados divinos ajudam por interesses próprios, com dádivas ou pedidos que
  influenciam o combate e o caminho.
- NPCs mudam suas falas conforme encontros, chefes enfrentados e descobertas.
- A maldição de Zeus permite repetir as regiões e enfrentar chefes enquanto
  as relações e informações da história continuam avançando.
- A primeira vitória conclui o resgate; o formato das tentativas posteriores
  e de eventuais desafios extras será decidido depois.

Nomes finais das profissões, personalidade da esposa, diálogos e detalhes
da conclusão ainda estão abertos. As propostas acima não são roteiro aprovado.

## Próximo marco: uma região completa

Concluir primeiro uma travessia curta no submundo para validar o ciclo da campanha.
Na revisão de 30/11/2026, isso significa melhorar combate e decisões em E1–E4
e consolidar uma demo representativa em E5, com partidas observadas em paralelo.
Estudos narrativos/visuais de regiões futuras podem avançar sem esperar todas
as partidas; produzir a expansão completa segue E6, região por região.
O protótipo já oferece Estige, duas rotas opcionais alternativas, três NPCs e
o Guardião. O tutorial contextual e o fechamento narrativo da primeira vitória
entraram no primeiro incremento do M7 em 27/10/2026, implementado e verificado. F1 consulta
o guia e H controla dicas pessoais; a Centelha encerra o arco local sem concluir
o resgate. A revisão de apresentação do M6 continua em partidas.
A quantidade de arenas poderá mudar ao medir a duração e o ritmo.

Refúgio, Estige/demo, Cinzas, Sombras e sala do Guardião receberam temas próprios
em 25/10/2026. Pisos/obstáculos, prévias dos destinos e a porta animada pertencem
à apresentação das salas existentes. E/Enter continua avançando de qualquer
posição após as metas; bordas desenhadas ficam fora dos limites originais.
Os cartões mantêm evento, recompensa e objetivos; economia, saves e RNG de
gameplay conservam as regras anteriores. Não foi acrescentado outro andar/região.

Critérios de conclusão:

- [x] Começar no refúgio e preparar uma tentativa.
- [x] Escolher profissão uma única vez por save e manter personagens independentes.
- [x] Aplicar bônus percentuais às bases das profissões, ímã de XP e escala linear dos inimigos.
- [x] Oferecer socos com sorte elevada, raridades de dádivas e limite regional persistente de material.
- [x] Introduzir Feiticeira, Sacerdote, Necromante lendário e Guerreiro com defesa/revide.
- [x] Combinar choque, queimadura, impacto e aura com recargas próprias.
- [x] Introduzir Arqueiro do Estige com aviso de mira fixa, flechas bloqueáveis e XP/Almas próprios.
- [ ] Validar leitura e equilíbrio do inimigo à distância nas nove profissões atuais em travessias completas.
- [x] Gerar Fúria dos Deuses por farming após a saída liberada, com aviso e escala pela build.
- [ ] Validar ao menos três combinações viáveis e economia do desbloqueio lendário em partidas completas.
- [x] Atravessar arenas com objetivos e saídas claramente apresentados no protótipo.
- [x] Escolher entre acesso direto ao chefe e combates opcionais com metas e intensidade diferentes.
- [x] Acrescentar recompensas próprias às rotas: baú em Cinzas e dádiva Rara ou superior em Sombras.
- [x] Variar a composição das hordas por tentativa e anunciar os eventos na escolha de caminho.
- [x] Diferenciar os cinco ambientes atuais com cenário próprio, prévias de rota e passagem animada.
- [x] Verificar cenários e rotas nos 336 testes de lógica, OpenGL e pacote Windows nativo.
- [ ] Validar leitura dos cenários, perigos e cartões de rota em partidas completas.
- [ ] Ampliar desafios opcionais e validar o valor de cada rota em playtests.
- [x] Preservar vida, XP, nível, dádivas, estamina e recargas ao mudar de arena.
- [x] Oferecer ficha de consulta de atributos, arma, recursos e progresso; inventário amplo/equipamentos continuam fora do próximo lote.
- [ ] Definir outros itens guardáveis e inventário temporário, preservando seu estado nas transições; proposta futura além de E1–E4.
- [x] Interagir com Caronte e o Ferreiro Errante, com presente, eventos e melhoria permanente da arma.
- [x] Implementar retratos/expressões e leitura compartilhada dos três NPCs, com falas condicionais de missão/forja.
- [x] Enfrentar um chefe com ataques sinalizados e vitória por derrota do chefe no protótipo.
- [x] Morrer, retornar ao refúgio e iniciar outra tentativa com o estado temporário limpo.
- [x] Preservar uma compra permanente e eventos de Caronte após morrer e após fechar o jogo.
- [x] Oferecer baús aleatórios com suprimentos durante a tentativa.
- [x] Receber o primeiro parecer do autor em partidas práticas.
- [ ] Validar a travessia inteira na matriz de profissões, dificuldades e progressão.
- [x] Aplicar o HUD essencial, regra sonora de visibilidade e ajuste do Guardião.
- [ ] Validar a dificuldade/ritmo do Guardião revisado em partidas completas.
- [x] Incorporar Fazendeiro/NPC de desafio, dádiva regional e novas compras do altar.
- [ ] Revisar tipografia, conversas, sprites e animações da região completa.
- [x] Implementar tutorial contextual, guia e desfecho da Centelha da Insurgência no primeiro incremento do M7.
- [x] Verificar o incremento em 372 testes de lógica, sem falhas (36 novos).
- [x] Verificar o guia/desfecho do incremento em integração OpenGL.
- [x] Verificar o incremento no pacote Windows nativo, com Java incluído e perfis em memória.
- [ ] Validar o novo incremento em partidas completas.

## Ordem de implementação

**Ordem atual:** E1 impacto/áudio → E2 Centelha/builds → E3 encontros/Guardião →
E4 risco/metaprogressão → E5 demo pública → E6 expansão e lançamento.
Arte, áudio e playtests acompanham essa sequência desde E1. Conteúdo, limites e
critérios estão no [roteiro atual](ROTEIRO_DE_MELHORIAS.md#sequência-atual-de-desenvolvimento).

A tabela abaixo conserva o ciclo M1–M7, iniciado após os playtests de 13/10/2026;
não é uma lista de entregas por implementar:

| Etapa | Entrega | Verificação principal |
| --- | --- | --- |
| M1 — implementado; playtests pendentes | HUD essencial, áudio do mini-boss e chefe mais exigente | Barra de XP/Tab, visibilidade por máscara/câmera, padrões variados e novas métricas |
| M2 — implementado; playtests pendentes | Três dificuldades fixas por save | Migração para Média, moedas fracionárias e modos distintos; 222 testes/OpenGL |
| M3 — piloto implementado; revisão do autor pendente | Base visual e conversa piloto | Noto Sans/Cinzel, atlas, caminhada direcional e Caronte; 228 testes/OpenGL |
| M4 — implementado; playtests pendentes | Catálogo de 22 dádivas e seis compras do altar | Seis gerais + Eco regional, três compras novas, migração e 263 testes/OpenGL |
| M5 — implementado; playtests pendentes | Desafio de NPC e Fazendeiro Épico | 290 testes/OpenGL/Windows aprovados; missão persistente e duas ferramentas; validar equilíbrio em partidas |
| M6 — em andamento | Arte, diálogos, dano/morte e cenários/rotas implementados | Cenários: 336 testes/0 falhas, OpenGL/Windows aprovados; aceite humano da apresentação |
| M7 — base técnica implementada; revisão humana em aberto | Tutorial/Centelha narrativa, vídeo, controles, HUD, checkpoints, hordas, presságios, cenas, diagnóstico, ficha e foco | Último lote registrado: 723 testes, OpenGL e Windows aprovados; partidas e outro hardware continuam pendentes |

Critérios completos e decisões ainda abertas: [ROTEIRO_DE_MELHORIAS.md](ROTEIRO_DE_MELHORIAS.md).

O estado da tentativa mantém nível, poderes e caminho atual. O perfil
persistente guarda desbloqueios e eventos narrativos. As arenas administram
suas entidades e recursos gráficos nas transições. Outros itens guardáveis
dependem de escopo; a ficha atual não implica um inventário amplo.

Salvar e retomar já está implementado por checkpoints entre salas e áreas
seguras, conforme decisão do autor. Fechar durante combate retorna ao último
checkpoint; morrer conclui a tentativa. Novas mecânicas precisam preservar
esses contratos e a prevenção de crédito duplicado.
[Regras de retomada](MARCO_7_CHECKPOINTS.md).

O Arqueiro do Estige acrescenta pressão à distância às hordas, preservando as
metas de comuns, rápidos e tanks. Regras e matriz de partidas das oito profissões:
[ARQUEIRO_DO_ESTIGE.md](ARQUEIRO_DO_ESTIGE.md). A verificação automática já passou;
os testes manuais de equilíbrio continuam pendentes.

## Decisões ainda abertas

- Ajustes dos multiplicadores iniciais após partidas; regras implementadas no M2.
- Ajustar a chance inicial de 10% da Camponesa e o ritmo da missão após partidas.
- Balancear dano/alcance de ancinho e foice, mantendo recarga compartilhada e forja única.
- Novas dádivas gerais/regionais e limites/preços do altar.
- Revisão do estilo piloto em escala real antes de expandir a arte do elenco.

- Condições da maldição, impedimento para Zeus revogá-la e seu estado após o resgate.
- Ajustar alcance, recarga de 12 s e ciclo das proteções após partidas do piloto E2; conquista e função narrativa permanecem. Reações de deuses vêm com E6.
- Identidade dos primeiros aliados e do chefe do submundo.
- Quais escolhas de dádivas envolvem custos, rivalidades ou condições.
- Nome final da moeda, fontes, custos e balanceamento das melhorias permanentes.
- Estados de encontros futuros que precisarão acompanhar checkpoints; Centelha e dádivas de E2 já têm contrato de persistência.
- Tamanho do recorte público e modelo de lançamento: campanha concluída ou Early Access; não houve decisão de cortar o confronto com Zeus.
- Conteúdo disponível após completar a história pela primeira vez.

## Relação com o projeto atual

A versão jogável atual oferece a demo de sobrevivência e um protótipo separado da
campanha, descritos no [README](../README.md). A campanha já tem estado de tentativa,
arenas conectadas, profissões, armas, metas de abate, seleção de destino e combate
com o Guardião do Tártaro. As definições das arenas estão em JSON;
a [documentação técnica](CAMPANHA_TECNICA.md) explica como ampliar o percurso.

O Guardião é um chefe provisório com quatro padrões sinalizados e segunda fase;
sua identidade final continua aberta. As regras estão em [CHEFE_DO_SUBMUNDO.md](CHEFE_DO_SUBMUNDO.md).
Os nomes e metas das arenas são provisórios; a fase não termina por tempo.
Refúgio, Caronte, loja de atributos permanentes, baús e perfil salvo foram
acrescentados. Saves independentes, profissão fixa, ímã e balanceamento por
percentuais estão em [BALANCEAMENTO_E_SAVES.md](BALANCEAMENTO_E_SAVES.md).
Ferreiro, mini-boss, forja, limite por região, quarto save, Apostador e categorias
ponderadas de dádivas foram acrescentados. Sorte e probabilidades estão em
[SORTE_E_RARIDADE.md](SORTE_E_RARIDADE.md). Outros encontros, inventário geral
e novas formas de variar as tentativas continuam planejados. Recompensas próprias
nas rotas, eventos de hordas e forja permanente já estão em
[ROTAS_DO_SUBMUNDO.md](ROTAS_DO_SUBMUNDO.md);
Novas classes, sinergias e Fúria dos Deuses estão em
[CLASSES_SINERGIAS_E_DESTINO.md](CLASSES_SINERGIAS_E_DESTINO.md).
O M5 implementado em 23/10/2026 amplia o catálogo para nove profissões em três
páginas, mantendo oito saves em duas. A Camponesa oferece uma missão pessoal
persistente e seu desafio desbloqueia o Fazendeiro globalmente para novos
personagens. Regras, capturas e validação de 290 testes/OpenGL/Windows estão em
[MARCO_5_FAZENDEIRO.md](MARCO_5_FAZENDEIRO.md); playtests humanos continuam necessários.
A primeira região tem áudio/feedback provisórios com volumes persistentes.
Ainda precisa de revisão sonora, arte e playtests. Origem e critérios:
[AUDIO_E_FEEDBACK.md](AUDIO_E_FEEDBACK.md).

Os requisitos de qualidade e publicação permanecem no
[plano de lançamento](PLANO_DE_LANCAMENTO.md).

## Resumo e progressão compartilhada implementados

O Necromante passou a custar **1.000 Almas** de um saldo compartilhado entre os
oito saves, conforme decisão de 12/10/2026. Óbolos, atributos, arma e materiais
continuam pessoais. Ganhos por derrotas são guardados ao retornar; acessos lendários
antigos são preservados. O resumo por R mostra salas, poderes, dano efetivo,
causa da morte e moedas, com histórico recente para orientar playtests.
Regras e valores: [ALMAS_E_RELATORIOS.md](ALMAS_E_RELATORIOS.md).

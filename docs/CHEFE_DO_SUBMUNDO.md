# Chefe do submundo — protótipo

O Guardião do Tártaro é o primeiro combate de chefe implementado. Nome, identidade
narrativa, sprite e números são provisórios. Sua função é testar a transição das
hordas para uma luta com padrões legíveis; vencer encerra o trecho atual,
sem concluir o resgate ou a história de Zeus.

**Lote E3 de 07/12/2026 implementado e tecnicamente verificado:**
[selos temporários nas bordas da segunda fase](E3_ARENA_DO_GUARDIAO.md).
Esse incremento tem provas próprias: **877 testes unitários sem falhas,
incluindo 15 novos, OpenGL focado/completo e execução nativa Windows aprovados**.

## Acesso e regras

No menu, escolha a campanha e seu save; responda ao narrador se for um personagem
novo. Parta do refúgio e cumpra as três
metas do Estige: 40 comuns, 30 rápidos e 8 tanks. Saia com E/Enter, resolva as
dádivas e escolha a sala do chefe, diretamente ou após um combate opcional.
Cinzas oferece um baú de recuperação/moeda; Sombras oferece uma dádiva extra
Rara ou superior. Eventos de hordas são anunciados na escolha de caminho:
[ROTAS_DO_SUBMUNDO.md](ROTAS_DO_SUBMUNDO.md).

A arena é fechada, sem obstáculos interiores. A vida, profissão, arma e dádivas
vêm da mesma tentativa. A arma forjada também é restaurada nas próximas runs;
dádivas continuam temporárias. O chefe tem **800 pontos de vida base**, multiplicados
pela escala linear de tempo total e dificuldade da sala no momento da entrada.
A vitória exige zerar a vida resultante, indicada no HUD.
Tab consulta as dádivas escolhidas e pausa a luta; Esc ou Tab fecha a lista.
Dano e ataques por segundo são consultados em Tab. O HUD conserva barras de
vida/fôlego/XP, nível, dash, vida do chefe/fase e aviso somente durante preparação. Contato corporal e projéteis
consideram a silhueta do quadro desenhado; áreas sinalizadas conservam seus raios.
Não há prazo de vitória ou comando para pular a luta. Esc pausa; M durante a
pausa abandona a tentativa. Ao morrer, a ressurreição disponível restaura metade
da vida e oferece dois segundos de proteção. Sem ela, aparece a derrota.

## Padrões

O primeiro ciclo apresenta marcas → investida → rajada → **Queda do Tártaro**,
intercalados por recuperação. Depois, cada bloco embaralha os quatro ataques,
sem repetir um padrão consecutivamente entre blocos. Cada bloco contém todos
os padrões; o sorteio pode receber uma semente nos testes.

| Padrão | Aviso e esquiva | Fase 1 | Fase 2 |
| --- | --- | --- | --- |
| Marcas do Tártaro | Círculos travam a posição no início do aviso; saia da área antes da explosão | Uma marca, 22 de dano | Três marcas, 28 de dano |
| Investida | Faixa indica o percurso fixo; saia para o lado | 230 unidades/s, 18 de dano | 310 unidades/s, 24 de dano |
| Rajada | Arco e direção indicam o leque; desvie entre os projéteis | 5 projéteis a 115 unidades/s, 12 de dano | 11 projéteis a 165 unidades/s, 14 de dano |
| Queda do Tártaro | Chefe salta para fora da tela; círculo crescente persegue, trava vermelho no último segundo e explode na aterrissagem | Marcador a 45 unidades/s; 36 de dano | Marcador a 130 unidades/s; caminhada limitada a 24 unidades/s durante o vermelho; 48 de dano |

Os danos da tabela são valores base: todos recebem o multiplicador da sala e
do tempo na entrada, incluindo contato e projéteis. Fórmulas e exemplos:
[BALANCEAMENTO_E_SAVES.md](BALANCEAMENTO_E_SAVES.md).

### Queda do Tártaro

O salto dura **3 segundos** nas duas fases. O círculo começa com diâmetro 16,
o tamanho do jogador, e cresce continuamente até diâmetro 69: **1,5× o tamanho
desenhado do chefe**, de 46 unidades. Nos dois primeiros segundos, acompanha o
jogador com velocidade constante limitada, inclusive durante o dash: não se
teletransporta nem fica preso à posição do personagem. Para em cima do alvo
quando o alcança e respeita os limites de aterrissagem da arena.

No último **1 segundo**, fica vermelho e seu centro para de se mover; o círculo
continua crescendo. Uma linha interna e o HUD indicam a contagem até o impacto.
O chefe aterrissa no centro marcado e causa dano uma única vez em toda a área.
A colisão usa o mesmo raio desenhado, considerando também o corpo do jogador.
A animação de impacto dura 0,45 s, seguida pela recuperação habitual.

Na fase 1, é possível sair andando. Na fase 2, a pressão da queda limita a caminhada
a 24 unidades/s somente durante o aviso vermelho, mantendo o dash e sua estamina.
Para escapar de uma marca centrada no personagem, use **Shift + direção ao surgir
o vermelho**. O Guerreiro deve soltar a defesa para iniciar o dash. A caminhada
volta ao normal na aterrissagem ou ao sair da tela; a penalidade não vai para o save.

Enquanto está no ar, o chefe fica fora do alcance de armas, aura, maldições,
queimadura, choque e aliados. As durações de efeitos continuam passando; aliados
seguem o jogador enquanto aguardam o retorno do chefe. A queda atravessa a defesa
frontal do escudo, como as marcas no chão, mas respeita resistência, Égide e
proteção de ressurreição. A fase do salto é definida no início do ataque.

### Selos nas bordas — segunda fase

Com metade da vida ou menos, o Guardião alterna círculos fixos nas laterais e
nas extremidades. Cada selo tem raio **22**, com **2,4 s de aviso**, **3 s de
atividade** e **2,2 s de descanso**. São seis centros por lateral ou onze por
extremidade. A posição e o raio desenhados correspondem à colisão com a
silhueta opaca do jogador. O dano base **10** acompanha a escala da entrada;
os círculos compartilham **0,8 s de recarga**, sem somar impactos sobrepostos.

O centro x=54..426, y=54..186 fica livre desses selos. Essa região continua
sujeita a marcas, investida, projéteis e contato do chefe. Os selos não mudam
o mapa, não bloqueiam a caminhada e permitem sair andando sem bônus, inclusive
com a guarda do Guerreiro. O chão não pode ser defendido/aparado; resistência,
Égide e proteção de ressurreição continuam funcionando.

**Toda a Queda**, incluindo preparação, impacto e recuperação, cancela os
selos. O próximo aviso alterna a orientação e dura novamente 2,4 s completos,
preservando a rota de esquiva e o dash aprovado. Menus, foco, cutscene e handoff
congelam o ciclo. Derrota e encerramento limpam o perigo; checkpoints não
serializam selos ou dano pendente.

O visual reutiliza sprites de aviso/poça em âmbar e vermelho, sob os atores.
Não acrescenta contador no HUD nem aumenta vida/dano dos quatro ataques.
Os números e a pressão conjunta são iniciais para playtests paralelos.
A verificação cobre fuga real andando dos quatro lados/cantos, guarda/exaustão,
máscara opaca, pausa/foco, queda completa, checkpoint e liquidação sem duplicação.
Resultados técnicos em
[RETOMADA_E3_ARENA_DO_GUARDIAO.md](RETOMADA_E3_ARENA_DO_GUARDIAO.md).

Projéteis causam 12/14 de dano base nas fases 1/2, capturado ao lançar. Contato causa 10 durante recuperação e ataques
exceto investida/queda, que usam seus próprios impactos, com intervalo próprio;
aproximar durante o aviso não causa dano de contato.
Espada e socos alcançam a borda do corpo do chefe. Resistência, Égide, aura de Poseidon
e cura por abate usam os atributos existentes da tentativa. Feitiços, maldições,
choque, queimadura e aliados também atacam o chefe. Ele não pode ser ressuscitado
ou empurrado. O escudo do Guerreiro bloqueia ataques frontais e pode revidar
quando Raro; marcas no chão e a queda atravessam a defesa. A fúria por farming é limpa ao
avançar e não cresce na luta. Regras: [CLASSES_SINERGIAS_E_DESTINO.md](CLASSES_SINERGIAS_E_DESTINO.md).

A segunda fase começa com metade da vida ou menos. Os próximos ataques usam
avisos de 0,75 s para marcas, investida e rajada e recuperação de 0,45 s,
contra 0,95 s e 0,75 s da fase inicial. A queda conserva seus 3 s de aviso e 1 s vermelho.
O HUD mostra fase, vida e padrão. Desde a expansão de 15/10/2026, o Guardião
tem corpo próprio em oito direções, armadura escura/dourada e manto violeta.
A revisão seguinte acrescentou respiração, corrida/ombrada, conjuração, salto e
aterrissagem com joelho e punho no chão.
Projéteis, efeitos e marcadores de perigo usam sprites animados, indicando as
áreas e tempos existentes. Poses de dano/morte foram acrescentadas no M6; revisão
humana das animações e do som continua em partidas. [Arte atual](ANIMACOES_E_EQUIPAMENTOS.md).
Avisos sonoros, sons de combate e trilha provisória foram adicionados.
Regras e origem: [AUDIO_E_FEEDBACK.md](AUDIO_E_FEEDBACK.md).

## Ajuste implementado após os playtests

Em 14/10/2026, o M1 respondeu ao relato de chefe fácil: vida 420 → 500,
recuperação 1,2/0,9 → 0,95/0,65 s, investida 190/250 → 200/275,
rajada 5/7 → 5/9, velocidade 110/135 → 115/150 e dano de projétil
12/12 → 12/14. Marcas, contato e dano da queda conservam seus valores.

Os avisos de preparação não foram encurtados. A queda mantém seu último segundo
vermelho e a pressão com dash preservado. Nova rajada substitui projéteis da
rajada anterior; a queda limpa os projéteis para sua esquiva. O teto atual é 11 ativos.
Cada projétil conserva o dano de sua fase de origem, inclusive ao cruzar 50% da vida.

O relatório R ganhou página por sala de chefe: tempo de fase 1/2, DPS efetivo médio,
vida de entrada, dano recebido e contagem de padrões iniciados. A contagem inclui
preparações interrompidas; não representa acertos. Dados antigos sem a medição
continuam legíveis. O tempo da fase inclui introdução/recuperação, além dos ataques.

Ajuste e verificação: [MARCO_1_LEITURA_E_CHEFE.md](MARCO_1_LEITURA_E_CHEFE.md).
Ainda medir diversão e dificuldade em partidas com classes de curto/longo alcance,
escudo e aliados, com/sem altar, forja, Atena e rotas. Os três modos estão no [M2](MARCO_2_DIFICULDADES_E_ECONOMIA.md), com vida/dano
multiplicados sem encurtar os avisos.

### Segunda revisão após o parecer do autor — 04/11/2026

O Guardião ainda foi percebido como fraco nas partidas. Esta revisão aumenta a
vida base de 500 para **800** e reduz as recuperações de 0,95/0,65 para
**0,75/0,45 s**. A investida passa de 200/275 para **230/310 unidades/s**.
Seu alvo e a faixa continuam fixados na preparação; o dano do impacto não muda.

Na segunda fase, as marcas passam de duas para **três**: posição inicial do
jogador e duas zonas deslocadas na direção horizontal/vertical do interior da
arena. Todas aparecem antes do ataque e mantêm os centros travados. A distribuição
deixa uma rota de saída; dash ajuda as profissões mais lentas a sair dos círculos.
Não há dano novo fora das áreas sinalizadas.

A rajada da segunda fase passa de nove para **11 projéteis**, a 165 unidades/s
(antes 150). O leque conserva os mesmos **56° para cada lado** do eixo anunciado;
o espaçamento entre projéteis fica menor. A primeira fase mantém cinco projéteis
a 115 unidades/s. Uma rajada substitui a anterior e o salto limpa os projéteis.
O dano de marcas, investida, projéteis, contato e queda foi preservado.

Os avisos permanecem em 0,95/0,75 s. O salto continua com 3 s, círculo travado
vermelho por 1 s e pressão de caminhada somente na segunda fase, preservando o
dash. O ciclo introdutório continua apresentando os quatro padrões antes do
embaralhamento. As recuperações ainda oferecem oportunidade de contra-ataque
para espada, socos e escudo; o chefe pode ser atingido durante os avisos de chão.

Os testes de regras acrescentam esquiva das marcas para todas as profissões em
60/120 Hz, colisão única da investida em 60/120 Hz e no passo máximo de 0,05 s,
leque dentro do aviso e limpeza antes do salto, além da maior frequência de
ataques na segunda fase. Verificação final e partidas de duração/dificuldade
serão registradas junto ao lote principal; a alteração não comprova equilíbrio.

## Verificação e próximo ajuste

Os testes puros cobrem avisos, alvo travado, esquiva, colisão da investida,
limites, segunda fase, expiração de projéteis e fim dos perigos após a derrota.
A queda tem testes de crescimento, perseguição limitada, trava do centro,
aterrissagem única, área de dano, exclusão de alvos no ar e retorno do ciclo.
As nove profissões, inclusive com bônus máximos de velocidade, são verificadas:
a caminhada sob pressão não sai da área e o dash no aviso vermelho permite escapar.
A verificação gráfica testa armas contra o chefe, preservação de poderes,
aura, pausa, redimensionamento, ressurreição e resultados de vitória/derrota.
Também verifica a queda na tela real: chefe fora da arena, arma/aura sem acertar
a posição vazia, movimento contínuo do círculo, pausa do crescimento, trava vermelha,
dano caminhando na fase 2 e esquiva com dash. Capturas ficam em `build/smoke/`.
Metas e vida são aceleradas em parte dessa verificação.

Para avaliar dificuldade, jogar tentativas completas com cada profissão, primeiro
pela rota direta e depois com um combate opcional. Observar se os avisos são
compreensíveis, se a espada consegue atacar e recuar, se o dash ajuda e se a luta
continua interessante sem uma dádiva específica. Registrar duração, vida ao entrar,
nível e poderes escolhidos. Os testes automáticos não comprovam esse balanceamento.

O resultado retorna ao refúgio com Enter; a recompensa já foi guardada uma vez
na liquidação da tentativa. Refúgio, Caronte, compras, perfil e recompensas de
rota estão implementados. Novos encontros e revisão em partidas seguem o roteiro.
Consulte [REFUGIO_E_PROGRESSAO.md](REFUGIO_E_PROGRESSAO.md).

## Fechamento da primeira travessia — M7

Em **27/10/2026**, o primeiro incremento do M7 acrescentou o desfecho da
**Centelha da Insurgência**, implementado e verificado. O autor aprovou que esse poder permitirá
ferir deuses. Neste lote ele é uma conquista narrativa permanente por personagem,
sem alterar dano, atributos ou padrões do Guardião. Não encerra o resgate nem a
história de Zeus, e não é concedido por demo, morte ou abandono.

Após a vitória real do Submundo, a queda do Guardião termina antes da conversa;
perfil, moedas e relatório já estão liquidados. Sete falas de Caronte e
protagonista distinguem a Centelha da maldição e escolhem retornar voluntariamente
ao refúgio para preparar a ascensão. Depois segue o resultado. O rodapé informa
que a continuação está em desenvolvimento.

Uma proteção de 1,5 s e soltura do ataque evita avançar por acidente. Enter/E/
Espaço/clique na fala revela ou avança; T alterna o modo; Esc adia sem marcar
a leitura. V no refúgio e C no resultado permitem consultar o desfecho conquistado.
Depois de concluído, ele não abre automaticamente nas próximas vitórias.
Rever não concede prêmios ou conta outra tentativa. Conquista/leitura são
pessoais, persistem após morte e podem ser gravadas novamente por S no refúgio
se o autosave falhar.

F1 também abre o guia na luta e pausa a simulação; H controla dicas pessoais.
As dicas duram até sete segundos ativos e cedem espaço aos avisos do chefe.
Os 372 testes de lógica passaram sem falhas, com 36 novos (18 de persistência,
11 do guia e sete da história). OpenGL e execução nativa do pacote Windows foram
aprovados em 27/10. Playtests humanos de clareza, ritmo e dificuldade continuam pendentes.
[Regras e persistência do incremento](MARCO_7_TUTORIAL_E_CENTELHA.md).

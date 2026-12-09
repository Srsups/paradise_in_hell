# Roteiro de melhorias

**Prioridades revisadas em 30/11/2026**, após o feedback externo sobre combate,
identidade, apresentação e lançamento. Os playtests serão realizados **em paralelo
ao desenvolvimento**, conforme orientação do autor. A análise e as ressalvas estão
em [ANALISE_DO_FEEDBACK_2026_11.md](ANALISE_DO_FEEDBACK_2026_11.md).
Esta sequência substitui a ordem futura do roteiro anterior; M1–M7 permanecem como
histórico, com seus resultados e pendências humanas preservados.

## Sequência atual de desenvolvimento

O próximo objetivo é uma travessia do Submundo que dê vontade de repetir e mostre
a sátira mitológica também nas ações do jogador. A base técnica existente será
usada para entregar combate, decisões e conteúdo. Novos painéis de diagnóstico,
inventário amplo, novas profissões e expansão simultânea de regiões ficam fora
dos primeiros lotes. Correções de falhas observadas continuam tendo prioridade.

**Atualização de 07/12/2026:** E1 tem o primeiro lote verificado; E2 tem a
ativação piloto verificada e o lote de três dádivas/duas combinações implementado
e tecnicamente verificado. **O primeiro lote de E3 está implementado e
tecnicamente verificado: Arauto do Tártaro e chegada do Carrasco.** O segundo lote,
[Destilador e controle de terreno](E3_DESTILADOR_E_CONTROLE_DE_TERRENO.md), está
implementado e tecnicamente verificado em 07/12, após início em 06/12:
844 testes unitários sem falhas, OpenGL focado/completo e Windows nativo
aprovados. O terceiro lote, [composições de encontros](E3_COMPOSICOES_DE_ENCONTROS.md),
está implementado e tecnicamente verificado em 07/12: 862 testes unitários sem
falhas, OpenGL focado/completo e Windows nativo aprovados. Ele organiza três ondas normais por família,
preservando tipos, quantidade e cadência. O quarto lote,
[arena do Guardião](E3_ARENA_DO_GUARDIAO.md), está implementado e tecnicamente
verificado: 877 testes unitários sem falhas, OpenGL focado/completo e Windows
nativo aprovados em 07/12. **Em 08/12, E4 foi implementado e tecnicamente verificado:**
[Pacto de Caronte e Passo da Travessia](E4_PACTO_E_TRAVESSIA.md), com risco
de uma sala, 15 Óbolos fixos e escolha lateral de dash pessoal. As provas de
E3 são históricas para esse incremento. E4 passou em **910 testes unitários,
OpenGL focado/completo e Windows nativo**; E5/E6 continuam futuras e o aceite
de E3 em partidas permanece aberto.
As etapas E1–E6 não renomeiam os marcos históricos nem representam seis entregas já aprovadas em
partidas. Cada etapa pode ser dividida em lotes pequenos e jogáveis.

| Ordem | Entrega | Resultado a avaliar |
| --- | --- | --- |
| E1 | Impacto e leitura do combate, com áudio piloto | Acertar, desviar, defender e derrotar têm resposta clara sem encobrir perigos |
| E2 | Centelha jogável e três dádivas de comportamento, com duas sinergias explícitas | A identidade mitológica muda decisões, posicionamento e combinações |
| E3 | Variações de encontros/hordas, dois novos papéis de inimigo, entrada do Carrasco e evolução da arena do Guardião | Encontros pedem respostas diferentes, com dificuldade legível |
| E4 | Um encontro opcional de risco e uma escolha de metaprogressão | A rota e o retorno ao refúgio oferecem opções além de aumentar atributos |
| E5 | Fechamento visual/sonoro e demo pública representativa | Um recorte coerente comunica o jogo e funciona no hardware anunciado |
| E6 | Expansão por região e definição do lançamento comercial | Ascensão, Olimpo e Zeus crescem a partir do recorte validado e do escopo viável |

Arte, áudio e preparação de divulgação começam em E1; E5 é a consolidação,
não o início dessas frentes. E2 começa após o primeiro lote curto de E1, sem
esperar polir todas as armas. Tarefas independentes podem avançar enquanto uma
hipótese de equilíbrio aguarda novas partidas.

### Pedidos futuros de 01/12/2026

Registrados em 01/12/2026. Parry e o par Poseidon/Eco foram implementados no
incremento E2 de 03/12, tecnicamente verificado. A chegada do Carrasco está no
lote E3 de 06/12, tecnicamente verificado; o cozinheiro permanece futuro.
Os detalhes confirmados e a fala original estão no
[design](DESIGN_DO_JOGO.md#adições-futuras-registradas-em-01122026).

| Pedido | Encaixe no roteiro | Definição restante |
| --- | --- | --- |
| Cozinheiro sub-boss com mezzaluna e giro | Conteúdo da sub-área da “2ª fase”; etapa exata será encaixada ao planejar essa área | Localização, identidade, acesso, demais padrões e recompensas; não assumir fase 2 do Guardião ou uma região específica |
| Carrasco arremessado para a tela, convocado pelo Guardião | Primeiro lote E3 tecnicamente verificado em 06/12 | Avaliar ritmo/leitura da fala, retrato e pouso; acabamento de atuação continua em E5 |
| Dádiva de parry por arma, incluindo Apostador e escudo mágico da Feiticeira | E2 tecnicamente verificado | Aparo de Atena, Defesa/GUARD; avaliar timing e leitura nos playtests |
| Correnteza de Poseidon + Eco do Estige com pulso ao dash | E2 tecnicamente verificado | Maré do Estige; avaliar posicionamento, dano e leitura nos playtests |

### E1 — Impacto e leitura do combate

**Primeiro lote implementado e verificado em 30/11/2026**:
pausa seletiva, tremor/números ajustáveis no HUD existente, buffer de comandos e
sete sons piloto. [Contrato da entrega](E1_IMPACTO_DO_COMBATE.md) e
[estado da validação](RETOMADA_E1_IMPACTO_DO_COMBATE.md). **741 testes, smoke E1,
OpenGL completo e execução nativa Windows aprovados.** A revisão artística e
os playtests continuam em paralelo; os itens abaixo orientam os próximos lotes.

**Primeiro lote de implementação:** usar arco, pistola e espada como amostra de
arma lenta, cadência alta e corpo a corpo; conferir também maldição contínua,
aliados e defesa para evitar efeitos excessivos. Reaproveitar `CombatFeedback`,
reações, rastros, números e mortes existentes.

- Rever som de ataque/impacto, dano recebido, dash, defesa e morte, com uma
  amostra sonora coerente antes de substituir o catálogo inteiro. Usar sons
  próprios ou licenciados, registrando origem e licença; compras/contratações
  dependem de orçamento a definir com o autor.
- Prototipar uma pausa breve no impacto forte, medida em tempo e limitada por
  frequência. Não aplicar a cada bala, tick, aliado ou cristal de XP.
- Adicionar tremor curto e limitado, com opção de desligar/reduzir, mantendo
  a mira estável e os avisos legíveis. Conferir flash, contraste e partículas
  sem ofuscar o personagem ou a área segura.
- Melhorar a ênfase dos números existentes por origem real do dano; permitir
  reduzir/ocultar informação. Não criar crítico/veneno só para variar sua cor.
- Refinar entrada/morte dos bandos e pulso de coleta já existentes. Não elevar
  limites de efeitos automaticamente nem acrescentar pausas à coleta comum.

**Saída técnica:** efeitos acompanham eventos reais, respeitam pausa/foco,
preservam a geometria de combate e não se acumulam durante cadência alta.
**Pergunta do playtest:** o jogador percebe acertos e perigos sem perder o alvo
ou sentir interrupções? Ausência de resposta deixa o aceite humano aberto e
permite avançar o piloto independente de E2.

### E2 — Centelha e builds que mudam a forma de jogar

**Ativação piloto implementada e verificada em 01/12/2026**: comando
remapeável, ruptura direcional, proteções opcionais dos dois elites e recarga
preservada entre salas/checkpoints. [Contrato](E2_CENTELHA_JOGAVEL.md) e
[marcos de retomada](RETOMADA_E2_CENTELHA.md). **771 testes, OpenGL do piloto/
completo e execução nativa Windows aprovados.** Esses resultados pertencem à
ativação piloto. O lote seguinte foi implementado e **tecnicamente verificado
em 03/12/2026**, com resultados próprios abaixo.

A Centelha tem prioridade como diferencial. Sua conquista continua após a
primeira vitória real no Submundo e permanece no personagem. O piloto será
utilizável nas tentativas seguintes da região existente, sem exigir que outra
região inteira esteja pronta. Saves que já conquistaram a Centelha devem ser
reconhecidos; não conceder a conquista antecipadamente aos demais.

**Proposta inicial para experimentar, ainda sujeita a ajuste:** uma ativação
breve que rompe uma proteção divina e abre uma oportunidade de ataque. Definir
recurso/recarga, duração, comando remapeável e reação visual/sonora reconhecível
antes de produzir sua arte final. Criar apenas a proteção necessária ao piloto;
não tornar todos os inimigos resistentes por padrão nem substituir o dash.
Essa proteção deve ter uma janela normal de vulnerabilidade, permitindo vencer
sem a Centelha; a ativação antecipa uma oportunidade, sem bloquear personagens
que ainda não a conquistaram. Não criar cadeias recursivas de ativações de efeitos.
A Centelha não deve virar apenas mais um multiplicador de dano. Suas reações
específicas aos deuses virão com os encontros desses deuses em E6.

**Lote de comportamento implementado:** Aparo de Atena (Épica, armas curtas e
varinha), Rastro de Héstia (Rara, fogo na origem do dash) e Foco de Apolo
(Rara, carga parado para explosão no próximo acerto). O catálogo tem **25
dádivas**. Aparo usa Defesa/GUARD, botão direito por padrão, preservando seu
remapeamento e a defesa mantida do Guerreiro.

**Combinações implementadas:** Maré do Estige (Correnteza de Poseidon + Eco do
Estige) acrescenta pulso imediato ao dash e conserva o Eco atrasado; Tempestade
de Cinzas (Faísca de Zeus + Brasa de Héstia) consome uma queimadura anterior
para explodir. Ativam ao reunir os componentes, sem novo sorteio. Tab oferece
Combinações/J para explicar requisitos e estado; efeitos secundários não
disparam cadeias recursivas.

O [contrato de E2](E2_DADIVAS_E_SINERGIAS.md) registra valores, limites, três
ícones originais e seus prompts. Checkpoint v3, jogador v2, dádivas v1 e aparo
v1 preservam os estados com compatibilidade legada. A revisão para novas partidas
é `submundo-2026-12-03-dadivas-r1`. **801 testes unitários sem falhas, OpenGL
focado/completo e execução nativa do pacote Windows aprovados em 03/12/2026.**
A revisão humana em partidas permanece pendente e acompanha o desenvolvimento.

**Saída técnica:** efeito da Centelha e combinações funcionam com hordas/chefe,
pausa e checkpoints; nenhuma recarga, ativação ou retomada duplica dano/ganhos.
Escolhas e estados necessários à retomada têm persistência e migração previstas.
**Pergunta do playtest:** o jogador descreve o que mudou na sua maneira de jogar
e experimenta outra combinação? Testar com personagens que obtiveram a Centelha
pelo fluxo normal; o procedimento externo não exige editar saves. Antes de
anunciar a demo representativa, definir um recorte que permita conquistá-la e
experimentá-la numa sessão coerente. A demo temporizada atual não muda nesta revisão.

### E3 — Inimigos com papéis distintos e Guardião com arena em evolução

**Lote 1 implementado e tecnicamente verificado em 06/12/2026:** Arauto do Tártaro
e entrada encenada do Carrasco. O Arauto ocupa um slot Comum de onda normal,
protege até dois comuns/tanks por tempo limitado e perde o efeito ao morrer ou
sair da tela. O Carrasco é arremessado após a convocação do Guardião, com retrato,
fala e pouso sem dano; sua chegada não cria ataque de movimento. Regras e
critérios em [E3_ARAUTO_E_ENTRADA_DO_CARRASCO.md](E3_ARAUTO_E_ENTRADA_DO_CARRASCO.md).

**824 testes unitários sem falhas, OpenGL focado/completo e execução nativa do
pacote Windows aprovados.** Playtests humanos de pressão, ritmo e clareza
continuam em paralelo; essa aprovação técnica não encerra o marco E3 inteiro.

**Lote 2 iniciado em 06/12/2026 e tecnicamente verificado em 07/12/2026:**
[Destilador do Estige](E3_DESTILADOR_E_CONTROLE_DE_TERRENO.md), com 844 testes
unitários sem falhas, OpenGL focado/completo e execução nativa Windows aprovados.
O controlador lança uma ânfora em uma posição fixa do chão,
com aviso de 1,5 s e poça temporária. Só coloca quando há fuga caminhando; dano e
presença são limitados. Substitui um Comum normal e compartilha o orçamento de
arqueiros, preservando as três metas. Campos cancelam com morte/saída da visão
do emissor e são suspensos na janela dos bandos. Arte e efeitos usam sprites.

**Lote 3 implementado e tecnicamente verificado em 07/12/2026:**
[composições de encontros](E3_COMPOSICOES_DE_ENCONTROS.md). Cada família acompanha
três ondas normais da campanha: Patrulha, Escolta do Arauto, Vigília dos Arqueiros,
Destilaria e Revoada nas salas da Ninhada. Isso permite grupos graduais desde
as ondas de um único slot, sem adiantar nem somar inimigos.

A lista após `GoalSupply` conserva tipo, ordem e tamanho. Um baralho próprio
de cada tentativa/sala define o padrão; quotas de papéis só são consumidas
após um spawn válido. Papéis indisponíveis recebem o comportamento básico.
As aproximações usam a câmera atual e pontos navegáveis fora da tela; os
inimigos já presentes não são reposicionados. Rápidos mantêm seus limites e
espaçamento, especialistas respeitam as capacidades existentes e a Destilaria
evita acrescentar pressão quando há muitos rápidos ou um Arauto ativo.

Os presságios continuam orientando os encontros: Ninhada acrescenta cartas de
Revoada, Vigília acrescenta arqueiros e Procissão conserva a variação de tipos
mais pesados. A aleatoriedade de dádivas/recompensas e o relógio dos bandos não
são consumidos pelo diretor. O incremento não acrescenta arte nem HUD.
**862 testes unitários sem falhas, erros ou testes ignorados, OpenGL
focado/completo e execução nativa do ZIP Windows auditado aprovados.** Os
playtests de pressão, variedade e leitura seguem em paralelo.
[Retomada](RETOMADA_E3_COMPOSICOES.md).

**Lote 4 implementado e tecnicamente verificado em 07/12/2026:**
[arena do Guardião na segunda fase](E3_ARENA_DO_GUARDIAO.md). Selos de raio 22
alternam entre laterais e extremidades após 50% da vida, com aviso de 2,4 s,
atividade de 3 s e descanso de 2,2 s. A parte interna fica livre desse perigo,
sem deixar de receber os ataques normais. Fuga andando sem bônus, incluindo
guarda do Guerreiro, foi verificada. O dano base 10 recebe a escala
da entrada e os círculos compartilham recarga de 0,8 s.

Toda a Queda, incluindo a recuperação, cancela os selos. A próxima orientação
começa com aviso integral, preservando o dash e a rota de esquiva do salto.
O visual reutiliza sprites, sem obstáculo físico, novo HUD, RNG ou schema.
Novas tentativas usam `submundo-2026-12-07-arena-r1`. **877 testes unitários
aprovados, incluindo 15 novos, sem falhas, erros ou testes ignorados; OpenGL
focado/completo e execução nativa Windows aprovados.** ZIP auditado, com
409 classes, 69 recursos, guia idêntico e runtime incluído. Resultados em
[RETOMADA_E3_ARENA_DO_GUARDIAO.md](RETOMADA_E3_ARENA_DO_GUARDIAO.md).

As quatro hordas homogêneas, suas composições, pausas e limites permanecem nestes
lotes. **E3 não está concluído:** o lote da arena tem verificação própria e o
aceite de pressão/leitura continua em partidas paralelas. Nesse fechamento,
E4 ficou para o incremento seguinte; a implementação atual está descrita abaixo. O
cozinheiro com mezzaluna aguarda a localização da sub-área da “2ª fase”.

Os **dois comportamentos** foram distribuídos entre os lotes: o suporte oferece
um alvo prioritário; o controlador exige reposicionar. Os valores iniciais
continuam em playtests paralelos. Defesa frontal e explosão ao morrer ficam
como candidatos posteriores, após avaliar esses dois.

Integrá-los às composições/hordas existentes ajustando os demais membros e o
orçamento de pressão, sem apenas somar quantidade/dano à onda. Nenhum dos dois
deve ser outro perseguidor rápido. Usar limites de presença e duração dos
perigos. Evitar cura infinita, progressão travada, perigos permanentes e
misturas que obriguem a ter dádiva de velocidade. Se não pertencerem às três
metas atuais, sua introdução não pode reduzir indevidamente o fornecimento de
comuns, rápidos e tanks. Metas independentes, pausas de spawn e identidade do
Morcego do Estige são preservadas.

O Guardião conserva quatro ataques e duas fases. O lote 4 implementa
**uma mudança temporária de arena na segunda fase**, anunciada antes de ativar,
com trajetos livres dos selos para a profissão mais lenta. O salto inteiro
suspende o perigo secundário, preservando a esquiva aprovada. Tempo de luta,
avisos e janelas de ataque continuam sob avaliação; a mudança de terreno
não é substituída por aumentar vida/dano.

**Saída técnica:** composições e padrões têm soluções sem bônus obrigatório,
não bloqueiam a passagem e preservam fornecimento de XP/metas e desempenho.
**Pergunta do playtest:** o jogador muda sua prioridade de alvo/posição e entende
a causa da morte? Comparar também o acúmulo dos rápidos e a espera pela última
meta; os relatos anteriores permanecem hipóteses para a build mais recente.

### E4 — Risco, recompensa e metaprogressão com escolhas

**Piloto aprovado pelo autor, implementado e tecnicamente verificado em 08/12/2026:**
[Pacto de Caronte e Passo da Travessia](E4_PACTO_E_TRAVESSIA.md).
Escolher Cinzas ou Sombras após Estige abre uma oferta por tentativa. Aceitar
aplica +25% ao dano dos inimigos somente nessa sala; cumprir suas três metas e
sair vivo concede **15 Óbolos fixos após o multiplicador da dificuldade** e
libera Travessia nesse save. Recusar/Esc é gravado e volta à rota sem abandonar.

No altar do refúgio, a escolha gratuita para novas tentativas compara Normal
(dash 0,15 s/recarga 1 s) e Travessia (0,1875 s/1,5 s). Velocidade, estamina e
ausência de invulnerabilidade permanecem. A seleção é pessoal e bloqueada com
checkpoint ou liquidação pendente; a retomada mantém o estilo capturado.
Legados sem pacto usam LEGACY e jogador v2 usa Normal; o JSON/fingerprint da
região não muda. Oferta, decisão e cobrança usam os checkpoints existentes.
Validação: **910 testes unitários, incluindo 33 novos, sem falhas, erros ou
ignorados; OpenGL focado/completo e execução nativa Windows aprovados**.
Provas em [marcos de E4](RETOMADA_E4_RISCO_E_ESCOLHAS.md).

O recorte entregue inclui **um encontro opcional piloto**, aproveitando rotas, presságios,
diálogos e checkpoints: escolher um pacto/desafio com desvantagem explícita,
limite de duração e recompensa anunciada. Recusar continua sendo uma opção
viável. A recompensa não autoriza repetir crédito ao salvar/retomar nem
contorna o limite regional de material da forja.

O **desbloqueio lateral** ligado ao encontro é o Passo da Travessia. Sua
contrapartida e os requisitos aparecem antes de aceitar o pacto e de selecionar
o estilo. O piloto não acrescenta moeda ou árvore de aspectos; profissão fixa,
raridade permanente da forja e atributos existentes do altar são preservados.

Loja intermediária, vários pactos e mais inimigos entram depois, se a primeira
escolha sustentar decisões interessantes e a economia comportar a expansão.
**Saída técnica:** oferta, escolha e recompensa são preservadas entre áreas e
na retomada; morte limpa somente o estado temporário previsto.
**Pergunta do playtest:** há motivo para aceitar e para recusar conforme a build,
sem uma rota dominar sempre? A vontade de voltar não depende só de comprar dano.

### E5 — Coerência artística, áudio e demo pública

Desde E1, definir uma amostra com personagem, inimigo, cenário, retrato e UI na
mesma direção: paleta por ambiente, contraste de perigos, escala, contorno,
ritmo de animação e volumes. Submundo pode ter temas distintos sem parecer
feito de lotes desconexos. Estige, Cinzas e Sombras são salas da mesma região;
Ascensão e Olimpo permanecem regiões futuras.

Expandir a amostra aceita ao conteúdo que realmente aparecerá na demo. Priorizar
protagonista, Guardião, arma/impacto, tela de dádivas, música de combate e avisos
sonoros. Refinar a tela de dádivas existente com som/transição por raridade sem
atrapalhar o bloqueio contra clique acidental. Preservar HUD essencial, armas
integradas ao corpo e animação direcional. Não refazer a abertura agora; cenas
novas seguem atuação em sprites, retratos e sincronização por eventos.

Rever origens/licenças, créditos e uso de IA. Contratar artista/compositor é uma
opção de produção dependente de orçamento, não uma condição automática nem uma
decisão tomada nesta revisão. Preparar logo/capa e trailer curto com gameplay
real consolidado; capturar pequenos trechos e rascunhar a descrição já durante
E1–E4. Preparar os materiais para revisão do autor; orçamento, data e evento
entram na decisão comercial, conforme o conteúdo efetivamente disponível.

**Critério de demo pública:** recorte representativo com objetivos e limites
claros; problemas graves de entrada, saves e travessia resolvidos; retorno de
pessoas externas incorporado ou registrado como pendência conhecida; hardware
Windows/áudio/monitores verificados conforme o anúncio; arte/áudio/licenças e
materiais de loja coerentes com o build. Cinco participantes são uma primeira
rodada qualitativa, não uma comprovação estatística de diversão/equilíbrio.
Checklist comercial em [PLANO_DE_LANCAMENTO.md](PLANO_DE_LANCAMENTO.md).

### E6 — Campanha ampliada e lançamento comercial

Usar a capacidade de produção e as observações do Submundo para fechar o tamanho
do próximo recorte. Desenvolver **uma região por vez**: primeiro Ascensão com
inimigos/chefe próprios, dádiva regional e reação à Centelha; depois Olimpo e
Zeus. Preparar roteiro, conceitos e ferramentas de conteúdo em paralelo aos
testes; consolidar cada região antes de multiplicar produção de arte e encontros.

A meta narrativa da campanha completa continua sendo resgatar a esposa e
confrontar Zeus em tentativas de aproximadamente 30–40 minutos. Um lançamento
em Early Access com conteúdo parcial é uma alternativa a decidir com o autor,
considerando valor do build disponível, capacidade de atualização e orçamento;
não substitui automaticamente a campanha planejada. Não anunciar conteúdo,
preço ou data que ainda não estejam definidos e sustentados pelo desenvolvimento.

Localização dos textos do recorte público, suporte aos controles anunciados e
homologação entram antes da respectiva publicação; Cloud, conquistas, novas
plataformas e dublagem só entram no escopo quando escolhidos. O calendário de
eventos/Steam será conferido ao preparar a publicação, sem impor hoje uma data.

## Playtests em paralelo e revisão do plano

Desenvolvimento segue E1 → E2 → E3 → E4 → E5 → E6, com arte/áudio e observações
acompanhando cada lote. Não esperar completar a matriz de 18 partidas para
começar E1. Enquanto não houver novas sessões, avançar tarefas independentes
e manter as hipóteses humanas em aberto; não inferir diversão dos testes automáticos.

| Trilha | Como trabalhar | O que registrar |
| --- | --- | --- |
| Primeira experiência | Convidar inicialmente 2–3 pessoas que não conhecem o projeto e ampliar para ao menos cinco; sem ensinar antes da primeira tentativa | Onde entenderam/travaram, causa percebida das mortes, escolhas e vontade espontânea de repetir; gravação só com concordância |
| Comparação de mudanças | Manter um build estável de referência durante a rodada; identificar a revisão de cada sessão e não misturar seus resultados | Alteração investigada, profissão, dificuldade, altar/arma iniciais e rota; usar exportação já existente |
| Cobertura de builds | Após a primeira observação, retomar a matriz de profissões/progressão/dificuldades do histórico | Lacunas, builds dominantes, rápidos, Guardião, espera por metas, economia e missão; não exigir classes ainda bloqueadas |
| Apresentação/hardware | Observar combate, diálogos e sessões reais em Windows, áudio, GPU/monitor/HiDPI disponíveis | Legibilidade, fadiga sonora/visual, falhas reproduzíveis e ambiente; sem supor homologação por smoke oculto |

Ao fechar um lote ou reunir novas sessões, revisar os achados: corrigir primeiro
falhas graves; depois confusão/frustração recorrente; então equilíbrio e
preferências. Registrar observação, hipótese, alteração proposta e resultado da
próxima comparação. Não reequilibrar todas as classes por uma única partida nem
transformar ausência de feedback em aprovação. A falta de playtest não bloqueia
tarefas independentes, mas o aceite público de E5 exige revisão humana.

**Primeira janela de trabalho:** o horizonte de 4–6 semanas do parecer é uma
referência para revisar progresso, não um compromisso de concluir todos os itens.
Concentrar os primeiros lotes em E1 e no piloto da Centelha de E2. Medir custo
de implementação e produção artística antes de comprometer a extensão de E3–E6.

Cada lote deve deixar no documento da entrega um ponto curto de retomada:
objetivo, o que foi implementado, verificações executadas, dúvidas humanas e
próxima ação concreta. Separar estados **planejado**, **implementado**,
**verificado tecnicamente** e **avaliado em partida**. Não abrir outro sistema
administrativo para isso. A base técnica anterior é o lote de foco, com 723
testes registrados; o primeiro lote de E1 mantém seu próprio registro de validação
no [documento de retomada](RETOMADA_E1_IMPACTO_DO_COMBATE.md).

## Histórico dos marcos M1–M7

O roteiro anterior foi revisado após os testes práticos de **13/10/2026**;
M1/M2 foram implementados em **14/10/2026**. Os registros abaixo preservam
entregas, propostas e verificações daquele ciclo. A ordem futura vigente é E1–E6,
acima. M1/M2 têm implementação e verificação automática/gráfica; a validação humana
de dificuldade continua. M3 e a expansão visual do elenco atual foram implementados
em **15/10/2026**. Parte do M6 foi antecipada a pedido do autor antes do M4:
[entrega visual e capturas](EXPANSAO_VISUAL.md).
**M4 implementado em 22/10/2026; M5 implementado em 23/10/2026, com 290 testes,
OpenGL e pacote Windows aprovados. Playtests/balanceamento pendentes;
M7 maior em aberto e M6 em andamento, com lote de diálogos de 23/10/2026 aprovado em
302 testes/OpenGL e execução nativa do pacote Windows.**
O [lote de dano/morte](MARCO_6_DANO_E_MORTE.md) também foi concluído em 23/10/2026,
com **320 testes unitários, OpenGL e execução nativa do pacote Windows aprovados**.
O [lote de cenários e rotas](MARCO_6_CENARIOS_E_ROTAS.md), implementado em
**25/10/2026**, passou em **336 testes de lógica, sem falhas, integração OpenGL e
execução nativa do pacote Windows**. O M6 continua em andamento e depende do
aceite visual humano em partidas completas.
Em **27/10/2026**, o [primeiro incremento do M7](MARCO_7_TUTORIAL_E_CENTELHA.md)
implementou dicas contextuais, guia de jogo e desfecho da Centelha da Insurgência.
Foi **verificado em 27/10/2026**: **372 testes de lógica passaram sem falhas**,
com 36 novos (18 de persistência, 11 do guia e sete da história), e **OpenGL foi
aprovado**, assim como a **execução nativa do pacote Windows**. Playtests humanos
continuam pendentes; os 336 testes pertencem ao lote anterior.
O incremento de **vídeo/janela foi implementado e verificado em 27/10/2026**: F2 nas quatro
entradas, presets, tela cheia na resolução atual do monitor, VSync e prévia de
15 s. **389 testes de lógica passaram, sem falhas ou erros** (base 372 + 12 de
vídeo + cinco do adaptador Gdx com Graphics simulado). **OpenGL e execução nativa
Windows aprovados**. Tela cheia física, vários monitores e HiDPI reais continuam
em revisão manual; 372 é a base histórica anterior.
[Regras e limites do incremento](MARCO_7_VIDEO_E_JANELA.md).
O autor aprovou a produção do [piloto da abertura](PILOTO_DA_ABERTURA.md):
ilustrações em camadas, Zeus clássico e esposa grega adulta. Modelo, persistência,
tela e atlas estão implementados. **412 testes de lógica passaram sem falhas ou
erros**, com 23 novos: sete de story, sete de playback e nove de persistência.
**OpenGL e execução nativa do pacote Windows aprovados em 27/10/2026**.
389 é o histórico anterior.

O incremento seguinte de **controles está implementado**:
F3/CONTROLES, duas associações por ação, teclado/mouse, rascunho e preferências
globais com backup/retry. Preserva os painéis anteriores e pausa no refúgio,
arena e chefe. [Contrato e verificações](MARCO_7_CONTROLES.md).
**424 testes de lógica passaram, sem falhas ou erros; OpenGL e execução nativa
Windows aprovados**. Revisão humana dos controles ainda em aberto.
Os 412 testes e aprovações anteriores pertencem à abertura.

Em **28/10/2026**, o incremento de **tamanho do HUD** foi implementado, com
**439 testes de lógica sem falhas ou erros, integração OpenGL e execução nativa
do pacote Windows aprovadas**:
F2 → TAMANHO DO HUD, faixa 80–125%, prévia local,
rascunho e preferência global independente dos personagens e do modo físico
de vídeo. O lote acrescenta 12 testes de preferências e três de layout.
[Escopo, controles e validação](MARCO_7_ESCALA_HUD.md). Os 424 testes e as
aprovações anteriores pertencem ao remapeamento.

Em **28/10/2026**, o incremento de **três modos de exibição passou em 457 testes
de lógica, sem falhas ou erros, integração OpenGL e execução nativa Windows**:
Janela, Janela sem bordas e Tela cheia no monitor atual, com ajuste à área
útil, cobertura do desktop ou modo exclusivo, conforme a opção. Snapshot
nativo preserva posição/flags na reversão de 15 s, e preferências v1 migram
para mode na v2. Os 439 testes acima pertencem ao HUD.
[Contrato, capturas e resultados](MARCO_7_MODOS_DE_EXIBICAO.md).

Em **29/10/2026**, a retomada por checkpoints entre salas e áreas seguras foi
adotada pelo autor. O incremento acrescenta salvamento antes do combate e nas
telas de recompensa, ferreiro, Camponesa e rota, com **Salvar e sair [F5]**.
A escolha do personagem oferece continuação ou abandono confirmado; fechar
durante um combate volta ao último ponto gravado. A tentativa mantém dádivas,
aliados e decisões já sorteadas. O encerramento usa recibo durável para não
recolher moedas novamente após recarga. **495 testes de lógica, integração OpenGL
e execução nativa do pacote Windows aprovados.**
[Contrato e limites](MARCO_7_CHECKPOINTS.md).

Em **04/11/2026**, iniciou-se a rodada de **balanceamento do Submundo**:
baseline controlado de classes/hordas por `core:balanceBaseline`, exportação
local do histórico por E no relatório e correção da explosão da varinha que
podia perder DPS ao melhorar Cadência. A normalização também reduz a potência
secundária de builds Raras aceleradas e exige revisão em partidas.
O perfil evoluído do baseline usa altar
nível 3 e arma Rara; o piso das hordas não simula habilidade ou combate real.
**515 testes de lógica, integração OpenGL e pacote Windows aprovados** neste lote. Planejar 18 partidas comparáveis
na Média (novo/evoluído por profissão), depois dificuldades/rotas.
[Condições, exportação e roteiro da coleta](MARCO_7_BALANCEAMENTO_SUBMUNDO.md).

O feedback seguinte de **04/11/2026** mantém a prioridade no Submundo: Guardião
ainda fraco e rápidos muito presentes. O lote de [hordas e voadores](MARCO_7_HORDAS_E_VOADORES.md)
acrescenta bandos homogêneos periódicos, pausas dos spawns normais antes/depois,
Morcego do Estige com arte/voo próprios e pressão maior do Guardião. Rápidos
têm menor peso bruto nas ondas normais e limite de 16 vivos. As três metas
continuam separadas. **534 testes de lógica passaram sem falhas ou erros**;
OpenGL e execução nativa Windows deste lote aprovados. Os 515
testes acima pertencem ao incremento anterior de baseline/exportação.
O novo piso de fornecimento mostra uma espera maior pelos rápidos e mais XP
potencial em algumas variações. A próxima coleta deve verificar esses efeitos
junto à redução de proeminência, evitando alongar a sala ou ampliar ganhos
de forma indesejada.

Em **19/11/2026**, o [fornecimento das metas](MARCO_7_FLUXO_DAS_METAS.md) recebeu
uma prioridade discreta nas ondas normais, considerando abates e inimigos vivos.
Troca até um membro da onda para o grupo menos abastecido; quantidade, limites
de rápidos e bandos permanecem. A prioridade termina ao liberar a passagem.
O comparativo de 1.000 pares Estige/Hordas mistas reduz a mediana de 142,08
para 94,17 s e a XP potencial média de 391,37 para 184,85. **547 testes de
lógica, integração OpenGL e execução nativa Windows aprovados**. Validar em partidas
a chegada mais cedo dos rápidos, as escolhas de dádivas e a dificuldade do chefe.

O [lote de presságios](MARCO_7_PRESSAGIOS_E_ROTAS.md) está implementado:
Cinzas/Sombras recebem dois eventos distintos por tentativa, revelados na rota.
Ninhada converte comuns em morcegos; Procissão usa Marcha pesada e primeiro
bando de tanks; Vigília recebe uma carta extra de arqueiros no diretor de E3.
As conversões atuais seguem quotas por família. Recompensas adicionais
usam a coleta já existente. Persistência inclui leitura de checkpoints antigos
como NONE e metadados reais nos relatórios novos. **572 testes de lógica
passaram**, com integração OpenGL e execução nativa Windows aprovadas. `omens.csv` compara 18 cenários,
separando potencial dos inimigos e bônus fixos; partidas continuam necessárias.

Em **20/11/2026**, o [encontro encenado com o Guardião](MARCO_7_CUTSCENE_DO_GUARDIAO.md)
implementa a primeira cutscene na própria sala, por gatilho e eventos, com
conversa, câmera, gesto/objeto, pulo protegido e gravação antes do combate.
Falha de save mantém a arena e permite retry. Checkpoints antigos ficam LEGACY.
**596 testes de lógica, integração OpenGL e execução nativa Windows aprovados**.
O trabalho possui [marcos duráveis de retomada](RETOMADA_CUTSCENE_GUARDIAO.md)
e teste gráfico isolado `lwjgl3:guardianSceneSmoke`. A abertura não foi refeita.

O incremento seguinte, iniciado em **20/11/2026**, acrescenta **CENAS [G]** ao
menu, com a abertura preservada e uma prévia isolada do encontro do Guardião.
Externaliza o roteiro em JSON e separa o ator lógico da fala do nome exibido.
Não altera progressão, recompensas ou checkpoints; I continua como atalho
direto da abertura. A base passou em **611 testes de lógica, OpenGL e execução
nativa Windows**; 596 é o histórico do primeiro piloto. No feedback seguinte,
o autor pediu entrada imediata na cena do Guardião e retratos próprios para
todos os falantes. Esses ajustes também foram implementados e aprovados.
[Marcos atuais e retomada](RETOMADA_NARRATIVA_E_PREVIAS.md).

## Base existente e objetivo

A campanha já permite atravessar o Estige, escolher Cinzas/Sombras ou o Guardião,
retornar ao refúgio e manter profissão, arma forjada e compras. Há nove profissões,
25 dádivas, seis atributos no altar, três NPCs, Arqueiro do Estige, Carrasco,
Fúria dos Deuses, Almas compartilhadas e relatórios por tentativa.
Atena já foi ajustada para +150% de XP, Épica e uma escolha por tentativa.

No registro inicial de **13/10/2026**, a base tinha 201 testes aprovados,
verificação gráfica e pacote Windows validado. Esse número é histórico; os
incrementos posteriores e seus resultados estão registrados acima. O relato
de chefe fácil e interface carregada orientou o balanceamento e o acabamento.

O próximo grande objetivo continua sendo **uma região completa e bem apresentada**.
Expandir depois para Ascensão ao Olimpo e Olimpo/Zeus, dentro da proposta de
30–40 minutos. Novas regiões não devem multiplicar problemas de leitura,
balanceamento ou produção de arte ainda presentes no Submundo.

## Decisões confirmadas pelo autor

| Pedido | Direção registrada |
| --- | --- |
| Dificuldades | Fácil, Média e Difícil; inimigos mais poderosos e recompensas melhores nos níveis superiores |
| Quando escolher | **Na criação do save**, fixa para aquele personagem |
| Fazendeiro | Profissão especial **Épica**; ancinho em estocada e troca para foice com ataque em 360° |
| Desbloqueio do Fazendeiro | Completar um desafio de NPC que tem chance de aparecer em cada run |
| Dádivas | Ampliar opções e incluir uma dádiva exclusiva de cada andar/região |
| Altar | Mais opções de melhorias permanentes |
| HUD | Apenas informações essenciais; XP em barra, sem contador numérico durante o combate |
| Mini-boss | Sons dos seus ataques apenas enquanto ele aparece na tela |
| Guardião | Aumentar o desafio do encontro |
| Feedback de 04/11: rápidos, voador e hordas | Reduzir a presença dos rápidos; bandos periódicos de um único papel com pausa dos spawns normais antes/depois; novo Morcego do Estige |
| Ataques e poderes | Substituir a apresentação por linhas/formas por sprites e animações |
| Tipografia e telas | Nova fonte, menus polidos e conversas com retrato/caixa de diálogo |
| Personagens | Visuais distintos para inimigos e profissões, com mudanças de direção suaves |
| Poder do Submundo — confirmado em 27/10 | Centelha da Insurgência permitirá ferir deuses; agora é conquista narrativa permanente, sem bônus de combate |
| Cutscenes e diálogos futuros — confirmado em 27/10 | Referências Symphony of the Night e Metal Slug: atuação em sprites na sala, retratos, gatilhos espaciais e ações sincronizadas por eventos; geometria 3D texturizada conforme o efeito. Conservar a abertura atual |
| Revisão de cutscenes — 20/11 | Usar os dois vídeos agora em `docs/`; iniciar o encontro do Guardião imediatamente na entrada da arena e exigir retrato próprio por falante nas cenas novas/revisadas. Preservar a composição da abertura em camadas |

Profissão fixa, forja permanente, dádivas temporárias, limite regional de material,
metas independentes de abate e mira pelo mouse continuam sendo regras do jogo.
“Andar” significa uma **região com seu guardião**; Estige, Cinzas e Sombras são
salas do mesmo Submundo.

## Ordem dos marcos anteriores

| Marco | Entrega principal | Dependências | Critério para avançar |
| --- | --- | --- | --- |
| M1 — implementado; playtests pendentes | HUD limpo, áudio do Carrasco e Guardião mais exigente | Base atual | 211 testes/OpenGL aprovados; confirmar ritmo/diversão em partidas completas |
| M2 — implementado; playtests pendentes | Dificuldade fixa por save e recompensas ajustadas | M1 como referência de combate | 222 testes/OpenGL; três modos, migração e crédito único verificados; confirmar economia em partidas |
| M3 — implementado e ampliado | Fontes, atlas, animações e conversa com retratos | M1; migração visual gradual | 241 testes/OpenGL após expansão; revisar movimento e leitura na escala real |
| M4 — implementado; playtests pendentes | Seis dádivas gerais novas, Eco do Estige e três compras do altar | M2/M3 | 263 testes/OpenGL; validar builds, dificuldade e economia em partidas |
| M5 — implementado; playtests pendentes | NPC de desafio, missão persistente e Fazendeiro desbloqueável | M2–M4 | 290 testes/OpenGL/Windows aprovados; validar utilidade das ferramentas e ritmo em partidas |
| M6 — em andamento | Elenco/efeitos, diálogos, dano/morte e cenários/rotas implementados | M3–M5 | Cenários: 336 testes/0 falhas, OpenGL/Windows aprovados; revisar o conjunto em partidas |
| M7 — base implementada; playtests e hardware em revisão | Guia/Centelha, vídeo, abertura, controles, HUD, checkpoints, balanceamento, hordas, presságios, encontro encenado, galeria/JSON, contexto inicial, compactação da XP, diagnóstico local, travessia integrada, ficha e suspensão por foco | M1–M6 | 723 testes, quatro jornadas sintéticas, ficha/foco, OpenGL e Windows aprovados; ensaio sustentado anterior; revisão humana e monitores reais antes da expansão |

Cada marco deve gerar um build jogável e um registro curto dos resultados.
Não há estimativa de prazo fechada: medir o trabalho do primeiro pacote de arte
antes de estimar o restante das profissões e inimigos.

## M1 — Leitura do combate e pressão do Guardião

Implementado em 14/10/2026. Regras, números e verificações da entrega:
[MARCO_1_LEITURA_E_CHEFE.md](MARCO_1_LEITURA_E_CHEFE.md).
Os critérios abaixo orientam também os próximos playtests.

### HUD essencial

Durante hordas: barras de vida, estamina e XP, nível pequeno e progresso compacto
das metas. Ao cumprir as metas, substituir a contagem pelo aviso breve de passagem
liberada e um sinal claro no ponto de saída. Durante o chefe, trocar as metas por
barra de vida do chefe e identificação discreta da fase.

Dano, ataques/s, velocidade, sorte, profissão, raridade, moedas, contadores
detalhados, histórico e textos explicativos ficam em Tab, pausa, altar ou resultado.
O tempo pode ficar na pausa/relatório; a demo de cinco minutos precisa de um
cronômetro discreto por ser uma condição de vitória. A barra de XP representa
XPAtual / XPParaPróximoNível, conserva frações internamente e avisa a subida de nível.

Avisos de ataque, Fúria, dano recebido, defesa e interação são contextuais.
Não esconder informação necessária para reagir: a redução de caminhada na queda
e a disponibilidade do dash precisam de sinais legíveis. Ícones/formas e animações
complementam a cor. Manter a proteção de 1,5 s e liberação do ataque nas escolhas.

**Aceite:** identificar vida, recurso de dash, progresso e saída sem ler uma
planilha; barra de XP correta em coleta fracionária, níveis acumulados, pausa,
Tab, troca de sala e nova tentativa; interface legível em diferentes resoluções.

### Carrasco audível somente na tela

Usar a interseção do sprite do mini-boss com a área de jogo realmente mostrada
pela câmera, considerando recorte/viewport. Distância ao jogador não substitui
essa checagem. Parcialmente visível conta como visível; totalmente fora, não.

Não iniciar sons de preparação/ataque fora da tela e interromper a voz de ataque
daquele emissor se ele sair. Não tocar avisos atrasados ao voltar à tela.
Isso exige identificar as vozes do Carrasco, sem silenciar música, jogador,
Guardião ou outros emissores. A simulação e os projéteis continuam normais;
som de dano efetivamente recebido pelo jogador continua sendo feedback do jogador.

A correção já usa câmera, zoom, viewport e a máscara de opacidade do quadro.
BOSS_WARNING recebe o emissor Carrasco; stopEmitter encerra somente sua voz.
Desenho/pausa também revalidam a visibilidade, sem repetir avisos ao voltar.

**Aceite:** testar bordas, zoom/redimensionamento, pausa, retorno à tela,
morte/saída e outros sons simultâneos. O salto do Guardião continua tendo os
avisos necessários, mesmo quando seu corpo está no ar.

### Guardião com mais desafio

Primeiro registrar tempo de luta, vida de entrada, DPS por origem, proporção
das duas fases, padrões executados, dano recebido e esquivas. Comparar personagem
novo e com altar/forja, rotas direta/opcional, com/sem Atena e classes de
curto alcance, distância, escudo e aliados.

Primeiro ajuste aplicado: vida 500, recuperação 0,95/0,65 s e rajada 5/9,
com velocidade 115/150 e dano 12/14; investida 200/275. O primeiro ciclo apresenta
os quatro padrões; blocos seguintes embaralham todos, sem repetição consecutiva.
O relatório mede duração das fases e padrões iniciados, além dos dados da sala. Evitar que uma build comum mate o chefe antes de conhecer
a segunda fase; não resolver o encontro apenas com uma grande reserva de vida.

Conservar a queda com crescimento até 1,5× o chefe, perseguição contínua,
trava vermelha de 1 s e pressão na caminhada da fase 2, preservando o dash.
Não encurtar essa janela para compensar dificuldade. Não sobrepor perigos que
tornem impossível a esquiva ou deixem o Guerreiro permanentemente sem chance de atacar.

**Aceite:** vencer depende de responder aos padrões; as duas fases aparecem em
lutas representativas; uma profissão não exige uma dádiva específica para vencer.
Dificuldade deve vir também de decisões e posicionamento.

## M2 — Dificuldades, saves e economia

Escolher dificuldade junto à criação do personagem e confirmar antes de salvar.
A dificuldade fica no perfil e em um snapshot da tentativa; não muda no refúgio,
durante a run ou ao recarregar. Criar outro personagem permite outra dificuldade.
Personagens antigos recebem **Média** quando o novo campo estiver ausente.
A dificuldade deve aparecer no cartão do save e no relatório, sem ocupar o HUD.

Implementado em 14/10/2026: [MARCO_2_DIFICULDADES_E_ECONOMIA.md](MARCO_2_DIFICULDADES_E_ECONOMIA.md).
**Números iniciais implementados para teste; balanceamento humano pendente:**

| Modo | Vida dos inimigos | Dano dos inimigos | Óbolos/Almas elegíveis da run |
| --- | --- | --- | --- |
| Fácil | ×0,85 | ×0,75 | ×0,85 |
| Média | ×1 | ×1 | ×1 |
| Difícil | ×1,25 | ×1,20 | ×1,25 |

Aplicar vida/dano a comuns, arqueiros, rápidos, tanks, mini-boss e chefe, em
conjunto com a escala de sala/tempo e Fúria. Média usa a base revisada no M1.
Não acelerar inicialmente o movimento dos rápidos nem reduzir os avisos:
força, ritmo e tempo de reação são variáveis diferentes.

Na primeira rodada, recompensar sobretudo com moedas de abates, baús e conclusão,
mantendo a curva de XP separada. Aumentar XP junto à dificuldade pode dar mais
dádivas e anular parte do desafio, especialmente com Atena.
Avaliar depois probabilidades melhores de dádivas/drop, com limites explícitos,
sorte da profissão e teto de um fragmento por região intactos.

Preservar limites de farming, débito do altar, crédito único e exclusão de saves.
Não multiplicar saldo antigo, presente único de Caronte ou preço do Necromante.
Aplicar modificadores fracionários com acumulador da run e conversão definida
para moedas inteiras, evitando arredondar cada abate comum para cima.
Resultados mostram o ganho efetivo; abandonar não concede bônus de conclusão.

**Aceite:** diferenças mensuráveis nas três dificuldades, progressão confortável
no Fácil e melhor recompensa no Difícil; perfil/backup antigos legíveis;
dificuldade imutável; relatórios antigos tratados como Média; nenhuma duplicação
de moedas, desbloqueios ou fragmentos.

## M3 — Base visual e conversa piloto

Piloto implementado em 15/10/2026: [MARCO_3_BASE_VISUAL.md](MARCO_3_BASE_VISUAL.md).
A direção abaixo foi aplicada ao Caçador/comum, efeitos básicos e diálogo de Caronte;
a revisão artística pelo autor continua necessária antes de estender o conjunto.

As duas imagens anexadas são referências de composição: menu com título forte,
botões e molduras consistentes; conversa com retrato lateral, nome e caixa escura
que deixa o cenário visível. Aplicar essa organização à identidade grega e ao humor
do jogo, com arte própria.

Proposta de direção: pixel art de resolução moderada para o mundo e personagens,
silhuetas claras, paleta controlada e animações suaves; retratos ilustrados para
NPCs. Validar esse conjunto em uma cena antes de produzir todos os assets.
Como candidatos de fonte, testar Cinzel em títulos e Noto Sans em textos,
mantendo acentos portugueses, números e legibilidade em escala pequena.
Fontes decorativas ficam em títulos; corpo de diálogo usa leitura confortável.
Arquivos oficiais: [Cinzel](https://github.com/google/fonts/tree/main/ofl/cinzel)
e [Noto Sans](https://github.com/google/fonts/tree/main/ofl/notosans).

Manter Java/libGDX. A produção visual passa a usar imagens nomeadas em atlas,
animações por estado/direção e estilos compartilhados de interface. libGDX já
oferece organização de sprites em [TextureAtlas/TexturePacker](https://libgdx.com/wiki/tools/texture-packer)
e recursos de fonte/moldura/cor em [Skin](https://libgdx.com/wiki/graphics/2d/scene2d/skin).
Para fontes, usar tamanhos pré-gerados ou avaliar
[gdx-freetype](https://libgdx.com/wiki/extensions/gdx-freetype), que gera BitmapFont
a partir de TTF. O piloto adotou PNG/FNT pré-gerados com FontBaker, incluindo licenças OFL,
sem extensão nativa nova. PilotAtlasBaker produz o atlas nomeado; Main controla sua vida útil.

Criar um pacote piloto: Caçador, comum, flecha/impacto, ícones das três barras,
cartão de dádiva e conversa de Caronte. Centralizar carregamento e descarte;
usar descrições de assets/quadros e diálogos em dados. Separar apresentação das
regras de dano, colisão, recompensa e persistência.

Conversa piloto: retrato com expressão, nome, texto com quebra de linha,
opções/avançar e sinal discreto de continuação. O primeiro clique completa
o texto; outro avança, sem consumir duas falas. Permitir texto instantâneo,
preservar escolhas por teclado/mouse e congelar o combate. Diálogos condicionais
consultam eventos salvos e não concedem recompensas duas vezes.

**Aceite:** pacote piloto coerente nas escalas/resoluções testadas, acentos
completos, texto sem cortes e transições suaves. A cena precisa ser revisada
visualmente antes de repetir o estilo para todo o catálogo.

## M4 — Dádivas regionais e altar

Implementado em **22/10/2026**. [Entrega, custos, limites e capturas](MARCO_4_DADIVAS_E_ALTAR.md).
Amparo, Furor, Fôlego, Rastro, Emboscada, Convergência e Eco do Estige compõem o lote.
Reserva, recuperação de estamina e Armadura completam seis compras em duas páginas.
Os critérios abaixo continuam orientando playtests e as regiões futuras.

### Catálogo de dádivas

Primeiro lote implementado: **seis dádivas gerais e uma exclusiva do Submundo**,
levando o catálogo de 15 para 22. Há dois poderes de sobrevivência/risco, dois de
dash/utilidade e dois de ataque/sinergia, além do eco regional. Os testes verificam
função, orçamento de dano, recargas e limites; equilíbrio/diversão exigem partidas.

Implementados: bônus de um alvo no próximo ataque após dash, defesa breve após
dano e recuperação de estamina limitada por recarga ao abater um alvo. Definir duração, recarga, condição,
limite de rank, raridade e fonte de dano; evitar cadeias infinitas de procs.
Comparar os efeitos por DPS/tempo de ativação, para pistola e foice com vários
alvos não dispararem um benefício muito mais vezes que arco ou ancinho.

Regional implementada: **Eco do Estige**, dano em raio 44 na origem do dash após
0,35 s, com recarga de 3 s e 60% do DPS por nível (até 2).
Ascensão ao Olimpo e Olimpo recebem pelo menos uma dádiva exclusiva cada quando
suas regiões forem produzidas; nomes e efeitos permanecem abertos.

Exclusividade indica **onde obter**, não remoção ao sair: somente a região
correspondente sorteia sua dádiva, e o poder adquirido acompanha a run até a morte.
Não sortear opções de regiões ainda não acessadas; mostrar origem e efeito em Tab.
Pesos por raridade, sorte, limites, cura inútil e opções sem duplicatas continuam.
Revisar o peso efetivo de cada efeito ao ampliar categorias.

**Aceite:** ao menos três builds com decisões diferentes, inclusive para a mesma
profissão; todas as armas aproveitam as opções sem benefício obrigatório;
origem regional respeitada na oferta e poder preservado entre andares.

### Novas compras permanentes

Além de vida, dano e movimento, foram implementadas três opções:

| Compra implementada | Papel | Limite inicial |
| --- | --- | --- |
| Reserva de estamina | Maior capacidade de dash/defesa | +5% por nível, até 5; máximo 125 |
| Recuperação de estamina | Recuperar o recurso mais depressa | +8% por nível, até 5; sem regenerar defendendo |
| Armadura | Reduzir dano recebido | +3 pontos percentuais por nível, até 5; máximo 15% |

Custos por nível: reserva 6/11/16/21/26; recuperação 7/12/17/22/27;
Armadura 5/9/13/17/21. O altar mostra atual → próximo e preço em duas páginas;
compras só são aplicadas após gravação. Adiar sorte permanente e aumento
permanente de XP até revisar economia e raridades, para não neutralizar Apostador,
Atena ou o desafio do Difícil. Custos e bases são pessoais; Almas continuam para
desbloqueios compartilhados. Revisar defesa/dash e chefe também com altar máximo.
Armadura substitui a antiga compra de coleta, convertendo seus níveis sem custo.
Soma com a resistência existente até 75% no total; Amparo multiplica o dano restante.
Ímã e Rastro mantêm seus bônus temporários de coleta.

**Aceite:** variedade de preparação, preços alcançáveis sem farming infinito,
reset das dádivas intacto e snapshot correto dos atributos em novas tentativas.

## M5 — NPC de desafio e Fazendeiro Épico

Implementado em **23/10/2026**, com **290 testes unitários, integração OpenGL e
pacote Windows aprovados**. Balanceamento humano ainda pendente.
[Regras e capturas](MARCO_5_FAZENDEIRO.md).

A raridade Épica é da **profissão**, separada da raridade da arma e das dádivas.
O Fazendeiro começa com ferramentas comuns; uma forja permanente melhora ambas.
O Necromante permanece Lendário, por 1.000 Almas.

A **Camponesa das Cinzas** tem **10% de chance base por run**, multiplicada pela
sorte: Apostador 4× tem **40%**. O sorteio é independente e acontece uma única vez
após liberar a passagem do Estige. O encontro opcional ocorre em segurança,
depois de eventuais recompensa e ferreiro, sem avançar o tempo de combate.
Reabrir telas ou mudar de sala não oferece outro sorteio.

Missão: aceitar, obter uma semente garantida ao derrotar um Carrasco e vencer
o Guardião do Submundo. O Carrasco derrotado antes da aceitação não conta.
A semente é um item de missão, independente da chance e do limite do Fragmento
de Forja. Aceitação e semente persistem entre mortes, abandonos e sessões;
não é preciso cumprir tudo na mesma tentativa nem reencontrar a NPC.

O progresso pertence ao personagem; a conclusão libera o Fazendeiro para
**novos personagens de todos os saves**, sem mudar profissões existentes ou moedas.
Aceitar só altera o estado após gravar. Ganhos de missão ficam em memória para
repetir a gravação; um perfil concluído permite recuperar o acesso global após
falha de gravação. Excluir o personagem apaga sua missão incompleta; uma conclusão
pendente precisa ter o desbloqueio preservado antes da exclusão.
J no refúgio abre o diário; Tab mostra o objetivo da missão aceita na tentativa.

Bases iniciais: vida 120, movimento 57, dash 195 e sorte 1×.

| Ferramenta | Dano / intervalo base | Alcance comum / raro | Comportamento |
| --- | --- | --- | --- |
| Ancinho | 9 / 0,70 s | 52 / 64 | Estocada estreita na direção da mira |
| Foice | 6 / 0,85 s | 34 / 44 | Corte circular de 360° |

**Q** alterna ferramentas somente em combate ativo. A recarga é compartilhada:
trocar não concede golpe extra, reinicia efeitos ou duplica bônus. Dano, cadência
e bônus percentuais seguem a ferramenta ativa. A seleção continua entre salas;
uma nova tentativa começa com ancinho. Há nove profissões em três páginas e
oito saves em duas páginas.

Persistência, migração, falhas/retry, exclusão e criação foram verificadas nas
regras e no fluxo gráfico. **Aceite humano pendente:** comparar ancinho/foice
contra grupos, arqueiros, Carrasco e Guardião, em diferentes dificuldades e
com/sem forja; avaliar espera pelo encontro, leitura das animações e vontade de repetir.

## M6 — Arte e animação da travessia inteira

**Lote de diálogos implementado em 23/10/2026**, com **302 testes unitários,
OpenGL e execução nativa do pacote Windows aprovados**.
[Entrega do lote](MARCO_6_DIALOGOS_E_NPCS.md).
Caronte, Ferreiro e Camponesa recebem quatro expressões cada, com retrato definido
por fala/etapa. As três telas compartilham DialoguePanel e leitura gradual/instantânea;
T mantém o texto já revelado ao mudar o modo.

Caronte conserva seus eventos/presente e acrescenta comentários de missão/forja
sem recompensas novas. O Ferreiro responde a profissão, arma, material, raridade e
sucesso/falha da compra: Espaço/clique na fala lê, 1/E compra e 2/Enter/Esc sai.
A Camponesa mantém uma fala por estado, proteção de 1,5 s, soltura do mouse e diário
por J. Os encontros continuam seguros; leitura não avança combate nem altera compras.

**Parte antecipada em 15/10/2026**, por solicitação do autor antes do M4.
Oito profissões com roupa/arma próprias, oito direções e seis quadros de
caminhada; seis papéis de inimigo com quatro quadros/direção, incluindo Carrasco
e Guardião. Há transição de 0,08 s no protagonista e 0,10 s nos inimigos ao virar, preservando a passada e a mira
independente. Máscaras por corpo/quadro acompanham a orientação predominante.
Baús têm quatro estados, o protagonista tem retrato ilustrado e as 15 dádivas
têm ícones próprios em cartões de tela inteira e na consulta por Tab.
[Implementação, origens e verificação](EXPANSAO_VISUAL.md).

A revisão seguinte integrou as armas aos quadros, criou as quatro diagonais,
poses de ataque das oito profissões, disparo do arqueiro, giro/pedras do Carrasco
e respiração/corrida/ombrada/conjuração/salto/aterrissagem do Guardião.
[Estado vigente](POLIMENTO_VISUAL_E_REFUGIO.md). As armas isoladas aparecem na forja.

As oito classes agora respiram; Caronte, altar e travessia do refúgio têm sprites
animadas, e o refúgio bloqueia ataques. Cinco vistas desenhadas geram oito direções,
com alinhamento dos quadros e cadência revista.

O [lote de dano/morte](MARCO_6_DANO_E_MORTE.md) acrescenta três quadros de impacto
e quatro de queda para todos os corpos de combate, com oito direções lógicas.
Corpos derrotados têm duração e quantidade limitadas e não retêm entidades vivas.
Os ganhos são resolvidos no abate; a apresentação final não adia a liquidação.
As 896 poses e suas máscaras passaram na integração gráfica; 320 testes e pacote
Windows também foram aprovados. Outros NPCs continuam futuros.
Revisar também a apresentação dos novos conteúdos do M5. Preservar escala, continuidade da passada
e orientação da mira ao ampliar as folhas. Avaliar as oito direções em partidas.

**Cenários e rotas implementados em 25/10/2026:** cinco temas distinguem o
refúgio, Estige/demo, Cinzas, Sombras e sala do Guardião. Cada tema tem seis pisos
e três obstáculos; três pisos básicos ocupam aproximadamente 96% das células e
três detalhes, 4%. O atlas compartilhado tem 52 regiões em 1024×1024, com 4 MiB
RGBA: 45 tiles, três ilustrações de destino e quatro quadros da passagem.

Os cartões preservam título, descrição, evento, recompensa, metas e destaque
ao passar o mouse. As ilustrações são recortadas mantendo a proporção; um destino
único fica centralizado. A entrada mantém 0,2 s de espera e soltura do mouse.
A porta animada indica um ponto alcançável, sem exigir proximidade: E/Enter
continua avançando de qualquer posição depois das metas. As bordas desenhadas
ficam fora dos limites caminháveis existentes.

TileLayout conserva exatamente a sequência de java.util.Random da colisão
anterior; hashes visuais são separados. Navegação não cria tiles visuais, e o
cache tem teto de 8.192, janela com margem e suporte ao zoom. Os mapas emprestam
o atlas de PilotArt. Economia, RNG de gameplay, saves e IDs não mudam; não foi
acrescentada uma região. **336 testes/0 falhas, OpenGL e execução nativa do pacote
Windows aprovados.** A verificação nativa usa Java incluído, PATH sem Java externo,
áudio OpenAL nativo silenciado e saves em memória.
[Entrega e revisão](MARCO_6_CENARIOS_E_ROTAS.md).

Socos, cortes, feitiços, maldição, aura, escudo, raios, pedras e flechas já usam
sprites/efeitos. Marcas, mira, giro, leque, investida e queda também têm avisos
animados por imagens, usando centros/raios/tempos dos modelos. ShapeRenderer
permanece nas interfaces; a geometria de cálculo segue no movimento e colisão.

Atualizar máscaras para os novos quadros de corpo e manter a navegação separada
de acessórios/brilhos da arma. Efeitos não podem adicionar contato invisível.
Limitar duração/quantidade de partículas e reutilizar recursos; medir tempo de
quadro/memória com hordas, aliados e efeitos simultâneos.

Aplicar a mesma fonte, molduras, ícones e feedback a menu, criação de save,
profissões, altar, diálogos, rotas, pausa, resultado e histórico. Retratos de
Caronte, Ferreiro e Camponesa já têm expressões e estados de conversa neste lote;
validar sua leitura e coerência durante uma travessia completa.
Registrar origem/licença dos assets incorporados e manter revisão humana das
folhas geradas, especialmente consistência entre quadros.

**Aceite:** nenhuma troca de direção brusca ou silhueta ambígua na amostra aprovada;
ataques reconhecíveis com vários efeitos; área desenhada coerente com dano;
fontes/diálogos sem cortes; desempenho comparável à base e recursos liberados
ao trocar de tela. Avaliação humana obrigatória para animação e mistura sonora.

## M7 — Fechar o Submundo e preparar a expansão

O **primeiro incremento foi implementado e verificado em 27/10/2026**:
tutorial contextual com uma dica por vez, guia por F1 e desfecho da primeira
travessia. H controla dicas por personagem; aprendizados e preferência ficam
no save. O guia pausa a simulação e não substitui os avisos de combate.

O autor aprovou a **Centelha da Insurgência**, que permitirá ferir os deuses.
Neste lote ela é uma conquista narrativa permanente por vitória real no
Submundo, sem bônus em combate. Depois da queda do Guardião, Caronte explica
o poder e o protagonista escolhe voltar voluntariamente ao refúgio para preparar
a ascensão. Zeus e o resgate continuam como objetivo futuro.

A leitura tem proteção de 1,5 s/soltura, modo gradual/instantâneo e adiamento por
Esc. V no refúgio e C no resultado retomam/reveem a conversa sem duplicar ganhos.
Concluir a leitura impede sua abertura automática nas próximas vitórias.
Migração e progresso pessoal, inclusive falhas/retry, estão no
[documento do incremento](MARCO_7_TUTORIAL_E_CENTELHA.md).

Ampliar desafios/eventos que mudem escolhas de rota, preservando sua duração:
recompensas distintas, modificadores de combate e encontros narrativos.
Caronte comenta a maldição; Ferreiro reage à arma; o NPC do Fazendeiro conecta
o desafio ao mundo. Externalizar textos e registrar condições/eventos no save.
Desenvolver a aplicação jogável futura da Centelha e a passagem à próxima região,
preservando o nome e a função narrativa já aprovados.

Validar o tutorial em partidas. O incremento de janela foi **implementado e verificado em 27/10/2026**:
janela/tela cheia na resolução atual do monitor, presets de 800×450 a 1920×1080,
VSync (desligado: 120 FPS) e prévia de 15 s com confirmação/reversão. Preferências
globais usam video-settings.json independente dos saves, com backup e retry S
no painel. F2 no menu/refúgio/arena/chefe pausa sem trocar a tentativa.
Os 389 testes de lógica passaram sem falhas ou erros, com OpenGL e execução nativa
Windows aprovados. Testes com backend falso não homologam tela cheia física;
monitores reais, resoluções e HiDPI continuam em revisão manual.
[Detalhes](MARCO_7_VIDEO_E_JANELA.md).
O tamanho do HUD e o remapeamento têm incrementos separados, descritos abaixo.

**Piloto da abertura implementado e verificado em 27/10/2026:** seis quadros/45 s com
ilustrações em camadas, Zeus clássico e esposa grega adulta, conforme escolhas
do autor. I no menu abre prévia sem criar personagem; I no refúgio revê sem
ganhos. Personagens pendentes veem a história após confirmar profissão, antes
do refúgio. Espaço pausa, Enter avança após 1,5 s, Esc pede pulo confirmado e
F2 conserva a cena ao abrir vídeo. Cinematics pessoais distinguem UNSEEN,
COMPLETED, SKIPPED e LEGACY sem alterar fatos de combate. Fechar no meio não
conclui; autosave falho retém o registro para retry S no refúgio.
Os 412 testes de lógica passaram, sem falhas ou erros; OpenGL e a execução
nativa Windows do piloto foram aprovados, com atlas fechado e desenhado pelo
diagnóstico do executável empacotado.
É um piloto para refinamento de movimento, composição, legendas e sons,
sem encerrar o acabamento cinematográfico. [Direção adotada](CUTSCENES_E_ABERTURA.md)
e [implementação do piloto](PILOTO_DA_ABERTURA.md).

**Direção registrada em 27/10/2026, sem refazer a abertura:** o autor
escolheu Symphony of the Night e Metal Slug como referências de encenação e
animação. A proposta de protótipo na sala foi implementada no Guardião em
**20/11/2026**, com gatilho por cruzamento, modo CUTSCENE, fala/retrato, gesto
e objeto por eventos, pulo seguro e devolução do controle. O feedback seguinte
substitui o cruzamento por início imediato ao entrar na arena do Guardião;
gatilhos espaciais continuam disponíveis para outras cenas. A abertura existente
continua intacta. Planos/geometria 3D texturizados, áudio real e novas atuações
continuam futuros, conforme o efeito exigido e o custo medido.
[Direção, referências dos vídeos e contrato técnico](CUTSCENES_E_ABERTURA.md).

**Galeria e roteiro editável — base verificada em 611 testes, OpenGL e Windows:** CENAS [G] reúne abertura e
encontro do Guardião para revisão, com I direto da abertura mantido. A prévia
do encontro começa automaticamente, usa a profissão atual ou Caçador em slot
vazio e uma sessão isolada. Conclusão/pulo voltam à galeria antes do combate;
não há gravação de progresso, liquidação, ganhos ou alteração da tentativa suspensa.
Proteção de 0,2 s e soltura das entradas impedem reabrir uma cena por comando
mantido. F2/F3/O/Tab congelam a apresentação; F1/H ficam sem ação na prévia
para não registrar guia ou preferência no personagem.

O arquivo `core/assets/cinematics/guardian-intro.json` conserva
`guardian-intro-v1`, tempos, ações e estado final do piloto. Um parser limitado
valida campos, tipos, atores, limites e identidades. `Say.actorId` e
`CutsceneDirector.speakerActor()` separam o ator do nome exibido, permitindo
revisar as falas sem depender do texto “Guardião” para selecionar o retrato.
O [guia de edição](CUTSCENES_E_ABERTURA.md#roteiro-editável-do-encontro) explica
esse contrato. A base não acrescentou falas condicionais, arte, áudio real,
3D ou região. Conservar a invariância dos saves com slot vazio/tentativa suspensa,
pausa/overlays, pulo e retorno protegido nos ajustes seguintes.
[Marcos e verificações](RETOMADA_NARRATIVA_E_PREVIAS.md).

**Ajuste implementado — entrada imediata e identidade dos falantes:** iniciar a cena
pendente assim que a arena do Guardião carrega, sem exigir movimento até uma
faixa. Os movimentos do roteiro continuam automáticos e as cenas já registradas
mantêm a política de checkpoint. O retrato próprio do Guardião substitui
o recorte do sprite. Cada personagem que fala em cenas novas ou
revisadas deve ter seu retrato associado ao ID lógico, coerente com o corpo e
o nome; não reutilizar a imagem de outro personagem como substituto.

Os vídeos de referência de Castlevania e Metal Slug (cópias locais do autor, fora do repositório)
foram reexaminados localmente por amostragem em 20/11: o primeiro orienta a
alternância de retratos/falantes com atores presentes na sala; o segundo,
reações de corpo inteiro, gestos e encadeamento de ações. Metadados, hashes,
amostras e limites dessa observação estão na
[direção de cutscenes](CUTSCENES_E_ABERTURA.md#direção-para-as-próximas-cutscenes-e-diálogos).
A revisão não refaz agora a abertura em camadas, nem acrescenta voz, 3D ou
região. Entrada automática, identidade dos dois retratos, leitura, pulo, saves
e transição ao combate passaram em 611 testes, OpenGL e Windows. A revisão
humana do ritmo e das poses continua em partidas.

**Remapeamento implementado, com 424 testes, OpenGL e Windows aprovados:** F3 abre controles pelo
menu e sobrepõe o painel no refúgio/arena/chefe, conservando seus estados. Onze
ações têm um ou dois comandos de teclado/mouse, com captura protegida,
conflitos explícitos, rascunho, restauração e salvamento global. Menus e mira
conservam seus controles próprios. Bloquear entradas seguradas até soltar ao
voltar; guardas de escolha continuam consultando o ataque físico.
[Detalhes, capturas e resultados](MARCO_7_CONTROLES.md). O diagnóstico do pacote
desenha a tela de controles com preferências em memória. A revisão humana
dos controles e o restante do M7 permanecem em aberto.

**Tamanho do HUD implementado em 28/10/2026, com 439 testes, OpenGL e Windows aprovados:** F2 abre
uma página separada com prévia local, ajuste de 80% a 125%, presets e rascunho.
Salvar aplica uma preferência global em hud-settings.json com backup/retry.
Esc volta à imagem; F2 fecha. Indicadores do jogador, metas/relógio e barra/
aviso do chefe escalam por âncoras; o aviso fica alinhado à coluna direita.
Mundo, câmera, colisões, menus, diálogos, cutscenes e rodapés mantêm o layout.
[Contrato do incremento](MARCO_7_ESCALA_HUD.md). A validação final cobre todas
as porcentagens, textos e separação de caixas em duas resoluções, rascunho,
persistência e estados pausados. Arrasto é cancelado por F3/pausa da aplicação,
exigindo soltura e proteção de 0,2 s na volta. A execução nativa Windows passou
com Java incluído, perfis em memória e a página do HUD desenhada pelo diagnóstico.

**Checkpoints implementados e verificados em 29/10/2026:** interromper/retomar entre salas e áreas
seguras. Gravar no início das salas e nas telas de recompensa, ferreiro,
Camponesa e rota; F5 salva e volta ao menu sem liquidar a tentativa. A continuação
preserva poderes, aliados, relógios e decisões daquele ponto. Fechar durante o
combate reinicia a sala pelo último checkpoint. Não serializar entidades/telas.
Migração pessoal/compartilhada v1 → v2 e recibos de encerramento impedem duplicar
moedas após recarga; backup terminal não deve reabrir tentativa encerrada.
[Implementação, limites e verificação](MARCO_7_CHECKPOINTS.md).

**Modos de exibição implementados em 28/10/2026, com 457 testes, OpenGL e Windows aprovados:** F2 oferece janela decorada,
janela sem bordas e tela cheia exclusiva, adaptadas ao monitor atual. A janela
cabe na área útil; os outros modos usam a área/resolução do monitor e guardam
o tamanho preferido da janela. Reversão por prazo/Esc/F2/pausa/fechamento usa
snapshot de posição, dimensões, monitor e flags, com fallback seguro quando
necessário. Usar geometria lógica para HiDPI e origens negativas. Preferências
globais migram v1 → v2 sem alterar HUD, controles ou saves. A confirmação
verifica a geometria real, inclusive depois de mover sem bordas com Win+setas.
O diagnóstico opcional do pacote aplica três modos reais numa janela oculta
e restaura o snapshot; a execução passou com PACKAGED_DISPLAY_MODES_SMOKE_OK,
Java incluído e preferências em memória, no monitor atual e sem escolher outra
resolução/taxa. Uso visível/Alt+Tab, vários monitores e HiDPI reais permanecem
em revisão; essa aprovação não encerra o M7 maior.
[Contrato e limites](MARCO_7_MODOS_DE_EXIBICAO.md).

Repetir travessias por profissão/dificuldade e comparar personagem novo/evoluído,
rotas e builds. Testar sessões longas, pausa/Tab/Alt+Tab, minimizar, resoluções,
falhas de gravação, exclusão de personagem e outro hardware Windows.
Conservar a meta anterior de feedback de pelo menos cinco pessoas externas ao projeto.

A expansão de Ascensão/Olimpo, seus inimigos, dádivas e chefes segue E6 da
sequência atual. A revisão sonora e os materiais de divulgação começam antes,
em paralelo a E1–E4; o fechamento da demo pública fica em E5.
Preparação Steam e homologação continuam no [plano de lançamento](PLANO_DE_LANCAMENTO.md).

**Aceite:** repetir a região gera decisões novas e mantém objetivos claros;
nenhuma build domina as demais em todas as situações; curva e economia registradas
por dificuldade; produção de nova região reutiliza dados/assets e os mesmos sistemas.

## Registro de fechamento do ciclo anterior e pendências humanas

Este registro descreve as últimas entregas de M7, não a próxima fila de
implementação. O primeiro lote de E1 e o piloto de ativação de E2 estão concluídos
tecnicamente. O lote de dádivas de comportamento e combinações foi implementado
e tecnicamente verificado em 03/12/2026. O próximo marco planejado é E3, conforme a
sequência atual no início do documento.
As revisões humanas abaixo acompanham o desenvolvimento em paralelo.

A sequência de **29/11/2026** completa a suspensão por foco/Alt+Tab/minimização:
Main deixa de renderizar/processar a tela, preserva modais/cenas e exige nova
confirmação com entradas liberadas para voltar. A prévia de vídeo é revertida;
arrastos/capturas têm guardas reiniciadas sem gravação. [Contrato](MARCO_7_FOCO_E_PAUSA.md),
[marcos e resultados](RETOMADA_FOCO_E_PAUSA.md). Continua necessária a revisão
visível no Windows e em outras combinações de monitores/HiDPI.
**723 testes, smoke isolado, OpenGL completo e Windows nativo aprovados**, com
hashes do conteúdo conferidos. O diagnóstico usa callbacks controlados sem
alterar o foco real do desktop; preservar a revisão visível como aceite aberto.

O incremento de **29/11/2026** inicia o inventário com a ficha do personagem:
atributos base/permanentes/atuais, arma/raridade, recursos e progresso em duas
páginas. TAB abre no refúgio; TAB → C alterna dádivas/ficha na tentativa. Consulta
pausa a simulação, usa recursos existentes e não grava progresso. [Contrato](MARCO_7_FICHA_DO_PERSONAGEM.md),
[marcos e validação](RETOMADA_FICHA_DO_PERSONAGEM.md). O escopo de outros itens
guardáveis e equipamentos permanece para definição posterior.
**710 testes, smoke isolado, OpenGL completo e Windows nativo aprovados**,
com revisão visual em 800×600 e hashes do pacote conferidos. O refúgio mostra
a prévia da próxima tentativa; a coluna Atual pertence à tentativa em andamento.

A sequência de **28/11/2026** verifica agora a travessia integrada do Submundo:
três vitórias pelas rotas atuais e uma morte, com JSON em memória, retorno ao
refúgio e nova tentativa. A auditoria também encontrou entrada diagonal em
quinas; a correção consulta Y após aplicar X. Abates e dano letal são preparados
no ensaio, sem tirar conclusões de equilíbrio. [Escopo](MARCO_7_TRAVESSIA_INTEGRADA.md),
[marcos e validação](RETOMADA_TRAVESSIA_SUBMUNDO.md). A rodada humana continua
pendente; o autor confirmou que ainda não testou esta versão.
Os ensaios isolados, OpenGL completo e os três diagnósticos Windows passaram;
JAR, instruções e Jogador.class conferidos por hash. As quatro jornadas
verificam crédito único e uma tentativa seguinte com forja/altar permanentes
e dádivas resetadas. Não são partidas humanas nem medição de dificuldade.

O incremento de **28/11/2026** acrescenta diagnóstico local no menu (D), com
exportação manual (E) de observações limitadas de frames/heap e ambiente, e
logs de falhas Java com rotação. Não acrescenta informação permanente ao HUD
nem coleta progresso do jogador. [Uso e limites](MARCO_7_DIAGNOSTICO_LOCAL.md),
[estado da validação e marcos](RETOMADA_DIAGNOSTICO_LOCAL.md).
**698 testes, OpenGL completo e Windows nativo aprovados**, com hashes do pacote
conferidos. Playtests completos e triagem orientam os ajustes do Submundo,
sem impedir o desenvolvimento independente dos lotes E1–E4.

O incremento de **25/11/2026** trata a estabilidade de sessões prolongadas.
A auditoria identificou cristais de XP acumulando na mesma área, fora do ímã,
sem compactação. O lote agrupa cristais distantes da atração em células de
8×8, conservando a XP base e protegendo os cristais próximos do jogador.
Listas com até 256 cristais não são agrupadas; overflow de um cristal conserva
outro, sem perda do excedente. Não há teto global fixo ou descarte extra de XP.
A integração passou em **641 testes**, OpenGL completo e Windows nativo.

Além da regressão rápida, uma tarefa separada `:lwjgl3:stabilitySmoke` verifica
600 segundos simulados e dez ciclos de telas, com entidades/cache limitados e
recursos gráficos voltando à referência aquecida. Tempos de renderização e
heap são observações técnicas; não equivalem a FPS real, GPU/VRAM ou homologação.
[Contrato e limites](MARCO_7_ESTABILIDADE_E_XP.md) e
[marcos de retomada](RETOMADA_ESTABILIDADE_E_XP.md).

O incremento iniciado em **21/11/2026** prepara a próxima rodada de partidas:
registrar automaticamente início UTC, revisão de balanceamento, seis níveis
do altar e raridade inicial da arma; conservar esse contexto na retomada e
exportá-lo com os relatórios. A revisão inicial é `submundo-2026-11-21-r1`.
Dados antigos continuam desconhecidos, sem inferir contexto atual. Este lote
passou em **631 testes de lógica, OpenGL completo e Windows nativo**, com hashes
conferidos no [registro de retomada](RETOMADA_CONTEXTO_DAS_PARTIDAS.md).
O trabalho não altera dano, vida, probabilidades, custos ou metas por hipótese.

Galeria, entrada imediata e retrato próprio estão implementados e verificados:
611 testes de lógica, OpenGL completo e Windows nativo, com hashes do pacote
conferidos no [registro de retomada](RETOMADA_NARRATIVA_E_PREVIAS.md).
Usar CENAS [G] para revisar ritmo, falas, poses e enquadramento do encontro
sem repetir a travessia; confirmar em campanha a passagem ao combate. A revisão
humana do M6 e o fechamento do M7 continuam abertos.

Checkpoints, hordas periódicas, voador e Guardião estão verificados. O ajuste
de fornecimento das metas fecha o gargalo técnico identificado no baseline;
continuar a rodada de balanceamento do Submundo em partidas completas,
apoiada na comparação anterior/atual e na exportação de relatórios.
Comparar personagens novos/evoluídos por profissão e dificuldade,
incluindo Fazendeiro/Necromante, rotas diretas/opcionais, tempo até as passagens,
pressão dos rápidos, Guardião e economia. Comparar também a espera pela última
meta e a XP coletada: reduzir a proeminência dos rápidos não deve alongar a sala
nem multiplicar ganhos sem intenção. Ajustes precisam registrar o problema
observado e o efeito esperado para a rodada seguinte.

O ensaio anterior iniciou a verificação automatizada de estabilidade; a avaliação
de sessões longas e apresentação em hardware Windows real continua necessária.
O diagnóstico local apoia essa investigação; ainda é necessário observar partidas
e outros monitores/GPUs. Os **presságios nas salas opcionais** acrescentam composição e
recompensa anunciadas nos cartões, sorteadas uma vez por tentativa e preservadas
na retomada. Comparar suas escolhas, economia e pressão em partidas; não há
salas adicionais. O primeiro protótipo de cutscene por gatilhos/eventos já está
implementado no Guardião; a galeria e o roteiro externo facilitam revisar ritmo,
poses e diálogo, preservando a confirmação em campanha da passagem ao combate.
O retrato próprio do Guardião pertence ao ajuste atual; voz real, falas
condicionais, novos atores/atuações e geometria 3D ficam para cenas que os demandem.
A abertura atual é preservada. A aplicação jogável da Centelha foi antecipada
para E2; a preparação artística/sonora e de divulgação corre em paralelo.
Ascensão, Olimpo e Zeus continuam na expansão por regiões de E6.

### Rodada de partidas com contexto

O contexto automático evita transcrever altar, raridade inicial e revisão em
tentativas novas. Continuar anotando percepção de pressão dos rápidos, espera
pela última meta, clareza dos avisos, ritmo da cutscene e do chefe, legibilidade
e vontade de repetir. Registrar os passos de falhas de navegação/entrada/save.
O modelo não transforma essas observações em conclusões automáticas.

A matriz abaixo é uma **triagem inicial de cobertura**, com uma tentativa por
profissão em cada bloco: 18 partidas se todos forem executados. Não é a combinação
completa das nove profissões, três dificuldades, progressões e rotas, nem um
experimento pareado. Usar os personagens disponíveis; profissões bloqueadas
podem ficar pendentes, sem editar saves para fabricar progressão.

| Bloco | Dificuldade | Personagem | Rota | Profissões |
| --- | --- | --- | --- | --- |
| A | Fácil | Novo | Direta ao Guardião | Caçador, Ferreiro, Apostador |
| B | Fácil | Evoluído | Uma sala opcional | Feiticeira, Sacerdote, Guerreiro |
| C | Média | Novo | Uma sala opcional | Vigilante, Necromante, Fazendeiro |
| D | Média | Evoluído | Direta ao Guardião | Caçador, Ferreiro, Apostador |
| E | Difícil | Novo | Direta ao Guardião | Feiticeira, Sacerdote, Guerreiro |
| F | Difícil | Evoluído | Uma sala opcional | Vigilante, Necromante, Fazendeiro |

Novo significa sem compras do altar e arma Comum; evoluído significa um
personagem com progressão real disponível. Os níveis/raridade exatos ficam
no relatório, em vez de tratar todos os evoluídos como equivalentes. Quando
houver sala opcional, anotar Cinzas ou Sombras e conservar o presságio registrado.
Salvar/retomar entre salas em parte das tentativas para conferir continuidade.

Uma hipótese descoberta nessa triagem exige uma comparação adicional que fixe
profissão, dificuldade, rota, revisão e progressão inicial, alterando apenas a
condição investigada quando possível. Não comparar, por exemplo, o tempo do
bloco A com D como prova de força da classe: dificuldade e altar mudaram juntos.
Separar registros conhecidos dos legados e exportar o histórico regularmente,
pois o limite é de 20 tentativas globais. Isso prepara ajustes medidos do
Submundo; não comprova equilíbrio ou encerra o aceite humano do M6/M7.

**Entrega artística antecipada concluída para o elenco atual**:
[EXPANSAO_VISUAL.md](EXPANSAO_VISUAL.md). Revisar caminhada/viradas, distinção dos
inimigos, armas, poderes, baús e o menu de dádivas numa travessia completa.
Os 241 testes e a integração gráfica verificam regras/recursos; o parecer do
autor orienta o próximo acabamento.

**M4 e M5 implementados e verificados:** jogar o desafio com personagens
novos/evoluídos nas três dificuldades, incluindo desbloqueio e troca de ferramentas.
Revisar as três famílias de builds, o altar e a espera pelo encontro da Camponesa.

O primeiro incremento do M7 passou em 372 testes de lógica/zero falhas, OpenGL
e execução nativa Windows. Partidas continuam pendentes. A revisão humana do M6 segue em paralelo; avaliar
clareza das dicas e do desfecho antes de produzir outras regiões.
Ajustar chance do encontro, bases das ferramentas, dádivas e
custos do altar a partir das partidas; preservar as regras de persistência e
os limites regionais já estabelecidos.
O lote de diálogos de 23/10 passou nos testes de regras, OpenGL e execução nativa
do pacote Windows. As novas poses de dano/morte também foram verificadas.
Os cenários do Submundo e as rotas foram implementados em 25/10, com 336 testes
de lógica/0 falhas, OpenGL e execução nativa do pacote Windows aprovados.
Revisar contraste dos perigos, obstáculos, portais e cartões em partidas
completas durante os próximos lotes; novas regiões seguem o recorte de E6.

Documentos relacionados: [design](DESIGN_DO_JOGO.md),
[balanceamento e saves](BALANCEAMENTO_E_SAVES.md), [arte](ARTE_DA_DEMO.md),
[chefe](CHEFE_DO_SUBMUNDO.md), [classes](CLASSES_SINERGIAS_E_DESTINO.md),
[refúgio](REFUGIO_E_PROGRESSAO.md) e [áudio](AUDIO_E_FEEDBACK.md).


# Atributos, dificuldade e saves

Revisão dos atributos/XP em 13/10/2026 e incorporação do parecer dos playtests.
Os números implementados abaixo são provisórios; testes automáticos verificam
regras, sem comprovar equilíbrio ou diversão.

**Atualização de 08/12/2026 — E4 implementado e tecnicamente verificado:**
[Pacto de Caronte e Passo da Travessia](E4_PACTO_E_TRAVESSIA.md). Uma oferta por
tentativa antes de Cinzas/Sombras permite aceitar +25% ao dano dos inimigos só
na sala anunciada, sem vida extra. Cumprir as três metas prepara o prêmio;
sair vivo confirma **15 Óbolos fixos** e desbloqueio pessoal. Recusar/Esc é
gravado e retorna à rota sem encerrar a tentativa ou sortear outra oferta.

Os 15 Óbolos são somados **depois** da escala da dificuldade: continuam 15 no
Fácil, Médio e Difícil, além dos ganhos normais. Entram na contabilidade da
tentativa, com liquidação única no retorno. Morte/abandono antes da cobrança
falha o pacto; morte posterior não remove o prêmio confirmado. Não há recurso
novo ou alteração no limite de material da forja.

| Estilo pessoal gratuito no altar | Duração do dash | Recarga |
| --- | --- | --- |
| Normal, padrão e demo | 0,15 s | 1 s |
| Travessia, liberado pelo pacto | 0,1875 s, +25% | 1,5 s, +50% |

Velocidade e custo de estamina são iguais, sem acrescentar invulnerabilidade.
A seleção vale para novas tentativas e pode voltar a Normal; fica bloqueada
com checkpoint ou liquidação pendente. Retomada conserva seu snapshot.
Envelope 3/perfil 2 continuam compatíveis; jogador v3 lê v2 como Normal.
Pacto ausente em checkpoint antigo vira LEGACY. O contexto inicial registra o
estilo, com valor legado Normal, e o CSV acrescenta a coluna ao fim.
Revisão nova: `submundo-2026-12-08-pacto-r1`. Os 877 testes anteriores são
históricos. E4 passou em **910 testes unitários, incluindo 33 novos, sem falhas,
erros ou ignorados, OpenGL focado/completo e execução nativa Windows**; provas
deste lote em [RETOMADA_E4_RISCO_E_ESCOLHAS.md](RETOMADA_E4_RISCO_E_ESCOLHAS.md).
Playtests avaliam quando o risco compensa e a troca de alcance por frequência.

**Atualização de 07/12/2026 — quarto lote E3, implementado e tecnicamente verificado:**
[arena do Guardião](E3_ARENA_DO_GUARDIAO.md). Após 50% da vida ou menos,
selos fixos de raio 22 alternam entre laterais e extremidades: aviso 2,4 s,
atividade 3 s e descanso 2,2 s. SIDES usa seis centros por lateral e ENDS onze
por extremidade, sem criar obstáculos ou modificar vida/dano dos ataques atuais.

Dano base 10 recebe a dificuldade dos inimigos na entrada; recarga compartilhada
de 0,8 s impede acúmulo de círculos. Colisão com máscara opaca; sem defesa/parry,
mantendo resistência, Égide e proteção de ressurreição. A região x=54..426,
y=54..186 fica livre dos novos selos, mas os demais ataques continuam valendo.
O Guerreiro com guarda pode percorrer 66 unidades no aviso sem bônus; fuga em
cantos/bordas foi verificada tecnicamente, enquanto a pressão das combinações
continua sendo avaliada em partidas.

Toda a Queda, inclusive recuperação, cancela o perigo. A retomada inicia a
próxima orientação com aviso integral; pausas não criam geração ou dano atrasado.
O estado é local, sem RNG ou schema novo. Novas partidas usam
`submundo-2026-12-07-arena-r1`; checkpoint/jogador/dádivas/parry seguem 3/2/1/1.
**877 testes unitários aprovados, incluindo 15 novos, sem falhas, erros ou
testes ignorados, OpenGL focado/completo e execução nativa Windows aprovados.**
As provas do lote 3 permanecem históricas. Resultados deste lote em
[RETOMADA_E3_ARENA_DO_GUARDIAO.md](RETOMADA_E3_ARENA_DO_GUARDIAO.md).
E3 e o aceite de balanceamento permanecem abertos, com playtests paralelos.

**Atualização de 07/12/2026 — terceiro lote E3, implementado e tecnicamente verificado:**
[composições de encontros](E3_COMPOSICOES_DE_ENCONTROS.md). Famílias de três
ondas normais organizam os papéis sem mudar a lista de tipos após `GoalSupply`,
sua ordem/tamanho, a cadência ou as três metas. A formação agrupa apenas novos
spawns fora da câmera atual; não reposiciona os inimigos presentes.

Quotas por família: um Arauto na Escolta, até dois arqueiros na Vigília, um
Destilador na Destilaria e um morcego na Revoada exclusiva da Ninhada. Patrulha
mantém papéis básicos. Os limites por onda/mundo continuam vigentes; a criação
real consome a quota. Papéis sem capacidade ou tempo de liberação viram básicos.
O baralho de cada tentativa/sala tem aleatoriedade própria, sem afetar dádivas,
recompensas ou bandos; presságios alteram suas cartas e preservam a variação de
tipos. O registro local reinicia ao retomar o começo da sala, sem novo schema.

Neste lote da campanha, as quotas planejadas substituem as chances por slot
descritas nos históricos dos lotes 1/2 abaixo. A demo e os helpers legados
mantêm o comportamento anterior. Os novos grupos não somam geração nem
aumentam o limite dos rápidos. Arauto e Destilador não são acrescentados juntos;
Destilaria também evita controlador com mais de oito rápidos ativos ou mais
de um rápido na onda. Novas partidas usam `submundo-2026-12-07-composicoes-r1`.
**862 testes unitários sem falhas, erros ou testes ignorados, OpenGL
focado/completo e execução nativa do ZIP Windows auditado aprovados.** Pressão,
duração e variedade continuam nos playtests paralelos.
[Retomada](RETOMADA_E3_COMPOSICOES.md).

**Atualização de 07/12/2026 — segundo lote E3, iniciado em 06/12:**
[Destilador do Estige](E3_DESTILADOR_E_CONTROLE_DE_TERRENO.md), tecnicamente
verificado: **844 testes unitários sem falhas, OpenGL focado/completo e execução
nativa do pacote Windows aprovados**. Vida 22,
contato 4, caminhada 20, campo 8, XP 4, Almas 3 e força 2,2. Vida/dano recebem
a dificuldade atual na criação, como os demais inimigos.

O aviso trava na posição do jogador por 1,5 s, raio 22; depois ativa uma poça
por 3,4 s. Até dois campos contando avisos compartilham uma recarga de dano de
0,8 s, sem somar impactos sobrepostos. O emissor recupera por 2 s. A colocação
exige visão/ocupação e fuga livre: 16 destinos a raio 36, com margem corporal 13
e fora dos outros campos.
O Guerreiro com guarda anda 27,5/s e pode escapar no aviso sem dash. O dano de
chão não permite defesa/parry e usa a máscara alfa real do jogador.

No lote 2, conversão de Comum em onda normal da campanha após 30 s, chance inicial de 14%,
máximo um vivo/um por onda. Controladores e arqueiros dividem seis vivos/dois
por onda. O Arauto não protege esse papel. Morte/descarte/saída da visão cancela
campos; WARNING/HORDE/RECOVERY suspendem o lançamento e limpam as áreas no
tempo exato da janela, sem consumir lotes da horda. Metas e bandos são preservados.

Novas partidas usam `submundo-2026-12-06-terreno-r1`; retomadas mantêm seu contexto
inicial. Schemas seguem checkpoint 3, jogador 2, dádivas 1 e parry 1, sem mudar
o fingerprint. Campos são locais e não pagam recompensa por nascer/desaparecer;
a derrota continua sendo a origem de XP/Almas. Equilíbrio/leitura seguem em
playtests paralelos; as composições estão no terceiro lote acima e a arena do
Guardião está tecnicamente verificada no quarto lote acima.

**Atualização de 06/12/2026 — primeiro lote E3:**
[Arauto do Tártaro e entrada do Carrasco](E3_ARAUTO_E_ENTRADA_DO_CARRASCO.md)
implementados e tecnicamente verificados: **824 testes unitários sem falhas,
OpenGL focado/completo e execução nativa do pacote Windows aprovados**. Novas
partidas daquele lote usaram `submundo-2026-12-06-encontros-r1`; checkpoints
retomados mantêm o contexto registrado. Arauto: vida 18, contato 5, caminhada
22, XP 3 e Almas 2; protege até dois comuns/tanks normais com 30% menos dano,
por 3 s após aviso de 0,9 s, seguido de recuperação de 6 s. Não cura, acelera
ou empilha a redução. Sair da tela ou matar o emissor encerra o benefício.

No lote 1, seu slot continuou Comum: chance inicial de 18% após 20 s da sala, apenas em
ondas normais da campanha, máximo um vivo/um por onda. As três metas, seus
suprimentos e as quatro hordas homogêneas permanecem. A chegada do Carrasco
congela o combate, não causa dano e não concede recompensa; há proteção local
de retomada de 0,6 s. Material e semente continuam dependendo da derrota real.
Schemas vigentes e fingerprint da região não mudam. Valores/ritmo ainda
dependem dos playtests paralelos. O controlador veio no segundo lote acima;
as composições estão no terceiro lote e a arena do Guardião está no quarto lote acima.

**Atualização de 03/12/2026:** [E2 — dádivas e sinergias](E2_DADIVAS_E_SINERGIAS.md)
está implementado e tecnicamente verificado. O catálogo tem **25 dádivas**:
Aparo de Atena, Rastro de Héstia e Foco de Apolo se somam às 22 anteriores;
Maré do Estige e Tempestade de Cinzas ativam ao reunir seus componentes.
O lote E2 usou a revisão `submundo-2026-12-03-dadivas-r1`. E3 começou pelo lote
descrito acima; variações de hordas continuam planejadas e o controlador está no segundo lote;
o cozinheiro com mezzaluna aguarda a definição da sub-área da “2ª fase”.
**801 testes unitários sem falhas, OpenGL focado/completo e execução nativa do
pacote Windows aprovados em 03/12/2026**; os playtests humanos de equilíbrio
e leitura permanecem pendentes e acompanham o desenvolvimento.

## Marco 1 implementado e próximos incrementos

O [roteiro de melhorias](ROTEIRO_DE_MELHORIAS.md) conserva M1–M7 como histórico
e define a sequência atual E1–E6.
Implementado em 14/10/2026: HUD essencial com XP em barra, áudio do Carrasco
apenas quando visível e Guardião mais exigente. Dano/ataques/s e detalhes ficam
em Tab; frações de XP permanecem no estado. Barra do dash e mensagem de fôlego
comunicam disponibilidade. Metas concluídas dão lugar ao acesso à passagem.
Regras e verificações: [MARCO_1_LEITURA_E_CHEFE.md](MARCO_1_LEITURA_E_CHEFE.md).

O **M2 está implementado**: Fácil, Média e Difícil são confirmadas junto à profissão
antes de criar o save. Cancelar não cria personagem; falha de gravação mantém a seleção.
Saves e relatórios antigos sem dificuldade assumem Média. A dificuldade fica fixa
e aparece nos cartões e relatórios.

| Modo | Vida dos inimigos | Dano | Óbolos/Almas da tentativa |
| --- | --- | --- | --- |
| Fácil | ×0,85 | ×0,75 | ×0,85 |
| Média | ×1 | ×1 | ×1 |
| Difícil | ×1,25 | ×1,20 | ×1,25 |

Os valores abaixo são **bases de Média**, compostos com tempo/sala e Fúria.
As moedas acumulam frações durante a tentativa e descartam apenas o resto
ao converter o total para inteiros. XP e probabilidades mantêm suas regras;
Caronte, saldos antigos e custos não são multiplicados.
Detalhes e validação: [MARCO_2_DIFICULDADES_E_ECONOMIA.md](MARCO_2_DIFICULDADES_E_ECONOMIA.md).

O **M4 foi implementado em 22/10/2026**, com seis novas dádivas gerais,
Eco do Estige regional e três compras do altar. [Tabela completa](MARCO_4_DADIVAS_E_ALTAR.md).
O **M5 foi implementado em 23/10/2026**: missão persistente da Camponesa das Cinzas
e Fazendeiro Épico com duas ferramentas. Os 290 testes unitários, a verificação
OpenGL e o pacote Windows foram aprovados; o balanceamento em partidas continua.
[Regras do marco](MARCO_5_FAZENDEIRO.md).
Comparar classes/builds em personagens novos e evoluídos, com/sem Atena e forja,
nas rotas direta/opcionais e nas três dificuldades.
As seções seguintes descrevem as regras já implementadas.

O feedback de **04/11/2026** gerou um novo lote de hordas periódicas, Morcego
do Estige e Guardião mais exigente. Pesos, limites e ritmo atuais estão no
[contrato do lote](MARCO_7_HORDAS_E_VOADORES.md). As tabelas do primeiro baseline
permanecem históricas; não medem essa nova geração.
Em **19/11/2026**, o [ajuste de fornecimento](MARCO_7_FLUXO_DAS_METAS.md) passou
a considerar abates + vivos para favorecer uma meta atrasada, trocando no
máximo um membro por onda normal. Metas e limites permanecem. O comparativo
pareado com/sem essa prioridade está em `build/balance-baseline/horde-comparison.csv`.

O incremento de [presságios nas rotas](MARCO_7_PRESSAGIOS_E_ROTAS.md) acrescentou
efeitos nas salas opcionais. No lote E3 de composições, Ninhada usa duas cartas
de Revoada, com até um morcego por família e dez vivos; Procissão mantém a
composição Marcha pesada; Vigília acrescenta uma carta de arqueiros, conservando
seis vivos e dois por onda. Essas quotas substituem as chances históricas de
35% e 40%. O primeiro bando usa respectivamente voadores, tanks ou comuns.
Os bônus base são 6 Óbolos, 8 Óbolos e 20 Almas, recebidos uma única vez junto
da recompensa da sala e escalados pela dificuldade. O cap de dez impede novas
conversões normais; não restringe as posições dos bandos dedicados.
Checkpoints antigos continuam sem presságios. Relatórios novos registram o
evento e a variação efetiva por sala; os antigos não recebem dados inferidos.

## Base visual e expansão do elenco atual

Fontes e diálogo do M3 foram ampliados em 15/10/2026 com os visuais das oito
profissões, seis papéis de inimigo, armas, baús, poderes e retrato do protagonista.
Movimento separado da mira; viradas do protagonista misturam quadros por 0,08 s (inimigos: 0,10 s) e o contato usa
o quadro predominante. As profissões, arqueiro e encontros têm oito direções
com armas integradas. EquippedArt usa alfa do recorte central de tronco/pernas
nos quadros de 64×64; comuns/rápidos/tanks conservam as formas anteriores.
[Revisão visual vigente](POLIMENTO_VISUAL_E_REFUGIO.md).
Repouso das oito classes usa quatro quadros de respiração. A caminhada passa a
0,135 s/quadro; o tempo visual do ataque não altera ataques/s, dano ou recarga.
O refúgio permite caminhar e interagir, com combate desativado.
As máscaras são específicas de cada pose;
acessórios/brilhos ficam fora da colisão. Cartões de dádiva cobrem toda a tela
e usam ícones próprios, também presentes em Tab. Espera de 1,5 s preservada.
Dano, XP, moedas, probabilidades e multiplicadores continuam nos modelos de M2.
[Detalhes e capturas](EXPANSAO_VISUAL.md).
T alterna texto instantâneo no diálogo; confirmar uma fala não concede moeda.
Detalhes: [MARCO_3_BASE_VISUAL.md](MARCO_3_BASE_VISUAL.md).

## Profissão fixa por personagem

O menu oferece oito saves em duas páginas (setas ou Anterior/Próxima). As nove
profissões usam três páginas. Em um save vazio, o narrador pergunta a profissão.
A tela seguinte confirma profissão e dificuldade juntas; o personagem mantém ambas entre tentativas e sessões.
Para experimentar outra, crie outro personagem em um save vazio.
Na seleção de saves, **Excluir** abre uma confirmação para esvaziar o slot.
**Cancelar/Esc** preserva o personagem; **Excluir personagem/Enter** confirma.
O botão **DEL** alterna um modo de exclusão por teclado: 1–4 escolhem o slot da
página atual e também abrem a confirmação. Slots vazios não precisam de exclusão.
A página fica congelada enquanto a confirmação está aberta.

Excluir remove profissão, Óbolos, forja, compras, eventos, fragmentos, limites
regionais, missão incompleta e estatísticas pessoais. Almas e acessos ao Necromante
e Fazendeiro continuam globais. Uma missão concluída ainda não gravada globalmente
precisa ter seu desbloqueio preservado antes de excluir o personagem.
A exclusão só muda o personagem em memória após gravar o perfil vazio; backups
anteriores são invalidados para evitar recuperar o personagem excluído.
Falhas são mostradas e preservam o personagem. O slot pode ser usado novamente
para outra profissão. R consulta somente tentativas do personagem atual, mesmo
quando o slot foi reutilizado. Relatórios anteriores podem permanecer no histórico
global limitado, sem serem apresentados ao novo personagem.

Os cartões de profissão mostram o nome sem prefixos numéricos como [1]/[2].
Clique para escolher; os atalhos existentes continuam funcionando.

No Windows, os arquivos ficam em `%LOCALAPPDATA%\ParadiseInHell\`:

| Save | Arquivo | Cópia anterior |
| --- | --- | --- |
| 1 | profile.json — preserva o perfil anterior | profile.json.bak |
| 2 | profile-2.json | profile-2.json.bak |
| 3 | profile-3.json | profile-3.json.bak |
| 4 | profile-4.json | profile-4.json.bak |
| 5–8 | profile-5.json até profile-8.json | Cada arquivo com sufixo .bak |

Saldo, compras, eventos e estatísticas são independentes. A demo usa a profissão
do save escolhido, com seus atributos base, sem compras ou recompensas da campanha.
Selecionar um personagem pela primeira vez também salva sua profissão na demo.

## Retomada da campanha por checkpoints

Decisão confirmada pelo autor em **29/10/2026**: guardar a tentativa entre salas
e áreas seguras. O checkpoint é gravado antes de entrar em uma sala e ao chegar
à recompensa, ao Ferreiro, à Camponesa e à escolha de rota. **Salvar e sair [F5]**
nessas telas volta ao menu sem morte, abandono, crédito de moedas ou novo retorno.
A demo de cinco minutos conserva seu fluxo próprio e não sobrescreve essa tentativa.

O cartão do personagem indica uma tentativa disponível. Selecioná-lo abre a
retomada: **Enter** continua, **Esc** volta ao menu e **Del** pede confirmação
para abandonar. Abandonar recolhe os ganhos do checkpoint e limpa as dádivas da
tentativa; atributos permanentes, arma, missão e desbloqueios permanecem.
Não se pode iniciar outra tentativa por cima de um checkpoint ativo.

Fechar durante um combate retorna ao último ponto gravado. A sala começa de
novo, com suas entidades recriadas; não se recuperam posição, projéteis ou
inimigos no instante do fechamento. O snapshot conserva vida, estamina, nível/XP,
dádivas e recargas, ferramenta ativa, ressurreição consumida, aliados, tempo e
estatísticas, frações de recompensa, variantes e escolhas/sorteios já decididos.
As melhorias permanentes aplicadas no começo da tentativa não são somadas outra vez.

Forja e aceitação da missão atualizam o perfil e o checkpoint no mesmo commit.
Semente e limite regional do material permanecem fatos pessoais já conquistados,
inclusive quando o combate volta ao checkpoint. O limite de um fragmento por
região/personagem continua valendo entre tentativas e retomadas.

Perfis e progresso compartilhado usam formato **2**, lendo os arquivos de
formato **1**. O checkpoint tem sua própria versão e identifica personagem,
tentativa, sequência e conteúdo da região. Conteúdo incompatível bloqueia a
continuação e oferece descarte confirmado somente da tentativa.
E2 grava checkpoint **3**, jogador **2**, dádivas **1** e aparo **1**, lendo os
formatos legados com os novos estados inicialmente vazios. Ranks, cargas e
recargas acompanham o ponto seguro; restaurar não dispara novamente os poderes.
As áreas locais pertencem à sala. Uma nova tentativa limpa os poderes
temporários, preservando altar e forja permanente. [Contrato](E2_DADIVAS_E_SINERGIAS.md#checkpoints-e-reset).
Morte, vitória e abandono gravam um recibo pessoal e depois o crédito compartilhado;
um registro durável de sequências consumidas impede créditos repetidos após recarga,
mesmo fora do histórico visual de 20 relatórios. Falhas pausam as transições ou
deixam a liquidação pendente para retry, antes de iniciar outra tentativa ou excluir o save.

Implementação e validação final: [MARCO_7_CHECKPOINTS.md](MARCO_7_CHECKPOINTS.md).
Este incremento não altera bases de atributos, custos, probabilidades ou a curva
de dificuldade. O próximo trabalho continua sendo jogar o Submundo completo e
comparar classes/rotas/dificuldades antes de ampliar a campanha.

## Moedas e desbloqueios compartilhados

O desbloqueio do Necromante custa **1.000 Almas compartilhadas** no altar.
Almas são somadas entre os oito saves e gastas uma vez para liberar novos personagens.
Óbolos, arma, compras e fragmentos continuam independentes. Ganhos por derrota:
comum 1, arqueiro 3, rápido 2, tank 5, mini-boss 20 e chefe 100, com redução por Fúria para
inimigos. São guardados após morte, vitória ou abandono; a demo não concede moedas.
Desbloqueios antigos são preservados. Regras: [ALMAS_E_RELATORIOS.md](ALMAS_E_RELATORIOS.md).

A Camponesa das Cinzas tem 10% de chance base por tentativa, multiplicada pela
sorte: 40% para o Apostador. O sorteio é único e independente, após liberar a
passagem do Estige; o encontro opcional ocorre em segurança, depois de eventuais
recompensa e ferreiro. Não avança o relógio de combate.
Aceite a missão, derrote um Carrasco para obter uma semente garantida e vença o
Guardião do Submundo. A semente independe do Fragmento de Forja e de seu limite.
Aceitação/semente persistem no personagem após morte, abandono e recarga; a
conclusão libera o Fazendeiro para novos personagens, sem gastar moedas.
O perfil concluído permite recuperar o desbloqueio após falha no arquivo global.
J abre o diário no refúgio; Tab mostra o objetivo aceito durante a tentativa.

## Preferências e leitura do combate

**O** abre volumes de efeitos/música e silenciar no menu, refúgio e arenas.
Preferências usam audio-settings.json e não pertencem a um personagem.
A exclusão de saves não apaga esses valores. O painel congela combate, fúria,
recargas, aliados e a espera das dádivas, preservando a pausa anterior.
Os sinais de dano, bloqueio e proteção vêm do resultado efetivo do combate;
sons de impacto exigem vida retirada. Efeitos são cosméticos, sem mudar hitboxes
ou números de balanceamento. Música/sons são provisórios e exigem avaliação.
Origem e verificações: [AUDIO_E_FEEDBACK.md](AUDIO_E_FEEDBACK.md).

## Resumo para playtests

R no resultado/refúgio consulta duração por sala, vida de entrada/saída, metas,
dádivas e níveis, dano efetivo por origem, causa da morte, ressurreições e moedas.
Setas laterais trocam páginas e acima/baixo percorrem tentativas do personagem.
O arquivo compartilhado conserva as 20 últimas tentativas de todos os saves.

Em **21/11/2026**, foi implementado o registro automático do **contexto inicial**
das tentativas novas: início em UTC, revisão de balanceamento,
os seis níveis do altar e raridade inicial da arma. A revisão inicial é
`submundo-2026-11-21-r1`; ela identifica as regras usadas na coleta, sem mudar
vida, dano, chances ou recompensas. Contexto é congelado depois da preparação
do personagem, incluindo sua arma permanente, e acompanha checkpoints e retorno.
Forjar durante a tentativa não reescreve a raridade inicial. Retomar depois
de uma atualização conserva a revisão e a data originalmente registradas.

O incremento de dádivas de **03/12/2026** usa
`submundo-2026-12-03-dadivas-r1` nas tentativas novas. Relatórios anteriores e
retomadas mantêm a revisão original; não são reclassificados como E2.

Relatórios e checkpoints antigos sem contexto continuam **desconhecidos**:
não recebem a data atual, a revisão atual nem altar zero por inferência.
Zero é um nível conhecido quando foi capturado numa tentativa nova. O horário
de exportação também não substitui o início da tentativa. Este incremento passou
em **631 testes de lógica, OpenGL completo e Windows nativo**, com os arquivos
do pacote conferidos por hash. [Logs e retomada](RETOMADA_CONTEXTO_DAS_PARTIDAS.md).

Desde **04/11/2026**, **E / Exportar histórico** nessa tela gera `history.json`,
`attempts.csv` e `rooms.csv` numa pasta própria em
`%LOCALAPPDATA%\ParadiseInHell\exports\`. A exportação inclui o histórico global
disponível e o relatório aberto se necessário; não altera saves, saldos ou
recompensas. Campos históricos ausentes ficam vazios.

Bloqueios, invulnerabilidade e overkill não entram no dano. Os dados permitem
comparar classes, rotas e construções; não comprovam diversão automaticamente.
Testar tentativas completas, avaliando também legibilidade, ritmo e vontade de repetir.

O [primeiro lote de balanceamento do Submundo](MARCO_7_BALANCEAMENTO_SUBMUNDO.md)
acrescenta a tarefa `core:balanceBaseline`: gera comparativos controlados de
profissões/armas e do fornecimento de inimigos das metas, em
`build/balance-baseline/`. O piso de fornecimento usa abates instantâneos e não
equivale ao tempo de conclusão por um jogador. Os 17 relatórios locais iniciais,
todos da Média e sem data/bases iniciais, orientam hipóteses sem provar dominância.

Quando se lê um histórico pelo baseline, o resumo agora separa profissão,
dificuldade, revisão, seis níveis iniciais do altar e raridade inicial. Datas
conhecidas aparecem como intervalo UTC por grupo. Legados ficam num grupo
desconhecido, separado de altar zero registrado. Rotas, dádivas e habilidade
do jogador ainda podem diferir dentro de um grupo; comparar também os CSVs.

Nesse lote, a varinha corrige uma recarga secundária maior que o intervalo do
tiro: a explosão acompanha o intervalo e usa `getDano()/6` por vizinho válido.
Isso evita perder DPS de área em certas melhorias de Cadência, preservando
aproximadamente 1,33 DPS secundário por vizinho na base Comum. Força e raridade
aumentam o impacto; Cadência aumenta a frequência. O raio permanece 18/32 para
Comum/Rara, com linha de visão. Também reduz a potência secundária de builds
Raras aceleradas: por exemplo, Cadência 5/6 muda de aproximadamente 5,16/3,98
para 2,93/3,15 DPS por vizinho no cenário sem altar. É um ajuste de potência
em grupos e precisa de partidas; não é somente uma correção sem efeito na força.
As demais bases/economia aguardam partidas.

## Bases e bônus percentuais

| Profissão | Vida | Dano | Intervalo de ataque | Velocidade | Velocidade do dash |
| --- | --- | --- | --- | --- | --- |
| Caçador / arco | 100 | 5 | 0,65 s | 60 | 200 |
| Ferreiro / espada | 130 | 8 | 0,60 s | 54 | 180 |
| Vigilante / pistola | 85 | 2 | 0,25 s | 66 | 220 |
| Apostador / socos | 110 | 4 | 0,30 s | 62 | 205 |
| Feiticeira / varinha | 90 | 6 | 0,75 s | 60 | 200 |
| Sacerdote / maldição | 105 | 3 | 0,80 s | 56 | 190 |
| Necromante / cajado | 85 | 4 | 0,65 s | 58 | 195 |
| Guerreiro / espada e escudo | 150 | 7 | 0,70 s | 50 | 175 |
| Fazendeiro / ancinho | 120 | 9 | 0,70 s | 57 | 195 |
| Fazendeiro / foice | 120 | 6 | 0,85 s | 57 | 195 |

Na escolha da profissão, o valor de movimento foi substituído por **ataques/s**.
O refúgio e a consulta por Tab mostram a taxa atual, incluindo dádivas e
forja, com até duas casas decimais. Taxa = 1 / intervaloAtual. Bases:
Caçador 1,54; Ferreiro 1,67; Vigilante 4; Apostador 3,33; Feiticeira 1,33;
Sacerdote 1,25; Necromante 1,54; Guerreiro 1,43; Fazendeiro 1,43 com ancinho
ou 1,18 com foice, em ataques/s.
A velocidade de movimento e seus bônus continuam existindo.

O Fazendeiro tem sorte 1×. Ancinho: estocada estreita de alcance 52, ou 64 raro.
Foice: corte de 360°, alcance 34, ou 44 raro. Q troca somente no combate ativo,
preservando a recarga de ataque compartilhada. A ferramenta permanece entre salas
e volta ao ancinho na próxima tentativa. Uma forja melhora ambas; bônus de dano
e cadência são calculados sobre a base da ferramenta ativa, sem acumular ao trocar.

A espada pode atingir vários alvos, mas exige proximidade. O Vigilante é mais
rápido e tem menos vida; o Ferreiro tem mais vida e menor velocidade. Intervalo,
alcance, área e sobrevivência também importam para comparar armas. O Apostador
atinge um alvo no cone de 80°, alcance 24, e recebe sorte 4×; as outras profissões
têm sorte 1×. Classificação e probabilidades das dádivas:
[SORTE_E_RARIDADE.md](SORTE_E_RARIDADE.md).

| Melhoria | Ganho por nível | Limite | Duração |
| --- | --- | --- | --- |
| Força de Hércules | +20% do dano base | 6 | Tentativa |
| Saúde do Minotauro | +20% da vida base | 4 | Tentativa |
| Sandálias de Hermes | +10% da velocidade base | 4 | Tentativa |
| Celeridade de Ártemis | +12% da taxa de ataque base | 6 | Tentativa |
| Vitalidade no altar | +10% da vida base | 5 | Permanente no save |
| Força no altar | +5% do dano base | 5 | Permanente no save |
| Agilidade no altar | +3% da velocidade base | 5 | Permanente no save |
| Reserva de estamina | +5% da capacidade base | 5 | Permanente no save |
| Recuperação de estamina | +8% da regeneração base | 5 | Permanente no save |
| Armadura | +3 pontos percentuais de redução de dano | 5 | Permanente no save |

Os percentuais se somam sobre a base da profissão, sem multiplicar os bônus
anteriores. Uma dádiva de força aumenta o dano do arco de 5 para 6 e o da pistola
de 2 para 2,4: ambos recebem 20%. Uma compra de força e uma dádiva dão +25% no total.
Dano e vida mantêm frações; a interface mostra até uma casa decimal.

Armadura substitui o alcance de coleta do altar e chega a 15% de redução em cinco
níveis. Soma com a resistência existente até o limite total de 75%; Amparo reduz
o dano restante em 30% enquanto ativo. Um golpe de 100 causa 85 com Armadura
máxima, ou 59,5 sob Amparo. Contato, projéteis e áreas usam a mesma redução.
Níveis antigos de COLLECTION migram para ARMOR sem custo; se ambas as chaves
existirem, ARMOR prevalece e ambas são validadas. Ímã e Rastro continuam
temporários, e o alcance inicial de atração sem dádivas permanece 36.

Cadência calcula intervalo = intervaloBase / (1 + 0,12 × níveis), respeitando o
intervalo mínimo da arma. Cura imediata, cura por abate, XP e poderes como a aura
mantêm suas regras próprias; não são bônus ao atributo base da arma.

## Escolhas, consulta e maldição em área

E2 acrescenta Aparo de Atena (Épica/1, janela 0,18 s, recarga 1,8 s,
15 de estamina com devolução de 8 no sucesso), Rastro de Héstia (Rara/1,
35% do DPS/s por 2 s em raio 26 na origem do dash, recarga 3 s) e Foco de
Apolo (Rara/1, 0,75 s parado para explosão de 45% do DPS em raio 28 no próximo
acerto direto, recarga 3 s). Aparo usa Defesa/GUARD remapeável e só é oferecido
a armas curtas/varinha; ataques de chão ficam excluídos. Foco perde carga ao mover.

Maré do Estige (Poseidon + Eco) acrescenta 35% do DPS por rank do Eco em raio
56 junto ao personagem no dash, mantendo o eco original e compartilhando seus
3 s de recarga. Tempestade de Cinzas (Faísca + Brasa) consome queimadura
anterior para explosão de 45% do DPS em raio 32, recarga 2 s. São pares
automáticos, sem novo sorteio; seus danos secundários não disparam outros
gatilhos de acerto. Tab → Combinações/J mostra os requisitos e o estado.
As regras foram tecnicamente verificadas; os valores continuam sujeitos aos
playtests humanos realizados em paralelo.

Cada escolha de nível e cada dádiva extra das Sombras espera **1,5 s** antes
de aceitar entrada. Após essa espera, o botão de ataque precisa estar solto;
só um novo clique seleciona. O bloqueio reinicia para cada nível pendente.
Pausa e Tab congelam a espera. Celeridade de Ártemis mostra a taxa atual e
a taxa resultante antes de aplicar a compra de nível, incluindo o limite da arma.

**Tab** abre/fecha a lista da tentativa, nas hordas, no chefe e na recompensa
de rota. Mostra raridade, nível e descrição; setas trocam páginas de seis
dádivas. O combate, o tempo da dificuldade, a fúria, efeitos e aliados ficam
pausados. Esc fecha a lista e preserva a tela/pausa anterior. Cura já aplicada
e ressurreição consumida são identificadas. Uma nova tentativa tem lista vazia.

A maldição do Sacerdote atinge o alvo direto e inimigos a até **32 unidades**
do centro do impacto, respeitando estruturas. A área funciona mesmo se o golpe
direto matar o primeiro inimigo. Cada alvo sofre **60% do DPS direto por segundo**
durante 3 s, ou 5 s com arma Rara. DPS = danoAtual × ataquesPorSegundo: aumentar
dano base, bônus percentuais, cadência ou raridade aumenta o próximo efeito.
Reaplicar renova a duração e preserva o maior DPS; não acumula cópias nem se espalha
recursivamente. Alvos fora da área ou fora do alcance, como o chefe no ar, são excluídos.

## Colisão dos sprites

Contato entre jogador e inimigos usa máscaras de opacidade do quadro desenhado,
com posição, escala e espelhamento correspondentes. Pixels transparentes e sombras
muito fracas não causam contato; tanks usam sua escala de 21 unidades.
Projéteis verificam o percurso contra a máscara do alvo e o raio do projétil,
inclusive contra Carrasco e Guardião. O contato desses dois encontros também
exige sobreposição visível. Ataques sinalizados em área conservam sua geometria,
separada do contato corporal; a navegação mantém sua colisão de paredes.

As máscaras são calculadas uma vez por atlas, em grade de 64×64 por quadro,
com alfa mínimo de 96/255. O contato usa uma checagem de limites seguida de
amostragem de 0,25 unidade somente em pares próximos. Esses valores permitem
ignorar margens invisíveis sem ler pixels da textura a cada quadro.

## Arma rara

Um Fragmento de Forja transforma a arma comum em rara: ×1,25 no dano base e
×1,10 na taxa de ataque. Dádivas e compras continuam percentuais sobre a nova base,
sem depender da ordem: dano = danoBase × raridade × (1 + bônus).
Intervalo = intervaloBase / ((1 + bônusCadência) × taxaRaridade), respeitando o mínimo.

Flecha rara atravessa mais um alvo; pistola ricocheteia uma vez em um alvo próximo
com caminho livre; espada mantém o cone e ganha alcance de 36 para 48.
Socos ganham alcance de 24 para 34, continuando em um alvo. Varinha aumenta
explosão de 18 para 32; maldição passa de 3 para 5 s; cajado ganha chance de
reviver ×1,25 e duração dos aliados 75 s; escudo ganha 35% de chance de revide.
Regras: [CLASSES_SINERGIAS_E_DESTINO.md](CLASSES_SINERGIAS_E_DESTINO.md).
A forja ocorre uma vez por personagem nesta versão: Comum → Rara, permanentemente.
Material, limite de uma unidade por região e raridade persistem no save;
gastar não reabre o drop. Dádivas reiniciam na nova run; a arma mantém bônus e poder. Regras: [FERREIRO_E_MINI_BOSS.md](FERREIRO_E_MINI_BOSS.md).

## Recompensas e variação das rotas

Cinzas mantém metas 24/16/4 e dificuldade 60, com intervalo de ondas ×1,25;
a conclusão oferece cura de até 40 ou 5 Óbolos. Sombras mantém metas 40/30/8 e
dificuldade 120, com intervalo ×0,85 e dádiva extra Rara ou superior. Sorte ainda
influencia as opções elegíveis. Se todas as categorias superiores estiverem no
limite, oferece 8 Óbolos. Recompensas não repetem na mesma sala/tentativa.
Eventos alteram os pesos dos tipos, mantendo todos disponíveis para as metas.
Pesos e verificação: [ROTAS_DO_SUBMUNDO.md](ROTAS_DO_SUBMUNDO.md).

## Ataque com defesa do Guerreiro

**Botão direito** mantém a defesa frontal e **esquerdo** ataca simultaneamente,
com dano e cadência normais, inclusive com arma Rara. Atacar não desliga a defesa
nem acrescenta um custo de estamina. Permanecem os custos de 8/s e 12 por bloqueio,
movimento a 55%, ausência de regeneração durante a defesa e vulnerabilidade a
ataques pelas costas e de chão. Solte o escudo para iniciar um dash.

## Pressão dos inimigos rápidos

Ajuste motivado pelo relato de rápidos acumulando e exigindo dádivas de movimento.
Agora há até **2 rápidos por onda normal** e **16 ativos por arena**. Novos rápidos que
excederiam os limites são substituídos por comuns/tanks, conforme os pesos relativos
da sala; a onda não encolhe. Na introdução da demo, o substituto ainda é comum.
O total de inimigos ao longo da fase continua ilimitado e a meta de rápidos não muda.

Na revisão de 04/11, os pesos brutos de comuns/rápidos/tanks nas ondas normais
passam a **60/20/20%** em Hordas mistas, **45/35/20%** em Caçada veloz e
**50/15/35%** em Marcha pesada. O novo bando dedicado gera até seis rápidos
ao longo de cinco segundos; continua respeitando o limite de 16 vivos.
Posições barradas desse bando expiram em vez de virar outro tipo ou acumular
para depois. A redução de presença não muda o ciclo de movimento descrito abaixo.

Cada rápido alterna **1 s a 70 unidades/s** e **1 s a 24 unidades/s**.
Os ciclos são defasados por spawn, evitando arrancadas sincronizadas de toda a horda.
Ciano indica arrancada; tom verde-azulado indica recuperação. A média de um ciclo
em caminho livre é 47 unidades/s, abaixo da velocidade base das nove profissões.
Isso cria espaço para reposicionar sem Hermes; obstáculos e múltiplas direções
ainda exigem reação. Vida, dano, XP/Almas e escala continuam próprios do rápido.
Pausa, Tab e escolhas também congelam esse ciclo.

Os pesos de eventos continuam sendo os pesos do sorteio inicial. Os limites
redistribuem parte dos resultados, então não representam a composição final
exata de cada onda. Metas, risco das rotas e duração ainda precisam de playtests.

## Hordas periódicas e Morcego do Estige

Além das ondas normais, há um bando de um único papel aos **35 s** da sala e
a cada **40 s** depois disso. A geração normal para 3 s antes, durante os 5 s
de entrada do bando e por 4 s depois. Inimigos vivos continuam agindo. O timer
normal é reiniciado, sem descarregar spawns acumulados. Pausa/Tab/painéis e
escolhas congelam também esse relógio. As quantidades máximas são 18 comuns,
6 rápidos, 8 tanks ou 14 morcegos; posições inválidas ou visíveis podem reduzir
o grupo, preservando seu ponto de entrada e seu único papel.

O primeiro bando da campanha é de morcegos. Esse novo papel conta para a meta
de comuns e tem bases de **8 de vida, 5 de dano, velocidade 42, 2 XP e 2 Almas**.
Vida/dano/recompensas recebem as regras já existentes da tentativa. O voo ignora
estruturas internas e respeita os limites externos definidos pela sala; asas
visuais não ampliam a colisão do corpo central. Não há uma quarta meta de abates.

O Guardião passa a 800 de vida base, recuperação 0,75/0,45 s, três marcas na
fase 2, rajada da fase 2 com 11 projéteis a 165 unidades/s e investida a 230/310
unidades/s. Dano dos padrões e contrato do salto permanecem. Regras e limites:
[hordas/voador](MARCO_7_HORDAS_E_VOADORES.md) e [Guardião](CHEFE_DO_SUBMUNDO.md).

Na medição de fornecimento com abates instantâneos, o Estige em Hordas mistas
passa de 94,86 s para 142,08 s de piso mediano até todas as metas. A XP base
potencial média passa de 199,85 para 391,37. A meta de 30 rápidos termina por
último na mediana; comuns e tanks continuam chegando durante a espera. Esses
números não são duração ou ganho de uma partida real. A rodada seguinte deve
verificar a redução de proeminência sem alongar a sala ou ampliar a XP de forma
indesejada. O novo contrato traz a tabela das nove combinações e seus limites.
Os 534 testes de lógica passaram; OpenGL e execução nativa do pacote Windows foram aprovados.

O ajuste posterior de **19/11/2026** reduz esse gargalo: Estige/Hordas mistas
passa de 142,08 para **94,17 s**, com **184,85 XP base potencial média** em vez
de 391,37. O grupo com menor proporção de abates + vivos sobre sua meta recebe
até uma substituição por onda normal, quando estiver ausente. Inimigos vivos
evitam reposição redundante, mas não contam como abates. Após liberar a saída,
a composição volta integralmente ao sorteio habitual. **547 testes de lógica,
integração OpenGL e execução nativa Windows deste ajuste aprovados**.
O ganho técnico reduz o excedente de XP; avaliar também as dádivas disponíveis
e a pressão dos rápidos em partidas. [Tabela e limites](MARCO_7_FLUXO_DAS_METAS.md).

## Arqueiro do Estige

Variação de comum: vida 14, velocidade 28, contato 6, flecha 10, XP/Almas 3/3.
Aviso fixo de 1 s e recuperação de 2 s; não dispara fora da tela.
Vida e ambos os danos seguem a escala e Fúria. A partir de 15 s de campanha
(60 s na demo), a chance inicial era de 20%, até 2 por onda e 6 ativos.
Na campanha atual, as famílias de Vigília reservam até dois arqueiros em três
ondas; a demo conserva seu sorteio anterior.
Flechas respeitam paredes, máscara visível e escudo frontal.
Metas, saves e profissões permanecem compatíveis.
Regras e matriz de validação manual: [ARQUEIRO_DO_ESTIGE.md](ARQUEIRO_DO_ESTIGE.md).

## Sabedoria de Atena e a curva de XP

Ajuste em 13/10/2026 após o relato de que o bônus de 20% não compensava
a dádiva gasta. **Sabedoria de Atena** passa a conceder **+150% de XP coletada
(2,5×)**, com categoria **Épica** e limite de **uma escolha por tentativa**.
É um investimento para obter outras dádivas, principalmente no início da run.

O primeiro nível exige 10 XP. Cada requisito seguinte é o anterior ×1,5,
arredondado para baixo: 10, 15, 22, 33, 49, 73, 109... O nível 6 exige 129 XP
acumulada; o nível 8, 311. Um aumento pequeno não garante um nível adicional,
e gastar a escolha em XP também adia um atributo de combate.

Exemplo reproduzível: coletar os cristais das metas do Estige, sem arqueiros,
mini-boss, baús, abates extras ou Fúria, rende 40×1 + 30×2 + 8×5 = **140 XP base**.
Ao escolher Atena no nível 2, após coletar exatamente 10 XP:

| Regra | XP total recebida | Nível final | Escolhas disponíveis para outras dádivas |
| --- | --- | --- | --- |
| Sem Atena | 140 | 6 | 5 |
| Atena antiga: +20% | 10 + 130×1,2 = 166 | 6 | 4 |
| Atena atual: +150% | 10 + 130×2,5 = 335 | 8 | 6 |

Assim, a regra atual devolve a escolha investida e rende outra dádiva nesse
cenário. Os testes também verificam retorno positivo ao obtê-la nos níveis 2
ou 3 e seguir por Cinzas ou Sombras. A comparação conta apenas escolhas por
nível; não inclui a recompensa extra da rota. Ela **não garante lucro se escolhida
tarde**: obtê-la no nível 6 perto da saída pode não render outro nível antes do chefe.
A curva e o bônus são valores iniciais para playtests.

O multiplicador vale para cristais coletados e XP de baús **após** a escolha,
inclusive cristais já no chão. Não multiplica XP já no contador, Óbolos, Almas
nem a quantidade de abates para liberar a saída. A redução de XP pela Fúria
continua aplicada ao cristal antes do bônus. Frações são conservadas, representadas pela barra e consultadas
em Tab; um comum rende 2,5, um rápido 5, um tank 12,5, um arqueiro 7,5 e
um mini-boss 50 XP sem Fúria. Um baú de 12 XP base passa a conceder e anunciar 30 XP.
Atena permanece entre salas e reinicia ao voltar para uma nova tentativa.
Relatórios anteriores com duas/três escolhas continuam legíveis e preservam
o histórico e as Almas compartilhadas; novas tentativas continuam limitadas a uma.

Com o M4, a chance de Atena no **primeiro cartão** depende da origem e das
sinergias disponíveis. No Submundo, há quatro Épicas elegíveis normalmente:
6% / 4 = **1,5%** para sorte 1. Com Convergência elegível (Sacerdote ou queimadura),
passam a cinco: **1,2%**. O Apostador tem aproximadamente **7,45%** ou **5,96%**.
Na demo sem Convergência, continuam três: 2% e aproximadamente 9,9%.
São chances do primeiro cartão, não do conjunto de três. Pesos das categorias intactos.
Regras: [SORTE_E_RARIDADE.md](SORTE_E_RARIDADE.md).

## Ímã de XP

**Colheita de Deméter** aumenta o alcance e a velocidade de atração dos cristais.
A coleta ocorre ao alcançar 14 unidades do centro do jogador, sem ultrapassá-lo
nem conceder XP duas vezes.

| Nível da dádiva | Alcance de atração | Velocidade de atração |
| --- | --- | --- |
| 0 | 36 | 120 |
| 1 | 68 | 160 |
| 2 | 100 | 200 |
| 3 | 132 | 240 |

O ímã acompanha a tentativa entre salas e desaparece na próxima tentativa.
Pausa e seleção de dádiva congelam o movimento dos cristais.

### Compactação da XP em sessões longas — 25/11/2026

O incremento implementado reduz cristais repetidos no mesmo espaço quando
a lista passa de 256 objetos. A grade usa centros e células de 8×8 unidades;
somente cristais fora do raio de atração atual mais a diagonal da célula
(cerca de 11,32 unidades) podem ser agrupados. A primeira posição é preservada.
Cristais próximos ou sendo atraídos continuam individuais, assim como listas
menores. O valor do grupo é a soma exata da XP base; um overflow mantém outro
cristal, sem saturar ou descartar a XP. Não se trata de um teto global fixo.

Atena continua multiplicando a XP no momento da coleta. A Fúria já definiu a
XP base no drop, sem ser aplicada outra vez no agrupamento. Coleta automática
ao sair, fila de escolhas de nível e remoção por distância além de 900 unidades
conservam suas regras. Não há novo custo, recompensa ou fórmula de atributos.

**641 testes de lógica, integração OpenGL, ensaio sustentado e Windows nativo
aprovados.** O cenário de 600 segundos simulados e dez ciclos de telas mede
contagens/recursos, sem provar ritmo humano ou equilíbrio. [Contrato e limites](MARCO_7_ESTABILIDADE_E_XP.md) e
[retomada](RETOMADA_ESTABILIDADE_E_XP.md).

## Escala linear dos inimigos

Com **t** = minutos totais de combate da tentativa e
**s** = difficultySeconds da sala dividido por 60:

- Vida = vidaBase × (1 + 0,06t + 0,12s).
- Dano = danoBase × (1 + 0,03t + 0,06s).

Na arena inicial, após dez minutos, um comum passa de 10 para 16 de vida
e de 8 para 10,4 de dano. Com dificuldade de sala 60, no mesmo tempo,
esses valores são 17,2 e 10,88. XP e velocidade do inimigo permanecem próprios
do tipo. A quantidade/intensidade das hordas conserva sua curva separada.

A escala usa o tempo total, sem reiniciar ao trocar de sala e sem parar aos cinco
minutos. O inimigo recebe os valores ao nascer; o chefe, ao entrar na sala.
Inimigos vivos conservam sua vida e dano definidos no nascimento, preservando
o dano já recebido. O HUD do chefe mostra a vida máxima resultante.

A demo usa dificuldade de sala zero. Pausa, conversa, escolha de rota e seleção
de dádivas não aumentam o relógio de combate.

## Fúria e dano elemental

Choque, queimadura e impacto usam DPS atual e recargas próprias. A Fúria começa
somente por farming após liberar a saída, com tolerância e aviso antes das
penalidades. Ela aumenta vida/dano no nascimento e reduz XP do cristal no abate;
a curva normal de sala/tempo continua. Avançar limpa a pressão. Fórmulas,
limites e exemplos: [CLASSES_SINERGIAS_E_DESTINO.md](CLASSES_SINERGIAS_E_DESTINO.md).

## Mensagens e verificação

Confirmações de conversa com Caronte e compras somem após 3,5 segundos no refúgio.
Erros de persistência têm apresentação separada e continuam visíveis enquanto
pendentes.

Os testes cobrem bloqueio da profissão após recarga, saves independentes,
preservação do arquivo anterior, percentuais proporcionais e fracionários,
curva linear, escala do chefe, coleta com ímã e reset. Também verificam o quarto
save, limite regional persistente, socos, sorte e distribuição das raridades. A verificação gráfica
também testa a mensagem de Caronte e a aplicação real nos inimigos.

Jogar cada profissão pela rota direta e opcional deve orientar os próximos
ajustes. A variedade futura entre tentativas está registrada no
[design](DESIGN_DO_JOGO.md#variedade-entre-tentativas--desenvolvimento-futuro).

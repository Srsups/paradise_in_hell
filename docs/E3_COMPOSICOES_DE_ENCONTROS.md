# E3 — composições de encontros

Terceiro lote de E3, implementado e tecnicamente verificado em **07/12/2026**.
Complementa o [Arauto e a chegada do Carrasco](E3_ARAUTO_E_ENTRADA_DO_CARRASCO.md)
e o [Destilador do Estige](E3_DESTILADOR_E_CONTROLE_DE_TERRENO.md). As aprovações
técnicas anteriores pertencem àqueles lotes; playtests acompanham o desenvolvimento.

## Famílias de ondas normais

Cada família organiza **três ondas normais da campanha**. Isso permite que um
grupo se forme gradualmente no começo da sala, quando cada onda ainda tem um
único slot. Quantidade e intervalo de geração permanecem os mesmos. Não é
preciso esperar a família terminar para avançar pela saída liberada.

| Padrão | Quota de papéis por família | Leitura tática |
| --- | --- | --- |
| Patrulha | Papéis básicos | Abordagem regular dos tipos sorteados |
| Escolta do Arauto | Até um Arauto | Priorizar o emissor para romper a proteção dos aliados |
| Vigília dos Arqueiros | Até dois arqueiros | Reposicionar diante dos avisos e das linhas de tiro |
| Destilaria | Até um Destilador | Deixar a marca ou eliminar o controlador para encerrar a área |
| Revoada | Até um morcego, apenas na Ninhada | Reconhecer o voador entre os membros da onda normal |

As quotas são consumidas após o inimigo aparecer de verdade. Se posição,
tempo de liberação ou capacidade impedirem o papel, o slot pode permanecer
básico. Quota não usada expira com a família, sem criar geração acumulada.
O plano não aumenta slots para completar um grupo.

## Metas e orçamento de pressão

A lista depois de `GoalSupply` conserva **tipo, ordem e tamanho**. Somente um
slot COMMON pode receber um papel especial. Rápidos e tanks continuam com
suas identidades, XP e créditos de meta; os papéis especiais conservam os
parâmetros e recompensas dos lotes anteriores.

| Capacidade preservada | Ativos / por onda normal |
| --- | --- |
| Rápidos | 16 / 2 |
| Arqueiros + Destilador | 6 / 2 |
| Arauto | 1 / 1 |
| Destilador | 1 / 1 |
| Morcegos normais da Ninhada | 10 / 1 |

As capacidades são revalidadas na criação real. Novos Arautos não entram com
Destilador ativo. Destilaria não acrescenta controlador com Arauto ativo,
mais de oito rápidos vivos ou mais de um rápido na onda. Um papel indisponível
vira BASE, sem sortear outro especialista mais forte.

Tempos de liberação preservados: arqueiro após **15s totais** de combate;
Arauto após **20s da sala**; Destilador após **30s da sala**. Antes disso, a
família pode produzir apenas membros básicos. Esses limites e quotas são
valores iniciais para avaliar pressão, duração e variedade em partidas.

## Baralho e presságios

O baralho usa semente própria derivada da tentativa/sala, com índice que só
avança quando uma onda NORMAL é consumida. A base contém Patrulha, Escolta,
Vigília e Destilaria. Ninhada acrescenta duas cartas de Revoada; Vigília
acrescenta uma carta de arqueiros. O embaralhamento evita repetição direta
entre famílias quando há outra opção. Procissão mantém a variação mais pesada
da lista de tipos.

As decisões são reproduzíveis com a mesma semente e as mesmas entradas de
tipos, tempo e contagens. Isso não promete uma reprodução integral de entidades
ou de toda a partida. O diretor e a aproximação não consomem aleatoriedade de
dádivas, recompensas ou hordas.

Na campanha deste lote, **quotas planejadas substituem as chances por slot**
dos históricos de Arauto/Destilador/arqueiros. Os helpers de sorteio anteriores
permanecem para chamadores legados; a demo mantém o seu comportamento anterior.

## Aproximação e geometria

A família compartilha uma faixa de chegada fora da tela. Grupos de escolta e
Destilaria usam aproximação compacta; arqueiros e patrulhas têm mais espaço.
A presença de rápidos conserva espaçamento. Pontos novos usam a câmera atual,
com a mesma semente de lado/fração ao longo da família. Os inimigos já criados
não mudam de posição por causa desse rebase.

Cada ponto precisa ser realmente fora da área visível, respeitar os limites
do mapa e, para inimigos terrestres, ser ocupável e navegável. A busca limitada
testa a faixa preferida e depois as outras bordas, priorizando uma composição
completa. Se nenhuma comportar todos, conserva a faixa com mais slots válidos,
priorizando terrestres no desempate. O espaçamento separa os novos corpos mesmo
com os ajustes laterais do fallback. Sem posição válida, não gerar dentro da
tela ou em estrutura.
A tentativa de posição não muda o tipo do slot nem concede recompensa.

Os quatro bandos periódicos continuam homogêneos, com seus horários, pausas,
limites e formação anteriores. WARNING/HORDE/RECOVERY não consomem ondas normais,
índice ou quotas. A retomada não descarrega inimigos atrasados.

## Pausas, saves e apresentação

Menus, foco, escolhas de dádivas e chegada do Carrasco congelam a geração e o
índice do diretor. O estado do grupo é local da sala. Retomar um checkpoint
ROOM_START reinicia a sequência com a identidade da sala; não recria entidades,
recompensas ou planos antigos. Os schemas seguem checkpoint/jogador/dádivas/parry
**3/2/1/1**, com as mesmas três metas e fingerprint.

Novas tentativas usam **`submundo-2026-12-07-composicoes-r1`**. Tentativas retomadas
conservam o contexto original. Não há novo HUD, contador, painel ou arte; o lote
reutiliza os sprites e as regras de combate existentes.

## Verificação e próxima retomada

**862 testes unitários aprovados, incluindo 18 novos, sem falhas, erros ou
testes ignorados. OpenGL focado (`CompositionSmoke`) e suíte integrada completa
aprovados**, incluindo a fixture de presságios atualizada para percorrer as
famílias naturais. Nenhuma regra de produto foi alterada para satisfazer a
expectativa histórica de chances por slot. Quatro capturas de 800×600 foram
inspecionadas com a câmera de inspeção, sem mover os inimigos.

Critérios verificados:
lista de tipos idêntica, ondas de um slot, quotas apenas após spawn real,
capacidades revalidadas, posições válidas fora da tela, câmera móvel sem mover
entidades antigas, metas alcançáveis, influência dos presságios, isolamento dos
RNGs, congelamento e retomada, bandos preservados e pacote Windows.

**Execução nativa Windows aprovada**: inicialização em 3,78 s, áudio em 3,74 s e
modos de exibição em 3,28 s. A auditoria byte a byte conferiu **403 classes e
69 recursos**; guia atualizado idêntico e runtime presente. ZIP de **63.647.436
bytes**, SHA-256
`03a4f9afde3899cb91ec60f32a02c2e2a922f4b0ba37f2885d851561bd054a45`.
Resultados, logs e marcos em
[RETOMADA_E3_COMPOSICOES.md](RETOMADA_E3_COMPOSICOES.md).

E3 inteiro permanece aberto. A arena do Guardião na segunda fase é o próximo
lote; o cozinheiro com mezzaluna ainda depende da localização da sub-área da
“2ª fase”. Playtests paralelos avaliam variedade, leitura, pressão dos rápidos,
espera pela última meta e vontade de repetir.

# E3 — Arauto do Tártaro e entrada do Carrasco

Primeiro lote de E3, implementado e tecnicamente verificado em **06/12/2026**.
**824 testes unitários sem falhas, OpenGL focado/completo e execução nativa do
pacote Windows aprovados.** A revisão de equilíbrio e apresentação em partidas
continua aberta e acompanha o desenvolvimento.

O recorte acrescenta um inimigo de suporte e a apresentação do Carrasco. **Não
encerra E3:** controlador de terreno, novas composições de hordas e evolução da
arena do Guardião continuam para os próximos lotes. O cozinheiro com mezzaluna
também aguarda a localização da sub-área da “2ª fase”. Os playtests acompanham
o desenvolvimento em paralelo.

## Arauto do Tártaro

O Arauto protege aliados próximos e oferece um alvo prioritário diferente de
outro perseguidor rápido. A proteção reduz dano recebido, sem restaurar vida,
acelerar inimigos ou conceder invulnerabilidade.

| Parâmetro inicial | Valor |
| --- | --- |
| Papel/grupo das metas | Suporte; continua contando como Comum |
| Vida / contato / tamanho | 18 / 5 / 18 unidades |
| Caminhada | 22 unidades/s |
| XP / Almas / força para ressurreição | 3 / 2 / 2 |
| Aviso de canalização | 0,9 s |
| Proteção ativa | Até 2 aliados por 3 s |
| Efeito | 30% menos dano recebido; multiplicador único de 0,7 |
| Alcance | 96 unidades e linha de visão |
| Recuperação após o efeito | 6 s |

Vida e contato recebem a dificuldade da sala no nascimento, como os demais
inimigos. O fator de ressurreição acompanha o aumento de vida; o Arauto não
altera as regras do Necromante.

São elegíveis **comuns e tanks terrestres normais**. Rápidos, arqueiros,
voadores, outros Arautos e elites não recebem essa proteção. A seleção prioriza
até dois alvos próximos; a redução não se acumula entre emissores.

O canto só começa com o Arauto visível e um aliado elegível ao alcance. Sair
da tela, perder todos os alvos válidos, morrer ou ser descartado interrompe o
efeito. Um alvo que perde alcance ou linha de visão também perde a cobertura.
Matar o emissor desliga a redução antes do próximo golpe na mesma fila de
ataques, sem esperar a limpeza de cadáveres.

Durante canalização/proteção, o Arauto permanece no lugar. Na busca/recuperação,
aproxima-se pela navegação existente se estiver distante ou fora da tela; sua
caminhada é inferior à da profissão mais lenta. Não acrescenta projéteis,
ataques de avanço ou uma necessidade de dádiva de velocidade.

## Geração e metas

Atualização do lote 3: os 18% descritos abaixo registram a regra inicial.
Na campanha, o [diretor de composições](E3_COMPOSICOES_DE_ENCONTROS.md) reserva
até um Arauto por família de três ondas normais, preservando o início aos 20 s
e os limites simultâneos. A convocação do Carrasco permanece como neste lote.

Somente nas **ondas normais da campanha**, após **20 s ativos da sala**, cada
slot Comum elegível tem **18% de chance inicial** de virar Arauto. Há limites de
**um Arauto vivo** e **um por onda**. Slots inelegíveis não consomem sorteio.

A conversão ocorre depois de `GoalSupply`, sem acrescentar membros e sem
substituir um rápido ou tank. O inimigo conserva `EnemyType.COMMON`; sua derrota
fornece um abate de Comum, além de XP/Almas próprios. Os três grupos e o auxílio
às metas são preservados.

As hordas continuam sendo os **quatro bandos homogêneos existentes**: comuns,
rápidos, tanks e morcegos. Não recebem Arautos neste lote. Horários, pausas de
spawn, formação agrupada, limites simultâneos e fornecimento das metas não são
alterados. Este lote muda encontros das ondas normais; não entrega novas
variantes de hordas.

## Convocação do Carrasco

Quando o encontro do mini-boss fica disponível, o Guardião o anuncia com seu
retrato e a fala fornecida pelo autor:

> Quem ousa causar esse tumulto todo no meu território? Ei você, vai lá resolver isso

O encontro continua disponível após **45 s locais de combate**, uma vez por
sala. A apresentação aguarda a fase NORMAL das hordas, uma posição de pouso
válida e ausência de nível pendente. Uma tentativa sem ponto livre, visível e
alcançável pode ser repetida nos quadros seguintes.

A apresentação segue diálogo → voo de **0,7 s** → pouso de **0,45 s**. O corpo
integrado do Carrasco e os efeitos existentes apresentam o arremesso e o
impacto; não existe dano ou hitbox ofensiva durante esse trecho. O Carrasco de
combate só é instanciado ao concluir o pouso. A chegada **não** acrescenta um
ataque de movimento ao mini-boss.

Enquanto a cena está aberta, sessão, hordas, inimigos, projéteis, aliados,
efeitos e recargas de combate ficam congelados. Ao terminar, há uma proteção
local de **0,6 s** contra impactos de combate para permitir a retomada. Essa
proteção não é atributo, dádiva ou recompensa permanente.

Comandos da apresentação:

- **Enter, Interagir/E ou clique:** revelar ou avançar a fala, após a proteção
  inicial de leitura e a liberação do comando de ataque.
- **T:** alternar texto gradual/instantâneo.
- **Espaço:** pausar/continuar a apresentação; **Esc** também retoma quando ela
  já está pausada.
- **Esc durante a apresentação ativa:** pular para o pouso. O mini-boss ainda
  será criado; pular não concede abate, XP, semente ou material.

Menus e perda de foco congelam a cena e rearmam a proteção de entrada. Comandos
mantidos não atravessam o início/fim da apresentação. Saída e descarte da tela
cancelam os recursos de apresentação.

## Persistência e revisão

Novas partidas usam `submundo-2026-12-06-encontros-r1`. Tentativas retomadas
mantêm o contexto de balanceamento registrado no início.

Não há novo formato de save: `RunCheckpoint` v3, `PlayerState` v2, `BoonState`
v1 e `ParryState` v1 continuam vigentes. Os grupos de metas e a definição da
região não mudam, preservando o fingerprint. Arautos, proteções e a apresentação
são entidades locais de sala. Fechar durante combate retoma o último ponto
seguro; a chegada pode acontecer novamente ao atingir seu gatilho nessa sala.
Não há crédito de recompensa no arremesso ou no pouso.

O material da forja mantém a chance e o limite regional por personagem. Semente
da Camponesa, recompensas da derrota e melhora permanente da arma não mudam.

## Arte

O Arauto recebeu silhueta própria, caminhada, respiração, canalização, dano e
morte. Cinco direções de origem geram oito vistas com espelhamento. São 105
quadros autorais de 64×64, resultando em 168 poses lógicas, no
[atlas 1024×512](../core/assets/visual/e3-herald.atlas) e na
[página PNG](../core/assets/visual/e3-herald.png), 2 MiB RGBA. `HeraldArt` usa a
página compartilhada com as reações e máscaras de contato das poses; não
recolore um protagonista para representar o inimigo. A sustentação do canto
alterna poses enquanto a proteção permanece ativa.

O [inventário de arte](ARTE_DA_DEMO.md), os
[originais/prompts e reprodução](../tools/art-sources/e3-herald/README.md) e o
[manifesto dos recortes](../tools/art-sources/e3-herald/manifest.json) registram
`image_gen` integrado e o preparo por
[HeraldAtlasBaker.java](../tools/HeraldAtlasBaker.java). A preparação técnica e a
inspeção do atlas, integração OpenGL e pacote Windows foram aprovados.

A chegada reutiliza os sprites de corpo/efeitos do Carrasco e o retrato
dedicado do Guardião. A atuação do arremesso é um piloto; novas poses próprias
de voo/pouso podem ser produzidas no acabamento artístico.

## Verificação

**824 testes unitários, sem falhas/erros/ignorados**, aprovados nesta rodada
(`build/e3-encounters-core.log`). OpenGL focado, suíte integrada completa e nova
verificação após o ajuste visual da origem do arremesso passaram
(`build/e3-encounters-{opengl,full,final}.log`). A execução nativa final do pacote
Windows passou com runtime incluído, áudio e três modos de exibição
(`build/e3-encounters-native.log`). A auditoria confirmou 382 classes e 67
recursos atualizados. Os marcos, pacote e hash ficam em
[RETOMADA_E3_ENCONTROS_E_CARRASCO.md](RETOMADA_E3_ENCONTROS_E_CARRASCO.md).
Critérios: proteção limitada e interrompível, nenhuma cura/velocidade adicional,
metas e RNG preservados, navegação/casts visíveis, congelamento por modais/foco,
diálogo protegido, pouso único e sem dano, recompensas somente na derrota e
compatibilidade com checkpoints anteriores. A avaliação de pressão, clareza
do Arauto e ritmo da chegada continua nas partidas paralelas.

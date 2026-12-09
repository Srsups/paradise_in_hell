# E3 — Destilador do Estige e controle de terreno

Segundo lote de E3, iniciado em **06/12/2026** e tecnicamente verificado em
**07/12/2026**. Complementa o [Arauto e a chegada do Carrasco](E3_ARAUTO_E_ENTRADA_DO_CARRASCO.md).
Os resultados abaixo pertencem a este incremento; playtests seguem em paralelo
ao desenvolvimento.

Atualização do lote 3: a chance inicial de 14% registrada abaixo é histórica.
Na campanha, o [diretor de composições](E3_COMPOSICOES_DE_ENCONTROS.md) passa
a reservar até um Destilador por família de três ondas normais, respeitando
o início aos 30 s e os limites de pressão. Ataques e campos deste lote permanecem.

O Destilador lança uma ânfora numa posição marcada do chão. O aviso fica fixo
por **1,5 s** antes de ativar uma poça temporária. O jogador deve reposicionar;
a saída não exige dash nem dádiva de velocidade. O Guerreiro pode sair andando
mesmo com o escudo erguido. O perigo é de chão e não pode ser aparado ou
defendido; a solução é deixar a área.

| Regra inicial | Valor |
| --- | --- |
| Papel de meta | Comum; substitui um slot existente de onda normal |
| Vida / contato / velocidade | 22 / 4 / 20 unidades/s |
| XP / Almas / força para ressurreição | 4 / 3 / 2,2 |
| Surgimento | Campanha, após 30 s de sala, chance de 14%; máximo um vivo/um por onda |
| Limite de especialistas à distância | Arqueiros + Destilador: seis vivos/dois por onda |
| Aviso fixo / raio / duração da poça | 1,5 s / 22 unidades / 3,4 s |
| Campos simultâneos | Máximo dois, contando avisos e poças |
| Dano / recarga compartilhada | 8 escalável / 0,8 s; sobreposição não acumula dano |
| Recuperação do emissor | 2 s após o lançamento |

## Colocação e fuga

Só iniciar com emissor visível, alvo ocupável, distância máxima de 160 unidades
e linha de visão. A posição é capturada no começo do arremesso; não acompanha
dash, reposicionamento ou movimento do mouse. O raio anunciado e o raio usado
no dano são iguais.

Antes de colocar, amostrar **16 destinos a raio 36**, verificando espaço para
o corpo, caminho direto sem estruturas e destino fora dos outros campos,
incluindo avisos. Se começa fora de uma área anterior, o segmento da fuga não
pode atravessá-la; se já começa dentro dela, deve se afastar continuamente até
um destino livre. Sem ao menos uma fuga válida, adiar o lançamento. O Guerreiro
com guarda caminha a 27,5 unidades/s; percorre 41,25 unidades no aviso de 1,5 s,
acima das 36 exigidas pela amostragem. A checagem considera 13 unidades de margem
para o corpo do jogador, cobrindo a máscara alfa atual e sua quantização.
Isso considera as condições deste lote,
sem exigir dádiva de movimento ou dash.

`pollHit` recebe a sobreposição circular da **máscara alfa real do jogador**,
mantendo linha de visão entre o centro da poça e o personagem. Sobreposição de
poças seleciona somente o maior impacto elegível e compartilha a recarga de
0,8 s. O controlador não aplica lentidão, atordoamento ou empurrão.

## Orçamento de encontro e cancelamento

O Destilador converte apenas um slot `COMMON` de onda normal de campanha,
depois de `GoalSupply`. Não adiciona quantidade à onda, não troca rápidos ou
tanks e continua contando como Comum na meta. `EnemyWaves.controller` usa os
limites combinados de arqueiros/controladores; casos inelegíveis não consomem
o sorteio desse papel. O Arauto não pode proteger o Destilador.

Matar ou descartar o emissor cancela seu perigo no mesmo frame, inclusive antes
do próximo golpe na mesma fila de dano. Sair da visão também encerra seus
campos. A geração do modelo invalida zonas antigas; terminar a recuperação e
começar outro lançamento não restaura campos cancelados.

Somente a janela **NORMAL** permite campos. WARNING, HORDE e RECOVERY limpam
os perigos e suspendem lançamentos, sem reiniciar a recuperação a cada frame.
`HordeSchedule.allowsRegularAt` consulta a janela do tempo atual sem consumir
lotes: no primeiro ciclo, a pausa já vale no instante de **32 s**, sem deixar
um frame de campo ativo pelo estado anterior. Os quatro bandos homogêneos,
seus horários, pausas e limites são preservados. O Destilador não entra na
arena do Guardião neste lote.

## Pausa, recompensa e saves

Menus, escolha de dádiva, perda de foco e apresentação do Carrasco congelam o
combate e seus efeitos. Campos são locais, sem recompensa ao nascer ou
desaparecer; só a derrota concede XP/Almas e conta a meta. Fechar durante combate
retoma o checkpoint seguro sem recriar poças antigas.

Os três grupos de metas, `EnemyType` e o fingerprint da região permanecem.
Schemas vigentes: checkpoint 3, jogador 2, dádivas 1 e parry 1. Novas partidas
usam `submundo-2026-12-06-terreno-r1`; retomadas mantêm o contexto inicial que
já estava registrado. Não há nova moeda, crédito pela área ou mudança no
limite regional do material da forja.

## Arte

`DistillerArt` integra corpo e ânfora, com cinco direções autorais e espelhamentos,
caminhada, respiração, arremesso, dano e morte. `PilotArt` compartilha o recurso
com as reações e centraliza seu descarte. `DistillerVisuals` usa sprites para
aviso, poça e projétil; nenhum novo ataque é desenhado com linhas vetoriais.

O [atlas](../core/assets/visual/e3-distiller.atlas) e a
[página PNG](../core/assets/visual/e3-distiller.png) têm **1024×528 pixels**,
2,0625 MiB RGBA, com **119 regiões de 64×64**: 105 quadros autorais de corpo
e 14 de efeitos. As oito vistas geram **168 poses lógicas de corpo**. O
[baker](../tools/DistillerAtlasBaker.java) registra alinhamento, escala e recortes.
O raio externo de 30 pixels da arte é dimensionado para o raio lógico 22;
isso mantém a borda anunciada ligada à área de dano.

Os [originais e prompts](../tools/art-sources/e3-distiller/README.md),
[manifesto](../tools/art-sources/e3-distiller/manifest.json) e registro de recortes
ficam em `tools/art-sources/e3-distiller/`. A arte foi gerada em **06/12/2026**
com `image_gen` integrado, preservando os originais no projeto. Preparo técnico,
inspeção do atlas, OpenGL e pacote aprovados; a revisão artística em partidas
continua aberta.

## Verificação

**844 testes unitários sem falhas/erros/ignorados, OpenGL focado/completo e
execução nativa do pacote Windows aprovados em 07/12/2026.** A rodada inicial
de 843 testes ficou em `build/e3-terrain-core.log`; a rodada de 844, incluindo
a correção do trajeto de fuga, e o smoke focado estão em
`build/e3-terrain-opengl.log`. A suíte integrada completa passou em
`build/e3-terrain-full.log` (`DEMO_SMOKE_OK` e `DISTILLER_SMOKE_OK`); o executável
final passou em `build/e3-terrain-native.log`, com runtime incluído, áudio e
três modos de exibição. A auditoria confirmou **393 classes e 69 recursos**
atualizados, além do guia e runtime. Critérios cobertos:
fuga sem dash para a profissão mais lenta, limites e linha
de visão, dano em área sem empilhamento, defesa de chão, cancelamento imediato,
pausas/retomada, fronteira exata das hordas, metas/recompensas,
atlas/máscaras/descarte e execução nativa Windows. Resultados e marcos em
[RETOMADA_E3_CONTROLE_DE_TERRENO.md](RETOMADA_E3_CONTROLE_DE_TERRENO.md).

Próximos lotes: composições adicionais e arena do Guardião. E3 inteiro continua
aberto. A pressão, a clareza dos avisos e a vontade de priorizar esse inimigo
serão avaliadas nas partidas paralelas; o cozinheiro com mezzaluna ainda depende
da localização da sub-área da “2ª fase”.

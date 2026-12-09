# E3 — arena do Guardião na segunda fase

Quarto lote de E3, implementado e tecnicamente verificado em **07/12/2026**.
Complementa as [composições de encontros](E3_COMPOSICOES_DE_ENCONTROS.md).
As provas deste incremento estão abaixo; os 862 testes do lote anterior
permanecem históricos. Playtests acompanham o desenvolvimento.

## Selos temporários nas bordas

Quando o Guardião chega a **50% da vida ou menos**, círculos nas bordas da arena
anunciam uma mudança temporária do espaço de combate. O jogador pode deixar a
marca andando, inclusive com a guarda do Guerreiro e sem dádiva de velocidade.
Os selos alternam entre laterais e extremidades a cada novo aviso. Não criam
paredes, mudam o mapa ou acrescentam inimigos.

| Regra inicial | Valor |
| --- | --- |
| Raio de cada selo | 22 unidades |
| SIDES — laterais | Seis centros em cada borda x=16/464, de y=38 a 202 |
| ENDS — extremidades | Onze centros em cada borda y=16/224, de x=38 a 442 |
| Ciclo | Aviso 2,4 s → ativo 3 s → descanso 2,2 s |
| Dano base | 10, multiplicado pela dificuldade dos inimigos na entrada |
| Recarga de dano | 0,8 s compartilhados; círculos sobrepostos não somam impactos |

Os círculos usam a mesma posição e raio no desenho e na colisão com os pixels
opacos do jogador. Transparência e equipamento fora da máscara corporal não
ampliam o contato. O perigo é de chão: não permite defesa frontal ou parry;
resistência, Égide e proteção de ressurreição continuam funcionando.

A região **x=54..426, y=54..186** permanece livre **dos novos selos**, nas duas
orientações. Isso não é uma área de invulnerabilidade: marcas, investida,
projéteis e contato do Guardião continuam seguindo suas próprias regras.
As marcas são fixas; não perseguem o personagem nem crescem sem aviso.

## Salto e oportunidade de fuga

Todo o ataque **Queda do Tártaro**, incluindo preparação, impacto e recuperação,
cancela os selos. Ao sair desse ataque, a próxima orientação começa com um
**novo aviso completo de 2,4 s**. Não retoma um círculo ativo ou aviso pela metade.
O cancelamento mantém livre a fuga geométrica do salto; a caminhada limitada
durante o vermelho e o dash de esquiva já aprovado permanecem.

Os selos só existem no combate real da segunda fase. Menus, Tab, foco,
cutscene e transição para a luta não avançam seu relógio. A derrota do chefe
e o encerramento da sala limpam o perigo imediatamente.

O Guerreiro com guarda anda 27,5 unidades/s na base e percorre 66 unidades
durante o aviso de 2,4 s. O corredor interno oferece margem para sair das bordas
sem dash ou bônus obrigatório. Testes de trajetória devem cobrir laterais,
extremidades e cantos; a leitura e a pressão conjunta ainda dependem de partidas.

## Integração e apresentação

`GuardianArena` concentra ciclo, orientações, centros e recarga. O estado é
local da sala, sem RNG, recompensa ou serialização. O checkpoint seguro continua
retomando o início do encontro; não grava círculos ou dano pendente.
Schemas checkpoint/jogador/dádivas/parry permanecem **3/2/1/1**, com o mesmo
fingerprint da região. Novas tentativas usam **`submundo-2026-12-07-arena-r1`**;
tentativas retomadas conservam o contexto de início já registrado.

O desenho reutiliza os sprites de aviso e poça de `DistillerArt`, com tons
âmbar/vermelho e animação sob os atores. Não há asset novo, vetor de ataque,
contador permanente ou painel. A animação acompanha o relógio do modelo.
Vida, dano e ritmo dos quatro ataques existentes do Guardião não são elevados
para representar a mudança de arena. Campanha, demo temporizada, hordas,
composições normais e metas mantêm seus recortes anteriores.

## Verificação e próxima retomada

**877 testes unitários aprovados, incluindo 15 novos: 13 do modelo e dois da
resolução de defesa. Zero falhas, erros ou testes ignorados.** O smoke focado
passou com `GUARDIAN_ARENA_SMOKE_OK` e `GUARDIAN_ARENA_ONLY_OK`; a suíte OpenGL
completa também passou, incluindo os encontros e fluxos anteriores.

Critérios verificados: fase 1 sem selos; entrada
na fase 2 com aviso integral; alternância e limites; máscaras opacas; dano
compartilhado e resistência; fuga andando sem bônus; suspensão durante toda
a Queda; retomada sem perigo atrasado; pausas e foco; limpeza na derrota;
checkpoint seguro; renderização em 800×600 e pacote Windows. Cinco capturas
foram inspecionadas: avisos/áreas ativas de SIDES/ENDS e vermelho da Queda sem
selos. A defesa interrompe a fila após retaliação letal ao dono; quando ele
sobrevive, o chão restante continua válido.

Execução nativa do pacote aprovada: inicialização **4,17 s**, áudio **3,95 s**,
três modos de exibição **3,41 s**, mantendo o limite de 20 s por caso. A
auditoria byte a byte conferiu **409 classes e 69 recursos**, guia idêntico,
runtime incluído e os três placeholders excluídos fora do JAR.

ZIP: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`, **63.656.198 bytes**.
SHA-256: `e5202e924a424234576591f1aa8c490dea25b6bfc3f98fe3b21f5c3f2f16810e`.
Provas em `build/e3-guardian-arena-opengl.log`,
`build/e3-guardian-arena-full.log`, `build/e3-guardian-arena-native.log` e
`build/e3-guardian-arena-package-content.json`; capturas em
`build/smoke/e3-guardian-arena-*-800.png`.

Os resultados e marcos de retomada estão em
[RETOMADA_E3_ARENA_DO_GUARDIAO.md](RETOMADA_E3_ARENA_DO_GUARDIAO.md).
E3 permanece aberto à avaliação de pressão e leitura em partidas. O próximo
incremento de desenvolvimento é **E4: encontro opcional de risco/recompensa e
uma escolha de metaprogressão**, sem início neste lote. O cozinheiro com
mezzaluna ainda depende da localização da sub-área da “2ª fase”.

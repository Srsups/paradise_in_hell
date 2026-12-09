# E2 — piloto jogável da Centelha da Insurgência

Primeiro lote funcional de E2, iniciado em **01/12/2026**. A entrega é a
ativação isolada; as três dádivas de comportamento e duas combinações previstas
no [roteiro](ROTEIRO_DE_MELHORIAS.md#e2--centelha-e-builds-que-mudam-a-forma-de-jogar)
continuam nos próximos lotes. [Marcos e validação](RETOMADA_E2_CENTELHA.md).

**Verificado em 01/12/2026:** 771 testes de lógica, ensaio E2, regressão OpenGL
completa e execução nativa Windows aprovados. O aceite humano de clareza e
balanceamento permanece em paralelo.

## Como usar

A Centelha continua sendo conquistada ao vencer o Guardião na campanha. Ela
fica disponível **nas tentativas seguintes daquele personagem**, inclusive em
saves que já registraram a conquista. A demo temporizada permanece separada.

**Mire com o mouse e aperte Espaço** diante da proteção dourada do Carrasco ou
do Guardião. O poder alcança até 100 unidades em um cone de 110 graus e precisa
de caminho livre. O efeito rompe as proteções elegíveis dentro desse cone,
sem causar dano direto ou ativar efeitos de armas/dádivas.

Há uma recarga de **12 segundos**. Se não houver proteção válida na mira,
distância ou caminho, o uso não gasta a recarga. O Guardião no ar permanece
imune; aguardar a queda continua fazendo parte do encontro.

Após a conquista, um indicador compacto abaixo do HUD mostra a tecla e o estado
pronto/recarregando. O refúgio e F1 explicam o uso. **F3 → segunda página →
Centelha da Insurgência** permite remapear a ação; Q continua sendo a troca de
ferramenta do Fazendeiro.

## Proteções do piloto

As proteções aparecem apenas nas tentativas com a Centelha habilitada, nos
dois elites atuais. A primeira travessia e os inimigos comuns mantêm suas regras.

| Janela | Duração | Comportamento |
| --- | --- | --- |
| Inicial | 2 s de combate do elite | Vulnerabilidade normal |
| Proteção dourada | 2,5 s | O elite recebe 35% do dano normal; não fica imune |
| Abertura natural | 5 s | Dano normal; em seguida volta a proteção |
| Ruptura pela Centelha | 4 s de exposição | Proteção interrompida; depois segue a abertura normal de 5 s |

É possível esperar a abertura natural em vez de usar o poder. A ruptura não
cancela ataques, avisos ou movimento do inimigo e não fornece multiplicador
extra durante a exposição. O ganho é antecipar/prolongar uma oportunidade para
os ataques da build. Pausa, cutscene, morte e voo do Guardião não consomem o
tempo de vulnerabilidade do elite. A recarga da Centelha segue o combate ativo.

## Apresentação

Proteção dourada e estado de ruptura têm animação e rótulo sobre o elite. Uma
descarga liga o protagonista aos alvos atingidos, acompanhada de som. O piloto
combina sprites animados existentes e reaproveita um efeito sonoro; não inclui
arte final nova nem geometria de ataques por linhas. Mira e marcações de perigo
continuam usando a projeção estável de E1.

## Persistência e controles

- A aquisição permanece no evento narrativo do personagem. Reabrir uma cena ou
  consultar a ficha não concede a habilidade.
- A recarga é preservada entre salas, recompensas, NPCs e checkpoints. Áreas
  seguras não recarregam o poder; uma nova tentativa começa pronta.
- Checkpoints novos usam envelope v2 com estado da habilidade v1. Checkpoints
  v1 continuam legíveis; a preparação confere o evento real do personagem.
- Controles novos usam v2. Configurações v1 mantêm todas as associações; se
  Espaço já estiver ocupado, a migração escolhe outra tecla livre para Centelha.
  A tecla efetiva aparece no HUD e em F3. Versões futuras são preservadas.
- O buffer de E1 inclui Centelha durante impactos. Menus, pausa, foco e troca de
  tela cancelam comandos pendentes. Nenhuma ativação ocorre no refúgio ou nas cenas.

Novas tentativas registram revisão `submundo-2026-12-01-centelha-r1`; contextos
restaurados mantêm a revisão original. Nos playtests, anotar também se a
Centelha já estava obtida: não comparar uma primeira travessia com uma tentativa
com proteções sem considerar essa diferença.
Separar também tentativas retomadas de um build anterior: o contexto mantém a
revisão de início, mas o restante do combate utiliza as regras do build atual.

## Avaliação paralela

Observar se a proteção e o momento da ruptura ficam claros, se há motivo para
aproximar/mirar/guardar a ativação e se alcance, duração e recarga funcionam para
corpo a corpo e distância. Comparar personagens com a conquista e primeiras
tentativas sem ela, sem interpretar testes automáticos como prova de diversão.
Resultados técnicos e próxima ação ficam no documento de retomada.

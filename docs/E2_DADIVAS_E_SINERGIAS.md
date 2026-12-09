# E2 — dádivas de comportamento e combinações

Incremento implementado e tecnicamente verificado em **03/12/2026**.
Amplia o catálogo de 22 para **25 dádivas** e acrescenta duas combinações
automáticas. Os valores são iniciais para os playtests que acompanham o
desenvolvimento. Este documento complementa o
[M4 de dádivas e altar](MARCO_4_DADIVAS_E_ALTAR.md).

## Três novas dádivas

DPS é o dano atual da arma multiplicado pelos ataques por segundo da profissão,
incluindo os bônus aplicáveis. Os efeitos usam essa referência para manter
proporções entre armas de cadências diferentes. Raios usam unidades do mundo.

| Dádiva | Categoria / limite | Ativação | Efeito e recarga |
| --- | --- | --- | --- |
| Aparo de Atena | Épica / 1 | Comando Defesa, por padrão botão direito do mouse, após aprender a dádiva | Janela de 0,18 s; custa 15 de estamina, devolve 8 em um aparo bem-sucedido; recarga de 1,8 s |
| Rastro de Héstia | Rara / 1 | Dash com a recarga disponível | Deixa uma área de fogo na origem do dash, raio 26, por 2 s; causa 35% do DPS por segundo; recarga de 3 s e limite de quatro áreas simultâneas |
| Foco de Apolo | Rara / 1 | Ficar parado por 0,75 s e acertar diretamente com a arma | O próximo impacto elegível explode em raio 28, causando 45% do DPS; recarga de 3 s |

Aparo só entra na oferta para armas de curto alcance e varinha: espada, socos,
espada e escudo, ancinho, foice e varinha. O Apostador apara com os punhos; a
Feiticeira usa um escudo mágico. O comando acompanha o remapeamento de Defesa.
A direção da mira define um setor frontal de 120°; cada ativação absorve um
único impacto elegível. Ataques de chão não podem ser aparados. A tentativa
exige estamina suficiente, recarga livre e personagem vivo, sem dash nem
exaustão. O Guerreiro conserva sua defesa contínua com escudo.

Rastro de Héstia é distinto de Rastro de Deméter, que continua atraindo XP.
O fogo fica na posição de partida e seu dano depende do tempo em que cada
inimigo permanece na área. Áreas e efeitos locais são descartados ao sair da
sala.

Mover-se desfaz a carga de Foco de Apolo. O foco é consumido no próximo acerto
direto elegível; tiros que erram não causam explosão. A carga não cresce durante
a recarga. Dano periódico e efeitos secundários não ativam o foco.

## Duas combinações automáticas

Adquirir o segundo componente ativa a combinação, sem um novo sorteio, compra
ou escolha de cartão. As dádivas componentes continuam com seus efeitos.

| Combinação | Componentes | Comportamento |
| --- | --- | --- |
| Maré do Estige | Correnteza de Poseidon + Eco do Estige | O dash com Eco disponível causa um pulso imediato junto ao personagem: 35% do DPS por nível de Eco, em raio 56. Conserva o Eco na origem do dash: após 0,35 s, causa 60% do DPS por nível, em raio 44. Ambos compartilham a recarga de 3 s do Eco |
| Tempestade de Cinzas | Faísca de Zeus + Brasa de Héstia | Um acerto direto da arma em alvo que já queimava consome sua queimadura e causa explosão de 45% do DPS em raio 32; recarga global de 2 s |

Tempestade exige queimadura anterior ao acerto: o golpe que apenas inicia uma
queimadura não a detona. A Brasa pode reacender o alvo depois da detonação se
sua própria recarga permitir. O fogo de Rastro de Héstia causa dano em área,
sem substituir o requisito de possuir Brasa de Héstia para a combinação.

As explosões, pulsos e áreas respeitam os alvos válidos e as paredes. Dano
secundário não chama novamente os gatilhos de acerto; as combinações não
produzem cadeias recursivas de efeitos. As recargas são do personagem,
compartilhadas entre todos os projéteis e inimigos.

## Consulta durante a tentativa

O painel aberto por **Tab** mantém as dádivas adquiridas e oferece o botão
**Combinações**, também acessível por **J** dentro da consulta. A lista explica
os componentes e distingue combinações ativas das ainda incompletas. A
consulta pausa o jogo e evita acrescentar contadores permanentes ao HUD.

## Checkpoints e reset

O contrato gravado passa a usar `RunCheckpoint` versão **3**, `PlayerState`
versão **2**, `BoonState` versão **1** e `ParryState` versão **1**. Os leitores
conservam compatibilidade com checkpoints anteriores, inicializando os novos
estados ausentes sem conceder dádivas. Versões e combinações de estado
incompatíveis são rejeitadas pela validação do save.

Ranks, cargas e recargas da tentativa são preservados pelo checkpoint; restaurar
não dispara novamente um dash, explosão ou recompensa. As áreas já instanciadas
pertencem à sala. Morrer e retornar ao Refúgio encerra esses poderes temporários;
uma nova tentativa começa sem as dádivas. Compras do altar e melhorias
permanentes de forja continuam pertencendo ao personagem.

## Arte e reprodução

Foram criados três ícones originais com **image_gen integrado**, seguindo a
habilidade imagegen, em três chamadas independentes com fundo transparente.
O estilo foi comparado aos atlas existentes `m4.png` e `expanded.png`: moldura
dourada, interior escuro, contorno marcado e símbolos de alto contraste.

As [fontes preservadas](../tools/art-sources/e2-boons/README.md) e os
[prompts completos com modo/caminhos](../tools/art-sources/e2-boons/prompts.json)
documentam lâminas aparando, sandália em chamas e foco solar. Não foi usado
CLI/API de geração. O
[E2BoonIconBaker.java](../tools/E2BoonIconBaker.java) faz apenas recorte pelo
alfa, redução com vizinho mais próximo e empacotamento.

O [atlas](../core/assets/visual/e2-boons.atlas) e a
[página](../core/assets/visual/e2-boons.png) têm 256×64 pixels, **64 KiB RGBA**,
com três regiões de 62×62: `boon-aparo`, `boon-rastro_de_brasa` e
`boon-foco_de_apolo`. `ExpandedArt` carrega esse atlas uma vez e o descarta com
os demais. Os originais permanecem fora do pacote distribuído.

Os efeitos de aparo, fogo, foco e combinações reutilizam animações de sprites
existentes; este incremento não acrescenta novos corpos, armas ou retratos.

```powershell
& 'C:\Program Files\Java\jdk-21\bin\java.exe' '-Djava.awt.headless=true' tools/E2BoonIconBaker.java
```

## Verificação técnica e partidas

**801 testes unitários sem falhas**, integração OpenGL focada/completa e execução
nativa do pacote Windows aprovados. Os ícones foram inspecionados, incluindo
as páginas de dádivas e combinações em 800×600. A descrição do Aparo foi
compactada para não sobrepor o nível no TAB. A avaliação de equilíbrio em
partidas continua em paralelo. Logs, pacote e marcos estão na
[retomada](RETOMADA_E2_DADIVAS_E_SINERGIAS.md).

- Verificado: elegibilidade do aparo, direção, limite de um impacto, estamina,
  remapeamento e exclusão de ataques de chão.
- Verificado: carga/interrupção do foco, origem/duração do fogo, recargas globais,
  combinação dos componentes e ausência de gatilhos recursivos.
- Verificado: leitura de saves legados, round-trip dos novos estados e reset
  após morte ou começo de nova tentativa.
- Verificado: ícones e descrições nos cartões, Tab/Combinações/J, pausa e desenho
  dos efeitos nas salas e no Guardião.
- Pendente em playtests: jogar com armas de cadências diferentes, incluindo Apostador, Feiticeira,
  Guerreiro e Fazendeiro, acompanhando escolhas, sobrevivência e dano por origem.

O cozinheiro com mezzaluna e a entrada encenada do Carrasco, lançada pelo
Guardião, permanecem em etapas futuras. Eles não integram este incremento.

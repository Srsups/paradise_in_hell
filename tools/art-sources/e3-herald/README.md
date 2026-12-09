# Arauto do Tártaro — fontes e atlas de E3

Criado em **06/12/2026** com a ferramenta integrada **`image_gen`**, seguindo a
habilidade [imagegen](C:/Users/Usuario/.codex/skills/.system/imagegen/SKILL.md).
Não foi usado CLI/API de geração, pacote de terceiros ou pintura por código.

## Fontes e prompts

- `walk-idle-original.png`: cinco direções, quatro quadros de caminhada e quatro de respiração por direção. Prompt em `walk-idle-prompt.txt`.
- `channel-original.png`: seis quadros de levantar/soprar/baixar a trompa por direção. Prompt em `channel-prompt.txt`; usa a primeira folha como referência de identidade.
- `reactions-original.png`: três quadros de dano e quatro de morte por direção. Prompt em `reactions-prompt.txt`; usa a primeira folha como referência de identidade.

As fontes válidas possuem alfa transparente. Foram geradas separadamente e
preservadas sem edição artística posterior. Trompa e estandarte fazem parte
do personagem. O conteúdo artístico acompanha as direções autorais `down`,
`up`, `left`, `up-left` e `down-left`; as outras três vistas são espelhadas
horizontalmente em tempo de carregamento.

`hurt-original-v1.png` e `hurt-alpha-edit-v2.png` são variantes descartadas,
pois preservaram um fundo indevido mesmo após um pedido de extração de fundo.
Seus prompts são `hurt-prompt.txt` e `hurt-alpha-edit-prompt.txt`. Essas duas
imagens **não entram no atlas**. A folha transparente conjunta de reações
substituiu essas variantes; não foi feita remoção manual de fundo.

Os hashes, os grids efetivos e as operações estão em [manifest.json](manifest.json).

## Preparo técnico

```powershell
& 'C:\Program Files\Java\jdk-21\bin\java.exe' '-Djava.awt.headless=true' tools/HeraldAtlasBaker.java
```

O [baker Java](../../HeraldAtlasBaker.java) identifica gutters transparentes,
mede o centro opaco do tronco e a base dos pés para registro, normaliza a
escala entre as folhas e reduz com vizinho mais próximo. As poses caídas
mantêm a raiz da primeira pose de dano, preservando a queda sem recentrar o
corpo verticalmente. Não desenha, não recolore e não sintetiza quadros.
O registro de cada célula fica em [registration.csv](registration.csv).

Saída: `core/assets/visual/e3-herald.atlas` e `e3-herald.png`, uma página
**1024×512 RGBA**, **2 MiB descomprimidos**, com **105 quadros de 64×64**.
Com os espelhamentos, são **168 poses lógicas**.

`HeraldArt` pré-carrega quadros e máscaras uma vez. O contato vem do alfa da
região central do corpo, excluindo trompa/estandarte externos. Cada instância
de corpo conserva suas próprias posições de hitbox. `PilotArt` é dono do
atlas e o compartilha com `ReactionArt`, sem criar uma textura por inimigo.
O dono faz o descarte ao encerrar o jogo.

A caminhada usa quatro quadros a 0,14s e a respiração quatro a 0,26s. A
canalização acompanha seu progresso; a sustentação alterna os dois quadros
de sopro em vez de congelar o corpo. Mudanças de direção usam o mesmo blend
e as mesmas direções lógicas usados pelo restante do jogo.

O baker validou transparência, quantidade e limites das células. O atlas foi
inspecionado. A verificação OpenGL, o pacote Windows e a avaliação em partidas
ficam registrados pelo lote E3; este arquivo não substitui esses resultados.

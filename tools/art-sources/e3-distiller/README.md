# Destilador do Estige — arte e preparo técnico

Criado em **06/12/2026** com a ferramenta integrada **`image_gen`**, seguindo a
habilidade [imagegen](C:/Users/Usuario/.codex/skills/.system/imagegen/SKILL.md).
Não foi usado CLI/API de geração, pacote externo ou pintura por código.

## Fontes e prompts finais

- [walk-idle-original.png](walk-idle-original.png): quatro quadros de caminhada
  e quatro de respiração para cada uma das cinco direções; [prompt](walk-idle-prompt.txt).
- [throw-original.png](throw-original.png): seis quadros de lançamento por
  direção, com ânfora no corpo nos três primeiros e mãos vazias após soltá-la;
  [prompt](throw-prompt.txt).
- [reactions-original.png](reactions-original.png): três quadros de dano e
  quatro de morte por direção; [prompt](reactions-prompt.txt).
- [warning-alpha-v2.png](warning-alpha-v2.png): seis quadros do aviso circular
  dourado, com centro vazado; [prompt inicial](warning-prompt.txt) e
  [edição de extração do fundo](warning-alpha-edit-prompt.txt).
- [pool-original.png](pool-original.png): quatro quadros de líquido/miasma
  violeta baixo; [prompt](pool-prompt.txt).
- [amphora-original.png](amphora-original.png): quatro vistas de rotação da
  ânfora em voo; [prompt](amphora-prompt.txt).

As folhas seguintes usaram a primeira como referência da identidade. A máscara
clara, o avental oliva, a silhueta larga e a ânfora diferenciam o Destilador do
Arauto. Equipamento carregado e corpo são um único sprite. A ânfora em voo é
somente o efeito do ataque, separado após a soltura.

Direções autorais: `down`, `up`, `left`, `up-left`, `down-left`. As outras três
vistas são espelhadas no carregamento. As fontes foram preservadas no projeto.

## Variantes excluídas

`effects-unused-v1.png` tentou reunir os três efeitos numa folha com células
vazias; os pixels excedentes não foram aproveitados. Seu prompt é
[effects-prompt.txt](effects-prompt.txt). `warning-opaque-v1.png` apresentou um
brilho difuso excessivo; foi substituído pela edição integrada
`warning-alpha-v2.png`. A edição preservou o desenho dos anéis e não houve
remoção manual de fundo nem alteração de alfa por código.

A transparência foi conferida com `ImageIO`: centros e gutters do aviso final
têm alfa vazio; o preparo valida alfa central de até 8/255 após redução. Cor
armazenada em pixels de alfa zero não funciona como fundo na renderização.

## Reprodução técnica

```powershell
& 'C:\Program Files\Java\jdk-21\bin\java.exe' '-Djava.awt.headless=true' tools/DistillerAtlasBaker.java
```

O [baker Java](../../DistillerAtlasBaker.java) só identifica gutters
transparentes, registra raízes/pés, normaliza escala e redimensiona com vizinho
mais próximo antes de empacotar. Não pinta personagens/efeitos, não recolore
e não apaga o fundo das imagens.

Para o corpo, o centro opaco do tronco define o eixo horizontal e os pés ficam
na raiz `(32,53)` de cada célula. A escala é constante dentro de cada folha;
poses caídas preservam a raiz da primeira pose de dano da direção. O aviso usa
o mesmo centro e escala de referência nos seis quadros, com diâmetro circular
de 60 pixels no centro `(32,32)`. A poça usa até 60 pixels e a ânfora até 48.

Saídas:

- [e3-distiller.atlas](../../../core/assets/visual/e3-distiller.atlas) e
  [e3-distiller.png](../../../core/assets/visual/e3-distiller.png): uma página
  **1024×528 RGBA**, 2.162.688 bytes descomprimidos, com **119 regiões de 64×64**.
- **105 quadros autorais de corpo**, gerando **168 poses lógicas** com os
  espelhamentos; mais seis quadros de aviso, quatro de poça e quatro de ânfora.
- [manifest.json](manifest.json): hashes, fontes, grids, prompts e operações.
- [registration.csv](registration.csv): medidas e colocação de cada quadro.

`DistillerArt` pré-carrega a página e as máscaras de contato. `PilotArt` é dono
do recurso e o compartilha com `ReactionArt`; nenhum sprite é carregado por
frame. Contato e desenho usam a mesma seleção de pose e direção. A ânfora não
amplia a máscara central do corpo.

O preparo e a inspeção do atlas foram concluídos. A validação OpenGL e do
pacote é registrada pelo agente principal nos documentos de E3.

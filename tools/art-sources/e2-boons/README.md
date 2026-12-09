# Ícones das dádivas de E2

Gerados em **03/12/2026** com a ferramenta integrada `image_gen`, seguindo a
habilidade [imagegen](C:/Users/Usuario/.codex/skills/.system/imagegen/SKILL.md).
Não foi utilizado CLI/API de geração nem conteúdo de pacotes externos.

## Fontes e prompts

- `aparo-original.png`: Aparo de Atena, lâminas aparando com faísca.
- `rastro_de_brasa-original.png`: Rastro de Héstia, sandália e pegadas em chamas.
- `foco_de_apolo-original.png`: Foco de Apolo, poder solar concentrado.

Os prompts completos, o modo, as referências e os caminhos originais retornados
pela ferramenta estão em [prompts.json](prompts.json). Foram feitas três chamadas
de geração independentes, com fundo transparente. As fontes foram copiadas para
esta pasta; não dependem da pasta de geração externa ao projeto.

O estilo foi comparado aos atlas `m4.png` e `expanded.png`: moldura dourada,
interior escuro, símbolos centrais e alto contraste. Os arquivos originais foram
preservados sem edição artística posterior.

## Preparo técnico

`tools/E2BoonIconBaker.java` calcula os limites do alfa visível, redimensiona
com vizinho mais próximo e empacota as imagens, preservando transparência.
Não desenha símbolos, bordas ou efeitos; esse conteúdo vem das imagens geradas.

```powershell
& 'C:\Program Files\Java\jdk-21\bin\java.exe' '-Djava.awt.headless=true' tools/E2BoonIconBaker.java
```

Saída: `core/assets/visual/e2-boons.png` e `e2-boons.atlas`, regiões
`boon-aparo`, `boon-rastro_de_brasa` e `boon-foco_de_apolo`, com 62×62 pixels.
O atlas é carregado uma vez por `ExpandedArt` e liberado junto aos outros atlas.

Recursos pré-gerados com IA devem permanecer no inventário de origem artística
do projeto e na revisão de conteúdo antes da publicação. Avaliação visual em
partidas e em diferentes escalas continua necessária.

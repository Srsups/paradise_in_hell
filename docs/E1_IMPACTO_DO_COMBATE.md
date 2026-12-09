# E1 — primeiro lote de impacto e leitura

Implementado em **30/11/2026**, após a revisão de prioridades. É o primeiro lote
de E1, não o encerramento de toda a revisão artística/sonora. Playtests acompanham
o desenvolvimento. [Roteiro](ROTEIRO_DE_MELHORIAS.md#e1--impacto-e-leitura-do-combate)
e [retomada](RETOMADA_E1_IMPACTO_DO_COMBATE.md).

## Comportamento implementado

- Acertos efetivos de arco e armas corpo a corpo têm pausa de 35–40 ms.
  Derrotar um chefe/mini-boss pode chegar a 50 ms. Dano recebido pode gerar 45 ms.
- Um intervalo de 240 ms limita as ativações. Golpes simultâneos não somam pausas;
  um evento de maior prioridade pode promover o impacto, compartilhando o limite
  de 50 ms do mesmo intervalo. Dano recebido tem prioridade sobre acerto leve.
- Pistola, varinha, maldição e cajado não pausam a simulação a cada acerto comum.
  Aura, queimadura, maldição contínua, aliados e coleta de XP não iniciam pausas.
- O tempo consumido pelo impacto congela a simulação inteira do combate, incluindo
  movimento, dano, recargas e avisos. A sobra de um frame volta à simulação;
  menus, áudio e proteção por foco continuam atendidos separadamente.
- Cliques de ataque, dash e troca de ferramenta feitos durante a pausa breve
  ficam guardados até o próximo tick. Pausa, consulta, configurações, foco e
  transição de tela descartam os comandos pendentes. Dash ainda exige direção.
- Tremor curto usa somente uma cópia da projeção de desenho. Câmera lógica,
  mira do mouse, hitboxes, HUD e marcações de perigo permanecem estáveis.
- Números de dano usam a vida realmente retirada pelo golpe e cor da arma;
  não mostram dano nominal excedente em um inimigo com pouca vida. Há no máximo
  64 números ativos. O modo reduzido mostra até os 12 mais recentes, por menos
  tempo; o modo oculto não altera dano nem estatísticas.
- Sete sons ganharam um piloto original em camadas: arco, espada, pistola,
  impacto, defesa, dash e dano recebido. [Origem e medidas](E1_AUDIO_PILOTO.md).

## Ajustes disponíveis ao jogador

**F2 → HUD E EFEITOS → EFEITOS DE COMBATE**:

| Opção | Valores | Padrão |
| --- | --- | --- |
| Pausa no impacto | Ligada / Desligada | Ligada |
| Tremor da câmera | Desligado / Reduzido / Normal | Reduzido |
| Números de dano | Normais / Reduzidos / Ocultos | Normais |

Clique ou use cima/baixo e esquerda/direita. **Salvar/Enter** aplica e grava;
**Voltar/Esc** descarta o rascunho. Restaurar padrões também requer salvar.
Não é necessário reiniciar a tentativa. A tela mantém o combate pausado.

As preferências compartilham `hud-settings.json` global, com backup e nova
tentativa de gravação. O esquema v2 lê v1 com os padrões acima, mantendo o
percentual existente. Versões futuras não são sobrescritas. Não há migração de
personagens, moedas, desbloqueios ou checkpoints. Efeitos transitórios não são
salvos; a entrada na próxima sala começa sem impacto ou comando pendente.

## Verificação

**741 testes de lógica, smoke E1, regressão OpenGL completa e execução nativa
do pacote Windows aprovados.** Classes, instruções e sete WAVs conferidos por
hash no ZIP. Revisão visual das capturas também em 800×600.
Resultados e logs em [RETOMADA_E1_IMPACTO_DO_COMBATE.md](RETOMADA_E1_IMPACTO_DO_COMBATE.md).
As verificações de lógica e renderização não substituem audição, conforto visual
ou avaliação de diversão em partidas reais.

## Avaliação humana em paralelo

Comparar arco, espada e pistola, depois escudo, maldição e aliados. Observar:
percepção do acerto, interrupções, cliques/dash, leitura dos avisos, preferência
de tremor/números e fadiga sonora. Testar as opções desligadas para comparar.
Anotar a revisão do build e usar os relatórios existentes, sem misturar sessões
de versões distintas.

Mortes/entrada dos bandos, partículas adicionais, restante do catálogo sonoro e
acabamento das demais armas continuam como lotes artísticos de E1/E5. O próximo
diferencial funcional é o piloto da Centelha em E2, conforme o roteiro; sua
implementação não depende de concluir a matriz inteira de playtests.

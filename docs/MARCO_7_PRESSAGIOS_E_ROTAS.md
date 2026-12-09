# M7 — Presságios nas rotas opcionais

Incremento de **19/11/2026**, após o
[ajuste de fornecimento das metas](MARCO_7_FLUXO_DAS_METAS.md).
O objetivo é criar escolhas diferentes entre tentativas sem acrescentar salas
ou exigir uma tarefa extra para sair delas.

Atualização de **07/12/2026**: na campanha, o
[diretor de composições de E3](E3_COMPOSICOES_DE_ENCONTROS.md) substitui as
chances por comum registradas neste marco. Ninhada acrescenta duas cartas de
Revoada e Vigília uma carta extra de arqueiros; tempos de entrada, capacidades,
primeiros bandos, recompensas e persistência permanecem. Os percentuais abaixo
descrevem a regra histórica de 19/11.

## Escolha de rota

Cada tentativa nova sorteia um presságio para Cinzas e outro para Sombras.
As duas salas recebem presságios distintos dentre os três disponíveis.
O cartão informa nome, efeito nas ondas, composição efetiva, primeiro bando e
bônus de conclusão, junto da recompensa original e das metas.

| Presságio | Ondas normais | Primeiro bando | Bônus base de conclusão |
| --- | --- | --- | --- |
| Ninhada do Estige | Comuns elegíveis têm 35% de virar morcegos; até uma conversão por onda, enquanto houver menos de dez morcegos vivos | Até 14 voadores | +6 Óbolos |
| Procissão de Ferro | Usa a composição Marcha pesada, com maior peso de tanks | Até oito tanks | +8 Óbolos |
| Vigília dos Arqueiros | Chance de arqueiro sobe de 20% para 40% entre comuns elegíveis; conserva introdução e limites | Até 18 comuns | +20 Almas |

O limite de dez morcegos **impede novas conversões nas ondas normais**. Os
bandos dedicados conservam seu próprio número de posições; podem fazer a
quantidade total de morcegos ultrapassar dez. Um morcego substitui um comum,
não recebe uma posição adicional nem vira arqueiro ao mesmo tempo.

A Vigília conserva a introdução dos arqueiros aos 15 s de combate total,
até dois por onda e seis vivos. O primeiro bando de comuns não converte
membros em arqueiros. Os demais bandos seguem o baralho dos quatro papéis,
sem repetição imediata após o primeiro bando.

Os papéis conservam seus tamanhos máximos de bando; trocar o papel inicial
também troca esse máximo. Os horários continuam: aviso aos 32 s, primeiro
bando aos 35 s, cinco segundos de entrada e quatro de respiro. O intervalo
entre bandos permanece em 40 s. Não há multiplicador novo de vida/dano,
velocidade, número de membros da onda normal ou metas de abate.

O Estige inicial, a demo e a rota direta ao Guardião não recebem presságios.
A rota opcional continua sendo uma única sala adicional. O ajuste de
fornecimento das metas continua contando abates + vivos, incluindo os novos
papéis no grupo de comuns.

## Recompensa e economia

O bônus é entregue **junto da escolha de recompensa da sala**. Cinzas mantém
cura ou Óbolos; Sombras mantém uma dádiva Rara ou superior, ou sua conversão
em Óbolos quando as opções se esgotam. Não há botão ou etapa de coleta extra.
Fechar a recompensa para voltar depois não altera o sorteio.

Óbolos e Almas do bônus recebem o multiplicador da dificuldade da tentativa,
mantendo as frações acumuladas. A prévia do baú calcula o total de Óbolos de
baú + presságio antes de arredondar; não soma dois inteiros arredondados
separadamente. Os cartões de rota mostram valores **base**, pois o total
marginal pode depender das frações existentes ao concluir a sala.

`arenaRewardClaimed` protege a recompensa e o bônus na mesma ação. Retomar
depois da coleta não concede novamente; abandonar sem coletar não concede o
bônus. Os ganhos permanecem na tentativa e são liquidados pelo encerramento
existente. Bônus de conclusão não são XP de abate e não recebem a redução de
farming da Fúria. Forja, limite regional de material, probabilidades dos NPCs e
missão da Camponesa não mudam.

## Persistência e relatórios

`RoomOmen.draw` usa um sorteio independente, derivado da identidade da
tentativa. Ordena as salas elegíveis e embaralha os três presságios sem
repetição no mesmo ciclo. Não consulta os RNGs de dádivas, missão, material ou
encontros. Não existe uma raridade de presságio beneficiada pela Sorte.

`RunSession` conserva o resultado no campo `omens` do checkpoint. Checkpoints
antigos sem esse campo recebem `NONE` e continuam sem presságio mesmo após
regravar e recarregar. O leitor valida salas, valores e duplicatas; não altera
o JSON da região nem seu fingerprint. O formato externo do checkpoint continua
na versão 1, com leitura explícita da forma antiga e da forma com presságios.

As estatísticas agora registram a composição efetiva e o presságio por sala.
Relatório, JSON e `rooms.csv` mantêm esses valores; `attempts.csv` resume as
variações conhecidas. Dados ausentes nos relatórios antigos continuam ausentes,
sem inferir que a sala usava `NONE`. No relatório, `NONE` significa ausência
registrada de presságio, diferente de dado desconhecido.

## Validação e próxima etapa

**572 testes de lógica passaram, sem falhas, erros ou testes ignorados**.
São 25 novos sobre a base de 547: três do modelo, dois do relógio de hordas,
quatro de conversões, oito de sessão/persistência/economia, seis de relatórios
e dois da medição. **Integração OpenGL e execução nativa do pacote Windows
aprovadas.** A revisão gráfica passou pelos seis pares de presságios e pelo
legado NONE em 960×540 e 800×600, limites reais das conversões, primeiro bando,
recompensas e contexto nos relatórios. O log registra `OMEN_SMOKE_OK` junto a
`HORDE_SMOKE_OK` e `DEMO_SMOKE_OK`.

Capturas: `build/smoke/m7-omens-route-800.png`, `m7-omens-reward-800.png`,
`m7-omens-boon-reward-800.png` e `m7-omens-report-800.png`. Os quatro layouts
foram inspecionados visualmente. A proteção de entrada e os atalhos existentes
continuam sendo usados; o bônus não acrescenta uma confirmação.

`tools/verify_windows_package.ps1` retornou `WINDOWS_PACKAGE_OK`: Java incluído,
progresso em memória, áudio OpenAL nativo silenciado e diagnósticos de modos
de exibição, relatórios e checkpoints. O ZIP Windows foi atualizado, e os hashes
do JAR e LEIA-ME empacotados correspondem aos arquivos finais. Logs locais em
`build/omens-core-validation.log`, `build/omens-gl-package-validation.log` e
`build/omens-native-validation.log`. Outros computadores e o equilíbrio em
partidas continuam pendentes.

O baseline neutro continua comparável ao lote anterior. `core:balanceBaseline`
exporta também `build/balance-baseline/omens.csv`: 18 combinações de sala,
variação base e presságio, com 200 sementes por combinação. Conversões usam
as mesmas funções da produção e conservam o orçamento das ondas normais.
O potencial dos inimigos e os bônus fixos de conclusão ocupam colunas separadas.

Exemplo com variação base **Hordas mistas**, 200 sementes por linha. Os números
de inimigos são totais médios fornecidos durante a sala, não quantidades vivas
simultaneamente. XP é potencial base dos inimigos, sem bônus de conclusão.

| Sala | Presságio | Mediana até as metas (s) | XP potencial média | Morcegos gerados | Arqueiros gerados | Tanks gerados |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| Cinzas | Ninhada | 48,47 | 121,00 | 21,24 | 1,74 | 5,67 |
| Cinzas | Procissão | 52,87 | 149,39 | 0 | 3,35 | 17,23 |
| Cinzas | Vigília | 48,47 | 112,67 | 0 | 5,51 | 5,94 |
| Sombras | Ninhada | 26,20 | 184,34 | 13,17 | 2,66 | 12,16 |
| Sombras | Procissão | 28,75 | 222,95 | 0 | 4,16 | 22,32 |
| Sombras | Vigília | 26,20 | 184,82 | 0 | 8,20 | 12,67 |

As conversões já diferenciam as ondas antes dos 35 s. A Procissão pode aumentar
o piso de duração: em Cinzas/Hordas mistas, a mediana passa de 48,47 para 52,87 s.
Ela troca o primeiro bando de voadores por tanks e também aumenta o
potencial de XP desses inimigos; precisa ser avaliada junto da recompensa.
O cenário presume inimigos mortos imediatamente, sem obstáculos ou coleta,
com salas isoladas começando em tempo total zero. A campanha real chega às
salas opcionais com tempo anterior acumulado. Vivos e habilidade humana podem
mudar bastante o resultado; não é prova de dificuldade ou duração de partida.

Em partidas, comparar a rota direta com Cinzas/Sombras, a pressão de voadores,
tanks e arqueiros, as dádivas antes do Guardião e o valor das duas moedas.
O piso de fornecimento presume abates instantâneos e não mede a dificuldade
dos novos confrontos. Revisar legibilidade dos cartões e confirmação de ganhos.

O próximo incremento previsto é um protótipo curto de cutscene na própria
sala, por gatilho espacial e eventos de animação/diálogo, conforme
[CUTSCENES_E_ABERTURA.md](CUTSCENES_E_ABERTURA.md). A abertura atual é preservada.

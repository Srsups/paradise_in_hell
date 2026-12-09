# M7 — Estabilidade de sessões longas e cristais de XP

Incremento iniciado em **25/11/2026**, depois do contexto inicial dos relatórios.
Os **631 testes de lógica, OpenGL e Windows** pertencem à base anterior. Este
incremento passou em **641 testes**, smoke rápido, OpenGL completo, ensaio
sustentado e Windows nativo. JAR e instruções conferidos por hash.
[Marcos e logs de retomada](RETOMADA_ESTABILIDADE_E_XP.md).

## Problema observado no código

GameScreen cria um cristal por inimigo ou Carrasco derrotado. A coleta remove
o cristal, e a regra existente também remove objetos a mais de 900 unidades
do jogador. Porém, muitos abates na mesma área, fora do alcance do ímã,
podem deixar um número crescente de cristais ainda próximos o bastante para
continuar na sala. Esses objetos passam por atualização e desenho a cada frame.

O ajuste agrupa cristais próximos sem descartar a XP base acumulada. O objetivo
é reduzir objetos repetidos no mesmo espaço durante sessões prolongadas, além
de verificar o descarte de recursos ao alternar telas. Não há novo limite de
inimigos por fase nem mudança nas metas, recompensas ou fórmulas de atributos.

## Contrato da compactação

`XpOrbCompaction` pertence à arena e opera sobre a lista existente de OrbeXP.

- Listas com **até 256 cristais** conservam a representação individual.
- Em listas maiores, a grade usa células de **8×8 unidades do mundo**, calculadas
  pelo centro do cristal (`x+3`, `y+3`), inclusive em coordenadas negativas.
- Só são elegíveis cristais cuja distância ao centro do jogador seja maior
  que o raio de atração atual mais a diagonal da célula: cerca de **11,32 unidades**
  adicionais. Cristais próximos ou sendo atraídos permanecem individuais.
- Apenas cristais da mesma célula podem ser agrupados. A primeira posição
  é preservada; a distância entre duas posições agrupáveis é inferior à diagonal
  da célula. Não há fusão de pontos distantes ou concessão de XP durante a operação.
- Os valores inteiros de XP base são somados exatamente. Se a soma não couber
  no inteiro de um cristal, outro cristal permanece na lista, sem saturação
  ou descarte do excedente.
- Dados de posição não finitos ou fora da faixa usada pela chave da grade são
  conservados sem compactar. O índice temporário não deve reter cristais da sala.

Isso é **compactação espacial**, não um teto global fixo para todos os cristais.
O número de objetos ainda depende da distribuição dos abates, dos cristais na
área protegida do ímã e dos casos de soma muito grande. A quantidade de cristais
desenhados deixa de corresponder necessariamente à quantidade de abates.

## Integração com a tentativa

A integração prevista em GameScreen ocorre somente na atualização ativa,
depois da coleta e da remoção por distância. Pausa, consulta de dádivas,
painéis de configuração e escolhas de nível não devem mover, agrupar ou coletar
cristais. O contador de abates continua independente da representação da XP.

A operação conserva XP **base**; Sabedoria de Atena continua sendo aplicada
por `ganharXP` no momento da coleta. A redução de drop pela Fúria já foi aplicada
ao criar o cristal. Agrupar não reaplica esses multiplicadores. Ao sair por uma
passagem, a coleta automática da XP restante ocorre uma vez e a lista é limpa;
as escolhas de todos os níveis obtidos continuam na fila.

A regra de remoção além de 900 unidades é conservada. O lote não passa a guardar
cristais ou recursos gráficos no checkpoint: a política de reinício da sala e
as áreas seguras continuam conforme o
[contrato dos checkpoints](MARCO_7_CHECKPOINTS.md). Descartar a arena também
deve limpar suas coleções e referências temporárias.

## Verificações previstas

Os testes de lógica devem conferir conservação da soma em lotes grandes,
fronteiras de células, coordenadas negativas, área de proteção do ímã,
ausência de agrupamento em listas pequenas e tratamento de overflow sem perda
de XP. A integração gráfica rápida verifica coleta/saída, multiplicadores,
pausas e limpeza, sendo executada junto da suíte usual.

O ensaio sustentado será uma tarefa separada:

```powershell
.\gradlew.bat :lwjgl3:stabilitySmoke --console=plain
```

O cenário controlado executou **600 segundos simulados**, em passos aceitos pela
arena, e ciclos de navegação entre menu, arenas e prévias. Não basta passar
`render(600)`: as arenas limitam o delta para evitar saltos de simulação.
O registro deve distinguir passos de simulação e chamadas reais de desenho,
especialmente quando a simulação avança com desenhos periódicos.

Após aquecer os atlas compartilhados, os ciclos comparam texturas e shaders
gerenciados no mesmo ponto da navegação. Também acompanham os limites de
entidades/efeitos/cache e o esvaziamento das listas ao descartar a arena.
As fixtures usam perfis, preferências e áudio em memória, sem alterar saves reais.

O CSV técnico em `build/stability/` deve identificar contagens, tempo simulado,
quantidade/custo das chamadas de renderização e heap Java observado. O README
gerado registra a configuração controlada e os resultados efetivamente medidos.

## Limites do ensaio e próximas decisões

O custo de uma chamada de desenho no CPU não equivale ao tempo da GPU nem ao
intervalo de apresentação com VSync. Heap Java não representa memória nativa,
RAM total do processo ou VRAM; variações por coleta de lixo são esperadas.
O ensaio não promete FPS mínimo, ausência de todo vazamento ou homologação em
outras máquinas. Seus abates e entradas controlados não são evidência de
equilíbrio, habilidade humana ou de uma travessia completa bem-sucedida.

**Resultado:** 12.002 updates de produção, 302 desenhos explícitos, 20 renders
de escolhas e dez ciclos de telas. Picos amostrados: 160 inimigos, 285 cristais
e 770 tiles. As contagens gerenciadas voltaram a 15 texturas e quatro shaders
no mesmo menu aquecido; fechar a fixture devolveu a contagem externa inicial.
Esses números descrevem este ensaio, não limites globais ou FPS do produto.
CSV/README estão em `build/stability/`. Pacote e diagnóstico nativo também
aprovados; hashes/logs no [registro de retomada](RETOMADA_ESTABILIDADE_E_XP.md).

Depois deste lote, continuar partidas completas e sessões longas no Windows
real: pausa/Tab/Alt+Tab, minimizar, trocar resolução, salvar/retomar e voltar ao
menu. Comparar as condições registradas nos relatórios e coletar observações
humanas. Logs locais de falhas, tela/pacote de diagnóstico e outros monitores
ou hardware permanecem entregas posteriores. A expansão de região continua
depois do fechamento da revisão do Submundo.

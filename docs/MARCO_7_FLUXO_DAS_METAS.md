# M7 — Fornecimento dos grupos de abate

Incremento de **19/11/2026**, após o lote de
[hordas e voadores](MARCO_7_HORDAS_E_VOADORES.md).
O piso de fornecimento anterior mostrou um efeito indesejado: reduzir o peso
dos rápidos manteve a meta em 30, mas aumentou a espera pelo último grupo e os
inimigos excedentes. No Estige/Hordas mistas, a mediana chegou a 142,08 s e a
XP base potencial média a 391,37. Esses valores são uma medição técnica de
disponibilidade, não duração nem XP coletada de uma partida real.

## Regra implementada

Antes de gerar uma onda normal da campanha, o jogo compara a fração de cada
meta já abastecida: **(abates registrados + inimigos vivos) / meta**. Entre os
grupos ainda faltantes, procura aquele com a menor fração. Se esse grupo não
estiver na onda sorteada, troca **no máximo um** membro por ele. A substituição
retira um membro do grupo proporcionalmente mais abastecido, considerando
também a onda sorteada. Empates seguem uma ordem estável.

Por exemplo: faltam seis rápidos, mas já existem seis rápidos vivos. A meta
tem fornecimento suficiente; essa situação não causa reposição adicional.
Eles ainda precisam ser derrotados para liberar a passagem. Se faltam seis e
não existe nenhum vivo, uma onda sorteada só com comuns/tanks pode receber um
rápido no lugar de um deles.

A onda conserva seu tamanho. A prioridade respeita **16 rápidos vivos** e
**até dois rápidos por onda normal**. Quando o limite impede inserir um rápido,
outro grupo faltante pode ser atendido. Ondas já adequadas conservam seus tipos.
O restante da composição continua usando a variação sorteada para a sala.

A prioridade só funciona nas ondas normais de uma sala de combate da campanha,
antes da liberação da passagem. Os bandos periódicos continuam homogêneos,
com a mesma quantidade, ordem e pausa de geração. Depois das metas, a geração
normal continua pela regra habitual, sujeita à Fúria existente.

Os três objetivos **40 comuns + 30 rápidos + 8 tanks** do Estige permanecem
independentes. Não há limite total de inimigos por sala. Abates, XP, Almas e
Óbolos continuam sendo concedidos pelos eventos reais de combate; calcular uma
onda não concede ganhos nem conclui metas.

## Integração e compatibilidade

`GoalSupply` é uma transformação pura, sem sorteio ou contadores próprios.
`RunSession.balanceWave` limita sua aplicação aos pontos válidos. `GameScreen`
conta somente inimigos hostis vivos; arqueiros e morcegos contribuem para comuns.
Mini-bosses e aliados não fornecem membros de uma meta.

Não há campo novo de save, mudança no JSON da região ou no fingerprint de
conteúdo. Checkpoints existentes continuam usando os mesmos dados de abates,
metas e variações. Ao retomar, os inimigos da sala são recriados pelo contrato
existente; não são serializados por esta regra. O cálculo não consulta o RNG
de dádivas, missão, material ou encontros. Como o tipo efetivo da onda pode
mudar, a elegibilidade de arqueiros e o consumo posterior do RNG das próprias
ondas também podem mudar.

## Comparação e verificação

`core:balanceBaseline` exporta `build/balance-baseline/hordes.csv` com a política
atual e `horde-comparison.csv` com a política anterior/atual, usando as mesmas
1.000 sementes para cada combinação de sala/variação. As hordas, relógios,
metas e recompensas base são iguais nos dois lados.

O cenário continua presumindo abates instantâneos: não simula dano, habilidade,
obstáculos, acúmulo de inimigos vivos ou coleta de XP. A comparação mede o
gargalo de fornecimento e o excedente potencial, não a taxa de vitória.

Resultados de 19/11/2026, 1.000 pares por sala/variação. Tempo em segundos;
XP representa a média do potencial base fornecido, antes dos multiplicadores
da tentativa. A versão anterior é a política do lote de hordas, sem prioridade.

| Sala | Variação | Mediana antes → agora | p90 antes → agora | XP média antes → agora |
| --- | --- | ---: | ---: | ---: |
| Estige | Hordas mistas | 142,08 → 94,17 | 166,72 → 96,66 | 391,37 → 184,85 |
| Estige | Caçada veloz | 105,18 → 94,17 | 128,40 → 96,66 | 245,47 → 185,57 |
| Estige | Marcha pesada | 166,72 → 94,17 | 183,15 → 97,91 | 595,99 → 193,68 |
| Cinzas | Hordas mistas | 70,98 → 48,47 | 95,07 → 49,95 | 218,38 → 116,20 |
| Cinzas | Caçada veloz | 49,95 → 47,00 | 61,40 → 48,47 | 135,57 → 114,96 |
| Cinzas | Marcha pesada | 90,22 → 49,95 | 110,08 → 51,40 | 336,49 → 126,77 |
| Sombras | Hordas mistas | 60,42 → 26,20 | 68,10 → 27,90 | 407,28 → 175,47 |
| Sombras | Caçada veloz | 30,42 → 26,20 | 48,63 → 27,90 | 243,99 → 181,64 |
| Sombras | Marcha pesada | 70,13 → 27,90 | 90,64 → 30,42 | 659,61 → 219,64 |

No Estige/Hordas mistas, o excedente médio cai de 100,65 para 8,61 inimigos.
O piso mediano fica semelhante ao anterior à redução dos rápidos, mas sem
restaurar o antigo limite de 24 vivos. Com metas iguais e abates instantâneos,
as variações ficam mais próximas em duração; continuam existindo diferenças
de composição entre ondas e de pressão sobre um jogador real.

**547 testes de lógica passaram, sem falhas, erros ou testes ignorados**:
base 534, oito testes do modelo, três da sessão/retomada e dois de comparação.
**Integração OpenGL e execução nativa do pacote Windows aprovadas.**
`HordeSmoke.verifyGoalSupply` exercita a geração real da tela com uma fonte
que só sorteia comuns: verifica reposição do grupo faltante, limite de 16,
abastecimento por vivos, liberação apenas por abates e continuidade da geração.
O log registra `GOAL_SUPPLY_SMOKE_OK` junto a `HORDE_SMOKE_OK` e `DEMO_SMOKE_OK`.

O ZIP `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip` foi atualizado.
`tools/verify_windows_package.ps1` retornou `WINDOWS_PACKAGE_OK`, usando Java
incluído, áudio OpenAL nativo silenciado e progresso em memória. Os três modos
de exibição, relatórios e checkpoints também passaram nos diagnósticos nativos.
O JAR e o LEIA-ME dentro do ZIP têm os mesmos hashes dos arquivos finais.
Essas verificações não alteram os saves reais nem homologam outros computadores.

Registros locais: `build/goal-supply-core-validation.log`,
`build/goal-supply-gl-package-validation.log` e
`build/goal-supply-native-validation.log`. Reprodução:

```powershell
.\gradlew.bat :core:test :core:balanceBaseline
.\gradlew.bat :lwjgl3:smokeTest :lwjgl3:packageWinX64
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\verify_windows_package.ps1
```

A redução da XP excedente pode diminuir as escolhas de dádivas obtidas antes
do Guardião em relação ao lote anterior. O fornecimento prioritário também
pode antecipar rápidos dentro do limite de 16. Ambos os efeitos precisam de
playtests; o cenário ideal não homologa a dificuldade ou a economia.

## Próximo incremento

Revisar em partidas a proeminência dos rápidos, a espera pela última meta e a
XP coletada. Usar as três dificuldades e personagens novos/evoluídos, anotando
variação, altar e arma ao exportar os relatórios.

O próximo lote de variedade pode acrescentar **presságios de sala**: efeitos
sorteados uma vez por tentativa, revelados nos cartões de rota, com uma
recompensa de conclusão clara. Começar alterando a composição/ordem das hordas
nas salas opcionais existentes, sem ampliar simultaneamente vida, dano e
quantidade nem acrescentar salas à travessia. A proposta não estava ativa no
lote de fornecimento; o [incremento seguinte](MARCO_7_PRESSAGIOS_E_ROTAS.md)
implementa esses eventos e registra seus valores e verificação.

Depois seguem o protótipo de cutscene por gatilhos/eventos e a expansão da
Centelha/Ascensão, conforme o roteiro. A abertura atual é preservada.

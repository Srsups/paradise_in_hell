# M7 — travessia integrada e colisão em quinas

Incremento iniciado em **28/11/2026**, após o diagnóstico local.
[Marcos e resultados efetivos](RETOMADA_TRAVESSIA_SUBMUNDO.md).

## Correção do movimento

Ao caminhar em diagonal para a quina de uma estrutura, o jogador podia ter
os dois eixos aprovados isoladamente e terminar dentro do obstáculo ao
combiná-los. A colisão vertical era consultada usando a posição horizontal
anterior, mesmo quando o deslocamento horizontal seria permitido.

Jogador agora aplica o eixo X antes de consultar Y. O eixo livre continua
andando e o personagem desliza pela estrutura até conseguir seguir na outra
direção. A correção mantém a área física atual, a velocidade, a normalização
diagonal, o custo/distância do dash e a lógica de ataque.

PlayerMovementSmoke usa ator/arte/controles reais com obstáculos colocados
explicitamente. A fixture demonstra a geometria da falha: os dois movimentos
isolados são livres, mas o destino combinado estaria sólido. Verifica as
quatro diagonais, caminhada/dash, atualizações sucessivas para sair da quina,
bloqueio cardinal e deslizamento pela parede. Não foi preciso reverter o
código nem executar o pacote anterior para demonstrar esse caso.

## Sequência completa de campanha

O ensaio anterior de checkpoints cobre etapas isoladas. O desfecho anterior
inicia diretamente numa sessão do chefe sem a primeira transação persistida
da campanha. CampaignJourneySmoke conecta essas partes numa tentativa com
identidade e sequência reais, pela API de Main e pelas telas de navegação.

A verificação percorre as três possibilidades do JSON atual do Submundo:
direto ao Guardião, Caminho das Cinzas e Pátio das Sombras. Inclui personagem
criado, bônus permanente, recompensas, gravação/recarga JSON, encontro do
Guardião, vitória/desfecho ou morte, liquidação, refúgio e próxima tentativa.
Os cenários verificam crédito uma única vez e reinício das dádivas temporárias,
conservando as melhorias permanentes.

Os stores guardam JSON em memória; reabrir recria Main e os serviços sem tocar
os arquivos do jogador. O cenário controla encontros e prepara os abates e
a derrota do chefe artificialmente. Esses atalhos serão registrados nos
artefatos do ensaio em `build/campaign-journey/`.

O ensaio verifica continuidade e persistência. Não mede dificuldade das armas,
tempo de travessia, pressão dos rápidos/hordas, diversão ou habilidade humana.
O autor confirmou que ainda não testou esta versão. O aceite de M6/M7 e a
rodada de balanceamento continuam dependendo de partidas completas.

## Reproduzir verificações

```powershell
.\gradlew.bat :lwjgl3:playerMovementSmoke
.\gradlew.bat :lwjgl3:campaignJourneySmoke
```

Executar sequencialmente. O conjunto `:lwjgl3:smokeTest` inclui ambos.
O verificador Windows exige `PACKAGED_PLAYER_MOVEMENT_SMOKE_OK`, que exercita
um update diagonal contra uma quina usando o ator empacotado e input isolado.
Resultados de cada execução e o hash do pacote final ficam no registro de
retomada; não considerar uma etapa aprovada antes desses resultados.

**Validação concluída:** 698 testes de lógica, zero falhas/erros/ignorados;
smokes isolados e OpenGL completo aprovados, incluindo as quatro jornadas.
Os três diagnósticos do pacote Windows passaram, com Jogador/JAR/instruções
atuais conferidos por hash. Nenhum ajuste de balanceamento foi aplicado.

## Rodada humana seguinte

Usar os personagens disponíveis em uma travessia direta e nas duas rotas
opcionais, retomando em um ponto seguro. Observar movimento perto de estruturas,
clareza das recompensas, proteção das escolhas e retorno ao combate após a
fala do Guardião. Continuar avaliando rápidos/hordas, chefe e economia pela
[matriz do roteiro](ROTEIRO_DE_MELHORIAS.md#rodada-de-partidas-com-contexto).

Exportar o relatório da tentativa (R → E) para registrar o contexto. Para
problemas técnicos, seguir o [diagnóstico local](MARCO_7_DIAGNOSTICO_LOCAL.md).
Uma hipótese de ajuste precisa do cenário observado, das condições iniciais
e do efeito esperado para a próxima rodada.

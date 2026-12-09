# Retomada — travessia integrada do Submundo

Incremento iniciado em **28/11/2026**, após o
[diagnóstico local](RETOMADA_DIAGNOSTICO_LOCAL.md): 698 testes, OpenGL e pacote
Windows aprovados. Preservar todas as alterações anteriores não commitadas;
não usar reset, checkout, clean ou commits.

## Objetivo

Verificar a sequência completa de uma tentativa persistida, conectando os
trechos já testados separadamente: criar personagem, iniciar campanha,
Estige, rotas/recompensas, salvar/sair/reabrir, encontro do Guardião, vitória,
Centelha, liquidação, retorno e nova tentativa. Corrigir falhas reproduzíveis
encontradas nessa revisão. O autor confirmou que ainda não testou esta versão;
balanceamento e aceite humano continuam pendentes.

## Marcos

| Marco | Entrega | Estado |
| --- | --- | --- |
| T0 | Auditar fluxo, cobertura e problemas reproduzíveis | Concluído |
| T1 | Ensaio integrado com JSON em memória e três rotas | Concluído |
| T2 | Corrigir colisão diagonal em quinas e verificar regressão | Concluído |
| T3 | Verificar lógica, OpenGL e integração das correções | Concluído |
| T4 | Documentar resultados e validar novo pacote Windows | Concluído |

## Achados e escopo

- CheckpointSmoke cobre os pontos seguros e a liquidação de morte, mas o
  ensaio anterior do desfecho inicia diretamente numa sessão do chefe sem a
  primeira transação da campanha. A nova verificação conectará o fluxo real
  de Main.startCampaign (sequência 1) até resultado/refúgio e sequência 2.
- Os testes de campanha usarão definições JSON reais, stores JSON em memória,
  entradas de navegação e telas reais. Abates e derrota do chefe serão
  preparados artificialmente, de forma explícita. Isso verifica integração,
  não habilidade, equilíbrio, tempo de partida ou diversão.
- Jogador.update calcula colisões X/Y antes de aplicar qualquer eixo. Ambos
  os testes podem passar isoladamente e o destino diagonal terminar dentro
  da quina de uma estrutura. Aplicar X antes de consultar Y resolve esse caso
  mantendo velocidade, dash, ataques e a área física já usada.
- Nenhuma região, arte, dano, meta, probabilidade ou economia será ampliada
  por hipótese. O ensaio usa progresso temporário, sem tocar saves reais.

## Divisão e retomada

- Root: ligação em DemoSmokeTest/Gradle, smoke nativo, documentos e validação.
- journey_audit: novo CampaignJourneySmoke.java, três rotas completas.
- combat_acceptance_audit: correção mínima em Jogador e PlayerMovementSmoke.
- save_acceptance_audit: revisão de persistência/crédito uma única vez.
- Nenhum agente executa Gradle; o root centraliza os comandos, sequencialmente.

Código de movimento e dois smokes preparados. A revisão de persistência não
encontrou defeito no pipeline de recibos/crédito, mas identificou dois pontos
do novo teste que precisavam respeitar os 0,4 s de entrada do resultado; o
helper foi ajustado para 0,51 s, sem reduzir a proteção do jogo. A exportação
também exige pasta confirmada, além de erro vazio. A revisão das asserções de
saldo, recibos, contexto, raridade, histórico e sequência foi concluída.

`core:test` e desktop compilado aprovados: 698 testes, zero falhas/erros/ignorados,
em `build/journey-core-validation.log`. Os smokes compilaram e passaram na
primeira execução isolada: `PLAYER_MOVEMENT_SMOKE_OK`/`PLAYER_MOVEMENT_ONLY_OK`
e `CAMPAIGN_JOURNEY_SMOKE_OK`/`CAMPAIGN_JOURNEY_ONLY_OK`, em
`build/journey-quick-validation.log`.

As quatro jornadas chegaram à sequência 2, com uma única liquidação e os outros
sete slots intactos. Rotas/casos: Caçador/Média/direta/vitória;
Guerreiro/Difícil/Cinzas/forja/vitória; Feiticeira/Fácil/Sombras/vitória;
Sacerdote/Média/Sombras/forja/morte. Arma Rara foi preservada nos dois casos de
forja, inclusive após morte/recarga. Dados e limites em
`build/campaign-journey/journeys.csv` e `build/campaign-journey/README.md`.

## Resultados e próxima ação

O conjunto OpenGL completo passou com `DEMO_SMOKE_OK`,
`PLAYER_MOVEMENT_SMOKE_OK` e `CAMPAIGN_JOURNEY_SMOKE_OK` em
`build/journey-full-gl-validation.log`. Não foi necessário alterar produção
para os cenários de persistência. A correção de gameplay limita-se à ordem da
consulta/aplicação dos eixos do jogador.

**Incremento concluído.** O ZIP passou nos três diagnósticos do verificador
Windows, com Java incluído, PATH sem Java externo e progresso em memória.
`WINDOWS_PACKAGE_OK` exige também `PACKAGED_PLAYER_MOVEMENT_SMOKE_OK`.
Áudio usa OpenAL nativo com dispositivo nulo; modos de vídeo são restaurados.

JAR, LEIA-ME, Jogador.class e classes de integração/diagnóstico dentro do JAR
coincidem com o build atual por SHA-256. Conferência em
`build/verify-journey-content.ps1` (ExecutionPolicy Bypass apenas no processo
da conferência, sem alteração da política do sistema).

Pacote atual: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.461.736 bytes**, SHA-256:
`ac00fadc0d1a79fa0cb86187f923951dab4bd851d512e701f3cacd4def7ded7b`.

Não há implementação pendente deste lote. Próxima ação: partidas completas
do autor nas rotas atuais, observando movimento em estruturas, rápidos/hordas,
tempo até as metas, Guardião, economia e leitura das escolhas/cenas. Exportar
relatórios para comparar contextos equivalentes e diagnóstico técnico quando
houver falha. Os cenários artificiais não encerram o aceite humano nem medem
equilíbrio, duração ou requisitos de hardware. Não houve expansão de região
ou alteração de dano, vida, probabilidades, metas ou recompensas.

Logs aprovados: `build/journey-core-validation.log`,
`build/journey-quick-validation.log`, `build/journey-full-gl-validation.log`,
`build/journey-package-validation.log`, `build/journey-native-validation.log`
e `build/journey-package-hashes.log`. Artefatos de cenário, se produzidos,
ficarão em `build/campaign-journey/`.

Pacote da entrega anterior: 62.459.827 bytes; SHA-256
`5dc6dd246712e8b7a835888d136b2b9906fd163ea04bc36fcfb598c2e4085bd7`.

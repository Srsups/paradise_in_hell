# Retomada — contexto inicial para os playtests

Incremento iniciado em **21/11/2026**, após galeria, entrada automática e
retratos do Guardião. Base anterior: **611 testes**, OpenGL e Windows aprovados;
[registro anterior](RETOMADA_NARRATIVA_E_PREVIAS.md). Preservar todas as
alterações não commitadas existentes, sem reset/checkout/clean.

## Objetivo e limites

Guardar automaticamente o contexto inicial das partidas reais: data UTC,
revisão do balanceamento, seis níveis do altar e raridade inicial da arma.
Preservar o contexto nos checkpoints e nos relatórios/exportações. Separar
personagens novos/evoluídos e revisões na análise dos playtests do Submundo.
Relatórios antigos continuam desconhecidos; não reconstruir seu contexto a
partir do personagem atual. Nenhuma mudança de valores de combate ou economia.

## Marcos

| Marco | Entrega | Estado |
| --- | --- | --- |
| P0 | Auditar a lacuna e definir contratos | Concluído |
| P1 | Modelo imutável, captura inicial e persistência compatível | Concluído |
| P2 | Página do relatório, exportações e comparação no baseline | Concluído |
| P3 | Testes de lógica, inspeção gráfica e documentos | Concluído |
| P4 | ZIP Windows, diagnóstico nativo e hashes | Concluído |

## Contratos para continuar

- `RunContext(startedAtUtc, balanceRevision, initialBonuses, initialRarity)`
  usa data ISO UTC e `PermanentBonuses` imutável. Revisão inicial declarada:
  `submundo-2026-11-21-r1`. Alterações futuras das regras exigem nova revisão.
- `RunSession.context()` e `RunReport.context()` podem ser null (desconhecido).
  Todos os construtores anteriores de RunReport são preservados com null.
- Campanha captura após ProfileService.prepareRun aplicar a raridade, antes do
  primeiro checkpoint/combate. Demo captura bases próprias; newAttempt captura
  depois de herdar a raridade. Sessão restaurada nunca recaptura, mesmo legada.
- Não capturar o estado de uma sessão já em andamento como se fosse inicial.
  Uma forja dentro da run só muda a raridade final.
- Checkpoint/relatório recebem campo opcional `context`. Se ausente, manter
  null também ao preparar/retomar/regravar. Se presente inválido, rejeitar.
- Relatório recebe página final CONTEXTO INICIAL DA TENTATIVA; índices anteriores
  e HUD permanecem. Campos não registrados aparecem como desconhecidos.
- attempts.csv preenche `initial_permanent_bonuses` e `balance_revision` já
  reservados; acrescenta `started_at_utc`, `weapon_rarity_initial` e seis colunas
  `initial_*_rank`. CSV legado continua vazio nesses campos.
- Baseline agrupa por profissão/dificuldade/revisão/altar/raridade inicial;
  datas são intervalo, não chave. Grupos legados não viram personagens novos.
- Nenhuma publicação/envio/telemetria. Exportar continua sendo uma ação local,
  manual e sem alterar saldo, liquidação, histórico ou saves.

## Estado atual e próxima ação

**Incremento concluído.** A compilação core/desktop passou; **631
testes de lógica passaram, sem falhas, erros ou ignorados**. O teste isolado
`:lwjgl3:contextReportSmoke` passou com `CONTEXT_REPORT_SMOKE_OK` e
`CONTEXT_REPORT_ONLY_OK`. Foram inspecionadas as quatro capturas em 800×600:
personagem evoluído, dado legado, forja durante a run e demo.

A integração completa passou com `CONTEXT_REPORT_SMOKE_OK` e `DEMO_SMOKE_OK`;
o ZIP foi gerado. O diagnóstico nativo passou com `WINDOWS_PACKAGE_OK`, exigindo
`PACKAGED_RUN_CONTEXT_SMOKE_OK`. JAR e LEIA-ME coincidem com suas fontes;
RunContext.class dentro do JAR coincide com a classe compilada.

Pacote final: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.418.901 bytes**, SHA-256:
`079b25cc465c77f258d58bccdf915b0777e1f6545b76b4a9866abea12214bd52`.

O modelo tem 14 testes novos, o agrupamento tem cinco e o CSV tem um adicional.
A auditoria encontrou uma borda de datas: Instant.MAX/MIN não podem ser
representados pelo formatador UTC da interface. O modelo agora valida a
conversão e rejeita esses dados antes de abrir a página; regressão incluída.

Não há implementação técnica pendente neste lote. Próxima ação: executar a
rodada de partidas descrita em ROTEIRO_DE_MELHORIAS, exportando os relatórios
novos para orientar mudanças reais no balanceamento. A revisão humana do
Submundo/M6/M7 e a homologação em outros monitores/hardware permanecem abertas.

## Logs das verificações aprovadas

- `build/run-context-core-validation.log`
- `build/run-context-gl-validation.log`
- `build/run-context-final-validation.log`
- `build/run-context-native-validation.log`
- `build/run-context-package-hashes.log`

Comandos executados, para reproduzir somente após novas alterações:

```powershell
.\gradlew.bat :core:test --console=plain *> build\run-context-core-validation.log
.\gradlew.bat :lwjgl3:contextReportSmoke --console=plain *> build\run-context-gl-validation.log
.\gradlew.bat :lwjgl3:smokeTest :lwjgl3:packageWinX64 --console=plain *> build\run-context-final-validation.log
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\verify_windows_package.ps1 *> build\run-context-native-validation.log
```

Não executar Gradle simultaneamente no mesmo diretório. O ZIP acima já contém
este incremento. Mudanças futuras de código/assets/instruções exigem nova
geração e verificação antes de disponibilizar outro pacote.

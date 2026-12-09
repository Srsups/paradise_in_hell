# Retomada — diagnóstico local e falhas Java

Incremento iniciado em **28/11/2026**, após a conclusão da
[estabilidade e XP](RETOMADA_ESTABILIDADE_E_XP.md): 641 testes, OpenGL, ensaio
sustentado e pacote Windows aprovados. Preservar todas as alterações anteriores
não commitadas. Não executar reset, checkout, clean ou commits neste trabalho.

## Objetivo

Disponibilizar diagnóstico técnico pelo menu, com exportação manual local,
e registrar falhas Java sem esconder a exceção original. Ajudar a investigar
partidas sem alterar balanceamento, saves, recompensas ou relógios do jogo.

## Marcos

| Marco | Entrega | Estado |
| --- | --- | --- |
| D0 | Definir limites, privacidade e contratos | Concluído |
| D1 | Coletor circular, exportação e registro de falhas com testes | Concluído |
| D2 | Tela do menu, integração desktop e smoke gráfico | Concluído |
| D3 | Revisão, documentação e verificações de lógica/OpenGL | Concluído |
| D4 | Pacote Windows, diagnóstico nativo e conferência do conteúdo | Concluído |

## Contratos para retomada

- `FrameDiagnostics`: até 512 quadros recentes, 60 amostras de heap Java a
  cada cinco segundos, contadores totais da sessão. Sem alocação por observação.
  Intervalo entre inícios de quadros e duração CPU do render são medidas distintas.
  O relógio é monotônico (`nanoTime`, inclusive valores negativos válidos).
- `Main.render` observa quadros concluídos; suspensões, transições de vídeo e
  a própria tela de diagnóstico reiniciam o intervalo para evitar falsos picos.
  A coleta não muda o delta, o RNG nem o avanço da simulação.
- `DiagnosticService` usa `DiagnosticStore`; testes e smokes injetam memória.
  `FileDiagnosticStore` cria um diretório único com JSON, dois CSVs e README.
  Contexto técnico tem lista explícita de campos permitidos, sem perfis,
  identidade do jogador, moedas, caminhos pessoais ou variáveis de ambiente.
- `DiagnosticsScreen` abre por D/botão no menu. Exportar por E/botão e voltar
  por Esc. Entrada protegida contra tecla/clique mantidos. Sem novo HUD fixo.
- `CrashLog`: melhor esforço, falhas Java, até 64 KiB por arquivo,
  `last-crash.log` e `previous-crash.log`, com handler anterior preservado.
  Não esconder a falha original. Smokes usam memória e não geram falhas reais.
- Pasta de produção: `diagnostics` ao lado de `profile.json`. Nenhum envio
  automático; falhas nativas da JVM/GPU não têm captura garantida.

## Responsabilidade dos arquivos

- Root: `Main`, `MenuScreen`, launcher desktop, verificador do pacote e docs.
- diagnostic_model: FrameDiagnostics/DiagnosticReport/DiagnosticService/
  DiagnosticStore/FileDiagnosticStore e seus testes.
- crash_logs: CrashLog e seus testes.
- diagnostics_ui: DiagnosticsScreen, DiagnosticsSmoke, ligação no DemoSmokeTest
  e tarefa Gradle isolada. Nenhum Gradle simultâneo entre agentes.

## Próxima ação

Modelo (31 testes novos), CrashLog (22 testes novos), tela e integrações
implementados. Primeira execução: 694 testes, uma falha no teste que isolava
o limite de nós das exceções. As pilhas JUnit podiam atingir 64 KiB antes de
chegar ao limite de nós. Fixture corrigida removendo suas pilhas; produção
inalterada. Log preservado em `build/diagnostics-core-first-attempt.log`.

A revisão também identificou trocas de vídeo síncronas que escapavam da
observação de `busy`. A revisão de transições apply/restore foi implementada:
exclui esse frame e reinicia o intervalo seguinte, inclusive quando a transição
ocorre entre renders. Quatro testes novos cobrem a marcação e o smoke inclui
a aplicação síncrona e o rollback entre frames.

`core:test` aprovado: **698 testes, zero falhas/erros/ignorados**. Desktop e
testes gráficos compilados. Resultado em `build/diagnostics-core-validation.log`;
contagens em `build/diagnostics-test-totals.json`.

Smoke isolado aprovado (`DIAGNOSTICS_SMOKE_OK`, `DIAGNOSTICS_ONLY_OK`), incluindo
transições de vídeo síncronas/entre frames e exportação com falha/retry. Capturas
em `build/smoke/m8-diagnostics-*.png`, nas resoluções 960×540 e 800×600; leitura
e recorte dos caminhos longos revisados visualmente.

OpenGL completo aprovado com `DEMO_SMOKE_OK` e `DIAGNOSTICS_SMOKE_OK` em
`build/diagnostics-full-gl-validation.log`. Menu com cinco botões e as duas
páginas técnicas revisados nas capturas. Nenhuma mudança de regras do jogo.

**Incremento concluído.** O pacote Windows passou nos três diagnósticos nativos
com Java incluído, PATH sem Java, diretório externo e progresso em memória:
`WINDOWS_PACKAGE_OK`. O verificador exige também `PACKAGED_DIAGNOSTICS_SMOKE_OK`
e `PACKAGED_CRASH_LOG_SMOKE_OK`; o segundo exercita formatação em memória,
sem provocar uma falha real do processo. Handler/IO/falhas do logger são
cobertos pelos testes core. Áudio usa OpenAL nativo com dispositivo nulo.

JAR, LEIA-ME e classes de diagnóstico/integração dentro do JAR coincidem com
o build atual por SHA-256. Script de conferência local:
`build/verify-diagnostics-content.ps1` (PowerShell com ExecutionPolicy Bypass
somente no processo da conferência).

Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.459.827 bytes**, SHA-256:
`5dc6dd246712e8b7a835888d136b2b9906fd163ea04bc36fcfb598c2e4085bd7`.

Próxima ação: playtests completos do Submundo com diagnóstico/exportação
disponíveis. Registrar percepção dos rápidos/hordas, espera pela última meta,
Guardião, economia e apresentação. Usar relatórios com contexto para comparar
condições equivalentes; investigar eventuais falhas com os arquivos técnicos.
Não há implementação pendente neste lote. Revisão humana e outros hardwares
continuam abertos antes de ampliar regiões ou afirmar requisitos mínimos.

Logs aprovados: `build/diagnostics-core-validation.log`,
`build/diagnostics-quick-validation.log`, `build/diagnostics-full-gl-validation.log`,
`build/diagnostics-package-validation.log`, `build/diagnostics-native-validation.log`
e `build/diagnostics-package-hashes.log`.

O aceite humano de M6/M7 e partidas desta versão continuam pendentes. A tela
técnica não comprova equilíbrio, FPS mínimo ou homologação de hardware.

# Retomada — E2: piloto jogável da Centelha

Iniciado em **01/12/2026**, após autorização para a próxima etapa. Esta entrega
cobre a ativação isolada da Centelha. O lote de três dádivas e duas combinações
do roteiro vem depois. Playtests de E1 e E2 seguem em paralelo.

## Recorte e contratos

- A conquista narrativa permanece por personagem após a vitória real do Submundo.
- Piloto disponível em tentativas posteriores da campanha, inclusive em saves
  já premiados; demo de cinco minutos e personagens sem conquista continuam sem habilidade.
- Barra de espaço é o padrão proposto, remapeável; Q continua troca de ferramenta.
- Recarga inicial de 12 s, alcance de 100 unidades e cone de 110 graus na mira do mouse.
- Rompe proteções temporárias de Carrasco/Guardião, sem dano direto, proc ou bônus universal.
- Proteções só habilitadas nas tentativas com a Centelha; têm vulnerabilidade
  natural e reduzem dano sem imunidade. Guardião no ar continua intocável.
- Tentativas sem alvo válido não gastam recarga. Pausa/foco/cutscene não avançam habilidade.
- Cooldown acompanha salas e checkpoints; efeitos transitórios e inimigos não são salvos.

## Marcos

| Marco | Estado | Próxima conferência |
| --- | --- | --- |
| C0 — contrato e divisão | Concluído | Manter desbloqueio narrativo e primeira travessia |
| C1 — habilidade/proteções | Concluído tecnicamente | Avaliar ciclo, vulnerabilidade e timing em partidas |
| C2 — persistência e controles | Concluído tecnicamente | Migração, versões futuras, recarga e restauração conferidas |
| C3 — combate e apresentação | Concluído tecnicamente | Sprites/HUD em 800×600; corpo do elite permanece à frente da proteção |
| C4 — validação e pacote | Concluído | 771 testes, OpenGL do piloto/completo e Windows aprovados |
| C5 — playtest | Pendente; paralelo | Clareza da proteção, timing da ruptura, alcance e recarga |

## Estado técnico

**771 testes de lógica passaram**, sem falhas, erros ou ignorados. Base anterior:
E1 com 741 testes. A primeira execução parou na compilação da fixture gráfica,
que referenciava um helper privado; corrigida para um gerador local determinístico.
Falha original em `build/e2-quick-first-attempt.log`.

Ensaio específico aprovado com `INSURGENCE_SPARK_SMOKE_OK` e
`INSURGENCE_SPARK_ONLY_OK`, em `build/e2-quick-validation.log`: conquista via
vitória registrada, demo isolada, spawn real do Carrasco, dano reduzido/efetivo,
ruptura sem dano, alcance/cone, remapeamento, recarga com menus/checkpoint,
buffer durante impacto e imunidade aérea. Perfis e preferências em memória.

Capturas `build/smoke/e2-*.png`, incluindo 800×600, foram revisadas. A proteção
foi movida para trás do corpo após a primeira revisão, preservando a silhueta;
as novas capturas foram geradas/revisadas na regressão completa.

**Regressão OpenGL completa e geração do pacote aprovadas**, registradas em
`build/e2-full-validation.log`, com `INSURGENCE_SPARK_SMOKE_OK` e `DEMO_SMOKE_OK`.
O remapeamento antigo de Espaço como ataque na fixture de HUD foi preservado
movendo sua Centelha para F4; os controles de produção mantêm o padrão/migração.

**Execução nativa Windows aprovada**, com `WINDOWS_PACKAGE_OK` em
`build/e2-native-validation.log`: três diagnósticos com Java incluído, PATH sem
Java externo, progresso em memória, áudio OpenAL em dispositivo nulo e modos de
exibição. Não equivale a audição humana ou homologação de outra máquina.

Conteúdo do ZIP conferido por SHA-256 em `build/e2-package-content.json`:
42 classes de modelos/controles/persistência/telas, diálogo do desfecho e
instruções coincidem com o build atual.

Pacote atual: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`,
**62.503.760 bytes**, SHA-256:
`2e4d87cd163e278482fded5a8f6a119ff765ef2022859d61f7961137b77d886d`.

**Piloto de ativação de E2 concluído tecnicamente.** Não há implementação
pendente neste recorte. C5 continua aberto em paralelo: alcance/ângulo, indicação
da proteção, momento de romper/esperar, duração da abertura e ritmo da recarga.
O intervalo entre oportunidades válidas também depende do ciclo da proteção,
não apenas dos 12 s de recarga. Próximo lote: três dádivas de comportamento e
duas combinações explícitas, em incrementos pequenos; não começar outra região
nem encerrar E2 inteiro com base neste piloto.

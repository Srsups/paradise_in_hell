# Análise do feedback — novembro de 2026

Registro de **30/11/2026**, baseado no arquivo fornecido pelo autor:
`C:\Users\Usuario\Downloads\Paradise in Hell plano para lançar como indie de sucesso.md`.

O arquivo é uma avaliação externa e fonte de propostas. Suas recomendações não
equivalem a funcionalidades implementadas nem a decisões confirmadas pelo autor.
Esta análise também não comprova que o jogo seja divertido ou tenha viabilidade
comercial. Não há garantia de sucesso de lançamento.

## Direção adotada no planejamento

O ponto mais útil do feedback é priorizar o combate, a identidade da Centelha e
as decisões de build sobre novos sistemas de suporte. A infraestrutura atual
permite iterar sem reconstruir controles, preferências, checkpoints ou relatórios.

Os **playtests acontecem em paralelo ao desenvolvimento**, conforme pedido do
autor. Cada lote deve gerar uma versão jogável e perguntas específicas; os
resultados alimentam a triagem e podem mudar a prioridade dos ajustes seguintes.
Não é necessário aguardar toda uma matriz de partidas para desenvolver o próximo
lote. Falhas graves de integridade, controle ou leitura exigem correção antes de
ampliar a exposição da versão afetada.

A ordem de execução está centralizada na
[sequência atual de desenvolvimento](ROTEIRO_DE_MELHORIAS.md#sequência-atual-de-desenvolvimento).
Este registro explica os motivos da revisão, sem duplicar o planejamento dos marcos.

## Correções factuais

- Existem **nove profissões**, não dez, em
  [Profession.java](../core/src/main/java/br/com/srsups/paradiseinhell/Profession.java).
  O Fazendeiro alterna duas ferramentas; isso não representa duas profissões.
- A demo temporizada dura **cinco minutos**, conforme `DURATION_SECONDS = 300`
  em [RunProgress.java](../core/src/main/java/br/com/srsups/paradiseinhell/RunProgress.java).
  A duração da travessia da campanha depende da rota, da build e de quem joga;
  os dez minutos citados no feedback não são um limite técnico desse modo.
- Estige, Cinzas e Sombras são salas/rotas do Submundo atual. Não representam
  três regiões completas da campanha. Ascensão e Olimpo continuam como expansão.
- A Centelha já existe como conquista narrativa permanente, mas seu efeito
  jogável ainda precisa ser desenvolvido. Texto e indicador de obtenção não são
  uma habilidade de combate.

## O que existe e onde há oportunidade

| Tema | Base presente no projeto | Oportunidade a validar |
| --- | --- | --- |
| Centelha | Conquista e desfecho em [UnderworldStory](../core/src/main/java/br/com/srsups/paradiseinhell/UnderworldStory.java) e progresso do personagem | Um uso reconhecível em combate, preservando a primeira obtenção narrativa |
| Dádivas | 22 opções em [Upgrade](../core/src/main/java/br/com/srsups/paradiseinhell/Upgrade.java), com raridade e efeitos condicionais | Acrescentar mudanças de comportamento e escolhas de build, além dos atributos |
| Sinergias | Convergência, raio contra alvos com status e reforço de empurrão por aura em [CombatEffects](../core/src/main/java/br/com/srsups/paradiseinhell/CombatEffects.java) | Tornar combinações legíveis e ampliar efeitos distintos sem duplicar o sistema |
| Inimigos | Comuns, rápidos e tanks; arqueiro e Morcego do Estige com comportamentos próprios | Papéis que alterem posicionamento ou prioridade de alvo, sem elevar apenas a quantidade |
| Guardião | Quatro padrões, duas fases e avisos em [BossEncounter](../core/src/main/java/br/com/srsups/paradiseinhell/BossEncounter.java) | Pressão justa, alteração de arena e revisão do ritmo das janelas de ataque |
| Impacto | Pulsos em [CombatFeedback](../core/src/main/java/br/com/srsups/paradiseinhell/CombatFeedback.java), flash e reação de dano/morte | Hit-stop seletivo, impacto sonoro, partículas e tremor ajustável |
| Dash e XP | Rastros e pulsos em sprites em [FeedbackVisuals](../core/src/main/java/br/com/srsups/paradiseinhell/FeedbackVisuals.java) | Refinar apresentação e hierarquia visual, mantendo o fluxo do movimento |
| Mortes | Animação e desaparecimento com limite de corpos em [DeathVisuals](../core/src/main/java/br/com/srsups/paradiseinhell/DeathVisuals.java) | Melhorar o encerramento dos bandos sem encobrir ameaças |
| Números de dano | Texto flutuante em [DamageNumber](../core/src/main/java/br/com/srsups/paradiseinhell/DamageNumber.java) | Tipagem, contraste e densidade opcionais; priorizar a leitura do combate |
| Escolha de dádivas | Tela inteira, ícones e cores por raridade em [BoonChoiceView](../core/src/main/java/br/com/srsups/paradiseinhell/BoonChoiceView.java) | Animação, som e destaque que preservem a descrição e o bloqueio de cliques acidentais |
| Rotas e eventos | Presságios por sala em [RoomOmen](../core/src/main/java/br/com/srsups/paradiseinhell/RoomOmen.java) | Uma escolha de risco compreensível e recompensa proporcional antes de ampliar a economia |
| Metaprogressão | Altar, forja permanente e profissões desbloqueáveis | Opções laterais de build; evitar depender somente de crescimento de atributos |
| Áudio | Mixer funcional e material sintetizado provisório em [AUDIO_E_FEEDBACK](AUDIO_E_FEEDBACK.md) | Substituição artística gradual, com teste de mixagem e fadiga |

## Ressalvas de implementação

O limite de **96 pulsos** de `CombatFeedback` é uma proteção de custo e leitura,
não uma evidência de deficiência. Não deve ser ampliado sem necessidade observada.
Melhorar qualidade, prioridade e duração pode produzir mais impacto com o mesmo limite.

Hit-stop deve ser curto e seletivo: disparar em cada dano contínuo, projétil ou
abate de uma horda pode paralisar o jogo em sequência. Seus efeitos sobre relógio,
colisão e entrada precisam ser consistentes. Tremor deve poder ser reduzido ou
desativado, mantendo as marcações de perigo estáveis e legíveis.

Não adotar uma pausa a cada cristal de XP. A coleta é frequente demais para
interromper o movimento; concentrar a ênfase em nível, baú e recompensas importantes.
Números extras e partículas não devem contrariar o pedido de HUD essencial.

A ressurreição de inimigos aliados já é identidade do **Necromante**, em
[Necromancy.java](../core/src/main/java/br/com/srsups/paradiseinhell/Necromancy.java).
Transformá-la em dádiva geral sem diferenciação reduziria o valor da profissão.
As novas dádivas precisam complementar o elenco, não apagar seus diferenciais.

Relatos anteriores de Guardião fraco e rápidos predominantes continuam relevantes,
mas são **hipóteses sobre a versão atual até novos testes**, pois houve ajustes
posteriores. Não atribuir aos testes automáticos a validação de diversão ou justiça.
Novos inimigos também devem respeitar as três metas separadas, limites de composição,
acesso ao chefe e o espaço de resposta da profissão mais lenta.

## Arte, publicação e escopo

Coerência de paleta, silhuetas, animação e áudio tem prioridade sobre produzir
mais lotes de arte. Contratar um artista pode ser uma opção de produção e direção
visual; não é um requisito automático por o projeto usar imagens geradas por IA.

O [questionário oficial de conteúdo da Steam](https://partner.steamgames.com/doc/gettingstarted/contentsurvey)
descreve a declaração de conteúdo pré-gerado por IA. A exigência de declaração não
obriga a substituir esse material por arte contratada. Origem, direitos de uso e
declarações precisam ser revisados ao preparar a publicação. Fonte consultada em
**30/11/2026**; conferir novamente antes do envio à plataforma.

**Early Access não foi aprovado pelo autor.** É uma alternativa para discussão,
com valor jogável já disponível e capacidade de manutenção, conforme a
[orientação oficial da Steam](https://partner.steamgames.com/doc/store/earlyaccess),
consultada em **30/11/2026**. Não equivale a lançar uma promessa de campanha futura.
A história completa até Zeus permanece como visão do jogo; qualquer redução da
entrega comercial exige uma decisão explícita de escopo.

Materiais de divulgação e preparação da demo podem avançar em paralelo, usando
combate representativo. Publicar página, contratar serviços ou assumir calendário
comercial são ações separadas do registro deste roteiro. A janela de quatro a
seis semanas sugerida no feedback é uma estimativa externa, não um compromisso.

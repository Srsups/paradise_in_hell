# E4 — Pacto de Caronte e Passo da Travessia

Incremento implementado e tecnicamente verificado em **08/12/2026**. O autor
aprovou o pacto, a recompensa fixa e a contrapartida do novo estilo de dash.
Os 877 testes e as aprovações OpenGL/Windows de E3 são históricos; este lote
possui suas próprias provas abaixo. Playtests acompanham o desenvolvimento.

## Uma oferta antes da rota opcional

Em uma nova tentativa, após concluir o Estige, escolher **Cinzas ou Sombras**
abre a oferta de Caronte antes da entrada. Existe uma oferta por tentativa,
vinculada ao destino anunciado. A rota direta ao Guardião continua disponível
sem esse pacto.

| Escolha | Efeito |
| --- | --- |
| Aceitar | Inimigos causam 25% mais dano somente na sala anunciada; a vida deles permanece a mesma |
| Recusar, inclusive por Esc | Registra a recusa e retorna à seleção de rota, sem abandonar a tentativa ou oferecer novamente |
| Cumprir as três metas e sair vivo | Concede 15 Óbolos extras fixos e libera o Passo da Travessia para esse personagem |
| Morrer ou abandonar antes de receber na saída | O pacto falha; não concede os 15 Óbolos nem o desbloqueio |

A oferta mostra risco, duração de **uma sala** e recompensa antes da decisão.
Há uma espera de 1,5 s e soltura física do ataque para evitar aceitação por um
clique que veio do combate. Recusar abre uma rota com proteção de entrada nova,
impedindo que o mesmo Esc/clique seja reutilizado para abandonar ou escolher.
O retrato de Caronte já existente é reutilizado.

O risco continua enquanto o jogador permanecer nessa sala, inclusive depois de
liberar a passagem. A contagem não exige eliminar todos os inimigos: basta
cumprir as metas independentes e usar a saída vivo. Avançar encerra o modificador
de dano; o Guardião e outras salas seguem suas dificuldades normais.

## Recompensa fixa e desbloqueio pessoal

Os **15 Óbolos são somados depois do multiplicador da dificuldade**. O bônus
continua 15 no Fácil, Médio e Difícil, além da recompensa normal da sala e de seu
presságio. Ele entra nos ganhos da tentativa e é guardado no retorno pelo fluxo
existente. Não há moeda nova, fragmento de forja adicional ou novo preço.

Completar as metas prepara a recompensa, mas não basta para recebê-la:
`READY` só vira `CLAIMED` na saída viva. Consumo do pacto, checkpoint atualizado
e desbloqueio pessoal são confirmados juntos antes de alterar a sessão viva.
Falhar a gravação permite tentar novamente sem crédito ou desbloqueio parcial.
Reabrir a tela ou retomar o save não repete o prêmio. Depois de `CLAIMED`, morrer
no chefe não remove os 15 Óbolos já conquistados nem o desbloqueio.

## Passo da Travessia

O desbloqueio é gratuito e pertence ao **save do personagem** que cumpriu o
pacto. No refúgio, a última página do altar, **Travessia**, permite escolher
o estilo para novas tentativas e voltar ao Normal.

| Estilo | Duração do dash | Recarga |
| --- | --- | --- |
| Normal, padrão | 0,15 s | 1 s |
| Travessia | 0,1875 s, 25% maior | 1,5 s, 50% maior |

A velocidade do dash e o custo de estamina são os mesmos. Travessia alcança
mais distância em cada uso, mas exige esperar mais pelo seguinte. Nenhum estilo
acrescenta invulnerabilidade; a esquiva continua dependendo de sair do perigo.
Não é um atributo com níveis. A profissão fixa, a raridade permanente da forja
e as compras anteriores do altar permanecem.

Selecionar é bloqueado quando há checkpoint ou liquidação pendente. A run usa
o estilo capturado ao começar; retomar não importa uma preferência mais recente
do perfil. A demo temporizada conserva Normal. Outro save não recebe esse
desbloqueio ou a seleção pessoal.

## Estado e compatibilidade

`PactTrial` conserva destino e estado:
`AVAILABLE → OFFERED → ACCEPTED → ACTIVE → READY → CLAIMED`.
Recusar produz `DECLINED`; morrer/abandonar antes de receber produz `FAILED`.
Esses estados não podem reabrir outra oferta na mesma tentativa. A consulta de
recompensa devolve 15 somente para `CLAIMED`; cobrar novamente não cria crédito.

A oferta usa o estágio seguro `ROUTE`. `OFFERED` retomado volta à tela de Caronte;
aceitação e recusa são gravadas antes de liberar a continuação. Não se altera o
JSON ou o fingerprint da região. Os campos do pacto não consomem RNG de dádivas,
recompensas, encontros ou hordas e não interferem no limite regional de material.

O envelope de checkpoint permanece versão **3**, e o perfil versão **2** recebe
campos compatíveis. Checkpoints antigos sem pacto usam `LEGACY`, sem oferta
retroativa. O snapshot de jogador versão **3** guarda o estilo; a versão 2
continua legível e usa Normal. Contexto inicial sem estilo também significa
Normal. O estilo inicial é registrado nos metadados/relatórios, com a coluna nova
acrescentada ao fim do CSV.

Novas tentativas usam **`submundo-2026-12-08-pacto-r1`**. Tentativas retomadas
conservam o contexto inicial e o estilo capturados. Morte limpa o risco temporário
previsto; um desbloqueio já confirmado permanece.

## Verificação e continuidade

**910 testes unitários aprovados, incluindo 33 novos, sem falhas, erros ou
testes ignorados. OpenGL focado (`PactSmoke`) e suíte integrada completa aprovados.**
Cobertura verificada: oferta/recusa/aceitação, destino
fixo, bônus de dano restrito à sala, três metas e saída viva, 15 Óbolos fixos nas
três dificuldades, gravação atômica, repetição sem prêmio duplicado, morte antes
e depois da cobrança, estilos pessoal/Normal/Travessia, bloqueio com checkpoint,
legados, retomada, relatórios, interface em 800×600 e pacote Windows.

Execução nativa aprovada: inicialização **3,31s**, áudio **3,41s** e três modos
de exibição **2,93s**, com runtime incluído e saves em memória, mantendo 20s
de limite por caso. Auditoria byte a byte: **414 classes e 69 recursos**, guia
idêntico e os três placeholders excluídos fora do JAR. As quatro capturas da
oferta, retry de gravação e altar bloqueado/desbloqueado foram inspecionadas.

Pacote: `lwjgl3/build/construo/dist/paradise-in-hell-gdx-winX64.zip`, **63.673.693 bytes**.
SHA-256: `dce0e6f39d83beff824fae71f762e3fdbaf358921f9887109a86c505ab8a7fbb`.
Logs e auditorias: `build/e4-pact-opengl.log`, `-full.log`, `-native.log`,
`-unit-summary.json` e `-package-content.json`.

Os resultados atuais e marcos pertencem a
[RETOMADA_E4_RISCO_E_ESCOLHAS.md](RETOMADA_E4_RISCO_E_ESCOLHAS.md).
Playtests avaliam quando aceitar ou recusar conforme a build e se o alcance
maior compensa a recarga do novo estilo. O próximo incremento é **E5**, com
consolidação visual/sonora e revisão do recorte da demo; não começa neste lote.
Loja intermediária, vários pactos e expansão de regiões permanecem futuros.

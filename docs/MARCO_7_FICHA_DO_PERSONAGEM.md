# M7 — ficha do personagem e recursos

Entrega de **29/11/2026**. Primeira parte do inventário geral previsto: consulta
da build e da progressão. [Marcos e resultados](RETOMADA_FICHA_DO_PERSONAGEM.md).

## Acesso

No refúgio, **TAB** abre a ficha enquanto o personagem caminha. Durante a
tentativa, **TAB** mantém a lista de dádivas; **C** ou **FICHA [C]** alterna
para a ficha. C volta às dádivas. **Setas** mudam página; **TAB / Esc** fecha.
O atalho acompanha a ação remapeável “Ver dádivas / ficha” em F3.

A consulta ocupa a tela e congela atributos, movimento, inimigos, projéteis,
relógios e apresentação do chefe. Fechar consome o quadro e exige liberar
controles mantidos antes de retomá-los. Guia, vídeo e controles permanecem
acima da consulta por F1/F2/F3. A arena não é substituída ou descartada.

## Informações

**Atributos e equipamento:** profissão, ferramenta, raridade e poder da forja;
vida máxima, dano, ataques/s, caminhada normal, armadura, estamina/capacidade/
recuperação, XP recebida, sorte e raio de coleta. Vida/estamina atuais, nível
e condições temporárias complementam a tabela.

| Coluna | Leitura |
| --- | --- |
| Base | Profissão e ferramenta atual Comum, sem altar/dádivas |
| Permanente | Altar e raridade permanente do personagem |
| Atual | Estado da tentativa, incluindo dádivas e efeitos presentes |

No refúgio, a última coluna se chama **Prévia** e mostra a preparação para o
início da próxima tentativa, com vida/estamina iniciais e sem dádivas temporárias.

As duas ferramentas do Fazendeiro têm bases próprias. Dash, defesa, exaustão
e pressão temporária aparecem separados da caminhada normal. Recuperação
normal não promete regeneração durante defesa/dash. Armadura é o atributo
percentual; Amparo e Égide são explicados nas condições. Consultar não reaplica
bônus nem modifica recargas.

**Recursos e progresso:** saldos guardados, ganhos ao retornar e material a
registrar; níveis do altar, tentativas/vitórias/mortes, acessos ao Necromante/
Fazendeiro, Centelha e objetivo da Camponesa. O limite do material por região
considera também o drop que ainda aguarda registro.

Dados desconhecidos usam traço ou “Não disponível”. A demo mostra somente
seus atributos, sem revelar os recursos do personagem selecionado. Saldos e
ganhos de retorno são separados.

## Isolamento

CharacterSheet é um snapshot imutável com listas copiadas. Não retém serviços,
sessão, texturas ou controles. Lê os atributos existentes e cria apenas previews
de PlayerState, sem relógio, RNG ou tentativa fictícia. O contexto inicial dos
relatórios permanece histórico; ele não é apresentado como progressão atual.

Main usa apenas o progresso global já carregado, evitando o caminho de migração
de desbloqueios dos outros saves. Dados pessoais exigem identidade, profissão
e dificuldade correspondentes. Um novo snapshot é capturado ao reabrir a ficha.
CharacterSheetView reutiliza recursos da tela, com fundo opaco e viewport de UI.

Esta entrega não cria equipamento trocável, compra, item coletável ou novo
esquema de save. A definição de outros itens guardáveis permanece em aberto.

## Verificação

Os 12 testes de snapshot cobrem as nove profissões, ambas as ferramentas,
altar/forja/dádivas, condições, dados desconhecidos, demo e identidade.
`:lwjgl3:characterSheetSmoke` verifica OpenGL, navegação, remapeamento, pausa
e isolamento; integra `:lwjgl3:smokeTest`. Capturas: `build/smoke/m8-character-*.png`.

O pacote exige `PACKAGED_CHARACTER_SHEET_SMOKE_OK`, com páginas de campanha/demo
e comparação do progresso em memória. Resultados efetivos e hash do ZIP estão
no registro de retomada. O aceite humano da apresentação e do Submundo segue aberto.

**Validação concluída:** 710 testes de lógica, zero falhas/erros/ignorados;
smoke isolado e conjunto OpenGL completo aprovados. Os três diagnósticos
nativos Windows passaram, com JAR, instruções e classes conferidos por hash.

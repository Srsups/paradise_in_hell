# M7 — diagnóstico local e registro de falhas

Incremento de **28/11/2026**, após a compactação de XP e o ensaio sustentado.
[Estado da validação e retomada](RETOMADA_DIAGNOSTICO_LOCAL.md).

## Uso durante testes

No menu principal, abrir **DIAGNÓSTICO [D]**. Setas esquerda/direita alternam
medições e ambiente. A leitura fica congelada ao abrir, para que permanecer
nessa tela não substitua os dados da sessão. **E / Exportar** grava um pacote
local e mostra sua pasta; **Esc / Voltar** retorna ao menu. As entradas exigem
soltar teclas/clique e uma proteção inicial de 0,2 s.

O coletor acompanha a aplicação desde o primeiro render concluído. Inclui
menus e gameplay pausado; não representa somente tempo em combate. Guarda
até 512 quadros recentes, contadores totais e 60 amostras de heap Java com
intervalo mínimo de cinco segundos. Não mantém entidades, saves ou texturas.
Sua observação usa arrays fixos; cópias e percentis são calculados sob demanda.

- **Intervalo:** tempo entre inícios dos renders, incluindo VSync/espera.
- **Render CPU:** tempo decorrido dentro do render principal, incluindo
  chamadas ao driver; não é a duração da execução na GPU.
- **Heap:** memória Java usada no momento da amostra; não inclui memória
  nativa, VRAM nem toda a RAM do processo.
- Mediana/p95 cobrem a janela recente. O contador de intervalos de pelo menos
  50 ms cobre a sessão inteira, mesmo quando amostras antigas saem da janela.
  Sem amostras significa medição desconhecida, não custo zero.

Suspensão do aplicativo, aplicação de vídeo e a tela de diagnóstico reiniciam
o próximo intervalo. Revisões das tentativas de apply/restore permitem excluir
o frame da troca de vídeo mesmo quando o backend termina sincronamente;
uma troca entre renders também reinicia o intervalo. O tempo monotônico decorrido continua incluindo pausas;
não é o relógio da tentativa. A coleta não altera delta, RNG ou progressão.
O painel global de perda de foco/retomada também fica fora das observações,
reiniciando o intervalo antes de voltar à tela que estava aberta.
Os dados não constituem um benchmark nem comprovam FPS mínimo/hardware suportado.

## Arquivos locais

No Windows, a pasta padrão é `%LOCALAPPDATA%\ParadiseInHell\diagnostics`,
ao lado dos perfis. Cada exportação cria `session-<UUID>` com:

| Arquivo | Conteúdo |
| --- | --- |
| `session.json` | Esquema, contexto técnico permitido, totais e amostras |
| `frames.csv` | Sequência, segundos decorridos, intervalo e duração CPU |
| `heaps.csv` | Segundos decorridos e bytes de heap Java usado |
| `README.txt` | Definições e limites das medições |

A exportação é manual e não envia dados. Seus metadados têm uma lista explícita
de campos: versão/revisão, SO/arquitetura, Java, processadores disponíveis,
limite de heap, GPU/driver/OpenGL e estado da janela/tela atual. Não coleta
identidade do personagem, saves, moedas, histórico, diretórios pessoais ou
variáveis de ambiente. Campos de texto têm tamanho limitado. O ID identifica
a exportação, sem vínculo com o personagem.

O pacote é montado em diretório temporário e publicado completo em destino
único. Falha informa que é possível tentar de novo e conserva as amostras.
A limpeza remove apenas arquivos conhecidos daquela operação. Exportações
anteriores não são sobrescritas nem removidas automaticamente.

## Falhas Java

O launcher instala o registro antes de iniciar a preparação da JVM/OpenGL.
Falhas Java na inicialização/render e exceções não tratadas são registradas
em melhor esforço. A exceção original continua propagada e o handler anterior
é preservado. Uma falha no próprio registro não substitui a falha do jogo.

`last-crash.log` e `previous-crash.log` conservam dois registros com até 64 KiB
cada. O formatador limita causas, exceções suprimidas e frames da pilha, trata
ciclos e evita duplicar a mesma falha ao passar pelo launcher e pelo handler.
Inclui UTC, Java, SO, revisão, thread, mensagens e pilha. Prefixos de home e
LOCALAPPDATA são substituídos no texto; mensagens de exceção ainda precisam
ser revisadas antes de compartilhar. Não há upload automático.

Falhas nativas da JVM/GPU, encerramento forçado, falta de energia e falta de
memória não têm registro garantido. Este arquivo não substitui checkpoint.
Os diagnósticos gráficos e do pacote usam armazenamento em memória; testes
de arquivos usam diretórios temporários e não tocam os dados reais do jogador.

## Procedimento de suporte

1. Anotar o que ocorreu e os passos para repetir, incluindo a tela/sala.
2. Se o jogo continuar aberto, voltar ao menu, abrir D e exportar com E.
3. Se encerrou com erro, procurar `last-crash.log` na pasta de diagnóstico.
4. Revisar os arquivos antes de compartilhar, junto das observações. Informar
   se houve Alt+Tab, troca de modo de vídeo ou retomada de checkpoint.

Continuar os playtests do Submundo por profissão, dificuldade e progressão.
Os relatórios de tentativa permanecem separados deste diagnóstico técnico.
Nenhum atributo, economia, conteúdo de região ou arte muda neste incremento.

## Verificação

Testes de lógica cobrem limites/percentis/relógio, cópias imutáveis, campos
permitidos, exportação completa e retry, rotação/limites UTF-8 de falhas e
preservação do handler. `:lwjgl3:diagnosticsSmoke` verifica a tela real OpenGL,
menu, entrada mantida, retorno, páginas em 800×600, exportação com falha/retry,
limites de coleta e ausência de leitura/migração global ou escrita nos oito saves.
O conjunto gráfico completo inclui esse teste. O pacote Windows exige também
os marcadores de diagnóstico/exportação e formatador de falhas em memória.
Resultados efetivos ficam no [registro de retomada](RETOMADA_DIAGNOSTICO_LOCAL.md).

**Validação concluída:** 698 testes de lógica, zero falhas/erros/ignorados;
smoke isolado e conjunto OpenGL completo aprovados; os três diagnósticos do
pacote Windows passaram. JAR, instruções e classes conferidos por hash.
Capturas em `build/smoke/m8-diagnostics-*.png`. O ensaio sustentado de 600 s
pertence à entrega anterior; não foi repetido neste lote. Este incremento
verifica coleta, telas, arquivos e integração, mantendo o aceite humano aberto.

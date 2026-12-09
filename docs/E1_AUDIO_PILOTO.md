# E1 — amostra sonora de combate

Implementada em **30/11/2026** como parte do primeiro lote de impacto/leitura.
Esta entrega altera sete efeitos próprios; o mixer, os volumes, as prioridades,
os intervalos entre sons, as durações e as duas músicas permanecem iguais.
A audição humana em partidas ainda é necessária. A verificação dos arquivos
não comprova uma mixagem final nem a qualidade artística comercial.

## Amostra implementada

| Efeito | Construção do piloto | Duração preservada |
| --- | --- | --- |
| Arco | Corda dedilhada amortecida, contato curto e passagem de ar | 0,22 s |
| Espada | Ruído filtrado com envelope de corte e ressonância curta da lâmina | 0,25 s |
| Pistola | Transiente seco, corpo grave e cauda curta | 0,14 s |
| Impacto | Contato curto e corpo amortecido, separado do som de disparo | 0,18 s |
| Defesa | Transiente metálico e modos de ressonância não harmônicos | 0,28 s |
| Dash | Passagem de ar com envelope suave, sem apito ascendente | 0,25 s |
| Dano recebido | Contato mais grave e prolongado, sem voz ou alarme melódico | 0,35 s |

Os efeitos de lançamento deixam espaço para o impacto que só toca quando há
dano real. A redução de caudas e componentes agudos sustentados é uma proposta
para reduzir fadiga em cadências altas; esse resultado precisa ser ouvido no jogo.
Não foi incorporado áudio de terceiros nem modificado o conteúdo das músicas.

## Origem e reprodução

Os sete sons são **síntese original por código**, sem gravações, samples,
pacotes ou serviços externos. O gerador usa apenas a biblioteca padrão de Python,
ruído com sementes fixas, filtros, envelopes e ressonâncias amortecidas.
Arquivos PCM16 mono a **22.050 Hz**, compatíveis com os recursos atuais de OpenAL.

Gerar somente a amostra, sem reescrever os demais sons ou as trilhas:

```powershell
python tools/generate_audio.py --pilot
```

Conferir os arquivos existentes, sem alterá-los:

```powershell
python tools/generate_audio.py --verify-pilot
```

O comando sem argumentos continua regenerando o catálogo completo, agora com
os sete efeitos do piloto. Nesta entrega foi executado somente `--pilot`.

## Verificação técnica e limites

A conferência verificou tamanho, formato e duração; amostra inicial/final zero;
ausência de clipping e baixo deslocamento de corrente contínua; e igualdade
exata do PCM com uma nova geração determinística. A regeneração alterou apenas
os sete WAVs selecionados. As músicas e os outros dezessete efeitos ficaram
inalterados.

| Efeito | Pico | RMS do arquivo |
| --- | --- | --- |
| Arco | −5,35 dBFS | −22,33 dBFS |
| Espada | −6,38 dBFS | −21,87 dBFS |
| Pistola | −4,73 dBFS | −21,61 dBFS |
| Impacto | −6,02 dBFS | −22,38 dBFS |
| Defesa | −5,68 dBFS | −24,99 dBFS |
| Dash | −9,12 dBFS | −22,73 dBFS |
| Dano recebido | −5,04 dBFS | −23,38 dBFS |

Esses níveis são medidos antes dos ganhos existentes de cada efeito e dos
volumes do jogador. Não são uma medição de loudness percebida, de alto-falantes
ou da mistura completa com música. Reservar a revisão humana para equilíbrio
entre disparo/impacto, clareza dos avisos do chefe, diferenciação de defesa/dano
e fadiga após vários minutos com pistola ou maldição. Não elevar ganhos globais
antes dessa avaliação.

Próxima ação desta amostra: ouvir no build integrado com E1 e recolher um parecer
sobre os sete sons; estender a direção sonora às demais armas depois desse lote.
O roteiro geral continua em [ROTEIRO_DE_MELHORIAS.md](ROTEIRO_DE_MELHORIAS.md).

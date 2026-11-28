# 06 — Campeonatos

Tipos `TOURNAMENT_RECREATIONAL` (sem posições) e `TOURNAMENT_PRO` (com posições). Ao escolher um
desses tipos no onboarding do grupo, o passo a passo continua direto no assistente do campeonato,
numa contagem única de 7 etapas: nome → tipo → formato → regras (com o tamanho do time) →
jogadores → times → prévia. Depois vem o painel com Jogos · Chave · Classificação.

## 6.1 Montagem (organizador)

```mermaid
%% fonte: TournamentManager.kt (goToSetupStep, drawTeams, startTournament) + TournamentSetup.kt
flowchart TD
    A(["Nome e tipo do grupo<br/>(etapas 1 e 2 de 7)"]) --> B[Formato e calendário<br/>Mata-mata, Pontos corridos ou Grupos + mata-mata<br/>Dia único ou Liga]
    B --> C[Regras<br/>BO1/BO3/BO5, pontos por set, tie-break,<br/>jogadores por time, grupos/classificados,<br/>turno e returno, 3º lugar]
    C --> D[Jogadores<br/>quem participa, novo jogador<br/>ou copiar de outro grupo<br/>toque longo = cabeça de time]
    D --> E[Times<br/>sorteio equilibrado pelo Elo<br/>cabeças de time, depois levantadores<br/>ou prioridades espalhados primeiro]
    E --> E1[Ajuste manual: nome, cabeça de chave,<br/>tirar/adicionar/mover jogador]
    E1 --> F[Prévia<br/>grupos ou chave, nº de jogos]
    F --> G(["Iniciar torneio: gera os jogos<br/>formato e chave ficam travados"])
```

- **Sorteio**: `TournamentEngine.drawBalancedTeams` coloca cada jogador no time com menos
  gente e, no empate, no de menor Elo somado, do mais forte para o mais fraco. Todos os
  participantes entram: quem sobra (menos que um time inteiro) vai para times diferentes, que
  ficam com um a mais. Ex.: 25 jogadores em times de 6 → 4 times, um deles com 7.
- **Cabeças de time** (`GroupConfig.tournamentCaptainIds`, DB v21): toque longo num participante
  marca/desmarca. No máximo um por time, então o limite é o número de times. No sorteio eles
  entram primeiro, um em cada time (se o cabeça for levantador, os outros levantadores vão para
  os times sem levantador). Serve para espalhar quem joga muito, mesmo que o Elo não mostre isso.
- **Cabeças de chave** (seed, na edição do time): definem a ordem da chave — times com seed vêm
  primeiro (1, 2...), depois por Elo médio. O 1 e o 2 só se cruzam na final; nos grupos, a
  serpentina usa essa ordem.
- **Com o campeonato em andamento**, "Times e jogadores" (painel ou toque num jogador na partida)
  permite tirar, colocar e mover jogadores e cadastrar quem chegou atrasado (entra como
  reserva). O histórico e o Elo usam os jogadores do time no fim de cada partida.

## 6.2 Formatos

```mermaid
%% fonte: TournamentEngine.kt (planKnockout, planRoundRobin, assignPools, planGroupStage, knockoutSeedsFromPools)
flowchart TD
    A{"Formato"} -- "Mata-mata" --> K[Chave na potência de 2 seguinte<br/>byes para os melhores cabeças de chave<br/>3º lugar opcional]
    A -- "Pontos corridos" --> R[Todos contra todos (método do círculo)<br/>turno ou turno e returno]
    A -- "Grupos + mata-mata" --> G[Grupos em serpentina pela ordem de seeds<br/>todos contra todos em cada grupo]
    G --> G1{"Fase de grupos terminou?"}
    G1 -- sim --> G2[Os N primeiros de cada grupo vão para a chave:<br/>1º A × 2º B, 1º B × 2º A...]
    G2 --> K
```

**Classificação (FIVB)**: vitória por 2+ sets de diferença = 3 × 0 pontos; por 1 set = 2 × 1;
em set único, vitória = 3. Desempate: pontos, vitórias, sets vencidos ÷ perdidos, pontos feitos ÷
sofridos.

## 6.3 Partida em sets

```mermaid
%% fonte: TournamentManager.kt (startMatch, adjustPoints, closeSet, finishMatch)
flowchart TD
    A([Organizador inicia o jogo]) --> A1[Escolhe quem começa sacando<br/>a cada set, antes do 1º ponto]
    A1 --> B[Placar −/+ do set atual<br/>borda = saque/último ponto,<br/>ícone = time precisa rodar]
    B --> C[Toca 'Venceu o set' no time que está na frente]
    C --> D{"Time atingiu os sets necessários?<br/>(1, 2 ou 3)"}
    D -- não --> B
    D -- sim --> E[Partida encerrada:<br/>histórico do grupo + Elo dos jogadores<br/>como no recreativo]
    E --> F[Vencedor avança na chave /<br/>perdedor da semi vai ao 3º lugar /<br/>tabela recalculada]
    F --> G{"Todos os jogos decididos?"}
    G -- não --> H([Próximo jogo])
    G -- sim --> I([Campeão e pódio])
```

## 6.4 Sincronização premium

O organizador publica o campeonato inteiro em `cloudGroups/{id}/liveState/tournament`.
O Auxiliar não grava nada localmente: ele envia pedidos (`iniciar`, `placar`, `fechar set`,
`cancelar`) em `liveState/tournamentRequest`, que só o organizador aplica — o mesmo padrão do
"pedido de vitória" do jogo recreativo. O Espectador só lê.

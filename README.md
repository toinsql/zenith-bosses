# Zenith

Dez bosses e uma divindade de quatro fases para NeoForge 1.21.1 (Java 21), sem nenhuma outra dependência.

## Os dez, onde ficam e como despertar

A **Bússola do Zênite** (receita no livro) aponta para o lugar de cada um. Agachar + usar troca de boss.

| Boss | Como despertar | O que a luta tem de próprio | Deixa |
| --- | --- | --- | --- |
| Vesper, Lâmina do Eclipse | De noite, toque nela ajoelhada | Duelo de espada, buracos negros, uma lua que cai | Crescente de Vesper |
| Heliarch, Serafim do Sol Partido | De dia, vire os 4 espelhos para o centro | Luta aérea, feixes, supernova | Lança de Heliarch |
| Orogath, Portador do Céu | A montanha dorme: bata 5 vezes | Colosso em que você anda; quebre os 5 selos | Punho do Titã |
| Maravel, Rainha dos Afogados (água) | Toque o sino afogado 3 vezes, esperando o eco | A garganta brilha antes do grande jato: um arpão ali derruba ela | Trompa de Maravel |
| Ignaroth, a Forja Viva (fogo) | Acenda as 4 fogueiras e bata no ferro | Ferro quente não corta: atraia ele pros jatos de água fria (bola de neve e água também esfriam) | Martelo de Ignaroth |
| Zephyra, Imperatriz da Tormenta (ar) | Ouça a melodia dos sinos e repita | Rebata o orbe de raio até ela errar | Pluma de Zephyra |
| Sylvaris, a Flor Faminta (terra) | 5 farinhas de osso no botão | Corte as 4 raízes para a flor cair aberta | Coração de Sylvaris |
| Noctavar, o Duelista do Espelho | Encare o próprio olhar no espelho | Ache o verdadeiro entre os reflexos: repare na mão do florete | Florete de Noctavar |
| Kronvael, Guardião da Última Hora | Leve o relógio até o meio-dia | Ele volta no tempo e se cura: quebre as ampulhetas antes | A Última Hora |
| Capitão Mordrake | Cave o X três vezes com uma pá | É fantasma: só a luz da lanterna de um marujo caído dá carne a ele | Lanterna do Capitão |

Os lugares nascem sozinhos em mundos normais. Em mundos cujo gerador não cria estruturas (como o dos piratas): `/zenith scatter 3000` espalha os dez em volta de você; `/zenith arena <boss>` põe um onde você está.

## Ismaré, Mãe do Dilúvio

Quatro barras cheias. A vida dela para em pontos fixos e só continua depois do evento daquele ponto.

| Fase | Onde | Eventos |
| --- | --- | --- |
| 1. A Divindade | Onde ela despertar | **Asas (55%)**: derrotem os 4 Ecos; ela cai e apanha mais. Depois disso ela também some e puxa a água |
| 2. O Dilúvio | O mesmo lugar | **Selos (70%)**: 32 s pra quebrar os cristais, senão ela se cura. **Abismo (36%)**: fúria |
| 3. O Fim | O Véu, com o dragão e os cristais | **Correntes (58%)**: soltem o dragão; em grupo elas caem aos pares, com 10 s entre uma e outra. Depois ele luta por vocês |
| 4. O Silêncio | O espaço, com ela gigante | **Estrela (80%, 55% e 28%)**: 17 s pra destruir; o coração dela fica exposto. **Último toque (0%)**: todos tocam no coração em 14 s |

- Quebrar os selos das duas mãos continua fazendo ela se curvar na fase 4.
- Sempre há um aviso no chão antes de cada golpe: círculo, faixa ou anel. Anel e maré baixa se pulam; no Olhar, escondam-se atrás das pedras.
- Quem morrer volta pela fenda aberta onde a luta começou. Sem ninguém de pé: 1 minuto nas fases 1 e 2 e a luta recomeça; no céu, a fase recomeça em 12 s e a fenda fecha em 1 minuto.
- Cada jogador a mais aumenta a vida (`healthPerExtraPlayer`) e em 6% o dano.
- Os reforços usam Afogado, Enderman e Phantom. Com o L_Ender's Cataclysm instalado, entram também Deepling, Deepling Brute, Deepling Angler e Endermaptera, e os 4 Ecos viram Coralssus, Ender Golem, The Prowler e Ignited Revenant. Sem ele, o Zenith usa os próprios. Os Ecos não se curam, e um que ninguém consiga derrubar vai enfraquecendo depois de 90 s, pra fase nunca travar.

Onde ela desperta:

- Ilha do Zenith: `/zenith arena ismare`.
- Em qualquer outro lugar (por exemplo a ilha do mod do SMP): fique no centro e use `/zenith goddess here <raio>`; depois `/zenith goddess awaken`. O raio é o tamanho do chão livre.
- Pelo código: `ZenithApi.awakenGoddess(level, pos, raio)` ou `setGoddessPlace` + `awakenGoddess(server)`.

Para o mod do SMP (câmera, funções, Reis dos Mares, coroa, 7 dias), o Zenith só avisa, pelo `BossEvent` do NeoForge, com o boss e quem lutou (`fighters()`):

| Momento | Quando |
| --- | --- |
| `AWAKEN`, `PHASE`, `LEAVE`, `DEFEATED` | Acordou, virou de fase, está saindo pra outro céu, caiu |
| `WINGS`, `WINGS_FALLEN` | Os Ecos aparecem; ela despenca |
| `SEALS`, `SEALS_BROKEN`, `SEALS_LOST`, `FURY` | Escudo de selos, quebrado ou não; o Abismo |
| `CHAINS`, `DRAGON_FREE` | Correntes; dragão do lado dos jogadores |
| `STAR`, `STAR_BROKEN`, `STAR_LOST`, `HEART` | Estrela caindo, destruída ou não; coração aberto |
| `LAST_TOUCH`, `LAST_TOUCH_LOST`, `NEW_ERA` | Último toque; faltou alguém; a Nova Era |

`ZenithApi.lastVictory(server)` dá a hora real da última vitória e `ZenithApi.champions(server)` os nomes, pra regra dos 7 dias.

## Jogar

- **Esquiva:** `Alt` esquerdo perto de um boss. Muda em Controles. Com o Fighting Arts instalado, some: vale só o dash dele.
- **Colosso:** ande por cima dele como se fosse chão. No pelo, segure para frente ou pulo para subir. Segure agachar quando ele se sacudir.
- Os bosses ignoram quem está no criativo ou espectador.
- Vida cresce com o número de jogadores; cada um que lutou recebe a sua parte dos itens.
- Config: `config/zenith-client.toml` (tremor, brilho, flashes, céu, barra, música) e `config/zenith-common.toml` (vida, dano, vida por jogador, espera entre lutas).

Comandos de teste (precisa de OP): `/zenith awaken` acorda o boss mais perto, `/zenith spawn <boss>`, `/zenith goddess phase <3|4>`, `/zenith attack <golpe>`, `/zenith break <0-4>`, `/zenith clear`.

## Com shader (Iris)

Shader não é obrigatório, e sem ele nada muda. Com um pacote de shader ligado:

- A pele, as sombras e a luz dos bosses seguem o pacote. O brilho, os ataques e o céu de cada luta são desenhados por cima do quadro pronto, então ficam iguais em qualquer pacote.
- Muitos pacotes trocam a pele pela camada de brilho em vez de somar as duas. Por isso existem as `*_lit.png`, com buracos onde nada brilha. Ao mudar uma `*_glow.png`, rode `python3 tools/gen_lit.py`.
- Na fase 4 a Ismaré gigante é desenhada por cima do quadro pronto, com luz própria, porque pacotes como o E-LITE a deixavam escura.
- Correção só do lado do jogador: a 2.1.1 e a 2.1.0 conversam entre si, mas só vê os bosses certos quem tem a 2.1.1.

## Código

- `tools/art`: modelos, texturas e animações, gerados em Python para `assets/zenith/rig` e `textures`.
- `tools/shaders`: GLSL dos efeitos; `tools/gen_shaders.py` monta os arquivos do jogo.
- `tools/audio/synth.py`: todos os sons e as dezesseis músicas.
- `tools/gen_data.py`: textos, receitas, estruturas, dimensões, conquistas.
- `.github/workflows/shaders.yml`: na branch `zenith-shaders`, `[shade:shade_photon/packs_vesper/more_photon]` no commit fotografa os bosses com os shaders do Floodborn.
- `src/qa`: testes automáticos com fotos do jogo (`./gradlew runShots -Pscenes=maravel`). Não vai no `.jar`.
- `./gradlew build` gera o `.jar` em `build/libs`; `./gradlew runClient` abre o jogo.

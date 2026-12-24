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

Fases 1 e 2 onde ela despertar, fase 3 no Véu (céu do fim, com o dragão ao lado dela), fase 4 no espaço. Quem morrer volta pela fenda aberta onde a luta começou.

- Ilha do Zenith: `/zenith arena ismare`.
- Em qualquer outro lugar (por exemplo a ilha do mod do SMP): fique no centro e use `/zenith goddess here <raio>`; depois `/zenith goddess awaken`. O raio é o tamanho do chão livre.
- Pelo código: `ZenithApi.awakenGoddess(level, pos, raio)` ou `setGoddessPlace` + `awakenGoddess(server)`.
- `BossEvent` (evento do NeoForge) avisa `AWAKEN`, `PHASE`, `LEAVE` e `DEFEATED` de todos os bosses, para o mod do SMP encaixar as cenas dele. O Zenith não mexe na câmera.

## Jogar

- **Esquiva:** `Alt` esquerdo perto de um boss. Muda em Controles.
- **Colosso:** ande por cima dele como se fosse chão. No pelo, segure para frente ou pulo para subir. Segure agachar quando ele se sacudir.
- Os bosses ignoram quem está no criativo ou espectador.
- Vida cresce com o número de jogadores; cada um que lutou recebe a sua parte dos itens.
- Config: `config/zenith-client.toml` (tremor, brilho, flashes, céu, barra, música) e `config/zenith-common.toml` (vida, dano, vida por jogador, espera entre lutas).

Comandos de teste (precisa de OP): `/zenith awaken` acorda o boss mais perto, `/zenith spawn <boss>`, `/zenith goddess phase <3|4>`, `/zenith attack <golpe>`, `/zenith break <0-4>`, `/zenith clear`.

## Código

- `tools/art`: modelos, texturas e animações, gerados em Python para `assets/zenith/rig` e `textures`.
- `tools/shaders`: GLSL dos efeitos; `tools/gen_shaders.py` monta os arquivos do jogo.
- `tools/audio/synth.py`: todos os sons e as doze músicas.
- `tools/gen_data.py`: textos, receitas, estruturas, dimensões, conquistas.
- `src/qa`: testes automáticos com fotos do jogo (`./gradlew runShots -Pscenes=maravel`). Não vai no `.jar`.
- `./gradlew build` gera o `.jar` em `build/libs`; `./gradlew runClient` abre o jogo.

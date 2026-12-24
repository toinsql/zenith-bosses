# Zenith

Três lutas de boss para NeoForge 1.21.1 (Java 21), sem nenhuma outra dependência.

| Boss | O que é | Item que ele deixa |
| --- | --- | --- |
| Vesper, Lâmina do Eclipse | Duelo rápido de espada, buracos negros, cortes no espaço e uma lua que cai | Crescente de Vesper |
| Heliarch, Serafim do Sol Partido | Luta aérea de feixes, pilares, anéis de luz e uma supernova | Lança de Heliarch |
| Orogath, Portador do Céu | Colosso de 48 blocos em que você anda e escala; quebre os cinco selos do corpo | Punho do Titã |

## Testar

1. Coloque o `.jar` na pasta `mods` do NeoForge 1.21.1.
2. Num mundo com cheats: `/zenith arena vesper` (ou `heliarch`, `orogath`) e depois `/zenith spawn vesper`.
3. No survival, use os selos (aba Zenith do criativo, ou receita).

Os bosses ignoram quem está no criativo: use `/gamemode survival`.

- **Esquiva:** `Alt` esquerdo perto de um boss. Muda em Controles.
- **Colosso:** ande por cima dele como se fosse chão. No pelo, segure para frente ou pulo para subir. Segure agachar quando ele se sacudir.
- **Selos de Orogath:** tornozelos primeiro (ele ajoelha), depois os dois ombros, por último a coroa.
- Depuração: `/zenith attack <clip>`, `/zenith break <0-4>`, `/zenith clear`.
- Config: `config/zenith-client.toml` (tremor, brilho, flashes, céu, música) e `config/zenith-common.toml` (vida e dano).

## Código

- `tools/art`: modelos, texturas e animações, gerados em Python para `assets/zenith/rig` e `textures`.
- `tools/shaders`: GLSL dos efeitos; `tools/gen_shaders.py` monta os arquivos do jogo.
- `tools/audio/synth.py`: todos os sons e as três músicas.
- `src/qa`: testes automáticos com fotos do jogo (`./gradlew runShots`). Não vai no `.jar`.
- `./gradlew build` gera o `.jar` em `build/libs`; `./gradlew runClient` abre o jogo.

# Changelog

Todas as mudanças relevantes deste projeto. O formato segue [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e o projeto usa [Semantic Versioning](https://semver.org/).

## [0.3.1] - 2026-12-06

### Corrigido
- Com escala de interface alta (por exemplo `guiScale:4`) o minimapa ocupava quase metade da tela. Agora o tamanho configurado é um máximo: o minimapa encolhe para no máximo 1/4 do lado menor da tela, diminui para caber ao lado da hotbar e, em janelas muito estreitas, sobe para cima dela.
- O texto das coordenadas não sai mais da tela quando é mais largo que o minimapa.
- O aviso `Caverna · Y` fica acima do minimapa, junto das coordenadas, em vez de cobrir a bússola.

### Adicionado
- `-PwindowSize=1920x1080` no `runClient` abre o jogo de teste nesse tamanho.

## [0.3.0] - 2026-12-06

### Adicionado
- Tecla `N` alterna o modo caverna entre **Auto**, **Sempre** e **Nunca**, no jogo e dentro do mapa expandido. A escolha é salva e aparece na barra de ação; o mapa expandido mostra o modo atual e a tecla.
- Modo **Sempre**: mostra o nível do jogador mesmo na superfície.

### Alterado
- A opção "Modo caverna" passou de liga/desliga para Auto/Sempre/Nunca e é salva como `cave` em `config/minimap.json`. Configurações da 0.2.0 voltam para Auto.

## [0.2.0] - 2026-12-05

### Adicionado
- Modo caverna: debaixo da terra (5 ou mais blocos entre a cabeça e a superfície, sem céu aberto ao lado) ou no Nether, o minimapa e o mapa expandido mostram o nível do jogador em vez da superfície. Rocha maciça fica escura, túneis mostram o chão logo abaixo e pisos mais fundos ficam mais escuros. O HUD mostra `Caverna · Y`.
- Opção "Modo caverna" na configuração (ligada por padrão).

### Alterado
- Blocos sem cor de mapa (tochas, vidro, trilhos) são vistos através, também na superfície.
- A tela de configuração usa duas colunas para caber em janelas pequenas.

## [0.1.1] - 2026-12-05

### Corrigido
- O minimapa e o mapa expandido não apareciam: no 26.x o `blit` com `GpuTextureView` recebe os cantos `(x0, y0, x1, y1)` e as UVs na ordem `(u0, u1, v0, v1)`, e o código passava largura/altura.
- Abrir o mapa com `M` derrubava o jogo (`Can only blur once per frame`): o fundo era desfocado duas vezes.
- As coordenadas acima do minimapa mostravam o raio no lugar do X.
- A opção "Girar com a câmera" desligada não parava a rotação do terreno, só da seta.
- Os pontos cardeais ficavam presos nos cantos; agora seguem a borda na direção real, com o N em vermelho.
- O sampler agora vem do `SamplerCache` do jogo, em vez de um `GlSampler` criado à mão.

### Alterado
- O mapa expandido cobre a tela inteira em qualquer zoom; o "raio do mapa" define o zoom inicial.
- No formato círculo, o canto fora do círculo fica transparente.

### Adicionado
- `./gradlew runClient -PquickPlay=<mundo>` abre o mundo direto e roda um autoteste que salva capturas do HUD e do mapa em `run/screenshots`.

## [0.1.0] - 2026-11-14

### Adicionado
- Minimapa de cima para baixo no canto inferior direito, com a cor do bloco mais alto de cada coluna, tint de bioma e sombreamento por altura.
- Seta do jogador, pontos cardeais, coordenadas e marcadores de renascimento e de outros jogadores.
- Mapa expandido em tela cheia aberto com `M`, com arrastar para mover, zoom pela rodinha e `M`/`Esc` para fechar.
- Cache incremental por chunk, com varredura limitada a 2 ms por tick e atualização por mudança de bloco.
- Tela de configuração (raio, tamanho, rotação, forma, raio do mapa, marcadores, multiplayer), integração opcional com Mod Menu e persistência em `config/minimap.json`.
- Traduções `pt_br` e `en_us`.

[0.3.1]: https://github.com/Mine-Minecraft-Mods/minimap/releases/tag/v0.3.1
[0.3.0]: https://github.com/Mine-Minecraft-Mods/minimap/releases/tag/v0.3.0
[0.2.0]: https://github.com/Mine-Minecraft-Mods/minimap/releases/tag/v0.2.0
[0.1.1]: https://github.com/Mine-Minecraft-Mods/minimap/releases/tag/v0.1.1
[0.1.0]: https://github.com/Mine-Minecraft-Mods/minimap/releases/tag/v0.1.0

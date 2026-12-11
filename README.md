# Sun Glow & Cinematic Sun Rays (Fabric 1.20.1)

Mod client-side. Camada complementar: halo dourado, raios suaves e lens flare horizontal
que seguem o sol vanilla. NAO substitui, cancela ou altera o ceu (inclusive FabricSkyBoxes).

## Compilar
Requer JDK 17.
    gradle wrapper --gradle-version 8.5     (uma vez, se nao houver gradlew)
    ./gradlew build
O jar sai em build/libs/sunglow-1.0.0.jar. Coloque em .minecraft/mods junto com o Fabric API.

## Config (config/sunglow.json)
enabled, intensity (0-2), halo/rays/flare, haloScale/raysScale/flareScale, shaderCompat.
Tecla opcional (Controles > Sun Glow) para ligar/desligar em jogo.

## Como funciona
- Mixin que so ACRESCENTA uma chamada logo apos WorldRenderer.renderSky.
- Mesma rotacao do sol vanilla; sem movimento proprio.
- Intensidade por altura solar: horizonte alta, manha/tarde media, meio-dia baixa (so halo), noite zero.
- Transicoes interpoladas (~0,4 s); chuva reduz o efeito.
- Desenho aditivo, sem escrever profundidade: terreno e nuvens cobrem naturalmente.
- Texturas procedurais com bordas em alpha 0 (sem quadrados) e dithering anti-banding.
- Iris: com shader pack ativo, raios saem, halo e flare diminuem (sem disco solar proprio em nenhum caso).

## Checklist de verificacao (fazer no jogo)
1. /time set 0 (amanhecer) e /time set 12000 (por do sol): halo + raios + flare horizontal visiveis.
2. /time set 6000 (meio-dia): so halo pequeno, sem raios longos nem flare.
3. /time set 18000 (noite): nada desenhado.
4. /time add 200 repetido: efeito segue o sol, sem salto nem deslocamento.
5. Com shader (Iris): nao pode aparecer segundo sol.
6. Conferir que o CeuRealista continua identico com o mod desligado (enabled=false).
7. F3: FPS igual com o mod ligado/desligado (custo esperado: 3 quads).

# Animações dos exercícios (boneco 3D)

Cada exercício da biblioteca tem uma animação de um boneco articulado fazendo o movimento, com os
aparelhos, vista por 5 câmeras (3/4, Frente, Lado, Trás, Cima) e com os músculos acesos no corpo
(principais em vermelho, secundários em azul; eles "acendem" mais na fase de força).

- Motor (Kotlin puro, sem Android): `shared/src/commonMain/kotlin/br/com/rumoaos5km/motion/`
- Animações: `shared/src/commonMain/kotlin/br/com/rumoaos5km/motion/library/<Grupo>.kt`
- Referência: `motion/library/Exemplos.kt` (supino, agachamento, flexão, elevação lateral, pescoço)
- Ids de cada grupo: `tools/motion-preview/grupos/<Grupo>.txt`
- Prévia (esta pasta): gera folhas PNG e GIFs no computador, sem Android SDK.

## Prévia

```bash
cd android/tools/motion-preview
gradle -q run --args="folha supino-reto-barra"        # out/supino-reto-barra.png (5 câmeras × 6 instantes)
gradle -q run --args="folha grupo:Peito"              # todas do grupo
gradle -q run --args="checar grupo:Peito"             # conferências automáticas
gradle -q run --args="gif supino-reto-barra LADO"     # out/supino-reto-barra-LADO.gif
gradle -q run --args="faltando"                       # quem ainda não tem animação
```

A folha é a revisão de verdade: abra a imagem e confira cada câmera. `checar` só pega erros
grosseiros (parte do corpo no chão, mão/pé que não alcança o alvo, membro que troca de modo).

## Sistema de coordenadas

- Metros. `y` para cima (chão em `y = 0`), `z` = frente do atleta, `x` = lado **esquerdo** do atleta.
- Em pé: quadril (articulações) em `Body.HIP_Y` ≈ 0,955; ombros em `Body.SHOULDER_Y` ≈ 1,45.
- Tornozelo apoiado no chão: `y = Body.ANKLE_Y` (0,085). Use `foot(x, z)`.
- Medidas: braço 0,29 + antebraço 0,26 + pegada 0,075; coxa 0,44; canela 0,43; ombros a ±0,185 do
  meio; quadris a ±0,09; do quadril à base do pescoço 0,54.

## Pose

`Pose(root, yaw, pitch, roll, flex, side, twist, neckFlex, neckSide, neckTwist, shrugL/R, protractL/R, armL, armR, legL, legR)`

- `root`: centro do quadril no mundo.
- `yaw` (graus): positivo vira o corpo para a esquerda dele. 90 = olhando para +x.
- `pitch`: inclina a bacia/tronco para a frente. 90 = deitado de bruços, cabeça para +z.
  -90 = deitado de costas, cabeça para -z, peito para cima. ~35–45 = agachamento/terra.
- `roll`: inclina de lado (positivo = topo vai para a direita do atleta). Prancha lateral ≈ ±90.
- `flex`/`side`/`twist`: coluna sobre a bacia (flexão para a frente, inclinação para a direita, giro
  para a esquerda). Abdominal = `flex` positivo; extensão (cobra) = negativo.
- `neckFlex` positivo = queixo ao peito; negativo = olhar para cima.
- `shrugL/R` (-1..1): eleva (encolhimento) ou deprime a escápula. `protractL/R`: + leva o ombro à
  frente (fim de supino/serrátil), − retrai (fim de remada).

### Membros

Escreva sempre o lado **esquerdo**; `pose.both(arm = ..., leg = ...)` espelha para o direito.
Para só um lado: `pose.side(Side.R, arm = ...)` (também escrito como se fosse o esquerdo).

- `fk(dir, bend, bendTo, end, grip)` — direção do braço (no referencial do **tronco**) ou da coxa (da
  **bacia**), dobra do cotovelo/joelho em graus e para onde o antebraço/canela vai ao dobrar
  (braço: padrão frente; perna: padrão trás). Bom para rosca, elevações, tríceps, chutes.
- `ik(x, y, z, frame, pole, end, grip)` — a mão (centro da pegada) ou o tornozelo vão a um ponto.
  `frame`: `Frame.WORLD` (padrão), `Frame.PELVIS` ou `Frame.CHEST` (origem na base do pescoço; use
  para barra apoiada nas costas/peito, mãos acompanhando o tronco). `pole` = para onde aponta o
  cotovelo/joelho. Bom para tudo que segura algo fixo ou apoia no chão: supino, remadas, puxadas,
  flexões, agachamentos (pés fixos), leg press.
- `foot(x, z, pole, end)` = `ik` do tornozelo no chão.
- `D.dir(elev, az)`: direção por ângulos. `elev` 0 = para baixo, 90 = horizontal, 180 = para cima;
  `az` 0 = frente, 90 = para fora, 180 = para trás, negativo = cruzando o corpo.
- `end`: direção da mão/pé (ex.: `V3.FWD` com a mão espalmada no chão, `v(0.3, 0, 1)` pés abertos).
- `grip`: eixo do halter/pegador na mão (padrão: lateral). Pegada neutra = `V3.FWD`.

**Regra importante:** cada membro precisa usar o MESMO modo (fk ou ik, e o mesmo `frame`) em todas
as poses-chave da animação. Trocar de modo dá um salto (o `checar` avisa).

Interpolação: `fk` gira as direções (slerp), `ik` move o alvo em linha reta. Se o caminho reto
atravessa o corpo (ex.: mão indo da coxa para trás da cabeça), use `fk` ou ponha uma pose-chave no
meio.

## Animação

```kotlin
fun remadaCurvada() = motion(View.LADO) {          // câmera inicial
    val start = Pose(...)
    val end = start.copy(...)
    prop(Gear.barbell())                            // aparelhos (recalculados a cada quadro)
    rep(start, end, toEnd = 1.0f, back = 1.5f)      // força na IDA (puxar, subir, contrair)
}
```

- `rep(start, end)`: começa alongado e vai para a contração (remada, rosca, elevação, extensora).
- `repDown(top, bottom)`: desce devagar e a força é na volta (agachamento, supino, flexão, terra
  saindo de cima).
- `hold(from, pose, seconds)`: entra na posição e sustenta (prancha, alongamentos, isometrias).
- `alternate(neutral, a)`: faz `a` e depois o espelho (afundo alternado, rosca alternada).
- `cycle(p1, p2, ...)`: ciclo contínuo (corrida, bike, polichinelo, corda).
- `key(pose, hold, move, effort)`: controle total. `effort` 0..1 acende os músculos.
- `hidden += View.CIMA` esconde câmeras inúteis; `yawOffset` gira todas as câmeras.
- Cadência realista: ~1 s na fase de força, ~1,5 s na volta. Ciclos de cardio: 0,25–0,4 s.

## Aparelhos prontos (`Gear`)

`barbell(length=2.2, plates=2)` (entre as mãos), `barbellAt { sk -> centro to eixo }`, `bar(...)`,
`dumbbells(Side.L, Side.R)`, `kettlebell(Side.R)` / `kettlebell(bothHands = true)`, `ball()`,
`heldPlate()`, `cable(anchor, Side.L, Side.R)` / `cable(anchor, toMiddle = true, handle = "corda")`,
`band(anchor)`, `miniBand()`, `flatBench(center, length, h)`, `inclineBench(seat, angle)`
(ângulo negativo = declinado), `rack()`, `pullUpBar(y, z)`, `parallels()`, `step(center, half)`,
`mat()`, `swissBall(center, r)`, `foamRoller(center)`, `padAt { ... }` (rolo/estofado preso ao corpo),
`lever(pivot) { ... }` (alavanca de máquina), `weightStack(base) { ... }`.

Máquinas específicas (leg press, extensora, hack, peck deck...) são montadas no arquivo do grupo com
`static(box(...), tiltedBox(...), Rod(...), ...)` e `Prop { sk -> listOf(...) }` para as partes que
se movem junto com o corpo. Não precisa ser perfeito, precisa ser reconhecível: assento, encosto,
rolos/estofados onde o corpo encosta, pegadores onde as mãos seguram, cabo até a pilha de pesos.
Cores em `Palette` (FRAME, PAD, METAL, PLATE...).

## Critérios de qualidade (o que a revisão confere)

1. O movimento é o do texto do exercício (`steps` no JSON): posição inicial, amplitude, trajetória,
   pegada, base dos pés, apoio (banco, chão, máquina).
2. Nada atravessa o chão, o banco ou o próprio corpo. Pés apoiados não deslizam (use `foot`).
   Mãos que seguram algo fixo ficam paradas nele (use `ik`).
3. Coluna e cabeça coerentes (coluna neutra no terra, queixo neutro, olhar para frente/baixo).
4. A câmera inicial mostra o movimento por inteiro (supino/remada/agachamento: 3/4 ou Lado;
   elevação lateral/abdução: Frente; exercícios deitados: 3/4 ou Lado).
5. Unilaterais: anime o lado direito trabalhando (ou alterne, se o texto diz para alternar).
6. Variações devem diferir de forma visível (pegada aberta/fechada, inclinação do banco, pés altos).
7. Rode `checar` do grupo sem problemas e olhe TODAS as folhas antes de entregar.

## Armadilhas conhecidas (relatos das equipes)

- Perna em `fk` com a coxa para a frente (sentado, deitado de costas com joelho dobrado): passe
  `bendTo = V3.DOWN`; o padrão (trás) fica paralelo à coxa e a canela vai para o lugar errado.
- Pé apoiado com a canela inclinada: passe `end` horizontal (ex.: `V3.FWD`), senão a ponta afunda.
- `pitch` da bacia gira as pernas em `fk` junto; o `fk` dos braços segue o tronco.
- Alvos de `ik` andam em linha reta e a raiz também: em rotações grandes ou transições perto do chão,
  ponha poses-chave intermediárias.
- Paredes, portas e encostos grandes: use cor com alfa ou moldura (`Rod`/`Cable`) para não esconder o boneco.
- Unilaterais: o app acende só os músculos do lado que mais se move (`MotionRenderer.workingSide`).
- O motor não gira o antebraço (pronada × supinada); diferencie variações pela pegada/largura/amplitude.

## Equipamentos em 3D

Cada equipamento do catálogo (`Equipment` em `Catalog.kt`) tem um modelo 3D no mesmo motor, em
`motion/equipment/EquipmentModels.kt`. Ele aparece como miniatura na tela "Minha academia →
Equipamentos disponíveis"; tocar na miniatura abre o aparelho grande, girando.

```bash
gradle -q run --args="equipamentos"                      # out/equipamentos.png (todos, câmera 3/4)
gradle -q run --args="equipamentos SMITH LEG_PRESS_45"   # só alguns
gradle -q run --args="equipamento-gif CROSSOVER 360"     # out/equipamento-CROSSOVER.gif (girando)
gradle -q run --args="equipamentos extras"               # modelos por nome (EquipmentModels.byName)
```

Equipamento novo no catálogo: ponha o modelo no `when` de `EquipmentModels` (ou em `byName`, pelo
nome do enum, quando o equipamento vem de outro PR). O `EquipmentModelsTest` falha se algum sair
vazio ou afundar no chão. `byName` já tem os do PR de esportes e lutas (PAREDE, cones, bolas, gol,
cesta, saco de pancada, luvas, boneco de grappling, kimono...).

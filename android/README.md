# Fullsterkur — app Android (Kotlin)

App nativo em Kotlin + Jetpack Compose: montar treinos com liberdade total e aprender a
execução certa de cada exercício. Biblioteca grande (academia, calistenia, alongamento,
mobilidade e cardio) com animação 3D de cada movimento, construtor de treinos, treino ao
vivo com descanso e sugestão de séries, calendário dos dias treinados, estimativa de
calorias e relatório no fim do treino.

## Como baixar o APK

Cada push que mexe em `android/` roda o workflow **Android APK** no GitHub Actions e
atualiza o APK de teste neste link fixo:
https://github.com/Memento-bruno/Site-exerc-cios-/releases/download/teste/fullsterkur.apk

O APK também fica como artefato `fullsterkur-debug-apk` (um .zip com o .apk) em
*Actions → Android APK*. No celular, permita instalar apps de fontes desconhecidas para o
navegador ou gerenciador de arquivos.

## Rodar localmente

Abra a pasta `android/` no Android Studio, ou:

```bash
cd android
./gradlew assembleDebug        # APK em app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # testes de unidade
```

> O identificador do app (`br.com.rumoaos5km`) e o pacote Kotlin continuam com o nome
> antigo de propósito: trocar o identificador faz o Android tratar o app como outro, sem
> atualizar o que já está instalado nem levar os treinos salvos.

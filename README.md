# BuusterV1

Game booster Android (prototipo real — sem funcoes falsas). Interface escura com acento
verde-lima, layout e navegacao inspirados no app de referencia (cards de metricas,
lista com filtros, navegacao inferior), readaptados para otimizacao de jogos.

## O que e REAL neste app
- RAM: ActivityManager.MemoryInfo (total/usado/percentual)
- Bateria: ACTION_BATTERY_CHANGED (nivel e temperatura)
- CPU: delta de /proc/stat (amostragem 200 ms)
- Termico: PowerManager.currentThermalStatus (API 30+)
- Armazenamento: StatFs
- Apps em execucao: ActivityManager.getRunningAppProcesses() com icones reais
- Boost: liberacao real de cache + memoria disponivel

Nota: apps Android normais nao podem matar processos de outros apps (restricao do
sistema desde API 24+). O boost libera cache real e reporta memoria real.

## CI/CD
.github/workflows/build.yml compila o APK debug a cada push em main e publica o
artefato BuusterV1-debug-apk na aba Actions.

## Stack
Kotlin - Jetpack Compose (Material 3) - minSdk 26 - targetSdk 34

// Versão em JavaScript (reserva para iPhones antigos): o arquivo tem ~20 MB e o compactador
// (terser) levava mais de meia hora. O Kotlin já tira o código sem uso; o GitHub Pages manda com gzip.
if (config.output && typeof config.output.filename === "function" && config.entry && config.entry.main &&
    String(config.entry.main).indexOf("fullsterkur-js") >= 0) {
  config.optimization = config.optimization || {};
  config.optimization.minimize = false;
}

interface Props {
  size?: number | string;
  /** Anima o símbolo (usado na tela de início). */
  animated?: boolean;
  className?: string;
  title?: string;
}

/**
 * Símbolo da marca Highlands: o H como a runa Hagalaz, com cortes de cinzel.
 * Uma forma só, em `currentColor`, para funcionar em qualquer tamanho e fundo.
 * Animado, as colunas caem e a barra diagonal (azul-claro) trava o símbolo.
 */
export function HighlandsLogo({
  size = 96,
  animated = false,
  className,
  title = 'Highlands',
}: Props) {
  return (
    <svg
      viewBox="0 0 100 100"
      width={size}
      height={size}
      role="img"
      aria-label={title}
      className={className}
      fill="currentColor"
      style={{ overflow: 'visible' }}
    >
      <polygon className={animated ? 'hl-runa-col' : undefined} points="16,18 34,8 34,92 16,92" />
      <polygon
        className={animated ? 'hl-runa-col hl-runa-col--late' : undefined}
        points="66,8 84,18 84,92 66,92"
      />
      <polygon className={animated ? 'hl-runa-bar' : undefined} points="34,40 66,56 66,70 34,54" />
    </svg>
  );
}

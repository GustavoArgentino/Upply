/** Ilustrações decorativas (sem texto) na paleta Upply, para estados vazios, erros e conquistas. */
interface IllusProps {
  width?: number
  className?: string
}

const common = {
  fill: 'none',
  preserveAspectRatio: 'xMidYMid meet' as const,
  'aria-hidden': true as const,
  focusable: 'false' as const,
}

/** Lista de currículos vazia: documento com seta de crescimento. */
export function EmptyResumeArt({ width = 160, className }: IllusProps) {
  return (
    <svg className={className} viewBox="0 0 160 120" width={width} height={(width * 120) / 160} {...common}>
      <ellipse cx="80" cy="108" rx="52" ry="6" fill="#EBDDFC" />
      <circle cx="80" cy="58" r="46" fill="#F0EAFB" />
      <rect x="50" y="22" width="52" height="68" rx="9" fill="#FFFFFF" stroke="#2B0A57" strokeWidth="3" />
      <path d="M60 40h22M60 52h32M60 64h18" stroke="#EBDDFC" strokeWidth="5" strokeLinecap="round" />
      <circle cx="110" cy="76" r="20" fill="#861BEE" />
      <path d="M102 84l9-10M105.500 72.500H112.500V79.500" stroke="#FFFFFF" strokeWidth="3.500" strokeLinecap="round" strokeLinejoin="round" />
      <path d="M118 30l2.500 6 6 2.500-6 2.500-2.500 6-2.500-6-6-2.500 6-2.500z" fill="#861BEE" opacity=".35" />
    </svg>
  )
}

/** Checklist concluído: check em círculo com respingos. */
export function CheckDoneArt({ width = 140, className }: IllusProps) {
  return (
    <svg className={className} viewBox="0 0 140 120" width={width} height={(width * 120) / 140} {...common}>
      <ellipse cx="70" cy="108" rx="40" ry="5" fill="#EBDDFC" />
      <circle cx="70" cy="58" r="46" fill="#F0EAFB" />
      <circle cx="70" cy="58" r="32" fill="#861BEE" />
      <circle cx="70" cy="58" r="32" stroke="#6A12C4" strokeWidth="3" />
      <path d="M55 59l11 11 20-23" stroke="#FFFFFF" strokeWidth="6" strokeLinecap="round" strokeLinejoin="round" />
      <path d="M112 22l-5 7M122 38l-8 2M104 12l-1 8" stroke="#6A12C4" strokeWidth="3.500" strokeLinecap="round" />
      <circle cx="22" cy="40" r="4" fill="#861BEE" opacity=".4" />
      <circle cx="30" cy="92" r="3" fill="#2B0A57" opacity=".25" />
    </svg>
  )
}

/** Erro ou sem conexão: nuvem desconectada. */
export function OfflineArt({ width = 150, className }: IllusProps) {
  return (
    <svg className={className} viewBox="0 0 150 120" width={width} height={(width * 120) / 150} {...common}>
      <ellipse cx="75" cy="108" rx="46" ry="5" fill="#EBDDFC" />
      <circle cx="75" cy="58" r="46" fill="#F0EAFB" />
      <path d="M52 80a17 17 0 0 1-1-33.900A24 24 0 0 1 97 50a15 15 0 0 1 1 30z" fill="#FFFFFF" stroke="#2B0A57" strokeWidth="3" strokeLinejoin="round" />
      <path d="M62 66c4-4 9-4 13 0M82 66c3-3 6-3 9 0" stroke="#EBDDFC" strokeWidth="4" strokeLinecap="round" />
      <path d="M60 90l30-44" stroke="#FFFFFF" strokeWidth="9" strokeLinecap="round" />
      <path d="M60 90l30-44" stroke="#861BEE" strokeWidth="4" strokeLinecap="round" />
      <circle cx="116" cy="30" r="4" fill="#861BEE" opacity=".35" />
    </svg>
  )
}

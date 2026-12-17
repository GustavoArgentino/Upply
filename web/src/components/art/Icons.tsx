import type { ReactNode } from 'react'

/** Ícones de linha da Upply: grade 24x24, traço 2, pontas arredondadas, cor herdada (currentColor). */
export interface IconProps {
  size?: number
  className?: string
}

function Base({ size = 24, className, children }: IconProps & { children: ReactNode }) {
  return (
    <svg
      className={className}
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={2}
      strokeLinecap="round"
      strokeLinejoin="round"
      preserveAspectRatio="xMidYMid meet"
      aria-hidden="true"
      focusable="false"
    >
      {children}
    </svg>
  )
}

export const IconHome = (p: IconProps) => (
  <Base {...p}>
    <path d="M4 11.2 12 4l8 7.2V19a1.5 1.5 0 0 1-1.5 1.5H15v-5.2a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v5.2H5.500A1.500 1.500 0 0 1 4 19z" />
  </Base>
)

/** Jornada: rota curva com bandeirinha no destino. */
export const IconRoute = (p: IconProps) => (
  <Base {...p}>
    <circle cx="5" cy="19" r="1.7" />
    <path d="M6.600 18.300C10 16.800 8 12.500 12 11.500s4.500-2 5.500-3.500" />
    <path d="M18 21V5" />
    <path d="M18 5.200c1.300-.8 2.200.8 3.500 0v4.200c-1.300.8-2.200-.8-3.500 0" />
  </Base>
)

export const IconResume = (p: IconProps) => (
  <Base {...p}>
    <path d="M14 3H7.500A2.500 2.500 0 0 0 5 5.500v13A2.500 2.500 0 0 0 7.500 21h9a2.500 2.500 0 0 0 2.500-2.500V8z" />
    <path d="M14 3v4a1 1 0 0 0 1 1h4" />
    <circle cx="10" cy="12.500" r="1.300" />
    <path d="M8 17c.3-1.200 1-1.800 2-1.800s1.700.6 2 1.800M14 12.500h2M14 16h2" />
  </Base>
)

/** Desenvolvimento: capelo. */
export const IconLearn = (p: IconProps) => (
  <Base {...p}>
    <path d="m2.500 9.500 9.500-5 9.500 5-9.500 5z" />
    <path d="M6.500 12v4.200c0 1.300 2.500 2.800 5.500 2.800s5.500-1.500 5.500-2.800V12" />
    <path d="M21.500 9.500v5" />
  </Base>
)

export const IconChecklist = (p: IconProps) => (
  <Base {...p}>
    <rect x="3.500" y="3.500" width="17" height="17" rx="4" />
    <path d="m7.500 8.500 1.200 1.200 2-2.200M7.500 15l1.200 1.200 2-2.200M13.500 9h3.500M13.500 15.500H17" />
  </Base>
)

/** Glossário: livro de termos com balão de fala. */
export const IconGlossary = (p: IconProps) => (
  <Base {...p}>
    <path d="M5 5.500A2.500 2.500 0 0 1 7.500 3H19v14H7.500A2.500 2.500 0 0 0 5 19.500z" />
    <path d="M5 19.500A2.500 2.500 0 0 0 7.500 22H19v-5" />
    <path d="M9.500 7h6M9.500 10.500h4" />
  </Base>
)

export const IconProfile = (p: IconProps) => (
  <Base {...p}>
    <circle cx="12" cy="8" r="3.800" />
    <path d="M4.500 20c.6-3.600 3.500-5.500 7.500-5.500s6.900 1.900 7.500 5.500" />
  </Base>
)

export const IconBriefcase = (p: IconProps) => (
  <Base {...p}>
    <rect x="3" y="7.500" width="18" height="12.500" rx="3" />
    <path d="M9 7.500V6a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v1.500M3 13h18M10.500 13v1.500h3V13" />
  </Base>
)

/** Entrevistas: microfone. */
export const IconMic = (p: IconProps) => (
  <Base {...p}>
    <rect x="9" y="3" width="6" height="11" rx="3" />
    <path d="M5.500 11.500a6.500 6.500 0 0 0 13 0M12 18v3M9 21h6" />
  </Base>
)

/** Comunicação: envelope. */
export const IconMail = (p: IconProps) => (
  <Base {...p}>
    <rect x="3" y="5" width="18" height="14" rx="3" />
    <path d="m4 8 8 5.500L20 8" />
  </Base>
)

/** Assistente: balão de conversa com estrela pequena. */
export const IconAssistant = (p: IconProps) => (
  <Base {...p}>
    <path d="M20 12.500V15a3 3 0 0 1-3 3h-6l-4.500 3v-3H7a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3h6" />
    <path d="M18 3v5M15.500 5.500h5" />
    <path d="M8.500 11.500h5" />
  </Base>
)

export const NAV_ICONS = {
  '/': IconHome,
  '/jornada': IconRoute,
  '/curriculo': IconResume,
  '/desenvolvimento': IconLearn,
  '/entrevistas': IconMic,
  '/oportunidades': IconBriefcase,
  '/comunicacao': IconMail,
  '/assistente': IconAssistant,
  '/checklist': IconChecklist,
  '/glossario': IconGlossary,
  '/perfil': IconProfile,
} as const

/** Selo redondo lilás para usar ao lado dos títulos de página. */
export function TitleIcon({ children }: { children: ReactNode }) {
  return <span className="title-ico" aria-hidden="true">{children}</span>
}

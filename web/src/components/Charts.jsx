import { useEffect, useState } from 'react'

/* All charts are hand-rolled SVG so the app has zero chart dependencies and
   renders identically offline. Numbers animate in on mount. */

const TONE = {
  good: ['#10b981', '#34d399'],
  warn: ['#f59e0b', '#fbbf24'],
  bad: ['#f43f5e', '#fb7185'],
  violet: ['#7c3aed', '#a78bfa'],
  accent: ['#4f8cff', '#22d3ee']
}

export function Ring({ value = 0, size = 96, thickness = 9, tone = 'accent', label, caption }) {
  const [shown, setShown] = useState(0)
  useEffect(() => {
    const id = requestAnimationFrame(() => setShown(value))
    return () => cancelAnimationFrame(id)
  }, [value])
  const radius = (size - thickness) / 2
  const circumference = 2 * Math.PI * radius
  const [from, to] = TONE[tone] || TONE.accent
  const gradientId = `ring-${tone}-${size}`
  return (
    <div className="center" style={{ position: 'relative', width: size, height: size }}>
      <svg width={size} height={size} style={{ transform: 'rotate(-90deg)' }}>
        <defs>
          <linearGradient id={gradientId} x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stopColor={from} />
            <stop offset="100%" stopColor={to} />
          </linearGradient>
        </defs>
        <circle cx={size / 2} cy={size / 2} r={radius} stroke="rgba(148,163,184,0.16)" strokeWidth={thickness} fill="none" />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          stroke={`url(#${gradientId})`}
          strokeWidth={thickness}
          strokeLinecap="round"
          fill="none"
          strokeDasharray={circumference}
          strokeDashoffset={circumference - (Math.min(100, shown) / 100) * circumference}
          style={{ transition: 'stroke-dashoffset 900ms cubic-bezier(0.22,1,0.36,1)' }}
        />
      </svg>
      <div style={{ position: 'absolute', textAlign: 'center' }}>
        <div style={{ fontSize: size * 0.26, fontWeight: 700, letterSpacing: '-0.03em' }}>
          {label ?? `${Math.round(value)}%`}
        </div>
        {caption ? <div style={{ fontSize: 10.5, color: 'var(--faint)' }}>{caption}</div> : null}
      </div>
    </div>
  )
}

export function Donut({ data = [], size = 132, thickness = 16 }) {
  const total = data.reduce((sum, item) => sum + item.value, 0) || 1
  const radius = (size - thickness) / 2
  const circumference = 2 * Math.PI * radius
  let offset = 0
  return (
    <div className="row" style={{ gap: 18 }}>
      <svg width={size} height={size} style={{ transform: 'rotate(-90deg)', flex: '0 0 auto' }}>
        {data.map((item) => {
          const length = (item.value / total) * circumference
          const circle = (
            <circle
              key={item.label}
              cx={size / 2}
              cy={size / 2}
              r={radius}
              fill="none"
              stroke={item.color}
              strokeWidth={thickness}
              strokeDasharray={`${length} ${circumference - length}`}
              strokeDashoffset={-offset}
              strokeLinecap="butt"
              style={{ transition: 'stroke-dasharray 800ms ease' }}
            />
          )
          offset += length
          return circle
        })}
        <circle cx={size / 2} cy={size / 2} r={radius - thickness} fill="rgba(9,14,28,0.72)" />
      </svg>
      <div className="stack-8 grow">
        {data.map((item) => (
          <div key={item.label} className="between" style={{ fontSize: 12.5 }}>
            <span className="row gap-sm">
              <span style={{ width: 9, height: 9, borderRadius: 3, background: item.color, display: 'inline-block' }} />
              <span className="subtle">{item.label}</span>
            </span>
            <strong>{item.value}</strong>
          </div>
        ))}
      </div>
    </div>
  )
}

export function Funnel({ items = [] }) {
  const max = Math.max(1, ...items.map((item) => item.count))
  return (
    <div className="stack-8">
      {items.map((item) => (
        <div key={item.stage} className="row" style={{ gap: 10 }}>
          <span className="subtle" style={{ width: 108, flex: '0 0 108px' }}>{item.stage}</span>
          <div className="bar-track" style={{ flex: 1, height: 22, borderRadius: 7, position: 'relative' }}>
            <div
              className="bar-fill"
              style={{
                width: `${Math.max(2, (item.count / max) * 100)}%`,
                height: '100%',
                borderRadius: 7,
                background: 'linear-gradient(90deg, rgba(79,140,255,.9), rgba(34,211,238,.85))'
              }}
            />
          </div>
          <strong className="num" style={{ width: 26, textAlign: 'right', flex: '0 0 26px' }}>{item.count}</strong>
        </div>
      ))}
    </div>
  )
}

export function HBars({ items = [], max, tone = 'accent', suffix = '' }) {
  const peak = max ?? Math.max(1, ...items.map((item) => item.value))
  return (
    <div className="stack-8">
      {items.map((item) => (
        <div key={item.label} className="row" style={{ gap: 10 }}>
          <span className="subtle truncate" style={{ width: 120, flex: '0 0 120px' }} title={item.label}>
            {item.label}
          </span>
          <div className="bar-track" style={{ flex: 1, height: 8 }}>
            <div
              className={`bar-fill ${item.tone || tone}`}
              style={{ width: `${Math.max(2, (item.value / peak) * 100)}%` }}
            />
          </div>
          <span className="num" style={{ width: 56, textAlign: 'right', flex: '0 0 56px', color: 'var(--muted)' }}>
            {item.display ?? `${item.value}${suffix}`}
          </span>
        </div>
      ))}
    </div>
  )
}

/** Column chart used for branch comparison. */
export function Columns({ items = [], height = 132, suffix = '' }) {
  const peak = Math.max(1, ...items.map((item) => item.value))
  return (
    <div style={{ display: 'flex', alignItems: 'flex-end', gap: 14, height, padding: '6px 2px 0' }}>
      {items.map((item) => (
        <div key={item.label} style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 7 }}>
          <div style={{ fontSize: 11.5, color: 'var(--muted)' }}>{item.value}{suffix}</div>
          <div
            style={{
              width: '100%',
              maxWidth: 54,
              height: `${Math.max(6, (item.value / peak) * (height - 46))}px`,
              borderRadius: '8px 8px 4px 4px',
              background: `linear-gradient(180deg, ${TONE[item.tone || 'accent'][1]}, ${TONE[item.tone || 'accent'][0]})`,
              animation: 'grow 0.7s ease both',
              transformOrigin: 'bottom',
              transition: 'height 600ms cubic-bezier(0.22,1,0.36,1)'
            }}
          />
          <div style={{ fontSize: 11.5, color: 'var(--faint)' }}>{item.label}</div>
        </div>
      ))}
    </div>
  )
}

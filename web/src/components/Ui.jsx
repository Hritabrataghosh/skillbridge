import Icon from './Icons.jsx'
import { statusTone, tierClass } from '../api'

export function Card({ title, sub, right, children, className = '', flush = false, style }) {
  return (
    <section className={`card ${flush ? 'flush' : ''} ${className}`} style={style}>
      {(title || right) && (
        <div className="card-head" style={flush ? { padding: '16px 18px 0' } : undefined}>
          <div>
            {title ? <h3 className="card-title">{title}</h3> : null}
            {sub ? <div className="card-sub">{sub}</div> : null}
          </div>
          <span className="spacer" />
          {right}
        </div>
      )}
      {children}
    </section>
  )
}

export function Stat({ label, value, hint, icon, tone = 'accent' }) {
  return (
    <div className="card kpi">
      <span className="kpi-ico" style={{ color: `var(--${tone === 'accent' ? 'accent-2' : tone})` }}>
        <Icon name={icon} size={17} />
      </span>
      <span className="kpi-label">{label}</span>
      <span className="kpi-value">{value}</span>
      {hint ? <span className="kpi-hint">{hint}</span> : null}
    </div>
  )
}

export function TierChip({ tier }) {
  return <span className={`chip ${tierClass(tier)}`}>{tier}</span>
}

export function StatusChip({ code, label }) {
  return <span className={`chip ${statusTone(code)}`}>{label}</span>
}

export function SkillBar({ name, level, tone, right }) {
  const computed = tone || (level >= 75 ? 'good' : level >= 50 ? 'warn' : 'bad')
  return (
    <div className="skill-row">
      <span className="name" title={name}>{name}</span>
      <span className="bar-track">
        <span className={`bar-fill ${computed}`} style={{ display: 'block', width: `${Math.max(2, level)}%` }} />
      </span>
      <span className="val">{right ?? level}</span>
    </div>
  )
}

export function Modal({ title, sub, onClose, children, footer, width }) {
  return (
    <div className="modal-backdrop" onClick={onClose} role="dialog" aria-modal="true">
      <div className="modal" style={width ? { width } : undefined} onClick={(event) => event.stopPropagation()}>
        <div className="modal-head">
          <div>
            <h3>{title}</h3>
            {sub ? <div className="card-sub">{sub}</div> : null}
          </div>
          <button className="modal-close" onClick={onClose} aria-label="Close">
            <Icon name="x" size={16} />
          </button>
        </div>
        {children}
        {footer ? <div className="row" style={{ marginTop: 18, justifyContent: 'flex-end' }}>{footer}</div> : null}
      </div>
    </div>
  )
}

export function Toasts({ items, onDismiss }) {
  return (
    <div className="toast-wrap">
      {items.map((item) => (
        <div key={item.id} className={`toast ${item.type}`} onClick={() => onDismiss(item.id)} role="status">
          <span className="ico">
            <Icon name={item.type === 'ok' ? 'check' : item.type === 'err' ? 'alert' : 'info'} size={17} />
          </span>
          <span>{item.message}</span>
        </div>
      ))}
    </div>
  )
}

export function Spinner({ label = 'Loading…' }) {
  return (
    <div className="row" style={{ gap: 10, color: 'var(--muted)', fontSize: 13 }}>
      <span className="spin" style={{ display: 'inline-flex' }}>
        <Icon name="refresh" size={16} />
      </span>
      {label}
    </div>
  )
}

export function Empty({ icon = 'info', title, text, action }) {
  return (
    <div className="empty">
      <div className="center" style={{ marginBottom: 10, color: 'var(--faint)' }}>
        <Icon name={icon} size={26} />
      </div>
      <h4>{title}</h4>
      {text ? <p className="subtle">{text}</p> : null}
      {action ? <div style={{ marginTop: 14 }}>{action}</div> : null}
    </div>
  )
}

export function LoadingCard({ lines = 4 }) {
  return (
    <div className="card stack-14">
      <div className="skeleton" style={{ width: '35%', height: 16 }} />
      {Array.from({ length: lines }).map((_, index) => (
        <div key={index} className="skeleton" style={{ width: `${90 - index * 9}%` }} />
      ))}
    </div>
  )
}

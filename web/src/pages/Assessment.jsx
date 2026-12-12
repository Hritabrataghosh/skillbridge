import { useCallback, useEffect, useMemo, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, SkillBar } from '../components/Ui.jsx'
import { Ring } from '../components/Charts.jsx'
import { apiGet, apiPost, scoreTone } from '../api'

export default function Assessment({ roll, students, toast, go, refreshStudents }) {
  const [sets, setSets] = useState([])
  const [bands, setBands] = useState([])
  const [loading, setLoading] = useState(true)
  const [activeSet, setActiveSet] = useState(null)
  const [index, setIndex] = useState(0)
  const [answers, setAnswers] = useState({})
  const [sending, setSending] = useState(false)
  const [result, setResult] = useState(null)

  const student = students.find((item) => item.roll === roll)

  useEffect(() => {
    apiGet('/api/assessments')
      .then((data) => {
        setSets(data.sets || [])
        setBands(data.bands || [])
      })
      .catch((error) => toast(error.message, 'err'))
      .finally(() => setLoading(false))
  }, [toast])

  const question = activeSet?.questions?.[index]
  const answeredCount = useMemo(
    () => (activeSet ? activeSet.questions.filter((item) => answers[item.id] !== undefined).length : 0),
    [activeSet, answers]
  )

  const choose = useCallback(
    (band) => {
      if (!question) return
      setAnswers((current) => ({ ...current, [question.id]: band }))
      setTimeout(() => {
        setIndex((current) => (activeSet && current < activeSet.questions.length - 1 ? current + 1 : current))
      }, 160)
    },
    [question, activeSet]
  )

  useEffect(() => {
    if (!activeSet) return undefined
    const onKey = (event) => {
      const digit = Number(event.key)
      if (digit >= 1 && digit <= bands.length) {
        event.preventDefault()
        choose(digit - 1)
      }
      if (event.key === 'ArrowLeft') setIndex((current) => Math.max(0, current - 1))
      if (event.key === 'ArrowRight' && question && answers[question.id] !== undefined) {
        setIndex((current) => Math.min(activeSet.questions.length - 1, current + 1))
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [activeSet, bands.length, choose, question, answers])

  const start = (set) => {
    setActiveSet(set)
    setIndex(0)
    setAnswers({})
    setResult(null)
  }

  const submit = async () => {
    if (!activeSet) return
    setSending(true)
    try {
      const payload = {
        setId: activeSet.id,
        answers: activeSet.questions.map((item) => ({
          questionId: item.id,
          band: answers[item.id] ?? 0
        }))
      }
      const data = await apiPost(`/api/students/${roll}/assessment`, payload)
      setResult(data)
      toast(`Profile updated from "${activeSet.title}"`, 'ok')
      refreshStudents?.()
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setSending(false)
    }
  }

  if (loading) return <LoadingCard lines={6} />
  if (sets.length === 0) return <Empty title="No question sets" text="The assessment bank failed to load." />

  /* ---------------- result screen ---------------- */
  if (result) {
    return (
      <>
        <section className="hero">
          <div className="hero-row">
            <div className="grow">
              <span className="chip good" style={{ marginBottom: 10 }}>
                <Icon name="check" size={13} /> Assessment saved to your profile
              </span>
              <h2>{result.set.title} · results</h2>
              <p>
                Each answer band maps to 0/25/50/75/100, so the quiz writes a calibrated score straight into the
                same skill profile the matching engine reads.
              </p>
            </div>
            <div className="center" style={{ gap: 6 }}>
              <Ring value={result.employability} size={118} thickness={10} tone={scoreTone(result.employability)} />
              <span className="subtle" style={{ fontSize: 11 }}>new employability index</span>
            </div>
          </div>
        </section>

        <div className="grid g-2">
          <Card title="What changed" sub="Before → after, per skill">
            <div className="stack-8">
              {(result.changes || []).map((change) => {
                const delta = change.after - change.before
                return (
                  <div key={change.name} className="card tight" style={{ background: 'rgba(9,14,28,0.55)' }}>
                    <div className="between" style={{ marginBottom: 6 }}>
                      <strong style={{ fontSize: 13 }}>{change.name}</strong>
                      <span className="row gap-sm">
                        <span className="faint num">{change.before}</span>
                        <Icon name="arrowRight" size={13} />
                        <strong className="num">{change.after}</strong>
                        <span className={`chip ${delta > 0 ? 'good' : delta < 0 ? 'bad' : 'plain'}`}>
                          {delta > 0 ? '+' : ''}
                          {delta}
                        </span>
                      </span>
                    </div>
                    <span className="bar-track" style={{ display: 'block' }}>
                      <span
                        className={`bar-fill ${scoreTone(change.after)}`}
                        style={{ display: 'block', width: `${Math.max(2, change.after)}%` }}
                      />
                    </span>
                    <div className="faint" style={{ fontSize: 11, marginTop: 4 }}>{change.category}</div>
                  </div>
                )
              })}
            </div>
          </Card>

          <div className="stack-14">
            <Card title="Your profile now" sub={`Average skill level ${Math.round(result.avgSkill)}/100`}>
              <SkillBar name="Average skill level" level={Math.round(result.avgSkill)} />
              <SkillBar name="Employability index" level={Math.round(result.employability)} />
              <div className="divider" style={{ margin: '12px 0' }} />
              <div className="stack-8">
                <button className="btn btn-primary" onClick={() => go('student')}>
                  <Icon name="target" size={16} /> See re-ranked matches
                </button>
                <button className="btn" onClick={() => setResult(null)}>
                  <Icon name="refresh" size={16} /> Take another set
                </button>
              </div>
            </Card>
          </div>
        </div>
      </>
    )
  }

  /* ---------------- quiz screen ---------------- */
  if (activeSet && question) {
    const progress = ((index + (answers[question.id] !== undefined ? 1 : 0)) / activeSet.questions.length) * 100
    return (
      <div className="quiz-shell">
        <Card>
          <div className="between" style={{ marginBottom: 12 }}>
            <div>
              <div className="section-title">{activeSet.title}</div>
              <div className="subtle" style={{ fontSize: 12.5 }}>
                {student?.name} · question {index + 1} of {activeSet.questions.length} · {answeredCount} answered
              </div>
            </div>
            <button className="btn btn-sm btn-ghost" onClick={() => setActiveSet(null)}>
              <Icon name="x" size={14} /> Exit
            </button>
          </div>

          <div className="quiz-progress">
            {activeSet.questions.map((item, itemIndex) => (
              <span
                key={item.id}
                className={`seg-pip ${answers[item.id] !== undefined || itemIndex < index ? 'done' : ''}`}
                onClick={() => setIndex(itemIndex)}
                style={{ cursor: 'pointer' }}
              />
            ))}
          </div>

          <span className="chip accent">{question.skill}</span>
          <h3 className="quiz-q">{question.prompt}</h3>
          <p className="subtle" style={{ fontSize: 12 }}>Answer honestly — this is what recruiters will see. Press 1–5 on the keyboard.</p>

          <div className="band-list">
            {bands.map((band, bandIndex) => (
              <button
                key={band}
                className={`band-btn ${answers[question.id] === bandIndex ? 'sel' : ''}`}
                onClick={() => choose(bandIndex)}
              >
                <span className="band-key">{bandIndex + 1}</span>
                <span className="grow">{band}</span>
                <span className="faint num">{bandIndex * 25}</span>
              </button>
            ))}
          </div>

          <div className="row" style={{ marginTop: 18 }}>
            <button className="btn btn-ghost" onClick={() => setIndex((current) => Math.max(0, current - 1))} disabled={index === 0}>
              <Icon name="chevronLeft" size={15} /> Back
            </button>
            <div className="right row gap-sm">
              <button
                className="btn"
                onClick={() => setIndex((current) => Math.min(activeSet.questions.length - 1, current + 1))}
                disabled={index === activeSet.questions.length - 1}
              >
                Next <Icon name="chevronRight" size={15} />
              </button>
              <button className="btn btn-primary" onClick={submit} disabled={sending || answeredCount < activeSet.questions.length}>
                {sending ? 'Saving…' : `Submit (${answeredCount}/${activeSet.questions.length})`}
              </button>
            </div>
          </div>
          <span className="bar-track" style={{ display: 'block', marginTop: 16, height: 5 }}>
            <span className="bar-fill" style={{ display: 'block', width: `${progress}%` }} />
          </span>
        </Card>
      </div>
    )
  }

  /* ---------------- set picker ---------------- */
  return (
    <>
      <section className="hero">
        <h2>Pick a question set</h2>
        <p>
          Three role-aligned banks. Six questions each, 90 seconds. Finishing a set recalibrates your skill profile
          and immediately re-ranks every live posting against you.
        </p>
      </section>

      <div className="grid g-3">
        {sets.map((set) => (
          <Card key={set.id} className="stack-14">
            <div className="row gap-sm">
              <span className="badge" style={{ width: 36, height: 36, borderRadius: 11, background: 'rgba(79,140,255,.16)', display: 'grid', placeItems: 'center', border: '1px solid rgba(79,140,255,.3)' }}>
                <Icon name={set.icon === 'chart' ? 'chart' : set.icon === 'users' ? 'users' : 'server'} size={18} />
              </span>
              <div>
                <h3 className="card-title">{set.title}</h3>
                <div className="faint" style={{ fontSize: 11.5 }}>{set.questions.length} questions</div>
              </div>
            </div>
            <p className="subtle" style={{ fontSize: 12.5, minHeight: 56 }}>{set.blurb}</p>
            <div className="row wrap gap-sm">
              {[...new Set(set.questions.map((item) => item.skill))].slice(0, 6).map((skill) => (
                <span key={skill} className="chip plain">{skill}</span>
              ))}
            </div>
            <button className="btn btn-primary" onClick={() => start(set)}>
              <Icon name="quiz" size={16} /> Start set
            </button>
          </Card>
        ))}
      </div>
    </>
  )
}

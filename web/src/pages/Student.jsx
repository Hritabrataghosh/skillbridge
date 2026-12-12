import { useCallback, useEffect, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, Modal, SkillBar, StatusChip, TierChip } from '../components/Ui.jsx'
import { Ring } from '../components/Charts.jsx'
import { apiGet, apiPost, initials, money, scoreTone } from '../api'

export default function Student({ roll, students, toast, go, refreshStudents }) {
  const [profile, setProfile] = useState(null)
  const [matches, setMatches] = useState([])
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)
  const [detail, setDetail] = useState(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [simSkill, setSimSkill] = useState('')
  const [simLevel, setSimLevel] = useState(80)
  const [simResult, setSimResult] = useState(null)
  const [busy, setBusy] = useState('')

  const load = useCallback(async () => {
    if (!roll) return
    setLoading(true)
    try {
      const [student, matchData, applicationData] = await Promise.all([
        apiGet(`/api/students/${roll}`),
        apiGet(`/api/students/${roll}/matches`),
        apiGet(`/api/students/${roll}/applications`)
      ])
      setProfile(student)
      setMatches((matchData.matches || []).slice().sort((a, b) => b.score - a.score))
      setApplications(applicationData.applications || [])
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setLoading(false)
    }
  }, [roll, toast])

  useEffect(() => {
    load()
  }, [load])

  const openDetail = async (opportunityId) => {
    setDetailLoading(true)
    setSimResult(null)
    try {
      const data = await apiGet(`/api/students/${roll}/match/${opportunityId}`)
      setDetail(data)
      setSimSkill(data.gaps?.[0]?.skill || '')
      setSimLevel(Math.max(50, data.gaps?.[0]?.required || 70))
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setDetailLoading(false)
    }
  }

  const apply = async (opportunityId) => {
    setBusy(opportunityId)
    try {
      const data = await apiPost(`/api/students/${roll}/apply`, { opportunityId })
      toast(`Application #${data.application.id} submitted to ${opportunityId}`, 'ok')
      await load()
      refreshStudents?.()
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setBusy('')
    }
  }

  const simulate = async () => {
    if (!detail || !simSkill) return
    try {
      const data = await apiPost(`/api/students/${roll}/whatif`, {
        opportunityId: detail.opportunityId,
        skill: simSkill,
        level: Number(simLevel)
      })
      setSimResult(data)
    } catch (error) {
      toast(error.message, 'err')
    }
  }

  if (loading && !profile) {
    return (
      <div className="grid g-2">
        <LoadingCard lines={6} />
        <LoadingCard lines={6} />
      </div>
    )
  }
  if (!profile) return <Empty title="Pick a student" text="No student selected in the top bar." />

  const employabilityTone = scoreTone(profile.employability)
  const appliedCount = applications.length

  return (
    <>
      <div className="grid g-3" style={{ alignItems: 'start' }}>
        <Card className="span-2">
          <div className="row gap-lg wrap">
            <span className="avatar lg">{initials(profile.name)}</span>
            <div className="grow">
              <h2 style={{ fontSize: 20 }}>{profile.name}</h2>
              <div className="subtle">
                {profile.roll} · {profile.branch} · CGPA {profile.cgpa} · graduating {profile.year}
              </div>
              <div className="row wrap gap-sm" style={{ marginTop: 10 }}>
                {(profile.certifications || []).map((certification) => (
                  <span key={certification} className="chip good">
                    <Icon name="check" size={12} /> {certification}
                  </span>
                ))}
                {(profile.certifications || []).length === 0 && <span className="chip plain">no verified certifications yet</span>}
              </div>
            </div>
            <div className="center" style={{ gap: 6 }}>
              <Ring value={profile.employability} size={104} thickness={10} tone={employabilityTone} />
              <span className="subtle" style={{ fontSize: 11 }}>employability index</span>
            </div>
          </div>

          <div className="row wrap gap-sm" style={{ marginTop: 16 }}>
            <button className="btn btn-primary btn-sm" onClick={() => go('assessment')}>
              <Icon name="quiz" size={15} /> Retake skill assessment
            </button>
            <button className="btn btn-sm" onClick={load}>
              <Icon name="refresh" size={15} /> Refresh matches
            </button>
            <span className="chip plain">
              {appliedCount} {appliedCount === 1 ? 'application' : 'applications'}
            </span>
            <span className="chip plain">
              {matches.length} {matches.length === 1 ? 'posting' : 'postings'} matched
            </span>
          </div>
        </Card>

        <Card title="Skill profile" sub="Assessed 0–100, industry scale">
          <div style={{ marginTop: 4 }}>
            {(profile.skills || []).map((skill) => (
              <SkillBar key={skill.name} name={skill.name} level={skill.level} />
            ))}
          </div>
          <div className="divider" style={{ margin: '12px 0' }} />
          <div className="between">
            <span className="subtle">Average skill level</span>
            <strong className="num">{Math.round(profile.avgSkill)} / 100</strong>
          </div>
        </Card>
      </div>

      <Card
        title="Matched opportunities"
        sub="Sorted by weighted skill match · click Analyze for the evidence"
      >
        <div className="grid g-auto">
          {matches.map((match) => (
            <div key={match.opportunityId} className="card tight" style={{ background: 'rgba(9,14,28,0.55)' }}>
              <div className="row gap-lg" style={{ alignItems: 'flex-start' }}>
                <Ring value={match.score} size={74} thickness={8} tone={scoreTone(match.score)} />
                <div className="grow" style={{ minWidth: 0 }}>
                  <div className="row gap-sm" style={{ marginBottom: 4 }}>
                    <span className="chip accent">{match.type}</span>
                    <span className="chip plain">{match.opportunityId}</span>
                  </div>
                  <div style={{ fontWeight: 650, fontSize: 13.5 }} className="truncate">
                    {match.title}
                  </div>
                  <div className="faint" style={{ fontSize: 11.5 }}>
                    {match.organization} · {match.location} · {money(match.stipend)}
                  </div>
                </div>
              </div>

              <div className="row gap-sm wrap" style={{ marginTop: 12 }}>
                <TierChip tier={match.tier} />
                {match.fullyQualified && <span className="chip good">meets every benchmark</span>}
                {match.applied && <span className="chip warn">already applied</span>}
              </div>

              <div className="subtle" style={{ fontSize: 11.8, marginTop: 10, minHeight: 32 }}>{match.reason}</div>

              <div className="row gap-sm" style={{ marginTop: 12 }}>
                <button className="btn btn-sm" onClick={() => openDetail(match.opportunityId)} disabled={detailLoading}>
                  <Icon name="eye" size={14} /> Analyze
                </button>
                <button
                  className="btn btn-sm btn-primary"
                  disabled={!match.open || match.applied || busy === match.opportunityId}
                  onClick={() => apply(match.opportunityId)}
                >
                  {match.applied ? 'Applied' : busy === match.opportunityId ? 'Sending…' : 'Apply'}
                </button>
              </div>
            </div>
          ))}
          {matches.length === 0 && <Empty title="No postings yet" text="Industry has not published anything yet." />}
        </div>
      </Card>

      <Card title="My applications" sub="Match score is frozen at the moment you applied">
        {applications.length === 0 ? (
          <Empty icon="file" title="Nothing applied yet" text="Analyze a posting, then hit Apply — one click." />
        ) : (
          <div className="table-wrap" style={{ maxHeight: 320 }}>
            <table className="table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Role</th>
                  <th>Organization</th>
                  <th>Match at apply</th>
                  <th>Status</th>
                  <th>Applied on</th>
                </tr>
              </thead>
              <tbody>
                {applications.map((application) => (
                  <tr key={application.id}>
                    <td className="faint">#{application.id}</td>
                    <td style={{ fontWeight: 600 }}>{application.title}</td>
                    <td className="subtle">{application.organization}</td>
                    <td className="num">{application.score}%</td>
                    <td>
                      <StatusChip code={application.code} label={application.status} />
                    </td>
                    <td className="faint mono">{application.date}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      {detail && (
        <Modal
          title={`${detail.title}`}
          sub={`${detail.organization} · ${detail.location} · ${money(detail.stipend)} · match ${detail.score}%`}
          onClose={() => setDetail(null)}
          footer={
            <>
              <button className="btn btn-ghost" onClick={() => setDetail(null)}>Close</button>
              <button
                className="btn btn-primary"
                disabled={!detail.open || detail.applied}
                onClick={() => {
                  apply(detail.opportunityId)
                  setDetail(null)
                }}
              >
                {detail.applied ? 'Already applied' : 'Apply now'}
              </button>
            </>
          }
        >
          <div className="grid g-2" style={{ alignItems: 'start' }}>
            <div>
              <div className="section-title">Per-skill evidence</div>
              <table className="table" style={{ marginTop: 8 }}>
                <thead>
                  <tr>
                    <th>Skill</th>
                    <th>You</th>
                    <th>Needs</th>
                    <th>Wt</th>
                    <th>Verdict</th>
                  </tr>
                </thead>
                <tbody>
                  {(detail.gaps || []).map((gap) => (
                    <tr key={gap.skill}>
                      <td style={{ fontWeight: 600 }}>{gap.skill}</td>
                      <td className="num">{gap.you}</td>
                      <td className="num">{gap.required}</td>
                      <td className="num faint">{gap.weight}</td>
                      <td>
                        <span
                          className={`chip ${
                            gap.status === 'Strong' ? 'good' : gap.status === 'Moderate gap' ? 'warn' : 'bad'
                          }`}
                        >
                          {gap.status === 'Strong' ? `+${gap.surplus}` : `-${gap.deficit}`}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <div className="row gap-sm wrap" style={{ marginTop: 12 }}>
                <span className="chip bad">{detail.priorityCount} priority deficits</span>
                <span className="chip warn">{detail.moderateCount} moderate gaps</span>
              </div>
            </div>

            <div className="stack-14">
              <div className="card tight" style={{ background: 'rgba(79,140,255,0.07)' }}>
                <div className="section-title">What-if simulator</div>
                <p className="subtle" style={{ fontSize: 12, margin: '6px 0 12px' }}>
                  Slide a skill you could realistically improve and see the score move. Nothing is saved until you
                  actually retake the assessment.
                </p>
                <div className="field" style={{ marginBottom: 10 }}>
                  <label>Skill</label>
                  <select className="select" value={simSkill} onChange={(event) => setSimSkill(event.target.value)}>
                    {(detail.gaps || []).map((gap) => (
                      <option key={gap.skill} value={gap.skill}>
                        {gap.skill} (now {gap.you}, needs {gap.required})
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>New level: {simLevel}</label>
                  <input
                    type="range"
                    min="0"
                    max="100"
                    step="5"
                    value={simLevel}
                    onChange={(event) => setSimLevel(event.target.value)}
                  />
                </div>
                <button className="btn btn-primary btn-sm" style={{ marginTop: 12 }} onClick={simulate}>
                  <Icon name="bolt" size={14} /> Simulate
                </button>
                {simResult && (
                  <div style={{ marginTop: 14 }}>
                    <div className="between" style={{ marginBottom: 8 }}>
                      <span className="subtle">Projected match</span>
                      <strong className="num">
                        {simResult.before}% → {simResult.after}%
                        <span className={`chip ${simResult.delta >= 0 ? 'good' : 'bad'}`} style={{ marginLeft: 8 }}>
                          {simResult.delta >= 0 ? '+' : ''}
                          {simResult.delta}
                        </span>
                      </strong>
                    </div>
                    <span className="bar-track" style={{ display: 'block' }}>
                      <span
                        className={`bar-fill ${scoreTone(simResult.after)}`}
                        style={{ display: 'block', width: `${simResult.after}%` }}
                      />
                    </span>
                  </div>
                )}
              </div>

              <div>
                <div className="section-title">Recommended next actions</div>
                <div className="stack-8" style={{ marginTop: 8 }}>
                  {(detail.recommendations || []).map((recommendation, index) => (
                    <div key={index} className="row gap-sm" style={{ alignItems: 'flex-start' }}>
                      <span className="chip accent" style={{ height: 20 }}>{index + 1}</span>
                      <span className="subtle" style={{ fontSize: 12.2 }}>{recommendation}</span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </Modal>
      )}
    </>
  )
}

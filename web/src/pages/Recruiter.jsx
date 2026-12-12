import { useCallback, useEffect, useMemo, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, Modal, StatusChip, TierChip } from '../components/Ui.jsx'
import { apiGet, apiPost, money, scoreTone } from '../api'

const STAGES = ['APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'INTERVIEW', 'SELECTED', 'REJECTED']
const STAGE_LABEL = {
  APPLIED: 'Applied',
  UNDER_REVIEW: 'Under review',
  SHORTLISTED: 'Shortlisted',
  INTERVIEW: 'Interview',
  SELECTED: 'Selected',
  REJECTED: 'Rejected'
}

export default function Recruiter({ opportunities, toast, refreshStudents, lockedOrg = '' }) {
  const [postings, setPostings] = useState(opportunities || [])
  const [org, setOrg] = useState(lockedOrg)
  const [shortlist, setShortlist] = useState(null)
  const [pipeline, setPipeline] = useState(null)
  const [loading, setLoading] = useState(false)
  const [composer, setComposer] = useState(false)
  const [form, setForm] = useState({
    organization: '',
    title: '',
    type: 'INTERNSHIP',
    location: 'Remote',
    stipend: 20000,
    requirements: [{ skill: 'Java', level: 70, weight: 1.2 }]
  })
  const [saving, setSaving] = useState(false)

  const reload = useCallback(async () => {
    try {
      const data = await apiGet('/api/opportunities')
      setPostings(data.opportunities || [])
    } catch (error) {
      toast(error.message, 'err')
    }
  }, [toast])

  useEffect(() => {
    setPostings(opportunities || [])
  }, [opportunities])

  const orgs = useMemo(() => [...new Set(postings.map((item) => item.organization))], [postings])
  const effectiveOrg = lockedOrg || org
  useEffect(() => {
    if (lockedOrg) {
      setOrg(lockedOrg)
      return
    }
    if (!org && orgs.length) setOrg(orgs[0])
  }, [org, orgs, lockedOrg])

  const visible = postings.filter((item) => !effectiveOrg || item.organization === effectiveOrg)
  const skillPool = useMemo(
    () => [...new Set(postings.flatMap((item) => item.requirements.map((requirement) => requirement.skill)))].sort(),
    [postings]
  )

  const openShortlist = async (opportunityId) => {
    setLoading(true)
    try {
      const data = await apiGet(`/api/opportunities/${opportunityId}/shortlist`)
      setShortlist(data)
      setPipeline(null)
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setLoading(false)
    }
  }

  const openPipeline = async (opportunity) => {
    setLoading(true)
    try {
      const data = await apiGet(`/api/opportunities/${opportunity.id}/applications`)
      setPipeline({ opportunity, applications: data.applications || [] })
      setShortlist(null)
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setLoading(false)
    }
  }

  const moveStage = async (application, status) => {
    try {
      const data = await apiPost(`/api/applications/${application.id}/stage`, { status })
      toast(`#${application.id} ${application.name} → ${data.application.status}`, 'ok')
      await openPipeline(pipeline.opportunity)
      reload()
    } catch (error) {
      toast(error.message, 'err')
    }
  }

  const updateRequirement = (index, patch) => {
    setForm((current) => ({
      ...current,
      requirements: current.requirements.map((requirement, itemIndex) =>
        itemIndex === index ? { ...requirement, ...patch } : requirement
      )
    }))
  }

  const submitPosting = async () => {
    if (!(lockedOrg || form.organization.trim()) || !form.title.trim()) {
      toast('Company and role title are required', 'err')
      return
    }
    setSaving(true)
    try {
      const data = await apiPost('/api/opportunities', {
        organization: (lockedOrg || form.organization).trim(),
        title: form.title.trim(),
        type: form.type,
        location: form.location,
        stipend: Number(form.stipend) || 0,
        requirements: form.requirements
          .filter((requirement) => requirement.skill.trim())
          .map((requirement) => ({
            skill: requirement.skill.trim(),
            level: Number(requirement.level) || 60,
            weight: Number(requirement.weight) || 1
          }))
      })
      toast(`${data.opportunity.id} published · ${data.topMatches.length} instant matches`, 'ok')
      setComposer(false)
      setForm((current) => ({ ...current, title: '' }))
      await reload()
      refreshStudents?.()
      openShortlist(data.opportunity.id)
    } catch (error) {
      toast(error.message, 'err')
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <Card
        right={
          <div className="row gap-sm">
            {lockedOrg ? (
              <span className="chip accent">
                <Icon name="building" size={13} /> {lockedOrg}
              </span>
            ) : (
              <select className="select" style={{ width: 210 }} value={org} onChange={(event) => setOrg(event.target.value)}>
                <option value="">All companies</option>
                {orgs.map((item) => (
                  <option key={item} value={item}>{item}</option>
                ))}
              </select>
            )}
            <button className="btn btn-primary btn-sm" onClick={() => setComposer(true)}>
              <Icon name="plus" size={15} /> Post opportunity
            </button>
          </div>
        }
        title="Live postings"
        sub="Each posting carries industry benchmarks with importance weights"
      >
        <div className="grid g-auto">
          {visible.map((opportunity) => (
            <div key={opportunity.id} className="card tight" style={{ background: 'rgba(9,14,28,0.55)' }}>
              <div className="between" style={{ alignItems: 'flex-start' }}>
                <div className="grow" style={{ minWidth: 0 }}>
                  <div className="row gap-sm" style={{ marginBottom: 5 }}>
                    <span className="chip accent">{opportunity.type}</span>
                    <span className="chip plain">{opportunity.id}</span>
                  </div>
                  <div style={{ fontWeight: 650, fontSize: 13.5 }} className="truncate">{opportunity.title}</div>
                  <div className="faint" style={{ fontSize: 11.5 }}>
                    {opportunity.organization} · {opportunity.location} · {money(opportunity.stipend)}
                  </div>
                </div>
                <span className={`chip ${opportunity.open ? 'good' : 'bad'}`}>{opportunity.open ? 'Open' : 'Closed'}</span>
              </div>

              <div className="row wrap gap-sm" style={{ margin: '10px 0' }}>
                {opportunity.requirements.map((requirement) => (
                  <span key={requirement.skill} className="chip plain" title={`weight ${requirement.weight}`}>
                    {requirement.skill} ≥ {requirement.level}
                  </span>
                ))}
              </div>

              <div className="row gap-sm">
                <button className="btn btn-sm btn-primary" onClick={() => openShortlist(opportunity.id)}>
                  <Icon name="target" size={14} /> Shortlist
                </button>
                <button className="btn btn-sm" onClick={() => openPipeline(opportunity)}>
                  <Icon name="file" size={14} /> Pipeline ({opportunity.applications})
                </button>
              </div>
            </div>
          ))}
          {visible.length === 0 && <Empty title="No postings for this company" text="Post one to start matching." />}
        </div>
      </Card>

      {loading && <Card><LoadingCard lines={4} /></Card>}

      {shortlist && (
        <Card
          title={`Ranked shortlist · ${shortlist.opportunity.id}`}
          sub={`${shortlist.opportunity.title} · ${shortlist.total} candidates ranked, ${shortlist.qualified} fully qualified`}
          right={
            <button className="btn btn-sm btn-ghost" onClick={() => setShortlist(null)}>
              <Icon name="x" size={14} /> Close
            </button>
          }
          flush
        >
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Candidate</th>
                  <th>Branch</th>
                  <th>CGPA</th>
                  <th>Match</th>
                  <th>Verdict</th>
                  <th>Explainable reason</th>
                </tr>
              </thead>
              <tbody>
                {shortlist.candidates.map((candidate, index) => (
                  <tr key={candidate.roll}>
                    <td className="faint">{index + 1}</td>
                    <td>
                      <div className="who" style={{ fontWeight: 600 }}>{candidate.name}</div>
                      <div className="faint mono">{candidate.roll}</div>
                    </td>
                    <td>{candidate.branch}</td>
                    <td className="num">{candidate.cgpa}</td>
                    <td style={{ minWidth: 116 }}>
                      <strong className="num">{candidate.score}%</strong>
                      <span className="bar-track" style={{ display: 'block', marginTop: 5, height: 5 }}>
                        <span
                          className={`bar-fill ${scoreTone(candidate.score)}`}
                          style={{ display: 'block', width: `${Math.max(2, candidate.score)}%` }}
                        />
                      </span>
                    </td>
                    <td><TierChip tier={candidate.tier} /></td>
                    <td className="subtle">{candidate.reason}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      {pipeline && (
        <Card
          title={`Hiring pipeline · ${pipeline.opportunity.id}`}
          sub={`${pipeline.opportunity.title} · ${pipeline.applications.length} applications`}
          right={
            <button className="btn btn-sm btn-ghost" onClick={() => setPipeline(null)}>
              <Icon name="x" size={14} /> Close
            </button>
          }
        >
          {pipeline.applications.length === 0 ? (
            <Empty icon="file" title="No applications yet" text="Students apply from their portal; they appear here instantly." />
          ) : (
            <div className="kanban">
              {STAGES.map((stage) => {
                const items = pipeline.applications.filter((application) => application.code === stage)
                return (
                  <div key={stage} className="kanban-col">
                    <h4>
                      {STAGE_LABEL[stage]} <span>{items.length}</span>
                    </h4>
                    {items.map((application) => (
                      <div key={application.id} className="kanban-card">
                        <div className="who" style={{ fontWeight: 600 }}>{application.name}</div>
                        <div className="meta">
                          {application.roll} · {application.score}% · {application.date}
                        </div>
                        <div className="kanban-actions">
                          {stage !== 'SELECTED' && stage !== 'REJECTED' && (
                            <button className="btn btn-sm btn-good" onClick={() => moveStage(application, 'NEXT')}>
                              Advance
                            </button>
                          )}
                          {stage !== 'REJECTED' && (
                            <button className="btn btn-sm btn-danger" onClick={() => moveStage(application, 'REJECTED')}>
                              Reject
                            </button>
                          )}
                          {stage === 'REJECTED' && (
                            <button className="btn btn-sm btn-ghost" onClick={() => moveStage(application, 'UNDER_REVIEW')}>
                              Reopen
                            </button>
                          )}
                        </div>
                      </div>
                    ))}
                    {items.length === 0 && <div className="faint" style={{ fontSize: 11.5 }}>empty</div>}
                  </div>
                )
              })}
            </div>
          )}
        </Card>
      )}

      {composer && (
        <Modal
          title="Post a new opportunity"
          sub="Benchmarks and weights decide how candidates are ranked"
          onClose={() => setComposer(false)}
          footer={
            <>
              <button className="btn btn-ghost" onClick={() => setComposer(false)}>Cancel</button>
              <button className="btn btn-primary" onClick={submitPosting} disabled={saving}>
                {saving ? 'Publishing…' : 'Publish & match'}
              </button>
            </>
          }
        >
          <div className="grid g-2">
            <div className="field">
              <label>Company</label>
              {lockedOrg ? (
                <div className="input" style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--muted)' }}>
                  <Icon name="building" size={14} /> {lockedOrg} (your account)
                </div>
              ) : (
                <>
                  <input
                    className="input"
                    list="org-list"
                    value={form.organization}
                    onChange={(event) => setForm({ ...form, organization: event.target.value })}
                    placeholder="AyurTech AI Labs"
                  />
                  <datalist id="org-list">
                    {orgs.map((item) => <option key={item} value={item} />)}
                  </datalist>
                </>
              )}
            </div>
            <div className="field">
              <label>Role title</label>
              <input
                className="input"
                value={form.title}
                onChange={(event) => setForm({ ...form, title: event.target.value })}
                placeholder="Backend Developer Intern"
              />
            </div>
            <div className="field">
              <label>Type</label>
              <select className="select" value={form.type} onChange={(event) => setForm({ ...form, type: event.target.value })}>
                <option value="INTERNSHIP">Internship</option>
                <option value="PLACEMENT">Placement / job</option>
                <option value="FACULTY_FDP">Faculty / FDP</option>
              </select>
            </div>
            <div className="field">
              <label>Location</label>
              <input
                className="input"
                value={form.location}
                onChange={(event) => setForm({ ...form, location: event.target.value })}
              />
            </div>
            <div className="field">
              <label>Stipend / month (Rs)</label>
              <input
                className="input"
                type="number"
                value={form.stipend}
                onChange={(event) => setForm({ ...form, stipend: event.target.value })}
              />
            </div>
          </div>

          <div className="divider" style={{ margin: '16px 0' }} />
          <div className="between" style={{ marginBottom: 8 }}>
            <div className="section-title">Skill requirements</div>
            <button
              className="btn btn-sm"
              onClick={() =>
                setForm((current) => ({
                  ...current,
                  requirements: [...current.requirements, { skill: skillPool[0] || 'Java', level: 60, weight: 1 }]
                }))
              }
            >
              <Icon name="plus" size={14} /> Add skill
            </button>
          </div>

          <div className="stack-8">
            {form.requirements.map((requirement, index) => (
              <div key={index} className="row gap-sm">
                <input
                  className="input"
                  style={{ flex: 2 }}
                  value={requirement.skill}
                  list="skill-list"
                  onChange={(event) => updateRequirement(index, { skill: event.target.value })}
                  placeholder="Java"
                />
                <input
                  className="input"
                  style={{ flex: 1 }}
                  type="number"
                  min="0"
                  max="100"
                  value={requirement.level}
                  onChange={(event) => updateRequirement(index, { level: event.target.value })}
                  title="Industry benchmark 0-100"
                />
                <input
                  className="input"
                  style={{ flex: 1 }}
                  type="number"
                  step="0.1"
                  min="0.1"
                  max="5"
                  value={requirement.weight}
                  onChange={(event) => updateRequirement(index, { weight: event.target.value })}
                  title="Importance weight"
                />
                <button
                  className="btn btn-sm btn-danger"
                  onClick={() =>
                    setForm((current) => ({
                      ...current,
                      requirements: current.requirements.filter((_, itemIndex) => itemIndex !== index)
                    }))
                  }
                >
                  <Icon name="x" size={14} />
                </button>
              </div>
            ))}
            <datalist id="skill-list">
              {skillPool.map((skill) => <option key={skill} value={skill} />)}
            </datalist>
          </div>
          <p className="faint" style={{ fontSize: 11.5, marginTop: 10 }}>
            Benchmark = minimum acceptable level (0–100). Weight = relative importance in the match formula.
          </p>
        </Modal>
      )}
    </>
  )
}

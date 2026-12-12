import { useEffect, useState } from 'react'
import Icon from '../components/Icons.jsx'
import { Card, Empty, LoadingCard, Stat, TierChip } from '../components/Ui.jsx'
import { Columns, Donut, Funnel, HBars, Ring } from '../components/Charts.jsx'
import { apiGet, money, scoreTone } from '../api'

export default function Dashboard({ students, opportunities, toast, go }) {
  const [overview, setOverview] = useState(null)
  const [drive, setDrive] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let alive = true
    setLoading(true)
    apiGet(`/api/analytics/overview${drive ? `?drive=${drive}` : ''}`)
      .then((data) => {
        if (!alive) return
        setOverview(data)
        if (!drive && data.drive?.id) setDrive(data.drive.id)
      })
      .catch((error) => toast(error.message, 'err'))
      .finally(() => alive && setLoading(false))
    return () => {
      alive = false
    }
  }, [drive, toast])

  if (loading && !overview) {
    return (
      <div className="grid g-2">
        <LoadingCard lines={5} />
        <LoadingCard lines={5} />
      </div>
    )
  }
  if (!overview) return <Empty title="No data yet" text="Seed the demo dataset or post an opportunity first." />

  const tiers = overview.tiers || {}
  const tierData = [
    { label: 'Ready', value: tiers['Ready'] || 0, color: '#34d399' },
    { label: 'Almost Ready', value: tiers['Almost Ready'] || 0, color: '#fbbf24' },
    { label: 'Needs Work', value: tiers['Needs Work'] || 0, color: '#fb7185' }
  ]
  const cohortTone = scoreTone(overview.cohortAverage)

  return (
    <>
      <section className="hero">
        <div className="hero-row">
          <div className="grow">
            <div className="row gap-sm" style={{ marginBottom: 10 }}>
              <span className="chip accent">
                <Icon name="target" size={13} /> SIH26044 · Ministry of Ayush
              </span>
              <span className="chip plain">Smart Automation</span>
            </div>
            <h2>Skills mapped. Gaps quantified. Offers explained.</h2>
            <p>
              Every score you see is a weighted comparison of a student's assessed skills against the industry
              benchmark of a live posting. No black box: each match ships with the per-skill evidence behind it.
            </p>
            <div className="hero-actions">
              <button className="btn btn-primary" onClick={() => go('student')}>
                <Icon name="user" size={16} /> Open student portal
              </button>
              <button className="btn" onClick={() => go('assessment')}>
                <Icon name="quiz" size={16} /> Take the assessment
              </button>
              <button className="btn btn-ghost" onClick={() => go('officer')}>
                <Icon name="chart" size={16} /> Institution dashboard
              </button>
            </div>
          </div>
          <div className="center" style={{ gap: 8 }}>
            <Ring value={overview.cohortAverage} size={126} thickness={11} tone={cohortTone} />
            <span className="subtle" style={{ fontSize: 11.5 }}>Cohort readiness · {overview.drive?.id}</span>
          </div>
        </div>
      </section>

      <div className="grid g-4">
        <Stat label="Students tracked" value={students.length} hint="across 4 branches" icon="users" />
        <Stat label="Open postings" value={overview.totals?.openPostings ?? 0} hint={`${overview.totals?.postings ?? 0} total`} icon="briefcase" />
        <Stat label="Applications" value={overview.totals?.applications ?? 0} hint={`${overview.conversion}% reaching interview+`} icon="file" />
        <Stat
          label="Cohort readiness"
          value={`${overview.cohortAverage}%`}
          hint={`vs ${overview.drive?.title ?? 'focus drive'}`}
          icon="target"
          tone={cohortTone === 'good' ? 'good' : cohortTone === 'warn' ? 'warn' : 'bad'}
        />
      </div>

      <div className="grid g-3">
        <Card title="Readiness tiers" sub="Who can be interviewed today">
          <Donut data={tierData} />
          <div className="divider" style={{ margin: '14px 0' }} />
          <div className="subtle" style={{ fontSize: 12 }}>
            Ready ≥ 80% · Almost Ready ≥ 60% · below that needs intervention before the drive.
          </div>
        </Card>

        <Card
          title="Branch comparison"
          sub="Average readiness against the focus drive"
          right={
            <select className="select" style={{ width: 190 }} value={drive} onChange={(event) => setDrive(event.target.value)}>
              {(overview.drives || []).map((item) => (
                <option key={item.id} value={item.id}>
                  {item.id} · {item.title.slice(0, 24)}
                </option>
              ))}
            </select>
          }
        >
          <Columns
            items={(overview.branches || []).map((branch) => ({
              label: branch.branch,
              value: branch.avgReadiness,
              tone: scoreTone(branch.avgReadiness)
            }))}
            suffix="%"
          />
        </Card>

        <Card title="Skill shortage heatmap" sub="Average points short of the benchmark">
          <HBars
            items={(overview.shortages || []).map((shortage) => ({
              label: shortage.skill,
              value: shortage.avgDeficit,
              tone: shortage.avgDeficit > 15 ? 'bad' : shortage.avgDeficit > 7 ? 'warn' : 'good',
              display: `+${shortage.avgDeficit}`
            }))}
          />
          <div className="divider" style={{ margin: '14px 0' }} />
          <div className="subtle" style={{ fontSize: 12 }}>
            High deficit + many students short = the next workshop the placement cell should fund.
          </div>
        </Card>
      </div>

      <div className="grid g-2">
        <Card title={`Top candidates for ${overview.drive?.id ?? ''}`} sub="Ranked by weighted skill match">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Student</th>
                  <th>Branch</th>
                  <th>Match</th>
                  <th>Why</th>
                </tr>
              </thead>
              <tbody>
                {(overview.topStudents || []).map((student, index) => (
                  <tr key={student.roll}>
                    <td className="faint">{index + 1}</td>
                    <td>
                      <div className="who" style={{ fontWeight: 600 }}>{student.name}</div>
                      <div className="faint mono">{student.roll}</div>
                    </td>
                    <td>{student.branch}</td>
                    <td>
                      <div className="row gap-sm nowrap">
                        <strong className="num">{student.score}%</strong>
                        <TierChip tier={student.tier} />
                      </div>
                      <span className="bar-track" style={{ display: 'block', marginTop: 5, height: 5 }}>
                        <span
                          className={`bar-fill ${scoreTone(student.score)}`}
                          style={{ display: 'block', width: `${student.score}%` }}
                        />
                      </span>
                    </td>
                    <td className="subtle">{student.reason}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>

        <div className="stack-14">
          <Card title="Hiring funnel" sub={`${overview.conversion}% of applications reach interview or better`}>
            <Funnel items={overview.funnel || []} />
          </Card>

          <Card
            title="Live postings"
            sub={`${opportunities.length} shared by industry`}
            right={
              <button className="btn btn-sm btn-ghost" onClick={() => go('recruiter')}>
                Open industry portal <Icon name="arrowRight" size={14} />
              </button>
            }
          >
            <div className="stack-8">
              {opportunities.slice(0, 4).map((opportunity) => (
                <div key={opportunity.id} className="between" style={{ gap: 12 }}>
                  <div className="grow" style={{ minWidth: 0 }}>
                    <div style={{ fontSize: 13, fontWeight: 600 }} className="truncate">
                      {opportunity.title}
                    </div>
                    <div className="faint" style={{ fontSize: 11.5 }}>
                      {opportunity.organization} · {opportunity.location} · {money(opportunity.stipend)}
                    </div>
                  </div>
                  <span className="chip plain">{opportunity.requirements.length} skills</span>
                  <span className={`chip ${opportunity.open ? 'good' : 'bad'}`}>{opportunity.open ? 'Open' : 'Closed'}</span>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>
    </>
  )
}

# SIH 2026 — Problem Statement SIH26044

**Title:** Portal for Academia–Industry collaboration for Skill Mapping, Internships and Placement Support System
**Organisation:** Ministry of Ayush · Department: All India Institute of Ayurveda (AIIA)
**Category:** Software · **Theme:** Smart Automation
**Source:** official SIH 2026 problem statement list — <https://www.sih.gov.in/sih2026PS> (PS ID `SIH26044`)

---

## Background (as published)

A significant gap exists between the skills acquired in academic institutions and the competencies expected by industries. Students often struggle to identify the skills required for their desired career paths, while industries face challenges in finding candidates with the right skill sets. Academicians have limited visibility into industry internship opportunities that could give them practical exposure and align teaching with current industry practice. There is a need for a unified platform that connects students, industries and academicians.

## Key features asked for

1. **Skill assessment** — students complete a questionnaire (technical + soft skills) shared by industry; the system generates a skill profile and identifies strengths and gaps against current industry requirements.
2. **Skill mapping** — recommend relevant industries, job roles and skill-development programmes based on the assessment.
3. **Internship & job opportunities** — industries post internships, projects, apprenticeships and entry-level openings with required skills; students get recommendations and apply directly.
4. **Industry learning programmes** — companies publish training, certification courses, workshops and mentorship initiatives.
5. **Search, apply and track** internship/placement opportunities from a single platform.
6. **Dedicated portal for academicians** — faculty internships, industrial training, FDPs, consultancy and collaborative research.
7. **Collaboration** — mentorship, workshops, guest lectures, innovation challenges, live industry projects.
8. **Institutional dashboards** — monitor student skill development, internship participation and placement progress.
9. **Student digital portfolio** — verified skills, certifications, projects, internships and achievements.

## Expected solution (lifecycle coverage)

* **Skill development:** assessment and aptitude tests, skill profiling and gap identification, personalised learning recommendations, career guidance, digital portfolio.
* **Internship:** centralized posting, profile-based matching, application tracking, faculty/FDP opportunities, progress tracking and mentor feedback.
* **Placement:** industry posting portal, recommendation engine, skill-compatibility shortlisting, application tracking and recruitment management, analytics and reporting dashboards.
* **Platform:** role-based access for students, academicians, industries and institutions; secure document management; collaboration features; integrations; comprehensive analytics.

---

## How this Java prototype answers it

| PS requirement | Implementation |
|---|---|
| Skill assessment questionnaire → profile | `AssessmentService` (8 questions, 0–4 band → 0–100), student menu option 2 |
| Strengths and gaps vs industry | `SkillMatchEngine` + `SkillGap` (Strong / Moderate / Priority), option 4 |
| Recommend roles and learning programmes | options 3 and 8, `RecommendationService` catalogue |
| Industry posts opportunities with required skills | recruiter menu option 1 (`SkillRequirement` with weights) |
| Skill-compatibility shortlisting | recruiter menu option 3 (`SkillMatchEngine.rank`) |
| Apply + application tracking | options 6/7, `ApplicationStatus.next()` pipeline |
| Faculty internships / FDPs | `OpportunityType.FACULTY_FDP`, seeded posting OPP-005 |
| Institutional dashboard and analytics | officer menu 1–4, `AnalyticsService` (branch readiness, shortage heatmap, funnel) |
| Reporting | `ReportService` → `reports/placement_readiness.csv`, `reports/dashboard.html` |
| Digital portfolio / verified skills | skill profile screen + certifications on `Student` |
| Role-based access | three separate role menus in `ConsoleApp` |

**Differentiator to say out loud in front of a jury:** the match score is a *deterministic weighted formula* with per-skill evidence attached (`min(student, required) × weight`), not an opaque ML model. Every shortlist line can be justified to a student, an auditor or an accreditation committee — which is the criticism the statement raises about existing portals.

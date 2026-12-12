package com.skillbridge.service;

import java.util.ArrayList;
import java.util.List;

/** Weighted compatibility score plus the evidence behind it. */
public class MatchResult {
    private final double score;
    private final List<SkillGap> gaps;

    public MatchResult(double score, List<SkillGap> gaps) {
        this.score = score;
        this.gaps = new ArrayList<>(gaps);
    }

    public double getScore() {
        return score;
    }

    public List<SkillGap> getGaps() {
        return gaps;
    }

    /** True when every benchmark of the posting is met. */
    public boolean isFullyQualified() {
        for (SkillGap gap : gaps) {
            if (gap.status() != GapStatus.STRONG) {
                return false;
            }
        }
        return true;
    }

    public List<SkillGap> gapsByStatus(GapStatus status) {
        List<SkillGap> result = new ArrayList<>();
        for (SkillGap gap : gaps) {
            if (gap.status() == status) {
                result.add(gap);
            }
        }
        return result;
    }

    public String oneLineReason() {
        if (gaps.isEmpty()) {
            return "no skill requirements posted";
        }
        if (isFullyQualified()) {
            SkillGap tightest = gaps.get(0);
            for (SkillGap gap : gaps) {
                if (gap.surplus() < tightest.surplus()) {
                    tightest = gap;
                }
            }
            return "meets all " + gaps.size() + " benchmarks, tightest margin on "
                    + tightest.getSkillName() + " (+" + tightest.surplus() + ")";
        }
        SkillGap top = gaps.get(0);
        if (top.status() == GapStatus.STRONG) {
            return "meets every benchmark, strongest on " + top.getSkillName();
        }
        return "biggest gap in " + top.getSkillName() + " (" + top.deficit() + " points short)";
    }
}

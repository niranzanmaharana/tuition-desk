package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
/**
 * Month-over-month change for a metric.
 * positiveIsGood=false for metrics where a drop is better (e.g. pending).
 */
@Getter
@Setter
@NoArgsConstructor
public class DashboardTrendResponseView {
    private double current;
    private double previous;
    private double delta;
    /** null when previous is zero and current is also zero; otherwise percent change. */
    private Double percentChange;
    private boolean positiveIsGood = true;

    public DashboardTrendResponseView(double current, double previous, boolean positiveIsGood) {
        this.current = current;
        this.previous = previous;
        this.delta = current - previous;
        this.positiveIsGood = positiveIsGood;
        if (previous == 0d) {
            this.percentChange = current == 0d ? 0d : 100d;
        } else {
            this.percentChange = (delta / previous) * 100d;
        }
    }

}

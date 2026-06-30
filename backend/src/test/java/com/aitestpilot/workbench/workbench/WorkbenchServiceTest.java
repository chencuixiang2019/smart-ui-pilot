package com.aitestpilot.workbench.workbench;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkbenchServiceTest {

    @Test
    void returnsPrototypeDashboardSummary() {
        WorkbenchSummary summary = new WorkbenchService().getSummary();

        assertThat(summary.getProcessFlow()).hasSize(7);
        assertThat(summary.getMetrics()).hasSize(5);
        assertThat(summary.getExecutionQueue()).hasSize(4);
        assertThat(summary.getQualityRisk().getFailureTop5())
                .extracting(WorkbenchSummary.FailureItem::getName)
                .containsExactly("输入用户名", "登录按钮", "搜索商品", "加入购物车", "支付流程");
    }
}

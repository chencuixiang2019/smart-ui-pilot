package com.aitestpilot.workbench.workbench;

import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
public class WorkbenchService {

    public WorkbenchSummary getSummary() {
        return new WorkbenchSummary(
                navItems(),
                processFlow(),
                metrics(),
                executionQueue(),
                qualityRisk()
        );
    }

    private java.util.List<WorkbenchSummary.NavItem> navItems() {
        return Arrays.asList(
                new WorkbenchSummary.NavItem("dashboard", "工作台", "⌂", 8, true),
                new WorkbenchSummary.NavItem("recording", "录制中心", "●", 89, false),
                new WorkbenchSummary.NavItem("dsl", "DSL 设计器", "{ }", 72, false),
                new WorkbenchSummary.NavItem("scenario", "场景编排", "◇", 16, false),
                new WorkbenchSummary.NavItem("data", "数据管理", "▦", 5, false),
                new WorkbenchSummary.NavItem("assertion", "断言中心", "✓", 28, false),
                new WorkbenchSummary.NavItem("execution", "执行中心", "▶", 35, false),
                new WorkbenchSummary.NavItem("healing", "AI 自愈", "✦", 4, false),
                new WorkbenchSummary.NavItem("report", "报告中心", "▤", 12, false),
                new WorkbenchSummary.NavItem("settings", "系统设置", "⚙", 3, false)
        );
    }

    private java.util.List<WorkbenchSummary.ProcessStep> processFlow() {
        return Arrays.asList(
                new WorkbenchSummary.ProcessStep("recording", "录制", "支持手动操作录制和 AI 录制，沉淀步骤、关键截图和 DOM 快照。", "recording"),
                new WorkbenchSummary.ProcessStep("dsl", "转 DSL", "清洗步骤并生成标准化脚本资产。", "dsl"),
                new WorkbenchSummary.ProcessStep("scenario", "编排", "组合脚本、条件、循环和并行流程。", "scenario"),
                new WorkbenchSummary.ProcessStep("data", "数据", "绑定环境变量、账号池和数据集。", "data"),
                new WorkbenchSummary.ProcessStep("execution", "执行", "发起即时、定时或回归任务。", "execution"),
                new WorkbenchSummary.ProcessStep("healing", "自愈", "分析失败原因并生成修复建议。", "healing"),
                new WorkbenchSummary.ProcessStep("report", "报告", "输出质量趋势和失败分布。", "report")
        );
    }

    private java.util.List<WorkbenchSummary.Metric> metrics() {
        return Arrays.asList(
                new WorkbenchSummary.Metric("录制资产", "89", "含 3 条 AI 录制", "blue"),
                new WorkbenchSummary.Metric("有效 DSL", "72", "校验通过率 95.4%", "green"),
                new WorkbenchSummary.Metric("场景数量", "16", "覆盖 5 个业务域", "cyan"),
                new WorkbenchSummary.Metric("失败任务", "4", "2 条待 AI 复核", "red"),
                new WorkbenchSummary.Metric("整体通过率", "87.28%", "较昨日下降 2.1%", "orange")
        );
    }

    private java.util.List<WorkbenchSummary.ExecutionTask> executionQueue() {
        return Arrays.asList(
                new WorkbenchSummary.ExecutionTask("登录回归测试", "用户登录场景", "test", "运行中", "run", "10:30", "查看", "execution"),
                new WorkbenchSummary.ExecutionTask("下单流程测试", "下单支付", "test", "已完成", "ok", "10:12", "报告", "report"),
                new WorkbenchSummary.ExecutionTask("搜索商品测试", "搜索商品", "test", "失败", "bad", "09:58", "自愈", "healing"),
                new WorkbenchSummary.ExecutionTask("会员中心测试", "会员资料", "staging", "已完成", "ok", "09:24", "复盘", "execution")
        );
    }

    private WorkbenchSummary.QualityRisk qualityRisk() {
        return new WorkbenchSummary.QualityRisk(
                Arrays.asList(
                        new WorkbenchSummary.DistributionItem("通过", 398, "#16a34a"),
                        new WorkbenchSummary.DistributionItem("失败", 58, "#ef4444"),
                        new WorkbenchSummary.DistributionItem("待复核", 18, "#f97316")
                ),
                Arrays.asList(
                        new WorkbenchSummary.FailureItem("输入用户名", 18, 90),
                        new WorkbenchSummary.FailureItem("登录按钮", 15, 75),
                        new WorkbenchSummary.FailureItem("搜索商品", 8, 40),
                        new WorkbenchSummary.FailureItem("加入购物车", 7, 35),
                        new WorkbenchSummary.FailureItem("支付流程", 5, 25)
                ),
                87.28,
                18
        );
    }
}

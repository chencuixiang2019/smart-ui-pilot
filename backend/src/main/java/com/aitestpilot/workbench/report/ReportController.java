package com.aitestpilot.workbench.report;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.data.DataManagementService;
import com.aitestpilot.workbench.data.TestApplication;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;
    private final DataManagementService dataManagementService;
    private final ApplicationScopeGuard applicationScopeGuard;

    public ReportController(ReportService reportService, DataManagementService dataManagementService,
                            ApplicationScopeGuard applicationScopeGuard) {
        this.reportService = reportService;
        this.dataManagementService = dataManagementService;
        this.applicationScopeGuard = applicationScopeGuard;
    }

    @GetMapping(value = "/overview", produces = "application/json;charset=UTF-8")
    public ApiResponse<ReportOverview> overview(@RequestParam(value = "dateRange", required = false) String dateRange,
                                                @RequestParam(value = "appId", required = false) String appId,
                                                @RequestParam(value = "envId", required = false) String envId,
                                                @RequestParam(value = "scenarioId", required = false) String scenarioId,
                                                @RequestParam(value = "status", required = false) String status) {
        List<String> applicationIds = reportApplicationIds(appId);
        ReportOverview overview = reportService.overview(dateRange, appId, envId, scenarioId, status, applicationIds);
        if (overview.filterOptions != null) {
            overview.filterOptions.appOptions = scopedApplicationOptions(overview.filterOptions.appOptions);
        }
        return ApiResponse.ok(overview);
    }

    @GetMapping(value = "/trends", produces = "application/json;charset=UTF-8")
    public ApiResponse<ReportTrendSummary> trends(@RequestParam(value = "dateRange", required = false) String dateRange,
                                                  @RequestParam(value = "appId", required = false) String appId,
                                                  @RequestParam(value = "envId", required = false) String envId,
                                                  @RequestParam(value = "scenarioId", required = false) String scenarioId,
                                                  @RequestParam(value = "status", required = false) String status) {
        return ApiResponse.ok(reportService.trends(dateRange, appId, envId, scenarioId, status,
                reportApplicationIds(appId)));
    }

    @GetMapping(value = "/failures", produces = "application/json;charset=UTF-8")
    public ApiResponse<ReportFailureSummary> failures(@RequestParam(value = "dateRange", required = false) String dateRange,
                                                      @RequestParam(value = "appId", required = false) String appId,
                                                      @RequestParam(value = "envId", required = false) String envId,
                                                      @RequestParam(value = "scenarioId", required = false) String scenarioId,
                                                      @RequestParam(value = "status", required = false) String status) {
        return ApiResponse.ok(reportService.failures(dateRange, appId, envId, scenarioId, status,
                reportApplicationIds(appId)));
    }

    @GetMapping(value = "/list", produces = "application/json;charset=UTF-8")
    public ApiResponse<ReportListSummary> list(@RequestParam(value = "appId", required = false) String appId,
                                               @RequestParam(value = "envId", required = false) String envId,
                                               @RequestParam(value = "scenarioId", required = false) String scenarioId,
                                               @RequestParam(value = "status", required = false) String status) {
        ReportListSummary summary = reportService.listReports(appId, envId, scenarioId, status,
                reportApplicationIds(appId));
        if (summary.filterOptions != null) {
            summary.filterOptions.appOptions = scopedApplicationOptions(summary.filterOptions.appOptions);
        }
        return ApiResponse.ok(summary);
    }

    @GetMapping(value = "/{reportId}", produces = "application/json;charset=UTF-8")
    public ApiResponse<AllureReportDetail> detail(@PathVariable("reportId") String reportId) {
        AllureReportDetail detail = reportService.detail(reportId);
        if (applicationScopeGuard.isSecurityEnabled() && detail != null && detail.appId != null) {
            applicationScopeGuard.requireAccess(detail.appId);
        }
        return ApiResponse.ok(detail);
    }

    @PostMapping(value = "/export", produces = "application/json;charset=UTF-8")
    public ApiResponse<ReportExportResult> export(@RequestBody(required = false) ReportExportRequest request) {
        reportApplicationIds(request == null ? null : request.appId);
        return ApiResponse.ok(reportService.export(request));
    }

    private List<String> reportApplicationIds(String appId) {
        if (!applicationScopeGuard.isSecurityEnabled()) return null;
        if (appId != null && !appId.trim().isEmpty() && !"all".equalsIgnoreCase(appId.trim())) {
            applicationScopeGuard.requireAccess(appId);
            return Collections.singletonList(appId.trim());
        }
        if (applicationScopeGuard.hasAllApplications()) return null;
        return applicationScopeGuard.authorizedApplicationIds();
    }

    private List<ReportOption> scopedApplicationOptions(List<ReportOption> options) {
        List<ReportOption> scoped = new ArrayList<ReportOption>();
        if (options != null) {
            for (ReportOption option : options) {
                if (option != null && ("all".equals(option.value) || applicationScopeGuard.canAccess(option.value))) {
                    scoped.add(option);
                }
            }
        }
        if (!applicationScopeGuard.hasAllApplications()) {
            for (TestApplication application : applicationScopeGuard.filter(
                    dataManagementService.applications(), TestApplication::getValue)) {
                boolean present = false;
                for (ReportOption option : scoped) {
                    if (application.getValue().equals(option.value)) {
                        present = true;
                        break;
                    }
                }
                if (!present) scoped.add(new ReportOption(application.getValue(), application.getLabel()));
            }
        }
        return scoped;
    }
}

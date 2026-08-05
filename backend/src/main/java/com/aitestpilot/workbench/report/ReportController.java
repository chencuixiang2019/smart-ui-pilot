package com.aitestpilot.workbench.report;

import com.aitestpilot.workbench.common.ApiResponse;
import com.aitestpilot.workbench.data.DataManagementService;
import com.aitestpilot.workbench.data.TestApplication;
import com.aitestpilot.workbench.security.ApplicationScopeGuard;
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

    @GetMapping("/overview")
    public ApiResponse<ReportOverview> overview(@RequestParam(required = false) String dateRange,
                                                @RequestParam(required = false) String appId,
                                                @RequestParam(required = false) String envId,
                                                @RequestParam(required = false) String scenarioId,
                                                @RequestParam(required = false) String status) {
        List<String> applicationIds = reportApplicationIds(appId);
        ReportOverview overview = reportService.overview(dateRange, appId, envId, scenarioId, status, applicationIds);
        if (overview.filterOptions != null) {
            overview.filterOptions.appOptions = scopedApplicationOptions(overview.filterOptions.appOptions);
        }
        return ApiResponse.ok(overview);
    }

    @GetMapping("/trends")
    public ApiResponse<ReportTrendSummary> trends(@RequestParam(required = false) String dateRange,
                                                  @RequestParam(required = false) String appId,
                                                  @RequestParam(required = false) String envId,
                                                  @RequestParam(required = false) String scenarioId,
                                                  @RequestParam(required = false) String status) {
        return ApiResponse.ok(reportService.trends(dateRange, appId, envId, scenarioId, status,
                reportApplicationIds(appId)));
    }

    @GetMapping("/failures")
    public ApiResponse<ReportFailureSummary> failures(@RequestParam(required = false) String dateRange,
                                                      @RequestParam(required = false) String appId,
                                                      @RequestParam(required = false) String envId,
                                                      @RequestParam(required = false) String scenarioId,
                                                      @RequestParam(required = false) String status) {
        return ApiResponse.ok(reportService.failures(dateRange, appId, envId, scenarioId, status,
                reportApplicationIds(appId)));
    }

    @PostMapping("/export")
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

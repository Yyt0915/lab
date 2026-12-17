package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.common.UserCtx;
import com.rsp.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAuthority('report:self')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** P06/P07 掌握度 + 错题本 */
    @GetMapping("/me")
    public Map<String, Object> me() {
        return R.ok(reportService.me(UserCtx.id()));
    }
}

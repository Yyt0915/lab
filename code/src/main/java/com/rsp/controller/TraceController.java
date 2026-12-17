package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.service.ReportService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/trace")
public class TraceController {

    private final ReportService reportService;

    public TraceController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** P08 知识溯源 */
    @GetMapping("/questions/{questionId}")
    public Map<String, Object> trace(@PathVariable Long questionId) {
        return R.ok(reportService.trace(questionId));
    }
}

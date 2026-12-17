package com.rsp.service;

import com.rsp.mapper.ReportMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final ReportMapper reportMapper;

    public ReportService(ReportMapper reportMapper) {
        this.reportMapper = reportMapper;
    }

    public Map<String, Object> me(Long userId) {
        List<Map<String, Object>> wrong = reportMapper.wrongByUser(userId);
        List<Map<String, Object>> mastery = reportMapper.masteryByUser(userId);
        return Map.of("wrong", wrong == null ? new ArrayList<>() : wrong,
                "mastery", mastery == null ? new ArrayList<>() : mastery);
    }

    public List<Map<String, Object>> trace(Long questionId) {
        return reportMapper.traceByQuestion(questionId);
    }
}

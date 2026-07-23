package com.growthradar.audit;

import java.util.List;

/**
 * Structured output record that Spring AI's BeanOutputConverter maps the LLM JSON response into.
 */
public record LlmAuditResult(
        int opportunityScore,
        String opportunityTier,
        String summary,
        List<String> issuesFound,
        List<String> strengths
) {}

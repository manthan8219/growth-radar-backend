package com.growthradar.common.constants;

public final class Constants {

    private Constants() {}

    // API versioning
    public static final String API_V1 = "/v1";

    // Pagination defaults
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    // Campaign limits
    public static final int MAX_BUSINESSES_PER_CAMPAIGN = 10_000;
    public static final int MAX_KEYWORDS_PER_CAMPAIGN = 10;
    public static final int MAX_LOCATIONS_PER_CAMPAIGN = 5;

    // Scoring thresholds
    public static final int SCORE_HIGH_THRESHOLD = 70;
    public static final int SCORE_MEDIUM_THRESHOLD = 40;
    public static final int SCORE_MAX = 100;
    public static final int SCORE_MIN = 0;

    // Temporal task queues
    public static final String CAMPAIGN_TASK_QUEUE = "CAMPAIGN_TASK_QUEUE";
    public static final String DISCOVERY_TASK_QUEUE = "DISCOVERY_TASK_QUEUE";
    public static final String AUDIT_TASK_QUEUE = "AUDIT_TASK_QUEUE";

    // Workflow IDs
    public static final String CAMPAIGN_WORKFLOW_ID_PREFIX = "campaign-workflow-";

    // Date formats
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String DATETIME_FORMAT = "yyyy-MM-dd'T'HH:mm:ss'Z'";

    // HTTP headers
    public static final String HEADER_WORKSPACE_ID = "X-Workspace-Id";
    public static final String HEADER_REQUEST_ID = "X-Request-Id";
}

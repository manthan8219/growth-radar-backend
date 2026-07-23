package com.growthradar.campaign.domain;

/**
 * Lifecycle states for a Campaign aggregate.
 *
 * <p>Valid transitions (enforced by {@link Campaign} domain methods):
 * <pre>
 *   DRAFT ──start()──▶ RUNNING ──pause()──▶ PAUSED ──resume()──▶ RUNNING
 *     │                  │                    │
 *     │              complete()           complete()
 *     │                  │                    │
 *     │                  ▼                    ▼
 *     │              COMPLETED           COMPLETED
 *     │
 *   cancel()  ──▶  CANCELLED   (from DRAFT, RUNNING, PAUSED)
 *   fail()    ──▶  FAILED      (from RUNNING, PAUSED)
 * </pre>
 */
public enum CampaignStatus {

    /** Campaign is being configured; not yet submitted. */
    DRAFT,

    /** Campaign has been created and awaiting start. Reserved for future multi-step creation. */
    CREATED,

    /** Campaign workflow is actively running. */
    RUNNING,

    /** Campaign has been paused by the user. */
    PAUSED,

    /** All workflow steps completed successfully. */
    COMPLETED,

    /** Workflow encountered an unrecoverable error. */
    FAILED,

    /** Campaign was cancelled by the user. */
    CANCELLED
}

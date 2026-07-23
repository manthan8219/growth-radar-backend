package com.growthradar.campaign.domain;

import com.growthradar.campaign.enums.DiscoveryProvider;
import com.growthradar.campaign.exception.InvalidCampaignStateException;
import com.growthradar.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;

/**
 * Campaign — the aggregate root of the campaign bounded context.
 *
 * <p><strong>Design decisions:</strong>
 * <ul>
 *   <li>No public setters for domain state (status, startedAt, completedAt).
 *       All state changes go through explicit domain methods.</li>
 *   <li>Created only via the {@link #create} static factory; never via {@code new Campaign()}
 *       from outside this class.</li>
 *   <li>Invariants are enforced inside the entity; the service layer only orchestrates.</li>
 * </ul>
 *
 * <p><strong>State machine:</strong>
 * <pre>
 *   DRAFT ──start()──▶ RUNNING ──pause()──▶ PAUSED
 *     │                   │                   │
 *     │               complete()          resume() ──▶ RUNNING
 *     │                   │
 *   cancel()           COMPLETED
 *     │
 *  CANCELLED
 *
 *  fail()  ──▶  FAILED  (from RUNNING or PAUSED)
 * </pre>
 */
@Getter
@Entity
@Table(name = "campaign")
public class Campaign extends BaseEntity {

    // ── Core identity ──────────────────────────────────────────────

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // ── Value object — search criteria ────────────────────────────

    @Embedded
    private CampaignCriteria criteria;

    // ── Lifecycle state ───────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private CampaignStatus status;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    // ── Operational / workflow fields ─────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(name = "discovery_provider", nullable = false, length = 50)
    private DiscoveryProvider discoveryProvider;

    /** Temporal workflow ID assigned when the campaign workflow starts. */
    @Column(name = "workflow_id")
    private String workflowId;

    @Column(name = "discovered_count", nullable = false)
    private int discoveredCount = 0;

    @Column(name = "audited_count", nullable = false)
    private int auditedCount = 0;

    @Column(name = "scored_count", nullable = false)
    private int scoredCount = 0;

    // ── JPA lifecycle ─────────────────────────────────────────────

    /** Required by JPA. Not for business use — use {@link #create} instead. */
    protected Campaign() {}

    // ── Static factory ────────────────────────────────────────────

    /**
     * Creates a new Campaign in {@link CampaignStatus#DRAFT} state.
     *
     * @param name               human-readable campaign name
     * @param description        optional description
     * @param criteria           search criteria (non-null)
     * @param discoveryProvider  which provider will run discovery; defaults to MOCK if null
     * @return a new Campaign ready to be persisted
     */
    public static Campaign create(
            String name,
            String description,
            CampaignCriteria criteria,
            DiscoveryProvider discoveryProvider) {

        Campaign c = new Campaign();
        c.name              = Objects.requireNonNull(name, "Campaign name must not be null");
        c.description       = description;
        c.criteria          = Objects.requireNonNull(criteria, "Campaign criteria must not be null");
        c.discoveryProvider = discoveryProvider != null ? discoveryProvider : DiscoveryProvider.GOOGLE_PLACES;
        c.status            = CampaignStatus.DRAFT;
        c.discoveredCount   = 0;
        c.auditedCount      = 0;
        c.scoredCount       = 0;
        return c;
    }

    // ── Domain methods — state transitions ────────────────────────

    /**
     * Starts the campaign. Valid from DRAFT or PAUSED.
     * Sets {@link #startedAt} on first call.
     */
    public void start() {
        requireOneOf(EnumSet.of(CampaignStatus.DRAFT, CampaignStatus.PAUSED), "start");
        this.status = CampaignStatus.RUNNING;
        if (this.startedAt == null) {
            this.startedAt = Instant.now();
        }
    }

    /**
     * Pauses a running campaign. Valid only from RUNNING.
     */
    public void pause() {
        requireOneOf(EnumSet.of(CampaignStatus.RUNNING), "pause");
        this.status = CampaignStatus.PAUSED;
    }

    /**
     * Resumes a paused campaign. Valid only from PAUSED.
     */
    public void resume() {
        requireOneOf(EnumSet.of(CampaignStatus.PAUSED), "resume");
        this.status = CampaignStatus.RUNNING;
    }

    /**
     * Marks the campaign as successfully completed. Valid from RUNNING or PAUSED.
     * Sets {@link #completedAt}.
     */
    public void complete() {
        requireOneOf(EnumSet.of(CampaignStatus.RUNNING, CampaignStatus.PAUSED), "complete");
        this.status      = CampaignStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    /**
     * Marks the campaign as failed due to an unrecoverable error. Valid from RUNNING or PAUSED.
     * Sets {@link #completedAt}.
     */
    public void fail() {
        requireOneOf(EnumSet.of(CampaignStatus.RUNNING, CampaignStatus.PAUSED), "fail");
        this.status      = CampaignStatus.FAILED;
        this.completedAt = Instant.now();
    }

    /**
     * Cancels the campaign. Valid from DRAFT, RUNNING, or PAUSED.
     * Sets {@link #completedAt}.
     */
    public void cancel() {
        requireOneOf(
            EnumSet.of(CampaignStatus.DRAFT, CampaignStatus.RUNNING, CampaignStatus.PAUSED),
            "cancel");
        this.status      = CampaignStatus.CANCELLED;
        this.completedAt = Instant.now();
    }

    // ── Domain mutations (non-state) ──────────────────────────────

    /**
     * Updates the display name. Only permitted while the campaign is in DRAFT state.
     */
    public void updateName(String name) {
        requireOneOf(EnumSet.of(CampaignStatus.DRAFT), "update name");
        this.name = Objects.requireNonNull(name, "name must not be null");
    }

    /**
     * Updates the description. Only permitted while the campaign is in DRAFT state.
     */
    public void updateDescription(String description) {
        requireOneOf(EnumSet.of(CampaignStatus.DRAFT), "update description");
        this.description = description;
    }

    /**
     * Updates the search criteria. Only permitted while the campaign is in DRAFT state.
     */
    public void updateCriteria(CampaignCriteria criteria) {
        requireOneOf(EnumSet.of(CampaignStatus.DRAFT), "update criteria");
        this.criteria = Objects.requireNonNull(criteria, "criteria must not be null");
    }

    /**
     * Assigns the Temporal workflow ID once the workflow has been started.
     * Called by the application layer after launching the workflow.
     */
    public void assignWorkflow(String workflowId) {
        this.workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
    }

    // ── Counter mutations (called by workflow activities) ─────────

    /** Called by the discovery activity when a business is added to this campaign. */
    public void incrementDiscovered() {
        this.discoveredCount++;
    }

    /** Called by the audit activity when a business audit completes. */
    public void incrementAudited() {
        this.auditedCount++;
    }

    /** Called by the scoring activity when a business score is computed. */
    public void incrementScored() {
        this.scoredCount++;
    }

    // ── Queries ───────────────────────────────────────────────────

    /** Returns {@code true} if the campaign can still be modified (status is DRAFT). */
    public boolean isEditable() {
        return this.status == CampaignStatus.DRAFT;
    }

    /** Returns {@code true} if the campaign workflow is currently active. */
    public boolean isActive() {
        return this.status == CampaignStatus.RUNNING || this.status == CampaignStatus.PAUSED;
    }

    // ── Invariant guard ───────────────────────────────────────────

    private void requireOneOf(EnumSet<CampaignStatus> allowed, String operation) {
        if (!allowed.contains(this.status)) {
            throw new InvalidCampaignStateException(this.status, operation);
        }
    }
}

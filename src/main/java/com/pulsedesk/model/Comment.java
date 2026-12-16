package com.pulsedesk.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class Comment {

    public static final int MAX_TEXT_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = MAX_TEXT_LENGTH)
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CommentSource source;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnalysisStatus status;

    /** Why analysis failed; null unless status is FAILED. */
    @Column(length = 500)
    private String analysisError;

    /** Which analyzer decided, e.g. the model id or "keyword"; null until analyzed. */
    @Column(length = 150)
    private String analyzedBy;

    /** The ticket created from this comment; null if none (yet). */
    @OneToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "ticket_id", unique = true)
    private Ticket ticket;

    protected Comment() {
    }

    public Comment(String text, CommentSource source) {
        this.text = text;
        this.source = source == null ? CommentSource.OTHER : source;
        this.createdAt = Instant.now();
        this.status = AnalysisStatus.PENDING;
    }

    /** Analysis finished; {@code ticket} is null when the comment needs no ticket. */
    public void markAnalyzed(Ticket ticket, String analyzedBy) {
        this.status = AnalysisStatus.ANALYZED;
        this.analyzedBy = analyzedBy;
        this.analysisError = null;
        this.ticket = ticket;
        if (ticket != null) {
            ticket.setComment(this);
        }
    }

    public void markFailed(String error) {
        this.status = AnalysisStatus.FAILED;
        this.analysisError = error == null ? null : error.substring(0, Math.min(error.length(), 500));
    }

    public Long getId() { return id; }
    public String getText() { return text; }
    public CommentSource getSource() { return source; }
    public Instant getCreatedAt() { return createdAt; }
    public AnalysisStatus getStatus() { return status; }
    public String getAnalysisError() { return analysisError; }
    public String getAnalyzedBy() { return analyzedBy; }
    public Ticket getTicket() { return ticket; }
}

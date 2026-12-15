package com.pulsedesk.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketPriority priority;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @OneToOne(mappedBy = "ticket")
    private Comment comment;

    protected Ticket() {
    }

    public Ticket(String title, TicketCategory category, TicketPriority priority, String summary) {
        this.title = title;
        this.category = category;
        this.priority = priority;
        this.summary = summary;
        this.createdAt = Instant.now();
    }

    void setComment(Comment comment) { this.comment = comment; }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public TicketCategory getCategory() { return category; }
    public TicketPriority getPriority() { return priority; }
    public String getSummary() { return summary; }
    public Instant getCreatedAt() { return createdAt; }
    public Comment getComment() { return comment; }
}

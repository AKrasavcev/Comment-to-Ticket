package com.pulsedesk.service;

import com.pulsedesk.ai.AnalysisResult;
import com.pulsedesk.ai.TicketAnalyzer;
import com.pulsedesk.exception.NotFoundException;
import com.pulsedesk.model.Comment;
import com.pulsedesk.model.CommentSource;
import com.pulsedesk.model.Ticket;
import com.pulsedesk.repository.CommentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Service
public class CommentService {

    private static final Logger log = LoggerFactory.getLogger(CommentService.class);

    private final CommentRepository comments;
    private final TicketAnalyzer analyzer;
    private final TransactionTemplate tx;

    public CommentService(CommentRepository comments, TicketAnalyzer analyzer, TransactionTemplate tx) {
        this.comments = comments;
        this.analyzer = analyzer;
        this.tx = tx;
    }

    /**
     * Saves the comment first, so it is never lost, then analyzes it. The AI call runs outside
     * any transaction because it can take seconds; the outcome is written in a second, short one.
     */
    public Comment submit(String text, CommentSource source) {
        Long id = comments.save(new Comment(text.strip(), source)).getId();

        AnalysisResult result;
        try {
            result = analyzer.analyze(text);
        } catch (RuntimeException e) {
            log.warn("Analysis of comment {} failed", id, e);
            return tx.execute(s -> {
                Comment c = get(id);
                c.markFailed(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                return c;
            });
        }

        return tx.execute(s -> {
            Comment c = get(id);
            c.markAnalyzed(result.ticket()
                    ? new Ticket(result.title(), result.category(), result.priority(), result.summary())
                    : null, result.analyzedBy());
            return c;
        });
    }

    public List<Comment> findAll() {
        return comments.findAllByOrderByCreatedAtDesc();
    }

    public Comment get(Long id) {
        return comments.findById(id).orElseThrow(() -> new NotFoundException("Comment", id));
    }
}

package com.pulsedesk.repository;

import com.pulsedesk.model.Ticket;
import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    /** Newest first; a null filter matches everything. */
    @Query("""
            select t from Ticket t
            where (:category is null or t.category = :category)
              and (:priority is null or t.priority = :priority)
            order by t.createdAt desc
            """)
    List<Ticket> search(@Param("category") TicketCategory category,
                        @Param("priority") TicketPriority priority);
}

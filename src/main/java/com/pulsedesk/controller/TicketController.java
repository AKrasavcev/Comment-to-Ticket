package com.pulsedesk.controller;

import com.pulsedesk.dto.TicketResponse;
import com.pulsedesk.exception.NotFoundException;
import com.pulsedesk.model.TicketCategory;
import com.pulsedesk.model.TicketPriority;
import com.pulsedesk.repository.TicketRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tickets")
public class TicketController {

    private final TicketRepository tickets;

    public TicketController(TicketRepository tickets) {
        this.tickets = tickets;
    }

    /** Newest first; optional filters, e.g. {@code ?category=BUG&priority=HIGH}. */
    @GetMapping
    public List<TicketResponse> list(@RequestParam(required = false) TicketCategory category,
                                     @RequestParam(required = false) TicketPriority priority) {
        return tickets.search(category, priority).stream().map(TicketResponse::from).toList();
    }

    @GetMapping("/{ticketId}")
    public TicketResponse get(@PathVariable Long ticketId) {
        return tickets.findById(ticketId).map(TicketResponse::from)
                .orElseThrow(() -> new NotFoundException("Ticket", ticketId));
    }
}

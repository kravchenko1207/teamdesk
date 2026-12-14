package com.example.teamdesk.ticket.mapper;

import com.example.teamdesk.ticket.Ticket;
import com.example.teamdesk.ticket.dto.TicketResponse;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {
    public TicketResponse toResponse(Ticket ticket) {
        TicketResponse ticketResponse = new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus());
        return ticketResponse;
    }
}

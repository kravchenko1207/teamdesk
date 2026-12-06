package com.example.teamdesk.ticket.dto;

import com.example.teamdesk.ticket.TicketStatus;

public record TicketResponse(
        Long id,
        String title,
        String description,
        TicketStatus status
) {
}

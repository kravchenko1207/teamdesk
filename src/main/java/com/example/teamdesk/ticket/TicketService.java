package com.example.teamdesk.ticket;

import com.example.teamdesk.ticket.dto.CreateTicketRequest;
import com.example.teamdesk.ticket.dto.TicketResponse;
import com.example.teamdesk.ticket.dto.UpdateTicketStatusRequest;
import com.example.teamdesk.ticket.exception.InvalidTicketStatusTransitionException;
import com.example.teamdesk.ticket.exception.TicketNotFoundException;
import com.example.teamdesk.ticket.mapper.TicketMapper;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class TicketService {

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED_TRANSITIONS = Map.of(
            TicketStatus.OPEN, Set.of(TicketStatus.IN_PROGRESS),
            TicketStatus.IN_PROGRESS, Set.of(TicketStatus.RESOLVED),
            TicketStatus.RESOLVED, Set.of(TicketStatus.CLOSED),
            TicketStatus.CLOSED, Set.of()
    );

    private final TicketRepository ticketRepository;
    private final TicketMapper ticketMapper;

    public TicketService(TicketRepository ticketRepository, TicketMapper ticketMapper) {
        this.ticketRepository = ticketRepository;
        this.ticketMapper = ticketMapper;
    }

    public List<TicketResponse> getTickets() {
        return ticketRepository.findAll(Sort.by("id"))
                .stream()
                .map(ticketMapper::toResponse)
                .toList();
    }

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {
        Ticket ticket = new Ticket(
                request.title(),
                request.description()
        );

        Ticket savedTicket = ticketRepository.save(ticket);
        return ticketMapper.toResponse(savedTicket);
    }

    public TicketResponse getTicketById(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));

        return ticketMapper.toResponse(ticket);
    }

    @Transactional
    public TicketResponse updateTicketStatus(Long id, UpdateTicketStatusRequest request) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));

        TicketStatus currentStatus = ticket.getStatus();
        TicketStatus requestedStatus = request.status();

        if (currentStatus == requestedStatus) {
            return ticketMapper.toResponse(ticket);
        }

        if (!ALLOWED_TRANSITIONS.get(currentStatus).contains(requestedStatus)) {
            throw new InvalidTicketStatusTransitionException(currentStatus, requestedStatus);
        }
        ticket.setStatus(requestedStatus);

        return ticketMapper.toResponse(ticket);

    }

}


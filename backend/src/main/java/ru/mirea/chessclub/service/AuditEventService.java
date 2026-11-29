package ru.mirea.chessclub.service;

import ru.mirea.chessclub.domain.AuditEventEntity;
import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.AuditEventResponse;
import ru.mirea.chessclub.repository.AuditEventRepository;
import ru.mirea.chessclub.security.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Service
public class AuditEventService {

    private final AuditEventRepository auditEventRepository;

    public AuditEventService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional
    public void record(
            UserEntity actor,
            String eventType,
            String entityType,
            UUID entityPublicId,
            String description
    ) {
        AuditEventEntity event = new AuditEventEntity(
                actor,
                eventType,
                entityType,
                entityPublicId,
                currentCorrelationId(),
                description
        );
        auditEventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public Page<AuditEventResponse> search(
            String eventType,
            String entityType,
            String search,
            Pageable pageable
    ) {
        return auditEventRepository.search(
                        normalizeFilter(eventType),
                        normalizeFilter(entityType),
                        normalizeSearch(search),
                        pageable
                )
                .map(AuditEventResponse::from);
    }

    private UUID currentCorrelationId() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            HttpServletRequest request = servletAttributes.getRequest();
            Object value = request.getAttribute(
                    CorrelationIdFilter.REQUEST_ATTRIBUTE
            );
            if (value instanceof String id) {
                try {
                    return UUID.fromString(id);
                } catch (IllegalArgumentException ignored) {
                    // Use a fallback if the request attribute is malformed.
                }
            }
        }
        return UUID.randomUUID();
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeSearch(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim();
    }
}

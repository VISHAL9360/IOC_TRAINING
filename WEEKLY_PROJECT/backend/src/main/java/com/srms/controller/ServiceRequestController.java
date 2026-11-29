package com.srms.controller;

import com.srms.dto.PageResponse;
import com.srms.dto.ServiceRequestDto;
import com.srms.enums.Priority;
import com.srms.enums.RequestStatus;
import com.srms.service.ServiceRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/requests")
@Tag(name = "Service Requests", description = "Full lifecycle service request operations")
public class ServiceRequestController {

    private final ServiceRequestService requestService;

    public ServiceRequestController(ServiceRequestService requestService) {
        this.requestService = requestService;
    }

    @PostMapping
    @Operation(summary = "Create a new service request")
    public ResponseEntity<ServiceRequestDto.DetailResponse> create(
            @Valid @RequestBody ServiceRequestDto.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.createRequest(request));
    }

    @GetMapping
    @Operation(summary = "Search, filter, sort, and paginate service requests")
    public ResponseEntity<PageResponse<ServiceRequestDto.SummaryResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long assignedAgentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "false") boolean overdueOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(requestService.getRequests(
                search, status, priority, categoryId, assignedAgentId,
                fromDate, toDate, overdueOnly, page, size, sortBy, sortDir));
    }

    @GetMapping("/export")
    @Operation(summary = "Export filtered service requests to CSV")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long assignedAgentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "false") boolean overdueOnly) {
        byte[] csv = requestService.exportRequestsCsv(
                search, status, priority, categoryId, assignedAgentId, fromDate, toDate, overdueOnly);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("service-requests.csv").build());
        return ResponseEntity.ok().headers(headers).body(csv);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get full service request details including timeline, comments, and attachments")
    public ResponseEntity<ServiceRequestDto.DetailResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.getRequestById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update service request core fields")
    public ResponseEntity<ServiceRequestDto.DetailResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequestDto.UpdateRequest request) {
        return ResponseEntity.ok(requestService.updateRequest(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Archive a service request (Admin only)")
    public ResponseEntity<Void> archive(@PathVariable Long id) {
        requestService.archiveOrDeleteRequest(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_AGENT')")
    @Operation(summary = "Transition service request workflow status")
    public ResponseEntity<ServiceRequestDto.DetailResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequestDto.StatusUpdateRequest request) {
        return ResponseEntity.ok(requestService.updateStatus(id, request));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_AGENT')")
    @Operation(summary = "Assign a support agent to the request")
    public ResponseEntity<ServiceRequestDto.DetailResponse> assign(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequestDto.AssignAgentRequest request) {
        return ResponseEntity.ok(requestService.assignAgent(id, request));
    }

    @PatchMapping("/{id}/priority")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_AGENT')")
    @Operation(summary = "Change service request priority and recalculate SLA deadline")
    public ResponseEntity<ServiceRequestDto.DetailResponse> updatePriority(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequestDto.PriorityUpdateRequest request) {
        return ResponseEntity.ok(requestService.updatePriority(id, request));
    }

    @PatchMapping("/{id}/escalate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Escalate a service request (Admin only)")
    public ResponseEntity<ServiceRequestDto.DetailResponse> escalate(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.escalateRequest(id));
    }

    @PostMapping("/{id}/comments")
    @Operation(summary = "Add a public comment or staff-only internal note")
    public ResponseEntity<ServiceRequestDto.CommentResponse> addComment(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequestDto.CreateCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.addComment(id, request));
    }

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a supporting attachment (max 10 MB)")
    public ResponseEntity<ServiceRequestDto.AttachmentResponse> uploadAttachment(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.uploadAttachment(id, file));
    }

    @GetMapping("/{id}/attachments/{attachmentId}")
    @Operation(summary = "Download an attachment")
    public ResponseEntity<Resource> downloadAttachment(
            @PathVariable Long id,
            @PathVariable Long attachmentId) {
        ServiceRequestService.LoadedAttachment loaded = requestService.downloadAttachment(id, attachmentId);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(loaded.contentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(loaded.fileName()).build().toString())
                .body(loaded.resource());
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_AGENT')")
    @Operation(summary = "Resolve a service request with resolution notes")
    public ResponseEntity<ServiceRequestDto.DetailResponse> resolve(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequestDto.ResolveRequest request) {
        return ResponseEntity.ok(requestService.resolveRequest(id, request));
    }

    @PostMapping("/{id}/reopen")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(summary = "Reopen an eligible resolved request")
    public ResponseEntity<ServiceRequestDto.DetailResponse> reopen(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequestDto.ReopenRequest request) {
        return ResponseEntity.ok(requestService.reopenRequest(id, request));
    }

    @PostMapping("/{id}/feedback")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Submit customer satisfaction rating and feedback")
    public ResponseEntity<ServiceRequestDto.FeedbackResponse> submitFeedback(
            @PathVariable Long id,
            @Valid @RequestBody ServiceRequestDto.CreateFeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.submitFeedback(id, request));
    }
}

package com.lifelink.request;

import com.lifelink.common.dto.PageResponse;
import com.lifelink.request.dto.CloseRequestRequest;
import com.lifelink.request.dto.CreateRequestRequest;
import com.lifelink.request.dto.RequestResponse;
import com.lifelink.response.ResponseService;
import com.lifelink.response.dto.ResponseSummaryResponse;
import com.lifelink.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/requests")
public class RequestController {

    private final RequestService requestService;
    private final ResponseService responseService;

    public RequestController(RequestService requestService, ResponseService responseService) {
        this.requestService = requestService;
        this.responseService = responseService;
    }

    @PostMapping
    public ResponseEntity<RequestResponse> create(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody CreateRequestRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.create(principal.getId(), request));
    }

    @GetMapping("/{id}")
    public RequestResponse get(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id) {
        return requestService.getOwned(principal.getId(), id);
    }

    @GetMapping
    public PageResponse<RequestResponse> list(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return PageResponse.of(requestService.listMine(principal.getId(), status, pageable));
    }

    @GetMapping("/{id}/responses")
    public PageResponse<ResponseSummaryResponse> responses(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("respondedAt").descending());
        return responseService.listForRequest(principal.getId(), id, pageable);
    }

    @PatchMapping("/{id}/close")
    public RequestResponse close(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long id,
            @Valid @RequestBody CloseRequestRequest request
    ) {
        return requestService.close(principal.getId(), id, request.status());
    }
}

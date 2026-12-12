package com.lifelink.response;

import com.lifelink.common.dto.PageResponse;
import com.lifelink.request.RequestService;
import com.lifelink.response.dto.DonorResponseHistoryItem;
import com.lifelink.response.dto.ResponseSummaryResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResponseService {

    private final ResponseRepository responseRepository;
    private final RequestService requestService;

    public ResponseService(ResponseRepository responseRepository, RequestService requestService) {
        this.responseRepository = responseRepository;
        this.requestService = requestService;
    }

    @Transactional(readOnly = true)
    public PageResponse<ResponseSummaryResponse> listForRequest(Long hospitalId, Long requestId, Pageable pageable) {
        // Throws 404 if the request doesn't exist or isn't this hospital's.
        requestService.findOwnedOrThrow(hospitalId, requestId);
        var page = responseRepository.findByRequest_IdOrderByRespondedAtDesc(requestId, pageable);
        return PageResponse.of(page.map(ResponseSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<DonorResponseHistoryItem> listForDonor(Long donorId, Pageable pageable) {
        var page = responseRepository.findByDonor_UserIdOrderByRespondedAtDesc(donorId, pageable);
        return PageResponse.of(page.map(DonorResponseHistoryItem::from));
    }
}

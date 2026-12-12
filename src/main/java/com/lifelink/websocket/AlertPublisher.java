package com.lifelink.websocket;

import com.lifelink.alert.dto.AlertSummaryResponse;
import com.lifelink.response.dto.ResponseSummaryResponse;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class AlertPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public AlertPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /** Pushed to a donor's private queue; a disconnected donor simply sees it via GET /donors/me/alerts at next login. */
    public void publishAlert(String donorEmail, AlertSummaryResponse alert) {
        messagingTemplate.convertAndSendToUser(donorEmail, "/queue/alerts", alert);
    }

    /** Pushed to every subscriber of this request's response topic (its owning hospital, once subscribed). */
    public void publishResponse(Long requestId, ResponseSummaryResponse response) {
        messagingTemplate.convertAndSend("/topic/requests/" + requestId + ".responses", response);
    }
}

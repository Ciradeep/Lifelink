package com.lifelink.websocket;

import com.lifelink.request.RequestRepository;
import com.lifelink.security.CustomUserDetails;
import com.lifelink.security.CustomUserDetailsService;
import com.lifelink.security.JwtService;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * Authenticates STOMP CONNECT frames by their Authorization header (same JWT
 * used over REST), and checks ownership before letting a hospital subscribe
 * to another request's live response topic.
 */
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String RESPONSES_TOPIC_PREFIX = "/topic/requests/";
    private static final String RESPONSES_TOPIC_SUFFIX = ".responses";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final RequestRepository requestRepository;

    public WebSocketAuthInterceptor(JwtService jwtService, CustomUserDetailsService userDetailsService,
                                     RequestRepository requestRepository) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.requestRepository = requestRepository;
    }

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        // getAccessor (not wrap) returns the mutable accessor already attached to this
        // inbound message, so setUser() here actually sticks on the message that is sent on.
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            accessor.setUser(authenticate(accessor));
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            checkSubscriptionAllowed(accessor);
        }

        return message;
    }

    private Authentication authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new MessagingException("Missing or malformed Authorization header");
        }
        String token = header.substring(BEARER_PREFIX.length());

        String email = jwtService.extractUsername(token);
        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        if (!jwtService.isTokenValid(token, userDetails)) {
            throw new MessagingException("Invalid or expired token");
        }
        return new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    }

    private void checkSubscriptionAllowed(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null
                || !destination.startsWith(RESPONSES_TOPIC_PREFIX)
                || !destination.endsWith(RESPONSES_TOPIC_SUFFIX)) {
            return;
        }

        Long requestId = parseRequestId(destination);
        Long hospitalId = currentUserId(accessor);

        boolean owns = requestRepository.findById(requestId)
                .map(request -> request.getHospital().getUserId().equals(hospitalId))
                .orElse(false);
        if (!owns) {
            throw new MessagingException("Not allowed to subscribe to this request's responses");
        }
    }

    private Long parseRequestId(String destination) {
        String middle = destination.substring(RESPONSES_TOPIC_PREFIX.length(),
                destination.length() - RESPONSES_TOPIC_SUFFIX.length());
        try {
            return Long.valueOf(middle);
        } catch (NumberFormatException e) {
            throw new MessagingException("Invalid request id in destination: " + destination);
        }
    }

    private Long currentUserId(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (principal instanceof Authentication authentication
                && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            return userDetails.getId();
        }
        throw new MessagingException("Not authenticated");
    }
}

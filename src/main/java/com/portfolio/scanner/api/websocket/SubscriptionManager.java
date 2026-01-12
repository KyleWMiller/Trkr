package com.portfolio.scanner.api.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.web.socket.messaging.SessionUnsubscribeEvent;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class SubscriptionManager {

    // Map of session ID to subscribed destinations
    private final Map<String, Set<String>> sessionSubscriptions = new ConcurrentHashMap<>();

    // Map of destination to subscribed session IDs
    private final Map<String, Set<String>> destinationSubscribers = new ConcurrentHashMap<>();

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        sessionSubscriptions.put(sessionId, ConcurrentHashMap.newKeySet());
        log.info("WebSocket session connected: {}", sessionId);
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();

        // Clean up subscriptions
        Set<String> destinations = sessionSubscriptions.remove(sessionId);
        if (destinations != null) {
            for (String destination : destinations) {
                Set<String> subscribers = destinationSubscribers.get(destination);
                if (subscribers != null) {
                    subscribers.remove(sessionId);
                    if (subscribers.isEmpty()) {
                        destinationSubscribers.remove(destination);
                    }
                }
            }
        }

        log.info("WebSocket session disconnected: {}", sessionId);
    }

    @EventListener
    public void handleSubscribe(SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        String destination = accessor.getDestination();

        if (sessionId != null && destination != null) {
            sessionSubscriptions.computeIfAbsent(sessionId, k -> ConcurrentHashMap.newKeySet())
                    .add(destination);
            destinationSubscribers.computeIfAbsent(destination, k -> ConcurrentHashMap.newKeySet())
                    .add(sessionId);

            log.debug("Session {} subscribed to {}", sessionId, destination);
        }
    }

    @EventListener
    public void handleUnsubscribe(SessionUnsubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        String subscriptionId = accessor.getSubscriptionId();

        // Note: destination is not directly available in unsubscribe event
        // You might need to track subscription IDs to destinations
        log.debug("Session {} unsubscribed from subscription {}", sessionId, subscriptionId);
    }

    public int getActiveSessionCount() {
        return sessionSubscriptions.size();
    }

    public int getSubscriberCount(String destination) {
        Set<String> subscribers = destinationSubscribers.get(destination);
        return subscribers != null ? subscribers.size() : 0;
    }

    public Set<String> getActiveDestinations() {
        return Set.copyOf(destinationSubscribers.keySet());
    }
}

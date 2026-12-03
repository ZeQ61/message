package com.example.chatapp.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * WebSocket üzerinden gelen mesajları Redis aracılığıyla diğer servis instance'larına ileten sınıf
 */
@Component
public class RedisMessagePublisher {

    private static final Logger logger = LoggerFactory.getLogger(RedisMessagePublisher.class);
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final String instanceId;
    private final ObjectMapper objectMapper;
    
    public RedisMessagePublisher(RedisTemplate<String, Object> redisTemplate, String instanceId, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.instanceId = instanceId;
        this.objectMapper = objectMapper;
    }
    
    /**
     * Chat mesajını Redis'e yayınlar
     */
    public void publishChatMessage(String targetUsername, Object messageData) {
        try {
            String channel = "chat:messages";
            
            // Mesaj içeriğini JSON'a dönüştür
            String messagePayload = objectMapper.writeValueAsString(messageData);
            
            // Mesajı zarfla
            MessageEnvelope envelope = new MessageEnvelope(instanceId, "CHAT", messagePayload);
            
            // Envelope'u JSON string'e dönüştür ve Redis'e gönder
            String envelopeJson = objectMapper.writeValueAsString(envelope);
            redisTemplate.convertAndSend(channel, envelopeJson);
            
            logger.debug("Chat mesajı Redis'e yayınlandı: kanal={}, hedef={}", channel, targetUsername);
        } catch (JsonProcessingException e) {
            logger.error("Chat mesajı Redis'e yayınlanırken hata: {}", e.getClass().getSimpleName());
        }
    }
    
    /**
     * Grup mesajını Redis'e yayınlar
     */
    public void publishGroupMessage(Long groupId, Object messageData) {
        try {
            String channel = "chat:group-messages";
            
            // Mesaj içeriğini JSON'a dönüştür
            String messagePayload = objectMapper.writeValueAsString(messageData);
            
            // Grup ID'sini ekle
            messagePayload = messagePayload.substring(0, messagePayload.length() - 1) + ",\"groupId\":" + groupId + "}";
            
            // Mesajı zarfla
            MessageEnvelope envelope = new MessageEnvelope(instanceId, "GROUP", messagePayload);
            
            // Envelope'u JSON string'e dönüştür ve Redis'e gönder
            String envelopeJson = objectMapper.writeValueAsString(envelope);
            redisTemplate.convertAndSend(channel, envelopeJson);
            
            logger.debug("Grup mesajı Redis'e yayınlandı: kanal={}, grup={}", channel, groupId);
        } catch (JsonProcessingException e) {
            logger.error("Grup mesajı Redis'e yayınlanırken hata: {}", e.getClass().getSimpleName());
        }
    }
    
    /**
     * Durum mesajını Redis'e yayınlar
     */
    public void publishStatusMessage(Object statusData) {
        try {
            String channel = "chat:status";
            
            // Mesaj içeriğini JSON'a dönüştür
            String messagePayload = objectMapper.writeValueAsString(statusData);
            
            // Mesajı zarfla
            MessageEnvelope envelope = new MessageEnvelope(instanceId, "STATUS", messagePayload);
            
            // Envelope'u JSON string'e dönüştür ve Redis'e gönder
            String envelopeJson = objectMapper.writeValueAsString(envelope);
            redisTemplate.convertAndSend(channel, envelopeJson);
            
            logger.debug("Durum mesajı Redis'e yayınlandı: kanal={}", channel);
        } catch (JsonProcessingException e) {
            logger.error("Durum mesajı Redis'e yayınlanırken hata: {}", e.getClass().getSimpleName());
        }
    }
    
    /**
     * Arkadaşlık mesajını Redis'e yayınlar
     */
    public void publishFriendshipMessage(String targetUsername, Object friendshipData) {
        try {
            String channel = "chat:friendship";
            
            // Mesaj içeriğini JSON'a dönüştür
            String messagePayload = objectMapper.writeValueAsString(friendshipData);
            
            // Mesajı zarfla
            MessageEnvelope envelope = new MessageEnvelope(instanceId, "FRIENDSHIP", messagePayload);
            
            // Envelope'u JSON string'e dönüştür ve Redis'e gönder
            String envelopeJson = objectMapper.writeValueAsString(envelope);
            redisTemplate.convertAndSend(channel, envelopeJson);
            
            logger.debug("Arkadaşlık mesajı Redis'e yayınlandı: kanal={}, hedef={}", channel, targetUsername);
        } catch (JsonProcessingException e) {
            logger.error("Arkadaşlık mesajı Redis'e yayınlanırken hata: {}", e.getClass().getSimpleName());
        }
    }
} 
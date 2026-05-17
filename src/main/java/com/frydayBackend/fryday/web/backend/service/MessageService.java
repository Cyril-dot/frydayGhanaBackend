package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.exception.ResourceNotFoundException;
import com.frydayBackend.fryday.web.backend.model.Message;
import com.frydayBackend.fryday.web.backend.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;

    public void send(UUID userId, String title, String body, Message.Type type) {
        log.info("[MESSAGE] Sending message — userId: {}, type: {}, title: {}", userId, type, title);

        messageRepository.save(Message.builder()
                .userId(userId)
                .title(title)
                .body(body)
                .type(type)
                .build());

        log.debug("[MESSAGE] Message saved successfully — userId: {}, type: {}", userId, type);
    }

    public List<Message> getMessages(UUID userId) {
        log.debug("[MESSAGE] Fetching messages — userId: {}", userId);

        List<Message> messages = messageRepository.findByUserIdOrderByCreatedAtDesc(userId);

        log.info("[MESSAGE] Retrieved {} message(s) — userId: {}", messages.size(), userId);
        return messages;
    }

    public long getUnreadCount(UUID userId) {
        long count = messageRepository.countByUserIdAndIsReadFalse(userId);
        log.debug("[MESSAGE] Unread count — userId: {}, unread: {}", userId, count);
        return count;
    }

    @Transactional
    public void markRead(UUID messageId, UUID userId) {
        log.info("[MESSAGE] Marking message as read — messageId: {}, userId: {}", messageId, userId);

        Message msg = messageRepository.findById(messageId)
                .filter(m -> m.getUserId().equals(userId))
                .orElseThrow(() -> {
                    log.warn("[MESSAGE] markRead failed — messageId: {} not found or does not belong to userId: {}",
                            messageId, userId);
                    return new ResourceNotFoundException("Message not found");
                });

        msg.setIsRead(true);
        messageRepository.save(msg);

        log.debug("[MESSAGE] Message marked as read — messageId: {}, userId: {}", messageId, userId);
    }

    @Transactional
    public void delete(UUID messageId, UUID userId) {
        log.info("[MESSAGE] Deleting message — messageId: {}, userId: {}", messageId, userId);

        Message msg = messageRepository.findById(messageId)
                .filter(m -> m.getUserId().equals(userId))
                .orElseThrow(() -> {
                    log.warn("[MESSAGE] Delete failed — messageId: {} not found or does not belong to userId: {}",
                            messageId, userId);
                    return new ResourceNotFoundException("Message not found");
                });

        messageRepository.delete(msg);

        log.info("[MESSAGE] Message deleted — messageId: {}, userId: {}", messageId, userId);
    }
}
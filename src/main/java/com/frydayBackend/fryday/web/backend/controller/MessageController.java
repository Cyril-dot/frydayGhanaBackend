package com.frydayBackend.fryday.web.backend.controller;

import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.model.Message;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<List<AppDto.MessageResponse>> list(
            @AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = resolve(userDetails);
        long unread = messageService.getUnreadCount(userId);
        List<AppDto.MessageResponse> messages = messageService.getMessages(userId)
                .stream().map(this::toResponse).toList();
        return ResponseEntity.ok()
                .header("X-Unread-Count", String.valueOf(unread))
                .body(messages);
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        messageService.markRead(id, resolve(userDetails));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        messageService.delete(id, resolve(userDetails));
        return ResponseEntity.noContent().build();
    }

    private UUID resolve(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(User::getId).orElseThrow();
    }

    private AppDto.MessageResponse toResponse(Message m) {
        AppDto.MessageResponse r = new AppDto.MessageResponse();
        r.setId(m.getId());
        r.setTitle(m.getTitle());
        r.setBody(m.getBody());
        r.setType(m.getType().name());
        r.setIsRead(m.getIsRead());
        r.setCreatedAt(m.getCreatedAt());
        return r;
    }
}

package kth.devops.messaging_service.controller;

import kth.devops.messaging_service.service.MessagingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
@CrossOrigin(origins = "http://localhost:5173")
public class MessagingController {

    private final MessagingService messagingService;

    public MessagingController(MessagingService messagingService) {
        this.messagingService = messagingService;
    }

    @PostMapping("/conversations")
    public ResponseEntity<?> createConversation(@RequestBody CreateConversationRequest request, @RequestHeader("Authorization") String authorization) {
        try {
            Long conversationId = messagingService.createConversation(request.userId(), request.recipientUserId(), request.subject(), request.content(), authorization);
            return ResponseEntity.ok(Map.of("conversationId", conversationId));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/conversations")
    public ResponseEntity<?> getConversations(@RequestParam Long userId, @RequestHeader("Authorization") String authorization) {
        try {
            return ResponseEntity.ok(messagingService.getConversations(userId, authorization));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/conversations/{conversationId}")
    public ResponseEntity<?> getMessages(@PathVariable Long conversationId, @RequestParam Long userId, @RequestHeader("Authorization") String authorization) {
        try {
            return ResponseEntity.ok(messagingService.getMessages(userId, conversationId, authorization));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/conversations/{conversationId}")
    public ResponseEntity<?> sendMessage(@PathVariable Long conversationId, @RequestBody SendMessageRequest request, @RequestHeader("Authorization") String authorization) {
        try {
            messagingService.sendMessage(request.userId(), conversationId, request.content(), authorization);
            return ResponseEntity.ok("Message sent");
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    public record CreateConversationRequest(Long userId, Long recipientUserId, String subject, String content) { }
    public record SendMessageRequest(Long userId, String content) { }
}

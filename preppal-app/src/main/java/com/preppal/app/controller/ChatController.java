package com.preppal.app.controller;
import com.preppal.app.dto.ChatMessageRequest;
import com.preppal.app.dto.ChatMessageResponse;
import com.preppal.app.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {
    private final ChatService chatService;

    @Autowired
    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }


    @PostMapping("/chat")
    public ChatMessageResponse chat(@RequestBody ChatMessageRequest request) {
        String reply = chatService.reply(request.message());
        return new ChatMessageResponse(reply);
    }





}

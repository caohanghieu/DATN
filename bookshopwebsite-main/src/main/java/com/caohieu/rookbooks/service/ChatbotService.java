package com.caohieu.rookbooks.service;

import com.caohieu.rookbooks.entity.Book;
import com.caohieu.rookbooks.dto.chat.ChatbotResponse;

import java.util.List;

public interface ChatbotService {
    ChatbotResponse processMessage(String message);

    List<Book> searchBooksByKeywords(List<String> keywords);
}

package com.caohieu.rookbooks.service;

public interface EmailService {
    void sendSimpleEmail(String to, String subject, String text);
}

package com.gymapp.shared.mail;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * EmailSender falso para os testes: em vez de falar com um servidor SMTP,
 * guarda as mensagens numa lista para o teste conferir.
 *
 * É a vantagem de o EmailSender ser uma interface (borda do ADR 003):
 * o teste troca a implementação sem mexer no código de produção.
 */
public class RecordingEmailSender implements EmailSender {

    private final List<EmailMessage> sent = new CopyOnWriteArrayList<>();

    @Override
    public void send(EmailMessage message) {
        sent.add(message);
    }

    public List<EmailMessage> sent() {
        return List.copyOf(sent);
    }

    public void clear() {
        sent.clear();
    }
}

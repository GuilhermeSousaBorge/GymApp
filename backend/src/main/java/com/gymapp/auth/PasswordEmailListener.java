package com.gymapp.auth;

import com.gymapp.shared.mail.EmailMessage;
import com.gymapp.shared.mail.EmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PasswordEmailListener {

    private static final Logger log = LoggerFactory.getLogger(PasswordEmailListener.class);
    private final String frontendUrl;
    private final EmailSender sender;

    public PasswordEmailListener(@Value("${app.frontend.url}") String frontendUrl, EmailSender emailSender) {
        this.frontendUrl = frontendUrl;
        this.sender = emailSender;
    }

    @TransactionalEventListener
    public void on(PasswordTokenIssued event){
        String link = frontendUrl+"/definir-senha?token="+event.rawToken();

        String subject = switch (event.purpose()){
            case RESET -> "Redefinir senha";
            case INVITE -> "Convite";
        };

        String body = switch (event.purpose()) {
            case RESET -> """
                Olá!

                Recebemos uma solicitação para redefinir sua senha.

                Para cadastrar uma nova senha, acesse o link abaixo:

                %s

                Se você não solicitou essa alteração, ignore este e-mail.

                Atenciosamente,
                Equipe GymApp
                """.formatted(link);

            case INVITE -> """
                Olá!

                Você recebeu um convite para acessar o GymApp.

                Para definir sua senha e ativar sua conta, acesse o link abaixo:

                %s

                Atenciosamente,
                Equipe GymApp
                """.formatted(link);
        };

        try {
            sender.send(new EmailMessage(event.email(), subject, body));
        }catch(Exception ex){
            log.error("Oops, ocorreu algum erro ao enviar o email", ex);
        }
    }
}

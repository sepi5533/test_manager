package com.example.vacct.notify;

import org.springframework.stereotype.Component;

@Component
public class EmailSender implements NotifySender {
    @Override
    public void send(String acctNo) {
    }
}

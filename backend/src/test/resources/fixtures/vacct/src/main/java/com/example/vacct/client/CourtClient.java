package com.example.vacct.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.kafka.core.KafkaTemplate;

@Component
public class CourtClient {

    private final RestTemplate restTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public CourtClient(RestTemplate restTemplate, KafkaTemplate<String, String> kafkaTemplate) {
        this.restTemplate = restTemplate;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendIssued(String acctNo) {
        restTemplate.postForObject("http://court-relay/vacct/issued", acctNo, String.class);
        kafkaTemplate.send("vacct-issued", acctNo);
    }
}

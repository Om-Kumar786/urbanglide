package com.urbanglide.payment.controller;

import com.urbanglide.payment.crypto.EnvelopeCryptoService;
import com.urbanglide.payment.entity.PaymentTransaction;
import com.urbanglide.payment.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private EnvelopeCryptoService cryptoService;

    @PostMapping("/process")
    public PaymentTransaction processPayment(@RequestBody Map<String, Object> payload) {
        Long rideId = Long.valueOf(payload.get("rideId").toString());
        Double amount = Double.valueOf(payload.get("amount").toString());
        String rawSource = payload.get("paymentSource").toString();

        String encryptedValue = cryptoService.encrypt(rawSource);
        PaymentTransaction tx = new PaymentTransaction(rideId, amount, "SUCCESS", encryptedValue);
        return paymentRepository.save(tx);
    }
}
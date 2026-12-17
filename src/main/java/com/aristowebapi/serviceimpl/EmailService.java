package com.aristowebapi.serviceimpl;
import org.springframework.beans.factory.annotation.Value;
// import org.springframework.mail.SimpleMailMessage;
// import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
@Service
//@RequiredArgsConstructor
public class EmailService {

//    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String senderEmail;

    public void sendOtp(String userEmail, String otp) {

/*        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(userEmail);

        message.setSubject(
                "Aristo Pharma - Login Verification OTP"
        );

        message.setText(
                "Dear User,\n\n" +
                "Your login verification OTP is: " + otp +
                "\n\nThis OTP is valid for 5 minutes." +
                "\n\nPlease do not share this OTP with anyone." +
                "\n\nRegards,\nAristo Pharma"
        );

        mailSender.send(message);
*/    }
}

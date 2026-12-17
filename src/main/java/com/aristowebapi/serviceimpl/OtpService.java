package com.aristowebapi.serviceimpl;
// @Service
// @RequiredArgsConstructor
public class OtpService {

/*    private final JavaMailSender mailSender;
    private final OtpRepository otpRepository;
    private final UserRepository userRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.otp.pepper}")
    private String otpPepper;

    @Value("${app.mail.from}")
    private String senderEmail;

    public String generateOtpChallenge(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                    new RuntimeException("User not found"));

        // Generate six-digit OTP
        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );

        String challengeId = UUID.randomUUID().toString();

        // Hash OTP using a server-side secret
        String otpHash = hashOtp(otp);

        OtpVerification verification = new OtpVerification();

        verification.setUserId(userId);
        verification.setChallengeId(challengeId);
        verification.setOtpHash(otpHash);
        verification.setExpiresAt(
                LocalDateTime.now().plusMinutes(5)
        );
        verification.setAttempts(0);
        verification.setVerified(false);

        otpRepository.save(verification);

        // Send OTP email
        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(user.getEmail());
        message.setSubject("Your Login Verification Code");

        message.setText(
                "Your verification code is: " + otp +
                "\nThis code expires in 5 minutes."
        );

        message.setFrom(senderEmail);

        mailSender.send(message);

        return challengeId;
    }

    private String hashOtp(String otp) {

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                    otpPepper.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(key);

            byte[] hash = mac.doFinal(
                    otp.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(hash);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "OTP hashing failed", e);
        }
    }*/
}
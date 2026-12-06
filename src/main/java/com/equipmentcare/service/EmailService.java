package com.equipmentcare.service;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Environment-configured SMTP email delivery service for password recovery.
 * Never hardcodes SMTP credentials or pretends emails were sent when unconfigured.
 */
public class EmailService {

    public record EmailConfig(String host, int port, String username, String password, String fromAddress) {
        public boolean isValid() {
            return notBlank(host) && port > 0 && notBlank(username) && notBlank(password) && notBlank(fromAddress);
        }
    }

    public record DeliveryResult(boolean configured, boolean sent, String message) {
        public static DeliveryResult notConfigured() {
            return new DeliveryResult(false, false,
                    "Email recovery provider is not configured. Set EQUIPMENTCARE_SMTP_HOST, "
                            + "EQUIPMENTCARE_SMTP_PORT, EQUIPMENTCARE_SMTP_USER, EQUIPMENTCARE_SMTP_PASS, "
                            + "and EQUIPMENTCARE_SMTP_FROM to enable email delivery.");
        }
    }

    public EmailConfig loadConfig() {
        String host = readSetting("EQUIPMENTCARE_SMTP_HOST", "equipmentcare.smtp.host");
        String portRaw = readSetting("EQUIPMENTCARE_SMTP_PORT", "equipmentcare.smtp.port");
        String user = readSetting("EQUIPMENTCARE_SMTP_USER", "equipmentcare.smtp.user");
        String pass = readSetting("EQUIPMENTCARE_SMTP_PASS", "equipmentcare.smtp.pass");
        String from = readSetting("EQUIPMENTCARE_SMTP_FROM", "equipmentcare.smtp.from");

        int port = 587;
        if (notBlank(portRaw)) {
            try {
                port = Integer.parseInt(portRaw.trim());
            } catch (NumberFormatException ignored) {
                port = -1;
            }
        }
        return new EmailConfig(host, port, user, pass, from);
    }

    public boolean isConfigured() {
        return loadConfig().isValid();
    }

    public DeliveryResult sendPasswordResetEmail(String toEmail, String rawResetToken, int expiryMinutes) {
        EmailConfig cfg = loadConfig();
        if (!cfg.isValid()) {
            return DeliveryResult.notConfigured();
        }
        try {
            sendViaStartTlsSmtp(cfg, toEmail, rawResetToken, expiryMinutes);
            return new DeliveryResult(true, true, "Password reset instructions sent.");
        } catch (IOException e) {
            return new DeliveryResult(true, false,
                    "Unable to deliver recovery email through configured SMTP server: " + e.getMessage());
        }
    }

    private void sendViaStartTlsSmtp(EmailConfig cfg, String toEmail, String rawToken, int expiryMinutes)
            throws IOException {
        try (Socket plain = new Socket()) {
            plain.connect(new InetSocketAddress(cfg.host(), cfg.port()), 10_000);
            plain.setSoTimeout(10_000);

            BufferedReader reader = new BufferedReader(new InputStreamReader(plain.getInputStream(), StandardCharsets.US_ASCII));
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(plain.getOutputStream(), StandardCharsets.US_ASCII));

            expectCode(reader, "220");
            sendCommand(writer, "EHLO equipmentcare.local");
            expectCode(reader, "250");

            sendCommand(writer, "STARTTLS");
            expectCode(reader, "220");

            SSLSocketFactory sslFactory = (SSLSocketFactory) SSLSocketFactory.getDefault();
            try (SSLSocket tls = (SSLSocket) sslFactory.createSocket(plain, cfg.host(), cfg.port(), true)) {
                tls.startHandshake();
                BufferedReader tlsReader = new BufferedReader(new InputStreamReader(tls.getInputStream(), StandardCharsets.UTF_8));
                BufferedWriter tlsWriter = new BufferedWriter(new OutputStreamWriter(tls.getOutputStream(), StandardCharsets.UTF_8));

                sendCommand(tlsWriter, "EHLO equipmentcare.local");
                expectCode(tlsReader, "250");

                sendCommand(tlsWriter, "AUTH LOGIN");
                expectCode(tlsReader, "334");
                sendCommand(tlsWriter, Base64.getEncoder().encodeToString(cfg.username().getBytes(StandardCharsets.UTF_8)));
                expectCode(tlsReader, "334");
                sendCommand(tlsWriter, Base64.getEncoder().encodeToString(cfg.password().getBytes(StandardCharsets.UTF_8)));
                expectCode(tlsReader, "235");

                sendCommand(tlsWriter, "MAIL FROM:<" + cfg.fromAddress() + ">");
                expectCode(tlsReader, "250");
                sendCommand(tlsWriter, "RCPT TO:<" + toEmail + ">");
                expectCode(tlsReader, "250");
                sendCommand(tlsWriter, "DATA");
                expectCode(tlsReader, "354");

                String body = "From: EquipmentCare <" + cfg.fromAddress() + ">\r\n"
                        + "To: <" + toEmail + ">\r\n"
                        + "Subject: EquipmentCare Password Recovery\r\n"
                        + "Content-Type: text/plain; charset=UTF-8\r\n\r\n"
                        + "A password reset was requested for your EquipmentCare account.\r\n\r\n"
                        + "Your single-use reset token (expires in " + expiryMinutes + " minutes):\r\n"
                        + rawToken + "\r\n\r\n"
                        + "If you did not request this, you can safely ignore this message.\r\n.\r\n";
                tlsWriter.write(body);
                tlsWriter.flush();
                expectCode(tlsReader, "250");

                sendCommand(tlsWriter, "QUIT");
            }
        }
    }

    private void sendCommand(BufferedWriter writer, String command) throws IOException {
        writer.write(command + "\r\n");
        writer.flush();
    }

    private void expectCode(BufferedReader reader, String prefix) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.length() >= 4 && line.charAt(3) == '-') {
                continue;
            }
            if (!line.startsWith(prefix)) {
                throw new IOException("SMTP error response: " + line);
            }
            return;
        }
        throw new IOException("Unexpected end of SMTP stream.");
    }

    private String readSetting(String envName, String propName) {
        String prop = System.getProperty(propName);
        if (notBlank(prop)) {
            return prop.trim();
        }
        String env = System.getenv(envName);
        return notBlank(env) ? env.trim() : "";
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}

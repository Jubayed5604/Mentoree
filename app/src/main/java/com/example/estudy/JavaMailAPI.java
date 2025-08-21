package com.example.estudy;

import android.os.AsyncTask;
import java.util.Properties;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class JavaMailAPI extends AsyncTask<Void, Void, Void> {

    private String recipientEmail, subject, message;

    public JavaMailAPI(String recipientEmail, String subject, String message) {
        this.recipientEmail = recipientEmail;
        this.subject = subject;
        this.message = message;
    }

    @Override
    protected Void doInBackground(Void... voids) {
        try {
            Properties props = new Properties();
            props.put("mail.smtp.host", "smtp.gmail.com");
            props.put("mail.smtp.port", "587");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");

            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication("estudy2218@gmail.com", "xgrm dztp xgdj howx");
                }
            });

            Message messageObj = new MimeMessage(session);
            messageObj.setFrom(new InternetAddress("estudy2218@gmail.com"));
            messageObj.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
            messageObj.setSubject(subject);
            messageObj.setText(message);

            Transport.send(messageObj);

        }
        catch (MessagingException e) {
            e.printStackTrace();
        }
        return null;
    }
}

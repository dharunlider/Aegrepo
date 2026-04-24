package org.kreyzon.stripe.service;

import io.jsonwebtoken.io.IOException;
import org.kreyzon.stripe.entity.RegistrationAdvance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class EmailServiceForRegister {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private TemplateEngine templateEngine;

    @Async
    public void sendRegistrationEmail(RegistrationAdvance enrollment) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    "UTF-8"
            );

            DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            LocalDate dob = LocalDate.parse(enrollment.getDob(), inputFormatter);
            String formattedDob = dob.format(outputFormatter);


            // Add registration variables
            Context context = new Context();
            context.setVariable("name", enrollment.getName());
            context.setVariable("email", enrollment.getEmail());
            context.setVariable("phone", enrollment.getPhone());
            context.setVariable("dob", formattedDob);
            context.setVariable("course", enrollment.getBatch().getCourse());

            String commencementDate = enrollment.getScheduleDate().get(0).getStartDate()
                    .plusYears(1)
                    .minusDays(1)
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

            context.setVariable("commencementDate", commencementDate);
            if (enrollment.getBatch() != null) {
                context.setVariable("batchName", enrollment.getBatch().getName());
                context.setVariable("modules", enrollment.getBatch().getModuleDetails());
            }

            // Render HTML
            String htmlContent = templateEngine.process("registration-email", context);
            helper.setTo(enrollment.getEmail());
            helper.setSubject("Welcome to AEG International College");
            helper.setText(htmlContent, true);

            // Load and attach logo image
//            ClassPathResource logoImage = new ClassPathResource("/AEG-Logo.png");
//            helper.addInline("logoImage", logoImage);

            // Send email
            mailSender.send(message);

        } catch (MessagingException | IOException e) {
            e.printStackTrace();
        }
    }
}

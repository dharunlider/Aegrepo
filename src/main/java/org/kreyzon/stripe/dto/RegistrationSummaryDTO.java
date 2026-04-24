package org.kreyzon.stripe.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegistrationSummaryDTO {
    private Long id;
    private String course;
    private String email;
    private String name;
    private String profileUrl;
    private String customId;
    private StudentSummaryDTO student;

    public RegistrationSummaryDTO(Long id, String course, String email, String name, String profileUrl, String customId, StudentSummaryDTO student) {
        this.id = id;
        this.course = course;
        this.email = email;
        this.name = name;
        this.profileUrl = profileUrl;
        this.customId = customId;
        this.student = student;
    }

}

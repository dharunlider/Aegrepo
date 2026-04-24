package org.kreyzon.stripe.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StudentSummaryDTO {
    private Long id;
    private String name;
    private String email;
    private String phone;
    private String gender;
    private String dob;
    private String profileUrl;
    private String customId;

    public StudentSummaryDTO(Long id, String name, String email, String phone, String gender, String dob, String profileUrl, String customId) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.gender = gender;
        this.dob = dob;
        this.profileUrl = profileUrl;
        this.customId = customId;
    }

}


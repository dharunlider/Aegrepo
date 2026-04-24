package org.kreyzon.stripe.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;


@Getter
@Setter
@Embeddable
public class InstitutionDetails {
    private String institution;
    private String toYear;
    private String fromYear;
    private String qualificationsAchieved;
    private String country;
    private String EducationCertificateNo;
}

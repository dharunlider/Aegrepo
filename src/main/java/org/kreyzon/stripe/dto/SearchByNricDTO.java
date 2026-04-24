package org.kreyzon.stripe.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
//@AllArgsConstructor
public class SearchByNricDTO {

    private String name;
    private String nric;
    private String course;
    private String customId;

    private double remainingCourseFee;
    private double remainingRegistrationFee;

    public SearchByNricDTO(String name, String nric, String course,String customId, Double remainingCourseFee, Double remainingRegistrationFee) {
        this.name = name;
        this.nric = nric;
        this.course = course;
        this.customId = customId;
        this.remainingCourseFee = remainingCourseFee; // Use the correct field name
        this.remainingRegistrationFee = remainingRegistrationFee; // Use the correct field name
    }
}

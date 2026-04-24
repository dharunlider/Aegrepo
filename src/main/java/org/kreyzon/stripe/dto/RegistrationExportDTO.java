package org.kreyzon.stripe.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Getter
@Setter
public class RegistrationExportDTO {
    private String studentCustomId;
    private String type; // Full-time / Part-time
    private String status;
    private String name;
    private String nric; // FIN No.
    private String citizenship;
    private String passport;
    private String passportExpiryDate;
    private String dob;
    private String gender;
    private String courseCode; // You can get from Batch
    private String courseTitle;
    private String durationType;
    private int months;
    private String courseStartDate;
    private String courseExpectedEndDate;
    private String moduleProgress; // e.g., 16/20
    private String feesProtectionDetails;
    private String email;
    private String phone;
    private String address;
    private String highestQualification;
    private int age;
    private Long totalCourseFee;
    private Long registrationFee;
    private double noOfInstallments;
    private double totalPaid;
    private double totalOutstanding;
    private double currentOutstanding;
    private double totalCourseFeePaid;
    private double expectedFeeTillNow;

}

package org.kreyzon.stripe.dto;

import lombok.Getter;
import lombok.Setter;
import org.kreyzon.stripe.entity.InstitutionDetails;
import org.kreyzon.stripe.entity.WorkExpirence;

import java.time.LocalDate;

import java.util.List;


@Getter
@Setter
public class EnrollmentDTO {
    private Long id;  // matches RegistrationAdvance id
    private String type;  // matches RegistrationAdvance type
    private String address;  // matches RegistrationAdvance address
    private String durationType;
    private String brotherName;  //
    private String brotherPhoneNo;
    private String citizenship;  //
    private String companyname;  //
    private String course;  // match
    private Long courseFee;  // matc
    private String currentAddress;
    private String designation;  //
    private Long discountAmount;  //
    private String dob;  // matches
    private String education;  // ma
    private String email;  // matche
    private LocalDate enrollmentDate;
    private LocalDate offerDate;
    private String employmentstatus;
    private String fatherName;  // mat
    private String fatherPhoneNo;  // eNo
    private String name;  // matches R
    private String gender;  // matches
    private String intake;  // matches
    private String nric;  // matches R
    private String officephone;  // ma
    private String passport;  // match
    private String passportExpiryDate;
    private String password;  // match
    private String phone;  // matches
    private String postalcode;  // mat
    private String profileUrl;  // mat
    private String race;  // matches R
    private String religion;  // match
    private int startModulus;  // matc
    private String status;  // matches
    private Long batchId;  // maps to
    private String intakeId;  // maps

    // Fields not present in Registrat
    private String salary;  // not pre
    private String corporatecompanysponsored;
    private Long registrationFee;  // not prese
    private int endModulus;  // not present in
    private String approve;  // not present in
    private String relationship;
    private String nricdoc;
    private String passportdoc;
    private String educationdoc;
    private String customId;
    private String martialStatus;
    private String proofType;


    private List<InstitutionDetails> institutionDetails;  // matches RegistrationAdvance institutionDetails
    private List<WorkExpirence> workExpirences;
}
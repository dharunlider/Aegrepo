package org.kreyzon.stripe.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
public class Alumni {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Reference to the original RegistrationAdvance record
    @Column(nullable = false)
    private Long registrationAdvanceId;

    // Personal Details
    private String name;
    private String gender;
    private String dob;
    private String nric;
    private String passport;
    private String passportExpiryDate;
    private String citizenship;
    private String fatherName;
    private String fatherPhoneNo;
    private String brotherName;
    private String brotherPhoneNo;
    private String religion;
    private String email;
    private String phone;
    private String officephone;
    private String currentAddress;
    private String address;
    private String designation;
    private String relationship;
    // Course and Enrollment Details
    private String type; // Full-time/Part-time
    private String course;
    private String intakeId;
    private LocalDate enrolledDate;
    private LocalDate offerDate;
    private String approve; // Approval status
    private String status; // Active/Alumni/etc.
    private int startModulus;
    private int endModulus;

    // Fees and Discounts
    private Long courseFee;
    private Long discountAmount;
    private Long registrationFee;

    // Document URLs
    private String profileUrl;
    private String nricdoc;
    private String passportdoc;
    private String educationdoc;



    @ElementCollection
    private List<CourseFee> courseFees = new ArrayList<>();

    // Schedule Dates
    @ElementCollection
    private List<ScheduleDate> scheduleDate;

    // Educational and Work Experience Details
    @ElementCollection
    private List<InstitutionDetails> institutionDetails;

    @ElementCollection
    private List<WorkExpirence> workExpirences;

    // Batch Relationship
    @ManyToOne
    @JoinColumn(name = "batch_id", nullable = true)
    private Batch batch;

    // Metadata for Alumni
    private LocalDate movedToAlumniDate; // When the record was moved to Alumni
    private String reasonForAlumni; // Reason for alumni status (e.g., course completed, withdrew)

    private String proofType;

    // Additional metadata fields can be added here as needed
}
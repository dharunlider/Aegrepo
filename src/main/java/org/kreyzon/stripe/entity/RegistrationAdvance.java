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
    public class RegistrationAdvance {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private String type;
        private String StudentCustomId;
        private String durationType;
        private String address;
        private String brotherName;
        private String brotherPhoneNo;
        private String citizenship;
//        private String companyname;
//        private String corporatecompanysponsored;
        private String course;
        private Long courseFee;
        private String currentAddress;
        private String designation;
        private Long discountAmount;
        private String dob;
//        private String education;
        private String email;
        private int endModulus;
        private LocalDate enrolledDate;
//        private String employmentstatus;
        private String fatherName;
        private String fatherPhoneNo;
        private String name;
        private String gender;
//        private String intake;
        private String nric;
        private String approve;
        private String officephone;
        private String passport;
        private String passportExpiryDate;
        private String password;
        private String phone;
//        private String postalcode;
        private String profileUrl;
//        private String race;
        private String religion;
//        private String salary;
        private int startModulus;
        private String status;
        private Long registrationFee;
        private String martialStatus;
        private String nricdoc;
        private String passportdoc;
        private String educationdoc;
        private LocalDate offerDate;
        private LocalDate transcriptIssueDate;
        private String transcriptNumber;

        @ElementCollection
        private List<InstitutionDetails> institutionDetails;
        @ElementCollection
        private List<WorkExpirence> workExpirences;


        @ElementCollection(fetch = FetchType.EAGER)
        private List<ScheduleDate> scheduleDate;
        @ManyToOne
        @JoinColumn(name = "student_id", nullable = false)
        private Student student;
        @ManyToOne
        @JoinColumn(name = "batch_id", nullable = false)
        private Batch batch;

        @Column(name = "intake_id")
        private String intakeId;


        // Added courseFee as an ElementCollection
        @ElementCollection
        private List<CourseFee> courseFees = new ArrayList<>();

        private String customId;

        @ElementCollection
        private List<MarkSheet> markSheets = new ArrayList<>();
        private String proofType;
        private String relationship;

    }

package org.kreyzon.stripe.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.Embeddable;
import javax.persistence.Column;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Embeddable
public class CourseFee {

    @Column(unique = true, nullable = false)
    private String invoiceNumber;
    private LocalDateTime date;
    private String studentName;
    @Column(nullable = false)
    private String feestype;
    private String finNric;
    private String course;
    private String description;
    private Double amount;
    private Double discount;
    private double courseFeebalance; // Field to store course fee balance
    private double registrationFeebalance; // Field to store registration fee balance
    private String customId;
    private double paymentfor;
    private LocalDate intakedate;
    private String gender;
    private String proofType;


}

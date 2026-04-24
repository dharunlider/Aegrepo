package org.kreyzon.stripe.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class CombinedAssessmentSubmissionDTO {

    //Asessment
    private Long id;
    private Long batchId;
    private String moduleName;
    private String description;
    private String url;
    private LocalDateTime createdAt;

    // Submission fields (nullable if not submitted)
    private Long submissionId;
    private Long studentId;
    private Long trentAssessmentId;
    private String submissionUrl;
    private LocalDateTime submittedAt;
    private String intakeId;
    private String grade;
    private String comments;
    private String approver;
    private LocalDateTime approvedAt;
}

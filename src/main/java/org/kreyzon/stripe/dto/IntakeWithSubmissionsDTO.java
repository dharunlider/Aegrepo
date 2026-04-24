package org.kreyzon.stripe.dto;

import lombok.Getter;
import lombok.Setter;
import org.kreyzon.stripe.entity.IntakeDetails;
import org.kreyzon.stripe.entity.StudentSubmission;
import org.kreyzon.stripe.entity.TrentAssessment;

import java.util.List;

@Getter
@Setter
public class IntakeWithSubmissionsDTO {
    private IntakeDetails intakeDetails;
    private List<StudentSubmission> submissions;
    private List<TrentAssessment> assessments;
    private List<CombinedAssessmentSubmissionDTO> combained;

    public IntakeWithSubmissionsDTO(IntakeDetails intakeDetails,
                                    List<StudentSubmission> submissions,
                                    List<TrentAssessment> assessments,
                                    List<CombinedAssessmentSubmissionDTO> combained) {
        this.intakeDetails = intakeDetails;
        this.submissions = submissions;
        this.assessments = assessments;
        this.combained = combained;
    }

    // Getters and setters
}

package org.kreyzon.stripe.dto;

import lombok.Getter;
import lombok.Setter;
import org.kreyzon.stripe.entity.Student;
import org.kreyzon.stripe.entity.StudentSubmission;

import java.util.List;
import java.util.Map;

@Getter
@Setter
public class StudentAssessmentOverviewDTO {

    private Student student;
    private Map<String, Double> averageGradesPerModule; // moduleName -> total assessments
    private List<StudentSubmission> submissions;
}

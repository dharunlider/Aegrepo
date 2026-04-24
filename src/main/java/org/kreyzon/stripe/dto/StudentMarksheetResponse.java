package org.kreyzon.stripe.dto;

import lombok.Getter;
import lombok.Setter;
import org.kreyzon.stripe.entity.Student;

import java.util.Map;

@Getter
@Setter
public class StudentMarksheetResponse {

    private Map<String, Integer> averageGradesPerModule;
    private Student student;
}

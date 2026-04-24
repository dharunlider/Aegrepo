package org.kreyzon.stripe.repository;

import org.kreyzon.stripe.entity.StudentSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentSubmissionRepository extends JpaRepository<StudentSubmission, Long> {
    List<StudentSubmission> findByTrentAssessmentId(Long trentAssessmentId);
    List<StudentSubmission> findByStudentId(Long studentId);

    List<StudentSubmission> findByBatchId(Long batchId);
    List<StudentSubmission> findByIntakeId(String intakeId);
    List<StudentSubmission> findByBatchIdAndIntakeId(Long batchId, String intakeId);

    @Query("SELECT s FROM StudentSubmission s WHERE s.studentId = (SELECT st.id FROM Student st WHERE st.customId = :customId)")
    List<StudentSubmission> findByStudentCustomId(@Param("customId") String customId);


}
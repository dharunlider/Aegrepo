package org.kreyzon.stripe.repository;

import org.kreyzon.stripe.entity.RegistrationAdvance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RegistrationAdvanceRepository extends JpaRepository<RegistrationAdvance, Long> {

//    List<RegistrationAdvance> findByApprove(String approve);

//    RegistrationAdvance findBySessionId(String sessionId);

    //    List<RegistrationAdvance> findByApproveAndPaymentTypeAndPaymentStatus(String approve, String paymentType, String paymentStatus);

    Optional<RegistrationAdvance> findByNric(String nric);

    List<RegistrationAdvance> findByBatchId(Long batchId);

    @Query("SELECT COUNT(r) FROM RegistrationAdvance r WHERE r.batch.id = :batchId AND r.status = 'Active'")
    long countActiveStudentsByBatchId(@Param("batchId") Long batchId);

    List<RegistrationAdvance> findByStudentId(Long studentId);
    List<RegistrationAdvance> findByCustomId(String customID);

    List<RegistrationAdvance> findByStatus(String status);

    List<RegistrationAdvance> findAllByStatusAndEnrolledDateBefore(String status, LocalDate enrolledDate);

    List<RegistrationAdvance> findAllByStatus(String status);

    @Query("SELECT r FROM RegistrationAdvance r WHERE r.intakeId = :intakeId AND r.status = 'Active'")
    List<RegistrationAdvance> findActiveStudentsByIntakeId(String intakeId);

    @Query("SELECT cf.studentName, cf.date, cf.amount, cf.invoiceNumber " +
            "FROM RegistrationAdvance ra JOIN ra.courseFees cf " +
            "WHERE cf.date BETWEEN :startDate AND :endDate")
    List<Object[]> findCourseFeeDetailsByDateRange(@Param("startDate") LocalDateTime startDate,
                                                   @Param("endDate") LocalDateTime endDate);

    @Query("SELECT r FROM RegistrationAdvance r WHERE r.id = :registrationAdvanceId AND r.status = :status")
    RegistrationAdvance findByRegistrationAdvanceIdAndStatus(@Param("registrationAdvanceId") Long registrationAdvanceId,
                                                             @Param("status") String status);


    @Query("SELECT r FROM RegistrationAdvance r WHERE r.nric = :nric AND (r.status = 'Active' OR r.status = 'Alumni')")
    Optional<RegistrationAdvance> findByNricAndStatus(@Param("nric") String nric);

    @Query("SELECT COUNT(r) > 0 FROM RegistrationAdvance r " +
            "WHERE (r.nric = :nric OR r.email = :email) " +
            "AND r.status IN ('Active', 'Alumni')")
    boolean existsByNricOrEmailAndStatus(@Param("nric") String nric, @Param("email") String email);

    List<RegistrationAdvance> findByIntakeId(String intakeId);

    Optional<RegistrationAdvance> findByStudentNricAndStudentEmailAndStudentDob(String nric, String email, String dob);


}

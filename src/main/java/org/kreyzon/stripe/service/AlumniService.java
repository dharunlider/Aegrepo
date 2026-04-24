package org.kreyzon.stripe.service;

import org.kreyzon.stripe.entity.Alumni;
import org.kreyzon.stripe.entity.RegistrationAdvance;
import org.kreyzon.stripe.entity.ScheduleDate;
import org.kreyzon.stripe.entity.User;
import org.kreyzon.stripe.repository.AlumniRepository;
import org.kreyzon.stripe.repository.RegistrationAdvanceRepository;
import org.kreyzon.stripe.repository.StudentRepository;
import org.kreyzon.stripe.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class AlumniService {

    @Autowired
    private RegistrationAdvanceRepository registrationAdvanceRepository;
    @Autowired
    private StudentRepository studentRepository;
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AlumniRepository alumniRepository;

    @Transactional
    public void moveToAlumni(Long registrationAdvanceId, String reason) {
        RegistrationAdvance registrationAdvance = registrationAdvanceRepository.findById(registrationAdvanceId)
                .orElseThrow(() -> new RuntimeException("Registration not found"));

        Alumni alumni = new Alumni();
        // Populate alumni fields based on registrationAdvance
        alumni.setRegistrationAdvanceId(registrationAdvance.getId());
        alumni.setName(registrationAdvance.getName());
        alumni.setGender(registrationAdvance.getGender());
        alumni.setDob(registrationAdvance.getDob());
        alumni.setNric(registrationAdvance.getNric());
        alumni.setPassport(registrationAdvance.getPassport());
        alumni.setPassportExpiryDate(registrationAdvance.getPassportExpiryDate());
        alumni.setCitizenship(registrationAdvance.getCitizenship());
        alumni.setFatherName(registrationAdvance.getFatherName());
        alumni.setFatherPhoneNo(registrationAdvance.getFatherPhoneNo());
        alumni.setBrotherName(registrationAdvance.getBrotherName());
        alumni.setBrotherPhoneNo(registrationAdvance.getBrotherPhoneNo());
        alumni.setReligion(registrationAdvance.getReligion());
        alumni.setEmail(registrationAdvance.getEmail());
        alumni.setPhone(registrationAdvance.getPhone());
        alumni.setOfficephone(registrationAdvance.getOfficephone());
        alumni.setCurrentAddress(registrationAdvance.getCurrentAddress());
        alumni.setAddress(registrationAdvance.getAddress());
        alumni.setDesignation(registrationAdvance.getDesignation());
        alumni.setType(registrationAdvance.getType());
        alumni.setCourse(registrationAdvance.getCourse());
        alumni.setIntakeId(registrationAdvance.getIntakeId());
        alumni.setEnrolledDate(registrationAdvance.getEnrolledDate());
        alumni.setOfferDate(registrationAdvance.getOfferDate());
        alumni.setApprove(registrationAdvance.getApprove());
        alumni.setStatus("Alumni"); // Set status to Alumni
        alumni.setStartModulus(registrationAdvance.getStartModulus());
        alumni.setEndModulus(registrationAdvance.getEndModulus());
        alumni.setCourseFee(registrationAdvance.getCourseFee());
        alumni.setDiscountAmount(registrationAdvance.getDiscountAmount());
        alumni.setRegistrationFee(registrationAdvance.getRegistrationFee());
        alumni.setProfileUrl(registrationAdvance.getProfileUrl());
        alumni.setNricdoc(registrationAdvance.getNricdoc());
        alumni.setPassportdoc(registrationAdvance.getPassportdoc());
        alumni.setEducationdoc(registrationAdvance.getEducationdoc());
        alumni.setMovedToAlumniDate(LocalDate.now()); // Set the current date
        alumni.setReasonForAlumni(reason); // Set the reason for alumni status
        alumni.setRelationship(registrationAdvance.getRelationship());
        alumni.setProofType(registrationAdvance.getProofType());


        alumni.setInstitutionDetails(
                registrationAdvance.getInstitutionDetails() != null
                        ? new ArrayList<>(registrationAdvance.getInstitutionDetails())
                        : new ArrayList<>()
        );

        if (registrationAdvance.getInstitutionDetails() != null) {
            alumni.setInstitutionDetails(new ArrayList<>(registrationAdvance.getInstitutionDetails()));
        } else {
            alumni.setInstitutionDetails(new ArrayList<>());
        }

        if (registrationAdvance.getWorkExpirences() != null) {
            alumni.setWorkExpirences(new ArrayList<>(registrationAdvance.getWorkExpirences()));
        } else {
            alumni.setWorkExpirences(new ArrayList<>());
        }

        if (registrationAdvance.getScheduleDate() != null) {
            alumni.setScheduleDate(new ArrayList<>(registrationAdvance.getScheduleDate()));
        } else {
            alumni.setScheduleDate(new ArrayList<>());
        }

        alumni.setCourseFees(new ArrayList<>(registrationAdvance.getCourseFees()));


        alumniRepository.save(alumni);

        // Update the RegistrationAdvance status to Alumni
        registrationAdvance.setStatus("Alumni");
        registrationAdvance.getStudent().setStatus("Alumni");

//      updateUserStatus(registrationAdvance.getStudent().getId(), "Alumni");
        registrationAdvanceRepository.save(registrationAdvance);
    }

    // Method to move all students to alumni based on the end date of their last schedule date
    @Transactional
    public void moveExpiredStudentsToAlumni() {
        List<RegistrationAdvance> activeStudents = registrationAdvanceRepository.findAllByStatus("Active");

        for (RegistrationAdvance registrationAdvance : activeStudents) {
            List<ScheduleDate> scheduleDates = registrationAdvance.getScheduleDate();
            if (!scheduleDates.isEmpty()) {
                ScheduleDate lastScheduleDate = scheduleDates.get(scheduleDates.size() - 1);
                LocalDate endDate = lastScheduleDate.getEndDate(); // Get the end date from the last schedule date
                boolean isFullyPaid = registrationAdvance.getCourseFees().stream()
                        .allMatch(courseFee -> courseFee.getCourseFeebalance() == 0 && courseFee.getRegistrationFeebalance() == 0);

// Check if the end date has passed
                if (endDate != null && endDate.isBefore(LocalDate.now()) && isFullyPaid) {
                    moveToAlumni(registrationAdvance.getId(), "Course completed or expired");
                }
            }
        }
    }

//    public Alumni getAlumniByNric(String nric) {
//        return alumniRepository.findByNric(nric)
//                .orElseThrow(() -> new RuntimeException("Alumni not found with NRIC: " + nric));
//    }
//    private void updateUserStatus(Long sfid, String status) {
//        User user = userRepository.findById(sfid) // Ensure sfid is a Long
//                .orElseThrow(() -> new RuntimeException("User not found"));
//        user.setStatus(status);
//        userRepository.save(user);
//    }

}

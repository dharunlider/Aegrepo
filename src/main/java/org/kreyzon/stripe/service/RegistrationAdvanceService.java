package org.kreyzon.stripe.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.color.PDColor;
import org.apache.pdfbox.pdmodel.graphics.color.PDDeviceRGB;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.kreyzon.stripe.dto.*;
import org.kreyzon.stripe.entity.*;
import org.kreyzon.stripe.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring5.SpringTemplateEngine;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import javax.mail.util.ByteArrayDataSource;
import javax.transaction.Transactional;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;


@Slf4j
@Service
public class RegistrationAdvanceService {
    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private RegistrationAdvanceRepository registrationAdvanceRepository;
    @Autowired
    IntakeCounterRepository intakeCounterRepository;

    @Autowired
    private SpringTemplateEngine templateEngine;

    @Autowired
    private  IntakeDetailsRepository intakeDetailsRepository;

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    public List<RegistrationAdvance> getAllEnrollments() {
        return registrationAdvanceRepository.findAll();
    }


    public List<RegistrationAdvance> getRegistrationAdvancesByStudentId(Long studentId) {
        // Implement logic to fetch registration advances by student ID from your data source (e.g., database)
        return registrationAdvanceRepository.findByStudentId(studentId);
    }

    public List<Map<String, Object>> getCourseFeeDetailsByDateRange(LocalDate startDate, LocalDate endDate) {
        LocalDateTime startDateTime = startDate.atStartOfDay(); // 2025-03-01 00:00:00
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59); // 2025-03-01 23:59:59

        List<Object[]> rawData = registrationAdvanceRepository.findCourseFeeDetailsByDateRange(startDateTime, endDateTime);

        List<Map<String, Object>> responseData = new ArrayList<>();
        for (Object[] item : rawData) {
            Map<String, Object> record = new HashMap<>();
            record.put("studentName", item[0]);
            record.put("date", item[1]);
            record.put("amount", item[2]);
            record.put("invoiceNumber", item[3]);
            responseData.add(record);
        }

        return responseData;
    }

    public List<RegistrationAdvance> getRegistrationsByStatus(String status) {
        return registrationAdvanceRepository.findByStatus(status);
    }

    public RegistrationAdvance enrollStudent(EnrollmentDTO enrollmentDTO, int startModulus, LocalDate enrollmentDate) {
        Optional<Batch> batchOpt = batchRepository.findById(enrollmentDTO.getBatchId());
        RegistrationAdvance reg = new RegistrationAdvance();

        if (batchOpt.isPresent()) {
            Batch batch = batchOpt.get();

            // Assuming getDay() returns a String, e.g., "MONDAY"
            String startDayString = batch.getDays().get(0).getDay(); // First day as start
            String endDayString = batch.getDays().get(batch.getDays().size() - 1).getDay(); // Last day as end

// Convert String to DayOfWeek
            DayOfWeek startDay = DayOfWeek.valueOf(startDayString.toUpperCase());
            DayOfWeek endDay = DayOfWeek.valueOf(endDayString.toUpperCase()); // Dynamically choose the end day

            Batch batch1 = batchRepository.findById(batch.getId())
                    .orElseThrow(() -> new RuntimeException("Batch not found"));
            // Build mark sheet from batch modules
            List<MarkSheet> markSheets = new ArrayList<>();
            for (ModuleDetails moduleDetail : batch1.getModuleDetails()) {
                markSheets.add(new MarkSheet(
                        moduleDetail.getModuleName(),      // module
                        moduleDetail.getModuleNameCode(),      // moduleCode (make sure this getter exists)
                        -1                                 // default mark

                ));
                System.out.println("Module: " + moduleDetail.getModuleName() + ", Code: " + moduleDetail.getModuleNameCode());

            }
            reg.setMarkSheets(markSheets);

            // Create and save the new student
            Student student = new Student();
            student.setName(enrollmentDTO.getName());
            student.setNric(enrollmentDTO.getNric());
            student.setEmail(enrollmentDTO.getEmail());
            student.setPhone(enrollmentDTO.getPhone());
            student.setGender(enrollmentDTO.getGender());
            student.setDob((enrollmentDTO.getDob()));
            student.setPassword(enrollmentDTO.getPassword()); // Ensure password is securely hashed later
            student.setDesignation(enrollmentDTO.getDesignation());
            student.setProfileUrl(enrollmentDTO.getProfileUrl());
            student.setStatus("New");
            student.setType(enrollmentDTO.getType());
            student.setApprove(enrollmentDTO.getApprove());// Set profileUrl here
            student = studentRepository.save(student);
            student.setCustomId(enrollmentDTO.getCustomId());

            // Create and save the new user
            User user = new User();
            user.setName(enrollmentDTO.getName());
            user.setEmail(enrollmentDTO.getEmail());
            String encodedPassword = passwordEncoder.encode(enrollmentDTO.getPassword());
            user.setPassword(encodedPassword);
            user.setUserId(UUID.randomUUID().toString());
            user.setStatus("New");
            user.setUsertype(1);
            user.setSfid(student.getId());
            userRepository.save(user);


            RegistrationAdvance enrollment = new RegistrationAdvance();
            enrollment.setStudent(student);
            enrollment.setBatch(batch);
            enrollment.setEnrolledDate(enrollmentDTO.getEnrollmentDate());
            System.out.println("enrollment offer: " + enrollmentDTO.getOfferDate());
            enrollment.setOfferDate(enrollmentDTO.getOfferDate());
            enrollment.setName(enrollmentDTO.getName());
            enrollment.setNric(enrollmentDTO.getNric());
            enrollment.setType(enrollmentDTO.getType());
            enrollment.setRegistrationFee(batch.getRegistrationFee()); // Assuming batch has a registration fee
            enrollment.setCourseFee(batch.getCourseFee()); // Assuming batch has a course fee
            enrollment.setDiscountAmount(enrollmentDTO.getDiscountAmount());
            enrollment.setEmail(enrollmentDTO.getEmail());
            enrollment.setDurationType(enrollmentDTO.getDurationType());
            enrollment.setMartialStatus(enrollmentDTO.getMartialStatus());

            enrollment.setCustomId(enrollmentDTO.getCustomId());
            // Set personal details
            enrollment.setDob(enrollmentDTO.getDob());
//            enrollment.setEducation(enrollmentDTO.getEducation());
            enrollment.setGender(enrollmentDTO.getGender());
            enrollment.setDesignation(enrollmentDTO.getDesignation());
            enrollment.setAddress(enrollmentDTO.getAddress());
            enrollment.setApprove(enrollmentDTO.getApprove());
            enrollment.setCurrentAddress(enrollmentDTO.getCurrentAddress());
            enrollment.setDesignation(enrollmentDTO.getDesignation());
            enrollment.setCitizenship(enrollmentDTO.getCitizenship());
//            enrollment.setCompanyname(enrollmentDTO.getCompanyname());
            enrollment.setPassport(enrollmentDTO.getPassport());
            enrollment.setPassportExpiryDate(enrollmentDTO.getPassportExpiryDate());
            enrollment.setFatherName(enrollmentDTO.getFatherName());
            enrollment.setBrotherName(enrollmentDTO.getBrotherName());
            enrollment.setFatherPhoneNo(enrollmentDTO.getFatherPhoneNo());
            enrollment.setBrotherPhoneNo(enrollmentDTO.getBrotherPhoneNo());
            enrollment.setReligion(enrollmentDTO.getReligion());
            enrollment.setPhone(enrollmentDTO.getPhone());
            enrollment.setOfficephone(enrollmentDTO.getOfficephone());
            enrollment.setRelationship(enrollmentDTO.getRelationship());
            enrollment.setProofType(enrollmentDTO.getProofType());
//            enrollment.setRace(enrollmentDTO.getRace());
//            enrollment.setSalary(enrollmentDTO.getSalary());
//            enrollment.setIntake(enrollmentDTO.getIntake());
            enrollment.setPassword(enrollmentDTO.getPassword());
            enrollment.setProfileUrl(enrollmentDTO.getProfileUrl());
            enrollment.setCourse(enrollmentDTO.getCourse());
            enrollment.setNricdoc(enrollmentDTO.getNricdoc());
            enrollment.setPassportdoc(enrollmentDTO.getPassportdoc());
            enrollment.setEducationdoc(enrollmentDTO.getEducationdoc());


            enrollment.setStartModulus(startModulus);
            // Set postal code and employment status
//            enrollment.setPostalcode(enrollmentDTO.getPostalcode());
//            enrollment.setEmploymentstatus(enrollmentDTO.getEmploymentstatus());

            // Set educational and work experience details
            enrollment.setInstitutionDetails(enrollmentDTO.getInstitutionDetails());
            enrollment.setWorkExpirences(enrollmentDTO.getWorkExpirences());

            // Calculate and set dates
            LocalDate startDate = calculateEnrollmentStartDate(enrollmentDate,startModulus,startDay);
            LocalDate endDate = calculateEnrollmentEndDate(startDate,endDay);
            enrollment.setStartModulus(startModulus);
            enrollment.setEnrolledDate(enrollmentDate);

            // Set end modulus based on batch type and start modulus
            int duration = 12;
            int endModulus = (startModulus + duration - 1) % 12;

            // Automatically calculate start dates for subsequent moduli
            enrollment = calculateSubsequentModuliStartDates(enrollment, batch.getType(), startModulus);
            enrollment.setMarkSheets(markSheets);
            // Save enrollment
            return registrationAdvanceRepository.save(enrollment);
        }
        return null;
    }

    private LocalDate calculateEnrollmentStartDate(LocalDate enrollmentDate,int startModulus ,DayOfWeek startDay) {
        LocalDate startDate = enrollmentDate;

        startDate = enrollmentDate.with(TemporalAdjusters.firstDayOfNextMonth())
                .with(TemporalAdjusters.nextOrSame(startDay));

        return startDate;
    }

    private LocalDate calculateEnrollmentEndDate(LocalDate startDate ,DayOfWeek endDay) {
        LocalDate endDate = startDate;

        endDate = startDate.with(TemporalAdjusters.lastDayOfMonth())
                .with(TemporalAdjusters.previousOrSame(endDay));

        return endDate;
    }


    private RegistrationAdvance calculateSubsequentModuliStartDates(RegistrationAdvance enrollment, String batchType, int startModulus) {

        // Create a new instance for the next enrollment
        RegistrationAdvance nextEnrollment = new RegistrationAdvance();

        nextEnrollment.setBatch(enrollment.getBatch());
        nextEnrollment.setRegistrationFee(enrollment.getRegistrationFee());

        // Setting only the relevant fields
        nextEnrollment.setStudent(enrollment.getStudent());
        nextEnrollment.setType(enrollment.getType());
        nextEnrollment.setBatch(enrollment.getBatch());
        nextEnrollment.setEnrolledDate(enrollment.getEnrolledDate());
        System.out.println("calculate offer: " + enrollment.getOfferDate());
        nextEnrollment.setOfferDate(enrollment.getOfferDate());
        nextEnrollment.setNric(enrollment.getNric());
        nextEnrollment.setEmail(enrollment.getEmail());
        nextEnrollment.setPhone(enrollment.getPhone());
        nextEnrollment.setOfficephone(enrollment.getOfficephone());
        nextEnrollment.setGender(enrollment.getGender());
        nextEnrollment.setDob(enrollment.getDob());
//        nextEnrollment.setEducation(enrollment.getEducation());
        nextEnrollment.setDurationType(enrollment.getDurationType());
        nextEnrollment.setMartialStatus(enrollment.getMartialStatus());
        nextEnrollment.setCustomId(enrollment.getCustomId());

        nextEnrollment.setName(enrollment.getName());
        nextEnrollment.setAddress(enrollment.getAddress());
        nextEnrollment.setCurrentAddress(enrollment.getCurrentAddress());
        nextEnrollment.setDesignation(enrollment.getDesignation());
        nextEnrollment.setCitizenship(enrollment.getCitizenship());
//        nextEnrollment.setCompanyname(enrollment.getCompanyname());
//        nextEnrollment.setIntake(enrollment.getIntake());
        nextEnrollment.setApprove(enrollment.getApprove());
        nextEnrollment.setDiscountAmount(enrollment.getDiscountAmount()); // Default value if needed
        nextEnrollment.setCourseFee(enrollment.getCourseFee());
        nextEnrollment.setStartModulus(startModulus);
        nextEnrollment.setStatus("New"); // Default status if needed
        nextEnrollment.setCourse(enrollment.getCourse());
        nextEnrollment.setMartialStatus(enrollment.getMartialStatus());

        nextEnrollment.setPassport(enrollment.getPassport());
        nextEnrollment.setPassportExpiryDate(enrollment.getPassportExpiryDate());
        nextEnrollment.setPassword(enrollment.getPassword());

        // Additional fields to set
        nextEnrollment.setFatherName(enrollment.getFatherName());
        nextEnrollment.setBrotherName(enrollment.getBrotherName());
        nextEnrollment.setFatherPhoneNo(enrollment.getFatherPhoneNo());
        nextEnrollment.setBrotherPhoneNo(enrollment.getBrotherPhoneNo());
        nextEnrollment.setReligion(enrollment.getReligion());
        nextEnrollment.setProofType(enrollment.getProofType());
//        nextEnrollment.setRace(enrollment.getRace());
//        nextEnrollment.setSalary(enrollment.getSalary());
//        nextEnrollment.setPostalcode(enrollment.getPostalcode());
//        nextEnrollment.setEmploymentstatus(enrollment.getEmploymentstatus());
        nextEnrollment.setProfileUrl(enrollment.getProfileUrl());
        nextEnrollment.setNricdoc(enrollment.getNricdoc());
        nextEnrollment.setEducationdoc(enrollment.getEducationdoc());
        nextEnrollment.setPassportdoc(enrollment.getPassportdoc());
        nextEnrollment.setWorkExpirences(enrollment.getWorkExpirences());
        nextEnrollment.setInstitutionDetails(enrollment.getInstitutionDetails());
        nextEnrollment.setOfferDate(enrollment.getOfferDate());
        nextEnrollment.setRelationship(enrollment.getRelationship());
        // Assuming getDay() returns a String, e.g., "MONDAY"
        String startDayString = nextEnrollment.getBatch().getDays().get(0).getDay(); // First day as start
        String endDayString = nextEnrollment.getBatch().getDays().get(nextEnrollment.getBatch().getDays().size() - 1).getDay(); // Last day as end

// Convert String to DayOfWeek
        DayOfWeek startDay = DayOfWeek.valueOf(startDayString.toUpperCase());
        DayOfWeek endDay = DayOfWeek.valueOf(endDayString.toUpperCase()); // Dynamically choose the end day

        List<ScheduleDate> objScheduler = calculateSubsequentModuliStartDatesStr(
                enrollment.getEnrolledDate(),
                startModulus,
                batchType,
                startDay,
                endDay
        );
        nextEnrollment.setScheduleDate(objScheduler);
        System.out.println("saving data offer: " + nextEnrollment.getOfferDate());
        registrationAdvanceRepository.save(nextEnrollment);
        //     System.out.println("Entrolment Id :"+nextEnrollment.getEnrolledDate());
        return nextEnrollment;
    }

    private List<ScheduleDate> calculateSubsequentModuliStartDatesStr(LocalDate enrolledDate, int startModulus, String batchType, DayOfWeek startDay ,DayOfWeek endDay) {
        List<ScheduleDate> objList = new ArrayList<>();

        try {
            LocalDate startDate = enrolledDate;
            int totalModuli = 12;
            for (int i = 0; i < totalModuli; i++) {
                int currentModulus = (startModulus + i - 1) % totalModuli + 1;

                startDate = calculateEnrollmentStartDate(startDate, currentModulus,startDay);
                LocalDate endDate = calculateEnrollmentEndDate(startDate,endDay);
                ScheduleDate objScheduleDate = new ScheduleDate();
                objScheduleDate.setStartDate(startDate);
                objScheduleDate.setEndDate(endDate);
                objScheduleDate.setStartModulus(currentModulus);
                // Add the modulus DTO to the list
                objList.add(objScheduleDate);
            }
        } catch (Exception e) {
            System.out.print("Error on calculation: " + e.getMessage());
        }
        return objList;
    }

    public RegistrationAdvance getRegistrationAdvanceById(Long id) {
        return registrationAdvanceRepository.findById(id).orElse(null);
    }

    public List<CourseFee> getCourseFeesByRegistrationId(Long registrationId) {
        RegistrationAdvance registrationAdvance = registrationAdvanceRepository.findById(registrationId)
                .orElseThrow(() -> new RuntimeException("Registration not found for id: " + registrationId));

        return registrationAdvance.getCourseFees(); // Return the list of CourseFee associated with the registration
    }





    public String getCourseAbbreviation(String courseName) {
        Set<String> stopWords = Set.of("in", "of", "and", "the", "for");
        return Arrays.stream(courseName.split("\\s+"))
                .filter(word -> !stopWords.contains(word.toLowerCase()))
                .map(word -> word.substring(0, 1).toUpperCase())
                .collect(Collectors.joining());
    }



    public String generateIntakeIdDetails(EnrollmentDTO enrollmentDTO, LocalDate enrollmentDate) {
        Long batchId = enrollmentDTO.getBatchId();
        if (batchId == null) {
            throw new IllegalArgumentException("Batch ID must be provided to generate intakeId.");
        }

        // Fetch the Batch entity from the repository
        Optional<Batch> batchOpt = batchRepository.findById(batchId);
        if (batchOpt.isEmpty()) {
            throw new IllegalArgumentException("Batch not found for ID: " + batchId);
        }
        Batch batch = batchOpt.get();
        System.out.println(enrollmentDate+"enrollmentDate");
        int enrolledMonth = enrollmentDate.getMonthValue();
        int enrolledYear = enrollmentDate.getYear();

        String coursename=batch.getCourse();

        List<String> excludeWords1 = Arrays.asList("in", "to", "for","as","and","of","from","part-time","full-time","PartTime","FullTime");


        String coursenamesplitted = Arrays.stream(coursename.split("\\s+")) // Split into words
                .filter(word -> !word.isEmpty()) // Remove empty strings
                .filter(word -> !excludeWords1.contains(word.toLowerCase())) // Filter out excluded words
                .map(word -> {

                    if (word.equalsIgnoreCase("computer")) {
                        return "comp";
                    } else if (word.matches("\\d+")) {
                        return word;
                    } else {
                        // For any other non-numeric word, return the first letter
                        return String.valueOf(word.charAt(0));
                    }
                })
                .collect(Collectors.joining("")) // Join letters with dots
                .replace("-", "") // Remove hyphens
                .toUpperCase(); // Convert to uppercase

        // Remove the trailing period if present
        if (coursenamesplitted.endsWith(".")) {
            coursenamesplitted = coursenamesplitted.substring(0, coursenamesplitted.length() - 1);
        }
// Fetch all existing IntakeDetails for the batch
        List<IntakeDetails> intakeDetailsList = intakeDetailsRepository.findByBatchId(batchId);

// Map the list of IntakeDetails to IntakeDetailsDTO
        List<IntakeDetailsDTO> existingIntakeDetails = intakeDetailsList.stream()
                .map(IntakeDetailsMapper::toDto)
                .collect(Collectors.toList());

// Check if the enrolled date matches any existing IntakeDetails' startDate
        for (IntakeDetailsDTO details : existingIntakeDetails) {
            LocalDate startDate = details.getStartDate(); // No parsing needed
            String existingIntakeId = details.getIntakeId();
            if (startDate.getYear() == enrolledYear && startDate.getMonthValue() == enrolledMonth && existingIntakeId.contains(coursenamesplitted)) {

                enrollmentDTO.setIntakeId(existingIntakeId);
                batch.setIntakeId(existingIntakeId);
                batchRepository.save(batch);
                return existingIntakeId;
            }
        }

        // Fetch or create IntakeCounter entity
//        IntakeCounter intakeCounter = intakeCounterRepository.findById(1L).orElse(new IntakeCounter());
        Optional<IntakeCounter> intakeCounterOpt = intakeCounterRepository.findByBatchId(batchId);
        IntakeCounter intakeCounter;
        if (intakeCounterOpt.isPresent()) {
            intakeCounter = intakeCounterOpt.get();
        } else {
            // Create a new IntakeCounter if none exists for the batch
            intakeCounter = new IntakeCounter();
            intakeCounter.setBatchId(batchId);
            intakeCounter.setLastGeneratedMonth(0); // Initialize with defaults
            intakeCounter.setLastGeneratedYear(0);
            intakeCounter.setGlobalIntakeCounter(0);
            intakeCounter.setPreviousGlobalIntakeCounter(0);

            // Save the new IntakeCounter entity
            intakeCounterRepository.save(intakeCounter);
        }


        boolean isGapOfMonth = (enrolledYear != intakeCounter.getLastGeneratedYear()) ||
                (enrolledMonth - intakeCounter.getLastGeneratedMonth() > 1) ||
                (enrolledMonth - intakeCounter.getLastGeneratedMonth() < -10);

        if (intakeCounter.getLastGeneratedMonth() == 0||intakeCounter.getGlobalIntakeCounter() == 0) {
            // Reset counter for new month or year or if it's the first entity
            intakeCounter.setLastGeneratedMonth(enrolledMonth);
            intakeCounter.setLastGeneratedYear(enrolledYear);
            intakeCounter.setGlobalIntakeCounter(intakeCounter.getGlobalIntakeCounter()+1);
        }

        else if (enrolledMonth == intakeCounter.getLastGeneratedMonth() && enrolledYear == intakeCounter.getLastGeneratedYear()) {
            // Same month and year as before
            intakeCounter.setGlobalIntakeCounter(intakeCounter.getPreviousGlobalIntakeCounter());
        }
        else if (isGapOfMonth) {
            // Increment counter for new month or year
            intakeCounter.setLastGeneratedMonth(enrolledMonth);
            intakeCounter.setLastGeneratedYear(enrolledYear);
            intakeCounter.setGlobalIntakeCounter(intakeCounter.getPreviousGlobalIntakeCounter() + 1);
        } else {
            // Increment counter for new month or year
            intakeCounter.setLastGeneratedMonth(enrolledMonth);
            intakeCounter.setLastGeneratedYear(enrolledYear);
            intakeCounter.setGlobalIntakeCounter(intakeCounter.getPreviousGlobalIntakeCounter() + 1);
        }

        // Store current globalIntakeCounter as previousGlobalIntakeCounter for next comparison
        intakeCounter.setPreviousGlobalIntakeCounter(intakeCounter.getGlobalIntakeCounter());

        // Save/update IntakeCounter entity
        intakeCounterRepository.save(intakeCounter);

        // Fetch the last intake count for the given month and year (assuming this logic is implemented elsewhere)

        // Extract batchTypeCode, batchCourseCode, and enrolledYear
        String batchTypeCode = batch.getType();
        String batchCourseCode = batch.getCourse();


        String result = Arrays.stream(batchTypeCode.split("[\\s_]+"))                  // Split into words
                .filter(word -> !word.isEmpty())
                .map(word -> String.valueOf(word.charAt(0)))
                .collect(Collectors.joining())
                .toUpperCase();

        List<String> excludeWords = Arrays.asList("in", "to", "for","as","and","of","from","part-time","full-time","PartTime","FullTime");

//        String result1 = Arrays.stream(batchCourseCode.split("\\s+"))        // Split into words
//                .filter(word -> !word.isEmpty())
//                .filter(word -> !excludeWords.contains(word))
//                .map(word -> String.valueOf(word.charAt(0)))
//                .collect(Collectors.joining("."))
//                .replace("-", "")
//                .toUpperCase();
        String result1 = Arrays.stream(batchCourseCode.split("\\s+")) // Split into words
                .filter(word -> !word.isEmpty()) // Remove empty strings
                .filter(word -> !excludeWords.contains(word.toLowerCase())) // Filter out excluded words
                .map(word -> {
                    // If the word is a number, keep it as is
//                    if (word.matches("\\d+")) {
//                        return word;
//                    }
//                    // Otherwise, return the first letter
//                    return String.valueOf(word.charAt(0));
                    if (word.equals("computer")) {
                        return "comp";
                    } else if (word.matches("\\d+")) {
                        return word;
                    } else {
                        // For any other non-numeric word, return the first letter
                        return String.valueOf(word.charAt(0));
                    }
                })
                .collect(Collectors.joining("")) // Join letters with dots
                .replace("-", "") // Remove hyphens
                .toUpperCase(); // Convert to uppercase

        // Remove the trailing period if present
        if (result1.endsWith(".")) {
            result1 = result1.substring(0, result1.length() - 1);
        }




        int enrolledYear1 = enrollmentDate.getYear() % 100;

        // Format the intakeId using the determined globalIntakeCounter
        String intakeId = String.format("%s-%02d%d", result1, enrolledYear1, intakeCounter.getGlobalIntakeCounter());

        // Set intakeId to the EnrollmentDTO
        enrollmentDTO.setIntakeId(intakeId);


// Set intakeId to the Batch entity
        batch.setIntakeId(intakeId);

// Save/update Batch entity
        batchRepository.save(batch);


        return intakeId;
    }


    public List<RegistrationAdvance> getActiveStudentsByIntakeId(String intakeId) {
        return registrationAdvanceRepository.findActiveStudentsByIntakeId(intakeId);
    }


    @Async
    public void sendApprovalEmailWithPdf(String recipientEmail, RegistrationAdvance approvedStudents) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper messageHelper = new MimeMessageHelper(mimeMessage, true);

            // Prepare Thymeleaf template
            Context context = new Context();
            context.setVariable("studentName", approvedStudents.getStudent().getName());
            String htmlContent = templateEngine.process("approval-email", context);

            messageHelper.setFrom("sanjeevlider@gmail.com");
            messageHelper.setTo(recipientEmail);
            messageHelper.setSubject("Registration Approved");
            messageHelper.setText(htmlContent, true);

            ClassPathResource logoResource = new ClassPathResource("Company Logo.jpg");
            messageHelper.addInline("logo", logoResource);

            mailSender.send(mimeMessage);
        } catch (Exception e) {
            // Optional: log error
            System.err.println("Failed to send async approval email: " + e.getMessage());
        }
    }

    private void attachPdfFromByteArray(byte[] pdfBytes, MimeMessageHelper messageHelper, String filename) throws MessagingException {
        ByteArrayDataSource dataSource = new ByteArrayDataSource(pdfBytes, "application/pdf");
        messageHelper.addAttachment(filename, dataSource);
    }

    public byte[] modifyPdfWithStudentInfo(ClassPathResource pdfResource, RegistrationAdvance approvedStudents) throws IOException {
        PDDocument document = PDDocument.load(pdfResource.getInputStream());
        PDPage page = document.getPage(0);  // Get the first page (you can loop through if needed)
        LocalDate offerDate = approvedStudents.getOfferDate();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        String formattedDate = offerDate.format(formatter);
        // Create a content stream to write to the PDF
        PDPageContentStream contentStream = new PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true);

        // Set font and size for the text
        contentStream.setFont(PDType1Font.TIMES_ROMAN, 12);
        PDColor blueColor = new PDColor(new float[]{0, 0.1216F, 0.3725F}, PDDeviceRGB.INSTANCE);
        contentStream.setNonStrokingColor(blueColor);
        // Set the position for student name
        contentStream.beginText();
        contentStream.newLineAtOffset(100, 545); // X, Y coordinates
        contentStream.showText( approvedStudents.getName());
        contentStream.endText();
        contentStream.beginText();
        contentStream.newLineAtOffset(480, 620); // X, Y coordinates
        contentStream.showText(formattedDate);
        contentStream.endText();
        String studentId = (approvedStudents.getStudent().getNric() != null && !approvedStudents.getStudent().getNric().isEmpty())
                ? approvedStudents.getStudent().getNric()
                : approvedStudents.getPassport();

        String admissionMessage = "I am pleased to inform you that you have been admitted to Charisma University Diploma in\n" +
                "mech Engineering! Your student ID is " + studentId +
                " and your login information has been e-mailed\n" +
                "to you.";

        // Split the message by newlines and add each line separately
        String[] lines = admissionMessage.split("\n");
        float yPosition = 520;  // Starting Y position for the next line

        for (String line : lines) {
            contentStream.beginText();
            contentStream.newLineAtOffset(72, yPosition); // Adjust the Y position for each line
            contentStream.showText(line);
            contentStream.endText();
            yPosition -= 15;  // Adjust the line height
        }
        // You can add more fields here (e.g., contact number, etc.)

        // Close the content stream and save the modified PDF
        contentStream.close();

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        document.save(byteArrayOutputStream);
        document.close();

        return byteArrayOutputStream.toByteArray();
    }

    public byte[] modifyPdfWithStudentInfo1(ClassPathResource pdfResource, RegistrationAdvance approvedStudents) throws IOException {
        PDDocument document = PDDocument.load(pdfResource.getInputStream());
        LocalDate offerDate = approvedStudents.getOfferDate();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        String formattedDate = offerDate.format(formatter);

        // Get the first page
        PDPage page1 = document.getPage(0);
        ClassPathResource fontResource = new ClassPathResource("Poppins-Bold.ttf");
        PDType0Font poppinsBoldFont = PDType0Font.load(document, fontResource.getInputStream());
        ClassPathResource fontResources = new ClassPathResource("Poppins-Regular.ttf");
        PDType0Font poppinsRegularFont = PDType0Font.load(document, fontResources.getInputStream());
        PDPageContentStream contentStream = new PDPageContentStream(document, page1, PDPageContentStream.AppendMode.APPEND, true);
        contentStream.setFont(poppinsBoldFont, 10);
        contentStream.setNonStrokingColor(new PDColor(new float[]{0, 0, 0}, PDDeviceRGB.INSTANCE));

        // Add student details
        contentStream.beginText();
        contentStream.newLineAtOffset(90, 572); // Student name
        contentStream.showText(approvedStudents.getName().toUpperCase());
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(124, 625); // Passport number
        contentStream.showText(approvedStudents.getPassport());
        contentStream.endText();
        contentStream.setFont(poppinsRegularFont, 8);
        contentStream.beginText();
        contentStream.newLineAtOffset(57, 612); // address
        contentStream.showText(approvedStudents.getAddress());
        contentStream.endText();
        contentStream.setFont(poppinsBoldFont, 10);
        contentStream.beginText();
        contentStream.newLineAtOffset(518, 685); // Offer date
        contentStream.showText(formattedDate);
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(57, 638); // Student name repeated
        contentStream.showText(approvedStudents.getName().toUpperCase());
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(310, 364); // Registration fee
        contentStream.showText(String.valueOf(approvedStudents.getRegistrationFee()));
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(310, 350); // Course fee
        contentStream.showText(String.valueOf(approvedStudents.getCourseFee()+"*"));
        contentStream.endText();

        contentStream.close();
        // Get the second page (index 1 for the second page)
        PDPage page2 = document.getPage(1);

        // Create a content stream to write to the second page
        PDPageContentStream contentStream2 = new PDPageContentStream(document, page2, PDPageContentStream.AppendMode.APPEND, true);

        // Set the font and color for the second page text

        contentStream2.setFont(poppinsBoldFont, 10);
        contentStream2.beginText();
        contentStream2.newLineAtOffset(78, 580); // Y-coordinate adjusted for line break
        contentStream2.showText(approvedStudents.getName().toUpperCase());
        contentStream2.endText();
        contentStream2.beginText();
        contentStream2.newLineAtOffset(388, 580); // Y-coordinate adjusted for line break
        contentStream2.showText(approvedStudents.getPassport());
        contentStream2.endText();
        // Close the content stream for the second page
        contentStream2.close();

        // Save the modified PDF to a ByteArrayOutputStream
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        document.save(byteArrayOutputStream);

        // Close the document
        document.close();

        // Return the byte array
        return byteArrayOutputStream.toByteArray();
    }

    private void attachPdfFromResource(ClassPathResource pdfResource, MimeMessageHelper messageHelper, String fileName) throws MessagingException, IOException {
        if (pdfResource.exists()) {
            ByteArrayResource byteArrayResource = new ByteArrayResource(Files.readAllBytes(pdfResource.getFile().toPath()));
            messageHelper.addAttachment(fileName, byteArrayResource);
        } else {
            throw new IOException("PDF file not found: " + fileName);
        }
    }
    private void attachPdfIfExists(ClassPathResource pdfResource, MimeMessageHelper messageHelper, String attachmentName) throws IOException, MessagingException {
        if (pdfResource.exists()) {
            messageHelper.addAttachment(attachmentName, pdfResource);
        } else {
            throw new IOException(attachmentName + " not found in classpath");
        }
    }

    private void writeWrappedText(PDPageContentStream contentStream, PDType0Font font, int fontSize,
                                  float startX, float startY, float maxWidth, String text) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String testLine = line + (line.length() == 0 ? "" : " ") + word;
            float width = font.getStringWidth(testLine) / 1000 * fontSize;
            if (width < maxWidth) {
                line.append((line.length() == 0 ? "" : " ") + word);
            } else {
                lines.add(line.toString());
                line = new StringBuilder(word);
            }
        }
        lines.add(line.toString());

        float leading = 1.2f * fontSize;
        float y = startY;

        for (String ln : lines) {
            contentStream.beginText();
            contentStream.setFont(font, fontSize);
            contentStream.newLineAtOffset(startX, y);
            contentStream.showText(ln);
            contentStream.endText();
            y -= leading;
        }
    }

    public byte[] modifyOfferLetter(ClassPathResource pdfResource, RegistrationAdvance approvedStudents) throws IOException {
        PDDocument document = PDDocument.load(pdfResource.getInputStream());
        LocalDate offerDate = approvedStudents.getOfferDate();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String formattedDate = offerDate.format(formatter);

        // Get the first page
        PDPage page1 = document.getPage(0);
//        ClassPathResource fontResource = new ClassPathResource("TIMES_ROMAN.ttf");
//        PDType0Font poppinsBoldFont = PDType0Font.load(document, fontResource.getInputStream());
        ClassPathResource fontResources = new ClassPathResource("times.ttf");
        PDType0Font RegularFont = PDType0Font.load(document, fontResources.getInputStream());
        PDPageContentStream contentStream = new PDPageContentStream(document, page1, PDPageContentStream.AppendMode.APPEND, true);
        contentStream.setFont(RegularFont, 11);
        contentStream.setNonStrokingColor(new PDColor(new float[]{0, 0, 0}, PDDeviceRGB.INSTANCE));

        // Add student details
        DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        LocalDate dob = LocalDate.parse(approvedStudents.getDob(), inputFormatter);
        String formattedDob = dob.format(outputFormatter);

        contentStream.beginText();
        contentStream.newLineAtOffset(99, 650); // Offer date
        contentStream.showText(formattedDate);
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(94, 632); // Student name
        contentStream.showText(approvedStudents.getName().toUpperCase());
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(116, 613); // address
        contentStream.showText(approvedStudents.getAddress());
        contentStream.endText();
//        contentStream.setFont(RegularFont, 11);

        contentStream.beginText();
        contentStream.newLineAtOffset(312, 532); // Student name
        contentStream.showText(approvedStudents.getName().toUpperCase());
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(312, 505); // Passport number
        contentStream.showText(approvedStudents.getNric());
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(312, 482); // Student name repeated
        contentStream.showText(approvedStudents.getCustomId());
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(312, 464); // Registration fee
        contentStream.showText(formattedDob);
        contentStream.endText();

        writeWrappedText(contentStream, RegularFont, 11, 311, 444,230,approvedStudents.getBatch().getCourse());

        contentStream.beginText();
        contentStream.newLineAtOffset(312, 352); // Course fee
        contentStream.showText(String.valueOf("$"+approvedStudents.getCourseFee()));
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(312, 325); // Course fee
        contentStream.showText(String.valueOf(approvedStudents.getScheduleDate().get(0).getStartDate().format(formatter)));
        contentStream.endText();

        contentStream.beginText();
        contentStream.newLineAtOffset(312, 312); // Course fee
        contentStream.showText(String.valueOf(approvedStudents.getScheduleDate().get(0).getStartDate().plusYears(1).minusDays(1).format(formatter)));
        contentStream.endText();

        contentStream.close();
        // Get the second page (index 1 for the second page)
//        PDPage page2 = document.getPage(1);
//
//        // Create a content stream to write to the second page
//        PDPageContentStream contentStream2 = new PDPageContentStream(document, page2, PDPageContentStream.AppendMode.APPEND, true);
//
//        // Set the font and color for the second page text
//
//        contentStream2.setFont(poppinsBoldFont, 10);
//        contentStream2.beginText();
//        contentStream2.newLineAtOffset(78, 580); // Y-coordinate adjusted for line break
//        contentStream2.showText(approvedStudents.getName().toUpperCase());
//        contentStream2.endText();
//        contentStream2.beginText();
//        contentStream2.newLineAtOffset(388, 580); // Y-coordinate adjusted for line break
//        contentStream2.showText(approvedStudents.getPassport());
//        contentStream2.endText();
//        // Close the content stream for the second page
//        contentStream2.close();

        // Save the modified PDF to a ByteArrayOutputStream
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        document.save(byteArrayOutputStream);

        // Close the document
        document.close();

        // Return the byte array
        return byteArrayOutputStream.toByteArray();
    }


    @Async
    @Transactional
    public void sendApprovalEmail(Long registrationAdvanceId) throws MessagingException, IOException {
        // Fetch the RegistrationAdvance entity
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);

        RegistrationAdvance registrationAdvance = registrationAdvanceRepository.findById(registrationAdvanceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid ID"));
        Student student = registrationAdvance.getStudent();

        String ClassStartDate = registrationAdvance.getScheduleDate().get(0).getStartDate()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));



        Context context = new Context();
        context.setVariable("studentName", student.getName());
        context.setVariable("courseName", registrationAdvance.getBatch().getCourse());
        context.setVariable("customId", registrationAdvance.getCustomId());
        context.setVariable("ClassStartDate", ClassStartDate);

        List<ModuleDetails> modules = registrationAdvance.getBatch().getModuleDetails();
        List<ScheduleDate> schedules = registrationAdvance.getScheduleDate();

        StringBuilder scheduleHtml = new StringBuilder();
        scheduleHtml.append("<table style='width: 100%; border-collapse: collapse; font-size: 14px;'>");
        scheduleHtml.append("<tr style='background-color: #f2f2f2;'>")
                .append("<th style='border: 1px solid #ddd; padding: 8px;'>Module Name</th>")
                .append("<th style='border: 1px solid #ddd; padding: 8px;'>Code</th>")
                .append("<th style='border: 1px solid #ddd; padding: 8px;'>Start Date</th>")
                .append("<th style='border: 1px solid #ddd; padding: 8px;'>End Date</th>")
                .append("</tr>");

        for (ScheduleDate sd : schedules) {
            int index = sd.getStartModulus()-1;
            if (index < modules.size()) {
                ModuleDetails md = modules.get(index);
                scheduleHtml.append("<tr>")
                        .append("<td style='border: 1px solid #ddd; padding: 8px;'>").append(md.getModuleName()).append("</td>")
                        .append("<td style='border: 1px solid #ddd; padding: 8px;'>").append(md.getModuleNameCode()).append("</td>")
                        .append("<td style='border: 1px solid #ddd; padding: 8px;'>").append(sd.getStartDate()).append("</td>")
                        .append("<td style='border: 1px solid #ddd; padding: 8px;'>").append(sd.getEndDate()).append("</td>")
                        .append("</tr>");
            }
        }

        scheduleHtml.append("</table>");
        context.setVariable("scheduleDetails", scheduleHtml.toString());

        String htmlContent = templateEngine.process("approval-email", context);

        helper.setTo(student.getEmail());
        helper.setSubject("Your Registration Has Been Approved");
        helper.setText(htmlContent, true);

        // Modify the Offer Letter PDF with student details
        ClassPathResource pdfResource2 = new ClassPathResource("OfferLetter.pdf");
        byte[] modifiedOfferLetterPdf = modifyOfferLetter(pdfResource2, registrationAdvance);
        attachPdfFromByteArray(modifiedOfferLetterPdf, helper, registrationAdvance.getName()+"-OfferLetter.pdf");

        mailSender.send(message);



    }

    public byte[] modifyPdfWithStudentInfoPayment(ClassPathResource pdfResource, RegistrationAdvance approvedStudents,CourseFee coursefee) throws IOException {
        PDDocument document = PDDocument.load(pdfResource.getInputStream());
        PDPage page = document.getPage(0);  // Get the first page (you can loop through if needed)
        LocalDateTime offerDate = coursefee.getDate();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        String formattedDate = offerDate.format(formatter);
        // Create a content stream to write to the PDF
        PDPageContentStream contentStream = new PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true);

        // Set font and size for the text
        contentStream.setFont(PDType1Font.COURIER_BOLD, 11); // Use Courier-Bold font
        PDColor blueColor = new PDColor(new float[]{0, 0, 0}, PDDeviceRGB.INSTANCE);
        contentStream.setNonStrokingColor(blueColor);
        // Set the position for student name
        contentStream.beginText();
        contentStream.newLineAtOffset(160, 627); // X, Y coordinates
        contentStream.showText( approvedStudents.getName().toUpperCase());
        contentStream.endText();
        contentStream.beginText();
        contentStream.newLineAtOffset(160, 602); // X, Y coordinates
        contentStream.showText( approvedStudents.getNric());
        contentStream.endText();
        contentStream.beginText();
        contentStream.newLineAtOffset(160, 578); // X, Y coordinates
        contentStream.showText( approvedStudents.getCourse().toUpperCase());
        contentStream.endText();
        contentStream.beginText();
        contentStream.newLineAtOffset(470, 664); // X, Y coordinates
        contentStream.showText(formattedDate);
        contentStream.endText();
        contentStream.beginText();
        contentStream.newLineAtOffset(485, 676); // X, Y coordinates
        contentStream.showText(coursefee.getInvoiceNumber());
        contentStream.endText();
        contentStream.beginText();
        contentStream.newLineAtOffset(492, 520); // X, Y coordinates
        contentStream.showText("$" + String.valueOf(coursefee.getAmount().longValue()));
        contentStream.endText();
        contentStream.beginText();
        contentStream.newLineAtOffset(78, 520); // X, Y coordinates
        contentStream.showText(coursefee.getDescription());
        contentStream.endText();
        contentStream.setFont(PDType1Font.COURIER, 11);
        contentStream.beginText();
        contentStream.newLineAtOffset(78, 480); // X, Y coordinates

// Display "Balance" before the appropriate balance value
        contentStream.showText("Balance: ");

        if ("Course fee".equals(coursefee.getFeestype())) {
            contentStream.showText("$"+String.valueOf((long)coursefee.getCourseFeebalance())); // Display course fee balance
        } else if ("Registration fee".equals(coursefee.getFeestype())) {
            contentStream.showText("$"+String.valueOf((long)coursefee.getRegistrationFeebalance())); // Display registration fee balance
        }

        contentStream.endText();
        contentStream.setFont(PDType1Font.COURIER_BOLD, 11); // Use Courier-Bold font
        contentStream.beginText();
        contentStream.newLineAtOffset(492, 458); // X, Y coordinates
        contentStream.showText("$"+String.valueOf(coursefee.getAmount().longValue()));
        contentStream.endText();
        float maxWidth = 260;
        float fontSize = 10; // Example: Adjust as needed
        PDType1Font font =PDType1Font.COURIER_BOLD;
// Convert amount to words
        String amountInWords = convertAmountToWords(coursefee.getAmount());
        List<String> lines = new ArrayList<>();
        String[] words = amountInWords.split(" ");
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            String testLine = currentLine.length() == 0 ? word : currentLine + " " + word;
            float textWidth = font.getStringWidth(testLine) / 1000 * fontSize;
            if (textWidth > maxWidth) {
                lines.add(currentLine.toString());
                currentLine = new StringBuilder(word);
            } else {
                currentLine = new StringBuilder(testLine);
            }
        }
        if (currentLine.length() > 0) {
            lines.add(currentLine.toString());
        }

// Write the text lines to the PDF
        float startY = 464; // Starting Y position
        float lineHeight = 14; // Line height

        contentStream.beginText();
        contentStream.newLineAtOffset(176, startY); // Starting position

        for (String line : lines) {
            contentStream.showText(line);
            startY -= lineHeight;
            contentStream.newLineAtOffset(0, -lineHeight); // Move to the next line
        }

        contentStream.endText();
        contentStream.beginText();
        contentStream.newLineAtOffset(492, 436); // X, Y coordinates
        contentStream.showText("AUD");
        contentStream.endText();
        // Close the content stream and save the modified PDF
        contentStream.close();

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        document.save(byteArrayOutputStream);
        document.close();

        return byteArrayOutputStream.toByteArray();
    }
    public String convertAmountToWords(double amount) {
        long intPart = (long) amount;  // Get integer part
        int decimalPart = (int) ((amount - intPart) * 100);  // Get decimal part (cents)

        String integerPartInWords = convertIntegerToWords(intPart);

        // Append "Dollars Only" at the end
        return integerPartInWords + " Dollars Only";
    }

    public String convertIntegerToWords(long number) {
        if (number == 0) return "Zero";  // Special case for 0

        String[] ones = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine"};
        String[] teens = {"Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"};
        String[] tens = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};
        String[] thousands = {"", "Thousand", "Million", "Billion"};

        StringBuilder words = new StringBuilder();
        int thousandIndex = 0;

        while (number > 0) {
            int part = (int) (number % 1000);  // Get the last 3 digits
            if (part > 0) {
                String partInWords = convertThreeDigitNumberToWords(part);
                if (thousandIndex > 0) {
                    partInWords += " " + thousands[thousandIndex];
                }
                if (words.length() > 0) {
                    words.insert(0, " " + partInWords);
                } else {
                    words.insert(0, partInWords);
                }
            }
            number /= 1000;  // Remove the last 3 digits
            thousandIndex++;
        }

        return words.toString().trim();
    }

    public String convertThreeDigitNumberToWords(int number) {
        String[] ones = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine"};
        String[] teens = {"Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"};
        String[] tens = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};

        StringBuilder words = new StringBuilder();

        if (number >= 100) {
            words.append(ones[number / 100]).append(" Hundred");
            number %= 100;
            if (number > 0) {
                words.append(" and ");
            }
        }

        if (number >= 20) {
            words.append(tens[number / 10]);
            number %= 10;
            if (number > 0) {
                words.append(" " + ones[number]);
            }
        } else if (number >= 10) {
            words.append(teens[number - 10]);
        } else if (number > 0) {
            words.append(ones[number]);
        }

        return words.toString().trim();
    }



    public void sendReceiptEmailWithPdf(String recipientEmail, RegistrationAdvance approvedStudents, CourseFee courseFee) throws MessagingException, IOException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper messageHelper = new MimeMessageHelper(mimeMessage, true); // true = multipart

        // Compose the email content
        String emailContent = "Hi " + approvedStudents.getStudent().getName() + ",<br><br>" +
                "Please find the attached receipt for the distance learning fee.<br><br>" +
                "Thank you!<br><br>" +
                "<img src='cid:logo' alt='Company Logo' style='width:150px; height:auto;' /><br>" +
                "<div style='margin-top:10px; font-size:12px; color:black;'>" +
                "Kind Regards<br>" +
                "Trent International Group<br>" +
                "Sydney HQ Division <br>" +
                "<a href='https://www.trentaustralia.com' style='color:blue; text-decoration:none;'>www.trentaustralia.com</a><br>" +
                "</div>";
        // Set email subject, recipient, and body
        messageHelper.setFrom("sanjeevlider@gmail.com"); // Must match your Zoho account
        messageHelper.setTo(recipientEmail);
        messageHelper.setSubject("Payment Receipt");
        messageHelper.setText(emailContent, true); // Set true to enable HTML content

        // Modify the Invitation PDF with student details
        ClassPathResource pdfResource = new ClassPathResource("courserecipt.pdf");
        byte[] modifiedInvitationPdf = modifyPdfWithStudentInfoPayment(pdfResource, approvedStudents,courseFee);
        attachPdfFromByteArray(modifiedInvitationPdf, messageHelper, "courserecipt.pdf");

        // Modify the Offer Letter PDF with student details

        // Add the company logo (CID - Content-ID)
        ClassPathResource logoResource = new ClassPathResource("Company Logo.jpg"); // Path to the logo image
        messageHelper.addInline("logo", logoResource); // The "logo" matches the CID in the HTML body

        try {
            mailSender.send(mimeMessage);
        } catch (MailException e) {
            throw new RuntimeException("Failed to send email with PDF", e);
        }
    }
    public void sendEmailForReceipt(Long registrationAdvanceId, CourseFee courseFee) throws MessagingException, IOException {
        // Fetch the RegistrationAdvance entity
        RegistrationAdvance registrationAdvance = registrationAdvanceRepository.findById(registrationAdvanceId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid registration advance ID"));

        // Get the latest CourseFee details
        List<CourseFee> courseFees = registrationAdvance.getCourseFees();
        if (courseFees == null || courseFees.isEmpty()) {
            throw new IllegalStateException("No CourseFee records found for the given RegistrationAdvance");
        }

        // Assuming the latest fee is the last in the list
        CourseFee latestCourseFee = courseFees.get(courseFees.size() - 1);

        // Get the student's email address
        String studentEmail = registrationAdvance.getEmail(); // Assuming `email` is a field in RegistrationAdvance

        // Send the email with the latest CourseFee details
        sendReceiptEmailWithPdf(studentEmail, registrationAdvance, latestCourseFee);
    }


    //update method
    public Optional<RegistrationAdvance> updateRegistrationAdvance(  Long id, RegistrationAdvance updatedRegistrationAdvance) {

        // Find the existing RegistrationAdvance by ID
        Optional<RegistrationAdvance> existingRegistrationAdvanceOpt = registrationAdvanceRepository.findById(id);

        if (existingRegistrationAdvanceOpt.isPresent()) {
            RegistrationAdvance existingRegistrationAdvance = existingRegistrationAdvanceOpt.get();

            // Update RegistrationAdvance fields
            updateFields(existingRegistrationAdvance, updatedRegistrationAdvance);

            // Update the related Student entity
            Student student = existingRegistrationAdvance.getStudent();
            if (student != null) {
                updateStudentFields(student, updatedRegistrationAdvance);
                studentRepository.save(student);
            }

            //update the usertable
            Optional<User> userOpt = userRepository.findBySfidAndUsertype(student.getId(), 1);
            if (userOpt.isPresent()) {
                User user = userOpt.get();

                user.setEmail(updatedRegistrationAdvance.getEmail());
                user.setPassword(passwordEncoder.encode(updatedRegistrationAdvance.getPassword()));
                user.setName(updatedRegistrationAdvance.getName());
                user.setStatus(updatedRegistrationAdvance.getStatus());
            }

            // Assuming getDay() returns a String, e.g., "MONDAY"
            String startDayString = existingRegistrationAdvance.getBatch().getDays().get(0).getDay(); // First day as start
            String endDayString = existingRegistrationAdvance.getBatch().getDays().get(existingRegistrationAdvance.getBatch().getDays().size() - 1).getDay(); // Last day as end

// Convert String to DayOfWeek
            DayOfWeek startDay = DayOfWeek.valueOf(startDayString.toUpperCase());
            DayOfWeek endDay = DayOfWeek.valueOf(endDayString.toUpperCase()); // Dynamically choose the end day

            List<ScheduleDate> objScheduler = calculateSubsequentModuliStartDatesStr(existingRegistrationAdvance.getEnrolledDate(),existingRegistrationAdvance.getStartModulus(),existingRegistrationAdvance.getBatch().getType(),startDay,endDay);
            existingRegistrationAdvance.setScheduleDate(objScheduler);

            // Save and return the updated RegistrationAdvance entity
            return Optional.of(registrationAdvanceRepository.save(existingRegistrationAdvance));
        } else {
            return Optional.empty();
        }
    }

    private void updateFields(RegistrationAdvance existing, RegistrationAdvance updated) {
        existing.setType(updated.getType());
        existing.setAddress(updated.getAddress());
        existing.setBrotherName(updated.getBrotherName());
        existing.setBrotherPhoneNo(updated.getBrotherPhoneNo());
        existing.setCitizenship(updated.getCitizenship());
        existing.setCourse(updated.getCourse());
        existing.setCourseFee(updated.getCourseFee());
        existing.setCurrentAddress(updated.getCurrentAddress());
        existing.setDesignation(updated.getDesignation());
        existing.setDiscountAmount(updated.getDiscountAmount());
        existing.setDob(updated.getDob());
        existing.setEmail(updated.getEmail());
        existing.setEndModulus(updated.getEndModulus());
        existing.setEnrolledDate(updated.getEnrolledDate());
        existing.setFatherName(updated.getFatherName());
        existing.setFatherPhoneNo(updated.getFatherPhoneNo());
        existing.setName(updated.getName());
        existing.setGender(updated.getGender());
        existing.setNric(updated.getNric());
        existing.setApprove(updated.getApprove());
        existing.setOfficephone(updated.getOfficephone());
        existing.setPassport(updated.getPassport());
        existing.setPassportExpiryDate(updated.getPassportExpiryDate());
        existing.setPassword(updated.getPassword());
        existing.setPhone(updated.getPhone());
        existing.setProfileUrl(updated.getProfileUrl());
        existing.setReligion(updated.getReligion());
        existing.setOfferDate(updated.getOfferDate());
        existing.setStartModulus(updated.getStartModulus());
        existing.setStatus(updated.getStatus());
        existing.setRegistrationFee(updated.getRegistrationFee());
        existing.setNricdoc(updated.getNricdoc());
        existing.setPassportdoc(updated.getPassportdoc());
        existing.setEducationdoc(updated.getEducationdoc());
        existing.setInstitutionDetails(updated.getInstitutionDetails());
        existing.setWorkExpirences(updated.getWorkExpirences());
        existing.setScheduleDate(updated.getScheduleDate());
        existing.setBatch(updated.getBatch());
        existing.setIntakeId(updated.getIntakeId());
        existing.setCourseFees(updated.getCourseFees());
        existing.setCustomId(updated.getCustomId());
        existing.setMartialStatus(updated.getMartialStatus());
        existing.setRelationship(updated.getRelationship());
        existing.setDurationType(updated.getDurationType());
        existing.setProofType(updated.getProofType());
    }

    private void updateStudentFields(Student student, RegistrationAdvance updated) {
        student.setName(updated.getName());
        student.setNric(updated.getNric());
        student.setEmail(updated.getEmail());
        student.setPhone(updated.getPhone());
        student.setGender(updated.getGender());
        student.setDob(updated.getDob());
        student.setPassword(updated.getPassword());
        student.setDesignation(updated.getDesignation());
        student.setProfileUrl(updated.getProfileUrl());
        student.setType(updated.getType());
        student.setApprove(updated.getApprove());
        student.setCustomId(updated.getCustomId());
        student.setStatus(updated.getStatus());
    }

    public void deleteRegistrationAdvance(Long id) {
        Optional<RegistrationAdvance> registrationAdvance = registrationAdvanceRepository.findById(id);
        if (registrationAdvance.isPresent()) {
            registrationAdvanceRepository.delete(registrationAdvance.get());
        } else {
            throw new RuntimeException("RegistrationAdvance not found for id: " + id);
        }
    }


    public List<StudentMarkSheetDTO> getGroupedMarkSheetsByIntakeId(String intakeId) {
        List<RegistrationAdvance> registrations = registrationAdvanceRepository.findByIntakeId(intakeId);
        List<StudentMarkSheetDTO> result = new ArrayList<>();

        for (RegistrationAdvance reg : registrations) {
            Student student = reg.getStudent();
            result.add(new StudentMarkSheetDTO(
                    student.getId(),
                    reg.getId(),
                    student.getName(),
                    reg.getMarkSheets()
            ));
        }

        return result;
    }

    public Page<RegistrationExportDTO> getFilteredRegistrations(
            String gender,
            String course,
            String status,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    ) {
        List<RegistrationAdvance> registrations = registrationAdvanceRepository.findAll();

        List<RegistrationExportDTO> filtered = registrations.stream()
                .filter(reg -> gender == null || gender.equalsIgnoreCase(reg.getGender()))
                .filter(reg -> course == null || course.equalsIgnoreCase(reg.getCourse()))
                .filter(reg -> status == null || status.equalsIgnoreCase(reg.getStatus()))
                .filter(reg -> {
                    if (startDate == null && endDate == null) return true;
                    if (reg.getScheduleDate() == null || reg.getScheduleDate().isEmpty()) return false;

                    LocalDate courseStart = reg.getScheduleDate().get(0).getStartDate();
                    LocalDate courseEnd = reg.getScheduleDate().get(0).getEndDate();

                    boolean afterStart = (startDate == null || (courseStart != null && !courseStart.isBefore(startDate)));
                    boolean beforeEnd = (endDate == null || (courseEnd != null && !courseEnd.isAfter(endDate)));

                    return afterStart && beforeEnd;
                })
                .map(this::mapToDTO)
                .collect(Collectors.toList());

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<RegistrationExportDTO> pageContent = (start <= end) ? filtered.subList(start, end) : List.of();

        return new PageImpl<>(pageContent, pageable, filtered.size());
    }


    private static final List<String> EXCLUDE_WORDS = Arrays.asList(
            "in", "to", "for", "as", "and", "of", "from",
            "part-time", "full-time", "parttime", "fulltime"
    );

    private String generateCourseCode(String courseName) {
        return Arrays.stream(courseName.split("\\s+"))
                .filter(word -> !word.isEmpty())
                .filter(word -> !EXCLUDE_WORDS.contains(word.toLowerCase()))
                .map(word -> {
                    if (word.matches("\\d+")) return word;
                    return String.valueOf(Character.toUpperCase(word.charAt(0)));
                })
                .collect(Collectors.joining());
    }

    private int calculateAge(LocalDate dob) {
        if (dob == null) return 0;
        return Period.between(dob, LocalDate.now()).getYears();
    }
    private String calculateModuleProgress(List<ScheduleDate> scheduleList) {
        if (scheduleList == null || scheduleList.isEmpty()) return "0/0";

        LocalDate today = LocalDate.now();
        int completedModules = 0;

        for (ScheduleDate schedule : scheduleList) {
            if (schedule.getEndDate().isBefore(today)) {
                completedModules++;
            }
        }

        int totalModules = scheduleList.size();
        return completedModules + "/" + totalModules;
    }

    private int getCurrentModuleNumber(List<ScheduleDate> scheduleList) {
        if (scheduleList == null || scheduleList.isEmpty()) return 0;

        LocalDate today = LocalDate.now();
        int completedModules = 0;

        for (ScheduleDate schedule : scheduleList) {
            if (schedule.getEndDate().isBefore(today)) {
                completedModules++;
            }
        }
        return completedModules; // current running module number
    }

    private double calculateExpectedFeeTillNow(RegistrationAdvance reg) {
        List<ScheduleDate> scheduleList = reg.getScheduleDate();
        if (scheduleList == null || scheduleList.isEmpty() || reg.getCourseFee() == null) return 0.0;

        LocalDate today = LocalDate.now();
        int completedModules = 0;

        for (ScheduleDate schedule : scheduleList) {
            if (schedule.getEndDate().isBefore(today)) {
                completedModules++;
            }
        }

        int totalModules = scheduleList.size();
        if (totalModules == 0) return 0.0;

        double feePerModule = reg.getCourseFee() / totalModules;
        return completedModules * feePerModule;
    }


    private RegistrationExportDTO mapToDTO(RegistrationAdvance reg) {
        RegistrationExportDTO dto = new RegistrationExportDTO();
        dto.setStudentCustomId(reg.getCustomId());
        dto.setType(reg.getDurationType());
        dto.setStatus(reg.getStatus());
        dto.setName(reg.getName());
        dto.setNric(reg.getNric());
        dto.setCitizenship(reg.getCitizenship());
        dto.setPassport(reg.getPassport());
        dto.setPassportExpiryDate(reg.getPassportExpiryDate());
        dto.setDob(reg.getDob());
        dto.setGender(reg.getGender());
        dto.setAge(calculateAge(LocalDate.parse(reg.getDob())));
        dto.setDurationType(reg.getDurationType());
        dto.setCourseCode(generateCourseCode(reg.getCourse()));

        if (!reg.getInstitutionDetails().isEmpty()) {
            dto.setHighestQualification(reg.getInstitutionDetails().get(0).getQualificationsAchieved());
        }

        dto.setCourseTitle(reg.getCourse());
        dto.setEmail(reg.getEmail());
        dto.setPhone(reg.getPhone());
        dto.setAddress(reg.getAddress());
        dto.setRegistrationFee(reg.getRegistrationFee());
        dto.setTotalCourseFee(reg.getCourseFee());
        double totalCourseFeePaid = 0.0;

        if (reg.getCourseFees() != null) {
            totalCourseFeePaid = reg.getCourseFees().stream()
                    .filter(fee -> "Course fee".equalsIgnoreCase(fee.getFeestype()))
                    .mapToDouble(CourseFee::getAmount)
                    .sum();
        }

        dto.setTotalCourseFeePaid(totalCourseFeePaid);



        if (!reg.getScheduleDate().isEmpty()) {
            LocalDate startDate = reg.getScheduleDate().get(0).getStartDate();
            LocalDate endDate = startDate.plusYears(1).minusDays(1);

            dto.setCourseStartDate(startDate.toString());
            dto.setCourseExpectedEndDate(endDate.toString());

        }



        dto.setModuleProgress(calculateModuleProgress(reg.getScheduleDate()));

        if (reg.getCourseFees() != null && !reg.getCourseFees().isEmpty()) {
            dto.setNoOfInstallments((int) reg.getCourseFees().get(reg.getCourseFees().size() - 1).getPaymentfor());
        } else {
            dto.setNoOfInstallments(0); // or "N/A", 0, or some default value
        }

        double totalPaid = reg.getCourseFees().stream()
                .mapToDouble(fee -> fee.getAmount() - fee.getDiscount())
                .sum();

        dto.setTotalPaid(totalPaid);
        dto.setTotalOutstanding(reg.getCourseFee() - totalCourseFeePaid);
        dto.setCurrentOutstanding(7);
        dto.setExpectedFeeTillNow(calculateExpectedFeeTillNow(reg));

        return dto;
    }


    public byte[] exportToExcel(List<RegistrationExportDTO> registrations,
                                String gender, String course, String status,
                                LocalDate startDate, LocalDate endDate) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Student Summary");

            // Create styles
            CellStyle titleStyle = createTitleStyle(workbook);
            CellStyle filterStyle = createFilterStyle(workbook);
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            CellStyle currencyStyle = createCurrencyStyle(workbook);

            // Title row
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("AEG INTERNATIONAL COLLEGE - STUDENT SUMMARY");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 29));

            // Filter row
            Row filterRow = sheet.createRow(1);
            String filterInfo = buildFilterInfo(gender, course, status, startDate, endDate);
            Cell filterCell = filterRow.createCell(0);
            filterCell.setCellValue("Filters Applied: " + filterInfo);
            filterCell.setCellStyle(filterStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 29));

            // Header row
            Row headerRow = sheet.createRow(2);
            String[] headers = {
                    "Student ID", "Full time/Part time", "Status", "Name", "FIN No.",
                    "Nationality", "Passport No.", "Passport Expiry", "Date of Birth",
                    "Gender", "Course Code", "Course Title", "Part-Time/Full-Time",
                    "Months", "Course Start-date", "Course Expected End-date",
                    "No. of modules completed by student against total no. of modules required for completion of course (e.g. 16/20)",
                    "Details of Fees Protection (IWC / FPS /Two-Month Collection)",
                    "Email Address", "Local Contact No", "Residential Address (Singapore)",
                    "Highest Qualification", "AGE", "TOTAL COURSE FEE", "Registration Fees",
                    "No of Instalments", "Total Course Fee Paid till now",
//                      "Total Course Outstanding fees",
                    "Current Outstanding Fees (Current Month)"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Data rows
            int rowNum = 3;
            for (RegistrationExportDTO reg : registrations) {
                Row row = sheet.createRow(rowNum++);

                // Student ID
                createDataCell(row, 0, reg.getStudentCustomId(), dataStyle);

                // Full time/Part time
                createDataCell(row, 1, reg.getType(), dataStyle);

                // Status
                createDataCell(row, 2, reg.getStatus(), dataStyle);

                // Name
                createDataCell(row, 3, reg.getName(), dataStyle);

                // FIN No.
                createDataCell(row, 4, reg.getNric(), dataStyle);

                // Nationality
                createDataCell(row, 5, reg.getCitizenship(), dataStyle);

                // Passport No.
                createDataCell(row, 6, reg.getPassport(), dataStyle);

                // Passport Expiry (formatted as dd-MMM-yy)
                createDataCell(row, 7, formatDate(LocalDate.parse(reg.getPassportExpiryDate()), "dd-MMM-yy"), dataStyle);

                // Date of Birth (formatted as dd-MMM-yy)
                createDataCell(row, 8, formatDate(LocalDate.parse(reg.getDob()), "dd-MMM-yy"), dataStyle);

                // Gender
                createDataCell(row, 9, reg.getGender(), dataStyle);

                // Course Code
                createDataCell(row, 10,(reg.getCourseCode()) , dataStyle);

                // Course Title
                createDataCell(row, 11, reg.getCourseTitle(), dataStyle);

                // Part-Time/Full-Time
                createDataCell(row, 12, reg.getType(), dataStyle);

                // Months
                createDataCell(row, 13, 12, dataStyle);

                // Course Start-date (formatted as dd-MMM-yy)
                createDataCell(row, 14, formatDate(LocalDate.parse(reg.getCourseStartDate()), "dd-MMM-yy"), dataStyle);

                // Course Expected End-date (formatted as dd-MMM-yy)
                LocalDate start = LocalDate.parse(reg.getCourseStartDate());
                LocalDate expectedEnd = start.plusYears(1).minusDays(1);
                createDataCell(row, 15, formatDate(expectedEnd, "dd-MMM-yy"), dataStyle);

                // Module Progress (e.g. 12/12)
                createDataCell(row, 16, reg.getModuleProgress(), dataStyle);

                // Fees Protection
                createDataCell(row, 17, reg.getFeesProtectionDetails(), dataStyle);

                // Email Address
                createDataCell(row, 18, reg.getEmail(), dataStyle);

                // Local Contact No
                createDataCell(row, 19, reg.getPhone(), dataStyle);

                // Residential Address
                createDataCell(row, 20, reg.getAddress(), dataStyle);

                // Highest Qualification
                createDataCell(row, 21,  reg.getHighestQualification(), dataStyle);

                // AGE
                createDataCell(row, 22, reg.getAge(), dataStyle);

                // TOTAL COURSE FEE (currency format)
                createCurrencyCell(row, 23, Double.valueOf(reg.getTotalCourseFee()), currencyStyle);

                // Registration Fees (currency format)
                createCurrencyCell(row, 24, Double.valueOf(reg.getRegistrationFee()), currencyStyle);

                // No of Instalments
                createDataCell(row, 25, (int) reg.getNoOfInstallments(), dataStyle);

                // Total Course Fee Paid till now (currency format)
                createCurrencyCell(row, 26, reg.getTotalCourseFeePaid(), currencyStyle);

                // Total Course Fees (currency format)

                // Total Course Fee Paid (currency format)

                // Total Course Outstanding fees (currency format)
                createCurrencyCell(row, 27, reg.getTotalOutstanding(), currencyStyle);

                // Current Outstanding Fees (currency format)
//                createCurrencyCell(row, 28, reg.getCurrentOutstanding(), currencyStyle);

            }

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                if (i == 16 || i == 17) {
                    // Set narrower width for long text headers
                    sheet.setColumnWidth(i, 6000); // ~30 characters
                } else {
                    sheet.autoSizeColumn(i);
                }
            }


            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }


    private String formatDate(LocalDate date, String pattern) {
        if (date == null) return "";
        return date.format(DateTimeFormatter.ofPattern(pattern));
    }

    private CellStyle createCurrencyStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();

        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("$#,##0.00"));

        style.setFillForegroundColor(IndexedColors.YELLOW.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        return style;
    }

    private String buildFilterInfo(String gender, String course, String status,
                                   LocalDate startDate, LocalDate endDate) {
        StringBuilder filterInfo = new StringBuilder();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

        if (gender != null && !gender.isEmpty()) {
            filterInfo.append("Gender: ").append(gender).append("; ");
        }
        if (course != null && !course.isEmpty()) {
            filterInfo.append("Course: ").append(course).append("; ");
        }
        if (status != null && !status.isEmpty()) {
            filterInfo.append("Status: ").append(status).append("; ");
        }
        if (startDate != null) {
            filterInfo.append("From: ").append(startDate.format(dateFormatter)).append("; ");
        }
        if (endDate != null) {
            filterInfo.append("To: ").append(endDate.format(dateFormatter)).append("; ");
        }

        return filterInfo.length() == 0 ? "None" : filterInfo.toString();
    }

    private CellStyle createTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();

        // Font
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        style.setFont(font);

        // Alignment
        style.setAlignment(HorizontalAlignment.CENTER);

        return style;
    }

    private CellStyle createFilterStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();

        // Font
        Font font = workbook.createFont();
        font.setItalic(true);
        style.setFont(font);

        return style;
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();

        // Remove yellow fill
        style.setFillPattern(FillPatternType.NO_FILL); // No background color

        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);

        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        style.setAlignment(HorizontalAlignment.CENTER);
        style.setWrapText(true);

        return style;
    }

    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();

        style.setFillForegroundColor(IndexedColors.YELLOW.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        return style;
    }

    private void createDataCell(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    private void createDataCell(Row row, int column, Integer value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value != null ? value : 0);
        cell.setCellStyle(style);
    }

    private void createCurrencyCell(Row row, int column, Double value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value != null ? value : 0.0);
        cell.setCellStyle(style);
    }
}




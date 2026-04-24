package org.kreyzon.stripe.controller;


import org.kreyzon.stripe.entity.IntakeDetails;
import org.kreyzon.stripe.service.IntakeDetailsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/intake-details")
public class IntakeDetailsController {

    private final IntakeDetailsService intakeDetailsService;

    public IntakeDetailsController(IntakeDetailsService intakeDetailsService) {
        this.intakeDetailsService = intakeDetailsService;
    }

    @GetMapping
    public ResponseEntity<List<IntakeDetails>> getAllIntakeDetails() {
        List<IntakeDetails> intakeDetails = intakeDetailsService.getAllIntakeDetails();
        return ResponseEntity.ok(intakeDetails);
    }

    @GetMapping("/batch/{batchId}")
    public ResponseEntity<List<IntakeDetails>> getIntakeDetailsByBatchId(@PathVariable Long batchId) {
        List<IntakeDetails> intakeDetailsList = intakeDetailsService.getIntakeDetailsByBatchId(batchId);
        if (intakeDetailsList.isEmpty()) {
            return ResponseEntity.notFound().build(); // Return 404 if no records found
        }
        return ResponseEntity.ok(intakeDetailsList); // Return 200 with the data
    }

    @GetMapping("/intake/{intakeId}")
    public IntakeDetails getIntakeDetails(@PathVariable String intakeId) {
        return intakeDetailsService.getIntakeDetailsByIntakeId(intakeId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteIntakeDetails(@PathVariable Long id) {
        boolean deleted = intakeDetailsService.deleteIntakeDetailsById(id);
        if (deleted) {
            return ResponseEntity.ok("IntakeDetails deleted successfully");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("IntakeDetails not found");
        }
    }

}

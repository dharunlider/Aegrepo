package org.kreyzon.stripe.service;


import org.kreyzon.stripe.dto.IntakeDetailsDTO;
import org.kreyzon.stripe.dto.IntakeDetailsMapper;
import org.kreyzon.stripe.entity.IntakeDetails;
import org.kreyzon.stripe.repository.IntakeDetailsRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class IntakeDetailsService {

    private final IntakeDetailsRepository intakeDetailsRepository;

    public IntakeDetailsService(IntakeDetailsRepository intakeDetailsRepository) {
        this.intakeDetailsRepository = intakeDetailsRepository;
    }

    public List<IntakeDetails> getAllIntakeDetails() {
        return intakeDetailsRepository.findAll();
    }

    public List<IntakeDetails> getIntakeDetailsByBatchId(Long batchId) {
        return intakeDetailsRepository.findByBatchId(batchId);
    }

    public IntakeDetails getIntakeDetailsByIntakeId(String intakeId) {
        return intakeDetailsRepository.findByIntakeId(intakeId)
                .orElseThrow(() -> new RuntimeException("Intake details not found for intakeId: " + intakeId));
    }

    public List<IntakeDetailsDTO> getIntakeDetailsByBatchIdBatchSummary(Long batchId) {
        List<IntakeDetails> intakeDetailsList = intakeDetailsRepository.findByBatchId(batchId);
        return intakeDetailsList.stream()
                .map(IntakeDetailsMapper::toDto)
                .collect(Collectors.toList());
    }

    public boolean deleteIntakeDetailsById(Long id) {
        if (intakeDetailsRepository.existsById(id)) {
            intakeDetailsRepository.deleteById(id);
            return true;
        }
        return false;
    }
}

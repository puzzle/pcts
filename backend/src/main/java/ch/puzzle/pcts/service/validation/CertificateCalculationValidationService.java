package ch.puzzle.pcts.service.validation;

import static ch.puzzle.pcts.Constants.CERTIFICATE;

import ch.puzzle.pcts.model.calculation.certificatecalculation.CertificateCalculation;
import ch.puzzle.pcts.service.persistence.CertificatePersistenceService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CertificateCalculationValidationService extends CalculationChildValidationBase<CertificateCalculation> {

    private final CertificatePersistenceService certificatePersistenceService;

    public CertificateCalculationValidationService(CertificatePersistenceService certificatePersistenceService) {
        this.certificatePersistenceService = certificatePersistenceService;
    }

    @Override
    public void validateOnCreate(CertificateCalculation model) {
        super.validateOnCreate(model);
        validateMemberForCalculation(model);
        validateCertificateNotDeleted(model);
    }

    @Override
    public void validateOnUpdate(Long id, CertificateCalculation model) {
        super.validateOnUpdate(id, model);
        validateMemberForCalculation(model);
    }

    public void validateDuplicateCertificateId(CertificateCalculation certificateCalculation,
                                               List<CertificateCalculation> certificateCalculationList) {
        validateNoDuplicate(certificateCalculation,
                            certificateCalculationList,
                            CERTIFICATE,
                            calculationChild -> calculationChild.getCertificate().getCertificateType().getName());
    }

    public void validateCertificateNotDeleted(CertificateCalculation model) {
        validateChildNotDeleted(model,
                                CERTIFICATE,
                                child -> certificatePersistenceService.isDeleted(child.getCertificate().getId()));
    }

    public void validateMemberForCalculation(CertificateCalculation model) {
        validateMemberMatchesCalculation(model,
                                         CERTIFICATE,
                                         calculationChild -> calculationChild.getCertificate().getMember());
    }
}

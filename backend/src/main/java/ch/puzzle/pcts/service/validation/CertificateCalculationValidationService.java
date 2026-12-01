package ch.puzzle.pcts.service.validation;

import static ch.puzzle.pcts.Constants.CERTIFICATE;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.dto.error.GenericErrorDto;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.calculation.certificatecalculation.CertificateCalculation;
import ch.puzzle.pcts.service.persistence.CertificatePersistenceService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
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
        if (certificatePersistenceService.isDeleted(model.getCertificate().getId())) {
            GenericErrorDto error = new GenericErrorDto(ErrorKey.NOT_FOUND,
                                                        Map
                                                                .of(FieldKey.ENTITY,
                                                                    CERTIFICATE,
                                                                    FieldKey.FIELD,
                                                                    "deletedAt",
                                                                    FieldKey.IS,
                                                                    "NOT_NULL"));

            throw new PCTSException(HttpStatus.BAD_REQUEST, List.of(error));
        }
    }

    public void validateMemberForCalculation(CertificateCalculation model) {
        validateMemberMatchesCalculation(model,
                                         CERTIFICATE,
                                         calculationChild -> calculationChild.getCertificate().getMember());
    }
}

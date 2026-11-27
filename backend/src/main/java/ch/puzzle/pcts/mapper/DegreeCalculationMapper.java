package ch.puzzle.pcts.mapper;

import ch.puzzle.pcts.dto.calculation.degreecalculation.DegreeCalculationDto;
import ch.puzzle.pcts.dto.calculation.degreecalculation.DegreeCalculationInputDto;
import ch.puzzle.pcts.model.calculation.degreecalculation.DegreeCalculation;
import ch.puzzle.pcts.service.business.DegreeBusinessService;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class DegreeCalculationMapper {

    private final DegreeBusinessService degreeBusinessService;
    private final DegreeMapper degreeMapper;

    public DegreeCalculationMapper(DegreeBusinessService degreeBusinessService, DegreeMapper degreeMapper) {
        this.degreeBusinessService = degreeBusinessService;
        this.degreeMapper = degreeMapper;
    }

    public List<DegreeCalculationDto> toDto(List<DegreeCalculation> models) {
        return models.stream().map(this::toDto).toList();
    }

    public List<DegreeCalculation> fromDto(List<DegreeCalculationInputDto> dtos) {
        return dtos.stream().map(this::fromDto).toList();
    }

    public DegreeCalculationDto toDto(DegreeCalculation degreeCalculation) {
        return new DegreeCalculationDto(degreeCalculation.getId(),
                                        degreeMapper.toDto(degreeCalculation.getDegree()),
                                        degreeCalculation.getRelevancies(),
                                        degreeCalculation.getComment());
    }

    public DegreeCalculation fromDto(DegreeCalculationInputDto dto) {
        return DegreeCalculation.Builder
                .builder()
                .withId(dto.id())
                .withCalculation(null)
                .withDegree(degreeBusinessService.getByIdIncludingDeleted(dto.degreeId()))
                .withComment(dto.comment())
                .withRelevancy(dto.relevancies())
                .build();
    }

    public DegreeCalculationInputDto toInputDto(DegreeCalculation model) {
        return new DegreeCalculationInputDto(model.getId(),
                                             model.getDegree().getId(),
                                             model.getRelevancies(),
                                             model.getComment());
    }

    public List<DegreeCalculationInputDto> toInputDto(List<DegreeCalculation> models) {
        return models.stream().map(this::toInputDto).toList();
    }
}

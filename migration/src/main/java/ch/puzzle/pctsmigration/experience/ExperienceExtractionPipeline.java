package ch.puzzle.pctsmigration.experience;

import ch.puzzle.pctsmigration.api.ExperienceService;
import ch.puzzle.pctsmigration.api.ExperienceTypeService;
import ch.puzzle.pctsmigration.api.MemberService;
import ch.puzzle.pctsmigration.exception.Error;
import ch.puzzle.pctsmigration.exception.MigrationException;
import ch.puzzle.pctsmigration.extractor.ExtractionPipeline;
import ch.puzzle.pctsmigration.ods.OdsParseConfig;
import ch.puzzle.pctsmigration.service.MatchingService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import org.openapitools.client.model.ExperienceInputDto;
import org.openapitools.client.model.ExperienceTypeDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;

@Component
public class ExperienceExtractionPipeline
        extends
            ExtractionPipeline<ExperienceContextModel, ExperienceAiResultDto, ExperienceWrapper, ExperienceInputDto> {

    private final ExperienceService experienceService;
    private final ExperienceTypeService experienceTypeService;
    private final MemberService memberService;
    private final MatchingService matchingService;

    public ExperienceExtractionPipeline(ExperienceService experienceService,
                                        ExperienceTypeService experienceTypeService, MemberService memberService,
                                        MatchingService matchingService) {
        this.experienceService = experienceService;
        this.experienceTypeService = experienceTypeService;
        this.memberService = memberService;
        this.matchingService = matchingService;
    }

    @Override
    protected ExperienceWrapper createWrapper(List<ExperienceAiResultDto> items) {
        return new ExperienceWrapper(items);
    }

    @Override
    public ExperienceContextModel fetchContext() {
        return new ExperienceContextModel(LocalDate.now());
    }

    @Override
    public String systemPrompt(ExperienceContextModel context) {
        return """
                IMPORTANT EXTRACTION RULES:
                1. Each qualifying data row in the 'Tätigkeit/Job' column corresponds to exactly ONE experience object in the resulting array, unless Rule 2 (merging) or Rule 3 (splitting) applies.
                   Skip rows where 'Tätigkeit/Job' is blank.
                2. Never output or discard 'Militärdienst', 'Zivildienst', 'Mutter-/Vaterschaftsurlaub', 'Urlaub', or similar military/leave rows.
                   Merge each into the preceding regular experience (or the following one if none precedes).
                   Keep name, type, employer, and percent from the regular experience, and join all non-empty 'Bemerkung' values with ', '.
                   - If military/leave is BEFORE the regular experience: take startDate from the military/leave row and endDate from the regular experience.
                   - If military/leave is AFTER the regular experience: take startDate from the regular experience and endDate from the military/leave row.
                   No output object may have a military/leave term as its name or employer.
                3. If a workload formula adds multiple percentage segments (e.g., (1/12*6)*0.5 + (1/12*6)*1.0), split the row into ordered entries keeping name, type, employer, and comment identical, and calculate each segment's dates per the startDate and endDate rules.
                4. In formulas, a value of 1 equals 1 year at 100 percent workload (e.g., 1/12 = 1 month at 100 percent). If a formula's time span differs from the 'von' and 'bis' columns, adjust startDate and endDate to match the formula.
                === CONTEXT ===
                Current date: %s
                """
                .formatted(context.currentDate());
    }

    @Override
    public OdsParseConfig odsSheetParseConfig() {
        Predicate<String> isMatchingConvention = tableName -> tableName.equals("Berufserfahrung");

        return new OdsParseConfig(isMatchingConvention,
                                  null,
                                  Map.of("Berufserfahrung", List.of("Praktika")),
                                  false,
                                  true);
    }

    @Override
    public Class<ExperienceWrapper> entityClass() {
        return ExperienceWrapper.class;
    }

    @Override
    public List<ExperienceInputDto> mapToDto(String filename, ExperienceWrapper wrapper) {
        String abbreviation = extractAbbreviation(filename);

        return wrapper
                .items()
                .stream()
                .map(aiResult -> createExperienceInputDto(abbreviation, aiResult, getLatestStartDate(wrapper)))
                .toList();
    }

    private ExperienceInputDto createExperienceInputDto(String abbreviation, ExperienceAiResultDto aiResult,
                                                        Optional<LocalDate> latestStartDate) {
        ExperienceTypeDto matchedType = mapDegreeType(aiResult.type().getValue());

        ExperienceInputDto dto = new ExperienceInputDto();
        dto.setMemberId(this.memberService.getMemberIdBy(abbreviation));
        dto.setName(aiResult.name());
        dto.setEmployer(aiResult.employer());
        dto.setPercent(aiResult.percent());
        dto.setExperienceTypeId(matchedType.getId());
        dto.setComment(aiResult.comment());
        dto.setStartDate(aiResult.startDate());
        dto.setEndDate(resolveEndDate(aiResult, latestStartDate));
        return dto;
    }

    private Optional<LocalDate> getLatestStartDate(ExperienceWrapper wrapper) {
        return wrapper.items().stream().map(ExperienceAiResultDto::startDate).max(LocalDate::compareTo);
    }

    private LocalDate resolveEndDate(ExperienceAiResultDto aiResult, Optional<LocalDate> latestStartDate) {
        boolean isLatest = latestStartDate.isPresent() && latestStartDate.get().equals(aiResult.startDate());
        boolean isPuzzle = aiResult.employer().toLowerCase().contains("puzzle");

        if (isLatest && isPuzzle) {
            return null;
        }
        return aiResult.endDate();
    }

    private ExperienceTypeDto mapDegreeType(String name) {
        List<ExperienceTypeDto> dtos = this.experienceTypeService.getExperienceTypes();
        Function<ExperienceTypeDto, String> getTargetAttr = ExperienceTypeDto::getName;

        return this.matchingService.match(dtos, name, getTargetAttr);
    }

    @Override
    public void create(List<ExperienceInputDto> dtos) {
        this.experienceService.create(dtos);
    }

    @Override
    public void additionalValidations(ExperienceWrapper result) {
        result.items().forEach(aiResult -> {
            validateStartDate(aiResult.startDate());
            validateEndDate(aiResult.endDate());
        });
    }

    private void validateStartDate(LocalDate startDate) {
        if (startDate.getDayOfMonth() != 1) {
            throw new MigrationException(new Error(HttpStatusCode.valueOf(400),
                                                   "Start date must be the first day of the month: " + startDate));
        }
    }

    private void validateEndDate(LocalDate endDate) {
        if (endDate != null && endDate.getDayOfMonth() != endDate.lengthOfMonth()) {
            throw new MigrationException(new Error(HttpStatusCode.valueOf(400),
                                                   "End date must be the last day of the month: " + endDate));
        }
    }
}

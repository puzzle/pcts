package ch.puzzle.pctsmigration.experience;

import ch.puzzle.pctsmigration.api.ExperienceService;
import ch.puzzle.pctsmigration.api.ExperienceTypeService;
import ch.puzzle.pctsmigration.api.MemberService;
import ch.puzzle.pctsmigration.exception.MigrationException;
import ch.puzzle.pctsmigration.extractor.ExtractionPipeline;
import ch.puzzle.pctsmigration.ods.OdsParseConfig;
import ch.puzzle.pctsmigration.service.MatchingService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

import org.openapitools.client.model.ExperienceInputDto;
import org.openapitools.client.model.ExperienceTypeDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import ch.puzzle.pctsmigration.exception.Error;
import ch.puzzle.pctsmigration.exception.MigrationException;
import org.springframework.http.HttpStatusCode;

import static org.apache.jena.vocabulary.DC_11.date;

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
                1. Map each qualifying row to exactly ONE experience object in the output array. Do not merge or split rows.
                2. Experience Type Classification:
                   - If the section or row title is "Internship", classify the entry exclusively as an internship (`INTERNSHIP`).
                   - If the section or row title is "Work Experience", classify the entry as either professional experience (`WORK_EXPERIENCE`) or a side/part-time job (`SIDE_JOB`).
                   - Always refer to the schema description of the `type` field to determine the exact classification criteria.
                3. If the column "Tätigkeit/Job" is blank don't extract the experience.
                4. A month is from the first day to the last day of the month. Consider the leap-year.
                === Context ===
                - Current date: %s
                """
                .formatted(context.currentDate());
    }

    @Override
    public OdsParseConfig odsSheetParseConfig() {
        Predicate<String> isMatchingConvention = tableName -> tableName.equals("Berufserfahrung");

        return new OdsParseConfig(isMatchingConvention, null, Map.of("Berufserfahrung", List.of("Praktika")), false);
    }

    @Override
    public Class<ExperienceWrapper> entityClass() {
        return ExperienceWrapper.class;
    }

    @Override
    public List<ExperienceInputDto> mapToDto(String filename, ExperienceWrapper wrapper) {
        String abbreviation = extractAbbreviation(filename);
        return wrapper.items().stream().map(aiResult -> createExperienceInputDto(abbreviation, aiResult)).toList();
    }

    private ExperienceInputDto createExperienceInputDto(String abbreviation, ExperienceAiResultDto aiResult) {
        ExperienceTypeDto matchedType = mapDegreeType(aiResult.type().getValue());

        ExperienceInputDto dto = new ExperienceInputDto();
        dto.setMemberId(this.memberService.getMemberIdBy(abbreviation));
        dto.setName(aiResult.name());
        dto.setEmployer(aiResult.employer());
        dto.setPercent(aiResult.percent());
        dto.setExperienceTypeId(matchedType.getId());
        dto.setComment(aiResult.comment());
        dto.setStartDate(aiResult.startDate());
        dto.setEndDate(aiResult.endDate());
        return dto;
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
            if (aiResult.startDate().getDayOfMonth() != 1) {
                throw new MigrationException(new Error(HttpStatusCode.valueOf(400),
                        "Start date must be the first day of the month: " + aiResult.startDate()));
            }
            if (aiResult.endDate() != null && aiResult.endDate().getDayOfMonth() != aiResult.endDate().lengthOfMonth()) {
                throw new MigrationException(new Error(HttpStatusCode.valueOf(400),
                        "End date must be the last day of the month: " + aiResult.endDate()));
            }
        });
    }
}

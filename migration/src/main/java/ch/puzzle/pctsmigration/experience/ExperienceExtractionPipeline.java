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
                
                1. Row Filtering:
                  - Skip any row where the "Tätigkeit/Job" column is blank.
                  - Map each qualifying row to ONE experience object, except when merging (Rule 2) or splitting (Rule 3) applies.
                
                2. Merging Military & Leave Entries (Never Drop or Discard):
                  - NEVER output "Militärdienst", "Zivildienst", "Mutter-/Vaterschaftsurlaub", "Urlaub", or similar military/leave rows as separate experience objects, and NEVER simply delete or ignore them.
                  - Every removed military/leave row MUST be merged into an adjacent regular experience so its time span and comments are preserved:
                    - Merge it into the immediately preceding regular experience.
                    - If there is no preceding regular experience (e.g., it is the first row), merge it into the immediately following regular experience.
                  - Keep `name`, `type`, `employer`, and `percent` exclusively from the regular (non-military/non-leave) experience.
                  - Expand `startDate` to the earliest `von` date and `endDate` to the latest `bis` date across the merged rows—the military/leave period must remain included in the resulting experience's date range.
                  - Combine the "Bemerkung" values from all merged rows separated by ", " (omit blank values).
                  - Final check: No output object may have a military/leave term as its `name` or `employer`, and no military/leave date range may be lost.
                
                3. Splitting Multi-Segment Workload Formulas:
                  - If a row's workload formula adds multiple segments with different percentages (e.g., `(1/12*6)*0.5 + (1/12*6)*1.0`), split the row into separate experience objects in the exact order the segments appear.
                  - Keep `name`, `type`, `employer`, and `comment` identical across the split entries.
                  - Calculate dates sequentially per segment:
                    * First segment `startDate` = original `von` date; each subsequent segment `startDate` = day after the previous segment's `endDate` (first day of the next month).
                    * Earlier segments `endDate` = add the segment's month count (e.g., 6 months from `*6`) to its `startDate`, ending on the last day of that month.
                    * Final segment `endDate` = original `bis` date.
                
                4. Experience Type Classification:
                  - If the section or row title is "Internship", classify as `INTERNSHIP`.
                  - If the section or row title is "Work Experience", classify as `WORK_EXPERIENCE` if the "Tätigkeit/Job" ("Activity/Job") column has content, or `SIDE_JOB` if it does not.
                
                5. Date & Formula Alignment:
                  - A month runs from its 1st day to its last day (account for leap years).
                  - If a formula calculates a time span that differs from the `von` and `bis` columns, adjust the dates to match the formula's time span.
                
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

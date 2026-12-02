package ch.puzzle.pctsmigration.experience;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;

public record ExperienceAiResultDto(
        @NotNull
        @NotEmpty
        @JsonPropertyDescription("""
                This attribute is the title or role of the experience. It always appears in the 'Tätigkeit/Job' column.
                """) String name,

        @NotNull
        @JsonPropertyDescription("""
                This attribute is the category of the experience: INTERNSHIP, WORK_EXPERIENCE, or SIDE_JOB.
                Classify entries under 'Internship' as INTERNSHIP.
                Classify entries under 'Work Experience' as WORK_EXPERIENCE if 'Tätigkeit/Job' ('Activity/Job') has content, otherwise SIDE_JOB.
                """) ExperienceType type,

        @NotNull
        @JsonPropertyDescription("""
                This attribute is the employer name. It always appears in the 'Arbeitgeber' column.
                """) String employer,

        @NotNull
        @JsonPropertyDescription("""
                This attribute is the workload percentage (Arbeitspensum) as a whole number from 0 to 110.
                Extract only the workload factor from displayed values or formulas (e.g., '* 0.5' or '/ 2' -> 50, '* 80%' -> 80), ignoring duration components.
                If no workload formula exists, check the 'Bemerkung' column for a percentage (e.g., 100% or 100.00%) and use that value.
                If nothing is specified or the formula only calculates duration, set this to 100.
                """) Integer percent,

        @NotNull
        @JsonPropertyDescription("""
                This is a comment on the experience. It is always located in the far-right 'Bemerkung' column.
                When rows are merged, combine all non-empty 'Bemerkung' values from both the regular experience and the merged military/leave row(s), joined by ', ' (e.g., 'RS, Projekt A').
                If none of the merged rows have a comment, set the comment to an empty string.
                """) String comment,

        @NotNull
        @PastOrPresent
        @JsonPropertyDescription("""
                This date indicates when the experience started. A month always starts on its 1st day.
                - Normal row: Use the 1st day of the month from this row's 'von' column.
                - Merged with military/leave BEFORE this experience: DO NOT use this row's 'von' column—use the 'von' date from the military/leave row instead.
                - Merged with military/leave AFTER this experience: Use this row's 'von' column.
                - Split row (multi-segment formula): Use the original 'von' date for the first segment; for each subsequent segment, use the 1st day of the month immediately following the previous segment's endDate.
                - Formula mismatch: If a formula's time span differs from 'von'/'bis', adjust this date to match the formula.
                """) LocalDate startDate,

        @NotNull
        @PastOrPresent
        @JsonPropertyDescription("""
                This date indicates when the experience ended. A month always ends on its last day, accounting for leap years.
                - Normal row: Use the last day of the month from this row's 'bis' column.
                - Merged with military/leave BEFORE this experience: Use this row's 'bis' column.
                - Merged with military/leave AFTER this experience: DO NOT use this row's 'bis' column—use the 'bis' date from the military/leave row instead.
                - Split row (multi-segment formula): For earlier segments, add the segment's month count (e.g., '*6' = 6 months) to this segment's startDate and use the last day of that month. For the final segment, use the original 'bis' date.
                - Formula mismatch: If a formula's time span differs from 'von'/'bis', adjust this date to match the formula.
                """) LocalDate endDate) {
}
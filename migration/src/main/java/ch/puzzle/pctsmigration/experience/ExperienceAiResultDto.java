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
                The title or role of the experience from the 'Tätigkeit/Job' column.
                """) String name,

        @NotNull
        @JsonPropertyDescription("""
                The category of the experience: INTERNSHIP, WORK_EXPERIENCE, or SIDE_JOB.
                """) ExperienceType type,

        @NotNull
        @JsonPropertyDescription("""
                The employer name from the 'Arbeitgeber' column.
                """) String employer,

        @NotNull
        @JsonPropertyDescription("""
                The workload percentage (Arbeitspensum) as a whole number from 0 to 100.
                Extract only the workload factor from displayed values or formulas (e.g., '* 0.5' or '/ 2' -> 50, '* 80%' -> 80), ignoring duration/time components. Default to 100 if unspecified or if the formula only calculates duration.
                """) Integer percent,

        @Nullable
        @JsonPropertyDescription("""
                Comment from the far-right 'Bemerkung' column.
                When rows are merged, you MUST include the non-empty 'Bemerkung' text from ALL merged rows—both the regular experience and the merged military/leave row(s)—joined by ", " (e.g., "RS, Projekt A"). Do not drop or overwrite either comment.
                Set to null ONLY if none of the merged rows have a comment.
                """) String comment,

        @NotNull
        @PastOrPresent
        @JsonPropertyDescription("""
                The start date of the experience, derived from the 'von' column (or adjusted per the merging/splitting rules).
                """) LocalDate startDate,

        @NotNull
        @PastOrPresent
        @JsonPropertyDescription("""
                The end date of the experience, derived from the 'bis' column (or adjusted per the merging/splitting rules).
                """) LocalDate endDate) {
}

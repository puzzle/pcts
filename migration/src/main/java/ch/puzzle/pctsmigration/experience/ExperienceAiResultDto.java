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
                This is the name for an experience. it always appear in the 'Tätigkeit/Job' column. If nothing is specified, just set an empty string.
                """) String name,

        @NotNull
        @JsonPropertyDescription("""
                That's the kind of experience. There are 3 types: INTERNSHIP, WORK_EXPERIENCE, and SIDE_JOB.
                Select INTERNSHIP if you’re told in a different context that it’s an internship;
                        in that case, choose this type.
                Select 'WORK_EXPERIENCE' or 'SIDE_JOB' if you’re told this discreetly. In that case, make your decision accordingly:
                        select 'WORK_EXPERIENCE' if there’s something listed in the 'Activity/Job' column; if nothing is listed, select 'SIDE_JOB.'
                """) ExperienceType type,
        @NotNull
        @JsonPropertyDescription("""
                That's the employer from the relevant experience. You can always find the employer in the 'Arbeitgeber' column
                """) String employer,
        @NotNull @JsonPropertyDescription("""
                This is the workload percentage (Arbeitspensum) for the experience as a whole number from 0 to 100.
                Check both the displayed value and any spreadsheet formula shown in parentheses:
                - If a formula combines duration and workload (for example, multiplying a time period by a factor like "* 0.5", "* 80%", or "/ 2"), extract only the workload factor and convert it to a percentage (e.g., 0.5 becomes 50), ignoring the time/duration part of the calculation.
                - If a formula only calculates a time period or duration without a workload factor, or if nothing is specified, set this to 100.
                - If a formula adds together multiple segments with different workload percentages (for example, "(1/12*6)*0.5 + (1/12*6)*1.0"), split this row into separate Experience entries—one for each segment in the exact order they appear in the formula. Keep all other fields (such as name, type, employer, and comment) identical across the split entries, and adjust each entry's startDate and endDate sequentially based on the number of months specified in its formula segment.
                """) Integer percent,
        @Nullable
        @JsonPropertyDescription("""
                This is a comment on an experience. The comment is always located in the field on the far right of the 'Bemerkung' column, if available.
                """) String comment,
        @NotNull @PastOrPresent @JsonPropertyDescription("""
                This is the start date of an Experience. The start date is located in the column 'von'
                If the row was split because a formula contains multiple workload segments, calculate this date sequentially:
                - For the first segment, use the original 'von' date.
                - For each subsequent segment, set startDate to the day immediately after the previous segment's endDate (or the first day of the next month).
                """) LocalDate startDate, @NotNull @PastOrPresent @JsonPropertyDescription("""
                This is the end date of the experience. The end date is always listed in the 'bis' column.
                If the row was split because a formula contains multiple workload segments, DO NOT copy the 'bis' column for earlier segments—calculate endDate from the segment's month count:
                - Add the segment's number of months (for example, 6 months from "*6") to this segment's startDate and set endDate to the last day of that resulting month.
                - For the final segment, align endDate with the original 'bis' date.
                """) LocalDate endDate) {
}

package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.model.experience.Experience;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class LifeExperienceBusinessService {

    public int getMissingPercent(Experience experience) {
        return Math.max(0, 100 - experience.getPercent());
    }

    public boolean overlapsWithDegree(LocalDate experienceStart, LocalDate experienceEnd, Degree degree) {

        LocalDate degreeStart = degree.getStartDate();
        LocalDate degreeEnd = degree.getEndDate() != null ? degree.getEndDate() : LocalDate.now();

        return !experienceStart.isAfter(degreeEnd) && !degreeStart.isAfter(experienceEnd);
    }

    public long getDaysWithoutDegree(LocalDate experienceStart, LocalDate experienceEnd, List<Degree> degrees) {
        long totalDays = experienceStart.until(experienceEnd, ChronoUnit.DAYS);

        long daysWithDegree = 0;

        for (Degree degree : degrees) {

            LocalDate degreeStart = degree.getStartDate();
            LocalDate degreeEnd = degree.getEndDate();

            if (degreeEnd == null) {
                degreeEnd = LocalDate.now();
            }

            LocalDate overlapStart = experienceStart;
            LocalDate overlapEnd = experienceEnd;

            if (degreeStart.isAfter(overlapStart)) {
                overlapStart = degreeStart;
            }

            if (degreeEnd.isBefore(overlapEnd)) {
                overlapEnd = degreeEnd;
            }

            if (!overlapStart.isAfter(overlapEnd)) {
                long overlapDays = overlapStart.until(overlapEnd, ChronoUnit.DAYS);
                daysWithDegree = daysWithDegree + overlapDays;
            }
        }

        return totalDays - daysWithDegree;
    }
}

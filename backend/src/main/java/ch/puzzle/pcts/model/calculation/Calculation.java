package ch.puzzle.pcts.model.calculation;

import static org.apache.commons.lang3.StringUtils.trim;

import ch.puzzle.pcts.model.Model;
import ch.puzzle.pcts.model.calculation.certificatecalculation.CertificateCalculation;
import ch.puzzle.pcts.model.calculation.degreecalculation.DegreeCalculation;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.calculation.leadershipexperiencecalculation.LeadershipExperienceCalculation;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.model.role.Role;
import ch.puzzle.pcts.util.validation.PCTSStringValidation;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Entity
public class Calculation implements Model {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "{attribute.not.null}")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    @NotNull(message = "{attribute.not.null}")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private Role role;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "{attribute.not.null}")
    private CalculationState state;

    private LocalDate publicationDate;

    @PCTSStringValidation(nullable = true)
    private String publicizedBy;

    @OneToMany(mappedBy = "calculation", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    private List<DegreeCalculation> degreeCalculations;

    @OneToMany(mappedBy = "calculation", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    private List<ExperienceCalculation> experienceCalculations;

    @OneToMany(mappedBy = "calculation", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    private List<CertificateCalculation> certificatesCalculations;

    @OneToMany(mappedBy = "calculation", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    private List<LeadershipExperienceCalculation> leadershipExperienceCalculations;

    @Transient
    private BigDecimal points;

    private LocalDate dateOfArchival;

    public Calculation(Builder builder) {
        this.id = builder.id;
        this.member = builder.member;
        this.role = builder.role;
        this.state = builder.state;
        this.publicationDate = builder.publicationDate;
        this.publicizedBy = trim(builder.publicizedBy);
        this.degreeCalculations = builder.degreeCalculations;
        this.experienceCalculations = builder.experienceCalculations;
        this.certificatesCalculations = builder.certificatesCalculations;
        this.leadershipExperienceCalculations = builder.leadershipExperienceCalculations;
        this.points = builder.points;
        this.dateOfArchival = builder.dateOfArchival;
    }

    public Calculation() {
    }

    @Override
    public String toString() {
        return "Calculation{" + "id=" + getId() + ", member=" + getMember() + ", role=" + getRole() + ", state="
               + getState() + ", publicationDate=" + getPublicationDate() + ", publicizedBy='" + getPublicizedBy()
               + '\'' + ", degreeCalculations=" + getDegreeCalculations() + ", experienceCalculations="
               + getExperienceCalculations() + ", certificatesCalculations=" + getCertificateCalculations()
               + ", points=" + getPoints() + ", dateOfArchival=" + getDateOfArchival() + '}';
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Calculation that)) {
            return false;
        }
        return Objects.equals(getId(), that.getId()) && Objects.equals(getMember(), that.getMember())
               && Objects.equals(getRole(), that.getRole()) && getState() == that.getState()
               && Objects.equals(getPublicationDate(), that.getPublicationDate())
               && Objects.equals(getPublicizedBy(), that.getPublicizedBy())
               && Objects.equals(getDegreeCalculations(), that.getDegreeCalculations())
               && Objects.equals(getExperienceCalculations(), that.getExperienceCalculations())
               && Objects.equals(getCertificateCalculations(), that.getCertificateCalculations())
               && Objects.equals(getPoints(), that.getPoints())
               && Objects.equals(getDateOfArchival(), that.getDateOfArchival());
    }

    @Override
    public int hashCode() {
        return Objects
                .hash(getId(),
                      getMember(),
                      getRole(),
                      getState(),
                      getPublicationDate(),
                      getPublicizedBy(),
                      getDegreeCalculations(),
                      getExperienceCalculations(),
                      getCertificateCalculations(),
                      getPoints(),
                      getDateOfArchival());
    }

    public boolean isArchived() {
        return this.state == CalculationState.ARCHIVED;
    }

    public LocalDate getEndDate() {
        if (isArchived()) {
            return dateOfArchival;
        } else {
            return LocalDate.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Member getMember() {
        return member;
    }

    public void setMember(Member member) {
        this.member = member;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public CalculationState getState() {
        return state;
    }

    public void setState(CalculationState state) {
        this.state = state;
    }

    public LocalDate getPublicationDate() {
        return publicationDate;
    }

    public void setPublicationDate(LocalDate publicationDate) {
        this.publicationDate = publicationDate;
    }

    public String getPublicizedBy() {
        return trim(publicizedBy);
    }

    public void setPublicizedBy(String publicizedBy) {
        this.publicizedBy = trim(publicizedBy);
    }

    public List<DegreeCalculation> getDegreeCalculations() {
        return degreeCalculations;
    }

    public void setDegreeCalculations(List<DegreeCalculation> degreeCalculations) {
        this.degreeCalculations = degreeCalculations;
    }

    public List<ExperienceCalculation> getExperienceCalculations() {
        return experienceCalculations;
    }

    public void setExperienceCalculations(List<ExperienceCalculation> experienceCalculations) {
        this.experienceCalculations = experienceCalculations;
    }

    public List<CertificateCalculation> getCertificateCalculations() {
        return certificatesCalculations;
    }

    public void setCertificateCalculations(List<CertificateCalculation> certificatesCalculations) {
        this.certificatesCalculations = certificatesCalculations;
    }

    public List<LeadershipExperienceCalculation> getLeadershipExperienceCalculations() {
        return leadershipExperienceCalculations;
    }

    public void setLeadershipExperienceCalculations(List<LeadershipExperienceCalculation> leadershipExperienceCalculations) {
        this.leadershipExperienceCalculations = leadershipExperienceCalculations;
    }

    public BigDecimal getPoints() {
        return points;
    }

    public void setPoints(BigDecimal points) {
        this.points = points;
    }

    public LocalDate getDateOfArchival() {
        return dateOfArchival;
    }

    public void setDateOfArchival(LocalDate dateOfArchival) {
        this.dateOfArchival = dateOfArchival;
    }

    public static final class Builder {
        private Long id;
        private Member member;
        private Role role;
        private CalculationState state;
        private LocalDate publicationDate;
        private String publicizedBy;
        private List<DegreeCalculation> degreeCalculations;
        private List<ExperienceCalculation> experienceCalculations;
        private List<CertificateCalculation> certificatesCalculations;
        private List<LeadershipExperienceCalculation> leadershipExperienceCalculations;
        private BigDecimal points;
        private LocalDate dateOfArchival;

        private Builder() {
        }

        public static Builder builder() {
            return new Builder();
        }

        public Builder withId(Long id) {
            this.id = id;
            return this;
        }

        public Builder withMember(Member member) {
            this.member = member;
            return this;
        }

        public Builder withRole(Role role) {
            this.role = role;
            return this;
        }

        public Builder withState(CalculationState state) {
            this.state = state;
            return this;
        }

        public Builder withPublicationDate(LocalDate publicationDate) {
            this.publicationDate = publicationDate;
            return this;
        }

        public Builder withPublicizedBy(String publicizedBy) {
            this.publicizedBy = trim(publicizedBy);
            return this;
        }

        public Builder withDegreeCalculations(List<DegreeCalculation> degreeCalculations) {
            this.degreeCalculations = degreeCalculations;
            return this;
        }

        public Builder withExperienceCalculations(List<ExperienceCalculation> experienceCalculations) {
            this.experienceCalculations = experienceCalculations;
            return this;
        }

        public Builder withCertificateCalculations(List<CertificateCalculation> certificatesCalculations) {
            this.certificatesCalculations = certificatesCalculations;
            return this;
        }

        public Builder withLeadershipExperienceCalculations(List<LeadershipExperienceCalculation> leadershipExperienceCalculations) {
            this.leadershipExperienceCalculations = leadershipExperienceCalculations;
            return this;
        }

        public Builder withPoints(BigDecimal points) {
            this.points = points;
            return this;
        }

        public Builder withDateOfArchival(LocalDate dateOfArchival) {
            this.dateOfArchival = dateOfArchival;
            return this;
        }

        public Calculation build() {
            return new Calculation(this);
        }
    }
}

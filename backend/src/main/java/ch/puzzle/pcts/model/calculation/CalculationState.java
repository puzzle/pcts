package ch.puzzle.pcts.model.calculation;

public enum CalculationState {
    DRAFT(true, true),
    ACTIVE(true, false),
    ARCHIVED(false, false);

    private final boolean updatable;
    private final boolean deletable;

    CalculationState(boolean updatable, boolean deletable) {
        this.updatable = updatable;
        this.deletable = deletable;
    }

    public boolean isUpdatable() {
        return updatable;
    }

    public boolean isDeletable() {
        return deletable;
    }
}
public enum PlanningModel {

    WATERFALL("Waterfall",
            "Phases run strictly one after another. Nothing can be added once work starts. One delivery at the end."),
    INCREMENTAL("Incremental",
            "The project is built in parts. Each increment is designed, built, tested and released, then the next begins."),
    AGILE("Agile",
            "Short sprints, each ending with a review and a release. New sprints can be added as feedback arrives.");

    private final String label;
    private final String description;

    PlanningModel(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    // Turns the text "waterfall" (any capitals) into the model, or null if unknown.
    public static PlanningModel fromText(String text) {
        if (text == null) {
            return null;
        }
        for (PlanningModel model : values()) {
            if (model.name().equalsIgnoreCase(text.trim())) {
                return model;
            }
        }
        return null;
    }
}
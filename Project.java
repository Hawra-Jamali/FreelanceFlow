import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Project implements Comparable<Project> {

    // One stage of the plan, with its own dates and goal.
    // "delivers" is true when the client receives something at the end of it.
    public static class Stage {
        private final String name;
        private final boolean delivers;
        private final LocalDate start;
        private final LocalDate end;
        private final String goal;

        public Stage(String name, boolean delivers, LocalDate start, LocalDate end, String goal) {
            this.name = name;
            this.delivers = delivers;
            this.start = start;
            this.end = end;
            this.goal = goal;
        }

        public String getName() {
            return name;
        }

        public boolean isDelivery() {
            return delivers;
        }

        public LocalDate getStart() {
            return start;
        }

        public LocalDate getEnd() {
            return end;
        }

        public String getGoal() {
            return goal;
        }
    }

    private final int id;
    private final String name;
    private final String clientId;
    private final LocalDate due;
    private final String description;

    private PlanningModel model;       // empty until the project is planned, then locked
    private LocalDate start;           // first day of the plan
    private LocalDate planEnd;         // last day of the plan
    private int cycles;                // increments or sprints planned so far
    private int cycleLength;           // days in each increment or sprint

    private final MyQueue<Stage> pending = new MyQueue<>();    // stages still to do, in order
    private final MyDoublyLinkedList<Stage> finished = new MyDoublyLinkedList<>();
    private int total;

    // A new project has no model yet. The user chooses one and plans it later.
    public Project(int id, String name, String clientId, LocalDate due, String description) {
        this.id = id;
        this.name = name;
        this.clientId = clientId;
        this.due = due;
        this.description = description;
    }

    // ---------- Planning: the chosen model decides how the plan is built ----------

    // Plans the project with ONE model. Returns null on success, or a message
    // explaining why it could not be planned. Once planned, the model is locked.
    //   count        = number of increments or sprints (ignored for Waterfall)
    //   sprintLength = days per sprint (Agile only)
    //   goals        = one goal per phase, increment or sprint (may be null)
    //   days         = length of each of the 5 Waterfall phases (may be null for automatic)
    public String plan(PlanningModel chosen, LocalDate startDate, int count, int sprintLength,
                       String[] goals, int[] days) {
        if (model != null) {
            return "This project is already planned with " + model.getLabel();
        }
        if (chosen == null) {
            return "Choose a planning model first";
        }
        if (startDate == null) {
            return "Start date is missing";
        }
        if (!startDate.isBefore(due)) {
            return "Start date must be before the due date";
        }
        int available = (int) ChronoUnit.DAYS.between(startDate, due) + 1;
        LocalDate cursor = startDate;

        if (chosen == PlanningModel.WATERFALL) {
            int[] lengths = days;
            if (lengths == null || lengths.length == 0) {
                if (available < 5) {
                    return "Waterfall needs at least 5 days before the due date";
                }
                lengths = splitWaterfall(available);
            } else {
                if (lengths.length != 5) {
                    return "Waterfall needs exactly 5 phase lengths";
                }
                for (int d : lengths) {
                    if (d < 1) {
                        return "Every phase needs at least 1 day";
                    }
                }
            }
            String[] names = {"Requirements", "Design", "Development", "Testing", "Delivery"};
            String[] defaults = {
                "Agree the scope and requirements with the client",
                "Design the solution and get approval",
                "Build the deliverables",
                "Test and fix issues",
                "Deliver the final result to the client"
            };
            for (int i = 0; i < 5; i++) {
                addStage(names[i], i == 4, cursor, lengths[i], goalAt(goals, i, defaults[i]));
                cursor = cursor.plusDays(lengths[i]);
            }
            cycles = 1;
            cycleLength = 0;

        } else if (chosen == PlanningModel.INCREMENTAL) {
            int n = clamp(count, 1, 6);
            int firstLength = Math.max(1, available / 10);
            int rest = available - firstLength;
            int length = rest / n;
            if (length < 3) {
                return "Not enough time before the due date for " + n + " increments";
            }
            addStage("Requirements and architecture", false, cursor, firstLength,
                    "Agree the scope and architecture for all increments");
            cursor = cursor.plusDays(firstLength);
            for (int i = 1; i <= n; i++) {
                int thisLength = (i == n) ? rest - length * (n - 1) : length; // last one takes the remainder
                addIncrement(i, cursor, thisLength, goalAt(goals, i - 1, "Deliver increment " + i));
                cursor = cursor.plusDays(thisLength);
            }
            cycles = n;
            cycleLength = length;

        } else {
            int n = clamp(count, 1, 6);
            int sprint = sprintLength <= 0 ? 14 : clamp(sprintLength, 2, 30);
            addStage("Product backlog", false, cursor, 3, "Write and prioritise the product backlog");
            cursor = cursor.plusDays(3);
            for (int i = 1; i <= n; i++) {
                addSprint(i, cursor, sprint, goalAt(goals, i - 1, "Complete sprint " + i + " goals"));
                cursor = cursor.plusDays(sprint);
            }
            cycles = n;
            cycleLength = sprint;
        }

        model = chosen;
        start = startDate;
        return null;
    }

    // Waterfall default: split the available days by weight (15, 20, 35, 20, 10 percent).
    private static int[] splitWaterfall(int available) {
        int[] weights = {15, 20, 35, 20, 10};
        int[] lengths = new int[5];
        int used = 0;
        for (int i = 0; i < 4; i++) {
            lengths[i] = Math.max(1, available * weights[i] / 100);
            used += lengths[i];
        }
        lengths[4] = Math.max(1, available - used); // delivery takes whatever is left
        return lengths;
    }

    private void addIncrement(int number, LocalDate from, int length, String goal) {
        int design = Math.max(1, length * 30 / 100);
        int build = Math.max(1, length * 50 / 100);
        int test = Math.max(1, length - design - build);
        addStage("Increment " + number + ": Design", false, from, design, goal);
        addStage("Increment " + number + ": Build", false, from.plusDays(design), build, goal);
        addStage("Increment " + number + ": Test and release", true, from.plusDays(design + build), test, goal);
    }

    private void addSprint(int number, LocalDate from, int length, String goal) {
        int review = Math.max(1, length / 5);
        int build = Math.max(1, length - review);
        addStage("Sprint " + number + ": Plan and build", false, from, build, goal);
        addStage("Sprint " + number + ": Review and release", true, from.plusDays(build), review, goal);
    }

    private void addStage(String stageName, boolean delivers, LocalDate from, int length, String goal) {
        LocalDate to = from.plusDays(length - 1);
        pending.enqueue(new Stage(stageName, delivers, from, to, goal));
        planEnd = to;
        total++;
    }

    private static String goalAt(String[] goals, int index, String fallback) {
        if (goals != null && index < goals.length && goals[index] != null && !goals[index].trim().isEmpty()) {
            return goals[index].trim();
        }
        return fallback;
    }

    private static int clamp(int value, int low, int high) {
        return Math.max(low, Math.min(value, high));
    }

    // ---------- Working with the plan ----------

    // The stage being worked on now, or null when there is none. O(1).
    public Stage currentStage() {
        return pending.peek();
    }

    // Finishes the current stage and returns it, or null if none is left. O(1).
    public Stage completeCurrentStage() {
        Stage stage = pending.dequeue();
        if (stage != null) {
            finished.addLast(stage);
        }
        return stage;
    }

    // Waterfall plans are frozen once created. The other models can grow. O(1).
    public boolean canAddCycle() {
        return model != null && model != PlanningModel.WATERFALL && cycles < 12;
    }

    // Adds one more increment or sprint after the last stage. Returns false if not allowed.
    public boolean addCycle(String goal) {
        if (!canAddCycle()) {
            return false;
        }
        cycles++;
        LocalDate from = planEnd.plusDays(1);
        if (model == PlanningModel.INCREMENTAL) {
            addIncrement(cycles, from, cycleLength, goalAt(new String[] {goal}, 0, "Deliver increment " + cycles));
        } else {
            addSprint(cycles, from, cycleLength, goalAt(new String[] {goal}, 0, "Complete sprint " + cycles + " goals"));
        }
        return true;
    }

    public boolean isPlanned() {
        return model != null;
    }

    public boolean isFinished() {
        return model != null && pending.isEmpty();
    }

    public int getTotalStages() {
        return total;
    }

    public int getDoneStages() {
        return finished.size();
    }

    // Whole-number percentage of THIS project's stages completed.
    public int getProgressPercent() {
        if (total == 0) {
            return 0;
        }
        return (finished.size() * 100) / total;
    }

    // How many deliveries the client has received so far. O(n).
    public int getDeliveries() {
        int count = 0;
        MyDoublyLinkedList.Node<Stage> node = finished.getHead();
        while (node != null) {
            if (node.getData().isDelivery()) {
                count++;
            }
            node = node.next;
        }
        return count;
    }

    // Stages already completed, oldest first. O(n).
    public Stage[] getFinishedStages() {
        Stage[] result = new Stage[finished.size()];
        MyDoublyLinkedList.Node<Stage> node = finished.getHead();
        int i = 0;
        while (node != null) {
            result[i] = node.getData();
            i++;
            node = node.next;
        }
        return result;
    }

    // Stages still to do, in order. A queue cannot be read without removing items,
    // so each stage is taken from the front and put back at the end. O(n).
    public Stage[] getPendingStages() {
        int count = pending.size();
        Stage[] result = new Stage[count];
        for (int i = 0; i < count; i++) {
            Stage stage = pending.dequeue();
            result[i] = stage;
            pending.enqueue(stage);
        }
        return result;
    }

    // ---------- Used when loading a saved project ----------

    public void restorePlan(PlanningModel savedModel, LocalDate savedStart, int savedCycles, int savedLength) {
        model = savedModel;
        start = savedStart;
        cycles = savedCycles;
        cycleLength = savedLength;
    }

    public void restoreStage(Stage stage, boolean done) {
        if (done) {
            finished.addLast(stage);
        } else {
            pending.enqueue(stage);
        }
        planEnd = stage.getEnd();
        total++;
    }

    // ---------- Simple getters ----------

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getClientId() {
        return clientId;
    }

    public PlanningModel getModel() {
        return model;
    }

    public LocalDate getDue() {
        return due;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getStart() {
        return start;
    }

    public LocalDate getPlanEnd() {
        return planEnd;
    }

    public int getCycles() {
        return cycles;
    }

    public int getCycleLength() {
        return cycleLength;
    }

    // Projects are ordered by due date. The ID breaks ties.
    @Override
    public int compareTo(Project other) {
        int byDate = this.due.compareTo(other.due);
        if (byDate != 0) {
            return byDate;
        }
        return Integer.compare(this.id, other.id);
    }

    // ================= TESTING ONLY =================

    private static void show(Project p) {
        Stage[] stages = p.getPendingStages();
        for (Stage s : stages) {
            System.out.println("  " + s.getName() + " | " + s.getStart() + " to " + s.getEnd());
        }
    }

    // Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        LocalDate due = LocalDate.of(2026, 12, 31);

        // A new project has no model and no progress
        Project p = new Project(1, "Brand video", "C101", due, "");
        System.out.println("New project: planned = " + p.isPlanned() + ", progress = "
                + p.getProgressPercent() + "%, current = " + p.currentStage());

        // Waterfall, automatic dates (28 days: 4, 5, 9, 5, 5)
        System.out.println("Plan: " + p.plan(PlanningModel.WATERFALL, LocalDate.of(2026, 12, 4), 0, 0, null, null));
        show(p);
        System.out.println("Locked: " + p.plan(PlanningModel.AGILE, LocalDate.of(2026, 12, 4), 2, 14, null, null));
        System.out.println("Waterfall can grow: " + p.canAddCycle() + ", ends " + p.getPlanEnd());
        p.completeCurrentStage();
        p.completeCurrentStage();
        System.out.println("Progress after 2 phases: " + p.getProgressPercent() + "%, now = " + p.currentStage().getName());

        // Waterfall, the user sets the lengths
        Project w2 = new Project(2, "Logo", "C101", due, "");
        System.out.println("Bad lengths: " + w2.plan(PlanningModel.WATERFALL, LocalDate.of(2026, 12, 20), 0, 0, null, new int[] {1, 2}));
        System.out.println("Zero day phase: " + w2.plan(PlanningModel.WATERFALL, LocalDate.of(2026, 12, 20), 0, 0, null, new int[] {2, 0, 2, 2, 2}));
        System.out.println("Custom plan: " + w2.plan(PlanningModel.WATERFALL, LocalDate.of(2026, 12, 20), 0, 0,
                new String[] {"Meet the client"}, new int[] {2, 2, 3, 2, 1}));
        System.out.println("First goal: " + w2.currentStage().getGoal() + " | ends " + w2.getPlanEnd());

        // Incremental
        Project inc = new Project(3, "Course", "C102", due, "");
        System.out.println("Too little time: " + new Project(9, "x", "C1", LocalDate.of(2026, 12, 10), "")
                .plan(PlanningModel.INCREMENTAL, LocalDate.of(2026, 12, 1), 6, 0, null, null));
        System.out.println("Plan: " + inc.plan(PlanningModel.INCREMENTAL, LocalDate.of(2026, 12, 1), 3, 0,
                new String[] {"Intro", "Main lessons", "Final project"}, null));
        show(inc);
        System.out.println("Goal of increment 2: " + inc.getPendingStages()[5].getGoal());
        System.out.println("Add increment: " + inc.addCycle("Bonus content") + ", stages " + inc.getTotalStages()
                + ", last starts " + inc.getPendingStages()[inc.getTotalStages() - 1].getStart());

        // Agile
        Project ag = new Project(4, "Reels", "C103", due, "");
        System.out.println("Plan: " + ag.plan(PlanningModel.AGILE, LocalDate.of(2026, 12, 1), 2, 14, null, null));
        show(ag);
        System.out.println("Add sprint: " + ag.addCycle(""));
        System.out.println("Last stage: " + ag.getPendingStages()[ag.getTotalStages() - 1].getName()
                + " ends " + ag.getPlanEnd());

        // Errors
        System.out.println("No model: " + new Project(5, "y", "C1", due, "").plan(null, LocalDate.of(2026, 12, 1), 2, 14, null, null));
        System.out.println("Start after due: " + new Project(6, "z", "C1", due, "")
                .plan(PlanningModel.AGILE, LocalDate.of(2027, 1, 5), 2, 14, null, null));
    }
}
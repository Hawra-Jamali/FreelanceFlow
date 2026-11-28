import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class FreelanceService {

    // ---------- Undo / redo support ----------

    private enum ActionType {
        ADD_CLIENT, ADD_TASK, DELETE_TASK, COMPLETE_TASK, ADD_MEETING, CANCEL_MEETING
    }

    // One recorded change. It holds what is needed to reverse or repeat it.
    private static class Action {
        ActionType type;
        Client client;
        Task task;
        Meeting meeting;

        Action(ActionType type, Client client, Task task, Meeting meeting) {
            this.type = type;
            this.client = client;
            this.task = task;
            this.meeting = meeting;
        }
    }

    // ---------- All data lives in our own structures ----------

    private final MyHashMap<Client> clients = new MyHashMap<>();
    private final MyDoublyLinkedList<Task> allTasks = new MyDoublyLinkedList<>();
    private final MyHashMap<MyDoublyLinkedList.Node<Task>> taskIndex = new MyHashMap<>();
    private final MyAVLTree<Task> pendingTasks = new MyAVLTree<>();
    private final MyAVLTree<Meeting> calendar = new MyAVLTree<>();
    private final MyHashMap<Meeting> meetingIndex = new MyHashMap<>();
    private final MyHashMap<Project> projects = new MyHashMap<>();
    private final MyAVLTree<Project> projectsByDue = new MyAVLTree<>();
    private MyStack<Action> undoStack = new MyStack<>();
    private MyStack<Action> redoStack = new MyStack<>();
    private int nextTaskId = 1;
    private int nextMeetingId = 1;
    private int nextProjectId = 1;

    private void record(Action action) {
        undoStack.push(action);
        redoStack = new MyStack<>(); // a new change clears the redo history
    }

    // ---------- Basic operations that do NOT record (used by undo/redo too) ----------

    private void insertTask(Task task) {
        MyDoublyLinkedList.Node<Task> node = allTasks.addLast(task);
        taskIndex.put(String.valueOf(task.getId()), node);
        if (!task.isDone()) {
            pendingTasks.insert(task);
        }
    }

    private void removeTask(Task task) {
        MyDoublyLinkedList.Node<Task> node = taskIndex.remove(String.valueOf(task.getId()));
        allTasks.remove(node);
        pendingTasks.delete(task);
    }

    private void setDone(Task task, boolean done) {
        task.setDone(done);
        task.setCompletedOn(done ? LocalDate.now() : null);
        if (done) {
            pendingTasks.delete(task);
        } else {
            pendingTasks.insert(task);
        }
    }

    private void insertMeeting(Meeting meeting) {
        calendar.insert(meeting);
        meetingIndex.put(String.valueOf(meeting.getId()), meeting);
    }

    private void removeMeeting(Meeting meeting) {
        calendar.delete(meeting);
        meetingIndex.remove(String.valueOf(meeting.getId()));
    }

    // ---------- Clients ----------

    // Returns the new client, or null if the ID is taken or the input is empty.
    public Client addClient(String id, String name, String email) {
        if (id == null || id.isEmpty() || name == null || name.isEmpty() || clients.containsKey(id)) {
            return null;
        }
        Client client = new Client(id, name, email);
        clients.put(id, client);
        record(new Action(ActionType.ADD_CLIENT, client, null, null));
        return client;
    }

    // O(1) on average.
    public Client findClient(String id) {
        return clients.get(id);
    }

    // All clients A-Z. O(n log n) because of Merge Sort.
    public Client[] listClients() {
        MyDoublyLinkedList<Client> list = clients.values();
        Client[] result = new Client[list.size()];
        MyDoublyLinkedList.Node<Client> node = list.getHead();
        int i = 0;
        while (node != null) {
            result[i] = node.getData();
            i++;
            node = node.next;
        }
        MyMergeSort.sort(result);
        return result;
    }

    // ---------- Tasks ----------

    // Returns the new task, or null if the client does not exist or input is invalid.
    public Task addTask(String title, String clientId, LocalDate deadline) {
        if (title == null || title.isEmpty() || deadline == null || !clients.containsKey(clientId)) {
            return null;
        }
        Task task = new Task(nextTaskId, title, clientId, deadline);
        nextTaskId++;
        insertTask(task);
        record(new Action(ActionType.ADD_TASK, null, task, null));
        return task;
    }

    // Marks a task finished. False if it does not exist or is already done.
    public boolean completeTask(int id) {
        MyDoublyLinkedList.Node<Task> node = taskIndex.get(String.valueOf(id));
        if (node == null || node.getData().isDone()) {
            return false;
        }
        Task task = node.getData();
        setDone(task, true);
        record(new Action(ActionType.COMPLETE_TASK, null, task, null));
        return true;
    }

    // Deletes a task completely. O(1) to find and unlink, O(log n) to leave the tree.
    public boolean deleteTask(int id) {
        MyDoublyLinkedList.Node<Task> node = taskIndex.get(String.valueOf(id));
        if (node == null) {
            return false;
        }
        Task task = node.getData();
        removeTask(task);
        record(new Action(ActionType.DELETE_TASK, null, task, null));
        return true;
    }

    // The most urgent unfinished task, or null. O(log n).
    public Task nextTask() {
        return pendingTasks.findMin();
    }

    // Unfinished tasks, earliest deadline first. O(n).
    public Task[] listPendingTasks() {
        return toTaskArray(pendingTasks.toList());
    }

    // Every task in the order it was added. O(n).
    public Task[] listAllTasks() {
        return toTaskArray(allTasks);
    }

    private Task[] toTaskArray(MyDoublyLinkedList<Task> list) {
        Task[] result = new Task[list.size()];
        MyDoublyLinkedList.Node<Task> node = list.getHead();
        int i = 0;
        while (node != null) {
            result[i] = node.getData();
            i++;
            node = node.next;
        }
        return result;
    }

    // ---------- Meetings ----------

    // True if a meeting from start to end would overlap an existing one. O(log n).
    public boolean wouldClash(LocalDateTime start, LocalDateTime end) {
        return Meeting.hasClash(calendar, start, end);
    }

    // Returns the new meeting, or null if invalid or it clashes.
    public Meeting scheduleMeeting(String title, String clientId, LocalDateTime start, LocalDateTime end) {
        if (title == null || title.isEmpty() || start == null || end == null
                || !end.isAfter(start) || !clients.containsKey(clientId)) {
            return null;
        }
        if (wouldClash(start, end)) {
            return null;
        }
        Meeting meeting = new Meeting(nextMeetingId, title, clientId, start, end);
        nextMeetingId++;
        insertMeeting(meeting);
        record(new Action(ActionType.ADD_MEETING, null, null, meeting));
        return meeting;
    }

    public boolean cancelMeeting(int id) {
        Meeting meeting = meetingIndex.get(String.valueOf(id));
        if (meeting == null) {
            return false;
        }
        removeMeeting(meeting);
        record(new Action(ActionType.CANCEL_MEETING, null, null, meeting));
        return true;
    }

    // All meetings, earliest first. O(n).
    public Meeting[] listMeetings() {
        MyDoublyLinkedList<Meeting> list = calendar.toList();
        Meeting[] result = new Meeting[list.size()];
        MyDoublyLinkedList.Node<Meeting> node = list.getHead();
        int i = 0;
        while (node != null) {
            result[i] = node.getData();
            i++;
            node = node.next;
        }
        return result;
    }

    // ---------- Weekly chart ----------

    // How many tasks were finished on each of the "days" days starting at firstDay. O(n).
    public int[] completedPerDay(LocalDate firstDay, int days) {
        int[] counts = new int[days];
        MyDoublyLinkedList.Node<Task> node = allTasks.getHead();
        while (node != null) {
            LocalDate when = node.getData().getCompletedOn();
            if (when != null) {
                long index = when.toEpochDay() - firstDay.toEpochDay();
                if (index >= 0 && index < days) {
                    counts[(int) index]++;
                }
            }
            node = node.next;
        }
        return counts;
    }

    // ---------- Projects (each follows ONE planning model, chosen later). Not covered by undo. ----------

    private void insertProject(Project project) {
        projects.put(String.valueOf(project.getId()), project);
        projectsByDue.insert(project);
    }

    // Creates an UNPLANNED project: no model, no stages, 0% progress.
    // Returns null if the name is empty, the due date is missing or the client does not exist.
    public Project createProject(String name, String clientId, LocalDate due, String description) {
        if (name == null || name.trim().isEmpty() || due == null || !clients.containsKey(clientId)) {
            return null;
        }
        Project project = new Project(nextProjectId, name.trim(), clientId, due,
                description == null ? "" : description);
        nextProjectId++;
        insertProject(project);
        return project;
    }

    // Plans a project with ONE model. Returns null on success, or a message saying why not.
    // Once planned, the model is locked (Project.plan refuses a second call).
    public String planProject(int id, PlanningModel model, LocalDate startDate, int count,
                              int sprintLength, String[] goals, int[] days) {
        Project project = findProject(id);
        if (project == null) {
            return "Project not found";
        }
        // Waterfall is fixed: the phases the user typed must fit before the due date.
        if (!project.isPlanned() && model == PlanningModel.WATERFALL && days != null && days.length == 5
                && startDate != null && startDate.isBefore(project.getDue())) {
            int sum = 0;
            boolean allValid = true;
            for (int d : days) {
                if (d < 1) {
                    allValid = false;
                }
                sum += d;
            }
            long available = ChronoUnit.DAYS.between(startDate, project.getDue()) + 1;
            if (allValid && sum > available) {
                return "The phases add up to " + sum + " days, but only " + available
                        + " days are left before the due date";
            }
        }
        return project.plan(model, startDate, count, sprintLength, goals, days);
    }

    // O(1) on average.
    public Project findProject(int id) {
        return projects.get(String.valueOf(id));
    }

    // All projects, earliest due date first. O(n), because the AVL tree is already sorted.
    public Project[] listProjects() {
        MyDoublyLinkedList<Project> list = projectsByDue.toList();
        Project[] result = new Project[list.size()];
        MyDoublyLinkedList.Node<Project> node = list.getHead();
        int i = 0;
        while (node != null) {
            result[i] = node.getData();
            i++;
            node = node.next;
        }
        return result;
    }

    // Finishes the current stage of a project and returns it, or null
    // (unknown project, not planned yet, or already finished). O(1).
    public Project.Stage advanceProject(int id) {
        Project project = findProject(id);
        if (project == null) {
            return null;
        }
        return project.completeCurrentStage();
    }

    // Adds an increment or sprint. False for Waterfall, an unplanned or unknown project.
    public boolean addProjectCycle(int id, String goal) {
        Project project = findProject(id);
        if (project == null) {
            return false;
        }
        return project.addCycle(goal);
    }

    // O(log n) to leave the tree.
    public boolean deleteProject(int id) {
        Project project = findProject(id);
        if (project == null) {
            return false;
        }
        projectsByDue.delete(project);
        projects.remove(String.valueOf(id));
        return true;
    }

    // ---------- Undo and redo ----------

    // Reverses the latest change. Returns a message, or null if nothing to undo.
    public String undo() {
        Action a = undoStack.pop();
        if (a == null) {
            return null;
        }
        String message;
        switch (a.type) {
            case ADD_CLIENT:
                clients.remove(a.client.getId());
                message = "Undid: added client " + a.client.getName();
                break;
            case ADD_TASK:
                removeTask(a.task);
                message = "Undid: added task " + a.task.getTitle();
                break;
            case DELETE_TASK:
                insertTask(a.task);
                message = "Undid: deleted task " + a.task.getTitle();
                break;
            case COMPLETE_TASK:
                setDone(a.task, false);
                message = "Undid: completed task " + a.task.getTitle();
                break;
            case ADD_MEETING:
                removeMeeting(a.meeting);
                message = "Undid: scheduled meeting " + a.meeting.getTitle();
                break;
            case CANCEL_MEETING:
                insertMeeting(a.meeting);
                message = "Undid: cancelled meeting " + a.meeting.getTitle();
                break;
            default:
                message = "Nothing changed";
                break;
        }
        redoStack.push(a);
        return message;
    }

    // Repeats the change that was just undone. Returns a message, or null.
    public String redo() {
        Action a = redoStack.pop();
        if (a == null) {
            return null;
        }
        String message;
        switch (a.type) {
            case ADD_CLIENT:
                clients.put(a.client.getId(), a.client);
                message = "Redid: added client " + a.client.getName();
                break;
            case ADD_TASK:
                insertTask(a.task);
                message = "Redid: added task " + a.task.getTitle();
                break;
            case DELETE_TASK:
                removeTask(a.task);
                message = "Redid: deleted task " + a.task.getTitle();
                break;
            case COMPLETE_TASK:
                setDone(a.task, true);
                message = "Redid: completed task " + a.task.getTitle();
                break;
            case ADD_MEETING:
                insertMeeting(a.meeting);
                message = "Redid: scheduled meeting " + a.meeting.getTitle();
                break;
            case CANCEL_MEETING:
                removeMeeting(a.meeting);
                message = "Redid: cancelled meeting " + a.meeting.getTitle();
                break;
            default:
                message = "Nothing changed";
                break;
        }
        undoStack.push(a);
        return message;
    }

    // ---------- Saving and loading (plain text file) ----------
    // Each line is one record. Fields are separated by a tab character.
    // Undo and redo history is not saved: it starts empty after a restart.

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\') {
                sb.append("\\\\");
            } else if (c == '\t') {
                sb.append("\\t");
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String unescape(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                i++;
                char next = text.charAt(i);
                if (next == 't') {
                    sb.append('\t');
                } else if (next == 'n') {
                    sb.append('\n');
                } else if (next == 'r') {
                    sb.append('\r');
                } else {
                    sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static void appendStage(StringBuilder sb, int projectId, Project.Stage stage, boolean done) {
        sb.append("STAGE\t").append(projectId).append("\t")
                .append(escape(stage.getName())).append("\t")
                .append(stage.isDelivery()).append("\t")
                .append(stage.getStart()).append("\t")
                .append(stage.getEnd()).append("\t")
                .append(escape(stage.getGoal())).append("\t")
                .append(done).append("\n");
    }

    // Writes everything to a file. Returns true if it worked. O(n).
    public boolean saveToFile(String fileName) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("NEXT\t").append(nextTaskId).append("\t").append(nextMeetingId)
                    .append("\t").append(nextProjectId).append("\n");

            Client[] clientList = listClients();
            for (Client c : clientList) {
                sb.append("CLIENT\t").append(escape(c.getId())).append("\t")
                        .append(escape(c.getName())).append("\t")
                        .append(escape(c.getEmail())).append("\n");
            }

            Task[] taskList = listAllTasks();
            for (Task t : taskList) {
                sb.append("TASK\t").append(t.getId()).append("\t")
                        .append(escape(t.getTitle())).append("\t")
                        .append(escape(t.getClientId())).append("\t")
                        .append(t.getDeadline()).append("\t")
                        .append(t.isDone()).append("\t")
                        .append(t.getCompletedOn() == null ? "" : t.getCompletedOn().toString()).append("\n");
            }

            Meeting[] meetingList = listMeetings();
            for (Meeting m : meetingList) {
                sb.append("MEETING\t").append(m.getId()).append("\t")
                        .append(escape(m.getTitle())).append("\t")
                        .append(escape(m.getClientId())).append("\t")
                        .append(m.getStart()).append("\t")
                        .append(m.getEnd()).append("\n");
            }

            // PROJECT: id, name, client, due, description, model (empty if not planned),
            //          start, cycles, cycle length
            // STAGE:   project id, name, delivers, start, end, goal, done
            // Finished stages are written first, so loading them in order restores the queue.
            Project[] projectList = listProjects();
            for (Project p : projectList) {
                sb.append("PROJECT\t").append(p.getId()).append("\t")
                        .append(escape(p.getName())).append("\t")
                        .append(escape(p.getClientId())).append("\t")
                        .append(p.getDue()).append("\t")
                        .append(escape(p.getDescription())).append("\t")
                        .append(p.getModel() == null ? "" : p.getModel().name()).append("\t")
                        .append(p.getStart() == null ? "" : p.getStart().toString()).append("\t")
                        .append(p.getCycles()).append("\t")
                        .append(p.getCycleLength()).append("\n");
                for (Project.Stage stage : p.getFinishedStages()) {
                    appendStage(sb, p.getId(), stage, true);
                }
                for (Project.Stage stage : p.getPendingStages()) {
                    appendStage(sb, p.getId(), stage, false);
                }
            }

            // Write to a temporary file first, so a crash never leaves a half-written file.
            Path target = Path.of(fileName);
            Path temp = Path.of(fileName + ".tmp");
            Files.writeString(temp, sb.toString(), StandardCharsets.UTF_8);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    // Reads the file back. Returns false if the file is missing or damaged. O(n log n).
    public boolean loadFromFile(String fileName) {
        try {
            Path path = Path.of(fileName);
            if (!Files.exists(path)) {
                return false;
            }
            String text = Files.readString(path, StandardCharsets.UTF_8);
            String[] lines = text.split("\n");
            for (String line : lines) {
                if (line.isEmpty()) {
                    continue;
                }
                String[] f = line.split("\t", -1);
                if (f[0].equals("NEXT")) {
                    nextTaskId = Integer.parseInt(f[1]);
                    nextMeetingId = Integer.parseInt(f[2]);
                    if (f.length > 3) {
                        nextProjectId = Integer.parseInt(f[3]);
                    }
                } else if (f[0].equals("CLIENT")) {
                    String id = unescape(f[1]);
                    clients.put(id, new Client(id, unescape(f[2]), unescape(f[3])));
                } else if (f[0].equals("TASK")) {
                    Task task = new Task(Integer.parseInt(f[1]), unescape(f[2]),
                            unescape(f[3]), LocalDate.parse(f[4]));
                    task.setDone(f[5].equals("true"));
                    if (f.length > 6 && !f[6].isEmpty()) {
                        task.setCompletedOn(LocalDate.parse(f[6]));
                    }
                    insertTask(task);
                } else if (f[0].equals("MEETING")) {
                    insertMeeting(new Meeting(Integer.parseInt(f[1]), unescape(f[2]),
                            unescape(f[3]), LocalDateTime.parse(f[4]), LocalDateTime.parse(f[5])));
                } else if (f[0].equals("PROJECT")) {
                    // Older save files had the model in this position. They are skipped.
                    if (f.length >= 10 && PlanningModel.fromText(f[4]) == null) {
                        Project project = new Project(Integer.parseInt(f[1]), unescape(f[2]), unescape(f[3]),
                                LocalDate.parse(f[4]), unescape(f[5]));
                        PlanningModel savedModel = PlanningModel.fromText(f[6]);
                        if (savedModel != null) {
                            project.restorePlan(savedModel, LocalDate.parse(f[7]),
                                    Integer.parseInt(f[8]), Integer.parseInt(f[9]));
                        }
                        insertProject(project);
                    }
                } else if (f[0].equals("STAGE") && f.length >= 8) {
                    Project project = findProject(Integer.parseInt(f[1]));
                    if (project != null) {
                        Project.Stage stage = new Project.Stage(unescape(f[2]), f[3].equals("true"),
                                LocalDate.parse(f[4]), LocalDate.parse(f[5]), unescape(f[6]));
                        project.restoreStage(stage, f[7].equals("true"));
                    }
                }
            }
            undoStack = new MyStack<>();
            redoStack = new MyStack<>();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ================= TESTING ONLY =================

    private static LocalDateTime at(int hour) {
        return LocalDateTime.of(2026, 11, 10, hour, 0);
    }

    // Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        FreelanceService app = new FreelanceService();

        // Clients
        app.addClient("C101", "Sara Khan", "sara@mail.com");
        app.addClient("C102", "Ali Raza", "ali@mail.com");
        System.out.println("Duplicate client: " + app.addClient("C101", "Other", "o@mail.com"));
        System.out.println("Clients A-Z: " + app.listClients()[0].getName() + ", " + app.listClients()[1].getName());

        // Tasks
        Task t1 = app.addTask("Edit video", "C101", LocalDate.of(2026, 11, 20));
        Task t2 = app.addTask("Render clip", "C102", LocalDate.of(2026, 11, 12));
        app.addTask("Client call", "C101", LocalDate.of(2026, 11, 15));
        System.out.println("Task for missing client: " + app.addTask("Ghost", "C999", LocalDate.of(2026, 11, 30)));
        System.out.println("Next task: " + app.nextTask());

        app.completeTask(t2.getId());
        System.out.println("After completing it, next: " + app.nextTask());
        System.out.println("Complete twice: " + app.completeTask(t2.getId()));

        System.out.println("Undo -> " + app.undo());
        System.out.println("Next task again: " + app.nextTask());
        System.out.println("Redo -> " + app.redo());
        System.out.println("Next after redo: " + app.nextTask());

        app.deleteTask(t1.getId());
        System.out.println("Pending after delete: " + app.listPendingTasks().length
                + ", all tasks: " + app.listAllTasks().length);
        System.out.println("Undo -> " + app.undo());
        System.out.println("Pending after undo: " + app.listPendingTasks().length);

        // Meetings
        app.scheduleMeeting("Client call", "C101", at(9), at(10));
        app.scheduleMeeting("Review", "C102", at(11), at(12));
        System.out.println("Clashing meeting: " + app.scheduleMeeting("Oops", "C101", at(9), at(11)));
        System.out.println("Back-to-back meeting: " + (app.scheduleMeeting("Chat", "C101", at(10), at(11)) != null));
        System.out.println("Meetings: " + app.listMeetings().length);

        // Projects: created without a model, planned later with ONE model
        Project wf = app.createProject("Brand video", "C101", LocalDate.of(2026, 12, 20), "");
        System.out.println("New project: model = " + wf.getModel() + ", planned = " + wf.isPlanned()
                + ", progress = " + wf.getProgressPercent() + "%");
        System.out.println("Project for missing client: " + app.createProject("Ghost", "C999",
                LocalDate.of(2026, 12, 5), ""));
        System.out.println("Advance before planning: " + app.advanceProject(wf.getId()));
        System.out.println("Plan unknown project: " + app.planProject(99, PlanningModel.AGILE,
                LocalDate.of(2026, 12, 1), 2, 14, null, null));
        System.out.println("Plan Waterfall: " + app.planProject(wf.getId(), PlanningModel.WATERFALL,
                LocalDate.of(2026, 12, 1), 0, 0, null, null));
        System.out.println("Plan again with Agile: " + app.planProject(wf.getId(), PlanningModel.AGILE,
                LocalDate.of(2026, 12, 1), 2, 14, null, null));
        app.advanceProject(wf.getId());
        app.advanceProject(wf.getId());
        System.out.println("Waterfall progress: " + app.findProject(wf.getId()).getProgressPercent() + "%");
        System.out.println("Add cycle to Waterfall: " + app.addProjectCycle(wf.getId(), "More"));

        Project logo = app.createProject("Logo", "C101", LocalDate.of(2026, 12, 10), "");
        System.out.println("Phases too long: " + app.planProject(logo.getId(), PlanningModel.WATERFALL,
                LocalDate.of(2026, 12, 5), 0, 0, null, new int[] {3, 3, 3, 3, 3}));
        System.out.println("Still unplanned after the error: " + !logo.isPlanned());

        Project ic = app.createProject("Course videos", "C102", LocalDate.of(2026, 12, 31), "");
        System.out.println("Plan Incremental: " + app.planProject(ic.getId(), PlanningModel.INCREMENTAL,
                LocalDate.of(2026, 12, 1), 2, 0, new String[] {"Intro", "Main"}, null)
                + ", stages = " + ic.getTotalStages());
        System.out.println("Add increment: " + app.addProjectCycle(ic.getId(), "Bonus")
                + ", stages now " + ic.getTotalStages());
        System.out.println("Projects by due date: " + app.listProjects()[0].getName()
                + ", " + app.listProjects()[1].getName() + ", " + app.listProjects()[2].getName());
        System.out.println("Delete project: " + app.deleteProject(wf.getId())
                + ", projects left: " + app.listProjects().length);

        // Undo everything
        int undone = 0;
        while (app.undo() != null) {
            undone++;
        }
        System.out.println("Undone changes: " + undone);
        System.out.println("After undo-all: clients = " + app.listClients().length
                + ", tasks = " + app.listAllTasks().length
                + ", meetings = " + app.listMeetings().length);
        System.out.println("Redo one step -> " + app.redo());
        app.addClient("C200", "New Client", "n@mail.com");
        System.out.println("Redo after a new change: " + app.redo());

        // Saving and loading
        String testFile = "freelanceflow-test.txt";
        FreelanceService saved = new FreelanceService();
        saved.addClient("C1", "Tab\tName", "a@mail.com");
        saved.addClient("C2", "Zed", "");
        Task a = saved.addTask("Write\nreport", "C1", LocalDate.of(2026, 12, 5));
        saved.addTask("Send invoice", "C2", LocalDate.of(2026, 12, 1));
        saved.completeTask(a.getId());
        saved.scheduleMeeting("Review", "C1", at(9), at(10));
        Project sp = saved.createProject("Promo", "C1", LocalDate.of(2026, 12, 20), "Line1\nLine2");
        saved.planProject(sp.getId(), PlanningModel.INCREMENTAL, LocalDate.of(2026, 12, 1), 2, 0,
                new String[] {"Goal A", "Goal B"}, null);
        saved.advanceProject(sp.getId());
        saved.advanceProject(sp.getId());
        saved.addProjectCycle(sp.getId(), "More");
        saved.createProject("Brand", "C2", LocalDate.of(2026, 12, 1), "");
        int[] chart = saved.completedPerDay(LocalDate.now(), 7);
        System.out.println("Finished today (chart): " + chart[0] + ", rest of week: " + chart[1]);
        System.out.println("Saved: " + saved.saveToFile(testFile));

        FreelanceService loaded = new FreelanceService();
        System.out.println("Loaded: " + loaded.loadFromFile(testFile));
        System.out.println("Undo history after load: " + loaded.undo());
        System.out.println("Clients: " + loaded.listClients().length
                + ", tasks: " + loaded.listAllTasks().length
                + ", pending: " + loaded.listPendingTasks().length
                + ", meetings: " + loaded.listMeetings().length);
        System.out.println("Next task: " + loaded.nextTask());
        System.out.println("Special characters kept: " + loaded.findClient("C1").getName().equals("Tab\tName")
                + ", " + loaded.listAllTasks()[0].getTitle().equals("Write\nreport"));
        System.out.println("Empty email kept: " + loaded.findClient("C2").getEmail().isEmpty());
        Project[] lp = loaded.listProjects();
        System.out.println("Projects: " + lp.length + ", first by due = " + lp[0].getName());
        System.out.println("Brand (never planned): planned = " + lp[0].isPlanned() + ", progress = "
                + lp[0].getProgressPercent() + "%");
        System.out.println("Promo: " + lp[1].getModel().getLabel() + ", " + lp[1].getDoneStages() + " of "
                + lp[1].getTotalStages() + " stages, now = " + lp[1].currentStage().getName());
        System.out.println("Plan dates kept: " + lp[1].getStart().equals(sp.getStart())
                + ", " + lp[1].getPlanEnd().equals(sp.getPlanEnd()));
        System.out.println("Goal kept: " + lp[1].getFinishedStages()[1].getGoal()
                + ", delivery count kept: " + (lp[1].getDeliveries() == sp.getDeliveries()));
        System.out.println("Model still locked after load: " + lp[1].plan(PlanningModel.AGILE,
                LocalDate.of(2026, 12, 2), 2, 14, null, null));
        System.out.println("Description kept: " + lp[1].getDescription().equals("Line1\nLine2"));
        System.out.println("Completed date kept: " + loaded.listAllTasks()[0].getCompletedOn().equals(LocalDate.now()));
        System.out.println("Clash still detected: " + loaded.wouldClash(at(9), at(10)));
        Task fresh = loaded.addTask("New task", "C1", LocalDate.of(2026, 12, 9));
        System.out.println("New task id continues: " + fresh.getId());
        Project freshProject = loaded.createProject("New", "C1", LocalDate.of(2026, 12, 9), "");
        System.out.println("New project id continues: " + freshProject.getId());
        System.out.println("Missing file: " + new FreelanceService().loadFromFile("no-such-file.txt"));
        new java.io.File(testFile).delete();
    }
}
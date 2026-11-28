import java.time.LocalDate;

public class Task implements Comparable<Task> {
    private final int id;
    private String title;
    private String clientId;
    private LocalDate deadline;
    private boolean done;
    private LocalDate completedOn; // the day it was finished, or null

    public Task(int id, String title, String clientId, LocalDate deadline) {
        this.id = id;
        this.title = title;
        this.clientId = clientId;
        this.deadline = deadline;
        this.done = false;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getClientId() {
        return clientId;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }

    public LocalDate getCompletedOn() {
        return completedOn;
    }

    public void setCompletedOn(LocalDate completedOn) {
        this.completedOn = completedOn;
    }

    // Order by deadline first. If two tasks share a deadline, order by ID,
    // so the AVL tree never treats two different tasks as the same item.
    @Override
    public int compareTo(Task other) {
        int byDate = this.deadline.compareTo(other.deadline);
        if (byDate != 0) {
            return byDate;
        }
        return Integer.compare(this.id, other.id);
    }

    @Override
    public String toString() {
        return "#" + id + " " + title + " (" + deadline + ")";
    }

    // Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        MyAVLTree<Task> urgent = new MyAVLTree<>();

        urgent.insert(new Task(1, "Edit video", "C101", LocalDate.of(2026, 11, 20)));
        urgent.insert(new Task(2, "Render clip", "C102", LocalDate.of(2026, 11, 12)));
        urgent.insert(new Task(3, "Client call", "C101", LocalDate.of(2026, 11, 12)));
        urgent.insert(new Task(4, "Final delivery", "C103", LocalDate.of(2026, 12, 1)));
        urgent.insert(new Task(5, "Script review", "C102", LocalDate.of(2026, 11, 15)));

        System.out.println("Tasks stored: " + urgent.size());
        System.out.println("Most urgent: " + urgent.findMin());
        System.out.println("--- Work order ---");
        while (!urgent.isEmpty()) {
            System.out.println(urgent.deleteMin());
        }
    }
}
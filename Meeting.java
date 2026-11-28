import java.time.LocalDateTime;

public class Meeting implements Comparable<Meeting> {
    private final int id;
    private String title;
    private String clientId;
    private LocalDateTime start;
    private LocalDateTime end;

    public Meeting(int id, String title, String clientId, LocalDateTime start, LocalDateTime end) {
        this.id = id;
        this.title = title;
        this.clientId = clientId;
        this.start = start;
        this.end = end;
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

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    // Order by start time only. Two meetings starting at the same moment
    // always clash, so the calendar never needs to store both.
    @Override
    public int compareTo(Meeting other) {
        return this.start.compareTo(other.start);
    }

    @Override
    public String toString() {
        return title + " [" + start + " to " + end + "]";
    }

    // True if a meeting from start to end would overlap one already in the calendar.
    // Two O(log n) lookups: the meeting just before and the meeting just after.
    public static boolean hasClash(MyAVLTree<Meeting> calendar, LocalDateTime start, LocalDateTime end) {
        Meeting probe = new Meeting(-1, "probe", "", start, end);
        Meeting before = calendar.floor(probe);
        if (before != null && before.end.isAfter(start)) {
            return true;
        }
        Meeting after = calendar.ceiling(probe);
        if (after != null && after.start.isBefore(end)) {
            return true;
        }
        return false;
    }

    // Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        MyAVLTree<Meeting> calendar = new MyAVLTree<>();
        calendar.insert(new Meeting(1, "Client call", "C101", at(10, 9), at(10, 10)));
        calendar.insert(new Meeting(2, "Review", "C102", at(10, 11), at(10, 12)));
        calendar.insert(new Meeting(3, "Delivery", "C103", at(10, 14), at(10, 15)));

        System.out.println("Meetings stored: " + calendar.size());
        System.out.println("Book 10:00-11:00: clash = " + hasClash(calendar, at(10, 10), at(10, 11)));
        System.out.println("Book 09:00-10:00: clash = " + hasClash(calendar, at(10, 9), at(10, 10)));
        System.out.println("Book 10:00-12:00: clash = " + hasClash(calendar, at(10, 10), at(10, 12)));
        System.out.println("Book 13:00-16:00: clash = " + hasClash(calendar, at(10, 13), at(10, 16)));
        System.out.println("Book 15:00-17:00: clash = " + hasClash(calendar, at(10, 15), at(10, 17)));
    }

    // Test helper: a time on 10 November 2026 at the given hour.
    private static LocalDateTime at(int day, int hour) {
        return LocalDateTime.of(2026, 11, day, hour, 0);
    }
}
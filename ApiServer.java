import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;

public class ApiServer {

    // One service object holds all the data for the whole application.
    private static final FreelanceService service = new FreelanceService();

    // Your data is saved in this file, in the folder the program runs from.
    private static final String DATA_FILE = "freelanceflow-data.txt";

    private static final int PORT = 8081;

    public static void main(String[] args) throws IOException {
        if (service.loadFromFile(DATA_FILE)) {
            System.out.println("Loaded saved data from " + DATA_FILE);
        } else {
            createDemoFile();
            service.loadFromFile(DATA_FILE);
            seedProjects();
            service.saveToFile(DATA_FILE);
            System.out.println("No usable saved data found. Demo data created in " + DATA_FILE);
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/", new ApiHandler());
        server.start();
        System.out.println("FreelanceFlow API running at http://localhost:" + PORT + "/api/");
        System.out.println("Press the red Stop button to quit.");
    }

    // Starting clients, tasks and meetings, written as a normal save file
    // (with dates relative to today) and then loaded like any other save.
    private static void createDemoFile() throws IOException {
        LocalDate today = LocalDate.now();
        StringBuilder sb = new StringBuilder();
        sb.append("VERSION\t2\n");
        sb.append("NEXT\t11\t5\t1\n");

        sb.append("CLIENT\tC101\tSara Khan\tsara@mail.com\n");
        sb.append("CLIENT\tC102\tAli Raza\tali@mail.com\n");
        sb.append("CLIENT\tC103\tZainab Noor\tzainab@mail.com\n");
        sb.append("CLIENT\tC104\tHamza Iqbal\thamza@mail.com\n");

        // id, title, client, deadline, done, completed on
        sb.append(task(1, "Edit promo video", "C101", today.plusDays(5), null));
        sb.append(task(2, "Render product clip", "C102", today.plusDays(2), null));
        sb.append(task(3, "Client feedback call", "C101", today.plusDays(2), null));
        sb.append(task(4, "Final delivery", "C103", today.plusDays(10), null));
        sb.append(task(5, "Colour grade reel", "C104", today.plusDays(1), null));
        sb.append(task(6, "Write script", "C102", today.minusDays(5), today.minusDays(3)));
        sb.append(task(7, "Upload assets", "C103", today.minusDays(4), today.minusDays(2)));
        sb.append(task(8, "Storyboard review", "C101", today.minusDays(3), today.minusDays(1)));
        sb.append(task(9, "Voiceover recording", "C104", today.minusDays(2), today));
        sb.append(task(10, "Thumbnail design", "C102", today.minusDays(1), today.minusDays(1)));

        LocalDate tomorrow = today.plusDays(1);
        sb.append(meeting(1, "Weekly check-in", "C104", today.atTime(16, 0), today.atTime(17, 0)));
        sb.append(meeting(2, "Kickoff call", "C101", tomorrow.atTime(9, 0), tomorrow.atTime(10, 0)));
        sb.append(meeting(3, "Review session", "C102", tomorrow.atTime(11, 0), tomorrow.atTime(12, 0)));
        sb.append(meeting(4, "Delivery sync", "C103", today.plusDays(2).atTime(14, 0), today.plusDays(2).atTime(15, 0)));

        Files.writeString(Path.of(DATA_FILE), sb.toString(), StandardCharsets.UTF_8);
    }

    private static String task(int id, String title, String client, LocalDate deadline, LocalDate completedOn) {
        return "TASK\t" + id + "\t" + title + "\t" + client + "\t" + deadline + "\t"
                + (completedOn != null) + "\t" + (completedOn == null ? "" : completedOn.toString()) + "\n";
    }

    private static String meeting(int id, String title, String client, LocalDateTime start, LocalDateTime end) {
        return "MEETING\t" + id + "\t" + title + "\t" + client + "\t" + start + "\t" + end + "\n";
    }

    // Demo projects are created and planned with the real planning code,
    // so each one follows its own model. The last one is left unplanned on purpose.
    private static void seedProjects() {
        LocalDate today = LocalDate.now();

        Project promo = service.createProject("Promo video campaign", "C101", today.plusDays(21),
                "Three-part promo series for the product launch.");
        service.planProject(promo.getId(), PlanningModel.INCREMENTAL, today.minusDays(8), 3, 0,
                new String[] {"Teaser", "Main film", "Social cut"}, null);
        for (int i = 0; i < 4; i++) {
            service.advanceProject(promo.getId());
        }

        Project brand = service.createProject("Brand identity kit", "C103", today.plusDays(25),
                "Logo, palette and brand guidelines.");
        service.planProject(brand.getId(), PlanningModel.WATERFALL, today.minusDays(3), 0, 0, null, null);
        for (int i = 0; i < 2; i++) {
            service.advanceProject(brand.getId());
        }

        Project reels = service.createProject("Social media reels", "C104", today.plusDays(16),
                "Weekly short-form reels, built in sprints.");
        service.planProject(reels.getId(), PlanningModel.AGILE, today.minusDays(10), 3, 7,
                new String[] {"Launch reel", "Behind the scenes", "Client stories"}, null);
        for (int i = 0; i < 3; i++) {
            service.advanceProject(reels.getId());
        }

        Project intro = service.createProject("Course intro video", "C102", today.minusDays(3),
                "Short intro for the online course.");
        service.planProject(intro.getId(), PlanningModel.WATERFALL, today.minusDays(21), 0, 0, null, null);
        for (int i = 0; i < 5; i++) {
            service.advanceProject(intro.getId());
        }

        service.createProject("Podcast launch", "C101", today.plusDays(30),
                "Not planned yet. Open it and choose a planning model.");
    }

    // ---------- Request handling ----------

    private static class ApiHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                String method = exchange.getRequestMethod();
                String path = exchange.getRequestURI().getPath();
                MyHashMap<String> q = parseQuery(exchange.getRequestURI().getRawQuery());

                if (method.equals("OPTIONS")) { // the browser asks this before real requests
                    send(exchange, 200, "{}");
                    return;
                }
                route(exchange, method, path, q);
                if (method.equals("POST")) {
                    service.saveToFile(DATA_FILE); // save after every change
                }
            } catch (Exception e) {
                send(exchange, 500, error("Server error"));
            }
        }

        private void route(HttpExchange ex, String method, String path, MyHashMap<String> q) throws IOException {
            boolean get = method.equals("GET");
            boolean post = method.equals("POST");

            // ----- Clients -----
            if (path.equals("/api/clients") && get) {
                send(ex, 200, clientsJson(service.listClients()));

            } else if (path.equals("/api/clients") && post) {
                Client c = service.addClient(q.get("id"), q.get("name"), q.get("email"));
                if (c == null) {
                    send(ex, 400, error("Client ID already exists or a field is empty"));
                } else {
                    send(ex, 201, clientJson(c));
                }

            // ----- Tasks -----
            } else if (path.equals("/api/tasks") && get) {
                String view = q.get("view");
                if ("all".equals(view)) {
                    send(ex, 200, tasksJson(service.listAllTasks()));
                } else {
                    send(ex, 200, tasksJson(service.listPendingTasks()));
                }

            } else if (path.equals("/api/tasks/next") && get) {
                Task t = service.nextTask();
                if (t == null) {
                    send(ex, 404, error("No pending tasks"));
                } else {
                    send(ex, 200, taskJson(t));
                }

            } else if (path.equals("/api/tasks") && post) {
                LocalDate deadline;
                try {
                    deadline = LocalDate.parse(String.valueOf(q.get("deadline")));
                } catch (DateTimeParseException e) {
                    send(ex, 400, error("Deadline must look like 2026-12-31"));
                    return;
                }
                Task t = service.addTask(q.get("title"), q.get("clientId"), deadline);
                if (t == null) {
                    send(ex, 400, error("Unknown client or empty title"));
                } else {
                    send(ex, 201, taskJson(t));
                }

            } else if (path.equals("/api/tasks/complete") && post) {
                int id = readId(q.get("id"));
                if (service.completeTask(id)) {
                    send(ex, 200, message("Task completed"));
                } else {
                    send(ex, 404, error("Task not found or already done"));
                }

            } else if (path.equals("/api/tasks/delete") && post) {
                int id = readId(q.get("id"));
                if (service.deleteTask(id)) {
                    send(ex, 200, message("Task deleted"));
                } else {
                    send(ex, 404, error("Task not found"));
                }

            // ----- Meetings -----
            } else if (path.equals("/api/meetings") && get) {
                send(ex, 200, meetingsJson(service.listMeetings()));

            } else if (path.equals("/api/meetings") && post) {
                LocalDateTime start;
                LocalDateTime end;
                try {
                    start = LocalDateTime.parse(String.valueOf(q.get("start")));
                    end = LocalDateTime.parse(String.valueOf(q.get("end")));
                } catch (DateTimeParseException e) {
                    send(ex, 400, error("Times must look like 2026-12-31T09:00"));
                    return;
                }
                if (!end.isAfter(start)) {
                    send(ex, 400, error("End time must be after start time"));
                } else if (service.findClient(q.get("clientId")) == null) {
                    send(ex, 400, error("Unknown client"));
                } else if (service.wouldClash(start, end)) {
                    send(ex, 409, error("This time clashes with an existing meeting"));
                } else {
                    Meeting m = service.scheduleMeeting(q.get("title"), q.get("clientId"), start, end);
                    if (m == null) {
                        send(ex, 400, error("Title must not be empty"));
                    } else {
                        send(ex, 201, meetingJson(m));
                    }
                }

            } else if (path.equals("/api/meetings/cancel") && post) {
                int id = readId(q.get("id"));
                if (service.cancelMeeting(id)) {
                    send(ex, 200, message("Meeting cancelled"));
                } else {
                    send(ex, 404, error("Meeting not found"));
                }

            // ----- Planning models and projects -----
            } else if (path.equals("/api/models") && get) {
                send(ex, 200, modelsJson());

            } else if (path.equals("/api/projects") && get) {
                send(ex, 200, projectsJson(service.listProjects()));

            // A project is created first, with no model. It is planned later.
            } else if (path.equals("/api/projects") && post) {
                LocalDate due;
                try {
                    due = LocalDate.parse(String.valueOf(q.get("due")));
                } catch (DateTimeParseException e) {
                    send(ex, 400, error("Due date must look like 2026-12-31"));
                    return;
                }
                if (service.findClient(q.get("clientId")) == null) {
                    send(ex, 400, error("Unknown client"));
                } else {
                    Project p = service.createProject(q.get("name"), q.get("clientId"), due, q.get("description"));
                    if (p == null) {
                        send(ex, 400, error("Project name must not be empty"));
                    } else {
                        send(ex, 201, projectJson(p));
                    }
                }

            // The user chooses ONE model for ONE project and plans it. The choice is then locked.
            } else if (path.equals("/api/projects/plan") && post) {
                int id = readId(q.get("id"));
                LocalDate start;
                String startText = q.get("start");
                try {
                    start = startText == null ? LocalDate.now() : LocalDate.parse(startText);
                } catch (DateTimeParseException e) {
                    send(ex, 400, error("Start date must look like 2026-12-31"));
                    return;
                }
                String problem = service.planProject(id, PlanningModel.fromText(q.get("model")), start,
                        readNumber(q.get("cycles"), 3), readNumber(q.get("sprintDays"), 14),
                        splitGoals(q.get("goals")), splitDays(q.get("days")));
                if (problem != null) {
                    send(ex, problem.equals("Project not found") ? 404 : 400, error(problem));
                } else {
                    send(ex, 200, projectJson(service.findProject(id)));
                }

            } else if (path.equals("/api/projects/advance") && post) {
                int id = readId(q.get("id"));
                Project p = service.findProject(id);
                if (p == null) {
                    send(ex, 404, error("Project not found"));
                } else if (!p.isPlanned()) {
                    send(ex, 400, error("Plan this project first"));
                } else {
                    Project.Stage stage = service.advanceProject(id);
                    if (stage == null) {
                        send(ex, 400, error("This project is already finished"));
                    } else {
                        send(ex, 200, message("Stage completed: " + stage.getName()
                                + (stage.isDelivery() ? " (delivered to client)" : "")));
                    }
                }

            } else if (path.equals("/api/projects/addcycle") && post) {
                int id = readId(q.get("id"));
                Project p = service.findProject(id);
                if (p == null) {
                    send(ex, 404, error("Project not found"));
                } else if (!p.isPlanned()) {
                    send(ex, 400, error("Plan this project first"));
                } else if (!service.addProjectCycle(id, q.get("goal"))) {
                    send(ex, 400, error(p.getModel() == PlanningModel.WATERFALL
                            ? "Waterfall plans are frozen once created"
                            : "This project cannot grow any further"));
                } else {
                    send(ex, 200, message(p.getModel() == PlanningModel.INCREMENTAL
                            ? "Increment added to the plan" : "Sprint added to the plan"));
                }

            } else if (path.equals("/api/projects/delete") && post) {
                int id = readId(q.get("id"));
                if (service.deleteProject(id)) {
                    send(ex, 200, message("Project deleted"));
                } else {
                    send(ex, 404, error("Project not found"));
                }

            // ----- Weekly chart -----
            } else if (path.equals("/api/stats/week") && get) {
                LocalDate start;
                String text = q.get("start");
                if (text == null) {
                    start = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                } else {
                    try {
                        start = LocalDate.parse(text);
                    } catch (DateTimeParseException e) {
                        send(ex, 400, error("Start must look like 2026-12-31"));
                        return;
                    }
                }
                int[] counts = service.completedPerDay(start, 7);
                StringBuilder sb = new StringBuilder("{\"start\":" + quote(start.toString()) + ",\"counts\":[");
                for (int i = 0; i < counts.length; i++) {
                    if (i > 0) {
                        sb.append(",");
                    }
                    sb.append(counts[i]);
                }
                send(ex, 200, sb.append("]}").toString());

            // ----- Undo and redo -----
            } else if (path.equals("/api/undo") && post) {
                String text = service.undo();
                send(ex, 200, message(text == null ? "Nothing to undo" : text));

            } else if (path.equals("/api/redo") && post) {
                String text = service.redo();
                send(ex, 200, message(text == null ? "Nothing to redo" : text));

            } else {
                send(ex, 404, error("Unknown address or method"));
            }
        }
    }

    // ---------- Small helpers ----------

    // Turns "a=1&b=hello%20world" into a hash map. Uses our own MyHashMap.
    private static MyHashMap<String> parseQuery(String raw) {
        MyHashMap<String> map = new MyHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        String[] pairs = raw.split("&");
        for (String pair : pairs) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            map.put(key, value);
        }
        return map;
    }

    // Returns the number, or -1 if it is missing or not a number.
    private static int readId(String text) {
        return readNumber(text, -1);
    }

    // Returns the number, or the fallback if it is missing or not a number.
    private static int readNumber(String text, int fallback) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    // "Intro|Main film|Final" becomes three goals. Nothing given means no goals.
    private static String[] splitGoals(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        return text.split("\\|", -1);
    }

    // "4,5,9,5,5" becomes five numbers. A bad number gives {0}, which the planner rejects.
    private static int[] splitDays(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        String[] parts = text.split(",");
        int[] result = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                result[i] = Integer.parseInt(parts[i].trim());
            } catch (NumberFormatException e) {
                return new int[] {0};
            }
        }
        return result;
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        // These headers let the React page (a different port) call this server.
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
    }

    // ---------- Writing JSON by hand ----------

    private static String quote(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') {
                sb.append("\\\"");
            } else if (c == '\\') {
                sb.append("\\\\");
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else if (c < 32) {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        sb.append("\"");
        return sb.toString();
    }

    private static String message(String text) {
        return "{\"message\":" + quote(text) + "}";
    }

    private static String error(String text) {
        return "{\"error\":" + quote(text) + "}";
    }

    private static String clientJson(Client c) {
        return "{\"id\":" + quote(c.getId()) + ",\"name\":" + quote(c.getName())
                + ",\"email\":" + quote(c.getEmail()) + "}";
    }

    private static String taskJson(Task t) {
        return "{\"id\":" + t.getId() + ",\"title\":" + quote(t.getTitle())
                + ",\"clientId\":" + quote(t.getClientId())
                + ",\"deadline\":" + quote(t.getDeadline().toString())
                + ",\"done\":" + t.isDone()
                + ",\"completedOn\":" + quote(t.getCompletedOn() == null ? null : t.getCompletedOn().toString())
                + "}";
    }

    private static String meetingJson(Meeting m) {
        return "{\"id\":" + m.getId() + ",\"title\":" + quote(m.getTitle())
                + ",\"clientId\":" + quote(m.getClientId())
                + ",\"start\":" + quote(m.getStart().toString())
                + ",\"end\":" + quote(m.getEnd().toString()) + "}";
    }

    private static String stageJson(Project.Stage stage, boolean done) {
        return "{\"name\":" + quote(stage.getName()) + ",\"delivery\":" + stage.isDelivery()
                + ",\"start\":" + quote(stage.getStart().toString())
                + ",\"end\":" + quote(stage.getEnd().toString())
                + ",\"goal\":" + quote(stage.getGoal())
                + ",\"done\":" + done + "}";
    }

    private static String projectJson(Project p) {
        Project.Stage current = p.currentStage();
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"id\":").append(p.getId());
        sb.append(",\"name\":").append(quote(p.getName()));
        sb.append(",\"clientId\":").append(quote(p.getClientId()));
        sb.append(",\"planned\":").append(p.isPlanned());
        sb.append(",\"model\":").append(p.getModel() == null ? "null" : quote(p.getModel().name()));
        sb.append(",\"modelLabel\":").append(p.getModel() == null ? "null" : quote(p.getModel().getLabel()));
        sb.append(",\"description\":").append(quote(p.getDescription()));
        sb.append(",\"due\":").append(quote(p.getDue().toString()));
        sb.append(",\"start\":").append(p.getStart() == null ? "null" : quote(p.getStart().toString()));
        sb.append(",\"plannedEnd\":").append(p.getPlanEnd() == null ? "null" : quote(p.getPlanEnd().toString()));
        sb.append(",\"cycles\":").append(p.getCycles());
        sb.append(",\"cycleLength\":").append(p.getCycleLength());
        sb.append(",\"totalStages\":").append(p.getTotalStages());
        sb.append(",\"doneStages\":").append(p.getDoneStages());
        sb.append(",\"progress\":").append(p.getProgressPercent());
        sb.append(",\"deliveries\":").append(p.getDeliveries());
        sb.append(",\"finished\":").append(p.isFinished());
        sb.append(",\"canAddCycle\":").append(p.canAddCycle());
        sb.append(",\"currentStage\":").append(current == null ? "null" : quote(current.getName()));
        sb.append(",\"stages\":[");
        boolean first = true;
        Project.Stage[] finished = p.getFinishedStages();
        for (Project.Stage stage : finished) {
            if (!first) {
                sb.append(",");
            }
            sb.append(stageJson(stage, true));
            first = false;
        }
        Project.Stage[] pending = p.getPendingStages();
        for (Project.Stage stage : pending) {
            if (!first) {
                sb.append(",");
            }
            sb.append(stageJson(stage, false));
            first = false;
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String modelsJson() {
        StringBuilder sb = new StringBuilder("[");
        PlanningModel[] models = PlanningModel.values();
        for (int i = 0; i < models.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"key\":").append(quote(models[i].name()))
                    .append(",\"label\":").append(quote(models[i].getLabel()))
                    .append(",\"description\":").append(quote(models[i].getDescription())).append("}");
        }
        return sb.append("]").toString();
    }

    private static String clientsJson(Client[] clients) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < clients.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(clientJson(clients[i]));
        }
        return sb.append("]").toString();
    }

    private static String tasksJson(Task[] tasks) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < tasks.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(taskJson(tasks[i]));
        }
        return sb.append("]").toString();
    }

    private static String meetingsJson(Meeting[] meetings) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < meetings.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(meetingJson(meetings[i]));
        }
        return sb.append("]").toString();
    }

    private static String projectsJson(Project[] projects) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < projects.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(projectJson(projects[i]));
        }
        return sb.append("]").toString();
    }
}
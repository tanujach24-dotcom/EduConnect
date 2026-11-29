package com.educonnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
//import java.util.stream.Collectors;

@SpringBootApplication
@RestController
@RequestMapping("/api")
@CrossOrigin
public class EduConnectApplication {
    // Collection Framework is the core storage layer for this academic project.
    private final Map<String, Student> students = new HashMap<>();
    private final List<Post> posts = new ArrayList<>();
    private final Map<String, Set<String>> friends = new HashMap<>();
    private final Map<String, List<Notice>> notifications = new HashMap<>();
    private final TreeMap<String, List<Material>> materialsBySubject = new TreeMap<>();
    private final List<Question> questions = new ArrayList<>();
    private final Map<Integer, StudyGroup> groups = new LinkedHashMap<>();
    private final PriorityQueue<Score> leaderboard = new PriorityQueue<>(
        Comparator.comparingInt((Score s) -> s.points).reversed().thenComparing(s -> s.username));
    private final List<Quiz> quizzes = new ArrayList<>();
    private final AtomicInteger ids = new AtomicInteger(100);

    public EduConnectApplication() {
        Student demo = new Student("demo", "demo123", "Aarav Sharma", "Computer Science", "2nd Year",
                "Interested in Java, web development and problem solving.", 35);
        students.put(demo.username, demo);
        students.put("riya", new Student("riya", "riya123", "Riya Patel", "Information Technology",
                "2nd Year", "Sharing notes and learning Python.", 55));
        students.put("kabir", new Student("kabir", "kabir123", "Kabir Rao", "Computer Science",
                "3rd Year", "Java enthusiast and peer mentor.", 80));
        students.keySet().forEach(u -> { friends.put(u, new HashSet<>()); notifications.put(u, new LinkedList<>()); });
        posts.add(new Post(ids.incrementAndGet(), "riya", "Welcome to EduConnect! I will be sharing my DBMS notes here. What subject are you studying today?", "General", "2 hours ago"));
        posts.add(new Post(ids.incrementAndGet(), "kabir", "Quick Java tip: use a HashSet when you need unique values and fast membership checks.", "Java", "Yesterday"));
        addMaterial("Java", "Java Collections – Quick Revision", "A concise guide to List, Set, Map and Queue interfaces.", "kabir");
        questions.add(new Question(ids.incrementAndGet(), "demo", "What is the difference between ArrayList and LinkedList?", "Java", new ArrayList<>()));
        groups.put(1, new StudyGroup(1, "Java Learners", "Practice Java, OOP and Collections together.", "Java", new HashSet<>(Set.of("demo", "kabir"))));
        groups.put(2, new StudyGroup(2, "DBMS Study Circle", "Discuss SQL, normalization and database design.", "DBMS", new HashSet<>(Set.of("riya"))));
        quizzes.add(new Quiz(1, "Java Collections Basics", "Java", List.of(
            new QuizQuestion("Which collection stores unique elements?", List.of("ArrayList", "HashSet", "LinkedList"), 1),
            new QuizQuestion("Which interface stores key-value pairs?", List.of("List", "Queue", "Map"), 2),
            new QuizQuestion("Which collection keeps keys sorted?", List.of("HashMap", "TreeMap", "ArrayList"), 1)
        )));
        rebuildLeaderboard();
    }

    public static void main(String[] args) { SpringApplication.run(EduConnectApplication.class, args); }

    private String current(HttpSession session) {
        Object u = session.getAttribute("user");
        return u == null ? null : u.toString();
    }
    private Map<String,Object> ok(Object value) { return Map.of("ok", true, "data", value); }
    private Map<String,Object> error(String message) { return Map.of("ok", false, "message", message); }
    private void notifyUser(String user, String message) {
        notifications.computeIfAbsent(user, k -> new LinkedList<>()).add(0, new Notice(message, LocalDateTime.now().toString()));
    }
    private void addMaterial(String subject, String title, String description, String owner) {
        materialsBySubject.computeIfAbsent(subject, k -> new ArrayList<>())
            .add(new Material(ids.incrementAndGet(), subject, title, description, owner));
    }
    private void rebuildLeaderboard() {
        leaderboard.clear();
        students.values().forEach(s -> leaderboard.offer(new Score(s.username, s.points)));
    }

    @PostMapping("/register")
    public Map<String,Object> register(@RequestBody Map<String,String> body, HttpSession session) {
        String username = clean(body.get("username")), password = clean(body.get("password"));
        String name = clean(body.get("name"));
        if (username.length() < 3 || password.length() < 4 || name.isBlank())
            return error("Enter a name, username (at least 3 characters) and password (at least 4 characters).");
        if (students.containsKey(username.toLowerCase())) return error("That username is already taken.");
        Student s = new Student(username.toLowerCase(), password, name, clean(body.get("department")),
                clean(body.get("year")), "New member of EduConnect.", 0);
        students.put(s.username, s); friends.put(s.username, new HashSet<>()); notifications.put(s.username, new LinkedList<>());
        session.setAttribute("user", s.username);
        return ok(publicStudent(s));
    }
    @PostMapping("/login")
    public Map<String,Object> login(@RequestBody Map<String,String> body, HttpSession session) {
        String username = clean(body.get("username")).toLowerCase();
        Student s = students.get(username);
        if (s == null || !s.password.equals(clean(body.get("password")))) return error("Invalid username or password.");
        session.setAttribute("user", username);
        return ok(publicStudent(s));
    }
    @PostMapping("/logout")
    public Map<String,Object> logout(HttpSession session) { session.invalidate(); return ok("Logged out"); }
    @GetMapping("/me")
    public Map<String,Object> me(HttpSession session) {
        String u = current(session); return u == null ? error("Please log in.") : ok(publicStudent(students.get(u)));
    }
    @GetMapping("/students")
    public Map<String,Object> studentList(HttpSession session) {
        if (current(session) == null) return error("Please log in.");
        return ok(students.values().stream().map(this::publicStudent).toList());
    }
    @GetMapping("/posts")
    public Map<String,Object> getPosts(HttpSession session) {
        if (current(session) == null) return error("Please log in.");
        return ok(posts.stream().sorted(Comparator.comparingInt((Post p) -> p.id).reversed()).toList());
    }
    @PostMapping("/posts")
    public Map<String,Object> createPost(@RequestBody Map<String,String> body, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        String content = clean(body.get("content"));
        if (content.isBlank()) return error("Write something before posting.");
        Post p = new Post(ids.incrementAndGet(), u, content, clean(body.get("subject")), "Just now");
        posts.add(p); students.get(u).points += 2; rebuildLeaderboard();
        return ok(p);
    }
    @PostMapping("/posts/{id}/like")
    public Map<String,Object> like(@PathVariable int id, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        Post p = posts.stream().filter(x -> x.id == id).findFirst().orElse(null);
        if (p == null) return error("Post not found.");
        if (!p.likes.add(u)) p.likes.remove(u);
        if (p.likes.contains(u) && !p.author.equals(u)) notifyUser(p.author, students.get(u).name + " liked your post.");
        return ok(Map.of("likes", p.likes.size(), "liked", p.likes.contains(u)));
    }
    @PostMapping("/posts/{id}/comments")
    public Map<String,Object> comment(@PathVariable int id, @RequestBody Map<String,String> body, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        Post p = posts.stream().filter(x -> x.id == id).findFirst().orElse(null);
        String message = clean(body.get("message"));
        if (p == null || message.isBlank()) return error("Post or comment is invalid.");
        p.comments.add(new Comment(u, message)); notifyUser(p.author, students.get(u).name + " commented on your post.");
        return ok(p.comments);
    }
    @GetMapping("/materials")
public Map<String,Object> getMaterials(HttpSession session) {

    if (current(session) == null) {
        return error("Please log in.");
    }

    List<Material> allMaterials = new ArrayList<>();

    for (List<Material> subjectMaterials : materialsBySubject.values()) {
        allMaterials.addAll(subjectMaterials);
    }

    return ok(allMaterials);
}
    @PostMapping("/materials")
    public Map<String,Object> createMaterial(@RequestBody Map<String,String> body, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        String subject = clean(body.get("subject")), title = clean(body.get("title"));
        if (subject.isBlank() || title.isBlank()) return error("Subject and title are required.");
        addMaterial(subject, title, clean(body.get("description")), u);
        students.get(u).points += 3; rebuildLeaderboard();
        return ok("Study material shared.");
    }
    @GetMapping("/questions")
    public Map<String,Object> getQuestions(HttpSession session) {
        if (current(session) == null) return error("Please log in.");
        return ok(questions);
    }
    @PostMapping("/questions")
    public Map<String,Object> askQuestion(@RequestBody Map<String,String> body, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        String q = clean(body.get("question"));
        if (q.isBlank()) return error("Enter your question.");
        Question question = new Question(ids.incrementAndGet(), u, q, clean(body.get("subject")), new ArrayList<>());
        questions.add(0, question); return ok(question);
    }
    @PostMapping("/questions/{id}/answers")
    public Map<String,Object> answer(@PathVariable int id, @RequestBody Map<String,String> body, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        Question q = questions.stream().filter(x -> x.id == id).findFirst().orElse(null);
        String answer = clean(body.get("answer"));
        if (q == null || answer.isBlank()) return error("Question or answer is invalid.");
        q.answers.add(new Answer(u, answer)); students.get(u).points += 5; rebuildLeaderboard();
        notifyUser(q.author, students.get(u).name + " answered your question.");
        return ok(q.answers);
    }
    @GetMapping("/groups")
    public Map<String,Object> getGroups(HttpSession session) {
        if (current(session) == null) return error("Please log in.");
        return ok(groups.values());
    }
    @PostMapping("/groups")
    public Map<String,Object> createGroup(@RequestBody Map<String,String> body, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        String name = clean(body.get("name"));
        if (name.isBlank()) return error("Group name is required.");
        int id = ids.incrementAndGet();
        StudyGroup g = new StudyGroup(id, name, clean(body.get("description")), clean(body.get("subject")), new HashSet<>(Set.of(u)));
        groups.put(id, g); return ok(g);
    }
    @PostMapping("/groups/{id}/join")
    public Map<String,Object> joinGroup(@PathVariable int id, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        StudyGroup g = groups.get(id); if (g == null) return error("Group not found.");
        g.members.add(u); return ok(Map.of("members", g.members.size(), "joined", true));
    }
    @GetMapping("/quizzes")
    public Map<String,Object> getQuizzes(HttpSession session) {
        if (current(session) == null) return error("Please log in.");
        return ok(quizzes.stream().map(q -> Map.of("id", q.id, "title", q.title, "subject", q.subject,
                "questions", q.questions.stream().map(x -> Map.of("text", x.text, "options", x.options)).toList())).toList());
    }
    @PostMapping("/quizzes/{id}/submit")
    public Map<String,Object> submitQuiz(@PathVariable int id, @RequestBody Map<String,List<Integer>> body, HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        Quiz q = quizzes.stream().filter(x -> x.id == id).findFirst().orElse(null);
        if (q == null) return error("Quiz not found.");
        List<Integer> answers = body.getOrDefault("answers", List.of());
        int score = 0;
        for (int i=0; i<Math.min(answers.size(), q.questions.size()); i++)
            if (answers.get(i) == q.questions.get(i).correct) score++;
        int points = score * 10; students.get(u).points += points; rebuildLeaderboard();
        return ok(Map.of("score", score, "total", q.questions.size(), "pointsEarned", points));
    }
    @GetMapping("/leaderboard")
    public Map<String,Object> getLeaderboard(HttpSession session) {
        if (current(session) == null) return error("Please log in.");
        rebuildLeaderboard();
        return ok(leaderboard.stream().sorted(Comparator.comparingInt((Score s) -> s.points).reversed())
            .map(s -> Map.of("username", s.username, "name", students.get(s.username).name, "points", s.points)).toList());
    }
    @GetMapping("/notifications")
    public Map<String,Object> getNotifications(HttpSession session) {
        String u = current(session); if (u == null) return error("Please log in.");
        return ok(notifications.getOrDefault(u, List.of()));
    }
    private String clean(String s) { return s == null ? "" : s.trim(); }
    private Map<String,Object> publicStudent(Student s) {
        return Map.of("username", s.username, "name", s.name, "department", s.department,
                "year", s.year, "bio", s.bio, "points", s.points);
    }

    static class Student {
        String username, password, name, department, year, bio; int points;
        Student(String u,String p,String n,String d,String y,String b,int pts) {
            username=u;password=p;name=n;department=d;year=y;bio=b;points=pts;
        }
    }
    static class Post {
        int id; String author,content,subject,time; Set<String> likes=new HashSet<>(); List<Comment> comments=new ArrayList<>();
        Post(int i,String a,String c,String s,String t){id=i;author=a;content=c;subject=s;time=t;}
        public int getId(){return id;} public String getAuthor(){return author;} public String getContent(){return content;}
        public String getSubject(){return subject;} public String getTime(){return time;} public Set<String> getLikes(){return likes;}
        public List<Comment> getComments(){return comments;}
    }
    record Comment(String username,String message) {}
    record Answer(String username,String message) {}
    record Notice(String message,String time) {}
    record Material(int id,String subject,String title,String description,String owner) {}
    static class Question {
        int id; String author,question,subject; List<Answer> answers;
        Question(int i,String a,String q,String s,List<Answer> an){id=i;author=a;question=q;subject=s;answers=an;}
        public int getId(){return id;} public String getAuthor(){return author;} public String getQuestion(){return question;}
        public String getSubject(){return subject;} public List<Answer> getAnswers(){return answers;}
    }
    static class StudyGroup {
        int id; String name,description,subject; Set<String> members;
        StudyGroup(int i,String n,String d,String s,Set<String> m){id=i;name=n;description=d;subject=s;members=m;}
        public int getId(){return id;} public String getName(){return name;} public String getDescription(){return description;}
        public String getSubject(){return subject;} public Set<String> getMembers(){return members;}
    }
    record Score(String username,int points) {}
    record Quiz(int id,String title,String subject,List<QuizQuestion> questions) {}
    record QuizQuestion(String text,List<String> options,int correct) {}
}

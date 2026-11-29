# EduConnect — Educational Social Networking Website

A Java 17 + Spring Boot website demonstrating the Java Collection Framework through an educational student community.

## Features
- Student registration and login (HTTP session)
- Community feed with posts, likes and comments
- Subject-wise study material sharing
- Doubt forum with answers
- Study groups and joining
- Java Collections quiz with score points
- Leaderboard and notifications
- Responsive desktop/mobile layout

## Technology
- Java 17
- Spring Boot 3.4.5
- Maven
- HTML, CSS and vanilla JavaScript
- In-memory Java Collections (no database setup required)

## Run the project
1. Install JDK 17 or later.
2. Install Apache Maven.
3. Extract the ZIP and open a terminal in the `EduConnect` folder.
4. Run: `mvn spring-boot:run`
5. Open: http://localhost:8080

Demo account:
- Username: `demo`
- Password: `demo123`

Other sample accounts:
- `riya` / `riya123`
- `kabir` / `kabir123`

## Where the Java Collection Framework is used
- `HashMap<String, Student>` — student account lookup by username.
- `ArrayList<Post>` and `ArrayList<Question>` — ordered posts and questions.
- `HashSet<String>` — unique likes and group members.
- `LinkedList<Notice>` — newest notifications inserted at the beginning.
- `TreeMap<String, List<Material>>` — materials organized by sorted subject.
- `PriorityQueue<Score>` — priority-based leaderboard structure.

## Important academic notes
- Data is stored in memory. Restarting the server resets newly created accounts and content. This is intentional for the first Collection Framework version.
- The demo passwords are plain text for classroom demonstration only. Do not deploy this authentication implementation publicly. A production version should use password hashing, validation, authorization controls, persistent storage and CSRF/security protections.
- This project is a learning starter. Test each feature locally and customize the UI, sample data and documentation before submission.

## Suggested improvements
1. Add edit profile and friend requests.
2. Add file uploads for PDF notes.
3. Add MySQL persistence using Spring Data JPA.
4. Add admin moderation and stronger authentication.
5. Add unit tests for service logic.

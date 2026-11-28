# TakeANote 📚

**An all-in-one desktop study application built with Java and JavaFX.**

TakeANote is a desktop application designed to help students organize their academic life, manage study materials and collaborate with other students in one place.

Developed as the final project of the Multiplatform Application Development (DAM) programme, this application brings together academic planning, task management, note-taking and collaborative study tools.

The project was developed by a team of two over approximately two months.

This repository contains a demo version with sample data and an isolated in-memory database, so the application can be explored without accessing the original production database or private credentials.

---

## Features

<img width="1919" height="892" alt="image" src="https://github.com/user-attachments/assets/13d5e428-a375-4034-9df2-247f517e40ef" />

### 📖 Subject management
- Create, edit and organize subjects.
- Keep tasks, notes and documents grouped by subject.
- Access each subject through its own workspace.
<img width="1919" height="1017" alt="image" src="https://github.com/user-attachments/assets/576d1cbc-34f5-498b-a90e-8571bab4a3df" />

### Task management
- Organize tasks using a Kanban board.
- Track tasks through different stages: To Do, Pending, In Progress and Completed.
- Set task priorities and deadlines.
- Keep track of academic work.
<img width="1920" height="1014" alt="image" src="https://github.com/user-attachments/assets/7095a4d5-1552-460d-9797-22f4bd33f533" />

### 📝 Notes and documents
- Create and manage notes for each subject.
- Upload and organize study documents.
- Open and manage stored files.
- Export notes and AI-generated study materials as PDF files.
<img width="1920" height="1018" alt="image" src="https://github.com/user-attachments/assets/e1712a4f-2b87-46b7-adba-cee1ca0a3c4d" />
<img width="1920" height="1015" alt="image" src="https://github.com/user-attachments/assets/aa2ae47b-0a74-4d1e-b09e-8af5101f9eb1" />


### AI Study Assistant
Generate different study resources from selected documents and notes:

- **Summaries:** Condense study materials into key information.
- **Presentations:** Transform content into presentation-style material.
- **Mind maps:** Organize concepts and their relationships visually.
- **Flashcards:** Create question-and-answer cards for revision.
- **Quizzes:** Generate questions to test your knowledge.

AI-powered generation requires a valid Gemini API key.
<img width="1918" height="1015" alt="image" src="https://github.com/user-attachments/assets/59f3ad0f-5c5a-40bb-9fb2-049a658eaaf0" />


### Academic planning
- View and manage a weekly class timetable.
- Create, edit and delete calendar events.
- See daily reminders and upcoming tasks.
- Review a weekly overview of academic activity.
<img width="1920" height="1014" alt="image" src="https://github.com/user-attachments/assets/80ae51d1-0523-4c2b-8158-9195f159c8cc" />
<img width="1920" height="1012" alt="image" src="https://github.com/user-attachments/assets/4a2a30f5-1f68-4e0d-a336-2385c40c37ea" />

### Grade calculator
- Record assessment activities and their grades.
- Assign a percentage weight to each assessment.
- Calculate weighted results for each subject.
<img width="1920" height="1017" alt="image" src="https://github.com/user-attachments/assets/9e94e572-bb1f-436f-97d8-49f1b7974e39" />


### Collaborative study rooms
- Create and manage study rooms.
- Invite other users.
- Exchange messages through a shared chat.
- Upload and share files.
- Join video calls.
<img width="1920" height="1012" alt="image" src="https://github.com/user-attachments/assets/10661f9d-cb89-4d41-9a6e-409047137afb" />
<img width="1920" height="1010" alt="image" src="https://github.com/user-attachments/assets/1f71f72b-3f6d-412c-aedb-d08bb6caec17" />


### Dashboard and additional tools
- View an overview of your academic activity.
- Access recent messages and study materials.
- Use the integrated Spotify player.
- Access a Pomodoro timer from study rooms.
- Customize the application theme and language.
<img width="1875" height="1007" alt="image" src="https://github.com/user-attachments/assets/d0f21c17-a614-4805-9b58-e67a48fbf011" />

---

## Tech Stack
```text
Java | Main programming language |
JavaFX | Desktop user interface |
FXML | UI layout definition |
CSS | Interface styling and themes |
Maven | Dependency and build management |
H2 Database | Isolated demo database |
PostgreSQL / MySQL | Database connectivity |
JUnit 5 | Testing framework |
Apache PDFBox | PDF generation and processing |
JBCrypt | Password hashing |
Gemini API | AI-powered study material generation |
JCEF / JavaFX WebView | Embedded web content and integrations |
```

## Project structure

The application follows a layered organization that separates the user interface, data access, business logic and data models.
```text
src/
└── main/
    ├── java/
    │   └── com/example/takeanote/
    │       ├── controller/   # JavaFX controllers
    │       ├── dao/          # Data access objects
    │       ├── model/        # Application models
    │       ├── service/      # Business logic and integrations
    │       ├── security/     # Security utilities
    │       └── theme/        # Theme and language management
    │
    └── resources/
        └── com/example/takeanote/
            ├── views/        # FXML layouts
            ├── css/          # Stylesheets
            ├── i18n/         # Internationalization resources
            └── images/       # Application assets
```

## Getting started

### Requirements

- Java JDK 25
- Maven (or the included Maven Wrapper)
- Internet connection for features that rely on external services


### Demo access

Use the demo login option available on the login screen.

The demo database is created in memory and populated with sample academic data when the application starts. Changes made during the session are not intended to be retained between application runs.

---

## Demo mode and configuration

The demo version uses an isolated H2 in-memory database and predefined sample data.

External integrations that require credentials, such as AI generation and email services, need to be configured separately. No production credentials or private database access are included in this repository.

The `.env.example` file documents the environment variables used by the application. It is a reference file; the application does not automatically load `.env` files.

---

## Development context

TakeANote was developed as a collaborative final project during the DAM course.

The project involved building a desktop application from the ground up, connecting multiple application modules and integrating external technologies and services.

It provided practical experience in:

- Object-oriented programming with Java.
- Desktop interface development with JavaFX and FXML.
- Database design and data persistence.
- Organizing code into controllers, models, DAOs and services.
- Integrating external APIs and libraries.
- Collaborative development and version control.

---

## Project status

This repository contains a demo version intended for portfolio and demonstration purposes. Some features that depend on external services require additional configuration.


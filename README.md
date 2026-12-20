# CYPERS KNOWLEDGE HUB Public Library System

A public library web application built with **Java 25, Spring Boot, HTML, CSS, JavaScript, Thymeleaf, and an H2 database**.

## What it does

- Sign in as a librarian or library member.
- Browse and search the book catalog.
- Add, update, and remove books (librarian).
- Manage members, book loans, returns, and reservations.
- View dashboard statistics and overdue books.
- Members can view their loans and reservations.

## What you need

1. **JDK 25** installed.
2. **Apache Maven 3.9+** installed.
3. Internet connection on the first run so Maven can download project dependencies.

Check that Java and Maven are available in Command Prompt or PowerShell:

```powershell
java -version
mvn -version
```

## Run on Windows

1. Extract the ZIP file.
2. Open the `library-management-system` folder in VS Code or IntelliJ IDEA.
3. Open the terminal in that folder (the folder containing `pom.xml`).
4. Run:

```powershell
mvn spring-boot:run
```

5. Wait until Spring Boot says the application has started.
6. Open **http://localhost:8080** in your browser.

To stop the application, press `Ctrl + C` in the terminal.

## Demo accounts

| Role | Email | Password |
|---|---|---|
| Librarian | `librarian@athenaeum.edu` | `librarian123` |
| Member | `claire.bennett@athenaeum.edu` | `member123` |

The login page also provides demo account autofill buttons.

## Useful commands

Run automated tests:

```powershell
mvn test
```

Create a runnable JAR:

```powershell
mvn clean package
```

Run the JAR:

```powershell
java -jar target/library-management-system-1.0.0.jar
```

## Database

The application uses an embedded H2 database. It creates a `data` folder automatically and saves the library records there, so you do not need to install MySQL or configure a separate database.

To reset the sample data, stop the application and delete the `data` folder. The sample records will be created again the next time the app starts.

## Folder guide

```text
library-management-system/
├── pom.xml                  # Maven dependencies and build settings
├── README.md                # This guide
├── data/                    # Created automatically for database storage
└── src/
    ├── main/
    │   ├── java/             # Java application code
    │   │   └── edu/athenaeum/library/
    │   │       ├── config/       # App and security configuration
    │   │       ├── controller/   # Handles website requests
    │   │       ├── dto/          # Form and view data objects
    │   │       ├── model/        # Book, member, loan, reservation classes
    │   │       ├── repository/   # Database access
    │   │       ├── security/     # Login and user access
    │   │       └── service/      # Main application logic
    │   └── resources/
    │       ├── static/           # CSS and JavaScript
    │       └── templates/        # HTML pages
    └── test/                     # Automated tests
```

The Java folders are kept because they separate the main parts of the application. This is the normal Maven/Spring Boot layout; removing those folders or mixing all Java classes together would make the project harder to maintain and may break package names.

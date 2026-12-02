# AeroConnect — Local Development Setup Guide

This document provides all the steps needed to set up and run the AeroConnect Airline Reservation & Management System on your local machine.

---

## Project Overview

**AeroConnect** is a web-based Airline Reservation & Management System built with:
- **Backend:** Java 17, Jakarta EE (Servlets, JSP)
- **Frontend:** JSP + JSTL templates, HTML/CSS/JavaScript
- **Database:** MySQL 8.x
- **Build Tool:** Maven
- **Server:** Apache Tomcat 10.1+ (Jakarta EE compatible)

**Key Features:**
- Admin panel for flight, booking, and passenger management
- Passenger dashboard for flight search and bookings
- Authentication with BCrypt password hashing
- Flight scheduling, seat management, and boarding passes
- Payment tracking system

---

## Prerequisites

Before starting, ensure you have the following installed on your laptop:

### 1. **Java Development Kit (JDK) 17 or later**
   - **Download:** [Oracle JDK 17+](https://www.oracle.com/java/technologies/downloads/) or [OpenJDK](https://openjdk.org/)
   - **Verify Installation:**
     ```bash
     java -version
     javac -version
     ```
   - Should output version 17 or higher

### 2. **Apache Maven 3.8.1 or later**
   - **Download:** [Maven](https://maven.apache.org/download.cgi)
   - **Install:** Extract to a folder and add `bin/` to your PATH
   - **Verify Installation:**
     ```bash
     mvn --version
     ```

### 3. **MySQL Server 8.x**
   - **Download:** [MySQL Community Server](https://dev.mysql.com/downloads/mysql/)
   - **Setup:**
     - Install and start MySQL server
     - During installation, set a **root password** (remember this!)
     - Ensure MySQL is running and accessible on localhost:3306
   - **Verify Installation:**
     ```bash
     mysql --version
     mysql -u root -p -e "SELECT 1"
     ```

### 4. **Apache Tomcat 10.1+ (Jakarta EE compatible)**
   - **Download:** [Tomcat 10.1+](https://tomcat.apache.org/download-10.cgi)
   - **Extract** to a folder (e.g., `C:\apache-tomcat-10.1.x`)
   - **Keep this path handy** — you'll need it for your IDE

### 5. **Git** (optional, but recommended)
   - **Download:** [Git](https://git-scm.com/)
   - Used to manage version control

### 6. **IDE** (optional, but recommended)
   - **IntelliJ IDEA** (with Tomcat plugin) or
   - **Eclipse IDE for Enterprise Java Developers** or
   - **VS Code** with Extension Pack for Java

---

## Database Setup

### Step 1: Create the Database

1. **Connect to MySQL:**
   ```bash
   mysql -u root -p
   ```
   (Enter your MySQL root password when prompted)

2. **Run the schema script:**
   From the MySQL command line, execute:
   ```sql
   SOURCE <path-to-project>/AeroConnect/sql/schema.sql;
   ```
   Replace `<path-to-project>` with the actual path, e.g.:
   ```sql
   SOURCE D:/aero-connect-project/AeroConnect/sql/schema.sql;
   ```

   This will:
   - Create the `aeroconnect` database
   - Create all required tables (users, flights, aircraft, bookings, etc.)
   - Insert seed data (sample admin account, flights, aircraft, seats)

3. **Verify the database:**
   ```sql
   USE aeroconnect;
   SHOW TABLES;
   SELECT COUNT(*) FROM users;
   SELECT COUNT(*) FROM flights;
   ```

### Step 2: Create Database Credentials File

You have **two options** for providing database credentials:

#### **Option A: Using Environment Variables (Recommended for Production)**

Set these environment variables on your system:
```
AEROCONNECT_DB_URL=jdbc:mysql://localhost:3306/aeroconnect
AEROCONNECT_DB_USER=root
AEROCONNECT_DB_PASSWORD=<your-mysql-root-password>
```

**On Windows (Command Prompt):**
```cmd
setx AEROCONNECT_DB_URL jdbc:mysql://localhost:3306/aeroconnect
setx AEROCONNECT_DB_USER root
setx AEROCONNECT_DB_PASSWORD your-password-here
```
(Restart your IDE/terminal after setting these)

**On Windows (PowerShell):**
```powershell
[Environment]::SetEnvironmentVariable("AEROCONNECT_DB_URL", "jdbc:mysql://localhost:3306/aeroconnect", "User")
[Environment]::SetEnvironmentVariable("AEROCONNECT_DB_USER", "root", "User")
[Environment]::SetEnvironmentVariable("AEROCONNECT_DB_PASSWORD", "your-password-here", "User")
```

#### **Option B: Using Properties File (Easier for Development)**

1. Create a file: `src/main/resources/db.properties`
2. Add this content:
   ```properties
   db.url=jdbc:mysql://localhost:3306/aeroconnect
   db.username=root
   db.password=your-mysql-root-password
   ```
3. **Important:** This file is in `.gitignore` so it won't be committed to version control.

### Step 3: Default Seed Accounts

After running the schema, you'll have these pre-configured accounts:

| Role       | Email                      | Password      | Purpose                |
|------------|----------------------------|---------------|------------------------|
| Admin      | `admin@aeroconnect.com`    | `Admin@123`   | Admin dashboard access |
| Passenger  | `john.doe@example.com`     | `Pass@1234`   | Passenger dashboard    |

**Passwords are BCrypt-hashed in the database.** You can create additional accounts via the registration page.

---

## Building the Project

### Step 1: Navigate to Project Directory

```bash
cd D:\aero-connect-project\AeroConnect
```

### Step 2: Build with Maven

```bash
mvn clean package
```

This will:
- Clean previous builds
- Download all dependencies
- Compile Java source code
- Run tests (if any)
- Package the WAR file: `target/aeroconnect.war`

**Expected output:**
```
BUILD SUCCESS
```

If you see errors:
- Ensure Java 17+ is installed and in your PATH
- Ensure Maven is installed and in your PATH
- Verify internet connection (Maven downloads dependencies)

### Step 3: Verify WAR File

Check that the WAR file was created:
```bash
ls -la target/aeroconnect.war
```

---

## Deploying to Tomcat

### Option 1: Using IDE (IntelliJ IDEA / Eclipse)

1. **Configure Tomcat Server:**
   - Go to Run → Edit Configurations (IntelliJ) or Servers (Eclipse)
   - Add Tomcat Server and point to your Tomcat installation folder

2. **Deploy Application:**
   - Right-click the project → Run on Server
   - Select your configured Tomcat instance
   - IDE will automatically build, package, and deploy

3. **Access the App:**
   - Open browser: `http://localhost:8080/aeroconnect/`

### Option 2: Manual Deployment

1. **Copy WAR file to Tomcat:**
   ```bash
   copy target/aeroconnect.war C:\apache-tomcat-10.1.x\webapps\
   ```

2. **Start Tomcat:**
   ```bash
   # On Windows
   C:\apache-tomcat-10.1.x\bin\startup.bat

   # On macOS/Linux
   /path/to/apache-tomcat-10.1.x/bin/startup.sh
   ```

3. **Tomcat will auto-deploy** the WAR file. Wait 10-15 seconds for deployment to complete.

4. **Access the App:**
   - Open browser: `http://localhost:8080/aeroconnect/`

5. **Monitor Logs:**
   ```bash
   # Watch the Tomcat console or check logs
   C:\apache-tomcat-10.1.x\logs\catalina.out
   ```

### Troubleshooting Deployment

| Issue | Solution |
|-------|----------|
| `404 Not Found` | Wait for Tomcat to finish deploying (check logs) |
| `Database connection error` | Verify MySQL is running and credentials are correct |
| `Port 8080 already in use` | Change Tomcat port or kill process using that port |
| `ClassNotFoundException: MySQL driver` | Ensure pom.xml dependencies are downloaded (run `mvn clean package`) |

---

## Running the Application

### Access Points

Once deployed to Tomcat, navigate to:

| Page | URL | Purpose |
|------|-----|---------|
| **Home** | `http://localhost:8080/aeroconnect/home` | Landing page |
| **Login/Register** | `http://localhost:8080/aeroconnect/auth/login` | User authentication |
| **Flight Search** | `http://localhost:8080/aeroconnect/flights/search` | Search for flights |
| **Passenger Dashboard** | `http://localhost:8080/aeroconnect/passenger/dashboard` | View bookings & profile |
| **Admin Dashboard** | `http://localhost:8080/aeroconnect/admin/dashboard` | Admin panel (flights, bookings, passengers) |

### Test with Seed Accounts

1. **Login as Admin:**
   - Email: `admin@aeroconnect.com`
   - Password: `Admin@123`
   - Access: Admin dashboard with flight & booking management

2. **Login as Passenger:**
   - Email: `john.doe@example.com`
   - Password: `Pass@1234`
   - Access: Search flights, make bookings, manage profile

---

## Project Structure

```
AeroConnect/
├── pom.xml                          # Maven configuration & dependencies
├── sql/
│   └── schema.sql                   # Database schema & seed data
├── src/main/
│   ├── java/com/aeroconnect/
│   │   ├── controller/              # Servlets (HTTP request handlers)
│   │   │   ├── admin/               # Admin servlets
│   │   │   ├── passenger/           # Passenger servlets
│   │   │   └── *.Servlet.java
│   │   ├── dao/                     # Data Access Objects (DB queries)
│   │   ├── model/                   # Entity classes (User, Flight, Booking, etc.)
│   │   ├── service/                 # Business logic layer
│   │   ├── filter/                  # Servlet filters (auth, encoding)
│   │   └── util/                    # Utility classes (DatabaseUtil, PasswordUtil, etc.)
│   ├── resources/
│   │   ├── db.properties            # Database config (create this locally)
│   │   └── logback.xml              # Logging configuration
│   └── webapp/
│       ├── WEB-INF/
│       │   ├── web.xml              # Servlet mappings & filters
│       │   └── views/               # JSP templates
│       │       ├── admin/           # Admin pages
│       │       ├── passenger/       # Passenger pages
│       │       └── common/          # Shared components
│       ├── assets/
│       │   ├── css/                 # Stylesheets
│       │   └── js/                  # JavaScript files
│       └── index.jsp                # Welcome page
└── target/                          # Build output (created after `mvn package`)
    └── aeroconnect.war             # Deployable WAR file
```

---

## Key Configuration Files

### 1. **pom.xml** — Maven Dependencies
Defines all Java libraries needed:
- **Jakarta Servlet API 6.0** — Web framework
- **MySQL Connector 8.3.0** — Database driver
- **BCrypt 0.10.2** — Password hashing
- **SLF4J + Logback** — Logging
- **JSTL 3.0.1** — JSP tag library

**Note:** No changes needed unless adding new dependencies.

### 2. **web.xml** — Servlet Configuration
Defines:
- URL mappings for all servlets
- Authentication filters
- Session timeout (60 minutes)
- Welcome file (index.jsp)
- Error pages (404, 500, 403)

**Note:** Already configured; no changes needed.

### 3. **DatabaseUtil.java** — Database Connection
Reads credentials from (in order):
1. **Environment variables:** `AEROCONNECT_DB_URL`, `AEROCONNECT_DB_USER`, `AEROCONNECT_DB_PASSWORD`
2. **Classpath resource:** `db.properties`

You must set one of these to connect to your database.

---

## Troubleshooting

### Common Issues & Solutions

#### **Issue: "Failed to load db.properties"**
**Cause:** Database credentials not configured.
**Solution:**
- Create `src/main/resources/db.properties` with your MySQL credentials, OR
- Set environment variables `AEROCONNECT_DB_URL`, `AEROCONNECT_DB_USER`, `AEROCONNECT_DB_PASSWORD`

#### **Issue: "Cannot connect to database"**
**Cause:** MySQL not running or wrong credentials.
**Solution:**
1. Start MySQL: `mysql.server start` (macOS) or Windows Services
2. Verify connection: `mysql -u root -p -e "SELECT 1"`
3. Check credentials in db.properties or environment variables

#### **Issue: "Port 8080 already in use"**
**Cause:** Another service using Tomcat's default port.
**Solution:**
- Change Tomcat port in `conf/server.xml` (search for `port="8080"`)
- Or kill the process using port 8080

#### **Issue: "404 Page Not Found" on deployment**
**Cause:** Application not deployed yet or wrong URL.
**Solution:**
1. Check Tomcat logs: `logs/catalina.out`
2. Wait 10-15 seconds for deployment
3. Verify URL: `http://localhost:8080/aeroconnect/home`

#### **Issue: "ClassNotFoundException: com.mysql.cj.jdbc.Driver"**
**Cause:** MySQL driver JAR not in classpath.
**Solution:**
- Run `mvn clean package` to download dependencies
- Ensure `~/.m2/repository/com/mysql/` contains mysql-connector JAR

#### **Issue: Login fails or passwords don't work**
**Cause:** Database not populated with seed data.
**Solution:**
- Run schema.sql again: `mysql -u root -p < sql/schema.sql`
- Verify seed accounts exist: `SELECT email, role FROM users;`

---

## Development Workflow

### 1. **Code Changes**
   - Edit Java files in `src/main/java/`
   - Edit JSP views in `src/main/webapp/WEB-INF/views/`
   - Edit styles in `src/main/webapp/assets/css/`

### 2. **Rebuild & Redeploy**
   ```bash
   # Stop Tomcat (if running)
   # Then:
   mvn clean package
   
   # Copy WAR to Tomcat webapps/ or redeploy via IDE
   ```

### 3. **Testing**
   - Access pages in browser: `http://localhost:8080/aeroconnect/`
   - Check logs: `catalina.out` or IDE console

### 4. **Version Control**
   ```bash
   git add src/
   git commit -m "Your change description"
   git push
   ```

   **Note:** `db.properties` and `target/` are in `.gitignore` — they won't be committed.

---

## IDE Setup (Recommended)

### **IntelliJ IDEA (Recommended)**

1. **Open Project:**
   - File → Open → Select `AeroConnect` folder

2. **Configure JDK:**
   - File → Project Structure → Project → Set SDK to JDK 17+

3. **Configure Tomcat:**
   - Run → Edit Configurations → + → Tomcat Server (Local)
   - Set path to your Tomcat installation
   - Deployment: Add artifact `aeroconnect:war`

4. **Run Application:**
   - Click Run button or press Shift+F10
   - IDE will build, deploy, and launch in browser

### **Eclipse IDE**

1. **Import Project:**
   - File → Import → Existing Maven Projects → Select `AeroConnect` folder

2. **Configure Tomcat:**
   - Window → Preferences → Server → Runtime Environments → Add Tomcat 10.1

3. **Deploy:**
   - Right-click project → Run As → Run on Server → Select Tomcat

### **VS Code**

1. **Install Extensions:**
   - Extension Pack for Java
   - Apache Tomcat for Java
   - Maven for Java

2. **Open Workspace:** `File → Open Folder` → Select `AeroConnect`

3. **Configure Tomcat:**
   - Use command palette (Ctrl+Shift+P): `Apache: Start Tomcat`

---

## Do You Need Owner's Database Access?

### Short Answer: **No** (for local development)

**Why:**
- The provided `sql/schema.sql` script is complete and self-contained
- You can run it with your own local MySQL instance
- Seed data (test flights, users, etc.) are included

### When You'd Need Owner's Access:

| Scenario | Need Owner Access? | Alternative |
|----------|-------------------|-------------|
| **Local development** | ❌ No | Use local MySQL + schema.sql |
| **Production database** | ✅ Yes | Request connection string & credentials |
| **Staging/testing data** | ✅ Possibly | Request database dump or access |
| **Backup/recovery** | ✅ Yes | Request from database admin |
| **Deployment to live server** | ✅ Yes | Coordinate with DevOps team |

---

## Summary Checklist

Before you start coding, ensure you've completed:

- [ ] **JDK 17+** installed and in PATH
- [ ] **Maven 3.8.1+** installed and in PATH
- [ ] **MySQL 8.x** installed, running, and accessible
- [ ] **Tomcat 10.1+** downloaded and extracted
- [ ] **Database created:** `aeroconnect` with all tables populated via schema.sql
- [ ] **Credentials set** via environment variables OR `db.properties` file
- [ ] **Project built:** `mvn clean package` succeeds with `BUILD SUCCESS`
- [ ] **Application deployed** to Tomcat
- [ ] **Access verified:** `http://localhost:8080/aeroconnect/home` loads successfully
- [ ] **Login tested** with seed accounts (admin@aeroconnect.com / john.doe@example.com)

---

## Next Steps

1. **Explore the admin panel:** Manage flights, bookings, passengers
2. **Book a flight:** Use passenger account to search and book flights
3. **Review code:** Start with `src/main/java/com/aeroconnect/controller/` to understand request flow
4. **Make changes:** Modify views, business logic, add features
5. **Commit to Git:** Track your progress with version control

---

## Support

If you encounter issues not covered here:

1. **Check Tomcat logs:** `logs/catalina.out` or IDE console
2. **Verify MySQL:** `mysql -u root -p -e "USE aeroconnect; SHOW TABLES;"`
3. **Review pom.xml:** Ensure all dependencies are downloaded
4. **Re-run schema:** `mysql -u root -p < sql/schema.sql` to reset database

---

**Happy coding! 🚀**

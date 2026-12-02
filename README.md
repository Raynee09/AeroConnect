# AeroConnect - Airline Reservation & Management System

## Overview

AeroConnect is a professional Java-based airline reservation and management system built with Jakarta EE, featuring a complete booking workflow with interactive 2D seat selection, secure payment processing, and comprehensive admin controls.

## Key Features

### Passenger Features
- **User Registration & Authentication** - Secure account creation with BCrypt password hashing
- **Flight Search** - Multi-criteria search (origin, destination, date, class)
- **Flight Details** - Comprehensive flight information with real-time availability
- **Interactive 2D Seat Selection** - Visual seat map with color-coded availability:
  - 🟢 Green: Available seats
  - ⚫ Gray: Already booked
  - 🔴 Red: Temporarily on hold
  - 🔵 Blue: Your selection
- **Smart Seat Recommendations** - AI-powered suggestions based on preferences (window/aisle, legroom, quiet zones)
- **5-Minute Temporary Holds** - Reserve seats while completing booking
- **Passenger Information Management** - Store multiple passenger details
- **Secure Payment Processing** - Complete transaction workflow
- **Booking Confirmation** - Instant confirmation with booking reference
- **E-Boarding Pass Generation** - Digital boarding passes

### Admin Features
- **Dashboard** - Overview of system status and metrics
- **Flight Management** - Full CRUD operations for flights
- **Booking Management** - View, modify, and cancel bookings
- **Passenger Management** - Access to passenger information
- **Aircraft Management** - Configure aircraft and seat maps

### Security Features
- **BCrypt Password Hashing** (cost factor 12)
- **CSRF Token Protection** on all state-changing operations
- **SQL Injection Prevention** via prepared statements
- **Session Management** with HttpOnly cookies
- **Role-Based Access Control** (Passenger/Admin)
- **Secure Headers** (X-Frame-Options, X-Content-Type-Options, CSP)

## Technology Stack

| Component | Technology | Version |
|-----------|-----------|---------|
| **Language** | Java | 17 |
| **Framework** | Jakarta EE (Servlet, JSP, JSTL) | Jakarta EE 10 |
| **Server** | Apache Tomcat | 10.1+ |
| **Database** | MySQL | 8.x |
| **Build Tool** | Maven | 3.9+ |
| **Password Hashing** | BCrypt | 0.10.2 |
| **Logging** | SLF4J + Logback | 2.0.12 / 1.4.14 |

## Architecture

AeroConnect follows the **Model-View-Controller (MVC)** pattern with clear separation of concerns:

```
┌─────────────────────────────────────────────────────────┐
│                        CLIENT                            │
│                   (Browser / JSP)                        │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────┐
│                   CONTROLLER LAYER                       │
│              (Servlets - HTTP Handling)                  │
│  AuthServlet │ FlightSearchServlet │ BookingServlet     │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────┐
│                    SERVICE LAYER                         │
│                  (Business Logic)                        │
│  AuthService │ FlightService │ SeatSelectionService     │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────┐
│                      DAO LAYER                           │
│              (Database Operations)                       │
│      UserDAO │ FlightDAO │ BookingDAO │ SeatDAO         │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────┐
│                       DATABASE                           │
│                     MySQL 8.x                            │
└─────────────────────────────────────────────────────────┘
```

### Package Structure

```
src/main/java/com/aeroconnect/
├── controller/          # Servlets (HTTP request handling)
│   ├── admin/          # Admin-specific servlets
│   └── passenger/      # Passenger-specific servlets
├── service/            # Business logic layer
├── dao/                # Data Access Objects
├── model/              # Entity classes (POJOs)
│   └── dto/            # Data Transfer Objects
├── filter/             # Servlet filters (Auth, CSRF, Encoding)
├── util/               # Utility classes
└── config/             # Configuration classes

src/main/webapp/
├── WEB-INF/
│   ├── web.xml         # Servlet mappings & configuration
│   └── views/          # JSP views
│       ├── admin/      # Admin pages
│       ├── passenger/  # Passenger pages
│       ├── public/     # Public pages (login, register)
│       └── common/     # Shared components (header, footer)
└── assets/             # Static resources
    ├── css/            # Stylesheets
    └── js/             # JavaScript
```

## Quick Start

### Prerequisites

- **Java JDK 17** or higher
- **Apache Tomcat 10.1** or higher (Jakarta EE 10 compatible)
- **MySQL 8.x**
- **Maven 3.9** or higher

### Installation

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd AeroConnect
   ```

2. **Set up the database**
   ```bash
   # Create database and run migrations in order
   mysql -u root -p < sql/schema.sql
   mysql -u root -p aeroconnect < sql/01_seat_selection_enhancement.sql
   mysql -u root -p aeroconnect < sql/02_passenger_details.sql
   ```
   See [sql/README.md](sql/README.md) for detailed instructions.

3. **Configure database connection**
   
   **Option A: Using db.properties (Development)**
   ```bash
   cp src/main/resources/db.properties.example src/main/resources/db.properties
   # Edit db.properties with your MySQL credentials
   ```

   **Option B: Using environment variables (Production)**
   ```bash
   export AEROCONNECT_DB_URL=jdbc:mysql://localhost:3306/aeroconnect
   export AEROCONNECT_DB_USER=your_username
   export AEROCONNECT_DB_PASSWORD=your_password
   ```

4. **Build the application**
   ```bash
   mvn clean package
   ```
   This creates `target/aeroconnect.war`

5. **Deploy to Tomcat**
   ```bash
   # Copy WAR to Tomcat webapps directory
   cp target/aeroconnect.war /path/to/tomcat/webapps/
   
   # Start Tomcat
   /path/to/tomcat/bin/startup.sh   # Linux/Mac
   /path/to/tomcat/bin/startup.bat  # Windows
   ```

6. **Access the application**
   ```
   http://localhost:8080/aeroconnect/home
   ```

### Default Accounts

| Email | Password | Role |
|-------|----------|------|
| admin@aeroconnect.com | Admin@123 | Administrator |
| passenger@aeroconnect.com | Pass@123 | Passenger |

> **⚠️ Security Note:** Change these default passwords immediately in production!

## Build Commands

```bash
# Clean build directory
mvn clean

# Compile source code
mvn compile

# Run unit tests
mvn test

# Package WAR file
mvn package

# Package without tests (faster)
mvn package -DskipTests

# Build with production profile
mvn clean package -Pprod

# Run integration tests
mvn verify -Pintegration-tests

# Check WAR contents
jar -tf target/aeroconnect.war
```

## API Endpoints (Servlet Mappings)

### Public Endpoints
- `GET /home` - Landing page
- `GET /auth/login` - Login page
- `POST /auth/login` - Authenticate user
- `GET /auth/register` - Registration page
- `POST /auth/register` - Create account
- `POST /auth/logout` - Logout

### Passenger Endpoints (Requires Authentication)
- `GET /passenger/dashboard` - User dashboard
- `GET /flight/search` - Search flights
- `POST /flight/search` - Execute search
- `GET /flight/details` - Flight details
- `POST /booking/create` - Initiate booking
- `GET /booking/seat-selection` - Seat selection page
- `POST /booking/seat-selection/api/*` - Seat API endpoints
- `GET /booking/passenger-details` - Passenger info form
- `POST /booking/passenger-details` - Save passenger info
- `GET /booking/review` - Review booking
- `POST /booking/payment` - Process payment
- `GET /booking/confirmation` - Confirmation page
- `GET /booking/eticket` - Generate e-boarding pass

### Admin Endpoints (Requires Admin Role)
- `GET /admin/dashboard` - Admin dashboard
- `GET /admin/flights` - Manage flights
- `POST /admin/flights` - Create/update/delete flights
- `GET /admin/bookings` - Manage bookings
- `GET /admin/passengers` - Manage passengers

## Database Schema

The system uses 11 tables organized around core entities:

| Table | Purpose |
|-------|---------|
| `users` | User accounts and authentication |
| `aircraft` | Aircraft configurations |
| `flights` | Flight schedules |
| `seats` | Physical seat configurations |
| `flight_seat_inventory` | Real-time seat availability and holds |
| `seat_preferences` | User seat preferences |
| `passenger_info` | Passenger personal details |
| `bookings` | Booking records |
| `booking_seats` | Seat assignments per booking |
| `payments` | Payment transactions |
| `boarding_passes` | E-boarding pass data |

See [sql/README.md](sql/README.md) for detailed schema documentation.

## Development

### Project Setup (IDE)

1. **Import as Maven project** in your IDE (IntelliJ IDEA, Eclipse, VSCode)
2. **Configure Tomcat 10.1+** as application server
3. **Set Java version to 17**
4. **Configure database connection** (see Installation step 3)

### Running Tests

```bash
# Run all unit tests
mvn test

# Run specific test class
mvn test -Dtest=PasswordUtilTest

# Run tests with verbose output
mvn test -X
```

### Logging

Application uses SLF4J with Logback. Configuration file: `src/main/resources/logback.xml`

Log levels:
- **ERROR** - Critical failures (database errors, payment failures)
- **WARN** - Potential issues (invalid input, deprecated usage)
- **INFO** - Important events (login, booking creation, payment)
- **DEBUG** - Detailed flow (method calls, query parameters)

## Deployment

See [DEPLOYMENT.md](DEPLOYMENT.md) for comprehensive deployment checklist and instructions.

**Production deployment checklist:**
- [ ] Run all tests: `mvn test`
- [ ] Build production WAR: `mvn clean package -Pprod`
- [ ] Set environment variables for database connection
- [ ] Run database migrations
- [ ] Backup production database before deployment
- [ ] Deploy WAR to Tomcat
- [ ] Verify application health
- [ ] Monitor logs for errors

## Security Best Practices

- **Never commit `db.properties`** with actual credentials to version control
- **Use environment variables** for production database credentials
- **Change default passwords** immediately after deployment
- **Use HTTPS** in production (configure Tomcat SSL)
- **Regular security updates** - keep dependencies updated
- **Database backups** - implement automated backup strategy
- **Monitor logs** - watch for suspicious activity

## Troubleshooting

### Build Issues

**Problem:** Maven compilation fails  
**Solution:** Ensure Java 17 is installed: `java -version`

**Problem:** Dependency download errors  
**Solution:** Clear Maven cache: `mvn clean -U`

### Runtime Issues

**Problem:** 404 on application access  
**Solution:** Verify WAR deployed correctly: check `tomcat/webapps/aeroconnect/` exists

**Problem:** Database connection refused  
**Solution:** Check MySQL running: `systemctl status mysql` or `net start MySQL` (Windows)

**Problem:** 500 Internal Server Error  
**Solution:** Check Tomcat logs: `tail -f tomcat/logs/catalina.out`

### Database Issues

**Problem:** Table doesn't exist  
**Solution:** Ensure all migrations ran in order (see sql/README.md)

**Problem:** Authentication fails  
**Solution:** Verify user exists: `SELECT * FROM users;`

## Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/my-feature`
3. Write tests for new functionality
4. Ensure all tests pass: `mvn test`
5. Commit changes: `git commit -m "feat: add my feature"`
6. Push to branch: `git push origin feature/my-feature`
7. Create a Pull Request

### Coding Standards

- Follow Java naming conventions (PascalCase for classes, camelCase for methods)
- Write JavaDoc for all public classes and methods
- Use meaningful variable names
- Keep methods focused and under 50 lines
- Handle exceptions appropriately
- Use try-with-resources for all JDBC operations
- Write unit tests for new utility methods
- Write integration tests for new DAO methods

## License

[Specify your license here]

## Support

For detailed setup instructions, see [LOCAL.md](LOCAL.md).  
For deployment guide, see [DEPLOYMENT.md](DEPLOYMENT.md).  
For database documentation, see [sql/README.md](sql/README.md).

---

**Version:** 1.0-SNAPSHOT  
**Last Updated:** December 2024  
**Status:** ✅ Production-Ready

# AeroConnect - Future Enhancements & Technical Roadmap

This document tracks potential improvements, feature requests, and technical debt that could enhance AeroConnect in future iterations.

---

## Priority 1: High Impact Features

### Email Notification System
**Status:** 📋 Planned  
**Effort:** Medium (1-2 weeks)  
**Value:** High

- [ ] Implement email service (JavaMail API or SendGrid)
- [ ] Booking confirmation emails with booking reference
- [ ] Payment receipt emails with transaction details
- [ ] Boarding pass emails with QR code
- [ ] Flight change/cancellation notifications
- [ ] Email template system (HTML templates)
- [ ] Email queue for async sending
- [ ] Retry logic for failed emails

**Technical Requirements:**
- Add JavaMail API or third-party email service SDK
- Create `EmailService` class in service layer
- Design HTML email templates
- Add email configuration to `db.properties` or environment variables

---

### PDF Boarding Pass Generation
**Status:** 📋 Planned  
**Effort:** Medium (1 week)  
**Value:** High

- [ ] Integrate PDF generation library (iText or Apache PDFBox)
- [ ] Design boarding pass layout (A4/Letter format)
- [ ] Include QR code with booking reference
- [ ] Include barcode for gate scanning
- [ ] Passenger details, flight info, seat number, gate
- [ ] Generate and download PDF via `/booking/eticket/pdf` endpoint
- [ ] Attach PDF to confirmation email

**Technical Requirements:**
- Add iText or Apache PDFBox dependency to pom.xml
- Create `BoardingPassPDFGenerator` utility class
- Design PDF template matching airline industry standards

---

### Real-Time Seat Availability Updates
**Status:** 📋 Planned  
**Effort:** High (2-3 weeks)  
**Value:** High

- [ ] Implement WebSocket support (Jakarta WebSocket API)
- [ ] Push seat status changes to all active users viewing same flight
- [ ] Update seat map UI in real-time when other users select/release seats
- [ ] Show "X users viewing this flight" indicator
- [ ] Handle connection drops gracefully

**Technical Requirements:**
- Add Jakarta WebSocket API dependency
- Create WebSocket endpoint: `/ws/seat-updates/{flightId}`
- Update `seatSelection.js` to use WebSocket instead of polling
- Implement server-side broadcast mechanism

---

### Booking Cancellation Workflow
**Status:** 📋 Planned  
**Effort:** Medium (1-2 weeks)  
**Value:** High

- [ ] Add "Cancel Booking" button on passenger dashboard
- [ ] Implement cancellation policy enforcement (24-hour window, etc.)
- [ ] Release seats back to flight inventory
- [ ] Update booking status to `CANCELLED`
- [ ] Process refunds (integrate with payment gateway)
- [ ] Send cancellation confirmation email
- [ ] Admin ability to cancel bookings with reason

**Database Changes:**
```sql
-- Add cancellation fields to bookings table
ALTER TABLE bookings ADD COLUMN cancelled_at DATETIME NULL;
ALTER TABLE bookings ADD COLUMN cancellation_reason VARCHAR(500) NULL;
ALTER TABLE bookings ADD COLUMN refund_status ENUM('NONE', 'PENDING', 'PROCESSED') DEFAULT 'NONE';
```

---

### Flight Check-In Feature
**Status:** 📋 Planned  
**Effort:** High (2-3 weeks)  
**Value:** High

- [ ] Add "Check-In" button (available 24 hours before flight)
- [ ] Online check-in workflow (verify passenger details)
- [ ] Generate boarding pass after check-in
- [ ] Seat change option during check-in (if available seats)
- [ ] Check-in status tracking
- [ ] Mobile-friendly check-in flow

**Database Changes:**
```sql
-- Add check-in fields
ALTER TABLE bookings ADD COLUMN checked_in_at DATETIME NULL;
ALTER TABLE boarding_passes ADD COLUMN gate VARCHAR(10) NULL;
ALTER TABLE boarding_passes ADD COLUMN boarding_time DATETIME NULL;
```

---

## Priority 2: User Experience Improvements

### Advanced Flight Filtering
**Status:** 📋 Planned  
**Effort:** Low (3-5 days)  
**Value:** Medium

- [ ] Filter by number of stops (direct, 1 stop, 2+ stops)
- [ ] Price range slider
- [ ] Departure time ranges (morning, afternoon, evening, night)
- [ ] Flight duration maximum
- [ ] Airline preferences
- [ ] Sort by price, duration, departure time
- [ ] Save search filters as preferences

**Technical Changes:**
- Extend `FlightSearchServlet` to handle additional parameters
- Update `FlightDAO.search()` to build dynamic queries
- Enhance flight search JSP with filter UI

---

### Seat Map Zoom & Pan
**Status:** 📋 Planned  
**Effort:** Low (3-5 days)  
**Value:** Medium

- [ ] Add zoom controls (+/-) for large aircraft (777, A380)
- [ ] Pan/drag seat map for better navigation
- [ ] Responsive design for tablet/mobile
- [ ] Keyboard navigation (arrow keys)
- [ ] Touch gestures for mobile (pinch to zoom)

**Technical Changes:**
- Enhance `seatSelection.js` with zoom/pan logic
- Use CSS transforms for smooth scaling
- Add touch event handlers for mobile

---

### Passenger Profile Auto-Fill
**Status:** 📋 Planned  
**Effort:** Low (2-3 days)  
**Value:** Medium

- [ ] Store passenger details in user profile
- [ ] Auto-fill passenger form from profile on subsequent bookings
- [ ] Multiple passenger profiles (family members)
- [ ] "Use saved profile" dropdown
- [ ] Edit profile functionality

**Database Changes:**
```sql
-- Create user_profiles table
CREATE TABLE user_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    date_of_birth DATE NOT NULL,
    passport_number VARCHAR(20),
    nationality VARCHAR(50),
    email VARCHAR(255),
    phone VARCHAR(20),
    FOREIGN KEY (user_id) REFERENCES users(id)
);
```

---

### Multi-Language Support (i18n)
**Status:** 📋 Planned  
**Effort:** High (3-4 weeks)  
**Value:** Medium

- [ ] Internationalization framework (Java ResourceBundle)
- [ ] Language selector dropdown (EN, ES, FR, DE, etc.)
- [ ] Translate all UI strings
- [ ] Currency conversion for prices
- [ ] Date/time formatting per locale
- [ ] Right-to-left (RTL) support for Arabic/Hebrew

**Technical Requirements:**
- Create `messages_en.properties`, `messages_es.properties`, etc.
- Use `<fmt:message>` tags in JSPs
- Add locale selection to user session
- Use `NumberFormat` for currency display

---

### Dark Mode Toggle
**Status:** 📋 Planned  
**Effort:** Low (2-3 days)  
**Value:** Low

- [ ] Dark mode CSS theme
- [ ] Toggle button in header
- [ ] Save preference in user session/cookie
- [ ] Respect system preference (`prefers-color-scheme`)

**Technical Changes:**
- Create `dark-mode.css` stylesheet
- Add JavaScript toggle logic
- Store preference in localStorage

---

## Priority 3: Admin Tools

### Admin Analytics Dashboard
**Status:** 📋 Planned  
**Effort:** High (2-3 weeks)  
**Value:** High

- [ ] Revenue metrics (daily, weekly, monthly)
- [ ] Popular routes report
- [ ] Booking trends over time (chart visualization)
- [ ] Load factor per flight (% seats filled)
- [ ] Average booking value
- [ ] User registration trends
- [ ] Payment success/failure rates
- [ ] Export reports to CSV/Excel

**Technical Requirements:**
- Create `AnalyticsService` with complex aggregation queries
- Use Chart.js or D3.js for data visualization
- Add date range picker for reports
- Implement CSV export functionality

---

### Bulk Flight Import (CSV/Excel)
**Status:** 📋 Planned  
**Effort:** Medium (1 week)  
**Value:** Medium

- [ ] Upload CSV/Excel file with flight schedule
- [ ] Validate data format before import
- [ ] Preview flights before confirming import
- [ ] Batch insert flights into database
- [ ] Error reporting for invalid rows
- [ ] Template download for correct format

**File Format:**
```csv
flight_number,origin,destination,departure_time,arrival_time,aircraft_id,economy_price,business_price
AC101,JFK,LAX,2024-06-15 08:00,2024-06-15 11:30,1,250.00,750.00
```

---

### Seat Map Editor for Aircraft
**Status:** 📋 Planned  
**Effort:** High (3-4 weeks)  
**Value:** Medium

- [ ] Visual drag-and-drop seat map editor
- [ ] Configure rows, columns, seat classes
- [ ] Mark exit rows, washrooms, galleys
- [ ] Configure extra legroom seats
- [ ] Assign seat characteristics (window, aisle, middle)
- [ ] Save custom aircraft configurations
- [ ] Clone existing aircraft configurations

---

### Automated Flight Delay Notifications
**Status:** 📋 Planned  
**Effort:** Medium (1-2 weeks)  
**Value:** High

- [ ] Admin can mark flight as delayed with new time
- [ ] Automatically email all passengers on that flight
- [ ] SMS notifications (optional, requires SMS gateway)
- [ ] Push notifications (future mobile app)
- [ ] Delay reason input
- [ ] Log all delay notifications

**Database Changes:**
```sql
ALTER TABLE flights ADD COLUMN status ENUM('SCHEDULED', 'DELAYED', 'CANCELLED', 'DEPARTED', 'ARRIVED') DEFAULT 'SCHEDULED';
ALTER TABLE flights ADD COLUMN delay_minutes INT DEFAULT 0;
ALTER TABLE flights ADD COLUMN delay_reason VARCHAR(500) NULL;
```

---

### Booking Refund Management
**Status:** 📋 Planned  
**Effort:** Medium (1-2 weeks)  
**Value:** Medium

- [ ] Admin interface to process refunds
- [ ] Partial refund support (cancellation fees)
- [ ] Refund approval workflow
- [ ] Integration with payment gateway refund API
- [ ] Refund history tracking
- [ ] Automated refund emails

---

## Priority 4: Technical Debt & Infrastructure

### Comprehensive Integration Test Suite
**Status:** 📋 Planned  
**Effort:** High (2-3 weeks)  
**Value:** High

- [ ] Integration tests for all DAO classes
- [ ] End-to-end booking workflow test
- [ ] Authentication flow tests
- [ ] Payment processing tests (mocked gateway)
- [ ] Seat selection concurrency tests
- [ ] Admin CRUD operation tests
- [ ] Test database setup/teardown automation
- [ ] CI/CD integration with test execution

**Technical Requirements:**
- Use `maven-failsafe-plugin` for integration tests
- Create test database with Docker or H2
- Write tests in `src/test/java` with `*IT.java` naming

---

### API Rate Limiting
**Status:** 📋 Planned  
**Effort:** Medium (1 week)  
**Value:** Medium

- [ ] Implement rate limiting filter
- [ ] Limit requests per IP address (e.g., 100/minute)
- [ ] Limit authentication attempts (prevent brute force)
- [ ] Return HTTP 429 (Too Many Requests) when exceeded
- [ ] Whitelist admin IPs from rate limiting
- [ ] Configurable rate limits via properties file

**Technical Implementation:**
- Create `RateLimitFilter` using Guava's `RateLimiter`
- Track request counts per IP in memory or Redis
- Add filter to `web.xml` before `AuthFilter`

---

### Redis Caching Layer
**Status:** 📋 Planned  
**Effort:** High (2-3 weeks)  
**Value:** High

- [ ] Integrate Redis for caching
- [ ] Cache flight search results (5-minute TTL)
- [ ] Cache seat availability (1-minute TTL)
- [ ] Cache user sessions (replace Tomcat session)
- [ ] Invalidate cache on data changes
- [ ] Cache hit/miss metrics

**Technical Requirements:**
- Add Jedis or Lettuce Redis client dependency
- Create `CacheService` abstraction
- Configure Redis connection pool
- Add cache annotations or manual caching in service layer

---

### Database Connection Pool Monitoring
**Status:** 📋 Planned  
**Effort:** Low (2-3 days)  
**Value:** Medium

- [ ] Implement HikariCP connection pooling (optional enhancement from plan)
- [ ] Expose connection pool metrics via JMX
- [ ] Log connection pool statistics periodically
- [ ] Alert on connection pool exhaustion
- [ ] Dashboard showing active/idle connections

---

### Automated Database Backup Script
**Status:** 📋 Planned  
**Effort:** Low (1-2 days)  
**Value:** High

- [ ] Bash/Python script for `mysqldump`
- [ ] Scheduled via cron (daily at 2 AM)
- [ ] Compress backups with gzip
- [ ] Rotate old backups (keep 30 days)
- [ ] Upload to S3 or cloud storage
- [ ] Email notification on backup success/failure
- [ ] Verify backup integrity

**Script Template:**
```bash
#!/bin/bash
# /opt/aeroconnect/backup.sh
DATE=$(date +%Y%m%d_%H%M%S)
BACKUP_DIR="/backups/aeroconnect"
FILE="$BACKUP_DIR/aeroconnect_$DATE.sql.gz"

mysqldump -u backup_user -p$DB_PASSWORD aeroconnect | gzip > $FILE

# Upload to S3
aws s3 cp $FILE s3://my-backups/aeroconnect/

# Cleanup old backups (keep 30 days)
find $BACKUP_DIR -name "*.sql.gz" -mtime +30 -delete
```

---

## Priority 5: DevOps & Deployment

### Docker Containerization
**Status:** 📋 Planned  
**Effort:** Medium (1 week)  
**Value:** High

- [ ] Create `Dockerfile` for application
- [ ] Multi-stage build (Maven build + Tomcat runtime)
- [ ] Docker Compose file with MySQL container
- [ ] Environment variable configuration
- [ ] Volume mounts for logs and data persistence
- [ ] Health check endpoint

**Dockerfile:**
```dockerfile
# Build stage
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -Pprod

# Runtime stage
FROM tomcat:10.1-jdk17
COPY --from=build /app/target/aeroconnect.war /usr/local/tomcat/webapps/
EXPOSE 8080
CMD ["catalina.sh", "run"]
```

---

### CI/CD Pipeline
**Status:** 📋 Planned  
**Effort:** High (2 weeks)  
**Value:** High

- [ ] GitHub Actions or Jenkins pipeline
- [ ] Automated build on every commit
- [ ] Run unit tests automatically
- [ ] Run integration tests on PR
- [ ] Automated deployment to staging on merge to `develop`
- [ ] Manual approval for production deployment
- [ ] Build status badges in README
- [ ] Slack/email notifications on build failure

**GitHub Actions Example:**
```yaml
name: Build and Test
on: [push, pull_request]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with:
          java-version: '17'
      - run: mvn clean test
      - run: mvn package -Pprod
```

---

### Automated Deployment Scripts
**Status:** 📋 Planned  
**Effort:** Low (3-5 days)  
**Value:** Medium

- [ ] Bash/Ansible scripts for deployment
- [ ] One-command deployment: `./deploy.sh production`
- [ ] Automated backup before deployment
- [ ] Automated rollback on failure
- [ ] Deployment logging
- [ ] Deployment notification (Slack/email)

---

### Health Check Endpoints
**Status:** 📋 Planned  
**Effort:** Low (1 day)  
**Value:** High

- [ ] `/health` endpoint returning JSON status
- [ ] Check database connectivity
- [ ] Check disk space
- [ ] Check memory usage
- [ ] Return HTTP 200 if healthy, 503 if unhealthy
- [ ] Integrate with load balancer health checks

**HealthCheckServlet:**
```java
@WebServlet("/health")
public class HealthCheckServlet extends HttpServlet {
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        boolean dbHealthy = checkDatabase();
        boolean diskHealthy = checkDiskSpace();
        
        if (dbHealthy && diskHealthy) {
            resp.setStatus(200);
            resp.getWriter().write("{\"status\":\"UP\"}");
        } else {
            resp.setStatus(503);
            resp.getWriter().write("{\"status\":\"DOWN\"}");
        }
    }
}
```

---

### Application Monitoring
**Status:** 📋 Planned  
**Effort:** Medium (1 week)  
**Value:** High

- [ ] Integrate Prometheus metrics export
- [ ] Grafana dashboard for visualization
- [ ] Monitor response times, error rates, throughput
- [ ] Database query performance metrics
- [ ] JVM metrics (heap, GC, threads)
- [ ] Custom business metrics (bookings/hour, revenue, etc.)
- [ ] Alerting rules (high error rate, slow queries, etc.)

---

## Completed ✅

- ✅ Project documentation (README.md)
- ✅ Database migration guide (sql/README.md)
- ✅ Deployment checklist (DEPLOYMENT.md)
- ✅ Testing infrastructure (JUnit 5, Mockito)
- ✅ Security hardening (headers, validation)
- ✅ Build profiles (dev/prod/integration-tests)
- ✅ Logging standardization (SLF4J/Logback)
- ✅ Maven compiler optimization (--release flag)
- ✅ Database configuration template (db.properties.example)

---

## Won't Do / Out of Scope

- **Mobile Application:** Native iOS/Android apps (use responsive web design instead)
- **Third-Party Login:** Social auth (Google, Facebook) - security complexity
- **Cryptocurrency Payments:** Too volatile and complex for MVP
- **Loyalty Program:** Complex business rules, deferred to future major version
- **Multi-Currency Support:** Requires exchange rate API and complex pricing logic

---

## How to Contribute

If you'd like to work on any of these items:

1. Comment on the relevant GitHub issue (or create one referencing this TODO)
2. Fork the repository and create a feature branch
3. Follow the coding standards in [README.md](README.md)
4. Write tests for new functionality
5. Submit a Pull Request with clear description

---

## Estimation Guidelines

| Effort Level | Time Estimate | Complexity |
|--------------|---------------|------------|
| **Low** | 1-5 days | Simple changes, well-defined scope |
| **Medium** | 1-2 weeks | Moderate complexity, some unknowns |
| **High** | 2-4 weeks | Complex, requires architecture changes |

---

**Last Updated:** December 2024  
**Maintained By:** AeroConnect Development Team  
**Version:** 1.0

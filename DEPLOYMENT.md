# AeroConnect Deployment Checklist

This document provides a comprehensive checklist and procedures for deploying AeroConnect to production environments.

## Pre-Deployment Checklist

### Code Quality & Testing

- [ ] All unit tests pass: `mvn clean test`
- [ ] Integration tests verified on staging environment
- [ ] Code review completed and approved
- [ ] No debug logging or test code in production build
- [ ] All TODO/FIXME comments resolved or documented

### Build & Packaging

- [ ] Production WAR builds successfully: `mvn clean package -Pprod`
- [ ] WAR file size is reasonable (~10-20 MB expected)
- [ ] WAR contains all required resources:
  ```bash
  jar -tf target/aeroconnect.war | grep -E "(WEB-INF/classes|WEB-INF/lib|WEB-INF/web.xml|assets)"
  ```
- [ ] No sensitive files included in WAR (db.properties with credentials, IDE configs)
- [ ] Version number updated in pom.xml if applicable

### Database

- [ ] Database migrations reviewed and tested on staging
- [ ] All 3 SQL scripts ready:
  - [ ] `sql/schema.sql`
  - [ ] `sql/01_seat_selection_enhancement.sql`
  - [ ] `sql/02_passenger_details.sql`
- [ ] Database backup created:
  ```bash
  mysqldump -u root -p aeroconnect > backup_$(date +%Y%m%d_%H%M%S).sql
  ```
- [ ] Database user permissions verified (SELECT, INSERT, UPDATE, DELETE only - no DROP)
- [ ] Database connection tested from production server
- [ ] Database timezone configured correctly (UTC recommended)

### Server Environment

- [ ] **Java version:** JDK 17 or higher installed
  ```bash
  java -version  # Should show 17.x.x or higher
  ```
- [ ] **Tomcat version:** 10.1+ installed (Jakarta EE 10 compatible)
  ```bash
  /path/to/tomcat/bin/version.sh
  ```
- [ ] **MySQL version:** 8.0+ running
  ```bash
  mysql --version
  ```
- [ ] Sufficient disk space available:
  - Application: ~50 MB
  - Tomcat logs: ~500 MB reserve
  - Database: ~1-5 GB (depends on booking volume)
- [ ] Server firewall rules configured:
  - Port 8080 (or 80/443 with reverse proxy) open
  - Port 3306 open only to application server
- [ ] SSL certificate installed (for HTTPS)
- [ ] Reverse proxy configured (Nginx/Apache) if applicable

### Configuration

- [ ] Environment variables set on production server:
  ```bash
  export AEROCONNECT_DB_URL=jdbc:mysql://production-host:3306/aeroconnect?useSSL=true
  export AEROCONNECT_DB_USER=aeroconnect_app
  export AEROCONNECT_DB_PASSWORD=secure_production_password
  ```
- [ ] Environment variables persist across server restarts (added to `/etc/environment` or systemd service)
- [ ] Tomcat memory settings configured (recommended: `-Xms512m -Xmx2048m`)
- [ ] Tomcat connector configured for production:
  - `maxThreads="200"`
  - `minSpareThreads="25"`
  - `maxConnections="10000"`
  - `connectionTimeout="20000"`
- [ ] Session timeout configured appropriately (default: 60 minutes)

### Security

- [ ] Default admin passwords changed:
  - `admin@aeroconnect.com` - change from `Admin@123`
  - `admin2@aeroconnect.com` - change from `Admin@456`
- [ ] Default passenger account disabled or password changed
- [ ] Database credentials are strong (16+ characters, mixed case, numbers, symbols)
- [ ] Database user is NOT `root` (use dedicated application user)
- [ ] SSL/TLS enabled for database connection (`useSSL=true`)
- [ ] HTTPS configured (Tomcat SSL or reverse proxy)
- [ ] Security headers verified (X-Frame-Options, X-Content-Type-Options, CSP)
- [ ] CSRF protection enabled (should be default)
- [ ] Session cookies set to HttpOnly and Secure flags

### Monitoring & Logging

- [ ] Log directory configured and writable: `/path/to/tomcat/logs/`
- [ ] Log rotation configured (logrotate or Tomcat's built-in)
- [ ] Logging level set to INFO or WARN for production (`logback.xml`)
- [ ] Application monitoring tool configured (optional: New Relic, DataDog, etc.)
- [ ] Database monitoring enabled (slow query log, connection pool metrics)
- [ ] Disk space monitoring alert configured
- [ ] Error alerting configured (email/Slack on critical errors)

### Backup Strategy

- [ ] Automated database backup schedule configured (daily recommended)
- [ ] Backup retention policy defined (e.g., keep 30 days)
- [ ] Backup restoration tested on staging environment
- [ ] Off-site backup storage configured
- [ ] Application WAR file backed up with version tag

---

## Deployment Steps

### 1. Prepare Deployment Package

```bash
# On development/CI server
cd /path/to/AeroConnect

# Clean build with production profile
mvn clean package -Pprod

# Verify WAR created
ls -lh target/aeroconnect.war

# Calculate checksum for integrity verification
sha256sum target/aeroconnect.war > target/aeroconnect.war.sha256
```

### 2. Transfer Files to Production Server

```bash
# Using SCP (replace with your production server details)
scp target/aeroconnect.war user@production-server:/tmp/
scp target/aeroconnect.war.sha256 user@production-server:/tmp/

# Or using rsync
rsync -avz target/aeroconnect.war user@production-server:/tmp/
```

### 3. Stop Application (Maintenance Window Begins)

```bash
# SSH to production server
ssh user@production-server

# Navigate to Tomcat directory
cd /opt/tomcat  # or your Tomcat installation path

# Stop Tomcat gracefully
./bin/shutdown.sh

# Wait 30 seconds for graceful shutdown
sleep 30

# Force kill if still running (check first)
ps aux | grep tomcat
# If still running: kill -9 <pid>
```

### 4. Backup Current Deployment

```bash
# Backup current WAR file
cd /opt/tomcat/webapps
cp aeroconnect.war aeroconnect.war.backup.$(date +%Y%m%d_%H%M%S)

# Backup expanded directory (optional)
mv aeroconnect aeroconnect.backup.$(date +%Y%m%d_%H%M%S)

# Keep only last 3 backups (cleanup old ones)
ls -t aeroconnect.war.backup.* | tail -n +4 | xargs rm -f
```

### 5. Run Database Migrations (If Applicable)

```bash
# ONLY if this is first deployment or schema changes exist

# Backup database first (CRITICAL!)
mysqldump -u root -p aeroconnect > /backups/aeroconnect_pre_deployment_$(date +%Y%m%d_%H%M%S).sql

# Run migrations in order (only if first deployment)
mysql -u aeroconnect_app -p aeroconnect < /path/to/sql/schema.sql
mysql -u aeroconnect_app -p aeroconnect < /path/to/sql/01_seat_selection_enhancement.sql
mysql -u aeroconnect_app -p aeroconnect < /path/to/sql/02_passenger_details.sql

# Verify migrations
mysql -u aeroconnect_app -p aeroconnect -e "SHOW TABLES;"
```

### 6. Deploy New WAR File

```bash
# Verify checksum of transferred WAR
cd /tmp
sha256sum -c aeroconnect.war.sha256
# Should output: aeroconnect.war: OK

# Copy new WAR to webapps
cp aeroconnect.war /opt/tomcat/webapps/

# Set correct ownership and permissions
chown tomcat:tomcat /opt/tomcat/webapps/aeroconnect.war
chmod 644 /opt/tomcat/webapps/aeroconnect.war
```

### 7. Start Application

```bash
# Start Tomcat
cd /opt/tomcat
./bin/startup.sh

# Monitor startup logs in real-time
tail -f logs/catalina.out

# Watch for successful startup messages:
# - "Server startup in [xxxx] milliseconds"
# - Look for errors in log output
```

### 8. Post-Deployment Verification

**Automated Health Checks:**

```bash
# Wait 30 seconds for application to initialize
sleep 30

# Check if application is responding
curl -I http://localhost:8080/aeroconnect/home
# Expected: HTTP/1.1 200 OK

# Check if login page loads
curl -s http://localhost:8080/aeroconnect/auth/login | grep -i "login"
# Should return HTML with "login" text
```

**Manual Verification Checklist:**

- [ ] **Landing Page**
  - Navigate to: `https://yourdomain.com/aeroconnect/home`
  - Page loads without errors
  - CSS and JavaScript load correctly
  - No console errors in browser DevTools

- [ ] **Authentication**
  - Login page accessible: `https://yourdomain.com/aeroconnect/auth/login`
  - Admin login works with correct credentials
  - Passenger login works with correct credentials
  - Logout functionality works
  - Invalid credentials show appropriate error message

- [ ] **Core User Flows - Passenger**
  - [ ] Flight search page loads
  - [ ] Search for flights works (enter origin, destination, date)
  - [ ] Flight results display correctly
  - [ ] Flight details page shows all information
  - [ ] "Book Now" initiates booking workflow
  - [ ] Seat selection map displays correctly with color coding:
    - Green seats (available) are clickable
    - Gray seats (booked) are disabled
    - Selected seats turn blue
  - [ ] Seat selection API endpoints respond correctly
  - [ ] Can proceed to passenger details form
  - [ ] Passenger details save successfully
  - [ ] Booking review shows correct summary
  - [ ] Payment page loads (even if payment gateway disabled)
  - [ ] Booking confirmation generates

- [ ] **Core User Flows - Admin**
  - [ ] Admin dashboard loads with statistics
  - [ ] Admin can view flight list
  - [ ] Admin can view booking list
  - [ ] Admin can view passenger list
  - [ ] Admin can filter/search records

- [ ] **Database Operations**
  - [ ] Database connections are healthy
  - [ ] No connection pool exhaustion errors in logs
  - [ ] Queries execute without timeout errors
  - [ ] Data persists correctly (create a test booking, verify in database)

- [ ] **Performance**
  - [ ] Page load times are reasonable (<3 seconds)
  - [ ] No memory leaks (monitor heap usage)
  - [ ] Database query performance acceptable

- [ ] **Security Headers**
  - Check response headers using browser DevTools:
  - [ ] `X-Frame-Options: DENY` present
  - [ ] `X-Content-Type-Options: nosniff` present
  - [ ] `X-XSS-Protection: 1; mode=block` present
  - [ ] CSRF token present in forms

- [ ] **Error Handling**
  - [ ] 404 error page displays for non-existent URLs
  - [ ] 500 error page displays for server errors (test with invalid input)
  - [ ] Error messages are user-friendly (no stack traces shown)

---

## Rollback Procedure

**If critical issues are discovered after deployment:**

### Quick Rollback (< 5 minutes)

```bash
# 1. Stop Tomcat
cd /opt/tomcat
./bin/shutdown.sh
sleep 15

# 2. Remove new deployment
rm -rf webapps/aeroconnect
rm webapps/aeroconnect.war

# 3. Restore previous WAR
cp webapps/aeroconnect.war.backup.<timestamp> webapps/aeroconnect.war

# 4. Restore database (IF migrations were run)
mysql -u root -p aeroconnect < /backups/aeroconnect_pre_deployment_<timestamp>.sql

# 5. Start Tomcat
./bin/startup.sh

# 6. Verify application is running
tail -f logs/catalina.out
curl -I http://localhost:8080/aeroconnect/home
```

### Post-Rollback Actions

- [ ] Verify application is functioning correctly on previous version
- [ ] Notify stakeholders of rollback
- [ ] Document the issue that caused rollback
- [ ] Create post-mortem report
- [ ] Fix issues in development environment
- [ ] Re-test before attempting deployment again

---

## Monitoring After Deployment

### First Hour After Deployment

Monitor these metrics closely:

- **Application Logs** (`tail -f /opt/tomcat/logs/catalina.out`)
  - Watch for ERROR level logs
  - Check for unexpected exceptions
  - Monitor database connection errors

- **System Resources**
  ```bash
  # CPU usage
  top
  
  # Memory usage
  free -h
  
  # Disk space
  df -h
  
  # Network connections
  netstat -an | grep 8080 | wc -l
  ```

- **Database**
  ```sql
  -- Active connections
  SHOW PROCESSLIST;
  
  -- Slow queries
  SELECT * FROM mysql.slow_log ORDER BY query_time DESC LIMIT 10;
  ```

- **HTTP Traffic**
  - Monitor response times
  - Check error rates (4xx, 5xx responses)
  - Verify traffic is being handled

### First 24 Hours After Deployment

- [ ] Check error logs every 4 hours
- [ ] Monitor database growth rate
- [ ] Verify backup jobs ran successfully
- [ ] Check for any user-reported issues
- [ ] Monitor system resource trends

### First Week After Deployment

- [ ] Review application logs daily
- [ ] Monitor performance metrics
- [ ] Gather user feedback
- [ ] Check for memory leaks (heap dumps if needed)
- [ ] Verify data integrity (run database consistency checks)

---

## Troubleshooting Common Issues

### Application Won't Start

**Symptoms:** Tomcat starts but application doesn't deploy

**Check:**
1. `logs/catalina.out` for deployment errors
2. Java version: `java -version` (must be 17+)
3. Tomcat version compatibility (must be 10.1+ for Jakarta EE)
4. File permissions on WAR file
5. Available disk space

**Solutions:**
```bash
# Increase Tomcat memory
# Edit bin/setenv.sh (create if doesn't exist)
export CATALINA_OPTS="-Xms512m -Xmx2048m"

# Redeploy WAR with verbose logging
./bin/catalina.sh run  # Run in foreground to see errors
```

---

### Database Connection Errors

**Symptoms:** 500 errors, "Cannot connect to database" in logs

**Check:**
1. MySQL is running: `systemctl status mysql`
2. Database exists: `mysql -u root -p -e "SHOW DATABASES;"`
3. User has permissions: `SHOW GRANTS FOR 'aeroconnect_app'@'localhost';`
4. Environment variables set correctly: `echo $AEROCONNECT_DB_URL`
5. Network connectivity: `telnet localhost 3306`

**Solutions:**
```sql
-- Grant permissions if missing
GRANT SELECT, INSERT, UPDATE, DELETE ON aeroconnect.* TO 'aeroconnect_app'@'localhost';
FLUSH PRIVILEGES;

-- Test connection manually
mysql -u aeroconnect_app -p aeroconnect -e "SELECT COUNT(*) FROM users;"
```

---

### High Memory Usage / Memory Leaks

**Symptoms:** Application becomes slow over time, OutOfMemoryError

**Diagnosis:**
```bash
# Check Java process memory
ps aux | grep tomcat

# Generate heap dump
jmap -dump:format=b,file=/tmp/heap.hprof <tomcat_pid>

# Analyze with jhat or VisualVM
```

**Solutions:**
- Increase heap size in Tomcat configuration
- Check for unclosed database connections in code
- Restart Tomcat if immediate relief needed

---

### Slow Performance

**Symptoms:** Page load times > 5 seconds

**Check:**
1. Database slow query log
2. Connection pool exhaustion
3. Insufficient server resources
4. Missing database indexes

**Solutions:**
```sql
-- Check slow queries
SET GLOBAL slow_query_log = 'ON';
SET GLOBAL long_query_time = 2;

-- Check for missing indexes
EXPLAIN SELECT * FROM flights WHERE origin = 'JFK';

-- Add indexes if needed
CREATE INDEX idx_flights_origin ON flights(origin);
```

---

## Maintenance Windows

### Recommended Schedule

- **Minor Updates:** Monthly, during low-traffic hours (2-4 AM local time)
- **Major Updates:** Quarterly, with advance notice to users
- **Security Patches:** As needed, within 24-48 hours of release

### Communication Template

**Pre-Deployment (24 hours before):**
```
Subject: Scheduled Maintenance - AeroConnect System Upgrade

Dear AeroConnect Users,

We will be performing scheduled maintenance on [DATE] from [START_TIME] to [END_TIME] [TIMEZONE].

During this time:
- The booking system will be temporarily unavailable
- Existing bookings will not be affected
- You will not be able to make new bookings

We apologize for any inconvenience.

The AeroConnect Team
```

**Post-Deployment:**
```
Subject: Maintenance Complete - AeroConnect System Online

The scheduled maintenance has been completed successfully. All systems are now operational.

New features/improvements:
- [List key changes if applicable]

If you experience any issues, please contact support.

Thank you for your patience.

The AeroConnect Team
```

---

## Emergency Contacts

Maintain a list of key contacts for production issues:

| Role | Contact | Phone | Email | Availability |
|------|---------|-------|-------|--------------|
| DevOps Lead | [Name] | [Phone] | [Email] | 24/7 |
| Database Admin | [Name] | [Phone] | [Email] | Business hours |
| Application Developer | [Name] | [Phone] | [Email] | On-call rotation |
| System Administrator | [Name] | [Phone] | [Email] | 24/7 |

---

## Deployment History Log

Maintain a record of all production deployments:

| Date | Version | Deployed By | Changes | Status | Rollback Required |
|------|---------|-------------|---------|--------|-------------------|
| YYYY-MM-DD | 1.0 | [Name] | Initial deployment | ✅ Success | No |
| YYYY-MM-DD | 1.1 | [Name] | Bug fixes | ✅ Success | No |

---

## References

- [Application README](README.md)
- [Database Schema Documentation](sql/README.md)
- [Apache Tomcat 10 Documentation](https://tomcat.apache.org/tomcat-10.1-doc/)
- [MySQL 8.0 Documentation](https://dev.mysql.com/doc/refman/8.0/en/)

---

**Document Version:** 1.0  
**Last Updated:** December 2024  
**Maintained By:** AeroConnect DevOps Team

-- Align Spring Modulith JDBC event registry table name with the default
-- uppercase identifier used by spring-modulith-starter-jdbc on MySQL
-- (Linux Docker MySQL is case-sensitive for table names).

RENAME TABLE event_publication TO EVENT_PUBLICATION;

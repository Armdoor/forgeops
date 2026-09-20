1. Product
    1.1 What is ForgeOps?
        ForgeOps is a developer platform that detects production incidents, correlates them with deployments and
        telemetry, and helps engineers identify likely root causes using traceable evidence.
    
    1.2 Problem statement
        When software fails in production, engineers often jump among deployment history, dashboards, log search,
        traces, issue trackers, and source control. The technical challenge is not merely collecting data; it is correlating
        the right evidence for the right service and time window quickly enough to shorten investigation time.
        ForgeOps models that workflow end-to-end.




        Docker runs PostgreSQL

Docker starts a PostgreSQL database named forgeops
Spring Boot connects to PostgreSQL

Your YAML configuration tells Spring
Flyway creates the table

When the application starts, Flyway reads
V1__create_services.sql
It creates the services table with:

UUID primary key
required name
required unique slug
description
controlled environment values
controlled status values
creation and update timestamps
The entity represents the database row

ServiceEntity.java maps Java fields to database columns.

The repository talks to PostgreSQL

ServiceRepository.java uses Spring Data JPA to save and retrieve entities.

The application service coordinates work

ServiceApplicationService.java performs the use cases
The controller exposes HTTP endpoints

ServiceController.java translates HTTP requests into application-service calls.

DTOs protect the API boundary

CreateServiceRequest receives JSON from the client.

ServiceResponse sends JSON back.

The database entity stays internal.

Exception handling creates clean errors

GlobalExceptionHandler.java converts validation failures to 400 and missing services to 404.git
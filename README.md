# The Buzz

## Project Description
The Buzz is a lightweight social platform that enables employees to share short ideas with colleagues across the company. Users can post new ideas, attach files and links to provide additional context, view ideas submitted by others, and express support by liking or disliking each idea. Employees can also comment on ideas, edit their own comments on posts created by others, and manage and update their profile information within the platform. The Buzz supports secure authentication through Google OAuth, making logging in fast and convenient. Designed to be fast, simple, and accessible, The Buzz aims to provide a secure and scalable space where professional collaboration and idea-sharing can thrive as usage grows.

## Details
- Semester: Fall 2025
- Class: CSE 216
- Team Number: 15
- Team Name: STAT
- Team Members: 
    - Armin: arz328@lehigh.edu
    - Tian Hao: tis227@lehigh.edu 
    - Siqi: siz227@lehigh.edu
    - Tom: tck227@lehigh.edu
- Jira Board URL: https://cse216-2025fa-team-15.atlassian.net/jira/software/projects/STAT/boards/1  
- Backend URL:  team-stat.dokku.cse.lehigh.edu

## Documentation

### JavaDoc API Documentation (Admin)
The project includes comprehensive JavaDoc documentation for all Java classes. To view the documentation:

**Main Documentation:**
- [JavaDoc Index](admin/docs/javadoc/index.html) - Main entry point for all documentation
- [All Classes](admin/docs/javadoc/allclasses-index.html) - Index of all classes in the project
- [All Packages](admin/docs/javadoc/allpackages-index.html) - Index of all packages

**Class Documentation:**
- [App](admin/docs/javadoc/edu/lehigh/cse216/stat/admin/App.html) - Main CLI application class
- [Database](admin/docs/javadoc/edu/lehigh/cse216/stat/admin/Database.html) - Database connection and operations handler
- [Database.RowData](admin/docs/javadoc/edu/lehigh/cse216/stat/admin/Database.RowData.html) - Data structure for database rows

**Regenerating JavaDoc:**
To regenerate the JavaDoc after code changes:
```bash
cd admin
mvn javadoc:javadoc
```

### Frontend
Additional JSDoc-generated documentation for this project can be found in the [`out`](./backend/src/main/resources/public/out) folder.

To view it locally, open:
[`./backend/src/main/resources/public/out/index.html`](./backend/src/main/resources/public/out/index.html)

### Backend
Additional JavaDoc-generated documentation found in ['javadoc'](./src/javadoc/index.html)


## Instructions to build & run locally / dokku
* dokku
    * Make sure dokku is running by running ssh -i ~/.ssh/id_ed25519 -t dokku@dokku.cse.lehigh.edu 'ps:start 2025fa-tutorial-arz328' in the terminal
    * go to https://2025fa-tutorial-arz328.dokku.cse.lehigh.edu/messages to see expected output
    * run ssh -i ~/.ssh/id_ed25519 -t dokku@dokku.cse.lehigh.edu 'ps:stop 2024fa-tutorial-sml3' from the command line to stop the app
* locally
    * do git switch frontend-webserver
    * got to /web
    * run sh deploy-local.sh
    * go to http://127.0.0.1:8080/

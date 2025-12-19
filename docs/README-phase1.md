## checklist for phase 1

Listing of user stories for the admin and “anonymous user” personas
who?
what? 
why?

1. 
    * Who: Admin
    * What: All restful functions and edit other posts, see all user id (i.e. who posted what), and ban users.
    * Why: An admin user has more permissions than a normal user and act more like a moderator to keep posts clean and free of spam.
2. 
    * Who: Anonymous User
    * What: View and Like posts
    * Why: Because they are not logged in and are not a part of our database. They cannot post and we cant track their posts without user id. 

Tests for each user story (identify manual vs. automated)
Trying to log in as a regular user and also an admin to see if they obtain admin rights or differing functionality.

System Drawing:
![alt text](images/admin_diagram.png)

Mock web user interface:
![alt text](images/image.png)

State machine:
Entity Relation Diagram: 
![alt text](images/ERDBackend.png)


Listing of the routes, their purpose, and the format of any passed object
* Get - get posts
* Delete - delete posts
* Put - update posts
* Post - edit

Listing (description) of the tests for the backend, admin, web, and mobile
Input validation; Dealing with null values in the database; Routes work 

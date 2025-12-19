## checklist for phase 2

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
    * What: Login and Sign up
    * Why: Because they are not logged in and are not a part of our database. They cannot post and we cant track their posts without user id. 
3. 
    * Who: Normal User
    * What: All restful functions and comment on posts.
    * Why: The normal functions except they cant remove comments or moderate.

Tests for each user story (identify manual vs. automated)
Trying to log in as a regular user and also an admin to see if they obtain admin rights or differing functionality.

System Drawing:
![alt text](images/admin_adminUser.png)
![alt text](images/admin_anonymousUser.png)
![alt text](images/admin_normalUser.png)

Mock web user interface:
![alt text](images/FRONTEND.png)

State machine:
Entity Relation Diagram: 
![alt text](images/BACKEND.png)


Listing of the routes, their purpose, and the format of any passed object
* Get - get posts
* Delete - delete posts
* Put - update posts
* Post - edit

Listing (description) of the tests for the backend, admin, web, and mobile
Input validation; Dealing with null values in the database; Routes work; Logged-In user has to be able to view posts and comments; An anonymous user has to create a account or log-in or else they won't be able to see posts and comments; Anonymous user on homepage should only have access to log-in or create user button

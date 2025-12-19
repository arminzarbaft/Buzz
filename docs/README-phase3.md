## checklist for phase 2

Listing of user stories for the admin and “anonymous user” personas
who?
what? 
why?
### 1. **Admin**
* **Who:** Admin  
* **What:**  
  - Perform all RESTful functions on posts  
  - Edit any user's posts  
  - View all user IDs (i.e., who posted what)  
  - Ban users  
  - Delete and ban files uploaded with posts
* **Why:**  
  Admin users need extended moderation abilities to manage content, remove inappropriate files, and maintain platform safety.

---

### 2. **Anonymous User**
* **Who:** Anonymous User  
* **What:**  
  - Login  
  - Sign up  
  - No ability to upload files or create posts  
* **Why:**  
  They are not authenticated and therefore not part of the database. Their actions cannot be tracked with a user ID.

---

### 3. **Normal User**
* **Who:** Normal User  
* **What:**  
  - Perform all RESTful functions on **their own posts**  
  - Comment on posts  
  - Upload files when creating or editing a post  
* **Why:**  
  Normal users can engage with the system fully but **cannot** remove comments, moderate posts, or manage other users’ files.

---

## Updated User Story-Based Tests

### **Admin Tests**

-  **Delete file attached to a post**
   - **Type:** Automated  
   - **Scenario:** Admin deletes file to save space in Google Cloud 
   - **Expected Result:** File is removed and no longer accessible.


---

### **Anonymous User Tests**


- **Attempt to access file-upload UI**
   - **Type:** Manual  
   - **Scenario:** Anonymous user loads the page to view ideas
   - **Expected Result:** No ideas show up because they aren't logged in

---

### **Normal User Tests**

- **Upload file with a new post**
   - **Type:** Automated  
   - **Scenario:** Normal user posts a file along with an idea 
   - **Expected Result:** Post is created and file is stored.


---


System Drawing:
![alt text](images/AdminSM-NormalUserPhase3.png)
![alt text](images/AdminSM-AnonUserPhase3.png)
![alt text](images/AdminSM-anonymousUserPhase3.png)

Mock web user interface:
![alt text](images/FrontendUIPhase3.png)

State machine:
Entity Relation Diagram: 
![alt text](images/Backend%20ERD%20Phase3.png)


Listing of the routes, their purpose, and the format of any passed object
* Get - get posts
* Delete - delete posts
* Put - update posts
* Post - edit

Listing (description) of the tests for the backend, admin, web, and mobile
Input validation; Dealing with null values in the database; Routes work; Logged-In user has to be able to view posts and comments; An anonymous user has to create a account or log-in or else they won't be able to see posts and comments; Anonymous user on homepage should only have access to log-in or create user button

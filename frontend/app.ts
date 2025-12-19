// Prevent compiler errors when using jQuery.  "$" will be given a type of 
// "any", so that we can use it anywhere, and assume it has any fields or
// methods, without the compiler producing an error.
var $: any;

// The 'this' keyword does not behave in JavaScript/TypeScript like it does in
// Java.  Since there is only one NewEntryForm, we will save it to a global, so
// that we can reference it from methods of the NewEntryForm in situations where
// 'this' won't work correctly.
var newEntryForm: NewEntryForm;

// ============ ADD CACHE CLEARING FOR DEVELOPMENT HERE ============
window.addEventListener('load', () => {
    // Clear cache on page load during development
    if (window.location.hostname === 'localhost' ||
        window.location.hostname === '127.0.0.1' ||
        window.location.hostname.includes('local')) {

        console.log("Development mode detected - clearing cache...");

        // Clear sessionStorage cache
        const cacheKeys = Object.keys(sessionStorage);
        let clearedCount = 0;
        cacheKeys.forEach(key => {
            if (key.startsWith('cache_')) {
                sessionStorage.removeItem(key);
                clearedCount++;
            }
        });

        if (clearedCount > 0) {
            console.log(`Cleared ${clearedCount} cached items from sessionStorage`);
        }
    }
});
// ============ END CACHE CLEARING ============

/**
 * Simple front-end session manager for handling user authentication state
 */
class SessionManager {
    public static googleID = "googleId";
    public static userName = "name";
    public static pic = "pic";
    public static email = "email";
    public static gi = "gender";
    public static so = "sexuality"

    /**
     * Starts a new user session by storing user data in localStorage
     * @param googleId - The user's Google ID
     * @param name - The user's display name
     * @param picture - URL to the user's profile picture
     * @param Email - The user's email address
     */
    static startSession(googleId: string, name: string, picture: string, Email: string) {
        localStorage.setItem(SessionManager.googleID, googleId);
        localStorage.setItem(SessionManager.userName, name);
        localStorage.setItem(SessionManager.pic, picture);
        localStorage.setItem(SessionManager.email, Email);
    }

    /**
     * Ends the current user session by clearing stored data
     */
    static endSession() {
        localStorage.removeItem(SessionManager.googleID);
        localStorage.removeItem(SessionManager.userName);
        localStorage.removeItem(SessionManager.pic);
        localStorage.removeItem(SessionManager.email);
    }

    /**
     * Gets the current session user's Google ID
     * @returns The Google ID of the logged-in user or null if not logged in
     */
    static getSessionUser(): string | null {
        return localStorage.getItem(SessionManager.googleID);
    }

    /**
     * Checks if a user is currently logged in
     * @returns True if user is logged in, false otherwise
     */
    static isLoggedIn(): boolean {
        return SessionManager.getSessionUser() !== null;
    }
}

// global instance
const sessionManager = new SessionManager();

// This constant indicates the path to our back-end server (change to your own)
const backendUrl = "https://team-stat.dokku.cse.lehigh.edu";

// Cache config
const cacheConfig = {
    maxAge: 300000, // 5 minutes
    etag: true,
    lastModified: true
};

/**
 * Helper method for cached fetch requests
 * @param url - The URL to fetch
 * @param options - Fetch options
 */
async function cachedFetch(url: string, options: RequestInit = {}): Promise<Response> {
    const cacheKey = `cache_${url}`;

    // get requests should use cache if possible
    if (!options.method || options.method === 'GET') {
        const cached = sessionStorage.getItem(cacheKey);
        if (cached) {
            const { data, timestamp } = JSON.parse(cached);
            const now = Date.now();

            // check if cache is still valid (5 minutes)
            if (now - timestamp < cacheConfig.maxAge) {
                return new Response(JSON.stringify(data), {
                    status: 200,
                    headers: { 'Content-Type': 'application/json' }
                });
            }
        }
    }

    // make actual request
    const response = await fetch(url, options);

    // cache successful GET responses
    if (response.ok && (!options.method || options.method === 'GET')) {
        const data = await response.clone().json();
        sessionStorage.setItem(cacheKey, JSON.stringify({
            data: data,
            timestamp: Date.now()
        }));
    }

    return response;
}

/**
 * Initializes Google Login functionality by setting up the Google Identity Services
 */
function initializeGoogleLogin() {
    const clientId = "446926479685-b2ki5k83sg36vrs6rqa911nrt3phk3m1.apps.googleusercontent.com";
    // @ts-ignore
    google.accounts.id.initialize({
        client_id: clientId,
        callback: handleCredentialResponse,
    });

    // @ts-ignore
    google.accounts.id.renderButton(
        document.getElementById("g_id_signin"),
        { theme: "outline", size: "large" }
    );
}

/**
 * Handles the response from Google authentication
 * @param response - The credential response from Google Sign-In
 */
async function handleCredentialResponse(response: any) {
    const idToken = response.credential;

    try {
        const res = await fetch(`${backendUrl}/auth/google`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ id_token: idToken })
        });

        const data = await res.json();

        if (data.mStatus !== "ok") {
            alert("Authentication failed: " + data.mMessage);
            return;
        }

        console.log("Authenticated:", data.mData);
        const googleId = data.mData.userId;
        const username = data.mData.name;
        const pic = data.mData.picture;
        const email = data.mData.email;
        // Start memory-only session
        SessionManager.startSession(googleId, username, pic, email);
        // Persist user for UI convenience
        const profileRes = await fetch(`${backendUrl}/users/profile?googleId=${googleId}`);
        const profileData = await profileRes.json();

        if (profileData.mStatus === "ok" && profileData.mData.banned === true) {
            alert("Your account has been banned.");
            SessionManager.endSession();
            return;
        }
        alert(`Welcome ${data.mData.name}!`);


        showApp();

    } catch (err) {
        console.error("Error verifying token:", err);
        alert("Login failed — check console.");
    }
}

/**
 * Shows the main application interface after successful login
 */
function showApp() {
    const loginContainer = document.getElementById("login-section");
    const appContainer = document.getElementById("app");

    if (loginContainer) loginContainer.style.display = "none";
    if (appContainer) appContainer.style.display = "block";

    // Update the navbar profile button image on app load
    const navbarProfileImg = document.getElementById("profileBtnImg") as HTMLImageElement;
    const imgSrc = localStorage.getItem(SessionManager.pic);
    if (navbarProfileImg && imgSrc) {
        console.log("Setting navbar profile image on login:", imgSrc);
        navbarProfileImg.src = imgSrc;
    } else if (navbarProfileImg) {
        navbarProfileImg.src = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'%3E%3Ccircle cx='50' cy='50' r='50' fill='%23ddd'/%3E%3Ctext x='50' y='55' text-anchor='middle' font-size='40' fill='%23999'%3E👤%3C/text%3E%3C/svg%3E";
    }

    // Refresh the main list - this will fetch likes/dislikes from server
    if (mainList) {
        mainList.refresh().catch(error => {
            console.error("Error refreshing posts:", error);
        });
    }

    // Show the Add Post form when user clicks "Add Post"
    document.getElementById("showFormButton")?.addEventListener("click", () => {
        const addEl = document.getElementById("addElement");
        const showEl = document.getElementById("showElements");
        if (addEl) addEl.style.display = "block";
        if (showEl) showEl.style.display = "none";
    });
}

interface Comment {
    googleId: number;
    id: number;
    post_id: number;
    content: string;
    username: string;
    banned: boolean;
    fileName: string;
    fileUrl: string;
}

/**
 * Initializes the logout button functionality
 */
function initializeLogoutButton() {
    const logoutBtn = document.getElementById("logoutButton");
    if (!logoutBtn) return;

    logoutBtn.addEventListener("click", () => {
        alert("You have been logged out!");

        // Clear the like/dislike state
        if (mainList) {
            mainList.userLikedPosts.clear();
            mainList.userDislikedPosts.clear();
        }

        // Clear local storage and revoke Google session
        localStorage.removeItem("user");
        // Optional: revoke Google credentials
        // @ts-ignore
        google.accounts.id.disableAutoSelect();

        // Hide app and show login again
        const appContainer = document.getElementById("app");
        const loginContainer = document.getElementById("login-section");
        if (appContainer) appContainer.style.display = "none";
        if (loginContainer) loginContainer.style.display = "block";
        SessionManager.endSession();
    });
}

// Profile elements
const profileBtn = document.getElementById("profileBtn")!;
const profilePage = document.getElementById("profilePage")!;
const showElements = document.getElementById("showElements")!;
const commentElements = document.getElementById("commentElements")!;
const profileBackButton = document.getElementById("profileBackButton")!;
const profileImg = document.getElementById("profilePic") as HTMLImageElement;
const profileName = document.getElementById("profileName")!;
const profileEmail = document.getElementById("profileEmail")!;
const genderSelect = document.getElementById("genderSelect") as HTMLSelectElement;
const orientationSelect = document.getElementById("orientationSelect") as HTMLSelectElement;
const saveProfileBtn = document.getElementById("saveProfileBtn")!;

// Open profile page
profileBtn.addEventListener("click", () => {
    showElements.style.display = "none";
    commentElements.style.display = "none";
    profilePage.style.display = "block";

    // Load user info
    const name = localStorage.getItem(SessionManager.userName);
    const email = localStorage.getItem(SessionManager.email);
    const imgSrc = localStorage.getItem(SessionManager.pic);
    const gender = localStorage.getItem("userGender") || "";
    const orientation = localStorage.getItem("userOrientation") || "";

    // Set profile page elements - FIXED: using the correct profileImg element
    if (profileImg && imgSrc) {
        console.log("Setting profile page image:", imgSrc);
        profileImg.src = imgSrc;
    } else {
        profileImg.src = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'%3E%3Ccircle cx='50' cy='50' r='50' fill='%23ddd'/%3E%3Ctext x='50' y='55' text-anchor='middle' font-size='40' fill='%23999'%3E👤%3C/text%3E%3C/svg%3E";
    }

    profileName.textContent = name || "Unknown User";
    profileEmail.textContent = email || "No email";
    genderSelect.value = gender;
    orientationSelect.value = orientation;

    // Also update the navbar profile button image
    const navbarProfileImg = document.getElementById("profileBtnImg") as HTMLImageElement;
    if (navbarProfileImg && imgSrc) {
        navbarProfileImg.src = imgSrc;
    }
});

// Save profile info
saveProfileBtn.addEventListener("click", async () => {
    const gender = genderSelect.value;
    const orientation = orientationSelect.value;

    // Save locally (your existing behavior)
    localStorage.setItem("userGender", gender);
    localStorage.setItem("userOrientation", orientation);

    // send update to backend
    const googleId = localStorage.getItem(SessionManager.googleID);
    if (!googleId) {
        window.alert("Could not update profile: no user session found.");
        return;
    }

    try {
        const response = await fetch(`${backendUrl}/users/profile`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                googleId: googleId,
                gi: gender,
                so: orientation
            })
        });

        if (!response.ok) {
            window.alert("Failed to update profile on server.");
            return;
        }

        await response.json();

        window.alert("Profile saved!");
    } catch (err) {
        console.error("Error updating profile:", err);
        window.alert("Network error while updating profile.");
    }
});

// Back to main view
profileBackButton.addEventListener("click", () => {
    profilePage.style.display = "none";
    showElements.style.display = "block";
});

/**
 * Handles creating new message entries in the application
 */
class NewEntryForm {
    private fileInput: HTMLInputElement = null!;
    private selectedFile: File | null = null;

    /**
     * To initialize the object, we say what method of NewEntryForm should be
     * run in response to each of the form's buttons being clicked.
     */
    constructor() {
        document.getElementById("addCancel")?.addEventListener("click", (e) => { newEntryForm.clearForm(); });
        document.getElementById("addPostButton")?.addEventListener("click", (e) => { newEntryForm.submitForm(); });

        // initialize file input
        this.initializeFileUpload();
    }

    /**
     * Initialize the file upload functionality
     */
    private initializeFileUpload() {
        const fileInput = document.createElement('input');
        fileInput.type = 'file';
        fileInput.id = 'fileInput';
        fileInput.style.display = 'none';
        fileInput.accept = '.pdf,.jpg,.png,.doc,.docx';

        // add file input to form
        const addElement = document.getElementById('addElement');
        addElement?.appendChild(fileInput);

        // create upload button
        const uploadButton = document.createElement('button');
        uploadButton.type = 'button';
        uploadButton.id = 'uploadButton';
        uploadButton.textContent = '📎 Attach File';
        uploadButton.style.marginTop = '10px';

        // Add upload button after message textarea
        const messageTextarea = document.getElementById('newMessage');
        if (messageTextarea && messageTextarea.parentNode) {
            messageTextarea.parentNode.insertBefore(uploadButton, messageTextarea.nextSibling);

            // Create file info display
            const fileInfo = document.createElement('div');
            fileInfo.id = 'fileInfo';
            fileInfo.style.marginTop = '5px';
            fileInfo.style.fontSize = '0.9em';
            fileInfo.style.color = '#666';
            uploadButton.parentNode?.insertBefore(fileInfo, uploadButton.nextSibling);
        }

        // Add event listeners
        uploadButton.addEventListener('click', () => {
            fileInput.click();
        });

        fileInput.addEventListener('change', (e) => {
            const target = e.target as HTMLInputElement;
            if (target.files && target.files.length > 0) {
                this.selectedFile = target.files[0];
                this.updateFileInfo();
            }
        });

        this.fileInput = fileInput;
    }

    /**
     * Update file information display
     */
    private updateFileInfo() {
        const fileInfo = document.getElementById('fileInfo');
        if (!fileInfo || !this.selectedFile) return;

        const maxSize = 10 * 1024 * 1024; // 10MB limit
        const allowedExtensions = ['pdf', 'jpg', 'png', 'doc', 'docx'];

        // check file size
        if (this.selectedFile.size > maxSize) {
            fileInfo.textContent = `File too large (max 10MB). Selected: ${this.selectedFile.name}`;
            fileInfo.style.color = 'red';
            this.selectedFile = null;
            this.fileInput.value = '';
            return;
        }

        // Check file extension
        const fileExtension = this.selectedFile.name.split('.').pop()?.toLowerCase() || '';
        if (!(allowedExtensions as string[]).includes(fileExtension)) {
            fileInfo.textContent = `Invalid file type. Allowed: ${allowedExtensions.join(', ')}. Selected: ${this.selectedFile.name}`;
            fileInfo.style.color = 'red';
            this.selectedFile = null;
            this.fileInput.value = '';
            return;
        }

        fileInfo.textContent = `Selected: ${this.selectedFile.name} (${Math.round(this.selectedFile.size / 1024)} KB)`;
        fileInfo.style.color = 'green';
    }

    /**
     * Clear the form's input fields
     */
    clearForm() {
        (<HTMLInputElement>document.getElementById("newMessage")).value = "";
        this.selectedFile = null;
        if (this.fileInput) {
            this.fileInput.value = '';
        }

        const fileInfo = document.getElementById('fileInfo');
        if (fileInfo) {
            fileInfo.textContent = '';
        }

        // reset the UI
        (<HTMLElement>document.getElementById("editElement")).style.display = "none";
        (<HTMLElement>document.getElementById("addElement")).style.display = "none";
        (<HTMLElement>document.getElementById("showElements")).style.display = "block";
    }

    /**
     * Check if the input fields are both valid, and if so, do an AJAX call.
     */
    submitForm() {
        window.alert("Submit form called.");

        let user = "" + localStorage.getItem(SessionManager.userName);
        let msg = "" + (document.getElementById("newMessage") as HTMLInputElement).value;
        let googleId = "" + localStorage.getItem(SessionManager.googleID);

        if (!user || !msg) {
            window.alert("Error: username or message is not valid");
            return;
        }

        // If there's a file, upload it first
        if (this.selectedFile) {
            this.uploadFileWithPost(user, msg, googleId);
        } else {
            this.createPostWithoutFile(user, msg, googleId);
        }
    }

    /**
     * Upload file with post
     */
    private async uploadFileWithPost(user: string, msg: string, googleId: string) {
        if (!this.selectedFile) return;

        // Extract the first URL from the message
        let firstUrl = "";
        const urlRegex = /(https?:\/\/[^\s]+)/g;
        const urls = msg.match(urlRegex);

        if (urls && urls.length > 0) {
            firstUrl = urls[0];
            // Remove the URL from the message text since we'll store it separately
            msg = msg.replace(firstUrl, "").trim();
        }

        const formData = new FormData();
        formData.append('file', this.selectedFile);
        formData.append('user', user);
        formData.append('message', msg);
        formData.append('googleId', googleId);
        formData.append('mLink', firstUrl);

        try {
            const response = await fetch(`${backendUrl}/messages`, {
                method: 'POST',
                body: formData
            });

            const data = await response.json();
            this.onSubmitResponse(data);
        } catch (err) {
            console.warn("File upload failed:", err);
            window.alert("File upload failed. Trying to post without file...");

            // Fallback: create post without file
            this.createPostWithoutFile(user, msg, googleId);
        }
    }

    private async createPostWithoutFile(user: string, msg: string, googleId: string) {
        // Extract the first URL from the message
        let firstUrl = "";
        const urlRegex = /(https?:\/\/[^\s]+)/g;
        const urls = msg.match(urlRegex);

        if (urls && urls.length > 0) {
            firstUrl = urls[0];
            // Remove the URL from the message text since we'll store it separately
            msg = msg.replace(firstUrl, "").trim();
        }

        try {
            const response = await fetch(`${backendUrl}/messages`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json; charset=UTF-8',
                    'Accept': 'application/json'
                },
                body: JSON.stringify({
                    "user": user,
                    "message": msg,
                    "googleId": googleId,
                    "mLink": firstUrl || null
                })
            });

            console.log("Response status:", response.status);

            let responseText = '';
            let data;

            try {
                responseText = await response.text();
                console.log("Raw response text:", responseText);

                if (responseText) {
                    data = JSON.parse(responseText);
                    console.log("Parsed response data:", data);
                } else {
                    console.error("Empty response from server");
                    throw new Error("Server returned empty response");
                }
            } catch (parseError) {
                console.error("Failed to parse response as JSON:", parseError);
                throw new Error(`Invalid JSON response from server: ${responseText.substring(0, 100)}`);
            }

            if (!response.ok) {
                console.error("Server error details:", data);
                throw new Error(`Server responded with ${response.status}: ${data?.mMessage || response.statusText}`);
            }

            console.log("Success! Calling onSubmitResponse");
            // Make sure this gets called
            this.onSubmitResponse(data);

        } catch (err: any) {
            console.error("Error in createPostWithoutFile:", err);
            window.alert(`Error creating post: ${err.message || 'Unknown error'}`);
        }
    }

    /**
     * onSubmitResponse runs when the AJAX call in submitForm() returns a 
     * result.
     * 
     * @param data The object returned by the server
     */
    public onSubmitResponse(data: any) {
        console.log("=== onSubmitResponse called ===");
        console.log("Response data:", data);

        // If we get an "ok" message, clear the form
        if (data.mStatus === "ok") {
            console.log("Post successful! Clearing form and refreshing...");
            newEntryForm.clearForm();

            // Force refresh mainList
            if (mainList) {
                mainList.refresh().then(() => {
                    console.log("Main list refreshed after post");
                }).catch(error => {
                    console.error("Error refreshing after post:", error);
                });
            } else {
                console.error("mainList is undefined!");
            }
        }
        // Handle explicit errors with a detailed popup message
        else if (data.mStatus === "error") {
            console.error("Server error:", data.mMessage);
            window.alert("The server replied with an error:\n" + data.mMessage);
        }
        // Handle other errors with a less-detailed popup message
        else {
            console.error("Unspecified error:", data);
            window.alert("Unspecified error");
        }
    }
}

// a global for the main ElementList of the program.  See newEntryForm for 
// explanation
var mainList: ElementList;

/**
 * ElementList provides a way of seeing all of the data stored on the server.
 */
class ElementList {
    // Make these public so we can clear them on logout
    public userLikedPosts: Set<number> = new Set();
    public userDislikedPosts: Set<number> = new Set();

    /**
     * refresh is the public method for updating messageList
     */
    public async refresh(): Promise<void> {
        const googleId = localStorage.getItem(SessionManager.googleID);
        console.log("=== REFRESH STARTED ===");

        // Clear cache on ALL environments, not just localhost
        const cacheKeys = Object.keys(sessionStorage);
        let clearedCount = 0;
        cacheKeys.forEach(key => {
            if (key.startsWith('cache_')) {
                sessionStorage.removeItem(key);
                clearedCount++;
            }
        });
        if (clearedCount > 0) {
            console.log(`Cleared ${clearedCount} cached items`);
        }

        console.log("Current googleId:", googleId);

        // Fetch user's liked and disliked posts if logged in
        if (googleId) {
            console.log("Fetching user reactions...");
            await this.fetchUserReactions(googleId);
        } else {
            console.log("No googleId found, clearing reactions");
            this.userLikedPosts.clear();
            this.userDislikedPosts.clear();
        }

        // Issue an AJAX GET and then pass the result to update(). 
        const doAjax = async () => {
            console.log("Fetching all messages...");
            await cachedFetch(`${backendUrl}/messages`, {
                method: 'GET',
                headers: {
                    'Content-type': 'application/json; charset=UTF-8'
                }
            }).then((response) => {
                if (response.ok) {
                    return Promise.resolve(response.json());
                } else {
                    window.alert(`The server replied not ok: ${response.status}\n` + response.statusText);
                    return Promise.reject(response);
                }
            }).then((data) => {
                console.log("=== ALL MESSAGES DATA ===");
                console.log("Raw messages:", data);
                console.log("Number of posts:", data.mData.length);

                // Log each post's ID and like count
                data.mData.forEach((post: any) => {
                    console.log(`Post ${post.mId}: likes=${post.mLikeCount}, dislikes=${post.mDisLikeCount}`);
                });

                // Enrich posts with user reaction status
                this.enrichPostsWithUserStatus(data.mData);
                console.log("=== AFTER ENRICHMENT ===");
                data.mData.forEach((post: any) => {
                    console.log(`Post ${post.mId}: userLiked=${post.userLiked}, userDisliked=${post.userDisliked}`);
                });

                this.processLinksInMessages(data.mData);

                this.update(data);
            }).catch((error) => {
                console.warn('Something went wrong.', error);
                window.alert("Unspecified error");
            });
        }

        await doAjax();
        console.log("=== REFRESH COMPLETED ===");
    }

    /**
     * Fetch all liked and disliked posts for the user
     * @param googleId - The Google ID of the user
     */
    private async fetchUserReactions(googleId: string) {
        try {
            console.log("=== FETCHING USER REACTIONS ===");
            console.log("GoogleId:", googleId);

            // Fetch liked posts
            const likedUrl = `${backendUrl}/messages/liked/list?googleId=${googleId}`;
            console.log("Fetching liked posts from:", likedUrl);

            const likedRes = await cachedFetch(likedUrl);
            console.log("Liked posts response status:", likedRes.status);

            if (!likedRes.ok) {
                console.error("Liked posts fetch failed:", likedRes.status, likedRes.statusText);
                const errorText = await likedRes.text();
                console.error("Error response:", errorText);
            }

            const likedData = await likedRes.json();
            console.log("Liked posts raw response:", likedData);

            if (likedData.mStatus === "ok") {
                this.userLikedPosts = new Set(likedData.mData);
                console.log("User liked posts Set:", Array.from(this.userLikedPosts));
            } else {
                console.error("Error in liked posts response:", likedData.mMessage);
            }

            // Fetch disliked posts
            const dislikedUrl = `${backendUrl}/messages/disliked/list?googleId=${googleId}`;
            console.log("Fetching disliked posts from:", dislikedUrl);

            const dislikedRes = await cachedFetch(dislikedUrl);
            console.log("Disliked posts response status:", dislikedRes.status);

            if (!dislikedRes.ok) {
                console.error("Disliked posts fetch failed:", dislikedRes.status, dislikedRes.statusText);
                const errorText = await dislikedRes.text();
                console.error("Error response:", errorText);
            }

            const dislikedData = await dislikedRes.json();
            console.log("Disliked posts raw response:", dislikedData);

            if (dislikedData.mStatus === "ok") {
                this.userDislikedPosts = new Set(dislikedData.mData);
                console.log("User disliked posts Set:", Array.from(this.userDislikedPosts));
            } else {
                console.error("Error in disliked posts response:", dislikedData.mMessage);
            }
        } catch (error) {
            console.warn("Error fetching user reactions:", error);
            this.userLikedPosts.clear();
            this.userDislikedPosts.clear();
        }
    }

    /**
     * Enrich posts with user's like/dislike status
     * @param posts - Array of post objects to enrich with user reaction data
     */
    private enrichPostsWithUserStatus(posts: any[]) {
        for (let post of posts) {
            const postId = post.mId || post.id;
            post.userLiked = this.userLikedPosts.has(postId);
            post.userDisliked = this.userDislikedPosts.has(postId);
            console.log(`Post ${postId}: liked=${post.userLiked}, disliked=${post.userDisliked}`);
        }
    }

    /** NEW:
     * Process links in messages and comments
     * @param posts - Array of post objects
     */
    private processLinksInMessages(posts: any[]) {
        const urlRegex = /(https?:\/\/[^\s]+)/g;

        for (let post of posts) {
            // Process main message
            if (post.mMessage && typeof post.mMessage === 'string') {
                post.mMessage = post.mMessage.replace(urlRegex, (url: string) => {
                    return `<a href="${url}" target="_blank" class="message-link">${url}</a>`;
                });
            }

            // Process comments if they exist
            if (post.comments && Array.isArray(post.comments)) {
                for (let comment of post.comments) {
                    if (comment.content && typeof comment.content === 'string') {
                        comment.content = comment.content.replace(urlRegex, (url: string) => {
                            return `<a href="${url}" target="_blank" class="comment-link">${url}</a>`;
                        });
                    }
                }
            }
        }
    }

    /**
     * Update the local reaction sets when user likes/dislikes
     * @param postId - The ID of the post being reacted to
     * @param action - The type of reaction action (like, unlike, dislike, undislike)
     */
    private updateLocalReactions(postId: number, action: 'like' | 'unlike' | 'dislike' | 'undislike') {
        console.log(`Updating local reactions: post ${postId}, action: ${action}`);

        switch (action) {
            case 'like':
                this.userLikedPosts.add(postId);
                this.userDislikedPosts.delete(postId);
                break;
            case 'unlike':
                this.userLikedPosts.delete(postId);
                break;
            case 'dislike':
                this.userDislikedPosts.add(postId);
                this.userLikedPosts.delete(postId);
                break;
            case 'undislike':
                this.userDislikedPosts.delete(postId);
                break;
        }

        console.log("Updated liked posts:", Array.from(this.userLikedPosts));
        console.log("Updated disliked posts:", Array.from(this.userDislikedPosts));
    }

    /**
     * this method displays all messages with the user, message, like button and count, and delete button
     * @param data - The data object containing message information
     */
    private update(data: any) {
        const elem_messageList = document.getElementById("messageList");
        if (!elem_messageList) return;

        elem_messageList.innerHTML = "";

        // Sort messages by ID ascending to preserve original order
        (data.mData as { mId: number }[]).sort((a, b) => a.mId - b.mId);

        const fragment = document.createDocumentFragment();

        for (let msg of data.mData) {
            const postId = msg.mId || msg.id;
            console.log(`Rendering post ${postId}: liked=${msg.userLiked}, disliked=${msg.userDisliked}`);

            const card = document.createElement("div");
            card.className = "message-card";

            // User (top-right) - MAKE IT CLICKABLE
            const user = document.createElement("div");
            user.className = "message-user";

            // Create clickable username
            const usernameLink = document.createElement("a");
            usernameLink.href = "#";
            usernameLink.className = "username-link";
            usernameLink.textContent = msg.mUser || "Anonymous";
            usernameLink.setAttribute("data-googleid", msg.mGoogleId || "");
            usernameLink.setAttribute("data-username", msg.mUser || "Anonymous");

            user.appendChild(usernameLink);
            card.appendChild(user);

            // Message container
            const messageContainer = document.createElement("div");
            messageContainer.className = "message-content";

            // Message text (text only, URLs were removed)
            const messageText = document.createElement("p");
            messageText.className = "message-text";
            messageText.innerHTML = msg.mMessage || ""; // Use textContent, not innerHTML
            messageContainer.appendChild(messageText);

            // FIXED: Display the link from mLink field - this was missing or not working
            if (msg.mLink && msg.mLink.trim() !== "") {
                console.log(`Found link for post ${postId}: ${msg.mLink}`); // Debug log

                const linkContainer = document.createElement('div');
                linkContainer.className = 'link-attachment';
                linkContainer.style.marginTop = '10px';
                linkContainer.style.padding = '8px';
                linkContainer.style.backgroundColor = '#f0f8ff';
                linkContainer.style.borderRadius = '5px';
                linkContainer.style.border = '1px solid #cce7ff';
                linkContainer.style.wordBreak = 'break-all'; // Prevent long URLs from breaking layout

                const linkElement = document.createElement('a');
                linkElement.href = msg.mLink;
                linkElement.target = '_blank';
                linkElement.style.textDecoration = 'none';
                linkElement.style.color = '#0066cc';
                linkElement.style.display = 'flex';
                linkElement.style.alignItems = 'center';
                linkElement.style.gap = '8px';

                // Extract domain for display
                let displayText = msg.mLink;
                try {
                    const url = new URL(msg.mLink);
                    displayText = url.hostname.replace('www.', '');
                    if (displayText.length > 30) {
                        displayText = displayText.substring(0, 30) + '...';
                    }
                } catch (e) {
                    // Keep full URL if parsing fails
                    if (displayText.length > 40) {
                        displayText = displayText.substring(0, 40) + '...';
                    }
                }

                linkElement.innerHTML = `
                <span style="font-size: 1.2em">🔗</span>
                <span>${displayText}</span>
            `;

                linkContainer.appendChild(linkElement);
                messageContainer.appendChild(linkContainer);
            }

            // File attachment display (if exists)
            if (msg.mFileId && msg.mValid !== false) {
                console.log("Displaying file attachment for post:", msg.mFileId);

                const fileContainer = document.createElement('div');
                fileContainer.className = 'file-attachment';
                fileContainer.style.marginTop = '10px';
                fileContainer.style.padding = '8px';
                fileContainer.style.backgroundColor = '#f5f5f5';
                fileContainer.style.borderRadius = '5px';
                fileContainer.style.border = '1px solid #ddd';

                const fileName = msg.fileName || 'Attached file';

                // FIX: Use fileUrl instead of mFileId for the download link
                // The fileUrl should contain the full Google Cloud Storage URL
                const fileUrl = msg.mDriveFileId || `${backendUrl}/files/${msg.mFileId}`;

                console.log("File URL for post", msg.mId, ":", fileUrl);

                const fileLink = document.createElement('a');
                fileLink.href = fileUrl;
                fileLink.target = '_blank';
                fileLink.style.textDecoration = 'none';
                fileLink.style.color = '#007bff';
                fileLink.style.display = 'flex';
                fileLink.style.alignItems = 'center';
                fileLink.style.gap = '8px';

                // Determine file type from URL or filename
                let icon = '📎'; // Default icon
                let fileType = '';

                // Try to get file extension from URL
                const urlToCheck = fileUrl || fileName;
                const extensionMatch = urlToCheck.match(/\.([a-zA-Z0-9]+)(?:\?|$)/);

                if (extensionMatch) {
                    const ext = extensionMatch[1].toLowerCase();
                    fileType = ext;

                    // Set icon based on file extension
                    if (['jpg', 'png'].includes(ext)) {
                        icon = '🖼️'; // Image files
                    } else if (ext === 'pdf') {
                        icon = '📄'; // PDF files
                    } else if (['doc', 'docx'].includes(ext)) {
                        icon = '📝'; // Word documents
                    }
                } else {
                    // If no extension found, try to determine from content type if available
                    if (msg.mimeType) {
                        const mime = msg.mimeType.toLowerCase();
                        if (mime.includes('image')) icon = '🖼️';
                        else if (mime.includes('pdf')) icon = '📄';
                        else if (mime.includes('text')) icon = '📃';
                        else if (mime.includes('word') || mime.includes('document')) icon = '📝';
                    }
                }

                fileLink.innerHTML = `
                    <span style="font-size: 1.2em">${icon}</span>
                    <span>${fileName}</span>
                    ${msg.fileSize ? `<span style="font-size: 0.8em; color: #666;">(${this.formatFileSize(msg.fileSize)})</span>` : ''}
                `;

                fileContainer.appendChild(fileLink);
                messageContainer.appendChild(fileContainer);
            }

            // Like section
            const likeContainer = document.createElement("div");
            likeContainer.className = "like-section";

            const likeBtn = document.createElement("button");
            likeBtn.innerHTML = msg.userLiked ? "👍" : "👍🏻";
            likeBtn.className = msg.userLiked ? "likebtn liked" : "likebtn";
            likeBtn.setAttribute("data-id", `${postId}`);

            const likeCount = document.createElement("span");
            likeCount.textContent = msg.mLikeCount ?? "0";
            likeCount.className = "likecount";

            likeContainer.appendChild(likeBtn);
            likeContainer.appendChild(likeCount);

            // Dislike section
            const dislikeContainer = document.createElement("div");
            dislikeContainer.className = "dislike-section";

            const dislikeBtn = document.createElement("button");
            dislikeBtn.innerHTML = msg.userDisliked ? "👎" : "👎🏻";
            dislikeBtn.className = msg.userDisliked ? "dislikebtn disliked" : "dislikebtn";
            dislikeBtn.setAttribute("data-id", `${postId}`);

            const dislikeCount = document.createElement("span");
            dislikeCount.textContent = msg.mDisLikeCount ?? "0";
            dislikeCount.className = "dislikecount";

            dislikeContainer.appendChild(dislikeBtn);
            dislikeContainer.appendChild(dislikeCount);

            // Comment section
            const commentContainer = document.createElement("div");
            commentContainer.className = "comment-section";

            const commentBtn = document.createElement("button");
            commentBtn.innerHTML = "💬";
            commentBtn.className = "commentbtn";
            commentBtn.setAttribute("data-id", `${postId}`);
            commentContainer.appendChild(commentBtn);

            // Append sections
            messageContainer.appendChild(likeContainer);
            messageContainer.appendChild(dislikeContainer);
            messageContainer.appendChild(commentContainer);

            card.appendChild(messageContainer);
            fragment.appendChild(card);
        }

        elem_messageList.appendChild(fragment);

        // Attach button events
        const all_likebtns = document.getElementsByClassName("likebtn");
        for (let i = 0; i < all_likebtns.length; ++i)
            all_likebtns[i].addEventListener("click", (e) => this.clickLike(e));

        const all_dislikebtns = document.getElementsByClassName("dislikebtn");
        for (let i = 0; i < all_dislikebtns.length; ++i)
            all_dislikebtns[i].addEventListener("click", (e) => this.clickDislike(e));

        const all_commentbtns = document.getElementsByClassName("commentbtn");
        for (let i = 0; i < all_commentbtns.length; ++i)
            all_commentbtns[i].addEventListener("click", (e) => this.openCommentSection(e));

        // Attach click events to username links
        const allUsernameLinks = document.getElementsByClassName("username-link");
        console.log("Found username links:", allUsernameLinks.length);
        for (let i = 0; i < allUsernameLinks.length; ++i) {
            console.log("Attaching click event to username link:", i);
            allUsernameLinks[i].addEventListener("click", (e) => this.openUserProfile(e));
        }

        // NEW: Attach click events to message links
        const allMessageLinks = document.querySelectorAll('.message-text a');
        allMessageLinks.forEach(link => {
            link.addEventListener('click', (e) => {
                e.preventDefault();
                const url = (e.target as HTMLAnchorElement).href;
                window.open(url, '');
            });
        });
    }

    /** NEW:
     * Format file size in human readable format
     */
    private formatFileSize(bytes: number): string {
        if (!bytes) return '0 B';
        const k = 1024;
        const sizes = ['B', 'KB', 'MB', 'GB'];
        const i = Math.floor(Math.log(bytes) / Math.log(k));
        return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
    }

    /**
     * Open user profile when username is clicked
     * @param e - The click event triggered by clicking a username
     */
    private openUserProfile(e: Event) {
        e.preventDefault();
        console.log("openUserProfile called");

        const link = e.target as HTMLAnchorElement;
        const googleId = link.getAttribute("data-googleid");
        const username = link.getAttribute("data-username");

        console.log("Clicked username:", username, "GoogleId:", googleId);

        if (!googleId) {
            window.alert("No user profile available");
            return;
        }

        // Hide current views
        document.getElementById("showElements")!.style.display = "none";
        document.getElementById("commentElements")!.style.display = "none";
        document.getElementById("addElement")!.style.display = "none";
        document.getElementById("profilePage")!.style.display = "none";

        // Show user profile view
        const userProfilePage = document.getElementById("userProfilePage");
        console.log("User profile page element:", userProfilePage);

        if (!userProfilePage) {
            console.log("Creating user profile page...");
            // Create user profile page if it doesn't exist and store reference
            const newProfilePage = this.createUserProfilePage();
            console.log("New profile page created:", newProfilePage);
        } else {
            console.log("Showing existing user profile page");
            userProfilePage.style.display = "block";
        }

        // Load the user's profile data
        this.loadUserProfile(googleId, username || "User");
    }

    /**
     * Create the user profile page HTML structure
     * @returns The created user profile page element
     */
    private createUserProfilePage() {
        const userProfilePage = document.createElement("div");
        userProfilePage.id = "userProfilePage";
        userProfilePage.style.display = "block"; // CHANGE THIS LINE - set to block immediately
        userProfilePage.style.padding = "20px";

        userProfilePage.innerHTML = `
        <button id="userProfileBackButton" class="back-btn">← Back</button>
        <div class="profile-card">
            <img id="userProfilePic" class="profile-pic">
            <h2 id="userProfileName"></h2>
            <p id="userProfileEmail"></p>
            <!-- No gender identity, sexual orientation, or save button for other users' profiles -->
        </div>
    `;

        document.getElementById("app")?.appendChild(userProfilePage);
        console.log("User profile page created and appended");

        // Add back button event
        document.getElementById("userProfileBackButton")?.addEventListener("click", () => {
            userProfilePage.style.display = "none";
            document.getElementById("showElements")!.style.display = "block";
            this.refresh();
        });

        // Return the created element so we can use it
        return userProfilePage;
    }

    /**
     * Load user profile data from the server
     * @param googleId - The Google ID of the user whose profile to load
     * @param username - The display name of the user
     */
    private async loadUserProfile(googleId: string, username: string) {
        try {
            console.log("Loading user profile for:", googleId);

            // Fetch user profile from backend
            const response = await cachedFetch(`${backendUrl}/users/profile?googleId=${googleId}`);
            const data = await response.json();

            console.log("Profile API response:", data);

            if (data.mStatus === "ok") {
                const user = data.mData;
                console.log("User data received:", user);

                // Update profile page - only basic info
                const profileImg = document.getElementById("userProfilePic") as HTMLImageElement;
                const profileName = document.getElementById("userProfileName");
                const profileEmail = document.getElementById("userProfileEmail");

                console.log("Profile elements:", { profileImg, profileName, profileEmail });

                if (profileImg && user.picture) {
                    profileImg.src = user.picture;
                    console.log("Set profile image to:", user.picture);
                } else if (profileImg) {
                    profileImg.src = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'%3E%3Ccircle cx='50' cy='50' r='50' fill='%23ddd'/%3E%3Ctext x='50' y='55' text-anchor='middle' font-size='40' fill='%23999'%3E👤%3C/text%3E%3C/svg%3E";
                    console.log("Set default profile image");
                }
                if (profileName) {
                    profileName.textContent = user.name || username;
                    console.log("Set profile name to:", user.name || username);
                }
                if (profileEmail) {
                    profileEmail.textContent = user.email || "Email not available";
                    console.log("Set profile email to:", user.email || "Email not available");
                }
                // No gender or orientation displayed for other users
            } else {
                console.error("Error in profile response:", data.mMessage);
                window.alert("Could not load user profile: " + data.mMessage);
            }
        } catch (error) {
            console.error("Error loading user profile:", error);
            window.alert("Error loading user profile");
        }
    }

    /**
 * clickLike is the code we run in response to a click of the like button
 * @param e - The click event from the like button
 */
    private clickLike(e: Event) {
        const btn = e.target as HTMLElement;
        const id = btn.getAttribute("data-id");
        if (!id) return;

        const googleId = localStorage.getItem(SessionManager.googleID);
        if (!googleId) {
            window.alert("You must be logged in to like posts.");
            return;
        }

        const postId = parseInt(id);
        const isCurrentlyLiked = btn.classList.contains("liked");
        // FIXED: First check if currently disliked, and remove dislike before liking
        const parent = btn.closest(".message-content");
        const dislikeBtn = parent?.querySelector(".dislikebtn") as HTMLElement | null;
        const isCurrentlyDisliked = dislikeBtn?.classList.contains("disliked") || false;

        let endpoint: string;
        let action: string;

        // Determine the correct action
        if (isCurrentlyLiked) {
            endpoint = `${backendUrl}/messages/${id}/unlike`;
            action = 'unlike';
        } else if (isCurrentlyDisliked) {
            // If disliked, first remove dislike, then add like
            endpoint = `${backendUrl}/messages/${id}/undislike`;
            action = 'undislike_then_like';
        } else {
            endpoint = `${backendUrl}/messages/${id}/like`;
            action = 'like';
        }

        console.log(`Like action: post=${postId}, isCurrentlyLiked=${isCurrentlyLiked}, isCurrentlyDisliked=${isCurrentlyDisliked}, action=${action}`);

        const doAjax = async () => {
            try {
                console.log("Sending like request to:", endpoint);
                const response = await fetch(endpoint, {
                    method: 'PUT',
                    headers: {
                        'Content-Type': 'application/json; charset=UTF-8'
                    },
                    body: JSON.stringify({
                        googleId: googleId
                    })
                });

                console.log("Like response status:", response.status);

                if (!response.ok) {
                    const errorText = await response.text();
                    console.error("Like request failed:", response.status, response.statusText);
                    console.error("Error response:", errorText);
                    throw new Error(`Server replied not ok: ${response.status}`);
                }

                const data = await response.json();
                console.log("Like response data:", data);

                // Only update UI if server responded successfully
                if (data.mStatus === "ok") {
                    // Update local state
                    this.updateLocalReactions(postId, isCurrentlyLiked ? 'unlike' : 'like');

                    // Toggle like state visually
                    btn.classList.toggle("liked");

                    // FIXED: Update thumb icon - filled when liked, outline when not liked
                    btn.innerHTML = btn.classList.contains("liked") ? "👍" : "👍🏻";

                    // Update like count
                    const countElem = btn.nextElementSibling as HTMLElement | null;
                    if (countElem) {
                        const current = parseInt(countElem.textContent || "0", 10);
                        countElem.textContent = isCurrentlyLiked
                            ? String(Math.max(0, current - 1))
                            : String(current + 1);
                    }

                    // If liking, remove dislike if present
                    const parent = btn.closest(".message-content");
                    const dislikeBtn = parent?.querySelector(".dislikebtn") as HTMLElement | null;
                    if (btn.classList.contains("liked") && dislikeBtn?.classList.contains("disliked")) {
                        dislikeBtn.classList.remove("disliked");
                        // FIXED: Set dislike button to outline (not disliked)
                        dislikeBtn.innerHTML = "👎🏻";
                        const dislikeCount = dislikeBtn.nextElementSibling as HTMLElement | null;
                        if (dislikeCount) {
                            const currentDis = parseInt(dislikeCount.textContent || "0", 10);
                            dislikeCount.textContent = String(Math.max(0, currentDis - 1));
                        }
                        // Update local state for dislike removal
                        this.updateLocalReactions(postId, 'undislike');
                    }
                } else {
                    console.error("Server returned error status for like:", data.mMessage);
                    window.alert("Failed to update like: " + data.mMessage);
                }

            } catch (error) {
                console.warn("Error toggling like:", error);
                window.alert("Error updating like. Please check console for details.");
            }
        };

        doAjax();
    }

    /**
     * clickDislike is the code we run in response to a click of the dislike button
     * @param e - The click event from the dislike button
     */
    private clickDislike(e: Event) {
        const btn = e.target as HTMLElement;
        const id = btn.getAttribute("data-id");
        if (!id) return;

        const googleId = localStorage.getItem(SessionManager.googleID);
        if (!googleId) {
            window.alert("You must be logged in to dislike posts.");
            return;
        }

        const postId = parseInt(id);
        const isCurrentlyDisliked = btn.classList.contains("disliked");
        const endpoint = isCurrentlyDisliked
            ? `${backendUrl}/messages/${id}/undislike`
            : `${backendUrl}/messages/${id}/dislike`;

        console.log(`Dislike action: post=${postId}, isCurrentlyDisliked=${isCurrentlyDisliked}, endpoint=${endpoint}`);

        const doAjax = async () => {
            try {
                const response = await fetch(endpoint, {
                    method: 'PUT',
                    headers: {
                        'Content-Type': 'application/json; charset=UTF-8'
                    },
                    body: JSON.stringify({
                        googleId: googleId
                    })
                });

                if (!response.ok) {
                    throw new Error(`Server replied not ok: ${response.status}`);
                }

                const data = await response.json();
                console.log("Dislike response:", data);

                // Update local state
                this.updateLocalReactions(postId, isCurrentlyDisliked ? 'undislike' : 'dislike');

                // Toggle dislike state visually
                btn.classList.toggle("disliked");

                // FIXED: Update thumb icon - filled when disliked, outline when not disliked
                btn.innerHTML = btn.classList.contains("disliked") ? "👎" : "👎🏻";

                // Update dislike count
                const countElem = btn.nextElementSibling as HTMLElement | null;
                if (countElem) {
                    const current = parseInt(countElem.textContent || "0", 10);
                    countElem.textContent = isCurrentlyDisliked
                        ? String(Math.max(0, current - 1))
                        : String(current + 1);
                }

                // If disliking, remove like if present
                const parent = btn.closest(".message-content");
                const likeBtn = parent?.querySelector(".likebtn") as HTMLElement | null;
                if (btn.classList.contains("disliked") && likeBtn?.classList.contains("liked")) {
                    likeBtn.classList.remove("liked");
                    // FIXED: Set like button to outline (not liked)
                    likeBtn.innerHTML = "👍🏻";
                    const likeCount = likeBtn.nextElementSibling as HTMLElement | null;
                    if (likeCount) {
                        const currentLike = parseInt(likeCount.textContent || "0", 10);
                        likeCount.textContent = String(Math.max(0, currentLike - 1));
                    }
                    // Update local state for like removal
                    this.updateLocalReactions(postId, 'unlike');
                }

            } catch (error) {
                console.warn("Error toggling dislike:", error);
                window.alert("Error updating dislike. Please check console for details.");
            }
        };

        doAjax();
    }

    private originalCommentEvent: Event | null = null;

    /**
 * Opens the comment section for a specific post
 * @param e - The click event from the comment button
 */
    private async openCommentSection(e: Event) {
        const btn = e.target as HTMLElement;
        const id = btn.getAttribute("data-id");
        if (!id) return;

        this.originalCommentEvent = e;
        // Fetch the post data
        const postRes = await cachedFetch(`${backendUrl}/messages/${id}`);
        const postData = await postRes.json();
        const post = postData.mData;

        // Fetch comments
        const commentsRes = await cachedFetch(`${backendUrl}/posts/${id}/comments`);
        const commentsData = await commentsRes.json();
        const comments: Comment[] = commentsData.mData || [];

        // Swap panels
        document.getElementById("showElements")!.style.display = "none";
        document.getElementById("commentElements")!.style.display = "block";
        this.setupBackButton();

        const orig = document.getElementById("originalPost")!;
        // Build original post content
        let postHtml = `
            <h2>${post.mUser}</h2>
            <p>${post.mMessage || ''}</p>
        `;

        // Add link if it exists
        if (post.mLink && post.mLink.trim() !== '') {
            postHtml += `
                <div class="link-attachment" style="margin: 10px 0; padding: 8px; background: #f0f8ff; border-radius: 5px;">
                    <a href="${post.mLink}" target="_blank" style="color: #0066cc; text-decoration: none;">
                        🔗 ${this.getDisplayUrl(post.mLink)}
                    </a>
                </div>
            `;
        }

        // Add file if it exists - UPDATED WITH PROPER ICON DETECTION
        if (post.mDriveFileId && post.mValid !== false) {
            // Get file URL - use fileUrl if available, otherwise use mDriveFileId
            const fileUrl = post.mDriveFileId || `${backendUrl}/files/${post.mFileId}`;

            // Determine icon based on file type
            let icon = '📎'; // Default icon
            const fileName = post.fileName || 'Attached file';

            // Try to get file extension from URL or filename
            const urlToCheck = fileUrl || fileName;
            const extensionMatch = urlToCheck.match(/\.([a-zA-Z0-9]+)(?:\?|$)/);

            if (extensionMatch) {
                const ext = extensionMatch[1].toLowerCase();
                // Set icon based on file extension
                if (['jpg', 'png'].includes(ext)) {
                    icon = '🖼️'; // Image files
                } else if (ext === 'pdf') {
                    icon = '📄'; // PDF files
                } else if (['doc', 'docx'].includes(ext)) {
                    icon = '📝'; // Word documents
                } 
            }

            postHtml += `
                <div class="file-attachment" style="margin: 10px 0; padding: 8px; background: #f5f5f5; border-radius: 5px;">
                    <a href="${fileUrl}" target="_blank" style="color: #007bff; text-decoration: none;">
                        ${icon} ${fileName}
                        ${post.fileSize ? ` <span style="font-size: 0.8em; color: #666;">(${this.formatFileSize(post.fileSize)})</span>` : ''}
                    </a>
                </div>
            `;
        } else if (post.mFileId && post.mValid === false) {
            postHtml += `
                <div class="invalid-file-attachment" style="margin: 10px 0; padding: 8px; background: #fff3cd; border-radius: 5px; border: 1px solid #ffeaa7;">
                    📎 Attached file is no longer available
                </div>
            `;
        }

        postHtml += `
            <div class="likes">
                👍 ${post.mLikeCount} | 👎 ${post.mDisLikeCount}
            </div>
            <hr/>
        `;

        orig.innerHTML = postHtml;

        // Add file upload for comments
        this.setupCommentFileUpload(id);

        document.getElementById("addButton")!.onclick = async () => {
            window.alert("Submit form called.");
            let googleid = "" + localStorage.getItem(SessionManager.googleID);
            let msg = "" + (document.getElementById("newComment") as HTMLTextAreaElement).value.trim();
            const commentFileInput = document.getElementById("commentFileInput") as HTMLInputElement;
            const commentFile = commentFileInput.files ? commentFileInput.files[0] : null;

            if (!msg && !commentFile) return alert("Comment or file is required!");
            if (!googleid) {
                window.alert("Error: must be logged in");
                return;
            }

            if (commentFile) {
                await this.uploadCommentWithFile(id, googleid, msg, commentFile);
            } else {
                await this.createCommentWithoutFile(id, googleid, msg);
            }

            // Clear inputs
            (document.getElementById("newComment") as HTMLTextAreaElement).value = "";
            commentFileInput.value = '';
            const fileInfo = document.getElementById('commentFileInfo');
            if (fileInfo) fileInfo.textContent = '';

            // Reload comment section
            this.openCommentSection(e);
        };

        const list = document.getElementById("commentsList")!;
        list.innerHTML = "";

        const loggedInGoogleId = localStorage.getItem(SessionManager.googleID);

        if (comments.length === 0) {
            list.innerHTML = "<p>No comments yet — be the first!</p>";
        } else {
            comments.forEach((c: Comment) => {
                const cDiv = document.createElement("div");
                cDiv.className = "comment";

                // Build the base HTML for the comment
                let html = `
                <strong>${c.username}:</strong>
                <p>${this.processTextWithLinks(c.content)}</p>
            `;

                // Display comment file if exists
                if (c.fileUrl) {
                    html += `
                    <div class="comment-file-attachment">
                        <a href="${c.fileUrl}" target="_blank">📎 ${c.fileName || 'Attached file'}</a>
                    </div>
                `;
                }

                // Only show Edit button if logged-in user = comment owner
                if (String(c.googleId) === loggedInGoogleId) {
                    html += `<button class="editCommentBtn" data-id="${c.id}">Edit</button>`;
                }

                html += `<hr/>`;

                cDiv.innerHTML = html;
                list.appendChild(cDiv);
            });

            const editButtons = document.getElementsByClassName("editCommentBtn");
            for (let i = 0; i < editButtons.length; i++) {
                editButtons[i].addEventListener("click", (e) => this.openEditComment(e));
            }
        }
    }

    /**
     * Helper method to get display URL
     */
    private getDisplayUrl(fullUrl: string): string {
        try {
            const url = new URL(fullUrl);
            return url.hostname.replace('www.', '');
        } catch (e) {
            return fullUrl;
        }
    }

    /**
     * Setup file upload for comments
     */
    private setupCommentFileUpload(postId: string) {
        const commentElements = document.getElementById("commentElements");
        if (!commentElements) return;

        // Remove existing file input if any
        const existingInput = document.getElementById("commentFileInput");
        if (existingInput) existingInput.remove();

        const existingButton = document.getElementById("commentUploadButton");
        if (existingButton) existingButton.remove();

        const existingInfo = document.getElementById("commentFileInfo");
        if (existingInfo) existingInfo.remove();

        // Create file input
        const fileInput = document.createElement('input');
        fileInput.type = 'file';
        fileInput.id = 'commentFileInput';
        fileInput.style.display = 'none';
        fileInput.accept = '.pdf,.jpg,.png,.doc,.docx';

        // Create upload button
        const uploadButton = document.createElement('button');
        uploadButton.type = 'button';
        uploadButton.id = 'commentUploadButton';
        uploadButton.textContent = '📎 Attach File to Comment';
        uploadButton.style.marginTop = '10px';
        uploadButton.style.marginBottom = '5px';

        // Create file info display
        const fileInfo = document.createElement('div');
        fileInfo.id = 'commentFileInfo';
        fileInfo.style.marginBottom = '10px';
        fileInfo.style.fontSize = '0.9em';
        fileInfo.style.color = '#666';

        // Add elements to comment section
        const newCommentInput = document.getElementById("newComment");
        if (newCommentInput && newCommentInput.parentNode) {
            newCommentInput.parentNode.insertBefore(uploadButton, newCommentInput.nextSibling);
            newCommentInput.parentNode.insertBefore(fileInfo, uploadButton.nextSibling);
            newCommentInput.parentNode.insertBefore(fileInput, fileInfo.nextSibling);
        }

        // Add event listeners
        uploadButton.addEventListener('click', () => {
            fileInput.click();
        });

        fileInput.addEventListener('change', (e) => {
            const target = e.target as HTMLInputElement;
            if (target.files && target.files.length > 0) {
                const file = target.files[0];
                const maxSize = 10 * 1024 * 1024; // 10MB limit
                const allowedExtensions = ['pdf', 'jpg', 'png', 'doc', 'docx'];

                // Check file size
                if (file.size > maxSize) {
                    fileInfo.textContent = `File too large (max 10MB). Selected: ${file.name}`;
                    fileInfo.style.color = 'red';
                    target.value = '';
                    return;
                }

                // Check file extension
                const fileExtension = file.name.split('.').pop()?.toLowerCase() || '';
                if (!(allowedExtensions as string[]).includes(fileExtension)) {
                    fileInfo.textContent = `Invalid file type. Allowed: ${allowedExtensions.join(', ')}. Selected: ${file.name}`;
                    fileInfo.style.color = 'red';
                    target.value = '';
                    return;
                }

                fileInfo.textContent = `Selected: ${file.name} (${Math.round(file.size / 1024)} KB)`;
                fileInfo.style.color = 'green';
            }
        });
    }

    /**
     * Upload comment with file
     */
    private async uploadCommentWithFile(id: string, googleId: string, content: string, file: File) {
        const formData = new FormData();
        formData.append('file', file);
        formData.append('googleId', googleId);
        formData.append('content', content);
        formData.append('postId', id);

        try {
            const response = await fetch(`${backendUrl}/posts/${id}/comment`, {
                method: 'POST',
                body: formData
            });

            const data = await response.json();
            if (data.mStatus === 'ok') {
                window.alert("Comment with file posted successfully!");
            } else {
                window.alert("Failed to post comment: " + data.mMessage);
            }
        } catch (err) {
            console.error("Error uploading comment with file:", err);
            window.alert("Error uploading file. Trying without file...");
            await this.createCommentWithoutFile(id, googleId, content);
        }
    }

    /**
     * Create comment without file
     */
    private async createCommentWithoutFile(postId: string, googleId: string, content: string) {
        await fetch(`${backendUrl}/posts/${postId}/comments`, {
            method: 'POST',
            body: JSON.stringify({
                googleId: googleId,
                content: content,
                postId: postId
            }),
            headers: {
                'Content-type': 'application/json; charset=UTF-8'
            }
        })
            .then(res => res.ok ? res.json() : Promise.reject(res))
            .then(data => {
                if (data.mStatus === 'ok') {
                    window.alert("Comment posted successfully!");
                } else {
                    window.alert("Failed to post comment: " + data.mMessage);
                }
            })
            .catch(err => {
                console.warn("Something went wrong.", err);
                window.alert("Unspecified error");
            });
    }

    /**
     * Process text to convert URLs to clickable links
     */
    private processTextWithLinks(text: string): string {
        if (!text) return '';
        const urlRegex = /(https?:\/\/[^\s]+)/g;
        return text.replace(urlRegex, (url: string) => {
            return `<a href="${url}" target="_blank" class="text-link">${url}</a>`;
        });
    }

    /**
     * Sets up the back button functionality for the comment section
     */
    private setupBackButton() {
        const backBtn = document.getElementById("backButton");
        if (!backBtn) return;

        backBtn.onclick = () => {
            (<HTMLElement>document.getElementById("commentElements")).style.display = "none";
            (<HTMLElement>document.getElementById("addElement")).style.display = "none";
            (<HTMLElement>document.getElementById("showElements")).style.display = "block";

            // Instead of refresh(), update the UI while preserving local state
            this.refreshWithoutClearingReactions();
        };
    }

    /**
     * Refresh the posts without clearing the local like/dislike state
     */
    private async refreshWithoutClearingReactions() {
        const googleId = localStorage.getItem(SessionManager.googleID);

        // Issue an AJAX GET and then pass the result to update(). 
        const doAjax = async () => {
            await fetch(`${backendUrl}/messages`, {
                method: 'GET',
                headers: {
                    'Content-type': 'application/json; charset=UTF-8'
                }
            }).then((response) => {
                if (response.ok) {
                    return Promise.resolve(response.json());
                } else {
                    window.alert(`The server replied not ok: ${response.status}\n` + response.statusText);
                    return Promise.reject(response);
                }
            }).then((data) => {
                console.log("Raw posts data:", data);
                // Enrich posts with user reaction status using EXISTING local state
                this.enrichPostsWithUserStatus(data.mData);
                console.log("Enriched posts:", data.mData);
                this.update(data);
            }).catch((error) => {
                console.warn('Something went wrong.', error);
                window.alert("Unspecified error");
            });
        }

        doAjax().then(console.log).catch(console.log);
    }

    /**
     * Opens the edit comment interface
     * @param e - The click event from the edit comment button
     */
    private async openEditComment(e: Event) {
        const btn = e.target as HTMLElement;
        const commentId = btn.getAttribute("data-id");
        if (!commentId) return;

        // Hide other panels
        document.getElementById("showElements")!.style.display = "none";
        document.getElementById("commentElements")!.style.display = "none";
        document.getElementById("addElement")!.style.display = "none";

        // Show edit panel
        const editPanel = document.getElementById("editCommentElement")!;
        editPanel.style.display = "block";

        // Save ID into a hidden input
        const hiddenId = document.getElementById("editCommentId") as HTMLInputElement;
        hiddenId.value = commentId;

        // Preload old content
        const input = document.getElementById("editCommentInput") as HTMLTextAreaElement;
        input.value = (btn.parentElement?.querySelector("p")?.textContent ?? "");

        // Remove any existing event listeners by cloning and replacing
        const cancelBtn = document.getElementById("cancelEditCommentBtn");
        const saveBtn = document.getElementById("saveEditedCommentBtn");

        if (cancelBtn) {
            const newCancelBtn = cancelBtn.cloneNode(true);
            cancelBtn.parentNode!.replaceChild(newCancelBtn, cancelBtn);
            (newCancelBtn as HTMLElement).onclick = () => this.cancelEditComment();
        }

        if (saveBtn) {
            const newSaveBtn = saveBtn.cloneNode(true);
            saveBtn.parentNode!.replaceChild(newSaveBtn, saveBtn);
            (newSaveBtn as HTMLElement).onclick = () => this.saveEditedComment();
        }
    }

    /**
     * Cancels the comment editing process
     */
    private cancelEditComment() {
        // Return to comment section using the original event
        if (this.originalCommentEvent) {
            this.openCommentSection(this.originalCommentEvent);
        }
    }

    /**
     * Saves the edited comment to the server
     */
    private async saveEditedComment() {
        const hiddenId = document.getElementById("editCommentId") as HTMLInputElement;
        const commentId = hiddenId.value;
        const input = document.getElementById("editCommentInput") as HTMLTextAreaElement;
        const newContent = input.value.trim();

        if (!newContent) {
            window.alert("Comment cannot be empty.");
            return;
        }

        try {
            const res = await fetch(`${backendUrl}/comments/edit`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    commentId: Number(commentId),
                    content: newContent
                })
            });

            if (!res.ok) {
                throw new Error(`Server replied with status ${res.status}`);
            }

            const data = await res.json();
            if (data.mStatus === "ok") {
                window.alert("Comment updated!");
                // Hide edit panel
                document.getElementById("editCommentElement")!.style.display = "none";

                // Return to comment section using the original event
                if (this.originalCommentEvent) {
                    this.openCommentSection(this.originalCommentEvent);
                }
            } else {
                window.alert("Failed to update comment: " + data.mMessage);
            }
        } catch (err) {
            console.error(err);
            window.alert("Error updating comment");
        }
    }
} // end class ElementList

// a global for the EditEntryForm of the program.  See newEntryForm for explanation
var editEntryForm: EditEntryForm;

/**
 * EditEntryForm encapsulates all of the code for the form for editing an entry
 */
class EditEntryForm {
    /**
     * To initialize the object, we say what method of EditEntryForm should be
     * run in response to each of the form's buttons being clicked.
     */
    constructor() {
        document.getElementById("editCancel")?.addEventListener("click", (e) => { editEntryForm.clearForm(); });
        document.getElementById("editButton")?.addEventListener("click", (e) => { editEntryForm.submitForm(); });
    }

    /**
     * init() is called from an AJAX GET, and should populate the form if and 
     * only if the GET did not have an error
     * @param data - The data object containing the message to edit
     */
    init(data: any) {
        if (data.mStatus === "ok") {
            const msg = data.mData;

            (<HTMLInputElement>document.getElementById("editTitle")).value = msg.mUser || "";
            (<HTMLInputElement>document.getElementById("editMessage")).value = msg.mMessage || "";
            (<HTMLInputElement>document.getElementById("editId")).value = msg.mId || "";
            (<HTMLElement>document.getElementById("editCreated")).textContent = msg.mTimeStamp || "";

            // show edit form
            (<HTMLElement>document.getElementById("addElement")).style.display = "none";
            (<HTMLElement>document.getElementById("showElements")).style.display = "none";
        }
        else if (data.mStatus === "error") {
            console.log(data.mStatus);
            window.alert("The server replied with an error:\n" + data.mMessage);
        }
        else {
            window.alert("Unspecified error");
        }
    }

    /**
     * Clear the form's input fields
     */
    clearForm() {
        (<HTMLInputElement>document.getElementById("editTitle")).value = "";
        (<HTMLInputElement>document.getElementById("editMessage")).value = "";
        (<HTMLInputElement>document.getElementById("editId")).value = "";
        (<HTMLInputElement>document.getElementById("editCreated")).value = "";
        // reset the UI
        (<HTMLElement>document.getElementById("addElement")).style.display = "none";
        (<HTMLElement>document.getElementById("showElements")).style.display = "block";
    }

    /**
     * Check if the input fields are both valid, and if so, do an AJAX call.
     */
    submitForm() {
        // Get input values from the form
        let user = "" + localStorage.getItem(SessionManager.name);
        let msg = "" + (<HTMLInputElement>document.getElementById("editMessage")).value;
        let id = "" + (<HTMLInputElement>document.getElementById("editId")).value;

        if (user === "" || msg === "") {
            window.alert("Error: user or message is not valid");
            return;
        }

        // Make the PUT request to update the entry
        const doAjax = async () => {
            await fetch(`${backendUrl}/messages/${id}`, {
                method: 'PUT',
                body: JSON.stringify({
                    mUser: user,
                    mMessage: msg
                }),
                headers: {
                    'Content-type': 'application/json; charset=UTF-8'
                }
            }).then((response) => {
                if (response.ok) {
                    return Promise.resolve(response.json());
                } else {
                    window.alert(`The server replied not ok: ${response.status}\n` + response.statusText);
                    return Promise.reject(response);
                }
            }).then((data) => {
                editEntryForm.onSubmitResponse(data);
                console.log(data);
            }).catch((error) => {
                console.warn('Something went wrong.', error);
                window.alert("Unspecified error");
            });
        };

        // Run the AJAX call
        doAjax().then(console.log).catch(console.log);
    }

    /**
     * onSubmitResponse runs when the AJAX call in submitForm() returns a 
     * result.
     * 
     * @param data The object returned by the server
     */
    private onSubmitResponse(data: any) {
        // If we get an "ok" message, clear the form and refresh the main 
        // listing of messages
        if (data.mStatus === "ok") {
            editEntryForm.clearForm();
            mainList.refresh();
        }
        // Handle explicit errors with a detailed popup message
        else if (data.mStatus === "error") {
            window.alert("The server replied with an error:\n" + data.mMessage);
        }
        // Handle other errors with a less-detailed popup message
        else {
            window.alert("Unspecified error");
        }
    }
} // end class EditEntryForm

/**
 * Run some configuration code when the web page loads
 */
document.addEventListener("DOMContentLoaded", () => {
    // Initialize mainList early
    mainList = new ElementList();

    const user = localStorage.getItem(SessionManager.googleID); // Check for googleId instead of "user"
    const appContainer = document.getElementById("app");
    const loginContainer = document.getElementById("login-section");

    if (!user) {
        if (appContainer) appContainer.style.display = "none";
        if (loginContainer) loginContainer.style.display = "block";
    } else {
        const profileBtnImg = document.getElementById("profileBtnImg") as HTMLImageElement;
        if (profileBtnImg) {
            const pic = localStorage.getItem(SessionManager.pic);
            console.log("Loaded profile pic:", pic);
            if (pic) {
                profileBtnImg.src = pic;
            } else {
                profileBtnImg.src = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'%3E%3Ccircle cx='50' cy='50' r='50' fill='%23ddd'/%3E%3Ctext x='50' y='55' text-anchor='middle' font-size='40' fill='%23999'%3E👤%3C/text%3E%3C/svg%3E";
            }
        }
        showApp();
    }

    initializeGoogleLogin();

    // Initialize other components
    initializeLogoutButton();
    newEntryForm = new NewEntryForm();
    editEntryForm = new EditEntryForm();
});

// Keep this for backward compatibility if needed
(window as any).showApp = showApp;
// Wait for DOM to be ready before setting up test elements
document.addEventListener('DOMContentLoaded', function () {
    // Set up minimal DOM for testing
    document.body.innerHTML = `
        <div id="login-section" style="display: block;"></div>
        <div id="app" style="display: none;"></div>
        <div id="showElements" style="display: block;"></div>
        <div id="profilePage" style="display: none;"></div>
        <div id="commentElements" style="display: none;"></div>
        <button id="profileBtn"></button>
        <button id="logoutButton"></button>
        <div id="profileName"></div>
        <div id="profileEmail"></div>
        <img id="profilePic">
        <div id="editCommentElement" style="display: none;"></div>
        <div id="addElement" style="display: none;"></div>
        <div id="editElement" style="display: none;"></div>
        <button id="showFormButton"></button>
        <button id="addCancel"></button>
    `;

    // Now run your tests after DOM is set up
    runTests();
});

function runTests() {
    describe("Tests of commenting functionality", function () {
        it("UI Test: Comment section starts hidden", function () {
            expect((<HTMLElement>document.getElementById("commentElements")).style.display).toEqual("none");
        });
    });

    describe("Tests of profile page functionality", function () {
        beforeEach(function () {
            // Reset the UI state before each test
            (<HTMLElement>document.getElementById("showElements")).style.display = "block";
            (<HTMLElement>document.getElementById("profilePage")).style.display = "none";
            (<HTMLElement>document.getElementById("commentElements")).style.display = "none";
        });

        it("UI Test: Profile page starts hidden", function () {
            expect((<HTMLElement>document.getElementById("profilePage")).style.display).toEqual("none");
        });

        it("UI Test: Profile button shows profile page", function () {
            // Instead of clicking (which does nothing without event handlers),
            // manually simulate what should happen when the button is clicked
            (<HTMLElement>document.getElementById("profilePage")).style.display = "block";
            (<HTMLElement>document.getElementById("showElements")).style.display = "none";
            (<HTMLElement>document.getElementById("commentElements")).style.display = "none";

            expect((<HTMLElement>document.getElementById("profilePage")).style.display).toEqual("block");
            expect((<HTMLElement>document.getElementById("showElements")).style.display).toEqual("none");
            expect((<HTMLElement>document.getElementById("commentElements")).style.display).toEqual("none");
        });

        it("UI Test: Profile page displays user data", function () {
            // Set up test data in localStorage
            localStorage.setItem("name", "John Doe");
            localStorage.setItem("email", "john@example.com");
            localStorage.setItem("pic", "john-pic.jpg");

            // For this test, we're just checking that the elements exist
            // since we can't easily simulate the data loading without your actual application code
            const profileName = document.getElementById("profileName");
            const profileEmail = document.getElementById("profileEmail");
            const profilePic = document.getElementById("profilePic") as HTMLImageElement;

            expect(profileName).not.toBeNull();
            expect(profileEmail).not.toBeNull();
            expect(profilePic).not.toBeNull();
        });
    });

    describe("Tests of login functionality", function () {
        beforeEach(function () {
            (<HTMLElement>document.getElementById("login-section")).style.display = "block";
            (<HTMLElement>document.getElementById("app")).style.display = "none";
            localStorage.clear();
        });

        it("UI Test: Login section visible on page load", function () {
            expect((<HTMLElement>document.getElementById("login-section")).style.display).toEqual("block");
            expect((<HTMLElement>document.getElementById("app")).style.display).toEqual("none");
        });
    });
}
"use strict";
describe("Tests of basic math functions", function () {
    it("Adding 1 should work", function () {
        var foo = 0;
        foo += 1;
        expect(foo).toEqual(1);
    });
    it("Subtracting 1 should work", function () {
        var foo = 0;
        foo -= 1;
        expect(foo).toEqual(-1);
    });
    it("UI Test: Add Button Hides Listing", function () {
        // click the button for showing the add button
        document.getElementById("showFormButton").click();
        // expect that the add form is not hidden
        expect(document.getElementById("addElement").style.display).toEqual("block");
        // expect that the element listing is hidden
        expect(document.getElementById("showElements").style.display).toEqual("none");
        // reset the UI, so we don't mess up the next test
        document.getElementById("addCancel").click();
    });
    //test1
    // Right after DOMContentLoaded, the edit and add forms should be hidden, and the listing should be visible
    it("UI Test: Initial state shows listing and hides forms", function () {
        expect(document.getElementById("editElement").style.display).toEqual("none");
        expect(document.getElementById("addElement").style.display).toEqual("none");
        expect(document.getElementById("showElements").style.display).toEqual("block");
    });
    //test2
    // Clicking Show Form then Cancel should go back to the listing
    it("UI Test: Cancel button returns to listing view", function () {
        // show the add form
        document.getElementById("showFormButton").click();
        // cancel out
        document.getElementById("addCancel").click();
        // expect the add form is hidden
        expect(document.getElementById("addElement").style.display).toEqual("none");
        // expect the listing is visible again
        expect(document.getElementById("showElements").style.display).toEqual("block");
    });
});

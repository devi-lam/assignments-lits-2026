const guestList = ["Angela", "Jack", "Pam", "Lara"];

function checkGuest(guestName) {
    if (guestList.includes(guestName)) {
        if (typeof alert === "function") {
            alert("Welcome!");
        } else {
            console.log("Welcome!");
        }
    } else {
        if (typeof alert === "function") {
            alert("Sorry, maybe next time.");
        } else {
            console.log("Sorry, maybe next time.");
        }
    }
}

if (typeof prompt === "function" && typeof alert === "function") {
    const guestName = prompt("What is your name?");
    checkGuest(guestName);
} else {
    const readline = require("readline");
    const input = readline.createInterface({
        input: process.stdin,
        output: process.stdout
    });

    input.question("What is your name? ", guestName => {
        input.close();
        checkGuest(guestName.trim());
    });
}

// Bonus: Map each guest to an RSVP status
const rsvpList = guestList.map(name => ({
    name: name,
    status: "Pending"
}));

console.log(rsvpList);


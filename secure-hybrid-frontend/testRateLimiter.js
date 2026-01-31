// testRateLimiter.js
const url = "http://localhost:2908/test/save";
const payload = { name: "Test", place: "City" };

async function sendRequest(i) {
  try {
    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });

    const data = await res.json();
    console.log(`Request #${i}:`, res.status, data);
  } catch (err) {
    console.error(`Request #${i} failed:`, err.message);
  }
}

const requestsPerSecond = 20;
function loopRequests() {
  let i = 1;
  const interval = setInterval(() => {
    if (i > requestsPerSecond) {
      clearInterval(interval);
      return;
    }
    sendRequest(i);
    i++;
  }, 1000 / requestsPerSecond);
}

loopRequests();

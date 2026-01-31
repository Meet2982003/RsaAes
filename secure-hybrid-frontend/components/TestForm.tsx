import React, { useState } from "react";
import { postJson } from "../api/apiClient";
import "./TestForm.css";

export default function TestForm() {
  const [name, setName] = useState("");
  const [place, setPlace] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<{ text: string; type: "success" | "error" | "warning" } | null>(null);

  async function handleSubmit(e: any) {
    e.preventDefault();
    setLoading(true);
    setMessage(null);

    const payload = { name, place };

    try {
      const result = await postJson("/test/save", payload);

      // Success message
      setMessage({ text: "User has been saved successfully!", type: "success" });

      // Reset fields
      setName("");
      setPlace("");
    } catch (err: any) {
      // User-friendly error messages
      if (err.status === 500) {
        setMessage({
          text: "Oops! Something went wrong on the server. Please try again later.",
          type: "error",
        });
      } else if (err.status === 429) {
        setMessage({
          text: "Too many requests. Please wait a few seconds and try again.",
          type: "warning",
        });
      } else {
        setMessage({
          text: "An error occurred. Please check your input and try again.",
          type: "error",
        });
      }
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="container">
      <div className="form-card">
        <h2>Send Test User</h2>
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Username</label>
            <input
              type="text"
              placeholder="Enter your name"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
            />
          </div>
          <div className="form-group">
            <label>Place</label>
            <input
              type="text"
              placeholder="Enter your place"
              value={place}
              onChange={(e) => setPlace(e.target.value)}
              required
            />
          </div>
          <button type="submit" disabled={loading}>
            {loading ? "Sending..." : "Send"}
          </button>
        </form>

        {message && (
          <div className={`status-message ${message.type}`}>
            {message.text}
          </div>
        )}
      </div>
    </div>
  );
}

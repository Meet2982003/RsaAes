"use client";

import "../globals.css";
import React, { useState, useEffect } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { postJson } from "@/api/apiClient";

export default function Signup() {
  const router = useRouter();
  const params = useSearchParams();
  const [email, setEmail] = useState(params.get("email") || "");
  const [password, setPassword] = useState("");
  const [captcha, setCaptcha] = useState("");
  const [name, setName] = useState("");
  const [message, setMessage] = useState("");

  async function handleSubmit(e: any) {
    e.preventDefault();
    setMessage(""); // Clear previous messages
    try {
      // Prepare the payload for encryption
      const payload = {
        email,
        password,
        name,
        captcha,
      };

      // Send encrypted payload to the backend
      console.log("sending data", payload);
      const res = await postJson("/api/auth/signup", payload);

      // Handle the response from the backend
      if (res.status === "success") {
        alert("Account created successfully!");
        router.push("/login");
      } else {
        setMessage(res.message || "Signup failed");
      }
    } catch (err) {
      setMessage("Signup failed. Try again.");
    }
  }

  return (
    <div className="form-container">
      <h2>Sign Up</h2>
      <form onSubmit={handleSubmit}>
        <input
          type="text"
          placeholder="Name"
          value={name}
          onChange={(e) => setName(e.target.value)}
          required
        />
        <input
          type="email"
          placeholder="Email address"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />
        <input
          type="password"
          placeholder="Password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
        />
        <input
          placeholder="Captcha"
          value={captcha}
          onChange={(e) => setCaptcha(e.target.value)}
        />
        <button type="submit">Create Account</button>
      </form>
      {message && <p className="info">{message}</p>}
    </div>
  );
}

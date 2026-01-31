"use client";

import { useState, useEffect } from "react";
import { useRouter } from "next/navigation";
import {
  hybridEncryptForServer,
  hybridDecryptFromServer,
  fetchAndImportServerPublicKey,
  ensureClientKeysSecure,
} from "../../lib/crypto";
import { saveToken } from "../../lib/auth";

export default function LoginPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [captcha, setCaptcha] = useState("");
  const [otp, setOtp] = useState(""); // New state for OTP
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [serverPublicKey, setServerPublicKey] = useState(null);
  const [clientKeys, setClientKeys] = useState(null);
  const [requiresOtp, setRequiresOtp] = useState(false); // New state to check if OTP is required
  const router = useRouter();

  const API_BASE = "http://localhost:2908";

  // Initialize encryption keys on mount
  useEffect(() => {
    async function initKeys() {
      try {
        console.log("🔄 Initializing encryption keys...");

        // Fetch server's public key from JWKS endpoint
        const serverKey = await fetchAndImportServerPublicKey(
          `${API_BASE}/.well-known/jwks.json`,
        );

        console.log("Server key type:", typeof serverKey, serverKey);
        console.log("Is CryptoKey?", serverKey instanceof CryptoKey);

        if (!serverKey || !(serverKey instanceof CryptoKey)) {
          throw new Error("Server key is not a valid CryptoKey");
        }

        setServerPublicKey(serverKey);

        // Ensure client has a keypair for receiving encrypted responses
        const clientKeyPair = await ensureClientKeysSecure();
        console.log("Client keys:", clientKeyPair);
        setClientKeys(clientKeyPair);

        console.log("✅ Encryption keys initialized successfully");
      } catch (err) {
        console.error("❌ Failed to initialize encryption keys:", err);
        setError(`Failed to initialize secure connection: ${err.message}`);
      }
    }
    initKeys();
  }, []);

  async function handleSubmit(e: any) {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      console.log("🔐 Starting login with encryption...");
      console.log("Server key available?", !!serverPublicKey);
      console.log("Client keys available?", !!clientKeys);

      // Wait for keys to be ready
      if (!serverPublicKey) {
        throw new Error(
          "Server public key not loaded. Please refresh and try again.",
        );
      }

      if (!clientKeys) {
        throw new Error("Client keys not ready. Please refresh and try again.");
      }

      // Verify serverPublicKey is actually a CryptoKey
      if (!(serverPublicKey instanceof CryptoKey)) {
        console.error("serverPublicKey is not a CryptoKey:", serverPublicKey);
        throw new Error("Invalid server key format");
      }

      console.log("✓ Keys validated, encrypting payload...");

      // Encrypt the payload with server's public key
      const payload = { email, password, captcha };
      const encrypted = await hybridEncryptForServer(
        payload,
        serverPublicKey,
        clientKeys.publicKeyB64,
      );

      console.log("✓ Payload encrypted, sending to server...");

      // Send encrypted payload to server
      const res = await fetch(`${API_BASE}/api/auth/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(encrypted),
      });

      const text = await res.text();

      try {
        const json = JSON.parse(text);

        if (!res.ok) {
          console.error("Login error:", res.status, json);
          setError(json.message || `Server error: ${res.status}`);
          return;
        }

        console.log("✓ Server response received");

        // If response is encrypted, decrypt it
        let responseData = json;
        if (json.encryptedKey && json.iv && json.cipherText) {
          console.log("✓ Decrypting server response...");
          responseData = await hybridDecryptFromServer(
            json,
            clientKeys.privateKey,
          );
        }

        console.log("✅ Login successful");

        // Check if OTP is required
        if (responseData.requiresOtp) {
          setRequiresOtp(true); // Show OTP input field
          return; // Wait for OTP input
        }

        // Save the token if no OTP is required
        saveToken(responseData.token);
        router.push("/dashboard");
      } catch (parseErr) {
        console.error("Non-JSON response:", res.status, text);
        setError(`Server error ${res.status}: ${text.slice(0, 200)}`);
      }
    } catch (err) {
      console.error("❌ Login error:", err);
      setError(err.message || "Network error. Check console for details.");
    } finally {
      setLoading(false);
    }
  }

  // Handle OTP submission
  async function handleOtpSubmit(e: any) {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      console.log("🔐 Verifying OTP...");

      const otpPayload = { otp, email };
      const freshKey = await fetchAndImportServerPublicKey(
        `${API_BASE}/.well-known/jwks.json`,
      );
      setServerPublicKey(freshKey);
      // Encrypt the OTP with server's public key
      // Note: hybridEncryptForServer(obj, serverPublicKeyCryptoKey, clientPublicKeyB64?)
      const encryptedOtp = await hybridEncryptForServer(
        otpPayload,
        freshKey,
        clientKeys.publicKeyB64,
      );

      // Send encrypted OTP to server
      const res = await fetch(`${API_BASE}/api/auth/verify-otp`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(encryptedOtp),
      });

      const text = await res.text();

      try {
        const json = JSON.parse(text);

        if (!res.ok) {
          console.error("OTP verification error:", res.status, json);
          setError(json.message || `Server error: ${res.status}`);
          return;
        }

        console.log("✓ OTP verification successful");

        // If OTP is verified, save the token and redirect
        saveToken(json.token);
        router.push("/dashboard");
      } catch (parseErr) {
        console.error("Non-JSON response:", res.status, text);
        setError(`Server error ${res.status}: ${text.slice(0, 200)}`);
      }
    } catch (err) {
      console.error("❌ OTP verification error:", err);
      setError(err.message || "Network error. Check console for details.");
    } finally {
      setLoading(false);
    }
  }

  const handleSignupClick = () => {
    router.push("/signup");
  };

  return (
    <div>
      <div>
        <button
          onClick={handleSignupClick}
          style={{
            position: "fixed",
            top: "20px",
            right: "20px",
            padding: "0.6rem 1.2rem",
            backgroundColor: "rgb(16, 185, 129)",
            color: "white",
            border: "none",
            borderRadius: "8px",
            cursor: "pointer",
            fontSize: "0.9rem",
            fontWeight: "600",
            zIndex: 818,
            boxShadow: "0 4px 12px rgba(16, 185, 129, 0.3)",
            transition: "0.2s",
            transform: "translateY(0px)",
            display: "inline-flex",
            flexDirection: "row-reverse",
            alignItems: "center",
            gap: "0.5rem",
            width: "100px",
          }}
          onMouseEnter={(e) => {
            e.currentTarget.style.backgroundColor = "rgb(5, 150, 105)";
            e.currentTarget.style.transform = "translateY(-1px)";
            e.currentTarget.style.boxShadow =
              "0 6px 16px rgba(16, 185, 129, 0.4)";
          }}
          onMouseLeave={(e) => {
            e.currentTarget.style.backgroundColor = "rgb(16, 185, 129)";
            e.currentTarget.style.transform = "translateY(0)";
            e.currentTarget.style.boxShadow =
              "0 4px 12px rgba(16, 185, 129, 0.3)";
          }}
        >
          Sign Up
        </button>
      </div>
      <div className="app-container">
        <div className="card">
          <h2>Sign In</h2>
          <form onSubmit={handleSubmit}>
            <input
              placeholder="Email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              disabled={loading || !serverPublicKey}
            />
            <input
              placeholder="Password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              disabled={loading || !serverPublicKey}
            />
            <input
              placeholder="Captcha (optional)"
              value={captcha}
              onChange={(e) => setCaptcha(e.target.value)}
              disabled={loading || !serverPublicKey}
            />
            <button type="submit" disabled={loading || !serverPublicKey}>
              {loading ? "Signing in..." : "Login"}
            </button>
          </form>

          {requiresOtp && (
            <form onSubmit={handleOtpSubmit}>
              <input
                placeholder="Enter OTP"
                type="text"
                value={otp}
                onChange={(e) => setOtp(e.target.value)}
                required
                disabled={loading}
                style={{ border: "1px solid #ccc", marginTop: "1rem" }} // Ensure it's visible
              />
              <button type="submit" disabled={loading}>
                {loading ? "Verifying OTP..." : "Verify OTP"}
              </button>
            </form>
          )}

          {!serverPublicKey && !error && (
            <div className="status-message">
              Initializing secure connection...
            </div>
          )}
          {error && <div className="status-message error">{error}</div>}
        </div>
      </div>
    </div>
  );
}
